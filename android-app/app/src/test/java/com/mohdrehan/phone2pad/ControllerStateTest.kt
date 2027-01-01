package com.mohdrehan.phone2pad

import android.content.SharedPreferences
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test
import java.lang.reflect.Proxy

class ControllerStateTest {
    private fun state(): ControllerInputState {
        val preferences = Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java)
        ) { _, method, args ->
            when (method.name) {
                "getBoolean", "getFloat" -> args?.get(1)
                else -> error("Unexpected preferences method: ${method.name}")
            }
        } as SharedPreferences
        return ControllerInputState(preferences)
    }

    @Test fun simultaneousControlsAndRelease() {
        val input = state()
        val frames = mutableListOf<InputSnapshot>()
        input.onSnapshot = { frames.add(it) }
        input.setButton(ControllerButton.FACE_BOTTOM, true)
        input.setLeftStick(Offset(.4f,-.5f))
        input.setRightTrigger(.8f)
        assertEquals(setOf(ControllerButton.FACE_BOTTOM), frames.last().buttons)
        assertEquals(.4f, frames.last().lx, .001f)
        assertEquals(.8f, frames.last().rt, .001f)
        input.releaseAll()
        assertEquals(InputSnapshot(), frames.last())
    }

    @Test fun releasingOneTouchPreservesOtherHeldControls() {
        val input = state()
        input.setButton(ControllerButton.FACE_LEFT, true)
        input.setLeftStick(Offset(0.35f, -0.6f))
        input.setButton(ControllerButton.FACE_BOTTOM, true)
        input.setRightStick(Offset(-0.4f, 0.5f))

        input.setButton(ControllerButton.FACE_LEFT, false)
        val stillHeld = input.snapshot()
        assertEquals(setOf(ControllerButton.FACE_BOTTOM), stillHeld.buttons)
        assertEquals(0.35f, stillHeld.lx, 0.001f)
        assertEquals(-0.6f, stillHeld.ly, 0.001f)
        assertEquals(-0.4f, stillHeld.rx, 0.001f)
        assertEquals(0.5f, stillHeld.ry, 0.001f)

        input.setButton(ControllerButton.FACE_BOTTOM, false)
        input.setLeftStick(Offset.Zero)
        input.setRightStick(Offset.Zero)
        assertEquals(InputSnapshot(), input.snapshot())
    }

    @Test fun analogSnapshotsCoalesceWhileButtonAndStickEdgesStayPrompt() {
        val idle = InputSnapshot()
        val firstMove = InputSnapshot(lx = 0.3f)
        val nextMove = InputSnapshot(lx = 0.7f)
        val released = InputSnapshot()

        assertTrue(firstMove.requiresPromptFrame(idle))
        assertFalse(nextMove.requiresPromptFrame(firstMove))
        assertTrue(nextMove.hasContinuousInput())
        assertTrue(released.requiresPromptFrame(nextMove))

        val pressed = InputSnapshot(buttons = setOf(ControllerButton.FACE_BOTTOM), lx = 0.7f)
        val buttonReleased = InputSnapshot(lx = 0.7f)
        assertTrue(pressed.requiresPromptFrame(nextMove))
        assertTrue(buttonReleased.requiresPromptFrame(pressed))
    }

    @Test fun opposingDPadDirectionsAreNeutral() {
        val input = state()
        input.setDirectionalButtons(setOf(ControllerButton.DPAD_UP, ControllerButton.DPAD_LEFT, ControllerButton.DPAD_RIGHT))
        assertEquals(setOf(ControllerButton.DPAD_UP),input.snapshot().buttons)
    }

    @Test fun editModeDoesNotEmitGameplayInput() {
        val input = state()
        input.setButton(ControllerButton.FACE_TOP,true)
        input.updateEditing(true)
        input.setButton(ControllerButton.FACE_BOTTOM,true)
        input.setLeftStick(Offset(1f,1f))
        assertEquals(InputSnapshot(),input.snapshot())
        input.updateEditing(false)
        input.setButton(ControllerButton.FACE_BOTTOM,true)
        assertTrue(ControllerButton.FACE_BOTTOM in input.snapshot().buttons)
    }

    @Test fun triggerRangeAndPairingConfig() {
        val input = state()
        input.setLeftTrigger(3f)
        input.setRightTrigger(-1f)
        assertEquals(1f,input.snapshot().lt,.001f)
        assertEquals(0f,input.snapshot().rt,.001f)
        assertTrue(ConnectionConfig("192.168.1.8",45820,"a".repeat(32)).isValid())
        assertFalse(ConnectionConfig("192.168.1.8",0,"a".repeat(32)).isValid())
        assertFalse(ConnectionConfig("192.168.1.8",45820,"123").isValid())
    }

    @Test fun qrPairingDetails() {
        val token = "ab".repeat(16)
        assertEquals(ConnectionConfig("192.168.1.8",45820,token),
            ConnectionConfig.parsePairingText("P2P1|192.168.1.8|45820|$token"))
        assertNull(ConnectionConfig.parsePairingText("P2P1|bad|45820|$token"))
        assertNull(ConnectionConfig.parsePairingText("P2P1|192.168.1.8|45820|bad"))
        assertNotNull(ConnectionConfig.parsePairingText("P2P1|127.0.0.1|45820|$token"))
        assertNull(ConnectionConfig.parsePairingText("P2P1|8.8.8.8|45820|$token"))
        assertNull(ConnectionConfig.parsePairingText("P2P1|+192.168.1.8|45820|$token"))
        assertNull(ConnectionConfig.parsePairingText("P2P1|192.168.1.8|+45820|$token"))
        assertNull(ConnectionConfig.parsePairingText("P2P1|192.168.1.8|65536|$token"))
    }

    @Test fun dpadAllEightDirectionsAndNeutral() {
        val up = ControllerButton.DPAD_UP
        val down = ControllerButton.DPAD_DOWN
        val left = ControllerButton.DPAD_LEFT
        val right = ControllerButton.DPAD_RIGHT
        fun at(x: Float, y: Float) = DPadGeometry.directions(x, y, 100f, 100f)
        assertEquals(setOf(up), at(50f, 18f))
        assertEquals(setOf(up, right), at(82f, 18f))
        assertEquals(setOf(right), at(82f, 50f))
        assertEquals(setOf(right, down), at(82f, 82f))
        assertEquals(setOf(down), at(50f, 82f))
        assertEquals(setOf(down, left), at(18f, 82f))
        assertEquals(setOf(left), at(18f, 50f))
        assertEquals(setOf(left, up), at(18f, 18f))
        assertTrue(at(50f, 50f).isEmpty())
        assertTrue(at(-1f, 50f).isEmpty())
        assertTrue(at(101f, 50f).isEmpty())
    }

    @Test fun dpadArrowSegmentsHaveGapAndFit() {
        val side = DPadGeometry.SEGMENT_FRACTION
        val distance = DPadGeometry.SEGMENT_DISTANCE
        assertTrue(distance > side) // neighboring squares never intersect
        assertTrue(distance + side / 2 < .5f)
    }

    @Test fun faceButtonsAndOneThumbCombos() {
        val top = ControllerButton.FACE_TOP
        val right = ControllerButton.FACE_RIGHT
        val bottom = ControllerButton.FACE_BOTTOM
        val left = ControllerButton.FACE_LEFT
        fun at(x: Float, y: Float) = FaceGeometry.buttons(x, y, 100f, 100f)
        assertEquals(setOf(top), at(50f, 20f))
        assertEquals(setOf(top), at(64f, 21f)) // visible button beats angular combo
        assertEquals(setOf(right), at(80f, 50f))
        assertEquals(setOf(bottom), at(50f, 80f))
        assertEquals(setOf(left), at(20f, 50f))
        assertEquals(setOf(top,right), at(75.5f,24.5f))
        assertEquals(setOf(bottom,right), at(75.5f,75.5f))
        assertEquals(setOf(bottom,left), at(24.5f,75.5f))
        assertEquals(setOf(top,left), at(24.5f,24.5f))
        assertTrue(at(50f,50f).isEmpty())
        assertTrue(at(-1f,50f).isEmpty())
    }

    @Test fun combosPublishAtomicallyAndPauseReleasesEverything() {
        val input = state()
        val frames = mutableListOf<InputSnapshot>()
        input.onSnapshot = { frames.add(it) }
        val both = setOf(ControllerButton.FACE_BOTTOM, ControllerButton.FACE_TOP)
        input.setFaceButtons(both)
        assertEquals(1,frames.size)
        assertEquals(both, frames.last().buttons)
        input.setDirectionalButtons(setOf(ControllerButton.DPAD_LEFT))
        input.setFaceButtons(emptySet())
        assertEquals(setOf(ControllerButton.DPAD_LEFT),frames.last().buttons)
        input.updateSuspended(true)
        input.setFaceButtons(both)
        input.setLeftStick(Offset(1f,1f))
        assertEquals(InputSnapshot(), input.snapshot())
        input.updateSuspended(false)
        input.setFaceButtons(both)
        assertEquals(both,input.snapshot().buttons)
    }

    @Test fun repeatedDirectionsAreNotRepublishedAndReleaseWorks() {
        val input = state()
        val frames = mutableListOf<InputSnapshot>()
        input.onSnapshot = { frames.add(it) }
        input.setDirectionalButtons(setOf(ControllerButton.DPAD_UP))
        input.setDirectionalButtons(setOf(ControllerButton.DPAD_UP))
        input.setButton(ControllerButton.FACE_LEFT, true)
        input.setButton(ControllerButton.FACE_LEFT, true)
        input.setDirectionalButtons(setOf(ControllerButton.DPAD_UP, ControllerButton.DPAD_RIGHT))
        input.setDirectionalButtons(emptySet())
        input.setButton(ControllerButton.FACE_LEFT, false)
        assertEquals(5, frames.size)
        assertEquals(setOf(ControllerButton.DPAD_UP, ControllerButton.DPAD_RIGHT, ControllerButton.FACE_LEFT), frames[2].buttons)
        assertEquals(setOf(ControllerButton.FACE_LEFT), frames[3].buttons)
        assertEquals(InputSnapshot(), frames.last())
    }

    @Test fun hmacKnownVector() {
        assertEquals("f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8",
            Wire.sign("The quick brown fox jumps over the lazy dog","key"))
    }
}
