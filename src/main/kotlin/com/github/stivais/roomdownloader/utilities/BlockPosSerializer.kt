package com.github.stivais.roomdownloader.utilities

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import net.minecraft.core.BlockPos

object BlockPosSerializer : KSerializer<BlockPos> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BlockPos", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: BlockPos) {
        encoder.encodeString("${value.x},${value.y},${value.z}")
    }

    override fun deserialize(decoder: Decoder): BlockPos {
        val (x, y, z) = decoder.decodeString().split(',')
        return BlockPos(x.toInt(), y.toInt(), z.toInt())
    }
}
