package com.github.stivais.roomdownloader.utilities.render

import net.minecraft.client.renderer.rendertype.LayeringTransform
import net.minecraft.client.renderer.rendertype.OutputTarget
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType

object CustomRenderType {

    val LINES: RenderType = RenderType.create(
        "lines",
        RenderSetup.builder(CustomRenderPipeline.LINES)
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
            .createRenderSetup()
    )

    val QUADS: RenderType = RenderType.create(
        "quads",
        RenderSetup.builder(CustomRenderPipeline.QUADS)
            .createRenderSetup()
    )

}