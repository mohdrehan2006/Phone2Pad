package com.mohdrehan.phone2pad

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/** Console-neutral control positions shared by the PlayStation and Xbox layouts. */
enum class ControllerButton {
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    LEFT_SHOULDER,
    RIGHT_SHOULDER,
    L3,
    R3,
    FACE_TOP,
    FACE_RIGHT,
    FACE_BOTTOM,
    FACE_LEFT,
    VIEW,
    MENU,
    GUIDE,
    SHARE,
    KEYBOARD,
    SETTINGS
}

/**
 * Local controller state for rendering and touch verification.
 * No events leave the device in this milestone.
 */
class ControllerInputState(private val preferences: SharedPreferences) {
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
    var hapticsEnabled by mutableStateOf(preferences.getBoolean(PREFERENCE_HAPTICS, true))
        private set
    var clickSoundsEnabled by mutableStateOf(preferences.getBoolean(PREFERENCE_CLICK_SOUNDS, false))
        private set
    var stickDeadZone by mutableFloatStateOf(preferences.getFloat(PREFERENCE_STICK_DEAD_ZONE, 0.08f))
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

    fun updateHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
        preferences.edit().putBoolean(PREFERENCE_HAPTICS, enabled).apply()
    }

    fun updateClickSoundsEnabled(enabled: Boolean) {
        clickSoundsEnabled = enabled
        preferences.edit().putBoolean(PREFERENCE_CLICK_SOUNDS, enabled).apply()
    }

    fun updateStickDeadZone(value: Float) {
        stickDeadZone = value.coerceIn(0f, 0.3f)
        preferences.edit().putFloat(PREFERENCE_STICK_DEAD_ZONE, stickDeadZone).apply()
    }

    fun setDirectionalButtons(buttons: Set<ControllerButton>) {
        DIRECTIONAL_BUTTONS.forEach { button ->
            if (button in buttons) {
                pressedButtons[button] = true
            } else {
                pressedButtons.remove(button)
            }
        }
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

private val DIRECTIONAL_BUTTONS = setOf(
    ControllerButton.DPAD_UP,
    ControllerButton.DPAD_DOWN,
    ControllerButton.DPAD_LEFT,
    ControllerButton.DPAD_RIGHT
)

private const val PREFERENCE_HAPTICS = "controller_haptics_enabled"
private const val PREFERENCE_CLICK_SOUNDS = "controller_click_sounds_enabled"
private const val PREFERENCE_STICK_DEAD_ZONE = "controller_stick_dead_zone"
