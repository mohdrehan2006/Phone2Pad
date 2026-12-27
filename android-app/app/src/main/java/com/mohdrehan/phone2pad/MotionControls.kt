package com.mohdrehan.phone2pad

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

class MotionCalibration {
    var latest = Offset.Zero
    var baseline = Offset.Zero
    var ready by mutableStateOf(false)
        private set
    fun sample(value: Offset): Offset {
        latest=value
        if (!ready) { baseline=value; ready=true }
        val delta = (value-baseline)*1.8f
        return Offset(delta.x.coerceIn(-1f,1f),delta.y.coerceIn(-1f,1f))
    }
    fun calibrate() { baseline=latest }
    fun reset() { ready=false; latest=Offset.Zero; baseline=Offset.Zero }
}

@Composable
fun rememberMotionControls(input: ControllerInputState): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    val owner = context as? LifecycleOwner
    val view = LocalView.current
    val manager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember(manager) { manager.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val calibration = remember { MotionCalibration() }
    DisposableEffect(input.motionEnabled,sensor,owner,input.editing) {
        var registered=false
        var smoothed=Offset.Zero
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            override fun onSensorChanged(event: SensorEvent) {
                val raw = Offset(event.values[0]/SensorManager.GRAVITY_EARTH,event.values[1]/SensorManager.GRAVITY_EARTH)
                val rotated = when (view.display?.rotation) {
                    Surface.ROTATION_90 -> Offset(-raw.y, raw.x)
                    Surface.ROTATION_180 -> Offset(-raw.x,-raw.y)
                    Surface.ROTATION_270 -> Offset(raw.y,-raw.x)
                    else -> raw
                }
                smoothed = if (calibration.ready) smoothed*.8f+rotated*.2f else rotated
                input.setTilt(calibration.sample(smoothed))
            }
        }
        fun stop() {
            if (registered) { manager.unregisterListener(listener); registered=false }
            calibration.reset()
            input.setTilt(Offset.Zero)
        }
        fun start() {
            if (!registered && input.motionEnabled && !input.editing && sensor != null) {
                registered=manager.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_GAME)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when(event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE -> stop()
                else -> Unit
            }
        }
        if (owner == null || owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            stop()
        }
    }
    return (sensor != null) to { calibration.calibrate(); input.setTilt(Offset.Zero) }
}
