package com.github.stivais.roomdownloader.editor.secrets

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface SpawnCondition {

    @Serializable
    @SerialName("enter_room")
    data object EnterRoom : SpawnCondition

    @Serializable
    @SerialName("enter_area")
    data class EnterArea(var width: Int, var height: Int) : SpawnCondition

    companion object {
        fun fromInt(value: Int): SpawnCondition {
            return if (value == 0) EnterRoom else EnterArea(10, 10)
        }
    }
}