package com.github.stivais.roomdownloader.download.data

import kotlinx.serialization.Serializable
import net.minecraft.world.level.block.Rotation

@Serializable
enum class RoomRotation {
    None,
    Clockwise90,
    Clockwise180,
    CounterClockwise90;

    // rotation needed to rotate back to RoomRotation.None
    fun reverse(): RoomRotation {
        return when (this) {
            None -> None
            Clockwise90 -> CounterClockwise90
            Clockwise180 -> Clockwise180
            CounterClockwise90 -> Clockwise90
        }
    }

    fun toMC(): Rotation {
        return when (this) {
            None -> Rotation.NONE
            Clockwise90 -> Rotation.CLOCKWISE_90
            Clockwise180 -> Rotation.CLOCKWISE_180
            CounterClockwise90 -> Rotation.COUNTERCLOCKWISE_90
        }
    }

    override fun toString(): String {
        return when (this) {
            None -> "No rotation"
            Clockwise90 -> "Clockwise 90"
            Clockwise180 -> "Clockwise 180"
            CounterClockwise90 -> "Counterclockwise 90"
        }
    }
}