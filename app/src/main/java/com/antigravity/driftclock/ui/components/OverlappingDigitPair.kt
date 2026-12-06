package com.antigravity.driftclock.ui.components

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.provider.Settings
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.antigravity.driftclock.R
import com.antigravity.driftclock.ui.ClockLayout
import kotlin.math.cos
import kotlin.math.sin

private data class DigitPaths(
    val first: Path,
    val second: Path,
    val firstCenterX: Float,
    val secondCenterX: Float,
    val centerY: Float,
)

private class DigitWave(
    val x: State<Float>,
    val y: State<Float>,
    val rotation: State<Float>,
    val scale: State<Float>,
)

private class DrawScratch {
    val first = Path()
    val second = Path()
    val overlap = Path()
    val matrix = Matrix()
    val firstBounds = RectF()
    val secondBounds = RectF()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
}

/**
 * Four digits are drawn in two pair canvases, but each digit inside a pair has
 * an independent slow orbit. The overlap path is recomputed from the actual
 * transformed glyph outlines on every frame, so the third color breathes with
 * the motion instead of being fixed at layout time.
 */
@Composable
fun OverlappingDigitPair(
    value: String,
    colorA: Color,
    colorB: Color,
    overlapColor: Color,
    fontSize: TextUnit,
    pairWidth: Dp,
    height: Dp,
    phase: Int,
    modifier: Modifier = Modifier,
) {
    require(value.length == 2) { "A clock pair must contain exactly two digits" }
    val context = LocalContext.current
    val density = LocalDensity.current
    val typeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.m_plus_rounded_1c_black)
            ?: Typeface.DEFAULT_BOLD
    }
    val fontSizePx = with(density) { fontSize.toPx() }
    val pairWidthPx = with(density) { pairWidth.toPx() }
    val heightPx = with(density) { height.toPx() }
    val horizontal = with(density) { 4.5.dp.toPx() }
    val vertical = with(density) { 5.5.dp.toPx() }
    val motionEnabled = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
    val paths = remember(typeface, value, fontSizePx, pairWidthPx, heightPx) {
        buildDigitPaths(typeface, value, fontSizePx, pairWidthPx, heightPx)
    }
    val waveA = rememberDigitWave(phase, motionEnabled)
    val waveB = rememberDigitWave(phase + 1, motionEnabled)
    val scratch = remember { DrawScratch() }
    val animatedA by animateColorAsState(colorA, tween(700), label = "digit-a")
    val animatedB by animateColorAsState(colorB, tween(700), label = "digit-b")
    val animatedOverlap by animateColorAsState(overlapColor, tween(700), label = "digit-overlap")

    Canvas(
        modifier = modifier.semantics { contentDescription = value },
    ) {
        transformInto(
            base = paths.first,
            out = scratch.first,
            matrix = scratch.matrix,
            centerX = paths.firstCenterX,
            centerY = paths.centerY,
            dx = waveA.x.value * horizontal,
            dy = waveA.y.value * vertical,
            rotation = waveA.rotation.value * 2.2f,
            scale = 1f + waveA.scale.value * 0.022f,
        )
        transformInto(
            base = paths.second,
            out = scratch.second,
            matrix = scratch.matrix,
            centerX = paths.secondCenterX,
            centerY = paths.centerY,
            dx = waveB.x.value * horizontal,
            dy = waveB.y.value * vertical,
            rotation = waveB.rotation.value * 2.2f,
            scale = 1f + waveB.scale.value * 0.022f,
        )

        val canvas = drawContext.canvas.nativeCanvas
        scratch.paint.color = animatedA.toArgb()
        canvas.drawPath(scratch.first, scratch.paint)
        scratch.paint.color = animatedB.toArgb()
        canvas.drawPath(scratch.second, scratch.paint)

        scratch.first.computeBounds(scratch.firstBounds, true)
        scratch.second.computeBounds(scratch.secondBounds, true)
        if (RectF.intersects(scratch.firstBounds, scratch.secondBounds)) {
            try {
                scratch.overlap.set(scratch.first)
                if (scratch.overlap.op(scratch.second, Path.Op.INTERSECT) &&
                    !scratch.overlap.isEmpty
                ) {
                    scratch.paint.color = animatedOverlap.toArgb()
                    canvas.drawPath(scratch.overlap, scratch.paint)
                }
            } catch (error: RuntimeException) {
                Log.w("DriftClockGlyphs", "Could not compute overlap accent", error)
            }
        }
    }
}

@Composable
private fun rememberDigitWave(phase: Int, motionEnabled: Boolean): DigitWave {
    if (!motionEnabled) {
        val zero = remember { mutableFloatStateOf(0f) }
        return DigitWave(zero, zero, zero, zero)
    }
    val transition = rememberInfiniteTransition(label = "digit-wave-$phase")
    val x = transition.animateFloat(
        initialValue = if (phase % 2 == 0) -1f else 1f,
        targetValue = if (phase % 2 == 0) 1f else -1f,
        animationSpec = infiniteRepeatable(
            tween(10_400 + (phase % 4) * 1_070, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "digit-x-$phase",
    )
    val y = transition.animateFloat(
        initialValue = if (phase % 3 == 0) 1f else -1f,
        targetValue = if (phase % 3 == 0) -1f else 1f,
        animationSpec = infiniteRepeatable(
            tween(13_700 + (phase % 3) * 1_310, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "digit-y-$phase",
    )
    val rotation = transition.animateFloat(
        initialValue = if (phase % 2 == 0) -1f else 1f,
        targetValue = if (phase % 2 == 0) 1f else -1f,
        animationSpec = infiniteRepeatable(
            tween(16_800 + (phase % 5) * 720, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "digit-rotation-$phase",
    )
    val scale = transition.animateFloat(
        initialValue = if (phase % 2 == 0) 1f else -1f,
        targetValue = if (phase % 2 == 0) -1f else 1f,
        animationSpec = infiniteRepeatable(
            tween(9_100 + (phase % 4) * 630, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "digit-scale-$phase",
    )
    return DigitWave(x, y, rotation, scale)
}

private fun transformInto(
    base: Path,
    out: Path,
    matrix: Matrix,
    centerX: Float,
    centerY: Float,
    dx: Float,
    dy: Float,
    rotation: Float,
    scale: Float,
) {
    val radians = Math.toRadians(rotation.toDouble())
    val cosValue = cos(radians).toFloat() * scale
    val sinValue = sin(radians).toFloat() * scale
    val pivotX = centerX + dx
    val pivotY = centerY + dy
    matrix.setValues(
        floatArrayOf(
            cosValue,
            -sinValue,
            pivotX - cosValue * centerX + sinValue * centerY,
            sinValue,
            cosValue,
            pivotY - sinValue * centerX - cosValue * centerY,
            0f,
            0f,
            1f,
        ),
    )
    out.reset()
    base.transform(matrix, out)
}

private fun buildDigitPaths(
    typeface: Typeface,
    value: String,
    fontSizePx: Float,
    pairWidthPx: Float,
    heightPx: Float,
): DigitPaths {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = fontSizePx
        isSubpixelText = true
        isLinearText = true
    }
    val metrics = paint.fontMetrics
    val baseline = heightPx / 2f - (metrics.ascent + metrics.descent) / 2f
    val advance = paint.measureText("0")
    val centerSpacing = fontSizePx * ClockLayout.DIGIT_CENTER_SPACING_EM
    val firstCenterX = pairWidthPx / 2f - centerSpacing / 2f
    val secondCenterX = pairWidthPx / 2f + centerSpacing / 2f

    val first = Path()
    paint.getTextPath(value[0].toString(), 0, 1, firstCenterX - advance / 2f, baseline, first)
    val second = Path()
    paint.getTextPath(value[1].toString(), 0, 1, secondCenterX - advance / 2f, baseline, second)

    return DigitPaths(
        first = first,
        second = second,
        firstCenterX = firstCenterX,
        secondCenterX = secondCenterX,
        centerY = heightPx / 2f,
    )
}
