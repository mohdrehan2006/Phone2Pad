package com.mohdrehan.phone2pad

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.mohdrehan.phone2pad.ui.theme.Phone2PadTheme

private val AppBackground = Color(0xFF080B14)
private val PanelBackground = Color(0xFF111827)
private val MutedText = Color(0xFF929BB0)
private val PlayStationBlue = Color(0xFF397BFF)
private val XboxGreen = Color(0xFF35B86B)

enum class ControllerType {
    PLAYSTATION,
    XBOX
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Phone2PadTheme {
                Phone2PadApp()
            }
        }
    }
}

@Composable
fun Phone2PadApp() {
    var selectedControllerName by rememberSaveable { mutableStateOf<String?>(null) }
    var showControllerScreen by rememberSaveable { mutableStateOf(false) }
    var pcHost by rememberSaveable { mutableStateOf("") }
    var pcPort by rememberSaveable { mutableStateOf(PHONE2PAD_PORT) }
    var pcToken by remember { mutableStateOf("") }
    var showConnection by remember { mutableStateOf(false) }
    val connection = ConnectionConfig(pcHost, pcPort, pcToken).takeIf { it.isValid() }
    // A token is intentionally not stored in preferences or saved instance state.
    if (showConnection) {
        PcConnectionDialog(connection, onConnect = {
            pcHost = it?.host ?: ""
            pcPort = it?.port ?: PHONE2PAD_PORT
            pcToken = it?.token ?: ""
            showConnection = false
        }, onDismiss = { showConnection = false })
    }
    val selectedController = selectedControllerName
        ?.let { name -> ControllerType.entries.firstOrNull { it.name == name } }
    val activity = LocalContext.current as? Activity
    val controllerVisible = showControllerScreen && selectedController != null

    DisposableEffect(activity, controllerVisible) {
        val window = activity?.window
        val previousOrientation = activity?.requestedOrientation

        if (controllerVisible) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            if (window != null) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowInsetsControllerCompat(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                WindowCompat.setDecorFitsSystemWindows(window, true)
            }
        }

        onDispose {
            if (previousOrientation != null) {
                activity?.requestedOrientation = previousOrientation
            }
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowInsetsControllerCompat(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                WindowCompat.setDecorFitsSystemWindows(window, true)
            }
        }
    }

    BackHandler(enabled = controllerVisible) {
        showControllerScreen = false
    }

    Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
        if (controllerVisible) {
            ControllerScreen(
                controller = selectedController!!,
                connection = connection,
                onBack = { showControllerScreen = false }
            )
        } else {
            ControllerSelectionScreen(
                selectedController = selectedController,
                connection = connection,
                onConnect = { showConnection = true },
                onControllerSelected = { selectedControllerName = it.name },
                onContinue = { if (selectedController != null) showControllerScreen = true }
            )
        }
    }
}

@Composable
fun ControllerSelectionScreen(
    selectedController: ControllerType?,
    onControllerSelected: (ControllerType) -> Unit,
    connection: ConnectionConfig?,
    onConnect: () -> Unit,
    onContinue: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(24.dp)
    ) {
        val isLandscape = maxWidth > maxHeight
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "PHONE2PAD",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 4.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "SELECT YOUR CONTROLLER",
                color = MutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(28.dp))

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ControllerCard(
                        modifier = Modifier.weight(1f),
                        controller = ControllerType.PLAYSTATION,
                        selected = selectedController == ControllerType.PLAYSTATION,
                        onClick = { onControllerSelected(ControllerType.PLAYSTATION) }
                    )
                    ControllerCard(
                        modifier = Modifier.weight(1f),
                        controller = ControllerType.XBOX,
                        selected = selectedController == ControllerType.XBOX,
                        onClick = { onControllerSelected(ControllerType.XBOX) }
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ControllerCard(
                        modifier = Modifier.fillMaxWidth(),
                        controller = ControllerType.PLAYSTATION,
                        selected = selectedController == ControllerType.PLAYSTATION,
                        onClick = { onControllerSelected(ControllerType.PLAYSTATION) }
                    )
                    ControllerCard(
                        modifier = Modifier.fillMaxWidth(),
                        controller = ControllerType.XBOX,
                        selected = selectedController == ControllerType.XBOX,
                        onClick = { onControllerSelected(ControllerType.XBOX) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onConnect) {
                Text(if (connection == null) "PAIR WITH PC" else "PC PAIRED · SCAN NEW QR",
                    color = PlayStationBlue)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onContinue,
                enabled = selectedController != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PlayStationBlue,
                    disabledContainerColor = Color(0xFF263044)
                )
            ) {
                Text("CONTINUE", fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            }
        }
    }
}

@Composable
fun ControllerCard(
    modifier: Modifier = Modifier,
    controller: ControllerType,
    selected: Boolean,
    onClick: () -> Unit
) {
    val isPlayStation = controller == ControllerType.PLAYSTATION
    val accentColor = if (isPlayStation) PlayStationBlue else XboxGreen

    Card(
        modifier = modifier.height(155.dp),
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else Color(0xFF293449)
        ),
        colors = CardDefaults.cardColors(containerColor = PanelBackground)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isPlayStation) "PS" else "XB",
                color = accentColor,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isPlayStation) "PLAYSTATION" else "XBOX",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = if (isPlayStation) {
                    "Classic PlayStation control layout"
                } else {
                    "Classic Xbox control layout"
                },
                color = MutedText,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
            if (selected) {
                Spacer(modifier = Modifier.height(7.dp))
                Text("SELECTED", color = accentColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ControllerScreen(controller: ControllerType, connection: ConnectionConfig?, onBack: () -> Unit) {
    when (controller) {
        ControllerType.PLAYSTATION -> PlayStationControllerScreen(connection, onBack)
        ControllerType.XBOX -> XboxControllerScreen(connection, onBack)
    }
}
