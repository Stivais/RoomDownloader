package com.github.stivais.roomdownloader.utilities.imgui

import com.mojang.blaze3d.opengl.GlDevice
import com.mojang.blaze3d.opengl.GlStateManager
import com.mojang.blaze3d.opengl.GlTexture
import com.mojang.blaze3d.systems.RenderSystem
import imgui.*
import imgui.extension.implot.ImPlot
import imgui.flag.ImGuiConfigFlags
import imgui.gl3.ImGuiImplGl3
import imgui.glfw.ImGuiImplGlfw
import net.minecraft.client.Minecraft
import org.lwjgl.glfw.GLFW
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL30
import org.lwjgl.opengl.GL30C
import java.io.IOException
import java.io.UncheckedIOException

// based on: https://github.com/florianreuth/fabric-imgui-example-mod/blob/1.21.11/src/main/java/de/florianreuth/imguiexample/imgui/ImGuiImpl.java#L29
object ImGuiImplementation {

    private val imGuiImplGlfw: ImGuiImplGlfw = ImGuiImplGlfw()
    private val imGuiImplGl3: ImGuiImplGl3 = ImGuiImplGl3()

    private var glyphRanges: ShortArray? = null

    @JvmStatic
    fun create(handle: Long) {
        ImGui.createContext()
        ImPlot.createContext()

        val data: ImGuiIO = ImGui.getIO()
        data.iniFilename = "test.ini"

        val font: ImFont = loadFont("/assets/room-downloader/fonts/Inter_18pt-Regular.ttf", 22f)
        ImGui.getIO().fonts.build()
        data.fontDefault = font

        data.configFlags = ImGuiConfigFlags.DockingEnable

        // In case you want to enable Viewports on Windows, replace the line above with this one:
        //data.setConfigFlags(ImGuiConfigFlags.DockingEnable | ImGuiConfigFlags.ViewportsEnable);
        imGuiImplGlfw.init(handle, true)
        imGuiImplGl3.init()
    }

    @JvmStatic
    fun dispose() {
        imGuiImplGl3.shutdown()
        imGuiImplGlfw.shutdown()

        ImPlot.destroyContext()
        ImGui.destroyContext()
    }

    @JvmStatic
    fun beginImGuiRendering() {
        // Minecraft will not bind the framebuffer unless it is needed, so do it manually and hope Vulcan never gets real:tm:
        val framebuffer = Minecraft.getInstance().mainRenderTarget
        GlStateManager._glBindFramebuffer(
            GL30C.GL_FRAMEBUFFER,
            (framebuffer.getColorTexture() as GlTexture).getFbo(
                (RenderSystem.getDevice() as GlDevice).directStateAccess(),
                null
            )
        )
        GL11C.glViewport(0, 0, framebuffer.width, framebuffer.height)

        imGuiImplGl3.newFrame()
        imGuiImplGlfw.newFrame() // Handle keyboard and mouse interactions
        ImGui.newFrame()
    }

    @JvmStatic
    fun endImGuiRendering() {
        ImGui.render()
        imGuiImplGl3.renderDrawData(ImGui.getDrawData())

        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0)

        if (ImGui.getIO().hasConfigFlags(ImGuiConfigFlags.ViewportsEnable)) {
            val pointer = GLFW.glfwGetCurrentContext()
            ImGui.updatePlatformWindows()
            ImGui.renderPlatformWindowsDefault()

            GLFW.glfwMakeContextCurrent(pointer)
        }
    }

    @JvmStatic
    fun clearInputs() {
        val io: ImGuiIO = ImGui.getIO()
        io.clearInputKeys()
        io.clearInputMouse()
        io.clearEventsQueue()
    }

    private fun loadFont(path: String, pixels: Float): ImFont {
        if (glyphRanges == null) {
            val rangesBuilder = ImFontGlyphRangesBuilder()
            rangesBuilder.addRanges(ImGui.getIO().fonts.glyphRangesDefault)
            glyphRanges = rangesBuilder.buildRanges()
        }

        val config = ImFontConfig()
        config.glyphRanges = glyphRanges

        try {
            val fontData = checkNotNull(ImGuiImplementation::class.java.getResourceAsStream(path)) {
                "Resource not found: $path"
            }.readBytes()
            return ImGui.getIO().fonts.addFontFromMemoryTTF(fontData, pixels, config)
        } catch (e: IOException) {
            throw UncheckedIOException("Failed to load font from path: $path", e)
        } finally {
            config.destroy()
        }
    }
}