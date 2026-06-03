package com.github.stivais.roomdownloader.editor

import com.github.stivais.roomdownloader.RoomDownloader.mc
import com.github.stivais.roomdownloader.RoomDownloader.roomsFileMap
import com.github.stivais.roomdownloader.command.CommandRegistry.commodore
import com.github.stivais.roomdownloader.download.data.RoomRotation
import com.github.stivais.roomdownloader.editor.secrets.*
import com.github.stivais.roomdownloader.utilities.imgui.imGuiScreen
import com.github.stivais.roomdownloader.utilities.render.Renderer.drawBoxFilled
import com.github.stivais.roomdownloader.utilities.render.Renderer.drawBoxOutline
import imgui.ImGui
import imgui.flag.ImGuiCond
import imgui.flag.ImGuiWindowFlags
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.network.chat.Component
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.ClipBlockStateContext
import java.awt.Color
import java.nio.file.Path

object RoomEditor {

    var sentHelpMessage: Boolean = false

    fun openEditor(path: Path) {
        mc.level?.disconnect(Component.empty())
        getInstance()?.halt(true)
        mc.setScreen(TitleScreen())
        RoomServer.startServer(path)
    }

    @JvmStatic
    fun getInstance(): RoomServer? {
        return mc.singleplayerServer as? RoomServer
    }

    @JvmStatic
    fun openRoomSelector() {
        val map = roomsFileMap(true)

        mc.setScreen(imGuiScreen {
            val center = ImGui.getMainViewport().center
            ImGui.setNextWindowPos(center.x, center.y, ImGuiCond.Always, 0.5f, 0.5f)
            ImGui.setNextWindowSizeConstraints(400f, 100f, Float.MAX_VALUE, Float.MAX_VALUE)
            val flags = ImGuiWindowFlags.NoCollapse or ImGuiWindowFlags.AlwaysAutoResize or ImGuiWindowFlags.NoMove

            ImGui.begin("Select a room", flags)

            for ((shape, paths) in map) {
                if (ImGui.collapsingHeader(shape)) {
                    if (paths.isEmpty()) {
                        ImGui.text("No rooms found.")
                    }
                    for ((name, path) in paths) {
                        if (ImGui.selectable(name)) {
                            openEditor(path)
                        }
                    }
                }
            }

            ImGui.end()
        })
    }

    fun init() {
        commodore("addsecret") {
            literal("bat").runs {
                val editor = getInstance() ?: return@runs
                val player = mc.player ?: return@runs
                val position = player.blockPosition().offset(200, 0, 200)
                editor.secrets[position] = Bat(position)
            }
            literal("chest").runs {
                val editor = getInstance() ?: return@runs
                val player = mc.player ?: return@runs
                val position = player.blockPosition().offset(200, 0, 200)
                editor.secrets[position] = Chest(RoomRotation.None, position)
            }
            literal("essence").runs {
                val editor = getInstance() ?: return@runs
                val player = mc.player ?: return@runs
                val position = player.blockPosition().offset(200, 0, 200)
                editor.secrets[position] = Essence(rotation = 0, position)
            }
            literal("item").runs {
                val editor = getInstance() ?: return@runs
                val player = mc.player ?: return@runs
                val position = player.blockPosition().offset(200, 0, 200)
                editor.secrets[position] = Item(position)
            }
        }

        WorldRenderEvents.BEFORE_ENTITIES.register { context ->
            val editor = getInstance() ?: return@register
            val matrices = context.matrices()
            val cam = context.gameRenderer().mainCamera.position()

            for (secret in editor.secrets.values) {
                matrices.pushPose()
                matrices.translate(
                    secret.position.x - cam.x - 200f,
                    secret.position.y - cam.y,
                    secret.position.z - cam.z - 200f,
                )

                secret.render(context)

                drawBoxOutline(
                    context,
                    color = Color.GREEN,
                    lineWidth = 2f
                )

                when (val condition = secret.spawnCondition) {
                    is SpawnCondition.EnterArea -> {
                        val w = condition.width / 2f
                        val h = condition.height / 2f

                        drawBoxFilled(
                            context,
                            -w, -h, -w,
                            w, h, w,
                            color = Color(0, 255, 0, 50)
                        )
                    }
                    else -> {}
                }

                matrices.popPose()
            }
        }
    }

    @JvmStatic
    fun onRightClick(): Boolean {
        val editor = getInstance() ?: return false
        val player = mc.player ?: return false
        val start = player.eyePosition
        val end = start.add(player.forward.multiply(10.0, 10.0, 10.0))

        // maybe not let right-clicking through wall, but then again its convenient
        val context = ClipBlockStateContext(start, end) {
            false
        }

        return BlockGetter.traverseBlocks(
            context.from, context.to, context, { _, position ->
                val secret = editor.getSecret(position)
                if (secret != null) {
                    mc.setScreen(secret.edit())
                    true
                } else null
            }
        ) {
            false
        }
    }
}

