package com.github.stivais.roomdownloader.utilities.render

import com.github.stivais.roomdownloader.utilities.render.CustomRenderType.LINES
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexFormat
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import org.joml.Matrix4f
import java.awt.Color

object Renderer {

    fun drawBoxOutline(
        context: WorldRenderContext,
        x1: Float = 0f, y1: Float = 0f, z1: Float = 0f,
        x2: Float = 1f, y2: Float = 1f, z2: Float = 1f,
        color: Color, 
        lineWidth: Float = 1f
    ) {
        if (color.alpha == 0) return
        val matrices = context.matrices()
        val positionMatrix: Matrix4f = matrices.last().pose()
        val normalMatrix = matrices.last()
        val tessellator = Tesselator.getInstance()
        outlineBox(tessellator, positionMatrix, normalMatrix, x1, y1, z1, x2, y2, z2, color.rgb, lineWidth)
    }

    private fun outlineBox(tessellator: Tesselator, positionMatrix: Matrix4f, normalMatrix: PoseStack.Pose, x1: Float = 0f, y1: Float = 0f, z1: Float = 0f, x2: Float = 1f, y2: Float = 1f, z2: Float = 1f, color: Int, lineWidth: Float) {
        val bufferBuilder = tessellator.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)

        bufferBuilder.addVertex(positionMatrix, x1, y1, z1).setColor(color).setNormal(normalMatrix,1f,0f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z1).setColor(color).setNormal(normalMatrix,1f,0f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z1).setColor(color).setNormal(normalMatrix,0f,0f,1f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z2).setColor(color).setNormal(normalMatrix,0f,0f,1f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z2).setColor(color).setNormal(normalMatrix,-1f,0f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y1, z2).setColor(color).setNormal(normalMatrix,-1f,0f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y1, z2).setColor(color).setNormal(normalMatrix,0f,0f,-1f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y1, z1).setColor(color).setNormal(normalMatrix,0f,0f,-1f).setLineWidth(lineWidth)

        bufferBuilder.addVertex(positionMatrix, x1, y2, z1).setColor(color).setNormal(normalMatrix,1f,0f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z1).setColor(color).setNormal(normalMatrix,1f,0f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z1).setColor(color).setNormal(normalMatrix,0f,0f,1f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z2).setColor(color).setNormal(normalMatrix,0f,0f,1f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z2).setColor(color).setNormal(normalMatrix,-1f,0f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z2).setColor(color).setNormal(normalMatrix,-1f,0f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z2).setColor(color).setNormal(normalMatrix,0f,0f,-1f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z1).setColor(color).setNormal(normalMatrix,0f,0f,-1f).setLineWidth(lineWidth)

        bufferBuilder.addVertex(positionMatrix, x1, y1, z1).setColor(color).setNormal(normalMatrix,0f,1f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z1).setColor(color).setNormal(normalMatrix,0f,1f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z1).setColor(color).setNormal(normalMatrix,0f,1f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z1).setColor(color).setNormal(normalMatrix,0f,1f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y1, z2).setColor(color).setNormal(normalMatrix,0f,1f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z2).setColor(color).setNormal(normalMatrix,0f,1f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z2).setColor(color).setNormal(normalMatrix,0f,1f,0f).setLineWidth(lineWidth)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z2).setColor(color).setNormal(normalMatrix, 0f,1f,0f).setLineWidth(lineWidth)

        val builtBuffer = bufferBuilder.buildOrThrow()
        val type = LINES
        type.draw(builtBuffer)
    }

    fun drawBoxFilled(
        context: WorldRenderContext,
        x1: Float = 0f, y1: Float = 0f, z1: Float = 0f,
        x2: Float = 1f, y2: Float = 1f, z2: Float = 1f,
        color: Color,
    ) {
        if (color.alpha == 0) return
        val matrices = context.matrices()
        val positionMatrix: Matrix4f = matrices.last().pose()
        val tessellator = Tesselator.getInstance()
        filledBox(tessellator, positionMatrix, x1, y1, z1, x2, y2, z2, color.rgb)
    }

    private fun filledBox(
        tessellator: Tesselator, 
        positionMatrix: Matrix4f,
        x1: Float = 0f, y1: Float = 0f, z1: Float = 0f,
        x2: Float = 1f, y2: Float = 1f, z2: Float = 1f,
        color: Int
    ) {
        val bufferBuilder = tessellator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR)

        bufferBuilder.addVertex(positionMatrix, x1, y1, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x1, y1, z2).setColor(color)

        bufferBuilder.addVertex(positionMatrix, x1, y2, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z2).setColor(color)

        bufferBuilder.addVertex(positionMatrix, x1, y1, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x1, y1, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z1).setColor(color)

        bufferBuilder.addVertex(positionMatrix, x2, y1, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z1).setColor(color)

        bufferBuilder.addVertex(positionMatrix, x1, y1, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z1).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z1).setColor(color)

        bufferBuilder.addVertex(positionMatrix, x1, y1, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y1, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x2, y2, z2).setColor(color)
        bufferBuilder.addVertex(positionMatrix, x1, y2, z2).setColor(color)

        val builtBuffer = bufferBuilder.buildOrThrow()
        val type = CustomRenderType.QUADS
        type.draw(builtBuffer)
    }

}