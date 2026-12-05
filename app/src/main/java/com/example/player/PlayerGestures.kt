package com.example.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class GestureHudType {
    NONE,
    SEEK_FORWARD,
    SEEK_BACKWARD,
    SPEED_2X,
    BRIGHTNESS,
    VOLUME,
    ZOOM
}

data class PlayerGestureState(
    val hudType: GestureHudType = GestureHudType.NONE,
    val hudLabel: String = "",
    val zoomScale: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f
)

@Composable
fun PlayerGestureOverlay(
    isFullscreen: Boolean,
    doubleTapSeekSec: Int,
    seekEnabled: Boolean,
    brightnessVolumeEnabled: Boolean,
    pinchZoomEnabled: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    onSingleTap: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetTempSpeed: (Float) -> Unit,
    onRestoreSpeed: () -> Unit,
    onTransformChange: (scale: Float, panX: Float, panY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var boxSize by remember { mutableStateOf(IntSize(1080, 600)) }
    var hudType by remember { mutableStateOf(GestureHudType.NONE) }
    var hudLabel by remember { mutableStateOf("") }
    var hideHudJob by remember { mutableStateOf<Job?>(null) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    var brightnessFraction by remember {
        val current = activity?.window?.attributes?.screenBrightness
        mutableFloatStateOf(if (current != null && current >= 0f) current else 0.5f)
    }

    fun flashHud(type: GestureHudType, label: String, autoHideMs: Long = 900L) {
        hudType = type
        hudLabel = label
        hideHudJob?.cancel()
        if (autoHideMs > 0L) {
            hideHudJob = scope.launch {
                delay(autoHideMs)
                hudType = GestureHudType.NONE
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
            .pointerInput(isFullscreen, seekEnabled, doubleTapSeekSec) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = { offset ->
                        val width = boxSize.width.coerceAtLeast(1).toFloat()
                        val relX = offset.x / width
                        when {
                            relX < 0.35f && seekEnabled -> {
                                val deltaMs = -(doubleTapSeekSec * 1000L)
                                onSeekBy(deltaMs)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                flashHud(GestureHudType.SEEK_BACKWARD, "-${doubleTapSeekSec}s")
                            }
                            relX > 0.65f && seekEnabled -> {
                                val deltaMs = doubleTapSeekSec * 1000L
                                onSeekBy(deltaMs)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                flashHud(GestureHudType.SEEK_FORWARD, "+${doubleTapSeekSec}s")
                            }
                            else -> {
                                onTogglePlayPause()
                            }
                        }
                    },
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSetTempSpeed(2.0f)
                        flashHud(GestureHudType.SPEED_2X, "2x Speed", autoHideMs = 0L)
                    },
                    onPress = {
                        tryAwaitRelease()
                        if (hudType == GestureHudType.SPEED_2X) {
                            onRestoreSpeed()
                            hudType = GestureHudType.NONE
                        }
                    }
                )
            }
            .pointerInput(isFullscreen, brightnessVolumeEnabled, seekEnabled) {
                if (!isFullscreen) return@pointerInput
                var horizontalAccum = 0f
                var verticalLeftAccum = 0f
                var verticalRightAccum = 0f
                var activeMode = 0 // 1=horiz, 2=left, 3=right
                var scrubBasePos = 0L

                detectDragGestures(
                    onDragStart = { start ->
                        horizontalAccum = 0f
                        verticalLeftAccum = 0f
                        verticalRightAccum = 0f
                        activeMode = 0
                        scrubBasePos = currentPositionMs
                        val relX = start.x / boxSize.width.coerceAtLeast(1)
                        activeMode = when {
                            relX < 0.33f -> 2
                            relX > 0.67f -> 3
                            else -> 1
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (abs(dragAmount.x) > abs(dragAmount.y) * 1.4f && activeMode == 0) {
                            activeMode = 1
                        }
                        when {
                            activeMode == 1 && seekEnabled && abs(dragAmount.x) >= abs(dragAmount.y) -> {
                                horizontalAccum += dragAmount.x
                                val totalW = boxSize.width.coerceAtLeast(1).toFloat()
                                val deltaSec = ((horizontalAccum / totalW) * 90f).toLong()
                                val previewMs = (scrubBasePos + deltaSec * 1000L).coerceIn(0L, durationMs.coerceAtLeast(1L))
                                val sign = if (deltaSec >= 0) "+" else ""
                                flashHud(GestureHudType.SEEK_FORWARD, "$sign${deltaSec}s • ${formatDuration(previewMs)}", 1200L)
                            }
                            activeMode == 2 && brightnessVolumeEnabled -> {
                                verticalLeftAccum -= dragAmount.y
                                val totalH = boxSize.height.coerceAtLeast(1).toFloat()
                                val delta = -dragAmount.y / totalH
                                brightnessFraction = (brightnessFraction + delta).coerceIn(0.02f, 1.0f)
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = brightnessFraction
                                    win.attributes = lp
                                }
                                flashHud(GestureHudType.BRIGHTNESS, "${(brightnessFraction * 100).toInt()}%")
                            }
                            activeMode == 3 && brightnessVolumeEnabled -> {
                                verticalRightAccum -= dragAmount.y
                                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                if (am != null) {
                                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val totalH = boxSize.height.coerceAtLeast(1).toFloat()
                                    if (abs(verticalRightAccum) >= totalH / max) {
                                        val dir = if (verticalRightAccum > 0) 1 else -1
                                        verticalRightAccum = 0f
                                        val next = (am.getStreamVolume(AudioManager.STREAM_MUSIC) + dir).coerceIn(0, max)
                                        am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                                        flashHud(GestureHudType.VOLUME, "${(next * 100) / max}%")
                                    }
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        if (activeMode == 1 && seekEnabled && abs(horizontalAccum) > 24f) {
                            val totalW = boxSize.width.coerceAtLeast(1).toFloat()
                            val deltaSec = ((horizontalAccum / totalW) * 90f).toLong()
                            onSeekTo((scrubBasePos + deltaSec * 1000L).coerceIn(0L, durationMs.coerceAtLeast(1L)))
                        }
                    }
                )
            }
            .pointerInput(isFullscreen, pinchZoomEnabled) {
                if (!isFullscreen || !pinchZoomEnabled) return@pointerInput
                detectTransformGestures { _, pan, zoom, _ ->
                    if (abs(zoom - 1f) > 0.01f || zoomScale > 1.01f) {
                        zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                        if (zoomScale <= 1.02f) {
                            zoomScale = 1f
                            panX = 0f
                            panY = 0f
                        } else {
                            panX = (panX + pan.x).coerceIn(-400f, 400f)
                            panY = (panY + pan.y).coerceIn(-250f, 250f)
                        }
                        onTransformChange(zoomScale, panX, panY)
                        flashHud(GestureHudType.ZOOM, String.format("%.1fx", zoomScale), 900L)
                    }
                }
            }
    ) {
        if (hudType != GestureHudType.NONE) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val icon = when (hudType) {
                        GestureHudType.BRIGHTNESS -> Icons.Rounded.BrightnessHigh
                        GestureHudType.VOLUME -> Icons.Rounded.VolumeUp
                        GestureHudType.SEEK_BACKWARD -> Icons.Rounded.FastRewind
                        GestureHudType.SEEK_FORWARD -> Icons.Rounded.FastForward
                        else -> null
                    }
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = hudLabel,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = hudLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) {
        String.format("%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%d:%02d", mins, secs)
    }
}
