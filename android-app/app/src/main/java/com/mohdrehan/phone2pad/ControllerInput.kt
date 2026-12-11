package com.mohdrehan.phone2pad

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/** Buttons represented by the PlayStation touch surface in the current milestone. */
enum class ControllerButton {
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    L1,
    R1,
    L3,
    R3,
    TRIANGLE,
    CIRCLE,
    CROSS,
    SQUARE,
    SHARE,
    OPTIONS,
    PLAYSTATION,
    KEYBOARD,
    SETTINGS
}

/**
 * Local controller state for rendering and touch verification.
 * No events leave the device in this milestone.
 */
class ControllerInputState {
    val pressedButtons = mutableStateMapOf<ControllerButton, Boolean>()

    var leftStickValue by mutableStateOf(Offset.Zero)
        private set
    var rightStickValue by mutableStateOf(Offset.Zero)
        private set
    var leftTriggerValue by mutableFloatStateOf(0f)
        private set
    var rightTriggerValue by mutableFloatStateOf(0f)
        private set
    var activeTouchPoints by mutableIntStateOf(0)
        private set
    var lastTouchpadGesture by mutableStateOf("Touchpad idle")
        private set

    fun setButton(button: ControllerButton, isPressed: Boolean) {
        if (isPressed) {
            pressedButtons[button] = true
        } else {
            pressedButtons.remove(button)
        }
    }

    fun setLeftStick(value: Offset) {
        leftStickValue = value
    }

    fun setRightStick(value: Offset) {
        rightStickValue = value
    }

    fun setLeftTrigger(value: Float) {
        leftTriggerValue = value.coerceIn(0f, 1f)
    }

    fun setRightTrigger(value: Float) {
        rightTriggerValue = value.coerceIn(0f, 1f)
    }

    fun setTouchpad(points: Int, gesture: String? = null) {
        activeTouchPoints = points.coerceAtLeast(0)
        if (gesture != null) lastTouchpadGesture = gesture
    }

    fun releaseAll() {
        pressedButtons.clear()
        leftStickValue = Offset.Zero
        rightStickValue = Offset.Zero
        leftTriggerValue = 0f
        rightTriggerValue = 0f
        activeTouchPoints = 0
    }
}
