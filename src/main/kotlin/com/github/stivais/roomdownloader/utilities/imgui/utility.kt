package com.github.stivais.roomdownloader.utilities.imgui

import imgui.ImGui
import imgui.type.ImInt

fun slider(label: String, input: Int): Int {
    ImGui.setNextItemWidth(200f)
    val h = intArrayOf(input)
    ImGui.sliderInt(label, h, 0, 30)
    return h[0]
}

fun intInput(label: String, inValue: Int, min: Int = 0, max: Int = 64): Int {
    var out = inValue
    val size = ImGui.getFrameHeight()
    val ms = ImInt(out)

    ImGui.setNextItemWidth(200f)
    if (ImGui.inputInt("##$label input", ms, 0, 0)) {
        out = ms.get().coerceIn(min, max)
    }

    ImGui.sameLine()
    val cantGoLess = out == min
    if (cantGoLess) ImGui.beginDisabled()
    if (ImGui.button("-##$label reduce", size, size)) {
        out = maxOf(min, out - 1)
    }
    if (cantGoLess) ImGui.endDisabled()

    ImGui.sameLine()
    val cantGoMore = out == max
    if (cantGoMore) ImGui.beginDisabled()
    if (ImGui.button("+##$label increase", size, size)) {
        out = minOf(max, out + 1)
    }
    if (cantGoMore) ImGui.endDisabled()

    ImGui.sameLine()
    ImGui.alignTextToFramePadding()
    ImGui.text(label)

    return out
}

fun spacedSeparator() {
    ImGui.spacing()
    ImGui.separator()
    ImGui.spacing()
}