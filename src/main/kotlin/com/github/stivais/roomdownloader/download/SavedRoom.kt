package com.github.stivais.roomdownloader.download

import com.github.stivais.roomdownloader.download.data.Connector
import com.github.stivais.roomdownloader.download.data.RoomShape
import com.github.stivais.roomdownloader.download.data.Segment
import com.github.stivais.roomdownloader.editor.secrets.*
import com.github.stivais.roomdownloader.utilities.BlockData
import com.github.stivais.roomdownloader.utilities.BlockPosSerializer
import com.github.stivais.roomdownloader.utilities.IVec2
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import net.minecraft.core.BlockPos

@Serializable
data class Center(val position: IVec2, val blocks: BlockData)

@Serializable
data class SavedRoom(
    val name: String,
    val shape: RoomShape,
    val min: Int,
    val height: Int,
    val segments: MutableMap<Segment, BlockData>,
    val connectors: MutableMap<Connector, BlockData>,
    val center: Center?,

    // editor specific
    @Serializable(with = Secret.Serializer::class)
    var secrets: List<Secret>?,
) {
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

    fun serialize(): String {
        return json.encodeToString(this)
    }

    companion object {
        private val json = Json {
            prettyPrint = true
            serializersModule = SerializersModule {
                contextual(BlockPos::class, BlockPosSerializer)
                polymorphic(Secret::class) {
                    subclass(Bat::class, Bat.serializer())
                    subclass(Chest::class, Chest.serializer())
                    subclass(Item::class, Item.serializer())
                    subclass(Essence::class, Essence.serializer())
                }
                polymorphic(SpawnCondition::class) {
                    subclass(SpawnCondition.EnterRoom::class, SpawnCondition.EnterRoom.serializer())
                    subclass(SpawnCondition.EnterArea::class, SpawnCondition.EnterArea.serializer())
                }
            }
            explicitNulls = false
        }

        fun deserialize(string: String): SavedRoom {
            return json.decodeFromString(string)
        }
    }
}