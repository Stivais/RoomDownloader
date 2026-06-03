package com.github.stivais.roomdownloader.download.data

import com.github.stivais.roomdownloader.utilities.IVec2
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.math.min

@Serializable(with = Connector.Serializer::class)
data class Connector(var a: IVec2, var b: IVec2) {

    fun minPosition(): IVec2 {
        return IVec2(min(a.x, b.x), min(a.z, b.z))
    }

    fun axisHorizontal(): Boolean {
        return a.x != b.x
    }

    object Serializer : KSerializer<Connector> {

        override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("Connector", PrimitiveKind.STRING)

        override fun serialize(encoder: Encoder, value: Connector) {
            encoder.encodeString("${value.a.x},${value.a.z}->${value.b.x},${value.b.z}")
        }

        override fun deserialize(decoder: Decoder): Connector {
            val text = decoder.decodeString()
            val (left, right) = text.split("->")
            val (ax, az) = left.split(",").map(String::toInt)
            val (bx, bz) = right.split(",").map(String::toInt)
            return Connector(
                IVec2(ax, az),
                IVec2(bx, bz)
            )
        }
    }
}

