package com.mohdrehan.phone2pad

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.material3.Text
import kotlin.math.hypot

private val ShellTop = Color(0xFF151E2D)
private val ShellBottom = Color(0xFF03060C)
private val EdgeBlue = Color(0xFF1C65D8)
private val NeonBlue = Color(0xFF00A9FF)
private val LabelWhite = Color(0xFFE6EEFF)
private val ButtonDark = Color(0xFF101827)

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

@Composable
fun PlayStationControllerScreen() {
    val input = remember { ControllerInputState() }
    DisposableEffect(input) {
        onDispose { input.releaseAll() }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color(0xFF050811)),
        contentAlignment = Alignment.Center
    ) {
        val controllerWidth = minOf(maxWidth, maxHeight * (16f / 9f))
        val controllerHeight = controllerWidth * (9f / 16f)

        Box(
            modifier = Modifier.size(controllerWidth, controllerHeight),
            contentAlignment = Alignment.TopStart
        ) {
            ControllerShell(Modifier.fillMaxSize())

            ShoulderControl(
                label = "L1",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.036f,
                y = 0.095f,
                width = 0.19f,
                height = 0.135f,
                pressed = input.pressedButtons[ControllerButton.L1] == true,
                onPressed = { input.setButton(ControllerButton.L1, it) }
            )
            ShoulderControl(
                label = "R1",
                controllerWidth = controllerWidth,
                controllerHeight = controllerHeight,
                x = 0.774f,
                y = 0.095f,
                width = 0.19f,
                height = 0.135f,
                pressed = input.pressedButtons[ControllerButton.R1] == true,
                onPressed = { input.setButton(ControllerButton.R1, it) }
            )

            TriggerControl(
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
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.038f, 0.265f, 0.19f, 0.34f),
                input = input
            )

            TouchpadControl(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.322f, 0.158f, 0.354f, 0.355f),
                input = input
            )

            FaceButton(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.802f, 0.238f, 0.115f, 0.13f),
                label = "△",
                description = "Triangle",
                button = ControllerButton.TRIANGLE,
                color = Color(0xFF29D8C8),
                input = input
            )
            FaceButton(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.741f, 0.348f, 0.115f, 0.13f),
                label = "□",
                description = "Square",
                button = ControllerButton.SQUARE,
                color = Color(0xFFED79D1),
                input = input
            )
            FaceButton(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.864f, 0.348f, 0.115f, 0.13f),
                label = "○",
                description = "Circle",
                button = ControllerButton.CIRCLE,
                color = Color(0xFFFF6679),
                input = input
            )
            FaceButton(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.802f, 0.457f, 0.115f, 0.13f),
                label = "×",
                description = "Cross",
                button = ControllerButton.CROSS,
                color = Color(0xFF61A2FF),
                input = input
            )

            AnalogStick(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.181f, 0.495f, 0.178f, 0.29f),
                label = "L3",
                value = input.leftStickValue,
                pressed = input.pressedButtons[ControllerButton.L3] == true,
                onValue = input::setLeftStick,
                onClick = { input.setButton(ControllerButton.L3, it) }
            )
            AnalogStick(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.641f, 0.495f, 0.178f, 0.29f),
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
                button = ControllerButton.OPTIONS,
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
                button = ControllerButton.PLAYSTATION,
                shape = CircleShape,
                input = input
            )
            CenterControl(
                modifier = Modifier.positioned(controllerWidth, controllerHeight, 0.558f, 0.55f, 0.07f, 0.12f),
                label = "⚙",
                description = "Settings shortcut",
                button = ControllerButton.SETTINGS,
                shape = RoundedCornerShape(16.dp),
                input = input
            )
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
    label: String,
    controllerWidth: Dp,
    controllerHeight: Dp,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    pressed: Boolean,
    onPressed: (Boolean) -> Unit
) {
    TactileSurface(
        modifier = Modifier.positioned(controllerWidth, controllerHeight, x, y, width, height),
        label = label,
        description = "$label shoulder button",
        pressed = pressed,
        shape = shoulderShape(mirrored = label == "R1"),
        onPressed = onPressed,
        fontSize = 22.sp
    )
}

@Composable
private fun TriggerControl(
    label: String,
    controllerWidth: Dp,
    controllerHeight: Dp,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    value: Float,
    onValue: (Float) -> Unit
) {
    val clampedValue = value.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .positioned(controllerWidth, controllerHeight, x, y, width, height)
            .shadow(10.dp, RoundedCornerShape(24.dp), clip = false)
            .clip(RoundedCornerShape(24.dp, 10.dp, 18.dp, 12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF526783), Color(0xFF172235), Color(0xFF080E19))
                )
            )
            .border(2.dp, Color(0xFF8BB8FF).copy(alpha = 0.72f), RoundedCornerShape(24.dp, 10.dp, 18.dp, 12.dp))
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onValue((1f - down.position.y / size.height).coerceIn(0.12f, 1f))
                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        onValue((1f - change.position.y / size.height).coerceIn(0f, 1f))
                        pressed = change.pressed
                    }
                    onValue(0f)
                }
            }
            .semantics {
                contentDescription = "$label analog trigger, ${(clampedValue * 100).toInt()} percent"
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        if (clampedValue > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxSize(fraction = clampedValue)
                    .background(Brush.verticalGradient(listOf(Color(0xFF57B6FF).copy(alpha = 0.15f), Color(0xFF168BFF).copy(alpha = 0.5f))))
            )
        }
        Text(label, color = LabelWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DPadControl(modifier: Modifier, input: ControllerInputState) {
    BoxWithConstraints(modifier = modifier) {
        val segmentWidth = maxWidth * 0.36f
        val segmentHeight = maxHeight * 0.36f
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(Color(0xFF050911), radius = size.minDimension * 0.42f, center = center)
            drawCircle(Color(0xFF314158), radius = size.minDimension * 0.42f, center = center, style = Stroke(2.dp.toPx()))
        }
        DPadSegment(
            modifier = Modifier.align(Alignment.TopCenter).size(segmentWidth, segmentHeight),
            label = "▲", description = "D-pad up", button = ControllerButton.DPAD_UP,
            pressed = input.pressedButtons[ControllerButton.DPAD_UP] == true,
            onPressed = { input.setButton(ControllerButton.DPAD_UP, it) }
        )
        DPadSegment(
            modifier = Modifier.align(Alignment.BottomCenter).size(segmentWidth, segmentHeight),
            label = "▼", description = "D-pad down", button = ControllerButton.DPAD_DOWN,
            pressed = input.pressedButtons[ControllerButton.DPAD_DOWN] == true,
            onPressed = { input.setButton(ControllerButton.DPAD_DOWN, it) }
        )
        DPadSegment(
            modifier = Modifier.align(Alignment.CenterStart).size(segmentWidth, segmentHeight),
            label = "◀", description = "D-pad left", button = ControllerButton.DPAD_LEFT,
            pressed = input.pressedButtons[ControllerButton.DPAD_LEFT] == true,
            onPressed = { input.setButton(ControllerButton.DPAD_LEFT, it) }
        )
        DPadSegment(
            modifier = Modifier.align(Alignment.CenterEnd).size(segmentWidth, segmentHeight),
            label = "▶", description = "D-pad right", button = ControllerButton.DPAD_RIGHT,
            pressed = input.pressedButtons[ControllerButton.DPAD_RIGHT] == true,
            onPressed = { input.setButton(ControllerButton.DPAD_RIGHT, it) }
        )
    }
}

@Composable
private fun DPadSegment(
    modifier: Modifier,
    label: String,
    description: String,
    button: ControllerButton,
    pressed: Boolean,
    onPressed: (Boolean) -> Unit
) {
    TactileSurface(
        modifier = modifier,
        label = label,
        description = description,
        pressed = pressed,
        shape = RoundedCornerShape(11.dp),
        onPressed = onPressed,
        fontSize = 20.sp
    )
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
        onPressed = { input.setButton(button, it) },
        fontSize = 34.sp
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
        onPressed = { input.setButton(button, it) },
        fontSize = if (label == "PS") 19.sp else 20.sp
    )
}

@Composable
private fun TactileSurface(
    modifier: Modifier,
    label: String,
    description: String,
    pressed: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    accent: Color = NeonBlue,
    onPressed: (Boolean) -> Unit,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    val surfaceBrush = if (pressed) {
        Brush.verticalGradient(listOf(Color(0xFF293D59), Color(0xFF10223A), Color(0xFF09111E)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF25334A), ButtonDark, Color(0xFF070B12)))
    }
    Box(
        modifier = modifier
            .shadow(if (pressed) 4.dp else 12.dp, shape, clip = false)
            .clip(shape)
            .background(surfaceBrush)
            .border(if (pressed) 2.dp else 1.5.dp, accent.copy(alpha = if (pressed) 0.95f else 0.55f), shape)
            .pointerInput(description) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onPressed(true)
                    try {
                        var isPressed = true
                        while (isPressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            isPressed = change.pressed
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
                    onPressed(false)
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (pressed) Color.White else accent,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AnalogStick(
    modifier: Modifier,
    label: String,
    value: Offset,
    pressed: Boolean,
    onValue: (Offset) -> Unit,
    onClick: (Boolean) -> Unit
) {
    Box(
        modifier = modifier
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = minOf(size.width, size.height).toFloat() * 0.34f
                    var moved = false
                    fun update(position: Offset) {
                        val dx = position.x - center.x
                        val dy = position.y - center.y
                        val distance = hypot(dx, dy)
                        val scale = if (distance > radius) radius / distance else 1f
                        val x = (dx * scale / radius).coerceIn(-1f, 1f)
                        val y = (-dy * scale / radius).coerceIn(-1f, 1f)
                        moved = moved || hypot(x, y) > 0.14f
                        val deadZone = if (hypot(x, y) < 0.08f) Offset.Zero else Offset(x, y)
                        onValue(deadZone)
                        onClick(!moved)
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
                        onClick(false)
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
            drawCircle(Color(0xFF04070D), radius = radius, center = center)
            drawCircle(Color(0xFF1A273B), radius = radius * 0.94f, center = center, style = Stroke(8.dp.toPx()))
            drawCircle(Color(0xFF101A2A), radius = radius * 0.81f, center = center, style = Stroke(3.dp.toPx()))
            drawCircle(NeonBlue.copy(alpha = if (pressed) 0.95f else 0.65f), radius = radius * 0.88f, center = center, style = Stroke(2.dp.toPx()))
            drawCircle(Color(0xFF168BFF).copy(alpha = 0.18f), radius = radius * 0.66f, center = center)
            for (row in -5..5) {
                for (column in -5..5) {
                    if (column * column + row * row <= 24) {
                        val offset = Offset(column * 5.dp.toPx(), row * 5.dp.toPx())
                        drawCircle(Color(0xFF8092AC).copy(alpha = 0.12f), 1.dp.toPx(), center + offset)
                    }
                }
            }
            val knobCenter = center + Offset(value.x, -value.y) * (radius * 0.68f)
            drawCircle(Color(0xFF05080E), radius = radius * 0.56f, center = knobCenter + Offset(0f, 3.dp.toPx()))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF52647D), Color(0xFF182233), Color(0xFF080D16)), center = knobCenter, radius = radius * 0.58f),
                radius = radius * 0.55f,
                center = knobCenter
            )
            drawCircle(Color(0xFF8095B5).copy(alpha = 0.5f), radius = radius * 0.55f, center = knobCenter, style = Stroke(1.5.dp.toPx()))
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
                    var start = down.position
                    var end = start
                    var maxPointers = 1
                    input.setTouchpad(1)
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
                    val gesture = when {
                        maxPointers > 1 -> "${maxPointers}-finger touch"
                        hypot(delta.x, delta.y) > 22.dp.toPx() -> "swipe"
                        else -> "tap"
                    }
                    input.setTouchpad(0, gesture)
                }
            }
            .semantics {
                contentDescription = "Touchpad, ${input.activeTouchPoints} active touch points; ${input.lastTouchpadGesture}"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gap = 16.dp.toPx()
            for (x in 8..(size.width / gap).toInt()) {
                for (y in 5..(size.height / gap).toInt()) {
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
