package com.github.stivais.roomdownloader.download.data

import com.github.stivais.roomdownloader.utilities.IVec2
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = Segment.Serializer::class)
data class Segment(
    var position: IVec2
) {
    object Serializer : KSerializer<Segment> {
        override val descriptor = IVec2.Serializer.descriptor
        override fun serialize(encoder: Encoder, value: Segment) = IVec2.Serializer.serialize(encoder, value.position)
        override fun deserialize(decoder: Decoder): Segment = Segment(IVec2.Serializer.deserialize(decoder))
    }
}