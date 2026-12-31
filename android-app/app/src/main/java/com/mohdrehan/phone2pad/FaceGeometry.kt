package com.mohdrehan.phone2pad

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot

/** The cardinal zones are single face buttons; the four diagonal zones are adjacent pairs. */
internal object FaceGeometry {
    const val BUTTON_FRACTION = .39f
    const val BUTTON_DISTANCE = .30f
    const val COMBO_DISTANCE = .255f
    const val COMBO_FRACTION = .115f

    fun buttons(x: Float, y: Float, width: Float, height: Float): Set<ControllerButton> {
        if (width <= 0f || height <= 0f || !x.isFinite() || !y.isFinite() ||
            x !in 0f..width || y !in 0f..height) return emptySet()
        val dx = x / width - .5f
        val dy = y / height - .5f
        val top = ControllerButton.FACE_TOP
        val right = ControllerButton.FACE_RIGHT
        val bottom = ControllerButton.FACE_BOTTOM
        val left = ControllerButton.FACE_LEFT
        // A visible single button always wins over the surrounding diagonal sector.
        val radius = BUTTON_FRACTION / 2f
        if (hypot(dx, dy + BUTTON_DISTANCE) <= radius) return setOf(top)
        if (hypot(dx - BUTTON_DISTANCE, dy) <= radius) return setOf(right)
        if (hypot(dx, dy - BUTTON_DISTANCE) <= radius) return setOf(bottom)
        if (hypot(dx + BUTTON_DISTANCE, dy) <= radius) return setOf(left)
        if (hypot(dx, dy) < .095f) return emptySet()
        val sector = Math.floorMod(floor((atan2(dy, dx) + PI / 8) / (PI / 4)).toInt(), 8)
        return when (sector) {
            0 -> setOf(right)
            1 -> setOf(right, bottom)
            2 -> setOf(bottom)
            3 -> setOf(bottom, left)
            4 -> setOf(left)
            5 -> setOf(left, top)
            6 -> setOf(top)
            else -> setOf(top, right)
        }
    }
}
