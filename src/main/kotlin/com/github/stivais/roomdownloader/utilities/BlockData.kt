package com.github.stivais.roomdownloader.utilities

import com.github.stivais.roomdownloader.download.data.RoomRotation
import com.google.common.collect.ImmutableMultimap
import com.mojang.authlib.GameProfile
import com.mojang.authlib.properties.Property
import com.mojang.authlib.properties.PropertyMap
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.element
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*
import net.minecraft.commands.arguments.blocks.BlockStateParser
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponentPatch
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.component.ResolvableProfile
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.SkullBlockEntity
import net.minecraft.world.level.block.state.BlockState
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.*
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.io.encoding.Base64

@Serializable(with = BlockData.Serializer::class)
data class BlockData(
    val blocks: ByteBuffer,
    // should probably use some form of palette, since hypixel often reuses skulls
    val skulls: Map<BlockPos, SkullTexture>
) {

    data class SkullTexture(val texture: String, val signature: String)

    fun pasteArea(
        level: Level,
        worldMin: BlockPos,
        worldMax: BlockPos,
    ) {
        val sizeX = worldMax.x - worldMin.x + 1
        val sizeY = worldMax.y - worldMin.y + 1
        val sizeZ = worldMax.z - worldMin.z + 1

        val (buffer, skullMap) = this
        buffer.rewind()

        for (y in 0 until sizeY) {
            for (z in 0 until sizeZ) {
                for (x in 0 until sizeX) {
                    val id = buffer.getInt()
                    val state = ID_TO_BLOCK_STATE.getOrNull(id) ?: continue

                    val worldPos = BlockPos(worldMin.x + x, worldMin.y + y, worldMin.z + z)
                    val chunk = level.getChunkAt(worldPos)
                    chunk.setBlockState(worldPos, state, 512)

                    val skullData = skullMap[BlockPos(x, y, z)]
                    if (skullData != null) {
                        val props = ImmutableMultimap.of(
                            "textures",
                            Property("textures", skullData.texture, skullData.signature.ifEmpty { null })
                        )

                        val gameProfile = GameProfile(UUID.randomUUID(), "", PropertyMap(props))
                        val profile = ResolvableProfile.createResolved(gameProfile)

                        val map = DataComponentMap.builder()
                            .set(DataComponents.PROFILE, profile)
                            .build()
                        val patch = DataComponentPatch.builder()
                            .set(DataComponents.PROFILE, profile)
                            .build()

                        val be = level.getBlockEntity(worldPos)
                        if (be is SkullBlockEntity) be.applyComponents(map, patch)
                    }
                }
            }
        }
    }

    companion object {
        val ID_TO_BLOCK_STATE: ArrayList<BlockState> = arrayListOf()
        val BLOCK_STATE_TO_ID: HashMap<String, Int> = HashMap()

        fun init() {
            for (block in BuiltInRegistries.BLOCK) {
                for (state in block.stateDefinition.possibleStates) {
                    val key = BlockStateParser.serialize(state)
                    val id = ID_TO_BLOCK_STATE.size
                    BLOCK_STATE_TO_ID[key] = id
                    ID_TO_BLOCK_STATE.add(state)
                }
            }
        }


        fun fromArea(
            level: Level,
            min: BlockPos,
            max: BlockPos,
            rotation: RoomRotation,
        ): BlockData {
            val sizeX = max.x - min.x + 1
            val sizeY = max.y - min.y + 1
            val sizeZ = max.z - min.z + 1

            val (outSizeX, outSizeZ) = when (rotation) {
                RoomRotation.None, RoomRotation.Clockwise180 -> IVec2(sizeX, sizeZ)
                RoomRotation.Clockwise90, RoomRotation.CounterClockwise90 -> IVec2(sizeZ, sizeX)
            }

            val buffer = ByteBuffer.allocate(outSizeX * sizeY * outSizeZ * Int.SIZE_BYTES)
            val skullMap = hashMapOf<BlockPos, SkullTexture>()

            for (y in 0 until sizeY) {
                for (z in 0 until outSizeZ) {
                    for (x in 0 until outSizeX) {

                        val (srcX, srcZ) = when (rotation) {
                            RoomRotation.None -> IVec2(x, z)
                            RoomRotation.Clockwise90 -> IVec2(z, outSizeX - 1 - x)
                            RoomRotation.Clockwise180 -> IVec2(outSizeX - 1 - x, outSizeZ - 1 - z)
                            RoomRotation.CounterClockwise90 -> IVec2(outSizeZ - 1 - z, x)
                        }

                        val worldPos = BlockPos(min.x + srcX, min.y + y, min.z + srcZ)
                        val state = level.getBlockState(worldPos).rotate(rotation.toMC())
                        val id = BLOCK_STATE_TO_ID[BlockStateParser.serialize(state)] ?: 0
                        buffer.putInt(id)

                        val be = level.getBlockEntity(worldPos)
                        if (be is SkullBlockEntity) {
                            val profile = be.ownerProfile
                            if (profile != null) {
                                val texProp = profile.partialProfile().properties["textures"].firstOrNull()
                                if (texProp != null) {
                                    skullMap[BlockPos(x, y, z)] = SkullTexture(
                                        texture = texProp.value,
                                        signature = texProp.signature ?: ""
                                    )
                                }
                            }
                        }
                    }
                }
            }

            buffer.flip()
            return BlockData(buffer, skullMap)
        }
    }

    object Serializer : KSerializer<BlockData> {

        override val descriptor = buildClassSerialDescriptor("BlockData") {
            element<String>("blocks")
            element<Map<String, JsonElement>>("skulls")
        }

        override fun serialize(encoder: Encoder, value: BlockData) {
            require(encoder is JsonEncoder)

            val json = buildJsonObject {
                put("blocks", value.blocks.serialize())

                putJsonObject("skulls") {
                    value.skulls.forEach { (pos, skull) ->
                        put("${pos.x},${pos.y},${pos.z}", buildJsonObject {
                            put("texture", skull.texture)
                            put("signature", skull.signature)
                        })
                    }
                }
            }

            encoder.encodeJsonElement(json)
        }

        override fun deserialize(decoder: Decoder): BlockData {
            require(decoder is JsonDecoder)

            val obj = decoder.decodeJsonElement().jsonObject

            val blocks = obj["blocks"]!!.jsonPrimitive.content.toByteBuffer()
            val skulls = obj["skulls"]!!.jsonObject
                .mapKeys { (key, _) ->
                    val (x, y, z) = key.split(',', limit = 3).map(String::toInt)
                    BlockPos(x, y, z)
                }
                .mapValues { (_, value) ->
                    val skull = value.jsonObject
                    SkullTexture(
                        texture = skull["texture"]!!.jsonPrimitive.content,
                        signature = skull["signature"]!!.jsonPrimitive.content
                    )
                }

            return BlockData(blocks, skulls)
        }
    }
}

private fun ByteBuffer.serialize(): String {
    val bytes = ByteArray(remaining())
    asReadOnlyBuffer().get(bytes)
    val compressed = ByteArrayOutputStream().also { s -> GZIPOutputStream(s).use { it.write(bytes) } }.toByteArray()
    return Base64.encode(compressed)
}

private fun String.toByteBuffer(): ByteBuffer {
    val compressed = Base64.decode(this)
    val decompressed = GZIPInputStream(compressed.inputStream()).use { it.readBytes() }
    return ByteBuffer.wrap(decompressed)
}