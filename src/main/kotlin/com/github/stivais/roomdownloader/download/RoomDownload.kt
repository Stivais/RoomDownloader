package com.github.stivais.roomdownloader.download

import com.github.stivais.RoomDownloader.completeRoomDir
import com.github.stivais.RoomDownloader.incompleteRoomDir
import com.github.stivais.RoomDownloader.logger
import com.github.stivais.RoomDownloader.mc
import com.github.stivais.RoomDownloader.modMessage
import com.github.stivais.RoomDownloader.roomsFileMap
import com.github.stivais.roomdownloader.download.data.Connector
import com.github.stivais.roomdownloader.download.data.RoomShape
import com.github.stivais.roomdownloader.download.data.Segment
import com.github.stivais.roomdownloader.utilities.IVec2
import com.github.stivais.roomdownloader.utilities.imgui.imGuiScreen
import imgui.ImGui
import imgui.flag.ImGuiCond
import imgui.flag.ImGuiWindowFlags
import imgui.type.ImBoolean
import imgui.type.ImInt
import imgui.type.ImString
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Blocks
import java.io.File
import java.nio.file.Path

object RoomDownload {

    fun downloadPopup(room: ScannedRoom): Screen {
        val shape = room.shape
        // probably not optimal to get this every time its opened, but its also effort to keep track
        val paths = roomsFileMap(complete = false)[shape.key()]!!

        // no point in giving option to merge if nothing to merge with
        val option = ImInt(if (paths.isEmpty()) 1 else 0)
        val nameInput = ImString(30)
//        val excludeDoors = ImBoolean(true)

        val overwrite = ImBoolean(false)
        var mergeFile: Pair<String, Path>? = null

        return imGuiScreen {
            ImGui.openPopup("Download room")
            val center = ImGui.getMainViewport().center
            ImGui.setNextWindowPos(center.x, center.y, ImGuiCond.Always, 0.5f, 0.5f)

            ImGui.setNextWindowSizeConstraints(300f, 50f, Float.MAX_VALUE, Float.MAX_VALUE)
            val flags = ImGuiWindowFlags.NoMove or ImGuiWindowFlags.NoResize or ImGuiWindowFlags.AlwaysAutoResize
            if (ImGui.beginPopupModal("Download room", flags)) {
                val spacing = ImGui.getStyle().itemSpacingX
                val buttonWidth = (ImGui.getContentRegionAvailX() - spacing) / 2f

                when (option.get()) {
                    0 -> {
                        if (ImGui.button("Download", buttonWidth, 0f)) {
                            option.set(1)
                        }
                        ImGui.sameLine()
                        if (ImGui.button("Merge with", buttonWidth, 0f)) {
                            option.set(2)
                        }
                    }
                    1 -> {
                        // room details
                        ImGui.text("Room shape: ${shape.key()}")
                        ImGui.spacing()

                        ImGui.separator()
                        ImGui.spacing()

                        ImGui.setNextItemWidth(300f)
                        ImGui.inputText("Name", nameInput)
                        ImGui.spacing()

//                        if (room.shape.segments() != 1) {
//                            ImGui.checkbox("Exclude segments with doors", excludeDoors)
//                            ImGui.spacing()
//                        } else {
//                            excludeDoors.set(false)
//                        }

                        val fileName = "${nameInput.get()},${shape.key()}.json"
                        val shouldDisable = nameInput.isEmpty || paths.any { (_, path) -> path.fileName.toString() == fileName }
                        if (shouldDisable) {
                            ImGui.beginDisabled()
                        }

                        if (ImGui.button("Download", buttonWidth, 0f)) {
                            val level = mc.level ?: return@imGuiScreen
                            val saved = room.normalize().toSaved(level, nameInput.get(), true /*excludeDoors.get()*/)

                            val dir = if (saved.segments.size == shape.segments()) {
                                modMessage("Room fully downloaded.")
                                completeRoomDir
                            } else {
                                modMessage("Segments downloaded: ${saved.segments.size}/${shape.segments()}")
                                incompleteRoomDir
                            }

                            File(dir, fileName).writeText(saved.serialize())
                            mc.setScreen(null)
                        }

                        if (shouldDisable) {
                            ImGui.endDisabled()
                        }

                        ImGui.sameLine()
                        if (ImGui.button("Cancel", buttonWidth, 0f)) {
                            mc.setScreen(null)
                        }
                    }
                    2 -> {
                        // compiler complains, since it isn't fully aware that imGuiScreen runs multiple times I think
                        val mFile = mergeFile
                        if (mFile == null) {
                            ImGui.text("Pick room to merge with:")
                            ImGui.spacing()

                            for (pair in paths) {
                                if (ImGui.selectable(pair.first)) {
                                    @Suppress("AssignedValueIsNeverRead")
                                    mergeFile = pair
                                }
                            }
                        } else {
                            val (name, path) = mFile
                            ImGui.text("Merging into $name")
                            ImGui.spacing()

                            ImGui.checkbox("Overwrite", overwrite)
                            ImGui.spacing()

                            if (ImGui.button("Download", buttonWidth, 0f)) {
                                val level = mc.level ?: return@imGuiScreen
                                val file = path.toFile()

                                val newSaved = room.normalize().toSaved(level, "", true)
                                val previous = SavedRoom.deserialize(file.readText())
                                val previousSegmentCount = previous.segments.size
                                previous.mergeFrom(newSaved, overwrite.get())
                                val segmentCount = previous.segments.size

                                if (segmentCount == shape.segments()) {
                                    file.delete()
                                    File(completeRoomDir, path.fileName.toString()).writeText(previous.serialize())
                                    modMessage("Room fully downloaded")
                                } else {
                                    modMessage("Amount of scanned segments added: ${segmentCount - previousSegmentCount}")
                                    modMessage("Segments: $segmentCount/${shape.segments()}")
                                    file.writeText(previous.serialize())
                                }
                                mc.setScreen(null)
                            }
                            ImGui.sameLine()
                            if (ImGui.button("Cancel", buttonWidth, 0f)) {
                                mc.setScreen(null)
                            }
                        }

                    }
                }

                ImGui.endPopup()
            }
        }
    }

    @JvmStatic
    fun downloadRoom() {
        val level = mc.level ?: return
        val player = mc.player ?: return
        val position = player.chunkPosition()
        if (position.x in -13..-1 && position.z in -13..-1) {
            // def could be more optimal
            var closest: IVec2? = null
            var dist = Double.MAX_VALUE

            for (cx in -2 downTo -12 step 2) {
                for (cz in -2 downTo -12 step 2) {
                    val x = (cx * 16) + 7
                    val z = (cz * 16) + 7
                    val newDist = player.distanceToSqr(x.toDouble(), player.y, z.toDouble())
                    if (newDist < dist) {
                        dist = newDist
                        closest = IVec2(cx, cz)
                    }
                }
            }

            val room = scan(level, closest ?: return) ?: return modMessage("Failed to scan room.")

            mc.execute {
                mc.setScreen(downloadPopup(room))
            }
        }
    }

    fun scan(level: ClientLevel, position: IVec2): ScannedRoom? {
        val rowEven = position.x % 2 == 0
        val columnEven = position.z % 2 == 0
        if (!rowEven || !columnEven) return null

        // room/segment core
        val x = (position.x * 16) + 7
        val z = (position.z * 16) + 7
        val tilePosition = (position / 2) + 6

        var max: BlockPos? = null
        var min: BlockPos? = null
        val current = BlockPos.MutableBlockPos()

        for (y in level.maxY - 1 downTo level.minY) {
            current.set(x, y, z)
            val blockState = level.getBlockState(current)
            if (!blockState.isAir && blockState.block !== Blocks.GOLD_BLOCK) {
                max = current.immutable()
                break
            }
        }

        for (y in level.minY until level.maxY) {
            current.set(x, y, z)
            if (!level.getBlockState(current).isAir) {
                min = current.immutable()
                break
            }
        }

        if (max == null || min == null) {
            return null
        }

        val room = ScannedRoom(minY = min.y, height = max.y - min.y)
        scanSegment(level, room, tilePosition)

        if (room.segments.isEmpty()) {
            return null
        }

        room.setShapeAndRotation()
        if (room.shape === RoomShape.Invalid) {
            logger.warn("Failed to scan ${room.segments.size}")
            return null
        }

        return room
    }

    fun scanSegment(level: ClientLevel, room: ScannedRoom, position: IVec2) {
        if (room.segments.containsKey(Segment(position))) {
            return
        }

        val height = room.height
        val min = room.minY
        val max = room.minY + height
        val main = (position - 6) * 32 + 7

        val bp = BlockPos.MutableBlockPos()

        bp.set(main.x, min, main.z)
        if (level.getBlockState(bp).isAir) {
            return
        }

        val segment = Segment(position)
        room.segments[segment] = 0

        // 2x2 center
        bp.set(main.x - 16, max, main.z - 16)
        if (!level.getBlockState(bp).isAir) {
            room.center = position
        }

        var bitmask = 0

        val offsets = listOf(-IVec2.Z, IVec2.X, IVec2.Z, -IVec2.X)
        for (offset in offsets) {
            bitmask = bitmask shl 1

            bp.set(main.x + offset.x * 16, max, main.z + offset.z * 16)
            if (!level.getBlockState(bp).isAir) {
                // without this it doubles them up, since hashcode isn't same
                if (offset.x >= 0 && offset.z >= 0) {
                    room.connectors.add(Connector(position, position + offset))
                }
                scanSegment(level, room, position + offset)
            } else {
                bp.set(main.x + offset.x * 16, 66, main.z + offset.z * 16)
                if (!level.getBlockState(bp).isAir) {
                    bitmask = bitmask or 1
                }
            }
        }

        room.segments[segment] = bitmask
    }
}

