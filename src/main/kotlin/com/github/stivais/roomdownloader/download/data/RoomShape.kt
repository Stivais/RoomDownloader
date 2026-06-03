package com.github.stivais.roomdownloader.download.data

import kotlinx.serialization.Serializable

@Serializable
enum class RoomShape {
    OneByOne,         // Fairy room, doors can vary
    OneByOneEnd,      // A dead end, only one door
    OneByOneCross,    // Four doors
    OneByOneStraight, // Two doors opposite each other
    OneByOneBend,     // Two doors making an L bend
    OneByOneTriple,   // Two opposite with one in the middle

    OneByTwo,
    OneByThree,
    OneByFour,
    TwoByTwo,
    L,

    Invalid;

    fun key(): String {
        return when (this) {
            // no point splitting them
            OneByOne, OneByOneEnd, OneByOneCross, OneByOneStraight, OneByOneBend, OneByOneTriple -> "1x1"
            OneByTwo -> "1x2"
            OneByThree -> "1x3"
            OneByFour -> "1x4"
            TwoByTwo -> "2x2"
            L -> "L"
            Invalid -> throw IllegalArgumentException("Called key() on invalid shape, should've been discarded")
        }
    }

    fun segments(): Int {
        return when (this) {
            OneByOne, OneByOneEnd, OneByOneCross, OneByOneStraight, OneByOneBend, OneByOneTriple -> 1
            OneByTwo -> 2
            OneByThree, L -> 3
            OneByFour, TwoByTwo -> 4
            Invalid -> throw IllegalArgumentException("Called key() on invalid shape, should've been discarded")
        }
    }
}