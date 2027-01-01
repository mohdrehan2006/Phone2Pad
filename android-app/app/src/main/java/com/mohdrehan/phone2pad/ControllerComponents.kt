package com.mohdrehan.phone2pad

import android.content.Context
import android.view.SoundEffectConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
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
import kotlin.math.hypot
import kotlin.math.roundToInt

private val ShellTop = Color(0xFF0D1625)
private val ShellBottom = Color(0xFF02050A)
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
fun PlayStationControllerScreen(connection: ConnectionConfig?, onBack: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("phone2pad_controller", Context.MODE_PRIVATE)
    }
    val input = remember(preferences) { ControllerInputState(preferences) }
    val connectionStatus = controllerConnectionStatus(input, ControllerType.PLAYSTATION, connection)
    val editor = remember(preferences) { LayoutEditor(preferences, ControllerType.PLAYSTATION) }
    val (motionAvailable, calibrateMotion) = rememberMotionControls(input)
    var showSettings by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(input) {
        onDispose { input.releaseAll() }
    }

    CompositionLocalProvider(LocalLayoutEditor provides editor) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color(0xFF050811)),
        contentAlignment = Alignment.Center
    ) {
        val controllerWidth = maxWidth
        val controllerHeight = maxHeight
        val shortSide = minOf(controllerWidth, controllerHeight)
        val faceClusterSize = minOf(shortSide * 0.46f, controllerWidth * 0.25f)
        val faceCenterX = controllerWidth * 0.865f
        val faceCenterY = controllerHeight * 0.49f
        val stickDiameter = shortSide * 0.33f
        val dpadDiameter = minOf(shortSide * 0.36f, controllerWidth * 0.19f)
        val smallControlDiameter = maxOf(38.dp, shortSide * 0.085f)
        val centerHorizontalWidth = maxOf(35.dp, shortSide * 0.08f)
        val centerHorizontalHeight = maxOf(24.dp, shortSide * 0.065f)
        val guideDiameter = maxOf(50.dp, shortSide * 0.14f)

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
                x = 0.065f,
                y = 0.14f,
                width = 0.19f,
                height = 0.11f,
                pressed = input.pressedButtons[ControllerButton.LEFT_SHOULDER] == true,
                onPressed = { input.setButton(ControllerButton.LEFT_SHOULDER, it) }
            )
            ShoulderControl(
                input = input,
                label = "R1",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.745f,
                y = 0.14f,
                width = 0.19f,
                height = 0.11f,
                pressed = input.pressedButtons[ControllerButton.RIGHT_SHOULDER] == true,
                onPressed = { input.setButton(ControllerButton.RIGHT_SHOULDER, it) }
            )

            TriggerControl(
                input = input,
                label = "L2",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.085f,
                y = 0.02f,
                width = 0.185f,
                height = 0.11f,
                value = input.leftTriggerValue,
                onValue = input::setLeftTrigger
            )
            TriggerControl(
                input = input,
                label = "R2",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.73f,
                y = 0.02f,
                width = 0.185f,
                height = 0.11f,
                value = input.rightTriggerValue,
                onValue = input::setRightTrigger
            )

            DPadControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.17f, controllerHeight * 0.50f, dpadDiameter, "DPAD"),
                input = input
            )

            FaceCluster(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX, faceCenterY, faceClusterSize, "FACE_CLUSTER"),
                input = input,
                controller = ControllerType.PLAYSTATION
            )

            AnalogStick(
                input = input,
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.32f, controllerHeight * 0.69f, stickDiameter, "L3"),
                label = "L3",
                value = input.leftStickValue,
                pressed = input.pressedButtons[ControllerButton.L3] == true,
                onValue = input::setLeftStick,
                onClick = { input.setButton(ControllerButton.L3, it) }
            )
            AnalogStick(
                input = input,
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.69f, controllerHeight * 0.69f, stickDiameter, "R3"),
                label = "R3",
                value = input.rightStickValue,
                pressed = input.pressedButtons[ControllerButton.R3] == true,
                onValue = input::setRightStick,
                onClick = { input.setButton(ControllerButton.R3, it) }
            )

            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.34f, controllerHeight * 0.445f, smallControlDiameter, "SHARE"),
                label = "▣",
                description = "Share",
                button = ControllerButton.SHARE,
                shape = RoundedCornerShape(14.dp),
                input = input,
                iconAsset = R.drawable.ps_share_icon
            )
            CenterControl(
                modifier = Modifier.centeredRectAt(controllerWidth, controllerHeight, controllerWidth * 0.425f, controllerHeight * 0.445f, centerHorizontalWidth, centerHorizontalHeight, "KEYBOARD"),
                label = "⌨",
                description = "Keyboard shortcut",
                button = ControllerButton.KEYBOARD,
                shape = RoundedCornerShape(8.dp),
                input = input,
                iconAsset = R.drawable.ps_keyboard_icon,
                iconSize = 20.dp
            )
            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.50f, controllerHeight * 0.445f, guideDiameter, "GUIDE"),
                label = "PS",
                description = "PlayStation button",
                button = ControllerButton.GUIDE,
                shape = CircleShape,
                input = input,
                brandMark = "playstation",
                metallicRing = true,
                lowerNeonArc = true
            )
            SettingsControl(
                modifier = Modifier.centeredRectAt(controllerWidth, controllerHeight, controllerWidth * 0.575f, controllerHeight * 0.445f, centerHorizontalWidth, centerHorizontalHeight, "SETTINGS"),
                input = input,
                iconAsset = R.drawable.ps_settings_icon,
                onOpenSettings = { showSettings = !showSettings },
                iconSize = 20.dp
            )
            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.66f, controllerHeight * 0.445f, smallControlDiameter, "MENU"),
                label = "☰",
                description = "Options",
                button = ControllerButton.MENU,
                shape = RoundedCornerShape(14.dp),
                input = input,
                iconAsset = R.drawable.ps_options_icon
            )

            if (editor.editing) {
                LayoutEditorBar(editor, input, Modifier.align(Alignment.TopCenter).background(Color(0xE0101827)))
            }
            if (showSettings && !editor.editing) {
                ControllerSettingsPanel(
                    input = input,
                    motionAvailable = motionAvailable,
                    calibrateMotion = calibrateMotion,
                    connectionStatus = connectionStatus,
                    onEditLayout = { showSettings = false; editor.toggle(input) },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 112.dp)
                )
            }
        }
    }
    }
}

@Composable
fun XboxControllerScreen(connection: ConnectionConfig?, onBack: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("phone2pad_controller", Context.MODE_PRIVATE)
    }
    val input = remember(preferences) { ControllerInputState(preferences) }
    val connectionStatus = controllerConnectionStatus(input, ControllerType.XBOX, connection)
    val editor = remember(preferences) { LayoutEditor(preferences, ControllerType.XBOX) }
    val (motionAvailable, calibrateMotion) = rememberMotionControls(input)
    var showSettings by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(input) {
        onDispose { input.releaseAll() }
    }

    CompositionLocalProvider(LocalLayoutEditor provides editor) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color(0xFF05080B)),
        contentAlignment = Alignment.Center
    ) {
        val controllerWidth = maxWidth
        val controllerHeight = maxHeight
        val shortSide = minOf(controllerWidth, controllerHeight)
        val faceClusterSize = minOf(shortSide * 0.46f, controllerWidth * 0.25f)
        val faceCenterX = controllerWidth * 0.84f
        val faceCenterY = controllerHeight * 0.47f
        val stickDiameter = shortSide * 0.24f
        val dpadDiameter = minOf(shortSide * 0.34f, controllerWidth * 0.18f)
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
                y = 0.13f,
                width = 0.17f,
                height = 0.10f,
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
                y = 0.13f,
                width = 0.17f,
                height = 0.10f,
                pressed = input.pressedButtons[ControllerButton.RIGHT_SHOULDER] == true,
                onPressed = { input.setButton(ControllerButton.RIGHT_SHOULDER, it) },
                accent = Color(0xFFB4D1D7)
            )

            TactileSurface(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.50f, controllerHeight * 0.12f, guideDiameter, "GUIDE"),
                label = "",
                description = "Xbox guide button",
                pressed = input.pressedButtons[ControllerButton.GUIDE] == true,
                shape = CircleShape,
                input = input,
                accent = XboxGreen,
                onPressed = { input.setButton(ControllerButton.GUIDE, it) },
                fontSize = 37.sp,
                metallicRing = true,
                brandMark = "xbox",
                onLongPress = {
                    input.setButton(ControllerButton.GUIDE, false)
                    showSettings = !showSettings
                }
            )

            AnalogStick(
                input = input,
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.255f, controllerHeight * 0.40f, stickDiameter, "L3"),
                label = "L3",
                value = input.leftStickValue,
                pressed = input.pressedButtons[ControllerButton.L3] == true,
                onValue = input::setLeftStick,
                onClick = { input.setButton(ControllerButton.L3, it) },
                accent = XboxGreen,
                showLabel = false
            )

            DPadControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.385f, controllerHeight * 0.69f, dpadDiameter, "DPAD"),
                input = input,
                accent = XboxGreen
            )

            FaceCluster(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, faceCenterX, faceCenterY, faceClusterSize, "FACE_CLUSTER"),
                input = input,
                controller = ControllerType.XBOX
            )

            AnalogStick(
                input = input,
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.60f, controllerHeight * 0.655f, stickDiameter, "R3"),
                label = "R3",
                value = input.rightStickValue,
                pressed = input.pressedButtons[ControllerButton.R3] == true,
                onValue = input::setRightStick,
                onClick = { input.setButton(ControllerButton.R3, it) },
                accent = XboxGreen,
                showLabel = false
            )

            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.43f, controllerHeight * 0.35f, smallDiameter, "VIEW"),
                label = "▢",
                description = "View",
                button = ControllerButton.VIEW,
                shape = CircleShape,
                input = input,
                accent = Color(0xFFD0DDE5),
                iconAsset = R.drawable.xbox_view_icon
            )
            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.57f, controllerHeight * 0.35f, smallDiameter, "MENU"),
                label = "☰",
                description = "Menu",
                button = ControllerButton.MENU,
                shape = CircleShape,
                input = input,
                accent = Color(0xFFD0DDE5),
                iconAsset = R.drawable.xbox_menu_icon
            )
            CenterControl(
                modifier = Modifier.centeredAt(controllerWidth, controllerHeight, controllerWidth * 0.50f, controllerHeight * 0.445f, smallDiameter * 0.9f, "SHARE"),
                label = "⇧",
                description = "Share",
                button = ControllerButton.SHARE,
                shape = RoundedCornerShape(14.dp),
                input = input,
                accent = Color(0xFFD0DDE5),
                iconAsset = R.drawable.xbox_share_icon
            )

            TriggerControl(
                input = input,
                label = "LT",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.09f,
                y = 0.025f,
                width = 0.17f,
                height = 0.105f,
                value = input.leftTriggerValue,
                onValue = input::setLeftTrigger,
                accent = Color(0xFFB4D1D7)
            )
            TriggerControl(
                input = input,
                label = "RT",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.74f,
                y = 0.025f,
                width = 0.17f,
                height = 0.105f,
                value = input.rightTriggerValue,
                onValue = input::setRightTrigger,
                accent = Color(0xFFB4D1D7)
            )

            if (editor.editing) {
                LayoutEditorBar(editor, input, Modifier.align(Alignment.TopCenter).background(Color(0xE0101827)))
            }
            if (showSettings && !editor.editing) {
                ControllerSettingsPanel(
                    input = input,
                    motionAvailable = motionAvailable,
                    calibrateMotion = calibrateMotion,
                    connectionStatus = connectionStatus,
                    onEditLayout = { showSettings = false; editor.toggle(input) },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 112.dp)
                )
            }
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

@Composable
private fun Modifier.positioned(
    controllerWidth: Dp, controllerHeight: Dp, x: Float, y: Float, width: Float, height: Float, id: String
): Modifier = customControl(id, controllerWidth, controllerHeight,
    controllerWidth*x, controllerHeight*y, controllerWidth*width, controllerHeight*height)

@Composable
private fun Modifier.centeredAt(
    controllerWidth: Dp, controllerHeight: Dp, centerX: Dp, centerY: Dp, diameter: Dp, id: String
): Modifier = customControl(id, controllerWidth, controllerHeight,
    centerX-diameter/2f, centerY-diameter/2f, diameter, diameter)

@Composable
private fun Modifier.centeredRectAt(
    controllerWidth: Dp, controllerHeight: Dp, centerX: Dp, centerY: Dp, width: Dp, height: Dp, id: String
): Modifier = customControl(id, controllerWidth, controllerHeight,
    centerX-width/2f, centerY-height/2f, width, height)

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
        drawPath(shell, Brush.verticalGradient(listOf(ShellTop, Color(0xFF070D18), ShellBottom)))
        drawPath(
            shell,
            Brush.radialGradient(
                listOf(Color(0xFF15305A).copy(alpha = 0.12f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.44f),
                radius = w * 0.62f
            )
        )
        drawPath(shell, EdgeBlue.copy(alpha = 0.05f), style = Stroke(width = 5.dp.toPx()))
        drawPath(shell, Color(0xFF142541), style = Stroke(width = 2.dp.toPx()))
        drawPath(shell, EdgeBlue.copy(alpha = 0.65f), style = Stroke(width = 1.dp.toPx()))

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
        modifier = Modifier.positioned(controllerWidth, controllerHeight, x, y, width, height, label),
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
            .positioned(controllerWidth, controllerHeight, x, y, width, height, label)
            .graphicsLayer { scaleX = triggerScale; scaleY = triggerScale; translationY = if (clampedValue > 0f) 2.dp.toPx() else 0f }
            .shadow(if (clampedValue > 0f) 4.dp else 10.dp, triggerShape(mirrored = label == "R2" || label == "RT"), clip = false)
            .clip(triggerShape(mirrored = label == "R2" || label == "RT"))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF526783), Color(0xFF172235), Color(0xFF080E19))
                )
            )
            .border(2.dp, accent.copy(alpha = 0.72f), triggerShape(mirrored = label == "R2" || label == "RT"))
            .pointerInput(label, input, input.editing) {
                if (input.editing) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    onValue((1f - down.position.y / size.height).coerceIn(0f, 1f))
                    pressFeedback()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed || !change.pressed) break
                            change.consume()
                            onValue((1f - change.position.y / size.height).coerceIn(0f, 1f))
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
    accent: Color = NeonBlue
) {
    val feedback by rememberUpdatedState(rememberInputFeedback(input))
    val directionLabels = buildList {
        if (input.pressedButtons[ControllerButton.DPAD_UP] == true) add("Up")
        if (input.pressedButtons[ControllerButton.DPAD_DOWN] == true) add("Down")
        if (input.pressedButtons[ControllerButton.DPAD_LEFT] == true) add("Left")
        if (input.pressedButtons[ControllerButton.DPAD_RIGHT] == true) add("Right")
    }
    Canvas(
        modifier = modifier
            .pointerInput(input, input.editing) {
                if (input.editing) return@pointerInput
                awaitEachGesture {
                    val activePointers = linkedMapOf<androidx.compose.ui.input.pointer.PointerId, Set<ControllerButton>>()
                    var lastDirections = emptySet<ControllerButton>()
                    fun updateDirections() {
                        val directions = activePointers.values.flatten().toSet()
                        if (directions != lastDirections) {
                            input.setDirectionalButtons(directions)
                            if ((directions - lastDirections).isNotEmpty()) feedback()
                            lastDirections = directions
                        }
                    }
                    try {
                        val firstDown = awaitFirstDown()
                        firstDown.consume()
                        activePointers[firstDown.id] = DPadGeometry.directions(
                            firstDown.position.x, firstDown.position.y, size.width.toFloat(), size.height.toFloat()
                        )
                        updateDirections()
                        while (activePointers.isNotEmpty()) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { change ->
                                if (change.isConsumed || !change.pressed) {
                                    if (activePointers.remove(change.id) != null && !change.isConsumed) change.consume()
                                } else if (change.id in activePointers || !change.previousPressed) {
                                    activePointers[change.id] = DPadGeometry.directions(
                                        change.position.x, change.position.y, size.width.toFloat(), size.height.toFloat()
                                    )
                                    change.consume()
                                }
                            }
                            updateDirections()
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
        val unit = size.minDimension
        val radius = unit * 0.48f
        drawCircle(Color(0xFF04070D), radius, center)
        drawCircle(Color(0xFF263B55), radius * 0.94f, center, style = Stroke(2.dp.toPx()))

        // One small square per direction, with a visible gap at every corner.
        // The arrow is vector-drawn in the center of its own segment, independent of fonts.
        val side = unit * DPadGeometry.SEGMENT_FRACTION
        val distance = unit * DPadGeometry.SEGMENT_DISTANCE
        val corner = androidx.compose.ui.geometry.CornerRadius(side * 0.22f)
        fun segment(button: ControllerButton, axis: Offset) {
            val active = input.pressedButtons[button] == true
            val c = center + axis * distance
            val topLeft = c - Offset(side / 2f, side / 2f)
            val segmentSize = androidx.compose.ui.geometry.Size(side, side)
            drawRoundRect(
                Brush.verticalGradient(
                    if (active) listOf(accent.copy(alpha = 0.75f), accent.copy(alpha = 0.32f), Color(0xFF0A1018))
                    else listOf(Color(0xFF27374E), Color(0xFF111B2A), Color(0xFF080E18)),
                    startY = topLeft.y,
                    endY = topLeft.y + side
                ),
                topLeft, segmentSize, corner
            )
            drawRoundRect(
                if (active) accent else Color(0xFF7489A6).copy(alpha = 0.55f),
                topLeft, segmentSize, corner,
                style = Stroke(if (active) 2.dp.toPx() else 1.dp.toPx())
            )
            val tangent = Offset(-axis.y, axis.x)
            val tip = c + axis * (side * 0.14f)
            val base = c - axis * (side * 0.12f)
            val arrow = Path().apply {
                moveTo((base + tangent * (side * 0.18f)).x, (base + tangent * (side * 0.18f)).y)
                lineTo(tip.x, tip.y)
                lineTo((base - tangent * (side * 0.18f)).x, (base - tangent * (side * 0.18f)).y)
                close()
            }
            drawPath(arrow, if (active) Color.White else LabelWhite)
        }
        segment(ControllerButton.DPAD_UP, Offset(0f, -1f))
        segment(ControllerButton.DPAD_DOWN, Offset(0f, 1f))
        segment(ControllerButton.DPAD_LEFT, Offset(-1f, 0f))
        segment(ControllerButton.DPAD_RIGHT, Offset(1f, 0f))
    }
}

@Composable
private fun FaceCluster(modifier: Modifier, input: ControllerInputState, controller: ControllerType) {
    val ps = controller == ControllerType.PLAYSTATION
    val feedback by rememberUpdatedState(rememberInputFeedback(input))
    val accent = if (ps) NeonBlue else XboxGreen
    val labels = if (ps) listOf("Triangle", "Circle", "Cross", "Square") else listOf("Y", "B", "A", "X")
    val assets = if (ps) listOf(R.drawable.ps_face_triangle, R.drawable.ps_face_circle,
        R.drawable.ps_face_cross, R.drawable.ps_face_square) else listOf(R.drawable.xbox_face_y,
        R.drawable.xbox_face_b, R.drawable.xbox_face_a, R.drawable.xbox_face_x)
    val buttons = listOf(ControllerButton.FACE_TOP, ControllerButton.FACE_RIGHT,
        ControllerButton.FACE_BOTTOM, ControllerButton.FACE_LEFT)
    val axes = listOf(Offset(0f,-1f), Offset(1f,0f), Offset(0f,1f), Offset(-1f,0f))
    BoxWithConstraints(modifier = modifier
        .pointerInput(input, input.editing, input.suspended) {
            if (input.editing || input.suspended) return@pointerInput
            awaitEachGesture {
                val touches = linkedMapOf<androidx.compose.ui.input.pointer.PointerId, Set<ControllerButton>>()
                var previous = emptySet<ControllerButton>()
                fun publish() {
                    val next = touches.values.flatten().toSet()
                    if (next != previous) {
                        input.setFaceButtons(next)
                        if ((next - previous).isNotEmpty()) feedback()
                        previous = next
                    }
                }
                fun buttonsAt(position: Offset) = FaceGeometry.buttons(position.x, position.y,
                    size.width.toFloat(), size.height.toFloat())
                try {
                    val down = awaitFirstDown()
                    down.consume()
                    touches[down.id] = buttonsAt(down.position)
                    publish()
                    while (touches.isNotEmpty()) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.isConsumed || !change.pressed) {
                                if (touches.remove(change.id) != null && !change.isConsumed) change.consume()
                            } else if (change.id in touches || !change.previousPressed) {
                                touches[change.id] = buttonsAt(change.position)
                                change.consume()
                            }
                        }
                        publish()
                    }
                } finally { input.setFaceButtons(emptySet()) }
            }
        }.semantics { contentDescription = "Face buttons: tap two-button plus zones for combos" }) {
        val unit = minOf(maxWidth, maxHeight)
        val centerX = maxWidth / 2f
        val centerY = maxHeight / 2f
        val diameter = unit * FaceGeometry.BUTTON_FRACTION
        val distance = unit * FaceGeometry.BUTTON_DISTANCE
        // The corner chips are intentional two-button targets, not overlapping hit boxes.
        for (index in 0..3) {
            val next = (index+1)%4
            val corner = axes[index] + axes[next]
            val combo = unit * FaceGeometry.COMBO_FRACTION
            val active = input.pressedButtons[buttons[index]] == true && input.pressedButtons[buttons[next]] == true
            if (active) {
                Box(modifier = Modifier.offset(centerX + unit*FaceGeometry.COMBO_DISTANCE*corner.x-combo/2f,
                    centerY + unit*FaceGeometry.COMBO_DISTANCE*corner.y-combo/2f).size(combo)
                    .clip(CircleShape).background(accent)
                    .border(1.dp, Color.White, CircleShape)
                    .semantics { contentDescription = "${labels[index]} and ${labels[next]} combo active" },
                    contentAlignment = Alignment.Center) {
                    Text("+", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
        for (index in 0..3) {
            val active = input.pressedButtons[buttons[index]] == true
            val axis = axes[index]
            Box(modifier = Modifier.offset(centerX+distance*axis.x-diameter/2f,
                centerY+distance*axis.y-diameter/2f).size(diameter)
                .graphicsLayer { scaleX = if (active) .92f else 1f; scaleY = scaleX },
                contentAlignment = Alignment.Center) {
                Image(painterResource(assets[index]), contentDescription = labels[index],
                    contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                if (active) Box(Modifier.fillMaxSize().clip(CircleShape)
                    .background(accent.copy(alpha=.16f)).border(2.dp, accent, CircleShape))
            }
        }
    }
}

@Composable
private fun CenterControl(
    modifier: Modifier,
    label: String,
    description: String,
    button: ControllerButton,
    shape: androidx.compose.ui.graphics.Shape,
    input: ControllerInputState,
    accent: Color = NeonBlue,
    brandMark: String? = null,
    iconAsset: Int? = null,
    iconSize: Dp = 23.dp,
    metallicRing: Boolean = false,
    lowerNeonArc: Boolean = false
) {
    TactileSurface(
        modifier = modifier,
        label = label,
        description = description,
        pressed = input.pressedButtons[button] == true,
        shape = shape,
        input = input,
        accent = accent,
        onPressed = { input.setButton(button, it) },
        fontSize = if (label == "PS") 18.sp else 16.sp,
        metallicRing = metallicRing,
        lowerNeonArc = lowerNeonArc,
        brandMark = brandMark,
        iconAsset = iconAsset,
        iconSize = iconSize,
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
    metallicRing: Boolean = false,
    lowerNeonArc: Boolean = false,
    brandMark: String? = null,
    iconAsset: Int? = null,
    iconSize: Dp = 23.dp,
    surfaceAsset: Int? = null,
    ringAccent: Color = accent,
    onLongPress: (() -> Unit)? = null
) {
    val pressFeedback by rememberUpdatedState(rememberInputFeedback(input))
    val pressCallback by rememberUpdatedState(onPressed)
    val longPressCallback by rememberUpdatedState(onLongPress)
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
            .pointerInput(description, input, input.editing) {
                if (input.editing) return@pointerInput
                awaitEachGesture {
                    val activePointers = mutableSetOf<androidx.compose.ui.input.pointer.PointerId>()
                    try {
                        val down = awaitFirstDown()
                        down.consume()
                        activePointers += down.id
                        var longPressHandled = false
                        pressCallback(true)
                        pressFeedback()
                        while (activePointers.isNotEmpty()) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { change ->
                                val movement = hypot(change.position.x - down.position.x, change.position.y - down.position.y)
                                val heldMillis = change.uptimeMillis - down.uptimeMillis
                                if (change.id == down.id && !longPressHandled &&
                                    heldMillis >= viewConfiguration.longPressTimeoutMillis && movement <= viewConfiguration.touchSlop
                                ) {
                                    longPressHandled = true
                                    longPressCallback?.invoke()
                                }
                                if (change.isConsumed || !change.pressed) {
                                    if (activePointers.remove(change.id) && !change.isConsumed) change.consume()
                                } else if (change.id in activePointers || !change.previousPressed) {
                                    activePointers += change.id
                                    change.consume()
                                }
                            }
                        }
                    } finally {
                        pressCallback(false)
                    }
                }
            }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed) 2.dp.toPx() else 0f
            }
            .shadow(shadowDepth, shape, clip = false)
            .clip(shape)
            .background(surfaceBrush)
            .then(if (surfaceAsset == null) Modifier.border(if (pressed) 2.dp else 1.5.dp, ringAccent.copy(alpha = if (pressed) 0.95f else 0.55f), shape) else Modifier)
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
        if (surfaceAsset != null) {
            Image(
                painter = painterResource(surfaceAsset),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            if (pressed) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(accent.copy(alpha = 0.20f), accent.copy(alpha = 0.05f), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.54f
                        ),
                        radius = size.minDimension * 0.47f,
                        center = center
                    )
                    drawCircle(Color(0xFF07101B).copy(alpha = 0.14f), radius = size.minDimension * 0.47f, center = center, style = Stroke(width = 2.dp.toPx()))
                }
            }
        } else if (metallicRing || lowerNeonArc) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.47f
                if (lowerNeonArc) {
                    drawCircle(Color(0xFF7186A3).copy(alpha = 0.5f), radius = radius, style = Stroke(width = 2.dp.toPx()))
                    drawArc(
                        ringAccent.copy(alpha = 0.14f),
                        startAngle = 38f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        ringAccent.copy(alpha = if (pressed) 1f else 0.92f),
                        startAngle = 38f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    drawCircle(
                        Brush.sweepGradient(
                            listOf(Color(0xFF6D829D), ringAccent.copy(alpha = 0.9f), Color(0xFF27374E), ringAccent.copy(alpha = 0.7f), Color(0xFF6D829D))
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
        }
        if (surfaceAsset == null && brandMark != null) {
            Image(
                painter = painterResource(if (brandMark == "xbox") R.drawable.xbox_mark else R.drawable.playstation_mark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(10.dp),
                colorFilter = if (brandMark == "playstation") ColorFilter.tint(Color(0xFFE3ECFF)) else null
            )
        } else if (surfaceAsset == null && iconAsset != null && subLabel != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Image(
                    painter = painterResource(iconAsset),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(22.dp, 18.dp)
                )
                Text(subLabel, color = LabelWhite.copy(alpha = 0.86f), fontSize = 7.sp, lineHeight = 8.sp, fontWeight = FontWeight.SemiBold)
            }
        } else if (surfaceAsset == null && iconAsset != null) {
            Image(
                painter = painterResource(iconAsset),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(iconSize)
            )
        } else if (surfaceAsset == null && subLabel != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(label, color = if (pressed) Color.White else accent, fontSize = fontSize, lineHeight = fontSize, fontWeight = FontWeight.Bold)
                Text(subLabel, color = LabelWhite.copy(alpha = 0.86f), fontSize = 7.sp, lineHeight = 8.sp, fontWeight = FontWeight.SemiBold)
            }
        } else if (surfaceAsset == null) {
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
            if (!input.editing && hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            if (!input.editing && soundsEnabled) view.playSoundEffect(SoundEffectConstants.CLICK)
        }
    }
}

@Composable
private fun SettingsControl(
    modifier: Modifier,
    input: ControllerInputState,
    iconAsset: Int,
    onOpenSettings: () -> Unit,
    iconSize: Dp = 23.dp
) {
    TactileSurface(
        modifier = modifier,
        label = "",
        description = "Controller settings",
        pressed = input.pressedButtons[ControllerButton.SETTINGS] == true,
        shape = RoundedCornerShape(8.dp),
        input = input,
        iconAsset = iconAsset,
        onPressed = { pressed ->
            input.setButton(ControllerButton.SETTINGS, pressed)
            if (pressed && !input.editing) onOpenSettings()
        },
        fontSize = 16.sp,
        iconSize = iconSize
    )
}

@Composable
private fun ControllerSettingsPanel(
    input: ControllerInputState,
    motionAvailable: Boolean,
    calibrateMotion: () -> Unit,
    connectionStatus: String,
    onEditLayout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF0131D2C),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = 0.75f)),
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(connectionStatus, color = LabelWhite, fontSize = 11.sp)
            TextButton(onClick = onEditLayout) { Text("EDIT LAYOUT", color = NeonBlue) }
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
            TextButton(enabled=motionAvailable,onClick={input.updateMotionEnabled(!input.motionEnabled)}) {
                Text(if (input.motionEnabled) "TILT ON" else "TILT OFF",color=LabelWhite)
            }
            TextButton(enabled=motionAvailable && input.motionEnabled,onClick=calibrateMotion) { Text("CALIBRATE",color=LabelWhite) }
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
    var isDragging by remember(label) { mutableStateOf(false) }
    val animatedX by animateFloatAsState(
        targetValue = if (isDragging) value.x else 0f,
        animationSpec = if (isDragging) snap() else spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "$label stick X"
    )
    val animatedY by animateFloatAsState(
        targetValue = if (isDragging) value.y else 0f,
        animationSpec = if (isDragging) snap() else spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "$label stick Y"
    )
    Box(
        modifier = modifier
            .shadow(18.dp, CircleShape, clip = false)
            .pointerInput(label, input, input.editing) {
                if (input.editing) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    isDragging = true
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
                        // Snap while held; spring only when the pointer is released.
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
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed || !change.pressed) break
                            change.consume()
                            update(change.position)
                        }
                    } finally {
                        onValue(Offset.Zero)
                        if (clickHeld) onClick(false)
                        isDragging = false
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
            drawCircle(accent.copy(alpha = 0.07f), radius = radius * 1.06f, center = center)
            drawArc(
                accent.copy(alpha = if (pressed) 0.34f else 0.20f),
                startAngle = 24f,
                sweepAngle = 132f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 1.02f, center.y - radius * 1.02f),
                size = androidx.compose.ui.geometry.Size(radius * 2.04f, radius * 2.04f),
                style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(Color(0xFF52657E).copy(alpha = 0.52f), radius = radius * 0.98f, center = center, style = Stroke(7.dp.toPx()))
            drawCircle(Color(0xFF04070D), radius = radius, center = center)
            drawCircle(Color(0xFF1A273B), radius = radius * 0.94f, center = center, style = Stroke(8.dp.toPx()))
            drawCircle(Color(0xFF101A2A), radius = radius * 0.81f, center = center, style = Stroke(3.dp.toPx()))
            drawCircle(
                Color(0xFF758AA6).copy(alpha = if (pressed) 0.82f else 0.66f),
                radius = radius * 0.88f,
                center = center,
                style = Stroke(if (pressed) 3.dp.toPx() else 2.5.dp.toPx())
            )
            drawArc(
                accent.copy(alpha = if (pressed) 0.98f else 0.78f),
                startAngle = 24f,
                sweepAngle = 132f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 0.88f),
                size = androidx.compose.ui.geometry.Size(radius * 1.76f, radius * 1.76f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            val knobCenter = center + Offset(animatedX, -animatedY) * (radius * 0.68f)
            drawCircle(Color(0xFF05080E), radius = radius * 0.78f, center = knobCenter + Offset(0f, 4.dp.toPx()))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF52647D), Color(0xFF27364B), Color(0xFF0B111C)), center = knobCenter, radius = radius * 0.80f),
                radius = radius * 0.77f,
                center = knobCenter
            )
            val weavePitch = radius * 0.085f
            for (ring in 0..3) {
                val ringRadius = radius * (0.59f + ring * 0.045f)
                val segments = (2f * PI.toFloat() * ringRadius / weavePitch).roundToInt()
                for (segment in 0 until segments) {
                    val angle = 2f * PI.toFloat() * segment / segments + ring * 0.035f
                    val radial = Offset(kotlin.math.cos(angle), kotlin.math.sin(angle))
                    val tangent = Offset(-radial.y, radial.x)
                    val point = knobCenter + radial * ringRadius
                    val thread = Color(0xFFB9C9E1).copy(alpha = if (ring % 2 == 0) 0.22f else 0.15f)
                    drawLine(
                        thread,
                        point - tangent * (weavePitch * 0.25f) - radial * (weavePitch * 0.12f),
                        point + tangent * (weavePitch * 0.25f) + radial * (weavePitch * 0.12f),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    if ((segment + ring) % 2 == 0) {
                        drawLine(
                            thread.copy(alpha = 0.10f),
                            point - tangent * (weavePitch * 0.18f) + radial * (weavePitch * 0.16f),
                            point + tangent * (weavePitch * 0.18f) - radial * (weavePitch * 0.16f),
                            strokeWidth = 0.7.dp.toPx()
                        )
                    }
                }
            }
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF3B4B62), Color(0xFF111A29), Color(0xFF070B12)), center = knobCenter, radius = radius * 0.59f),
                radius = radius * 0.56f,
                center = knobCenter
            )
            drawCircle(Color(0xFF8095B5).copy(alpha = 0.58f), radius = radius * 0.56f, center = knobCenter, style = Stroke(1.5.dp.toPx()))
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
