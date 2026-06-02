package com.github.stivais.roomdownloader.editor

import com.github.stivais.MinecraftExtension
import com.github.stivais.RoomDownloader.mc
import com.github.stivais.roomdownloader.download.SavedRoom
import com.github.stivais.roomdownloader.utilities.IVec2
import com.github.stivais.roomdownloader.utilities.pasteArea
import com.mojang.serialization.Lifecycle
import net.fabricmc.fabric.api.resource.v1.DataResourceStore
import net.minecraft.client.Minecraft
import net.minecraft.client.server.IntegratedServer
import net.minecraft.commands.Commands
import net.minecraft.core.BlockPos
import net.minecraft.core.MappedRegistry
import net.minecraft.core.registries.Registries
import net.minecraft.server.Services
import net.minecraft.server.WorldLoader
import net.minecraft.server.WorldLoader.InitConfig
import net.minecraft.server.WorldLoader.PackConfig
import net.minecraft.server.WorldStem
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.progress.LevelLoadListener
import net.minecraft.server.packs.repository.PackRepository
import net.minecraft.server.packs.repository.ServerPacksSource
import net.minecraft.server.permissions.PermissionSet
import net.minecraft.util.Util
import net.minecraft.world.Difficulty
import net.minecraft.world.flag.FeatureFlags
import net.minecraft.world.level.*
import net.minecraft.world.level.biome.Biomes
import net.minecraft.world.level.dimension.BuiltinDimensionTypes
import net.minecraft.world.level.dimension.LevelStem
import net.minecraft.world.level.gamerules.GameRules
import net.minecraft.world.level.levelgen.WorldDimensions
import net.minecraft.world.level.levelgen.WorldOptions
import net.minecraft.world.level.storage.LevelStorageSource
import net.minecraft.world.level.storage.PrimaryLevelData
import java.io.File
import java.nio.file.Path
import kotlin.io.path.nameWithoutExtension

class RoomServer(
    val roomPath: Path,
    thread: Thread,
    minecraft: Minecraft,
    levelStorageAccess: LevelStorageSource.LevelStorageAccess,
    packRepository: PackRepository,
    worldStem: WorldStem,
    services: Services,
    levelLoadListener: LevelLoadListener,
) : IntegratedServer(thread, minecraft, levelStorageAccess, packRepository, worldStem, services, levelLoadListener) {

    val room: SavedRoom

    init {
        val file = roomPath.toFile()
        if (!file.exists()) throw IllegalStateException("Loaded into a Room Editor, but no room file was found.")
        room = SavedRoom.deserialize(file.readText())
    }

    override fun initServer(): Boolean {
        if (!super.initServer()) return false
        val level = level() ?: return false
        level.noSave = true

        // stop block updates
        // tickRateManager().setFrozen(true)

        val minY = room.min
        val maxY = room.min + room.height

        for ((segment, blockData) in room.segments) {
            val center = (segment.position - 6) * 32 + 7
            val min = BlockPos(center.x - 15, minY, center.z - 15)
            val max = BlockPos(center.x + 15, maxY, center.z + 15)
            pasteArea(level, min, max, blockData)
        }
        for ((connector, blockData) in room.connectors) {
            val offset = if (connector.axisHorizontal()) IVec2.X else IVec2.Z
            val flipped = offset.flip()

            val center = (connector.minPosition() - 6) * 32 + 7 + (offset * 16)
            val min = BlockPos(center.x - flipped.x * 15, minY, center.z - flipped.z * 15)
            val max = BlockPos(center.x + flipped.x * 15, maxY, center.z + flipped.z * 15)
            pasteArea(level, min, max, blockData)
        }

        room.center?.let { (position, blockData) ->
            val (x, z) = (position - 6) * 32 - 9
            val min = BlockPos(x, minY, z)
            val max = BlockPos(x, maxY, z)
            pasteArea(level, min, max, blockData)
        }

        return true
    }

    override fun stopServer() {
        super.stopServer()
        deleteRecursively(tempSavesDir.toFile())
        deleteRecursively(tempBackupDir.toFile())
    }

    // convenience, since no other dimension should be used
    fun level(): ServerLevel? {
        return getLevel(Level.OVERWORLD)
    }

    companion object {
        private val tempSavesDir = mc.gameDirectory.toPath().resolve("temp_room_editor")
        private val tempBackupDir = mc.gameDirectory.toPath().resolve("temp_room_editor_backups") // ironic, since there is zero need for backups

        // this is so scuffed
        fun startServer(roomPath: Path) {
            mc.disconnectWithProgressScreen()

            val levelStorage = LevelStorageSource(tempSavesDir, tempBackupDir, mc.directoryValidator(), mc.fixerUpper)
            val access = levelStorage.createAccess(roomPath.nameWithoutExtension)

            val packRepository = ServerPacksSource.createPackRepository(access)
            packRepository.reload()

            val worldDataConfiguration = WorldDataConfiguration(DataPackConfig(listOf(), listOf()), FeatureFlags.DEFAULT_FLAGS)
            val gameRules = GameRules(FeatureFlags.DEFAULT_FLAGS)
            gameRules.set(GameRules.SPAWN_MOBS, false, null)
            gameRules.set(GameRules.MOB_GRIEFING, false, null)
            gameRules.set(GameRules.ENTITY_DROPS, false, null)
            gameRules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, null)
            gameRules.set(GameRules.RAIDS, false, null)
            gameRules.set(GameRules.SPAWN_PATROLS, false, null)
            gameRules.set(GameRules.SPAWN_WANDERING_TRADERS, false, null)
            gameRules.set(GameRules.SPREAD_VINES, false, null)
            gameRules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0, null)
            gameRules.set(GameRules.ADVANCE_WEATHER, false, null)
            gameRules.set(GameRules.RANDOM_TICK_SPEED, 0, null)
            gameRules.set(GameRules.RESPAWN_RADIUS, 0, null)

            val levelSettings = LevelSettings(
                "Replay",
                GameType.CREATIVE,
                false,
                Difficulty.NORMAL,
                true,
                gameRules,
                worldDataConfiguration
            )
            val packConfig = PackConfig(packRepository, worldDataConfiguration, false, true)
            val initConfig = InitConfig(packConfig, Commands.CommandSelection.DEDICATED, PermissionSet.ALL_PERMISSIONS)
            val worldStem: WorldStem = Util.blockUntilDone { executor ->
                WorldLoader.load(initConfig, { dataLoadContext ->
                    val registry = MappedRegistry(Registries.LEVEL_STEM, Lifecycle.stable()).freeze()
                    val plains = dataLoadContext.datapackWorldgen().lookupOrThrow(Registries.BIOME).get(Biomes.PLAINS).get()
                    val overworld = dataLoadContext.datapackWorldgen().lookupOrThrow(Registries.DIMENSION_TYPE).get(BuiltinDimensionTypes.OVERWORLD).get()
                    val worldDimensions = WorldDimensions(mapOf(LevelStem.OVERWORLD to LevelStem(overworld, EmptyLevelSource(plains))))
                    val complete = worldDimensions.bake(registry)

                    WorldLoader.DataLoadOutput(
                        PrimaryLevelData(
                            levelSettings,
                            WorldOptions(0L, false, false),
                            complete.specialWorldProperty(),
                            complete.lifecycle()
                        ), complete.dimensionsRegistryAccess()
                    )
                }, ::WorldStem, Util.backgroundExecutor(), executor)
            }.get()

            (mc as MinecraftExtension).`room_downloader$startRoomServer`(
                access,
                packRepository,
                worldStem,
                roomPath
            )
        }
    }

    override fun <T : Any> getOrThrow(key: DataResourceStore.Key<T>): T {
        // I hope this is not important, in fabric api for 26.1+ it is implemented by default
        TODO("Not yet implemented")
    }
}

private fun deleteRecursively(file: File) {
    if (file.isDirectory) {
        val contents = file.listFiles()
        if (contents != null) {
            for (subFile in contents) {
                deleteRecursively(subFile)
            }
        }
    }
    file.delete()
}