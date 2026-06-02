package com.github.stivais.roomdownloader.utilities.imgui

import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

inline fun imGuiScreen(crossinline render: () -> Unit): Screen {
    return object : Screen(Component.empty()), ImGuiScreen {
        override fun render() {
            render()
        }
    }
}

interface ImGuiScreen {
    fun render()
}