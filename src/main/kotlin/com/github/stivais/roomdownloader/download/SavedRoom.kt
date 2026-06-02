package com.github.stivais.roomdownloader.download

import com.github.stivais.roomdownloader.download.data.Connector
import com.github.stivais.roomdownloader.download.data.RoomShape
import com.github.stivais.roomdownloader.download.data.Segment
import com.github.stivais.roomdownloader.utilities.BlockData
import com.github.stivais.roomdownloader.utilities.IVec2
import com.github.stivais.roomdownloader.utilities.SkullData
import kotlinx.serialization.json.*
import net.minecraft.core.BlockPos
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.io.encoding.Base64

data class SavedRoom(
    val name: String,
    val shape: RoomShape,
    val min: Int,
    val height: Int,
    val segments: MutableMap<Segment, BlockData>,
    val connectors: MutableMap<Connector, BlockData>,
    val center: Pair<IVec2, BlockData>?
) {
    fun serialize(): String {
        return buildJsonObject {
            put("name", name)
            put("shape", shape.name)
            put("min", min)
            put("height", height)
            putJsonObject("segments") {
                segments.forEach { (segment, blockData) ->
                    putJsonObject("${segment.position.x},${segment.position.z}") {
                        put("blocks", blockData.blocks.toBase64())
                        putJsonObject("skulls") {
                            blockData.skulls.forEach { (skullPosition, skull) ->
                                put("${skullPosition.x},${skullPosition.y},${skullPosition.z}", buildJsonObject {
                                    put("texture", skull.texture)
                                    put("signature", skull.signature)
                                })
                            }
                        }
                    }
                }
            }
            putJsonObject("connectors") {
                connectors.forEach { (pair, blockData) ->
                    putJsonObject("${pair.a.x},${pair.a.z}->${pair.b.x},${pair.b.z}")  {
                        put("blocks", blockData.blocks.toBase64())
                        putJsonObject("skulls") {
                            blockData.skulls.forEach { (skullPosition, skull) ->
                                put("${skullPosition.x},${skullPosition.y},${skullPosition.z}", buildJsonObject {
                                    put("texture", skull.texture)
                                    put("signature", skull.signature)
                                })
                            }
                        }
                    }
                }
            }
            center?.let { (position, blockData) ->
                putJsonObject("center") {
                    put("position", "${position.x},${position.z}")
                    put("blocks", blockData.blocks.toBase64())
                    putJsonObject("skulls") {
                        blockData.skulls.forEach { (skullPosition, skull) ->
                            put("${skullPosition.x},${skullPosition.y},${skullPosition.z}", buildJsonObject {
                                put("texture", skull.texture)
                                put("signature", skull.signature)
                            })
                        }
                    }
                }
            }
        }.toString()
    }

    fun mergeFrom(other: SavedRoom, overwrite: Boolean) {
        for ((segment, blockData) in other.segments) {
            if (!segments.contains(segment) || overwrite) {
                segments[segment] = blockData
            }
        }
        if (overwrite) {
            for ((connector, blockData) in other.connectors) {
                connectors[connector] = blockData
            }
        }
    }

    companion object {
        fun deserialize(string: String): SavedRoom {
            val json = Json.parseToJsonElement(string).jsonObject

            return SavedRoom(
                name = json["name"]!!.jsonPrimitive.content,
                shape = RoomShape.valueOf(json["shape"]!!.jsonPrimitive.content),
                min = json["min"]!!.jsonPrimitive.int,
                height = json["height"]!!.jsonPrimitive.int,
                segments = json["segments"]!!.jsonObject.entries.associate { (key, value) ->
                    val (x, z) = key.split(",").map { it.toInt() }
                    val segObj = value.jsonObject
                    val buf = segObj["blocks"]!!.jsonPrimitive.content.toByteBuffer()
                    val skullMap = segObj["skulls"]!!.jsonObject.entries.associate { (sk, sv) ->
                        val (sx, sy, sz) = sk.split(",").map { it.toInt() }
                        val obj = sv.jsonObject
                        BlockPos(sx, sy, sz) to SkullData(
                            texture = obj["texture"]!!.jsonPrimitive.content,
                            signature = obj["signature"]!!.jsonPrimitive.content
                        )
                    }
                    Segment(IVec2(x, z)) to BlockData(buf, skullMap)
                } as MutableMap,
                connectors = json["connectors"]!!.jsonObject.entries.associate { (key, value) ->
                    val (from, to) = key.split("->")
                    val (fx, fz) = from.split(",").map { it.toInt() }
                    val (tx, tz) = to.split(",").map { it.toInt() }
                    val connObj = value.jsonObject

                    val buf = connObj["blocks"]!!.jsonPrimitive.content.toByteBuffer()

                    val skullMap = connObj["skulls"]!!.jsonObject.entries.associate { (sk, sv) ->
                        val (sx, sy, sz) = sk.split(",").map { it.toInt() }
                        val obj = sv.jsonObject

                        BlockPos(sx, sy, sz) to SkullData(
                            texture = obj["texture"]!!.jsonPrimitive.content,
                            signature = obj["signature"]!!.jsonPrimitive.content
                        )
                    }
                    Connector(IVec2(fx, fz), IVec2(tx, tz)) to BlockData(buf, skullMap)
                } as MutableMap,
                center = json["center"]?.jsonObject?.let { centerObj ->
                    val (cx, cz) = centerObj["position"]!!.jsonPrimitive.content.split(",").map { it.toInt() }
                    val buf = centerObj["blocks"]!!.jsonPrimitive.content.toByteBuffer()
                    val skullMap = centerObj["skulls"]!!.jsonObject.entries.associate { (sk, sv) ->
                        val (sx, sy, sz) = sk.split(",").map { it.toInt() }
                        val obj = sv.jsonObject
                        BlockPos(sx, sy, sz) to SkullData(
                            texture = obj["texture"]!!.jsonPrimitive.content,
                            signature = obj["signature"]!!.jsonPrimitive.content
                        )
                    }
                    IVec2(cx, cz) to BlockData(buf, skullMap)
                }
            )
        }
    }
}

private fun ByteBuffer.toBase64(): String {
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