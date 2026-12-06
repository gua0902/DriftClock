package com.antigravity.driftclock.ui

import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.antigravity.driftclock.ClockFormatter
import com.antigravity.driftclock.ClockTime
import com.antigravity.driftclock.R
import com.antigravity.driftclock.media.ArtworkQuality
import com.antigravity.driftclock.media.MediaUiState
import com.antigravity.driftclock.ui.components.DriftLimits
import com.antigravity.driftclock.ui.components.OverlappingDigitPair
import com.antigravity.driftclock.ui.components.TiltMapper
import com.antigravity.driftclock.ui.components.featheredCircle
import com.antigravity.driftclock.ui.components.liquidDrift
import com.antigravity.driftclock.ui.components.rememberTiltParallaxState
import com.antigravity.driftclock.ui.theme.ClockPalette
import com.antigravity.driftclock.ui.theme.ClockPalettes
import com.antigravity.driftclock.ui.theme.DriftClockTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DriftClockScreen(
    palette: ClockPalette,
    mediaState: MediaUiState,
    notificationAccessGranted: Boolean,
    onOpenNotificationAccess: () -> Unit,
    onNextPalette: () -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val use24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    var time by remember { mutableStateOf(ClockFormatter.now(use24Hour)) }
    var controlsVisible by rememberSaveable {
        mutableStateOf(!notificationAccessGranted)
    }
    val rootInteractionSource = remember { MutableInteractionSource() }

    LaunchedEffect(use24Hour, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                time = ClockFormatter.now(use24Hour)
                delay(ClockFormatter.delayUntilNextMinute(now))
            }
        }
    }

    LaunchedEffect(controlsVisible, notificationAccessGranted) {
        if (!controlsVisible) return@LaunchedEffect
        delay(if (notificationAccessGranted) 5_000L else 12_000L)
        controlsVisible = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .clickable(
                interactionSource = rootInteractionSource,
                indication = null,
                onClick = { controlsVisible = !controlsVisible },
            ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            ClockFace(
                time = time,
                palette = palette,
                mediaState = mediaState,
                notificationAccessGranted = notificationAccessGranted,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onTogglePlayback = onTogglePlayback,
                onSeekToFraction = onSeekToFraction,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            )

            AnimatedVisibility(
                visible = controlsVisible,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp),
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(200)),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = palette.secondaryText,
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            AnimatedVisibility(
                visible = controlsVisible,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                enter = fadeIn(tween(250)) + slideInVertically { -it / 3 },
                exit = fadeOut(tween(200)) + slideOutVertically { -it / 3 },
            ) {
                PaletteButton(palette = palette, onClick = onNextPalette)
            }

            AnimatedVisibility(
                visible = controlsVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(20.dp),
                enter = fadeIn(tween(250)) + slideInVertically { it / 3 },
                exit = fadeOut(tween(200)) + slideOutVertically { it / 3 },
            ) {
                if (notificationAccessGranted) {
                    MediaCaption(mediaState = mediaState, palette = palette)
                } else {
                    NotificationAccessCard(
                        palette = palette,
                        onOpenNotificationAccess = onOpenNotificationAccess,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockFace(
    time: ClockTime,
    palette: ClockPalette,
    mediaState: MediaUiState,
    notificationAccessGranted: Boolean,
    onOpenNotificationAccess: () -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var seekPreview by remember { mutableStateOf<Float?>(null) }
    val latestMediaState by rememberUpdatedState(mediaState)
    val latestOnSeek by rememberUpdatedState(onSeekToFraction)
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val metrics = remember(maxWidth, maxHeight, density) {
            with(density) {
                ClockLayout.forViewport(maxWidth.toPx(), maxHeight.toPx())
            }
        }
        val fontSize = with(density) { metrics.fontSizePx.toSp() }
        val pairWidth = with(density) { metrics.pairWidthPx.toDp() }
        val digitHeight = with(density) { metrics.digitHeightPx.toDp() }
        val dotSize = with(density) { metrics.dotDiameterPx.toDp() }
        val spacing = with(density) { metrics.spacingPx.toDp() }
        val centerHeight = with(density) { metrics.centerHeightPx.toDp() }
        val tilt = rememberTiltParallaxState(enabled = true)

        Row(
            modifier = Modifier.graphicsLayer {
                translationX = TiltMapper.contribution(tilt.x) *
                    TiltMapper.MAX_OFFSET_DP.dp.toPx()
                translationY = TiltMapper.contribution(tilt.y) *
                    TiltMapper.MAX_OFFSET_DP.dp.toPx()
            },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClockDigitGroup(
                value = time.hour,
                meridiem = time.meridiem,
                palette = palette,
                fontSize = fontSize,
                pairWidth = pairWidth,
                digitHeight = digitHeight,
                phase = 0,
            )
            Spacer(Modifier.width(spacing))
            Column(
                modifier = Modifier
                    .width(dotSize + 16.dp)
                    .height(centerHeight)
                    .pointerInput(mediaState.canSeek) {
                        if (!latestMediaState.canSeek) return@pointerInput
                        var preview = 0f
                        var lastQuarter = -1
                        detectVerticalDragGestures(
                            onDragStart = {
                                preview = latestMediaState.progressAt()
                                seekPreview = preview
                                lastQuarter = (preview * 4f).toInt()
                            },
                            onDragEnd = {
                                if (latestMediaState.canSeek) latestOnSeek(preview)
                                seekPreview = null
                            },
                            onDragCancel = { seekPreview = null },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val delta = -dragAmount / size.height.toFloat()
                                preview = (preview + delta).coerceIn(0f, 1f)
                                seekPreview = preview
                                val quarter = (preview * 4f).toInt()
                                if (quarter != lastQuarter) {
                                    lastQuarter = quarter
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                        )
                    }
                    .liquidDrift(
                        phase = 20,
                        limits = DriftLimits(
                            horizontal = 7.dp,
                            vertical = 8.dp,
                            rotationDegrees = 1.2f,
                            scaleAmount = 0.022f,
                        ),
                        uniformScale = true,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                ArtworkDot(
                    artwork = mediaState.artwork,
                    title = mediaState.title,
                    palette = palette,
                    size = dotSize,
                )
                PlaybackDot(
                    mediaState = mediaState,
                    notificationAccessGranted = notificationAccessGranted,
                    palette = palette,
                    size = dotSize,
                    seekPreviewFraction = seekPreview,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onTogglePlayback = onTogglePlayback,
                )
            }
            Spacer(Modifier.width(spacing))
            ClockDigitGroup(
                value = time.minute,
                meridiem = null,
                palette = palette,
                fontSize = fontSize,
                pairWidth = pairWidth,
                digitHeight = digitHeight,
                phase = 2,
            )
        }
    }
}

@Composable
private fun ClockDigitGroup(
    value: String,
    meridiem: String?,
    palette: ClockPalette,
    fontSize: TextUnit,
    pairWidth: Dp,
    digitHeight: Dp,
    phase: Int,
) {
    Box {
        OverlappingDigitPair(
            value = value,
            colorA = palette.digitA,
            colorB = palette.digitB,
            overlapColor = palette.accent,
            fontSize = fontSize,
            pairWidth = pairWidth,
            height = digitHeight,
            phase = phase,
            modifier = Modifier
                .width(pairWidth)
                .height(digitHeight),
        )
        if (meridiem != null) {
            Text(
                text = meridiem,
                color = palette.secondaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 2.dp, y = (-22).dp)
                    .liquidDrift(
                        phase = phase + 8,
                        limits = DriftLimits(
                            horizontal = 3.dp,
                            vertical = 4.dp,
                            rotationDegrees = 1f,
                            scaleAmount = 0.012f,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun ArtworkDot(
    artwork: Bitmap?,
    title: String?,
    palette: ClockPalette,
    size: Dp,
) {
    val density = LocalDensity.current
    val description = title ?: stringResource(R.string.no_album_art)
    val targetPx = with(density) { size.toPx() }
    val needsSoftFocus = artwork != null &&
        ArtworkQuality.needsSoftFocus(artwork.width, artwork.height, targetPx)
    val softFocus = if (needsSoftFocus && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(9.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .size(size)
            .aspectRatio(1f)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (artwork != null) {
            val image = remember(artwork) { artwork.asImageBitmap() }
            Image(
                painter = BitmapPainter(image),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(softFocus)
                    .featheredCircle(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(palette.background),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "♫",
                    color = palette.accent,
                    fontSize = with(density) { (size.toPx() * 0.38f).toSp() },
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PlaybackDot(
    mediaState: MediaUiState,
    notificationAccessGranted: Boolean,
    palette: ClockPalette,
    size: Dp,
    seekPreviewFraction: Float?,
    onOpenNotificationAccess: () -> Unit,
    onTogglePlayback: () -> Unit,
) {
    val enabled = !notificationAccessGranted || mediaState.isAvailable
    val playing = mediaState.isAvailable && mediaState.isPlaying
    val actionLabel = when {
        !notificationAccessGranted -> stringResource(R.string.enable_notification_access)
        playing -> stringResource(R.string.pause)
        else -> stringResource(R.string.play)
    }
    val background by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = tween(700),
        label = "control-color",
    )
    var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(mediaState.isPlaying, mediaState.durationMs) {
        nowElapsed = SystemClock.elapsedRealtime()
        while (mediaState.isPlaying) {
            delay(1_000L)
            nowElapsed = SystemClock.elapsedRealtime()
        }
    }
    val targetProgress = if (mediaState.durationMs > 0L) {
        mediaState.progressAt(nowElapsed)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(900, easing = LinearEasing),
        label = "playback-progress",
    )
    val displayedProgress = (seekPreviewFraction ?: animatedProgress).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .size(size + 16.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        PlaybackProgressLobe(
            progress = displayedProgress,
            color = background,
            breathing = playing,
            emphasized = seekPreviewFraction != null,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .size(size)
                .aspectRatio(1f)
                .alpha(if (enabled) 1f else 0.38f)
                .clip(CircleShape)
                .background(background)
                .clickable(
                    enabled = enabled,
                    onClickLabel = actionLabel,
                    role = Role.Button,
                    onClick = if (notificationAccessGranted) {
                        onTogglePlayback
                    } else {
                        onOpenNotificationAccess
                    },
                )
                .semantics { contentDescription = actionLabel },
            contentAlignment = Alignment.Center,
        ) {
            PlaybackGlyph(
                playing = playing,
                color = palette.background,
                modifier = Modifier.size(size * 0.38f),
            )
        }
    }
}

/**
 * The lobe is the same solid accent material as the playback button, sharing
 * its center and silhouette. It grows clockwise from 12 o'clock with a wavy
 * outer edge tinted by no second color, so it reads as a bulge of the button
 * rather than a separate progress ring.
 */
@Composable
private fun PlaybackProgressLobe(
    progress: Float,
    color: Color,
    breathing: Boolean,
    emphasized: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "playback-lobe")
    val animatedPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            tween(7_000, easing = LinearEasing),
            androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "playback-lobe-phase",
    )
    val phase = if (breathing) animatedPhase else 0f

    Canvas(modifier = modifier) {
        val fraction = progress.coerceIn(0f, 0.96f)
        if (fraction < 0.003f) return@Canvas
        val wavePaddingPx = 5.dp.toPx()
        val radius = size.minDimension / 2f - 8.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val startAngle = -PI / 2.0
        val sweep = 2.0 * PI * fraction
        val steps = (24f * fraction).roundToInt().coerceAtLeast(8)
        val amplitude = wavePaddingPx * if (emphasized) 1.45f else 1f
        val innerRadius = radius - 2.dp.toPx()

        fun point(angle: Double, r: Float) = Offset(
            x = center.x + (r * cos(angle)).toFloat(),
            y = center.y + (r * sin(angle)).toFloat(),
        )

        val path = Path()
        path.moveTo(point(startAngle, innerRadius).x, point(startAngle, innerRadius).y)
        for (index in 0..steps) {
            val t = index.toFloat() / steps
            val angle = startAngle + sweep * t
            val taper = sin(PI * t).toFloat().coerceIn(0f, 1f)
            val wobble = 1f +
                0.18f * sin(3.0 * angle + phase).toFloat() +
                0.07f * sin(7.0 * angle - phase * 1.7f).toFloat()
            val outer = radius + amplitude * taper * (0.55f + 0.45f * wobble)
            val p = point(angle, outer)
            path.lineTo(p.x, p.y)
        }
        for (index in steps downTo 0) {
            val angle = startAngle + sweep * (index.toFloat() / steps)
            val p = point(angle, innerRadius)
            path.lineTo(p.x, p.y)
        }
        path.close()
        drawPath(path, color)
    }
}

@Composable
private fun PlaybackGlyph(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (playing) {
            val barWidth = size.width * 0.25f
            val barHeight = size.height * 0.90f
            val top = size.height * 0.05f
            drawRoundRect(
                color = color,
                topLeft = Offset(size.width * 0.14f, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth * 0.30f),
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(size.width * 0.61f, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth * 0.30f),
            )
        } else {
            val triangle = Path().apply {
                moveTo(size.width * 0.22f, size.height * 0.05f)
                lineTo(size.width * 0.88f, size.height * 0.50f)
                lineTo(size.width * 0.22f, size.height * 0.95f)
                close()
            }
            drawPath(triangle, color)
        }
    }
}

@Composable
private fun PaletteButton(
    palette: ClockPalette,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = Modifier
            .clip(shape)
            .border(1.dp, palette.accent.copy(alpha = 0.35f), shape)
            .clickable(
                onClickLabel = stringResource(R.string.next_palette),
                role = Role.Button,
                onClick = onClick,
            ),
        shape = shape,
        color = palette.background,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(palette.digitA, palette.digitB, palette.accent).forEach { color ->
                Box(
                    Modifier
                        .padding(end = 3.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = palette.displayName,
                color = palette.digitA,
                fontSize = 13.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NotificationAccessCard(
    palette: ClockPalette,
    onOpenNotificationAccess: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .border(1.dp, palette.accent.copy(alpha = 0.35f), shape),
        shape = shape,
        color = palette.background,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notification_access_title),
                    color = palette.digitA,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.notification_access_message),
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onOpenNotificationAccess,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.control,
                    contentColor = palette.onControl,
                ),
            ) {
                Text(
                    text = stringResource(R.string.enable_notification_access),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun MediaCaption(
    mediaState: MediaUiState,
    palette: ClockPalette,
) {
    val mediaText = listOfNotNull(mediaState.title, mediaState.artist)
        .joinToString(" · ")
        .ifBlank { stringResource(R.string.music_unavailable) }
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = Modifier.border(1.dp, palette.accent.copy(alpha = 0.30f), shape),
        shape = shape,
        color = palette.background,
    ) {
        Text(
            text = mediaText,
            color = palette.secondaryText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

@Preview(name = "Landscape", widthDp = 900, heightDp = 420, showBackground = true)
@Composable
private fun LandscapeClockPreview() {
    DriftClockTheme(ClockPalettes.presets.first()) {
        DriftClockScreen(
            palette = ClockPalettes.presets.first(),
            mediaState = MediaUiState(
                isAvailable = true,
                isPlaying = true,
                title = "Study Playlist",
                artist = "Lo-fi",
            ),
            notificationAccessGranted = true,
            onOpenNotificationAccess = {},
            onNextPalette = {},
            onTogglePlayback = {},
            onSeekToFraction = {},
        )
    }
}
