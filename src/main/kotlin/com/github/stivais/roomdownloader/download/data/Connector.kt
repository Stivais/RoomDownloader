package com.github.stivais.roomdownloader.download.data

import com.github.stivais.roomdownloader.utilities.IVec2
import kotlin.math.min

data class Connector(var a: IVec2, var b: IVec2) {
    fun minPosition(): IVec2 {
        return IVec2(min(a.x, b.x), min(a.z, b.z))
    }
    fun axisHorizontal(): Boolean {
        return a.x != b.x
    }
}
