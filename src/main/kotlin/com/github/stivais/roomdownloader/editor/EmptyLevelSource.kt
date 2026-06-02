package com.github.stivais.roomdownloader.editor

import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.BlockPos
import net.minecraft.core.Holder
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.WorldGenRegion
import net.minecraft.world.level.LevelHeightAccessor
import net.minecraft.world.level.NoiseColumn
import net.minecraft.world.level.StructureManager
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.biome.BiomeManager
import net.minecraft.world.level.biome.Biomes
import net.minecraft.world.level.biome.FixedBiomeSource
import net.minecraft.world.level.chunk.ChunkAccess
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.levelgen.RandomState
import net.minecraft.world.level.levelgen.blending.Blender
import java.util.concurrent.CompletableFuture
import java.util.function.Function

class EmptyLevelSource(reference: Holder.Reference<Biome>) : ChunkGenerator(FixedBiomeSource(reference)) {

    companion object {
        val CODEC: MapCodec<EmptyLevelSource> = RecordCodecBuilder.mapCodec { instance ->
            instance.group(
                RegistryOps.retrieveElement(Biomes.PLAINS)
            ).apply(instance, instance.stable(Function { reference -> EmptyLevelSource(reference) }))
        }
    }

    override fun codec(): MapCodec<out ChunkGenerator> {
        return CODEC
    }

    override fun applyCarvers(
        worldGenRegion: WorldGenRegion,
        l: Long,
        randomState: RandomState,
        biomeManager: BiomeManager,
        structureManager: StructureManager,
        chunkAccess: ChunkAccess
    ) {
    }

    override fun buildSurface(
        worldGenRegion: WorldGenRegion,
        structureManager: StructureManager,
        randomState: RandomState,
        chunkAccess: ChunkAccess
    ) {
    }

    override fun applyBiomeDecoration(
        worldGenLevel: WorldGenLevel, chunkAccess: ChunkAccess, structureManager: StructureManager
    ) {
    }

    override fun fillFromNoise(
        blender: Blender, randomState: RandomState, structureManager: StructureManager, chunkAccess: ChunkAccess
    ): CompletableFuture<ChunkAccess> {
        return CompletableFuture.completedFuture(chunkAccess)
    }

    override fun getBaseHeight(
        i: Int, j: Int, types: Heightmap.Types, levelHeightAccessor: LevelHeightAccessor, randomState: RandomState
    ): Int {
        return 0
    }

    override fun getBaseColumn(
        i: Int, j: Int, levelHeightAccessor: LevelHeightAccessor, randomState: RandomState
    ): NoiseColumn {
        return NoiseColumn(0, arrayOf())
    }

    override fun addDebugScreenInfo(list: MutableList<String>, randomState: RandomState, blockPos: BlockPos) {
    }

    override fun spawnOriginalMobs(worldGenRegion: WorldGenRegion) {
    }

    override fun getMinY(): Int {
        return 0
    }

    override fun getGenDepth(): Int {
        return 384
    }

    override fun getSeaLevel(): Int {
        return 63
    }
}