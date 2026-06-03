package com.github.stivais.roomdownloader.editor.secrets

import com.github.stivais.roomdownloader.RoomDownloader.mc
import com.github.stivais.roomdownloader.download.data.RoomRotation
import com.github.stivais.roomdownloader.utilities.imgui.spacedSeparator
import imgui.ImGui
import imgui.type.ImInt
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import net.minecraft.client.renderer.blockentity.state.ChestRenderState
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.entity.ChestBlockEntity

@Serializable
@SerialName("chest")
class Chest(var rotation: RoomRotation, @Contextual override var position: BlockPos) : Secret() {

    override fun renderSettings() {
        spacedSeparator()

        val selected = ImInt(rotation.ordinal)
        ImGui.setNextItemWidth(200f)
        if (ImGui.combo("Rotation", selected, arrayOf("North", "East", "South", "West"))) {
            rotation = RoomRotation.entries[selected.get()]
        }
    }

    override fun render(context: WorldRenderContext) {
        // maybe simpler way
        val renderer = mc.blockEntityRenderDispatcher.getRenderer<ChestBlockEntity, ChestRenderState>(blockEntity) ?: return
        val renderState = renderer.createRenderState()
        renderer.extractRenderState(blockEntity, renderState, context.gameRenderer().mainCamera.partialTickTime, context.gameRenderer().mainCamera.position(), null)

        renderState.angle = when (rotation) {
            RoomRotation.None -> 180f
            RoomRotation.Clockwise90 -> 270f
            RoomRotation.Clockwise180 -> 0f
            RoomRotation.CounterClockwise90 -> 90f
        }

        mc.blockEntityRenderDispatcher.submit(
            renderState,
            context.matrices(),
            context.commandQueue(),
            context.worldState().cameraRenderState
        )
    }

    companion object {
        private val blockEntity =  BlockEntityType.CHEST.create(BlockPos.ZERO, Blocks.CHEST.defaultBlockState())
    }
}