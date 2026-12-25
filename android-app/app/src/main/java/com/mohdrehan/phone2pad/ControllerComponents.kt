package com.mohdrehan.phone2pad

import android.content.Context
import android.view.SoundEffectConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

private val ShellTop = Color(0xFF151E2D)
private val ShellBottom = Color(0xFF03060C)
private val EdgeBlue = Color(0xFF1C65D8)
private val NeonBlue = Color(0xFF00A9FF)
private val LabelWhite = Color(0xFFE6EEFF)
private val ButtonDark = Color(0xFF101827)
private val XboxGreen = Color(0xFF38F342)

private fun shoulderShape(mirrored: Boolean) = GenericShape { size, _ ->
    fun point(x: Float, y: Float) = Offset(if (mirrored) size.width * (1f - x) else size.width * x, size.height * y)
    moveTo(point(0.04f, 0.74f).x, point(0.04f, 0.74f).y)
    quadraticTo(point(0.01f, 0.68f).x, point(0.01f, 0.68f).y, point(0.035f, 0.56f).x, point(0.035f, 0.56f).y)
    lineTo(point(0.18f, 0.12f).x, point(0.18f, 0.12f).y)
    quadraticTo(point(0.22f, 0.02f).x, point(0.22f, 0.02f).y, point(0.34f, 0.025f).x, point(0.34f, 0.025f).y)
    lineTo(point(0.94f, 0.22f).x, point(0.94f, 0.22f).y)
    quadraticTo(point(0.99f, 0.25f).x, point(0.99f, 0.25f).y, point(0.975f, 0.38f).x, point(0.975f, 0.38f).y)
    lineTo(point(0.87f, 0.87f).x, point(0.87f, 0.87f).y)
    quadraticTo(point(0.85f, 0.98f).x, point(0.85f, 0.98f).y, point(0.72f, 0.97f).x, point(0.72f, 0.97f).y)
    lineTo(point(0.09f, 0.84f).x, point(0.09f, 0.84f).y)
    close()
}

private fun triggerShape(mirrored: Boolean) = GenericShape { size, _ ->
    fun x(value: Float) = if (mirrored) size.width * (1f - value) else size.width * value
    moveTo(x(0.035f), size.height * 0.72f)
    quadraticTo(x(0.015f), size.height * 0.61f, x(0.09f), size.height * 0.36f)
    lineTo(x(0.19f), size.height * 0.12f)
    quadraticTo(x(0.22f), size.height * 0.035f, x(0.34f), size.height * 0.035f)
    lineTo(x(0.88f), size.height * 0.10f)
    quadraticTo(x(0.98f), size.height * 0.11f, x(0.98f), size.height * 0.24f)
    lineTo(x(0.97f), size.height * 0.78f)
    quadraticTo(x(0.97f), size.height * 0.94f, x(0.84f), size.height * 0.95f)
    lineTo(x(0.12f), size.height * 0.93f)
    quadraticTo(x(0.025f), size.height * 0.92f, x(0.035f), size.height * 0.72f)
    close()
}

@Composable
fun PlayStationControllerScreen() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("phone2pad_controller", Context.MODE_PRIVATE)
    }
    val input = remember(preferences) { ControllerInputState(preferences) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(input) {
        onDispose { input.releaseAll() }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color(0xFF050811)),
        contentAlignment = Alignment.Center
    ) {
        val controllerWidth = maxWidth
        val controllerHeight = maxHeight
        val shortSide = minOf(controllerWidth, controllerHeight)
        val faceDiameter = maxOf(52.dp, shortSide * 0.12f)
        val faceHorizontalGap = maxOf(faceDiameter * 1.2f, controllerWidth * 0.06f)
        val faceVerticalGap = faceDiameter * 0.92f
        val faceCenterX = controllerWidth * 0.86f
        val faceCenterY = controllerHeight * 0.41f
        val stickDiameter = shortSide * 0.30f
        val dpadDiameter = shortSide * 0.31f
        val touchpadWidth = minOf(controllerWidth * 0.35f, controllerHeight * 0.59f)
        val touchpadHeight = touchpadWidth * 0.56f

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopStart
        ) {
            ControllerShell(Modifier.fillMaxSize())

            ShoulderControl(
                input = input,
                label = "L1",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.036f,
                y = 0.095f,
                width = 0.19f,
                height = 0.135f,
                pressed = input.pressedButtons[ControllerButton.LEFT_SHOULDER] == true,
                onPressed = { input.setButton(ControllerButton.LEFT_SHOULDER, it) }
            )
            ShoulderControl(
                input = input,
                label = "R1",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.774f,
                y = 0.095f,
                width = 0.19f,
                height = 0.135f,
                pressed = input.pressedButtons[ControllerButton.RIGHT_SHOULDER] == true,
                onPressed = { input.setButton(ControllerButton.RIGHT_SHOULDER, it) }
            )

            TriggerControl(
                input = input,
                label = "L2",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.043f,
                y = 0.765f,
                width = 0.185f,
                height = 0.145f,
                value = input.leftTriggerValue,
                onValue = input::setLeftTrigger
            )
            TriggerControl(
                input = input,
                label = "R2",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.772f,
                y = 0.765f,
                width = 0.185f,
                height = 0.145f,
                value = input.rightTriggerValue,
                onValue = input::setRightTrigger
            )

            DPadControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.135f, controllerHeight * 0.415f, dpadDiameter),
                input = input
            )

            TouchpadControl(
                modifier = Modifier
                    .offset(x = (controllerWidth - touchpadWidth) / 2f, y = controllerHeight * 0.18f)
                    .size(touchpadWidth, touchpadHeight),
                input = input
            )

            FaceButton(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX, faceCenterY - faceVerticalGap, faceDiameter),
                label = "△",
                description = "Triangle",
                button = ControllerButton.FACE_TOP,
                color = Color(0xFF29D8C8),
                input = input
            )
            FaceButton(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX - faceHorizontalGap, faceCenterY, faceDiameter),
                label = "□",
                description = "Square",
                button = ControllerButton.FACE_LEFT,
                color = Color(0xFFED79D1),
                input = input
            )
            FaceButton(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX + faceHorizontalGap, faceCenterY, faceDiameter),
                label = "○",
                description = "Circle",
                button = ControllerButton.FACE_RIGHT,
                color = Color(0xFFFF6679),
                input = input
            )
            FaceButton(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX, faceCenterY + faceVerticalGap, faceDiameter),
                label = "×",
                description = "Cross",
                button = ControllerButton.FACE_BOTTOM,
                color = Color(0xFF61A2FF),
                input = input
            )

            AnalogStick(
                input = input,
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.27f, controllerHeight * 0.65f, stickDiameter),
                label = "L3",
                value = input.leftStickValue,
                pressed = input.pressedButtons[ControllerButton.L3] == true,
                onValue = input::setLeftStick,
                onClick = { input.setButton(ControllerButton.L3, it) }
            )
            AnalogStick(
                input = input,
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.73f, controllerHeight * 0.65f, stickDiameter),
                label = "R3",
                value = input.rightStickValue,
                pressed = input.pressedButtons[ControllerButton.R3] == true,
                onValue = input::setRightStick,
                onClick = { input.setButton(ControllerButton.R3, it) }
            )

            CenterControl(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.243f, 0.235f, 0.07f, 0.12f),
                label = "▣",
                description = "Share",
                button = ControllerButton.SHARE,
                shape = RoundedCornerShape(16.dp),
                input = input
            )
            CenterControl(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.685f, 0.235f, 0.07f, 0.12f),
                label = "☰",
                description = "Options",
                button = ControllerButton.MENU,
                shape = RoundedCornerShape(16.dp),
                input = input
            )
            CenterControl(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.379f, 0.55f, 0.07f, 0.12f),
                label = "⌨",
                description = "Keyboard shortcut",
                button = ControllerButton.KEYBOARD,
                shape = RoundedCornerShape(16.dp),
                input = input
            )
            CenterControl(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.475f, 0.55f, 0.07f, 0.12f),
                label = "PS",
                description = "PlayStation button",
                button = ControllerButton.GUIDE,
                shape = CircleShape,
                input = input
            )
            SettingsControl(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.558f, 0.55f, 0.07f, 0.12f),
                input = input,
                onOpenSettings = { showSettings = !showSettings }
            )

            if (showSettings) {
                ControllerSettingsPanel(
                    input = input,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                )
            }
        }
    }
}

@Composable
fun XboxControllerScreen() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("phone2pad_controller", Context.MODE_PRIVATE)
    }
    val input = remember(preferences) { ControllerInputState(preferences) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(input) {
        onDispose { input.releaseAll() }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color(0xFF05080B)),
        contentAlignment = Alignment.Center
    ) {
        val controllerWidth = maxWidth
        val controllerHeight = maxHeight
        val shortSide = minOf(controllerWidth, controllerHeight)
        val faceDiameter = maxOf(52.dp, shortSide * 0.12f)
        val faceHorizontalGap = maxOf(faceDiameter * 1.1f, controllerWidth * 0.064f)
        val faceVerticalGap = faceDiameter * 0.96f
        val faceCenterX = controllerWidth * 0.765f
        val faceCenterY = controllerHeight * 0.385f
        val stickDiameter = shortSide * 0.29f
        val dpadDiameter = shortSide * 0.30f
        val guideDiameter = shortSide * 0.145f
        val smallDiameter = shortSide * 0.09f

        Box(modifier = Modifier.fillMaxSize()) {
            XboxShell(Modifier.fillMaxSize())

            ShoulderControl(
                input = input,
                label = "LB",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.073f,
                y = 0.062f,
                width = 0.17f,
                height = 0.14f,
                pressed = input.pressedButtons[ControllerButton.LEFT_SHOULDER] == true,
                onPressed = { input.setButton(ControllerButton.LEFT_SHOULDER, it) },
                accent = Color(0xFFB4D1D7)
            )
            ShoulderControl(
                input = input,
                label = "RB",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.757f,
                y = 0.062f,
                width = 0.17f,
                height = 0.14f,
                pressed = input.pressedButtons[ControllerButton.RIGHT_SHOULDER] == true,
                onPressed = { input.setButton(ControllerButton.RIGHT_SHOULDER, it) },
                accent = Color(0xFFB4D1D7)
            )

            TactileSurface(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.50f, controllerHeight * 0.12f, guideDiameter),
                label = "✕",
                description = "Xbox guide button",
                pressed = input.pressedButtons[ControllerButton.GUIDE] == true,
                shape = CircleShape,
                input = input,
                accent = XboxGreen,
                onPressed = { input.setButton(ControllerButton.GUIDE, it) },
                fontSize = 37.sp,
                metallicRing = true
            )

            AnalogStick(
                input = input,
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.255f, controllerHeight * 0.37f, stickDiameter),
                label = "L3",
                value = input.leftStickValue,
                pressed = input.pressedButtons[ControllerButton.L3] == true,
                onValue = input::setLeftStick,
                onClick = { input.setButton(ControllerButton.L3, it) },
                accent = XboxGreen,
                showLabel = false
            )

            DPadControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.37f, controllerHeight * 0.645f, dpadDiameter),
                input = input,
                accent = XboxGreen,
                showArrows = false,
                segmentFraction = 0.48f
            )

            FaceButton(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX, faceCenterY - faceVerticalGap, faceDiameter),
                label = "Y",
                description = "Xbox Y button",
                button = ControllerButton.FACE_TOP,
                color = Color(0xFFFFD733),
                input = input
            )
            FaceButton(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX - faceHorizontalGap, faceCenterY, faceDiameter),
                label = "X",
                description = "Xbox X button",
                button = ControllerButton.FACE_LEFT,
                color = Color(0xFF33C9F3),
                input = input
            )
            FaceButton(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX + faceHorizontalGap, faceCenterY, faceDiameter),
                label = "B",
                description = "Xbox B button",
                button = ControllerButton.FACE_RIGHT,
                color = Color(0xFFFF4654),
                input = input
            )
            FaceButton(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX, faceCenterY + faceVerticalGap, faceDiameter),
                label = "A",
                description = "Xbox A button",
                button = ControllerButton.FACE_BOTTOM,
                color = Color(0xFF4FE45A),
                input = input
            )

            AnalogStick(
                input = input,
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.63f, controllerHeight * 0.625f, stickDiameter),
                label = "R3",
                value = input.rightStickValue,
                pressed = input.pressedButtons[ControllerButton.R3] == true,
                onValue = input::setRightStick,
                onClick = { input.setButton(ControllerButton.R3, it) },
                accent = XboxGreen,
                showLabel = false
            )

            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.43f, controllerHeight * 0.35f, smallDiameter),
                label = "▢",
                description = "View",
                button = ControllerButton.VIEW,
                shape = CircleShape,
                input = input
            )
            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.57f, controllerHeight * 0.35f, smallDiameter),
                label = "☰",
                description = "Menu",
                button = ControllerButton.MENU,
                shape = CircleShape,
                input = input
            )
            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.50f, controllerHeight * 0.445f, smallDiameter * 0.9f),
                label = "⇧",
                description = "Share",
                button = ControllerButton.SHARE,
                shape = RoundedCornerShape(14.dp),
                input = input
            )

            TriggerControl(
                input = input,
                label = "LT",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.044f,
                y = 0.738f,
                width = 0.19f,
                height = 0.16f,
                value = input.leftTriggerValue,
                onValue = input::setLeftTrigger,
                accent = Color(0xFFB4D1D7)
            )
            TriggerControl(
                input = input,
                label = "RT",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.766f,
                y = 0.738f,
                width = 0.19f,
                height = 0.16f,
                value = input.rightTriggerValue,
                onValue = input::setRightTrigger,
                accent = Color(0xFFB4D1D7)
            )

            if (showSettings) {
                ControllerSettingsPanel(
                    input = input,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun XboxShell(modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.035f, h * 0.66f)
            cubicTo(w * 0.035f, h * 0.40f, w * 0.055f, h * 0.17f, w * 0.12f, h * 0.10f)
            cubicTo(w * 0.20f, h * 0.015f, w * 0.25f, h * 0.12f, w * 0.32f, h * 0.15f)
            lineTo(w * 0.41f, h * 0.15f)
            cubicTo(w * 0.45f, h * 0.15f, w * 0.45f, h * 0.08f, w * 0.47f, h * 0.055f)
            cubicTo(w * 0.49f, h * 0.025f, w * 0.51f, h * 0.025f, w * 0.53f, h * 0.055f)
            cubicTo(w * 0.55f, h * 0.08f, w * 0.55f, h * 0.15f, w * 0.59f, h * 0.15f)
            lineTo(w * 0.68f, h * 0.15f)
            cubicTo(w * 0.75f, h * 0.12f, w * 0.80f, h * 0.015f, w * 0.88f, h * 0.10f)
            cubicTo(w * 0.945f, h * 0.17f, w * 0.965f, h * 0.40f, w * 0.965f, h * 0.66f)
            cubicTo(w * 0.96f, h * 0.84f, w * 0.92f, h * 0.94f, w * 0.82f, h * 0.95f)
            cubicTo(w * 0.70f, h * 0.96f, w * 0.67f, h * 0.86f, w * 0.62f, h * 0.83f)
            cubicTo(w * 0.56f, h * 0.80f, w * 0.44f, h * 0.80f, w * 0.38f, h * 0.83f)
            cubicTo(w * 0.33f, h * 0.86f, w * 0.30f, h * 0.96f, w * 0.18f, h * 0.95f)
            cubicTo(w * 0.08f, h * 0.94f, w * 0.04f, h * 0.84f, w * 0.035f, h * 0.66f)
            close()
        }
        drawPath(body, Brush.radialGradient(listOf(Color(0xFF1A252A), Color(0xFF0B1115), Color(0xFF030608)), center = Offset(w * 0.50f, h * 0.49f), radius = w * 0.75f))
        drawPath(body, Color(0xFF54717C).copy(alpha = 0.60f), style = Stroke(3.dp.toPx()))
        drawPath(body, XboxGreen.copy(alpha = 0.80f), style = Stroke(1.5.dp.toPx()))

        val inner = Path().apply {
            moveTo(w * 0.10f, h * 0.23f)
            cubicTo(w * 0.16f, h * 0.16f, w * 0.25f, h * 0.15f, w * 0.34f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.16f)
            cubicTo(w * 0.75f, h * 0.15f, w * 0.84f, h * 0.16f, w * 0.90f, h * 0.23f)
            cubicTo(w * 0.96f, h * 0.35f, w * 0.95f, h * 0.65f, w * 0.90f, h * 0.79f)
            cubicTo(w * 0.83f, h * 0.88f, w * 0.73f, h * 0.86f, w * 0.66f, h * 0.83f)
            cubicTo(w * 0.59f, h * 0.80f, w * 0.41f, h * 0.80f, w * 0.34f, h * 0.83f)
            cubicTo(w * 0.27f, h * 0.86f, w * 0.17f, h * 0.88f, w * 0.10f, h * 0.79f)
            cubicTo(w * 0.05f, h * 0.65f, w * 0.04f, h * 0.35f, w * 0.10f, h * 0.23f)
            close()
        }
        drawPath(inner, Color(0xFF8297A1).copy(alpha = 0.25f), style = Stroke(2.5.dp.toPx()))
        for (column in 0..72) {
            val x = w * 0.015f + column * w * 0.0135f
            for (row in 0..8) {
                val y = h * 0.015f + row * h * 0.022f
                if (x < w * 0.13f || x > w * 0.87f || row < 2) {
                    drawCircle(Color(0xFF7A9A9B).copy(alpha = 0.16f), 1.1.dp.toPx(), Offset(x, y))
                }
            }
            for (row in 0..5) {
                val y = h * 0.80f + row * h * 0.022f
                if (x < w * 0.13f || x > w * 0.87f) {
                    drawCircle(Color(0xFF7A9A9B).copy(alpha = 0.14f), 1.1.dp.toPx(), Offset(x, y))
                }
            }
        }
    }
}

private fun Modifier.positioned(
    controllerWidth: Dp,
    controllerHeight: Dp,
    x: Float,
    y: Float,
    width: Float,
    height: Float
): Modifier = offset(x = controllerWidth * x, y = controllerHeight * y)
    .size(width = controllerWidth * width, height = controllerHeight * height)

private fun Modifier.centeredAt(
    controllerWidth: Dp,
    controllerHeight: Dp,
    centerX: Dp,
    centerY: Dp,
    diameter: Dp
): Modifier = offset(x = centerX - diameter / 2f, y = centerY - diameter / 2f)
    .size(diameter)

@Composable
private fun ControllerShell(modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shell = Path().apply {
            moveTo(w * 0.025f, h * 0.17f)
            cubicTo(w * 0.07f, h * 0.08f, w * 0.22f, h * 0.07f, w * 0.31f, h * 0.12f)
            cubicTo(w * 0.38f, h * 0.15f, w * 0.39f, h * 0.10f, w * 0.43f, h * 0.10f)
            lineTo(w * 0.57f, h * 0.10f)
            cubicTo(w * 0.61f, h * 0.10f, w * 0.62f, h * 0.15f, w * 0.69f, h * 0.12f)
            cubicTo(w * 0.78f, h * 0.07f, w * 0.93f, h * 0.08f, w * 0.975f, h * 0.17f)
            lineTo(w * 0.99f, h * 0.66f)
            cubicTo(w * 0.99f, h * 0.76f, w * 0.94f, h * 0.82f, w * 0.96f, h * 0.91f)
            cubicTo(w * 0.91f, h * 0.95f, w * 0.72f, h * 0.95f, w * 0.61f, h * 0.92f)
            cubicTo(w * 0.55f, h * 0.90f, w * 0.45f, h * 0.90f, w * 0.39f, h * 0.92f)
            cubicTo(w * 0.28f, h * 0.95f, w * 0.09f, h * 0.95f, w * 0.04f, h * 0.91f)
            cubicTo(w * 0.06f, h * 0.82f, w * 0.01f, h * 0.76f, w * 0.01f, h * 0.66f)
            close()
        }
        drawPath(shell, Brush.verticalGradient(listOf(ShellTop, Color(0xFF09111E), ShellBottom)))
        drawPath(shell, Color(0xFF142541), style = Stroke(width = 2.dp.toPx()))
        drawPath(shell, EdgeBlue.copy(alpha = 0.65f), style = Stroke(width = 1.dp.toPx()))

        val panelLeft = w * 0.24f
        val panelTop = h * 0.16f
        val panelSize = androidx.compose.ui.geometry.Size(w * 0.52f, h * 0.35f)
        val panelRadius = androidx.compose.ui.geometry.CornerRadius(44.dp.toPx())
        drawRoundRect(
            Color(0xFF111B2B).copy(alpha = 0.18f),
            topLeft = Offset(panelLeft, panelTop),
            size = panelSize,
            cornerRadius = panelRadius
        )
        drawRoundRect(
            Color(0xFF667E9D).copy(alpha = 0.20f),
            topLeft = Offset(panelLeft, panelTop),
            size = panelSize,
            cornerRadius = panelRadius,
            style = Stroke(width = 2.dp.toPx())
        )

        // Fine perforation along the shoulder and grip edges echoes the reference texture.
        val dotSpacingX = w * 0.013f
        val dotSpacingY = h * 0.022f
        for (column in 0..76) {
            val x = w * 0.015f + column * dotSpacingX
            for (row in 0..8) {
                val y = h * 0.018f + row * dotSpacingY
                if (x < w * 0.15f || x > w * 0.85f || row < 2) {
                    drawCircle(Color(0xFF6A829F).copy(alpha = 0.19f), radius = 1.1.dp.toPx(), center = Offset(x, y))
                }
            }
            for (row in 0..5) {
                val y = h * 0.80f + row * dotSpacingY
                if (x < w * 0.15f || x > w * 0.85f) {
                    drawCircle(Color(0xFF6A829F).copy(alpha = 0.17f), radius = 1.1.dp.toPx(), center = Offset(x, y))
                }
            }
        }
    }
}

@Composable
private fun ShoulderControl(
    input: ControllerInputState,
    label: String,
    controllerWidth: Dp,
    controllerHeight: Dp,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    pressed: Boolean,
    onPressed: (Boolean) -> Unit,
    accent: Color = NeonBlue
) {
    TactileSurface(
        modifier = Modifier.positioned(controllerWidth, controllerHeight, x, y, width, height),
        label = label,
        description = "$label shoulder button",
        pressed = pressed,
        shape = shoulderShape(mirrored = label == "R1" || label == "RB"),
        input = input,
        accent = accent,
        onPressed = onPressed,
        fontSize = 22.sp
    )
}

@Composable
private fun TriggerControl(
    input: ControllerInputState,
    label: String,
    controllerWidth: Dp,
    controllerHeight: Dp,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    value: Float,
    onValue: (Float) -> Unit,
    accent: Color = Color(0xFF8BB8FF)
) {
    val clampedValue = value.coerceIn(0f, 1f)
    val triggerScale by animateFloatAsState(
        targetValue = if (clampedValue > 0f) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 760f),
        label = "$label trigger press"
    )
    val animatedValue by animateFloatAsState(
        targetValue = clampedValue,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f),
        label = "$label trigger pressure"
    )
    val pressFeedback = rememberInputFeedback(input)
    Box(
        modifier = Modifier
            .positioned(controllerWidth, controllerHeight, x, y, width, height)
            .graphicsLayer { scaleX = triggerScale; scaleY = triggerScale; translationY = if (clampedValue > 0f) 2.dp.toPx() else 0f }
            .shadow(if (clampedValue > 0f) 4.dp else 10.dp, triggerShape(mirrored = label == "R2" || label == "RT"), clip = false)
            .clip(triggerShape(mirrored = label == "R2" || label == "RT"))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF526783), Color(0xFF172235), Color(0xFF080E19))
                )
            )
            .border(2.dp, accent.copy(alpha = 0.72f), triggerShape(mirrored = label == "R2" || label == "RT"))
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onValue((1f - down.position.y / size.height).coerceIn(0f, 1f))
                    pressFeedback()
                    try {
                        var pressed = true
                        while (pressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            onValue((1f - change.position.y / size.height).coerceIn(0f, 1f))
                            pressed = change.pressed
                        }
                    } finally {
                        onValue(0f)
                    }
                }
            }
            .semantics {
                contentDescription = "$label analog trigger, ${(clampedValue * 100).toInt()} percent"
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        if (animatedValue > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxSize(fraction = animatedValue)
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.15f), accent.copy(alpha = 0.5f))))
            )
        }
        Text(label, color = LabelWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DPadControl(
    modifier: Modifier,
    input: ControllerInputState,
    accent: Color = NeonBlue,
    showArrows: Boolean = true,
    segmentFraction: Float = 0.38f
) {
    val pressFeedback = rememberInputFeedback(input)
    val directionLabels = buildList {
        if (input.pressedButtons[ControllerButton.DPAD_UP] == true) add("Up")
        if (input.pressedButtons[ControllerButton.DPAD_DOWN] == true) add("Down")
        if (input.pressedButtons[ControllerButton.DPAD_LEFT] == true) add("Left")
        if (input.pressedButtons[ControllerButton.DPAD_RIGHT] == true) add("Right")
    }
    BoxWithConstraints(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val activePointers = linkedMapOf<androidx.compose.ui.input.pointer.PointerId, Set<ControllerButton>>()
                    try {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        firstDown.consume()
                        pressFeedback()
                        activePointers[firstDown.id] = dpadDirections(firstDown.position, size.width.toFloat(), size.height.toFloat())
                        input.setDirectionalButtons(activePointers.values.flatten().toSet())
                        while (activePointers.isNotEmpty()) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { change ->
                                if (change.pressed) {
                                    if (change.id !in activePointers) pressFeedback()
                                    activePointers[change.id] = dpadDirections(
                                        change.position,
                                        size.width.toFloat(),
                                        size.height.toFloat()
                                    )
                                } else {
                                    activePointers.remove(change.id)
                                }
                                change.consume()
                            }
                            input.setDirectionalButtons(activePointers.values.flatten().toSet())
                        }
                    } finally {
                        input.setDirectionalButtons(emptySet())
                    }
                }
            }
            .semantics {
                contentDescription = if (directionLabels.isEmpty()) "D-pad" else "D-pad ${directionLabels.joinToString("+")}"
                role = Role.Button
            }
    ) {
        val up = input.pressedButtons[ControllerButton.DPAD_UP] == true
        val down = input.pressedButtons[ControllerButton.DPAD_DOWN] == true
        val left = input.pressedButtons[ControllerButton.DPAD_LEFT] == true
        val right = input.pressedButtons[ControllerButton.DPAD_RIGHT] == true
        val segmentWidth = maxWidth * segmentFraction
        val segmentHeight = maxHeight * segmentFraction
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.48f
            drawCircle(Color(0xFF04070D), radius, center)
            drawCircle(Color(0xFF263B55), radius * 0.9f, center, style = Stroke(2.dp.toPx()))

            fun segment(leftPx: Float, topPx: Float, active: Boolean) {
                val segmentSize = androidx.compose.ui.geometry.Size(segmentWidth.toPx(), segmentHeight.toPx())
                val topLeft = Offset(leftPx, topPx)
                if (active) drawRoundRect(accent.copy(alpha = 0.18f), topLeft, segmentSize, androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()))
                drawRoundRect(
                    Brush.verticalGradient(
                        if (active) listOf(accent.copy(alpha = 0.58f), accent.copy(alpha = 0.28f), Color(0xFF0A1018))
                        else listOf(Color(0xFF27374E), Color(0xFF111B2A), Color(0xFF080E18)),
                        startY = topLeft.y,
                        endY = topLeft.y + segmentSize.height
                    ),
                    topLeft,
                    segmentSize,
                    androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
                )
                drawRoundRect(
                    (if (active) accent else Color(0xFF7489A6)).copy(alpha = if (active) 0.9f else 0.45f),
                    topLeft,
                    segmentSize,
                    androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                    style = Stroke(if (active) 2.dp.toPx() else 1.dp.toPx())
                )
            }

            segment((size.width - segmentWidth.toPx()) / 2f, 0f, up)
            segment((size.width - segmentWidth.toPx()) / 2f, size.height - segmentHeight.toPx(), down)
            segment(0f, (size.height - segmentHeight.toPx()) / 2f, left)
            segment(size.width - segmentWidth.toPx(), (size.height - segmentHeight.toPx()) / 2f, right)
        }
        if (showArrows) {
            Text("▲", modifier = Modifier.align(Alignment.TopCenter).padding(top = maxHeight * 0.035f), color = if (up) Color.White else LabelWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("▼", modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = maxHeight * 0.035f), color = if (down) Color.White else LabelWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("◀", modifier = Modifier.align(Alignment.CenterStart).padding(start = maxWidth * 0.035f), color = if (left) Color.White else LabelWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("▶", modifier = Modifier.align(Alignment.CenterEnd).padding(end = maxWidth * 0.035f), color = if (right) Color.White else LabelWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun dpadDirections(position: Offset, width: Float, height: Float): Set<ControllerButton> {
    val dx = (position.x - width / 2f) / (width / 2f)
    val dy = (position.y - height / 2f) / (height / 2f)
    if (hypot(dx, dy) < 0.18f) return emptySet()

    val sector = (((atan2(dy, dx) + PI / 8f) / (PI / 4f)).toInt() + 8) % 8
    return when (sector) {
        0 -> setOf(ControllerButton.DPAD_RIGHT)
        1 -> setOf(ControllerButton.DPAD_RIGHT, ControllerButton.DPAD_DOWN)
        2 -> setOf(ControllerButton.DPAD_DOWN)
        3 -> setOf(ControllerButton.DPAD_DOWN, ControllerButton.DPAD_LEFT)
        4 -> setOf(ControllerButton.DPAD_LEFT)
        5 -> setOf(ControllerButton.DPAD_LEFT, ControllerButton.DPAD_UP)
        6 -> setOf(ControllerButton.DPAD_UP)
        else -> setOf(ControllerButton.DPAD_UP, ControllerButton.DPAD_RIGHT)
    }
}

@Composable
private fun FaceButton(
    modifier: Modifier,
    label: String,
    description: String,
    button: ControllerButton,
    color: Color,
    input: ControllerInputState
) {
    TactileSurface(
        modifier = modifier,
        label = label,
        description = description,
        pressed = input.pressedButtons[button] == true,
        shape = CircleShape,
        accent = color,
        input = input,
        onPressed = { input.setButton(button, it) },
        fontSize = 34.sp,
        metallicRing = true
    )
}

@Composable
private fun CenterControl(
    modifier: Modifier,
    label: String,
    description: String,
    button: ControllerButton,
    shape: androidx.compose.ui.graphics.Shape,
    input: ControllerInputState
) {
    TactileSurface(
        modifier = modifier,
        label = label,
        description = description,
        pressed = input.pressedButtons[button] == true,
        shape = shape,
        input = input,
        onPressed = { input.setButton(button, it) },
        fontSize = if (label == "PS") 19.sp else 20.sp,
        subLabel = when (description) {
            "Share" -> if (label == "▣") "SHARE" else null
            "Options" -> "OPTIONS"
            else -> null
        }
    )
}

@Composable
private fun TactileSurface(
    modifier: Modifier,
    label: String,
    description: String,
    pressed: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    input: ControllerInputState,
    accent: Color = NeonBlue,
    onPressed: (Boolean) -> Unit,
    fontSize: androidx.compose.ui.unit.TextUnit,
    subLabel: String? = null,
    metallicRing: Boolean = false
) {
    val pressFeedback = rememberInputFeedback(input)
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 720f),
        label = "$description press scale"
    )
    val shadowDepth by animateDpAsState(
        targetValue = if (pressed) 3.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
        label = "$description button depth"
    )
    val surfaceBrush = if (pressed) {
        Brush.verticalGradient(listOf(Color(0xFF293D59), Color(0xFF10223A), Color(0xFF09111E)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF25334A), ButtonDark, Color(0xFF070B12)))
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 2.dp.toPx() else 0f
            }
            .shadow(shadowDepth, shape, clip = false)
            .clip(shape)
            .background(surfaceBrush)
            .border(if (pressed) 2.dp else 1.5.dp, accent.copy(alpha = if (pressed) 0.95f else 0.55f), shape)
            .pointerInput(description, input.hapticsEnabled, input.clickSoundsEnabled) {
                awaitEachGesture {
                    val activePointers = mutableSetOf<androidx.compose.ui.input.pointer.PointerId>()
                    try {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        activePointers += down.id
                        onPressed(true)
                        pressFeedback()
                        while (activePointers.isNotEmpty()) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { change ->
                                val wasPressed = activePointers.isNotEmpty()
                                if (change.pressed) activePointers += change.id else activePointers -= change.id
                                change.consume()
                                val isPressed = activePointers.isNotEmpty()
                                if (wasPressed != isPressed) onPressed(isPressed)
                            }
                        }
                    } finally {
                        onPressed(false)
                    }
                }
            }
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick(description) {
                    onPressed(true)
                    pressFeedback()
                    onPressed(false)
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (metallicRing) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.47f
                drawCircle(
                    Brush.sweepGradient(
                        listOf(Color(0xFF6D829D), accent.copy(alpha = 0.9f), Color(0xFF27374E), accent.copy(alpha = 0.7f), Color(0xFF6D829D))
                    ),
                    radius = radius,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    Color(0xFFAFC4E0).copy(alpha = if (pressed) 0.44f else 0.2f),
                    radius = radius * 0.78f,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
        if (subLabel != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(label, color = if (pressed) Color.White else accent, fontSize = fontSize, fontWeight = FontWeight.Bold)
                Text(subLabel, color = LabelWhite.copy(alpha = 0.86f), fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
        Text(
            text = label,
            color = if (pressed) Color.White else accent,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        }
    }
}

@Composable
private fun rememberInputFeedback(input: ControllerInputState): () -> Unit {
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val hapticsEnabled = input.hapticsEnabled
    val soundsEnabled = input.clickSoundsEnabled
    return remember(hapticFeedback, view, hapticsEnabled, soundsEnabled) {
        {
            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            if (soundsEnabled) view.playSoundEffect(SoundEffectConstants.CLICK)
        }
    }
}

@Composable
private fun SettingsControl(
    modifier: Modifier,
    input: ControllerInputState,
    onOpenSettings: () -> Unit
) {
    TactileSurface(
        modifier = modifier,
        label = "⚙",
        description = "Controller settings",
        pressed = input.pressedButtons[ControllerButton.SETTINGS] == true,
        shape = RoundedCornerShape(16.dp),
        input = input,
        onPressed = { pressed ->
            input.setButton(ControllerButton.SETTINGS, pressed)
            if (pressed) onOpenSettings()
        },
        fontSize = 20.sp
    )
}

@Composable
private fun ControllerSettingsPanel(input: ControllerInputState, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF0131D2C),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = 0.75f)),
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { input.updateHapticsEnabled(!input.hapticsEnabled) }) {
                Text("HAPTICS ${if (input.hapticsEnabled) "ON" else "OFF"}", color = if (input.hapticsEnabled) NeonBlue else LabelWhite)
            }
            TextButton(onClick = { input.updateClickSoundsEnabled(!input.clickSoundsEnabled) }) {
                Text("SOUNDS ${if (input.clickSoundsEnabled) "ON" else "MUTED"}", color = if (input.clickSoundsEnabled) NeonBlue else LabelWhite)
            }
            TextButton(onClick = { input.updateStickDeadZone(input.stickDeadZone - 0.01f) }) {
                Text("DZ−", color = LabelWhite)
            }
            Text("DEAD ZONE ${(input.stickDeadZone * 100f).roundToInt()}%", color = LabelWhite, fontSize = 11.sp)
            TextButton(onClick = { input.updateStickDeadZone(input.stickDeadZone + 0.01f) }) {
                Text("DZ+", color = LabelWhite)
            }
        }
    }
}

@Composable
private fun AnalogStick(
    input: ControllerInputState,
    modifier: Modifier,
    label: String,
    value: Offset,
    pressed: Boolean,
    onValue: (Offset) -> Unit,
    onClick: (Boolean) -> Unit,
    accent: Color = NeonBlue,
    showLabel: Boolean = true
) {
    val pressFeedback = rememberInputFeedback(input)
    val animatedX by animateFloatAsState(value.x, spring(dampingRatio = 0.72f, stiffness = 410f), label = "$label stick X return")
    val animatedY by animateFloatAsState(value.y, spring(dampingRatio = 0.72f, stiffness = 410f), label = "$label stick Y return")
    Box(
        modifier = modifier
            .shadow(18.dp, CircleShape, clip = false)
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = minOf(size.width, size.height).toFloat() * 0.34f
                    var moved = false
                    var clickHeld = false
                    fun update(position: Offset) {
                        val dx = position.x - center.x
                        val dy = position.y - center.y
                        val distance = hypot(dx, dy)
                        val scale = if (distance > radius) radius / distance else 1f
                        val x = (dx * scale / radius).coerceIn(-1f, 1f)
                        val y = (-dy * scale / radius).coerceIn(-1f, 1f)
                        moved = moved || hypot(x, y) > 0.14f
                        val deadZone = if (hypot(x, y) < input.stickDeadZone) Offset.Zero else Offset(x, y)
                        onValue(deadZone)
                        val nextClickHeld = !moved
                        if (nextClickHeld && !clickHeld) {
                            clickHeld = true
                            onClick(true)
                            pressFeedback()
                        } else if (!nextClickHeld && clickHeld) {
                            clickHeld = false
                            onClick(false)
                        }
                    }
                    update(down.position)
                    var isPressed = true
                    try {
                        while (isPressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            update(change.position)
                            isPressed = change.pressed
                        }
                    } finally {
                        onValue(Offset.Zero)
                        if (clickHeld) onClick(false)
                    }
                }
            }
            .semantics {
                contentDescription = "$label analog stick"
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.48f
            drawCircle(accent.copy(alpha = 0.10f), radius = radius * 1.06f, center = center)
            drawCircle(accent.copy(alpha = if (pressed) 0.22f else 0.12f), radius = radius * 0.98f, center = center, style = Stroke(10.dp.toPx()))
            drawCircle(Color(0xFF04070D), radius = radius, center = center)
            drawCircle(Color(0xFF1A273B), radius = radius * 0.94f, center = center, style = Stroke(8.dp.toPx()))
            drawCircle(Color(0xFF101A2A), radius = radius * 0.81f, center = center, style = Stroke(3.dp.toPx()))
            drawCircle(
                Brush.sweepGradient(listOf(Color.White.copy(alpha = 0.58f), accent.copy(alpha = 0.88f), accent.copy(alpha = 0.42f), Color.White.copy(alpha = 0.58f))),
                radius = radius * 0.88f,
                center = center,
                style = Stroke(if (pressed) 3.dp.toPx() else 2.5.dp.toPx())
            )
            drawCircle(accent.copy(alpha = 0.18f), radius = radius * 0.66f, center = center)
            for (row in -5..5) {
                for (column in -5..5) {
                    if (column * column + row * row <= 24) {
                        val offset = Offset(column * 5.dp.toPx(), row * 5.dp.toPx())
                        drawCircle(Color(0xFF8092AC).copy(alpha = 0.12f), 1.dp.toPx(), center + offset)
                    }
                }
            }
            val knobCenter = center + Offset(animatedX, -animatedY) * (radius * 0.68f)
            drawCircle(Color(0xFF05080E), radius = radius * 0.56f, center = knobCenter + Offset(0f, 3.dp.toPx()))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF52647D), Color(0xFF182233), Color(0xFF080D16)), center = knobCenter, radius = radius * 0.58f),
                radius = radius * 0.55f,
                center = knobCenter
            )
            for (row in -4..4) {
                for (column in -4..4) {
                    if (column * column + row * row <= 13) {
                        drawCircle(
                            Color(0xFFB9C9E1).copy(alpha = 0.14f),
                            radius = 1.dp.toPx(),
                            center = knobCenter + Offset(column * 7.dp.toPx(), row * 7.dp.toPx())
                        )
                    }
                }
            }
            drawCircle(Color(0xFF8095B5).copy(alpha = 0.5f), radius = radius * 0.55f, center = knobCenter, style = Stroke(1.5.dp.toPx()))
        }
        if (showLabel) {
            Text(
                text = label,
                modifier = Modifier.graphicsLayer {
                    translationX = animatedX * size.width * 0.326f
                    translationY = -animatedY * size.height * 0.326f
                },
                color = Color(0xFF9AAECC),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TouchpadControl(modifier: Modifier, input: ControllerInputState) {
    val isTouched = input.activeTouchPoints > 0
    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(34.dp), clip = false)
            .clip(RoundedCornerShape(34.dp))
            .background(
                Brush.verticalGradient(
                    if (isTouched) listOf(Color(0xFF203B5B), Color(0xFF0C1D32), Color(0xFF102139))
                    else listOf(Color(0xFF162337), Color(0xFF08111F), Color(0xFF0A111C))
                )
            )
            .border(
                if (isTouched) 3.dp else 2.dp,
                (if (isTouched) NeonBlue else Color(0xFF607895)).copy(alpha = if (isTouched) 0.95f else 0.72f),
                RoundedCornerShape(34.dp)
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val start = down.position
                    var end = start
                    var maxPointers = 1
                    var gesture = "cancelled"
                    var completed = false
                    input.setTouchpad(1)
                    try {
                        var anyPressed = true
                        while (anyPressed) {
                            val event = awaitPointerEvent()
                            val active = event.changes.filter { it.pressed }
                            maxPointers = maxOf(maxPointers, active.size)
                            input.setTouchpad(active.size)
                            active.firstOrNull()?.let { end = it.position }
                            event.changes.forEach { it.consume() }
                            anyPressed = active.isNotEmpty()
                        }
                        val delta = end - start
                        gesture = when {
                            maxPointers > 1 -> "${maxPointers}-finger touch"
                            hypot(delta.x, delta.y) > 22.dp.toPx() -> "swipe"
                            else -> "tap"
                        }
                        completed = true
                    } finally {
                        input.setTouchpad(0, if (completed) gesture else "cancelled")
                    }
                }
            }
            .semantics {
                contentDescription = "Touchpad, ${input.activeTouchPoints} active touch points; ${input.lastTouchpadGesture}"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gap = 16.dp.toPx()
            for (x in 1..(size.width / gap).toInt()) {
                for (y in 1..(size.height / gap).toInt()) {
                    drawCircle(
                        Color(0xFF6B83A2).copy(alpha = 0.18f),
                        radius = 1.5.dp.toPx(),
                        center = Offset(x * gap, y * gap)
                    )
                }
            }
            drawLine(NeonBlue.copy(alpha = 0.72f), Offset(size.width * 0.34f, 4.dp.toPx()), Offset(size.width * 0.66f, 4.dp.toPx()), 3.dp.toPx())
        }
        Text("PS", color = Color(0xFF8599B6).copy(alpha = 0.58f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
}
