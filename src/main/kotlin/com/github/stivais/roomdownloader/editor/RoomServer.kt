package com.github.stivais.roomdownloader.editor

import com.github.stivais.MinecraftExtension
import com.github.stivais.roomdownloader.RoomDownloader.mc
import com.github.stivais.roomdownloader.RoomDownloader.modMessage
import com.github.stivais.roomdownloader.download.RoomDownload.scan
import com.github.stivais.roomdownloader.download.SavedRoom
import com.github.stivais.roomdownloader.download.data.Segment
import com.github.stivais.roomdownloader.editor.secrets.Secret
import com.github.stivais.roomdownloader.utilities.IVec2
import com.mojang.serialization.Lifecycle
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.fabric.api.resource.v1.DataResourceStore
import net.minecraft.client.Minecraft
import net.minecraft.client.server.IntegratedServer
import net.minecraft.commands.Commands
import net.minecraft.core.BlockPos
import net.minecraft.core.MappedRegistry
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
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
import kotlin.io.path.writeText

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
    val secrets: HashMap<BlockPos, Secret> = hashMapOf()

    init {
        val file = roomPath.toFile()
        if (!file.exists()) throw IllegalStateException("Loaded into a Room Editor, but no room file was found.")
        room = SavedRoom.deserialize(file.readText())

        for (secret in room.secrets ?: emptyList()) {
            secrets[secret.position] = secret
        }
    }

    fun save() {
        // using level() instead of mc.level does not get skull textures
        val level = mc.level ?: return
        val scanned = scan(level, IVec2(-12, -12)) ?: return
        val saved = scanned.normalize().toSaved(level, room.name, true)

        saved.secrets = secrets.map { (_, secret) ->
            secret
        }

        roomPath.writeText(saved.serialize())
    }

    fun getSecret(worldPosition: BlockPos): Secret? {
        return secrets[worldPosition.offset(200, 0, 200)]
    }

    override fun initServer(): Boolean {
        if (!super.initServer()) return false
        val level = level() ?: return false
        level.noSave = true

        val minY = room.min
        val maxY = room.min + room.height

        for ((segment, blockData) in room.segments) {
            val center = (segment.position - 6) * 32 + 7
            val min = BlockPos(center.x - 15, minY, center.z - 15)
            val max = BlockPos(center.x + 15, maxY, center.z + 15)
            blockData.pasteArea(level, min, max)
        }
        for ((connector, blockData) in room.connectors) {
            val offset = if (connector.axisHorizontal()) IVec2.X else IVec2.Z
            val flipped = offset.flip()

            val center = (connector.minPosition() - 6) * 32 + 7 + (offset * 16)
            val min = BlockPos(center.x - flipped.x * 15, minY, center.z - flipped.z * 15)
            val max = BlockPos(center.x + flipped.x * 15, maxY, center.z + flipped.z * 15)
            blockData.pasteArea(level, min, max)
        }

        room.center?.let { (position, blockData) ->
            val (x, z) = (position - 6) * 32 - 9
            val min = BlockPos(x, minY, z)
            val max = BlockPos(x, maxY, z)
            blockData.pasteArea(level, min, max)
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

        init {
            // scuffed workaround, but if u don't do this the player spawns on the roof
            ServerPlayConnectionEvents.JOIN.register { handler, _, server ->
                if (server !is RoomServer) {
                    return@register
                }

                // pointless to spawn in empty world
                if (server.room.segments.isEmpty()) {
                    handler.disconnect(Component.literal("World is empty"))
                }

                val level = server.level() ?: return@register

                val spawnOptions = arrayListOf<Pair<IVec2, Float>>()
                for ((segment, _) in server.room.segments) {
                    val center = (segment.position - 6) * 32 + 7

                    val directions = listOf(
                        IVec2(0, -1) to 0f,
                        IVec2(1, 0) to 90f,
                        IVec2(0, 1) to 180f,
                        IVec2(-1, 0) to -90f,
                    )

                    for ((offset, yaw) in directions) {
                        if (!server.room.segments.containsKey(Segment(segment.position + offset))) {
                            // fallback, mainly for 1x1s
                            val targetSpawnPos = center + offset * 11

                            val block1 = level.getBlockState(BlockPos(targetSpawnPos.x, 69, targetSpawnPos.z)).isAir
                            val block2 = level.getBlockState(BlockPos(targetSpawnPos.x, 70, targetSpawnPos.z)).isAir
                            if (block1 && block2) spawnOptions.add(targetSpawnPos to yaw)
                        }
                    }
                }
                val (spawn, yaw) = spawnOptions.random()
                handler.player.connection.teleport(spawn.x.toDouble() + 0.5, 69.0, spawn.z.toDouble() + 0.5, yaw, 0f)

                // usage message
                if (!RoomEditor.sentHelpMessage) {
                    RoomEditor.sentHelpMessage = true
                    modMessage("Commands:")
                    modMessage("- /addsecret")
                    modMessage("")
                    modMessage("Right click on secrets to configure them")
                    modMessage("Make sure to save changes inside the pause menu.")
                    modMessage("(This includes changes to blocks)")
                }
            }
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