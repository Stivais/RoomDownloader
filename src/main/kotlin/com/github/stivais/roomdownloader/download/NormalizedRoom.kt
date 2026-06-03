package com.github.stivais.roomdownloader.download

import com.github.stivais.roomdownloader.download.data.Connector
import com.github.stivais.roomdownloader.download.data.Segment
import com.github.stivais.roomdownloader.utilities.BlockData
import com.github.stivais.roomdownloader.utilities.IVec2
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

data class NormalizedRoom(
    val segments: Map<Segment, Segment>,
    val connectors: Map<Connector, Connector>,
    val center: IVec2?,
    val original: ScannedRoom,
) {
    fun toSaved(level: Level, name: String, ignoreDoors: Boolean): SavedRoom {
        val savedSegments: HashMap<Segment, BlockData> = hashMapOf()
        val savedConnectors: HashMap<Connector, BlockData> = hashMapOf()
        var savedCenter: Center? = null

        val shape = original.shape
        val reverse = original.rotation.reverse()
        val minY = original.minY
        val maxY = original.minY + original.height

        for ((segment, original) in segments) {
            val doors = this.original.segments[original]
            if (ignoreDoors && doors != 0 && shape.segments() != 1) {
                continue
            }

            val segmentCenter = (original.position - 6) * 32 + 7
            val min = BlockPos(segmentCenter.x - 15, minY, segmentCenter.z - 15)
            val max = BlockPos(segmentCenter.x + 15, maxY, segmentCenter.z + 15)
            val data = BlockData.fromArea(level, min, max, reverse)
            savedSegments[segment] = data
        }

        for ((connector, original) in connectors) {
            val offset = if (original.axisHorizontal()) IVec2(1, 0) else IVec2(0, 1)
            val flipped = offset.flip()
            val connectorCenter = (original.minPosition() - 6) * 32 + 7 + (offset * 16)
            val min = BlockPos(connectorCenter.x - flipped.x * 15, minY, connectorCenter.z - flipped.z * 15)
            val max = BlockPos(connectorCenter.x + flipped.x * 15, maxY, connectorCenter.z + flipped.z * 15)
            val data = BlockData.fromArea(level, min, max, reverse)
            savedConnectors[connector] = data
        }

        original.center?.let { position ->
            val (x, z) = (position - 6) * 32 - 9
            val min = BlockPos(x, minY, z)
            val max = BlockPos(x, maxY, z)
            savedCenter = Center(center!!, BlockData.fromArea(level, min, max, reverse))
        }

        return SavedRoom(
            name,
            shape = original.shape,
            min = minY,
            height = original.height,
            segments = savedSegments,
            connectors = savedConnectors,
            center = savedCenter,
            secrets = null
        )
    }
}