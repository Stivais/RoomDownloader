package com.github.stivais.roomdownloader.editor.secrets

import com.github.stivais.roomdownloader.RoomDownloader.mc
import com.github.stivais.roomdownloader.editor.RoomEditor.getInstance
import com.github.stivais.roomdownloader.utilities.imgui.imGuiScreen
import com.github.stivais.roomdownloader.utilities.imgui.intInput
import com.github.stivais.roomdownloader.utilities.imgui.slider
import com.github.stivais.roomdownloader.utilities.imgui.spacedSeparator
import imgui.ImGui
import imgui.flag.ImGuiWindowFlags
import imgui.type.ImInt
import kotlinx.serialization.Contextual
import kotlinx.serialization.KSerializer
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import net.minecraft.core.BlockPos

@Serializable
sealed class Secret {

    @Contextual
    abstract var position: BlockPos

    var spawnCondition: SpawnCondition = SpawnCondition.EnterRoom

    open fun renderSettings() {}

    abstract fun render(context: WorldRenderContext)

    fun edit() = imGuiScreen {
        // shouldn't be accessible outside either way
        val editor = getInstance() ?: return@imGuiScreen

        val flags = ImGuiWindowFlags.NoCollapse or ImGuiWindowFlags.NoResize
        ImGui.setNextWindowSize(370f, 0f)
        if (ImGui.begin("Edit Secret", flags)) {
            val new = BlockPos(
                intInput("X", position.x),
                intInput("Y", position.y, min = 0, max = 255),
                intInput("Z", position.z),
            )

            if (new != position) {
                val secret = editor.secrets.remove(position) ?: throw IllegalStateException("tried moving secret that isn't assigned to the room")
                position = new
                editor.secrets[new] = secret
            }

            spacedSeparator()

            val selected = ImInt(if (spawnCondition === SpawnCondition.EnterRoom) 0 else 1)
            ImGui.setNextItemWidth(200f)
            if (ImGui.combo("Spawn condition", selected, arrayOf("Enter Room", "Enter Area"))) {
                spawnCondition = SpawnCondition.fromInt(selected.get())
            }

            when (val s = spawnCondition) {
                is SpawnCondition.EnterArea -> {
                    s.width = slider("Width", s.width)
                    s.height = slider("Height", s.height)
                }
                else -> {}
            }

            renderSettings()

            spacedSeparator()
            if (ImGui.button("Delete")) {
                mc.setScreen(null)
                getInstance()?.secrets?.remove(position)
            }
        }
        ImGui.end()
    }

    object Serializer: KSerializer<List<Secret>> by ListSerializer(PolymorphicSerializer(Secret::class) as KSerializer<Secret>)
}