package com.mohdrehan.phone2pad

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot

internal object DPadGeometry {
    const val SEGMENT_FRACTION = 0.29f
    const val SEGMENT_DISTANCE = 0.32f

    /** Eight symmetric sectors; neutral in the center and outside the touch target. */
    fun directions(x: Float, y: Float, width: Float, height: Float): Set<ControllerButton> {
        if (width <= 0f || height <= 0f || !x.isFinite() || !y.isFinite() ||
            x !in 0f..width || y !in 0f..height) return emptySet()
        val dx = (x - width / 2f) / (width / 2f)
        val dy = (y - height / 2f) / (height / 2f)
        if (hypot(dx, dy) < 0.22f) return emptySet()
        // floor, not toInt(): truncating negative angles shifts the upper sectors.
        val sector = Math.floorMod(floor((atan2(dy, dx) + PI / 8) / (PI / 4)).toInt(), 8)
        val up = ControllerButton.DPAD_UP
        val down = ControllerButton.DPAD_DOWN
        val left = ControllerButton.DPAD_LEFT
        val right = ControllerButton.DPAD_RIGHT
        return when (sector) {
            0 -> setOf(right)
            1 -> setOf(right, down)
            2 -> setOf(down)
            3 -> setOf(down, left)
            4 -> setOf(left)
            5 -> setOf(left, up)
            6 -> setOf(up)
            else -> setOf(up, right)
        }
    }
}
