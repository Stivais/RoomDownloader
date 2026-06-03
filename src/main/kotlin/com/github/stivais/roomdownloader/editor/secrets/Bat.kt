package com.github.stivais.roomdownloader.editor.secrets

import com.github.stivais.roomdownloader.RoomDownloader.mc
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.ambient.Bat as BatEntity

@Serializable
@SerialName("bat")
class Bat(@Contextual override var position: BlockPos) : Secret() {

    override fun render(context: WorldRenderContext) {
        val batEntity = BatEntity(EntityType.BAT, mc.level!!)
        val renderer = mc.entityRenderDispatcher.getRenderer(batEntity)
        val renderState = renderer.createRenderState(batEntity, 1.0f)
        renderState.lightCoords = 15728880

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