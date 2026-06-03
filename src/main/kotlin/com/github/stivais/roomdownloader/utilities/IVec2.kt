package com.github.stivais.roomdownloader.utilities

import com.github.stivais.roomdownloader.download.data.RoomRotation
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@JvmInline
@Serializable(with = IVec2.Serializer::class)
value class IVec2 private constructor(val data: Long) {

    constructor(x: Int, z: Int) : this(
        (z.toLong() shl 32) or (x.toLong() and 0xFFFF_FFFFL)
    )

    inline val x: Int
        get() = data.toInt()


    inline val z: Int
        get() = (data shr 32).toInt()

    operator fun component1(): Int {
        return x
    }

    operator fun component2(): Int {
        return z
    }

    operator fun plus(rhs: Int): IVec2 {
        return IVec2(x + rhs, z + rhs)
    }

    operator fun minus(rhs: Int): IVec2 {
        return IVec2(x - rhs, z - rhs)
    }

    operator fun times(rhs: Int): IVec2 {
        return IVec2(x * rhs, z * rhs)
    }

    operator fun div(rhs: Int): IVec2 {
        return IVec2(x / rhs, z / rhs)
    }

    operator fun plus(rhs: IVec2): IVec2 {
        return IVec2(x + rhs.x, z + rhs.z)
    }

    operator fun minus(rhs: IVec2): IVec2 {
        return IVec2(x - rhs.x, z - rhs.z)
    }

    operator fun times(rhs: IVec2): IVec2 {
        return IVec2(x * rhs.x, z * rhs.z)
    }

    operator fun div(rhs: IVec2): IVec2 {
        return IVec2(x / rhs.x, z / rhs.z)
    }

    operator fun unaryMinus(): IVec2 {
        return IVec2(-x, -z)
    }

    override fun toString(): String {
        return "IVec2(x=$x, z=$z)"
    }

    fun flip(): IVec2 {
        return IVec2(z, x)
    }

    fun rotate(rotation: RoomRotation): IVec2 {
        return when (rotation) {
            RoomRotation.None -> this
            RoomRotation.Clockwise90 -> this.flip() * IVec2(-1, 1)
            RoomRotation.Clockwise180 -> this * IVec2(-1, -1)
            RoomRotation.CounterClockwise90 -> this.flip() * IVec2(1, -1)
        }
    }

    companion object {
        val X: IVec2 = IVec2(1, 0)
        val Z: IVec2 = IVec2(0, 1)
    }

    object Serializer : KSerializer<IVec2> {

        override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("IVec2", PrimitiveKind.STRING)

        override fun serialize(encoder: Encoder, value: IVec2) {
            encoder.encodeString("${value.x},${value.z}")
        }

        override fun deserialize(decoder: Decoder): IVec2 {
            val (x, z) = decoder.decodeString().split(',')
            return IVec2(x.toInt(), z.toInt())
        }
    }
}

