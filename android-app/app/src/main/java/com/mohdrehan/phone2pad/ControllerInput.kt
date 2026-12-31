package com.mohdrehan.phone2pad

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
 * A listener receives immutable full states after local input changes.
 */
class ControllerInputState(private val preferences: SharedPreferences) {
    val pressedButtons = mutableStateMapOf<ControllerButton, Boolean>()
    var editing by mutableStateOf(false)
        private set
    var suspended by mutableStateOf(false)
        private set
    fun updateSuspended(enabled: Boolean) {
        if (suspended == enabled) return
        suspended = enabled
        releaseAll()
    }
    fun updateEditing(enabled: Boolean) {
        releaseAll()
        editing = enabled
    }
    var onSnapshot: ((InputSnapshot) -> Unit)? = null
    var tilt = Offset.Zero
        private set

    fun snapshot() = InputSnapshot(
        pressedButtons.filterValues { it }.keys.toSet(),
        leftStickValue.x, leftStickValue.y, rightStickValue.x, rightStickValue.y,
        leftTriggerValue, rightTriggerValue, tilt.x, tilt.y
    )
    private fun publish() = onSnapshot?.invoke(snapshot())
    fun setTilt(value: Offset) {
        if (editing || suspended) return
        tilt = Offset(value.x.coerceIn(-1f, 1f), value.y.coerceIn(-1f, 1f))
        publish()
    }

    var leftStickValue by mutableStateOf(Offset.Zero)
        private set
    var rightStickValue by mutableStateOf(Offset.Zero)
        private set
    var leftTriggerValue by mutableFloatStateOf(0f)
        private set
    var rightTriggerValue by mutableFloatStateOf(0f)
        private set
    var hapticsEnabled by mutableStateOf(preferences.getBoolean(PREFERENCE_HAPTICS, true))
        private set
    var clickSoundsEnabled by mutableStateOf(preferences.getBoolean(PREFERENCE_CLICK_SOUNDS, false))
        private set
    var motionEnabled by mutableStateOf(false)
        private set
    fun updateMotionEnabled(enabled: Boolean) {
        motionEnabled = enabled
        if (!enabled) setTilt(Offset.Zero)
    }
    var stickDeadZone by mutableFloatStateOf(preferences.getFloat(PREFERENCE_STICK_DEAD_ZONE, 0.08f))
        private set

    fun setButton(button: ControllerButton, isPressed: Boolean) {
        if (editing || suspended || (pressedButtons[button] == true) == isPressed) return
        if (isPressed) {
            pressedButtons[button] = true
        } else {
            pressedButtons.remove(button)
        }
        publish()
    }

    fun setLeftStick(value: Offset) {
        if (editing || suspended) return
        leftStickValue = value
        publish()
    }

    fun setRightStick(value: Offset) {
        if (editing || suspended) return
        rightStickValue = value
        publish()
    }

    fun setLeftTrigger(value: Float) {
        if (editing || suspended) return
        leftTriggerValue = value.coerceIn(0f, 1f)
        publish()
    }

    fun setRightTrigger(value: Float) {
        if (editing || suspended) return
        rightTriggerValue = value.coerceIn(0f, 1f)
        publish()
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
        if (editing || suspended) return
        val normalized = buttons.toMutableSet()
        if (ControllerButton.DPAD_LEFT in normalized && ControllerButton.DPAD_RIGHT in normalized) {
            normalized.removeAll(setOf(ControllerButton.DPAD_LEFT, ControllerButton.DPAD_RIGHT))
        }
        if (ControllerButton.DPAD_UP in normalized && ControllerButton.DPAD_DOWN in normalized) {
            normalized.removeAll(setOf(ControllerButton.DPAD_UP, ControllerButton.DPAD_DOWN))
        }
        if (DIRECTIONAL_BUTTONS.all { (pressedButtons[it] == true) == (it in normalized) }) return
        DIRECTIONAL_BUTTONS.forEach { button ->
            if (button in normalized) {
                pressedButtons[button] = true
            } else {
                pressedButtons.remove(button)
            }
        }
        publish()
    }

    /** Update the whole face cluster at once so a combo is one input snapshot. */
    fun setFaceButtons(buttons: Set<ControllerButton>) {
        if (editing || suspended) return
        if (FACE_BUTTONS.all { (pressedButtons[it] == true) == (it in buttons) }) return
        FACE_BUTTONS.forEach { button ->
            if (button in buttons) pressedButtons[button] = true else pressedButtons.remove(button)
        }
        publish()
    }

    fun releaseAll() {
        pressedButtons.clear()
        leftStickValue = Offset.Zero
        rightStickValue = Offset.Zero
        leftTriggerValue = 0f
        rightTriggerValue = 0f
        tilt = Offset.Zero
        publish()
    }
}

private val DIRECTIONAL_BUTTONS = setOf(
    ControllerButton.DPAD_UP,
    ControllerButton.DPAD_DOWN,
    ControllerButton.DPAD_LEFT,
    ControllerButton.DPAD_RIGHT
)

private val FACE_BUTTONS = setOf(ControllerButton.FACE_TOP, ControllerButton.FACE_RIGHT,
    ControllerButton.FACE_BOTTOM, ControllerButton.FACE_LEFT)

private const val PREFERENCE_HAPTICS = "controller_haptics_enabled"
private const val PREFERENCE_CLICK_SOUNDS = "controller_click_sounds_enabled"
private const val PREFERENCE_STICK_DEAD_ZONE = "controller_stick_dead_zone"

