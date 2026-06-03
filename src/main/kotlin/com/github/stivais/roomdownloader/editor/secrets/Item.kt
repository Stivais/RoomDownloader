package com.github.stivais.roomdownloader.editor.secrets

import com.github.stivais.roomdownloader.RoomDownloader.mc
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

@Serializable
@SerialName("item")
class Item(@Contextual override var position: BlockPos) : Secret() {

    override fun render(context: WorldRenderContext) {
        val itemEntity = ItemEntity(EntityType.ITEM, mc.level!!)
        itemEntity.item = ItemStack(Items.ENDER_PEARL)
        val renderer = mc.entityRenderDispatcher.getRenderer(itemEntity)
        val renderState = renderer.createRenderState(itemEntity, 1.0f) as ItemEntityRenderState
        renderState.lightCoords = 15728880
        renderState.bobOffset = 0f

        mc.entityRenderDispatcher.submit(
            renderState,
            context.worldState().cameraRenderState,
            0.5,
            0.0,
            0.5,
            context.matrices(),
            context.commandQueue()
        )
    }
}