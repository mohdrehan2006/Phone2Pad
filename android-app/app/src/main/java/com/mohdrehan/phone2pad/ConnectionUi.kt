package com.mohdrehan.phone2pad

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode

private const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

@Composable
fun PcConnectionDialog(initial: ConnectionConfig?, onConnect: (ConnectionConfig?) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var message by remember { mutableStateOf("Open Phone2Pad on your PC and show its pairing QR.") }
    var scanning by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<ConnectionConfig?>(null) }
    var active by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        onDispose { active = false }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val config = pending
        pending = null
        if (active) {
            if (granted && config != null) onConnect(config)
            else message = "Local network access denied. You can scan again or use offline mode."
        }
    }
    fun pair(config: ConnectionConfig) {
        if (Build.VERSION.SDK_INT >= 37 && config.host != "127.0.0.1" &&
            ContextCompat.checkSelfPermission(context, LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
            pending = config
            permission.launch(LOCAL_NETWORK)
        } else onConnect(config)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Pair with PC" else "Pair with another QR") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(message)
                if (initial != null) Text("Current PC: ${initial.host}")
            }
        },
        confirmButton = {
            Button(enabled = !scanning && pending == null, onClick = {
                scanning = true
                message = "Point your camera at the PC pairing QR."
                val options = GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
                try {
                    GmsBarcodeScanning.getClient(context, options).startScan()
                        .addOnSuccessListener { barcode ->
                            if (active) {
                                scanning = false
                                val config = ConnectionConfig.parsePairingText(barcode.rawValue ?: "")
                                if (config == null) message = "Invalid QR. Scan the code shown by the Phone2Pad receiver."
                                else pair(config)
                            }
                        }
                        .addOnCanceledListener {
                            if (active) {
                                scanning = false
                                message = "Scan cancelled. Tap Scan QR to try again."
                            }
                        }
                        .addOnFailureListener {
                            if (active) {
                                scanning = false
                                message = "QR scanner unavailable. Check Google Play services and retry."
                            }
                        }
                } catch (_: Exception) {
                    scanning = false
                    message = "Could not open the QR scanner. Please retry."
                }
            }) { Text(if (scanning) "Opening scanner..." else "Scan QR") }
        },
        dismissButton = {
            Row {
                if (initial != null) TextButton(onClick = { onConnect(null) }) { Text("Disconnect") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

/** Keep the session through brief focus interruptions; stop when actually backgrounded. */
@Composable
fun controllerConnectionStatus(input: ControllerInputState, controller: ControllerType, config: ConnectionConfig?): String {
    val context = LocalContext.current
    val owner = context as? LifecycleOwner
    var status by remember(config) { mutableStateOf(if (config == null) "Offline" else "Connecting…") }
    DisposableEffect(input, config, controller, owner) {
        var client: ControllerClient? = null
        fun start() {
            if (config != null && client == null) {
                val next = ControllerClient(config, controller) { status = it }
                client = next
                input.onSnapshot = next::publish
                next.publish(input.snapshot())
                next.start()
            }
        }
        fun stop() {
            input.releaseAll()
            input.onSnapshot = null
            client?.close()
            client = null
            status = if (config == null) "Offline" else "Disconnected"
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> { input.updateSuspended(false); start() }
                Lifecycle.Event.ON_PAUSE -> input.updateSuspended(true)
                Lifecycle.Event.ON_STOP -> stop()
                else -> Unit
            }
        }
        if (owner == null || owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            input.updateSuspended(false)
            start()
        } else input.updateSuspended(true)
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            stop()
        }
    }
    return status
}
