package com.github.stivais.roomdownloader.command

import com.github.stivais.commodore.Commodore
import com.github.stivais.commodore.nodes.LiteralNode
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback

object CommandRegistry {

    private val commands: ArrayList<Commodore> = arrayListOf()

    fun registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            for (command in commands) {
                command.register(dispatcher)
            }
        }
    }

    fun commodore(vararg name: String, block: LiteralNode.() -> Unit) {
        commands.add(Commodore(*name) { block() })
    }
}