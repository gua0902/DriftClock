package com.antigravity.driftclock.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.provider.Settings
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Stable
class TiltParallaxState internal constructor() {
    var x by mutableFloatStateOf(0f)
        internal set
    var y by mutableFloatStateOf(0f)
        internal set
}

object TiltMapper {
    const val GYRO_WEIGHT = 0.35f
    const val MAX_OFFSET_DP = 12f
    const val DEAD_ZONE = 0.045f

    /** Converts gravity in g units into screen-relative tilt while preserving its magnitude. */
    fun screenTilt(gravityX: Float, gravityY: Float, rotation: Int): Pair<Float, Float> {
        val x = gravityX.coerceIn(-1f, 1f)
        val y = gravityY.coerceIn(-1f, 1f)
        val screen = when (rotation) {
            Surface.ROTATION_90 -> Pair(-y, -x)
            Surface.ROTATION_180 -> Pair(-x, y)
            Surface.ROTATION_270 -> Pair(y, x)
            else -> Pair(x, -y)
        }
        return Pair(applyDeadZone(screen.first), applyDeadZone(screen.second))
    }

    fun applyDeadZone(value: Float): Float {
        val magnitude = kotlin.math.abs(value)
        if (magnitude <= DEAD_ZONE) return 0f
        val normalized = ((magnitude - DEAD_ZONE) / (1f - DEAD_ZONE)).coerceIn(0f, 1f)
        return normalized * kotlin.math.sign(value)
    }

    /** Weight that the tilt contributes to the final global translation. */
    fun contribution(normalizedTilt: Float): Float =
        (normalizedTilt * GYRO_WEIGHT).coerceIn(-GYRO_WEIGHT, GYRO_WEIGHT)
}

@Composable
fun rememberTiltParallaxState(enabled: Boolean): TiltParallaxState {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state = remember { TiltParallaxState() }
    val animationsEnabled = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }

    DisposableEffect(lifecycleOwner, enabled, animationsEnabled) {
        if (!enabled || !animationsEnabled) {
            state.x = 0f
            state.y = 0f
            return@DisposableEffect onDispose { }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose { }
        }

        var filteredX = 0f
        var filteredY = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gravityX = event.values[0] / SensorManager.GRAVITY_EARTH
                val gravityY = event.values[1] / SensorManager.GRAVITY_EARTH
                val rotation = displayRotation(context, view)
                val (targetX, targetY) = TiltMapper.screenTilt(gravityX, gravityY, rotation)
                filteredX = filteredX * 0.85f + targetX * 0.15f
                filteredY = filteredY * 0.85f + targetY * 0.15f
                state.x = filteredX
                state.y = filteredY
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        var registered = false
        fun register() {
            if (registered) return
            try {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                registered = true
            } catch (error: RuntimeException) {
                registered = false
            }
        }

        fun unregister() {
            if (!registered) return
            try {
                sensorManager.unregisterListener(listener)
            } catch (_: RuntimeException) {
                // The sensor service can disappear while the app is backgrounded.
            }
            registered = false
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> {
                    unregister()
                    state.x = 0f
                    state.y = 0f
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }
    return state
}

@Suppress("DEPRECATION")
private fun displayRotation(context: Context, view: android.view.View): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        view.display?.rotation?.let { return it }
    }
    val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    return windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
}
