package com.github.stivais.roomdownloader.editor

import com.github.stivais.RoomDownloader.mc
import com.github.stivais.RoomDownloader.roomsFileMap
import com.github.stivais.roomdownloader.download.RoomDownload.scan
import com.github.stivais.roomdownloader.download.data.Segment
import com.github.stivais.roomdownloader.utilities.IVec2
import com.github.stivais.roomdownloader.utilities.imgui.imGuiScreen
import imgui.ImGui
import imgui.flag.ImGuiCond
import imgui.flag.ImGuiWindowFlags
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import java.nio.file.Path
import kotlin.io.path.writeText

object RoomEditor {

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

    @JvmStatic
    fun onSaveButtonPress() {
        mc.setScreen(null)
        // button only appears when in a room server, but if it somehow leaks IDK bro
        val server = roomServer() ?: return
        val level = mc.level ?: return
        val scan = scan(level, IVec2(-12, -12)) ?: return
        val saved = scan.normalize().toSaved(level, server.room.name, true)
        server.roomPath.writeText(saved.serialize())
    }

    fun init() {
        // scuffed workaround, but if u don't do this the player spawns on the roof
        ServerPlayConnectionEvents.JOIN.register { handler, _, server ->
            if (server !is RoomServer) {
                return@register
            }

            // pointless to spawn in empty world
            if (server.room.segments.isEmpty()) {
                handler.disconnect(Component.literal("World is empty"))
            }

            val level = server.level() ?: return@register

            val spawnOptions = arrayListOf<Pair<IVec2, Float>>()
            for ((segment, _) in server.room.segments) {
                val center = (segment.position - 6) * 32 + 7

                val directions = listOf(
                    IVec2(0, -1) to 0f,
                    IVec2(1, 0) to 90f,
                    IVec2(0, 1) to 180f,
                    IVec2(-1, 0) to -90f,
                )

                for ((offset, yaw) in directions) {
                    if (!server.room.segments.containsKey(Segment(segment.position + offset))) {
                        // fallback, mainly for 1x1s
                        val targetSpawnPos = center + offset * 11

                        val block1 = level.getBlockState(BlockPos(targetSpawnPos.x, 69, targetSpawnPos.z)).isAir
                        val block2 = level.getBlockState(BlockPos(targetSpawnPos.x, 70, targetSpawnPos.z)).isAir
                        if (block1 && block2) spawnOptions.add(targetSpawnPos to yaw)
                    }
                }
            }
            val (spawn, yaw) = spawnOptions.random()
            handler.player.connection.teleport(spawn.x.toDouble() + 0.5, 69.0, spawn.z.toDouble() + 0.5, yaw, 0f)
        }
    }

    fun openEditor(path: Path) {
        mc.level?.disconnect(Component.empty())
        roomServer()?.halt(true)
        mc.setScreen(TitleScreen())
        RoomServer.startServer(path)
    }

    fun roomServer(): RoomServer? {
        return mc.singleplayerServer as? RoomServer
    }
}

