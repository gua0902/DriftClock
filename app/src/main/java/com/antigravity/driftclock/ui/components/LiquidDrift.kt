package com.antigravity.driftclock.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Hard limits keep every component inside its reserved layout slot. */
data class DriftLimits(
    val horizontal: Dp = 4.dp,
    val vertical: Dp = 5.dp,
    val rotationDegrees: Float = 1.4f,
    val scaleAmount: Float = 0.018f,
) {
    init {
        require(horizontal.value.isFinite() && horizontal >= 0.dp) {
            "Horizontal drift must be finite and positive"
        }
        require(vertical.value.isFinite() && vertical >= 0.dp) {
            "Vertical drift must be finite and positive"
        }
        require(rotationDegrees.isFinite() && rotationDegrees >= 0f) { "Rotation must be positive" }
        require(scaleAmount.isFinite() && scaleAmount in 0f..0.08f) {
            "Scale drift must stay between 0 and 8 percent"
        }
    }
}

@Composable
fun Modifier.liquidDrift(
    phase: Int,
    limits: DriftLimits = DriftLimits(),
    uniformScale: Boolean = false,
): Modifier {
    val context = LocalContext.current
    val motionEnabled = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
    if (!motionEnabled) return this

    val density = LocalDensity.current
    val safePhase = phase.coerceAtLeast(0)
    val transition = rememberInfiniteTransition(label = "liquid-drift-$safePhase")
    val horizontalWave by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 10_800 + (safePhase % 5) * 1_137,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "horizontal",
    )
    val verticalWave by transition.animateFloat(
        initialValue = 1f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 14_600 + (safePhase % 4) * 1_293,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "vertical",
    )
    val rotationWave by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 18_200 + (safePhase % 3) * 1_671,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "rotation",
    )
    val breathingWave by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 8_900 + (safePhase % 4) * 997,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathing",
    )

    val horizontalPx = with(density) { limits.horizontal.toPx() }
    val verticalPx = with(density) { limits.vertical.toPx() }
    return this.graphicsLayer {
        translationX = horizontalWave * horizontalPx
        translationY = verticalWave * verticalPx
        rotationZ = rotationWave * limits.rotationDegrees
        val uniform = 1f + breathingWave * limits.scaleAmount
        scaleX = uniform
        scaleY = if (uniformScale) uniform else 1f - breathingWave * limits.scaleAmount * 0.72f
    }
}
