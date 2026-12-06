package com.antigravity.driftclock.ui

import android.graphics.Bitmap
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import android.view.ViewConfiguration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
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
import com.antigravity.driftclock.media.MediaUiState
import com.antigravity.driftclock.pomodoro.PomodoroUiState
import com.antigravity.driftclock.ui.components.ArtworkSwipe
import com.antigravity.driftclock.ui.components.DriftLimits
import com.antigravity.driftclock.ui.components.OverlappingDigitPair
import com.antigravity.driftclock.ui.components.SwipeDirection
import com.antigravity.driftclock.ui.components.liquidDrift
import com.antigravity.driftclock.ui.theme.ClockPalette
import com.antigravity.driftclock.ui.theme.ClockPalettes
import com.antigravity.driftclock.ui.theme.DriftClockTheme
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun DriftClockScreen(
    palette: ClockPalette,
    mediaState: MediaUiState,
    notificationAccessGranted: Boolean,
    onOpenNotificationAccess: () -> Unit,
    onNextPalette: () -> Unit,
    onTogglePlayback: () -> Unit,
    onOpenPlayer: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    pomodoroState: PomodoroUiState,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val use24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val cameraShift = with(density) {
        ClockLayout.cameraShiftPx(
            leftCutoutPx = WindowInsets.displayCutout.getLeft(density, layoutDirection),
            rightCutoutPx = WindowInsets.displayCutout.getRight(density, layoutDirection),
            maxShiftPx = 20.dp.toPx(),
        ).toDp()
    }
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
                onOpenPlayer = onOpenPlayer,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                pomodoroState = pomodoroState,
                onTogglePomodoro = onTogglePomodoro,
                onResetPomodoro = onResetPomodoro,
                onShowControls = { controlsVisible = true },
                cameraShift = cameraShift,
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
    onOpenPlayer: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    pomodoroState: PomodoroUiState,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: () -> Unit,
    onShowControls: () -> Unit,
    cameraShift: Dp,
    modifier: Modifier = Modifier,
) {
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

        Row(
            modifier = Modifier.offset(x = cameraShift),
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
                    .width(dotSize + 2.dp)
                    .height(centerHeight)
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
                    canSkipNext = mediaState.canSkipNext,
                    canSkipPrevious = mediaState.canSkipPrevious,
                    onOpenPlayer = onOpenPlayer,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                    onShowControls = onShowControls,
                )
                PlaybackDot(
                    mediaState = mediaState,
                    notificationAccessGranted = notificationAccessGranted,
                    palette = palette,
                    size = dotSize,
                    pomodoroState = pomodoroState,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onTogglePlayback = onTogglePlayback,
                    onTogglePomodoro = onTogglePomodoro,
                    onResetPomodoro = onResetPomodoro,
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
    canSkipNext: Boolean,
    canSkipPrevious: Boolean,
    onOpenPlayer: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onShowControls: () -> Unit,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val context = LocalContext.current
    val description = title ?: stringResource(R.string.no_album_art)
    val showControlsLabel = stringResource(R.string.show_controls)
    val openPlayerLabel = stringResource(R.string.open_player)
    val previousLabel = stringResource(R.string.previous_track)
    val nextLabel = stringResource(R.string.next_track)
    val currentShowControls by rememberUpdatedState(onShowControls)
    val currentOpenPlayer by rememberUpdatedState(onOpenPlayer)
    val currentSkipNext by rememberUpdatedState(onSkipNext)
    val currentSkipPrevious by rememberUpdatedState(onSkipPrevious)
    val sizePx = with(density) { size.toPx() }
    val thresholdPx = sizePx * 0.4f
    var dragX by remember { mutableStateOf(0f) }
    var dragY by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    var lastSkipAt by remember { mutableStateOf(0L) }
    val elastic by animateFloatAsState(
        targetValue = if (dragging) (dragX * 0.16f).coerceIn(-8f, 8f) else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 260f),
        label = "artwork-elastic",
    )

    Box(
        modifier = Modifier
            .size(size)
            .aspectRatio(1f)
            .graphicsLayer {
                translationX = elastic
                val breathing = 1f + (abs(elastic) / sizePx) * 0.02f
                scaleX = breathing
                scaleY = breathing
            }
            .pointerInput(canSkipNext, canSkipPrevious, sizePx, thresholdPx) {
                val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
                val doubleTapTimeout = ViewConfiguration.getDoubleTapTimeout().toLong()
                var lastTapUpTime = 0L
                var lastTapPosition = Offset.Zero
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val start = down.position
                    var totalX = 0f
                    var totalY = 0f
                    var isDragging = false
                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        totalX = change.position.x - start.x
                        totalY = change.position.y - start.y
                        if (canSkipNext || canSkipPrevious) {
                            if (!isDragging && hypot(totalX, totalY) > touchSlop) {
                                isDragging = true
                                dragging = true
                                armed = false
                                dragX = 0f
                                dragY = 0f
                            }
                            if (isDragging) {
                                change.consume()
                                dragX = totalX.coerceIn(
                                    -thresholdPx * 1.4f,
                                    thresholdPx * 1.4f,
                                )
                                dragY = totalY
                                val direction = ArtworkSwipe.direction(dragX, dragY, sizePx)
                                val directionCanSkip = when (direction) {
                                    SwipeDirection.NEXT -> canSkipNext
                                    SwipeDirection.PREVIOUS -> canSkipPrevious
                                    null -> false
                                }
                                if (!armed && directionCanSkip) {
                                    armed = true
                                    view.performHapticFeedback(
                                        HapticFeedbackConstants.CLOCK_TICK,
                                    )
                                }
                            }
                        }
                        if (!change.pressed) {
                            change.consume()
                            pressed = false
                        }
                    }

                    if (isDragging) {
                        val swipe = ArtworkSwipe.direction(dragX, dragY, sizePx)
                        val triggered = armed
                        dragging = false
                        armed = false
                        dragX = 0f
                        dragY = 0f
                        lastTapUpTime = 0L
                        val now = SystemClock.elapsedRealtime()
                        if (triggered && swipe != null && now - lastSkipAt > 600L) {
                            lastSkipAt = now
                            when (swipe) {
                                SwipeDirection.NEXT -> currentSkipNext()
                                SwipeDirection.PREVIOUS -> currentSkipPrevious()
                            }
                        }
                    } else if (hypot(totalX, totalY) <= touchSlop) {
                        val upTime = SystemClock.uptimeMillis()
                        val isDoubleTap = upTime - lastTapUpTime <= doubleTapTimeout &&
                            (start - lastTapPosition).getDistance() <= touchSlop * 2f
                        if (isDoubleTap) {
                            lastTapUpTime = 0L
                            currentOpenPlayer()
                        } else {
                            lastTapUpTime = upTime
                            lastTapPosition = start
                            currentShowControls()
                        }
                    }
                }
            }
            .semantics {
                contentDescription = description
                onClick(label = showControlsLabel) {
                    onShowControls()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(label = openPlayerLabel) {
                        onOpenPlayer()
                        true
                    },
                    CustomAccessibilityAction(label = previousLabel) {
                        onSkipPrevious()
                        true
                    },
                    CustomAccessibilityAction(label = nextLabel) {
                        onSkipNext()
                        true
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            targetState = artwork,
            animationSpec = tween(420),
            label = "artwork-crossfade",
        ) { image ->
            if (image != null) {
                val imageBitmap = remember(image) { image.asImageBitmap() }
                Image(
                    painter = BitmapPainter(imageBitmap),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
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
}

@Composable
private fun PlaybackDot(
    mediaState: MediaUiState,
    notificationAccessGranted: Boolean,
    palette: ClockPalette,
    size: Dp,
    pomodoroState: PomodoroUiState,
    onOpenNotificationAccess: () -> Unit,
    onTogglePlayback: () -> Unit,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: () -> Unit,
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
    val timerColor by animateColorAsState(
        targetValue = palette.timerLiquid,
        animationSpec = tween(700),
        label = "timer-liquid-color",
    )
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val timerLabel = stringResource(R.string.pomodoro_timer)
    val resetTimerLabel = stringResource(R.string.reset_pomodoro)
    Box(
        modifier = Modifier
            .size(size)
            .aspectRatio(1f)
            .alpha(if (enabled || pomodoroState.active) 1f else 0.55f)
            .clip(CircleShape)
            .background(background)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = actionLabel,
                onLongClickLabel = timerLabel,
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onTogglePomodoro()
                },
                onDoubleClick = {
                    if (pomodoroState.active) onResetPomodoro()
                },
                onClick = if (notificationAccessGranted) {
                    onTogglePlayback
                } else {
                    onOpenNotificationAccess
                },
            )
            .semantics {
                contentDescription = actionLabel
                customActions = buildList {
                    add(
                        CustomAccessibilityAction(label = timerLabel) {
                            onTogglePomodoro()
                            true
                        },
                    )
                    if (pomodoroState.active) {
                        add(
                            CustomAccessibilityAction(label = resetTimerLabel) {
                                onResetPomodoro()
                                true
                            },
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val progress = pomodoroState.progress
        if (pomodoroState.active && progress != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = this.size.width
                val height = this.size.height
                val fill = height * progress.coerceIn(0f, 1f)
                if (fill > 0f) {
                    drawRect(
                        color = timerColor,
                        topLeft = Offset.Zero,
                        size = Size(width, fill),
                    )
                }
                if (progress < 0.002f) {
                    drawRect(
                        color = timerColor,
                        topLeft = Offset.Zero,
                        size = Size(width, 1.dp.toPx()),
                    )
                }
            }
        }
        PlaybackGlyph(
            playing = playing,
            color = palette.background,
            modifier = Modifier.size(size * 0.38f),
        )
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
            onOpenPlayer = {},
            onSkipNext = {},
            onSkipPrevious = {},
            pomodoroState = PomodoroUiState(),
            onTogglePomodoro = {},
            onResetPomodoro = {},
        )
    }
}
