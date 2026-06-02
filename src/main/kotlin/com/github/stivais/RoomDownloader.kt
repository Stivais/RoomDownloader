package com.github.stivais

import com.github.stivais.roomdownloader.command.CommandRegistry
import com.github.stivais.roomdownloader.editor.RoomEditor
import com.github.stivais.roomdownloader.scan.RoomDownload
import com.github.stivais.roomdownloader.utilities.BlockUtils
import net.fabricmc.api.ClientModInitializer
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.io.File
import java.nio.file.Path

object RoomDownloader : ClientModInitializer {

    val mc get() = Minecraft.getInstance()

    val logger: Logger = LoggerFactory.getLogger("RoomDownloader")

    val outputDirectory: File = File(mc.gameDirectory, "room-output/")

    val completeRoomDir: File = File(outputDirectory, "complete/").apply {
        try {
            if (!exists()) mkdirs()
        } catch (e: Exception) {
            logger.error("Error initializing room output file", e)
        }
    }

    val incompleteRoomDir: File = File(outputDirectory, "incomplete/").apply {
        try {
            if (!exists()) mkdirs()
        } catch (e: Exception) {
            logger.error("Error initializing room output file", e)
        }
    }

    override fun onInitializeClient() {
        RoomEditor.init()
        BlockUtils.init()
        CommandRegistry.registerCommands()
    }

    fun roomsFileMap(complete: Boolean): Map<String, ArrayList<Pair<String, Path>>> {
        val map = linkedMapOf<String, ArrayList<Pair<String, Path>>>(
            "1x1" to arrayListOf(),
            "1x2" to arrayListOf(),
            "1x3" to arrayListOf(),
            "1x4" to arrayListOf(),
            "2x2" to arrayListOf(),
            "L" to arrayListOf(),
        )

        val dir = if (complete) completeRoomDir else incompleteRoomDir
        for (file in dir.listFiles()) {
            val name = file.name
            if (file.isFile && name.endsWith(".json")) {
                val key = name.substringAfter(',').removeSuffix(".json").trim()
                map.getOrPut(key) { arrayListOf() }.add(name.substringBefore(',').trim() to file.toPath())
            }
        }
        return map
    }

    fun modMessage(message: Any?) {
        val text = Component.literal("$message")
        mc.execute { mc.gui.chat.addMessage(text) }
    }
}
