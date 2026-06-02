package com.github.stivais.roomdownloader.download

import com.github.stivais.roomdownloader.download.data.Connector
import com.github.stivais.roomdownloader.download.data.RoomRotation
import com.github.stivais.roomdownloader.download.data.RoomShape
import com.github.stivais.roomdownloader.download.data.Segment
import com.github.stivais.roomdownloader.utilities.IVec2
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class ScannedRoom(
    val minY: Int,
    val height: Int,

    val segments: HashMap<Segment, Int> = hashMapOf(),
    val connectors: HashSet<Connector> = hashSetOf(),

    // only one can exist and for only 2x2s, position is top left segment
    var center: IVec2? = null,

    var shape: RoomShape = RoomShape.Invalid,
    var rotation: RoomRotation = RoomRotation.None,
) {
    fun setShapeAndRotation() {
        val segmentAmount = segments.size
        assert(segmentAmount in 1..4) { "Invalid amount of segments for this room." }

        var minX = Int.MAX_VALUE
        var minZ = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var maxZ = Int.MIN_VALUE

        for ((segment, _) in segments) {
            minX = min(minX, segment.position.x)
            minZ = min(minZ, segment.position.z)
            maxX = max(maxX, segment.position.x)
            maxZ = max(maxZ, segment.position.z)
        }

        val length = (maxX - minX) + 1
        val height = (maxZ - minZ) + 1

        when (segmentAmount) {
            1 -> {
                val bitmask = segments.values.first()
                val (shape, rotation) = when (bitmask) {
                    // doors on all side
                    0b1111 -> RoomShape.OneByOneCross to RoomRotation.None
                    // dead ends
                    0b1000 -> RoomShape.OneByOneEnd to RoomRotation.None
                    0b0100 -> RoomShape.OneByOneEnd to RoomRotation.Clockwise90
                    0b0010 -> RoomShape.OneByOneEnd to RoomRotation.Clockwise180
                    0b0001 -> RoomShape.OneByOneEnd to RoomRotation.CounterClockwise90
                    // opposite doors
                    0b0101 -> RoomShape.OneByOneStraight to RoomRotation.None
                    0b1010 -> RoomShape.OneByOneStraight to RoomRotation.Clockwise90
                    // l bend
                    0b0011 -> RoomShape.OneByOneBend to RoomRotation.None
                    0b1001 -> RoomShape.OneByOneBend to RoomRotation.Clockwise90
                    0b1100 -> RoomShape.OneByOneBend to RoomRotation.Clockwise180
                    0b0110 -> RoomShape.OneByOneBend to RoomRotation.CounterClockwise90
                    // triple door
                    0b1011 -> RoomShape.OneByOneTriple to RoomRotation.None
                    0b1101 -> RoomShape.OneByOneTriple to RoomRotation.Clockwise90
                    0b1110 -> RoomShape.OneByOneTriple to RoomRotation.Clockwise180
                    0b0111 -> RoomShape.OneByOneTriple to RoomRotation.CounterClockwise90
                    else -> RoomShape.OneByOne to RoomRotation.None
                }
                this.shape = shape
                this.rotation = rotation
            }
            2 -> {
                shape = RoomShape.OneByTwo
                if (length == 1) RoomRotation.None else RoomRotation.CounterClockwise90
            }
            3 -> {
                if (length == 2 && height == 2) {
                    shape = RoomShape.L

                    val (corner) = segments.keys.first { (a) ->
                        segments.keys.all { (b) ->
                            abs(a.x - b.x) + abs(a.z - b.z) <= 1
                        }
                    }

                    rotation = when (corner) {
                        IVec2(minX, minZ) -> RoomRotation.Clockwise90
                        IVec2(maxX, minZ) -> RoomRotation.Clockwise180
                        IVec2(maxX, maxZ) -> RoomRotation.CounterClockwise90
                        else               -> RoomRotation.None
                    }
                } else {
                    shape = RoomShape.OneByThree
                    if (length == 1) RoomRotation.None else RoomRotation.CounterClockwise90
                }
            }
            4 -> {
                if (length == 2 && height == 2) {
                    RoomRotation.None
                    shape = RoomShape.TwoByTwo
                } else {
                    rotation = if (length == 1) RoomRotation.None else RoomRotation.CounterClockwise90
                    shape = RoomShape.OneByFour
                }
            }
        }
    }

    fun normalize(): NormalizedRoom {
        val min = IVec2(
            x = segments.keys.minOf { it.position.x },
            z = segments.keys.minOf { it.position.z }
        )

        val segments = segments.keys.associateBy { Segment(it.position - min) }
        val connectors = connectors.associateBy { Connector(it.a - min, it.b - min) }

        if (rotation !== RoomRotation.None) {
            val reverse = rotation.reverse()

            var newMin = IVec2(Int.MAX_VALUE, Int.MAX_VALUE)
            for ((segment, _) in segments) {
                segment.position = segment.position.rotate(reverse)
                newMin = IVec2(min(newMin.x, segment.position.x), min(newMin.z, segment.position.z))
            }
            for ((segment, _) in segments) {
                segment.position -= newMin
            }

            for ((connector, _) in connectors) {
                connector.a = connector.a.rotate(reverse) - newMin
                connector.b = connector.b.rotate(reverse) - newMin
            }
        }

        return NormalizedRoom(segments, connectors, center?.minus(min), this)
    }
}