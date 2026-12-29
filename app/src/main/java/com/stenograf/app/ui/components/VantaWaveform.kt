package com.stenograf.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.stenograf.app.ui.theme.LocalStenografColors
import com.stenograf.app.ui.theme.Motion
import com.stenograf.app.ui.theme.rememberVantaHaptics
import kotlin.math.abs
import kotlinx.coroutines.flow.Flow


@Immutable
data class BookmarkMarker(val sec: Float)

private val ScrubberPadding = 4.dp

private fun PointerInputScope.scrubberFractionAt(x: Float): Float {
    val padding = ScrubberPadding.toPx()
    val trackWidth = (size.width - 2f * padding).coerceAtLeast(1f)
    return ((x - padding) / trackWidth).coerceIn(0f, 1f)
}

private class WaveformBuffer {
    var revision by mutableIntStateOf(0)
    var count: Int = 0
    var start: FloatArray = FloatArray(0)
    var end: FloatArray = FloatArray(0)

    fun updateTarget(target: List<Float>, zeroOut: Boolean, currentProgress: Float) {
        val n = target.size
        if (start.size < n) {
            val prevStart = start
            val prevEnd = end
            val prevCount = count
            start = FloatArray(n)
            end = FloatArray(n)
            for (i in 0 until prevCount.coerceAtMost(n)) {
                start[i] = prevStart[i] + (prevEnd[i] - prevStart[i]) * currentProgress
            }
        } else {
            for (i in 0 until n) {
                start[i] = if (i < count) {
                    start[i] + (end[i] - start[i]) * currentProgress
                } else 0f
            }
        }
        count = n
        revision++
        if (zeroOut) {
            for (i in 0 until n) end[i] = 0f
        } else {
            for (i in 0 until n) end[i] = target[i]
        }
    }

    fun amplitudeAt(index: Int, progress: Float): Float {
        return start[index] + (end[index] - start[index]) * progress
    }
}

@Composable
internal fun LiveWaveformView(
    waveform: Flow<List<Float>>,
    isActive: Boolean,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalStenografColors.current
    val buffer = remember { WaveformBuffer() }
    var progress by remember { mutableFloatStateOf(1f) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(waveform, isActive, isPaused, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (!isActive || isPaused) {
                buffer.updateTarget(List(buffer.count.coerceAtLeast(72)) { 0f }, true, progress)
                progress = 0f
                animate(0f, 1f, animationSpec = tween(180, easing = Motion.StandardEasing)) { value, _ ->
                    progress = value
                }
                return@repeatOnLifecycle
            }
            // Consume only the newest sample per frame. One frame clock replaces
            // cancelling and restarting a separate animation for each audio packet.
            val samples = Channel<List<Float>>(Channel.CONFLATED)
            launch { waveform.collect { samples.trySend(it) } }
            while (true) {
                val next = samples.receive()
                var since = withFrameNanos { frame ->
                    buffer.updateTarget(samples.tryReceive().getOrNull() ?: next, false, progress)
                    progress = 0f
                    frame
                }
                while (progress < 1f) {
                    withFrameNanos { frame ->
                        val phase = ((frame - since) / 54_000_000f).coerceIn(0f, 1f)
                        val target = samples.tryReceive().getOrNull()
                        if (target == null) {
                            progress = phase
                        } else {
                            buffer.updateTarget(target, false, phase)
                            since = frame
                            progress = 0f
                        }
                    }
                }
            }
        }
    }

    val activeColor by animateColorAsState(
        targetValue = when {
            isPaused -> colors.warning
            isActive -> colors.accent
            else -> colors.textMuted
        },
        animationSpec = Motion.mediumTween(),
        label = "waveform_color"
    )
    Canvas(modifier = modifier.fillMaxWidth().heightIn(min = 26.dp)) {
        // Under load several consecutive frames may all have progress zero.
        buffer.revision
        val p = progress
        val count = buffer.count
        val marks = (size.width / 6.dp.toPx()).toInt().coerceAtLeast(1)
        val centerY = (size.height - 8.dp.toPx()) / 2f
        for (i in 0..marks) {
            val x = i * size.width / marks
            val tick = if (i % 5 == 0) 6.dp else 2.5.dp
            drawLine(colors.borderStrong, Offset(x, size.height - tick.toPx()), Offset(x, size.height), 1.dp.toPx())
        }
        if (count == 0) {
            drawLine(colors.borderStrong, Offset(0f, centerY), Offset(size.width, centerY), 1.dp.toPx())
        }

        if (count <= 0) return@Canvas

        val step = size.width / count
        val barWidth = (step * 0.6f).coerceIn(1f, 3.5.dp.toPx())
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val maxHalf = (centerY - 1.dp.toPx()).coerceAtLeast(1f)
        val minHalf = 1.25.dp.toPx()
        val tint = activeColor
        val denom = (count - 1).coerceAtLeast(1).toFloat()

        for (i in 0 until count) {
            val amp = buffer.amplitudeAt(i, p).coerceIn(0f, 1f)
            val halfH = (amp * maxHalf).coerceAtLeast(minHalf)
            val x = step * i + (step - barWidth) / 2f
            val recency = i / denom
            val recencyAlpha = 0.65f + 0.35f * recency
            val intensity = (amp * 4.5f).coerceAtMost(1f)
            val alpha = ((0.36f + 0.64f * intensity) * recencyAlpha).coerceIn(0.08f, 1f)
            drawRoundRect(
                color = tint.copy(alpha = alpha),
                topLeft = Offset(x, centerY - halfH),
                size = Size(barWidth, halfH * 2f),
                cornerRadius = radius
            )
        }
    }
}

/**
 * Interactive waveform audio scrubber with on-track amber bookmark diamonds,
 * smooth spring-animated playhead needle, and zero per-frame Path allocations.
 */
@Composable
fun WaveformScrubberWithBookmarks(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    waveformPeaks: List<Float>,
    bookmarks: List<BookmarkMarker>,
    onSeekToMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStenografColors.current
    val haptics = rememberVantaHaptics()
    val safeDuration = durationMs.coerceAtLeast(1L)
    val liveFraction = (positionMs.coerceIn(0L, safeDuration).toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(liveFraction) }
    var lastCrossedBookmarkIdx by remember { mutableIntStateOf(-1) }
    val diamondPath = remember { Path() }

    val playheadFraction by animateFloatAsState(
        targetValue = liveFraction,
        animationSpec = if (isPlaying && !isDragging) tween(55, easing = LinearEasing) else snap(),
        label = "playhead_position"
    )
    val dragEmphasis by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = Motion.snappySpring(),
        label = "scrubber_drag_emphasis"
    )
    val currentOnSeek by rememberUpdatedState(onSeekToMs)
    val currentBookmarks by rememberUpdatedState(bookmarks)
    val currentDuration by rememberUpdatedState(safeDuration)

    fun seekForFraction(frac: Float) {
        val clamped = frac.coerceIn(0f, 1f)
        val durSec = currentDuration / 1000f
        if (durSec > 0f) {
            val hitIdx = currentBookmarks.indexOfFirst { b ->
                abs((b.sec / durSec).coerceIn(0f, 1f) - clamped) < 0.015f
            }
            if (hitIdx >= 0 && hitIdx != lastCrossedBookmarkIdx) {
                lastCrossedBookmarkIdx = hitIdx
                haptics.tick()
            } else if (hitIdx < 0) {
                lastCrossedBookmarkIdx = -1
            }
        }
        currentOnSeek((clamped * currentDuration).toLong())
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(liveFraction, 0f..1f)
                setProgress {
                    seekForFraction(it)
                    true
                }
            }
            .pointerInput(safeDuration) {
                detectTapGestures { offset ->
                    haptics.tick()
                    seekForFraction(scrubberFractionAt(offset.x))
                }
            }
            .pointerInput(safeDuration) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = scrubberFractionAt(offset.x)
                        isDragging = true
                        seekForFraction(dragFraction)
                    },
                    onDragEnd = {
                        isDragging = false
                        lastCrossedBookmarkIdx = -1
                    },
                    onDragCancel = {
                        isDragging = false
                        lastCrossedBookmarkIdx = -1
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = scrubberFractionAt(change.position.x)
                        seekForFraction(dragFraction)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = ScrubberPadding.toPx()
            val trackW = (size.width - padX * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val displayFraction = if (isDragging) dragFraction else playheadFraction
            val playheadX = padX + trackW * displayFraction
            val unplayedColor = colors.textMuted.copy(alpha = 0.54f)

            if (waveformPeaks.isNotEmpty()) {
                val count = waveformPeaks.size
                val step = trackW / count
                val barW = (step * 0.6f).coerceIn(1f, 3.5.dp.toPx())
                val barRadius = CornerRadius(barW / 2f, barW / 2f)
                val maxHalf = size.height * 0.36f
                val minHalf = 2.dp.toPx()
                for (i in 0 until count) {
                    val amp = waveformPeaks[i].coerceIn(0.08f, 1.0f)
                    val halfH = (amp * maxHalf).coerceAtLeast(minHalf)
                    val x = padX + step * i + (step - barW) / 2f
                    val centerBarX = x + barW / 2f
                    val barColor = if (centerBarX <= playheadX) colors.accent else unplayedColor
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, centerY - halfH),
                        size = Size(barW, halfH * 2f),
                        cornerRadius = barRadius
                    )
                }
            } else {
                val trackH = 4.dp.toPx()
                val trackR = CornerRadius(trackH / 2f, trackH / 2f)
                drawRoundRect(
                    color = unplayedColor,
                    topLeft = Offset(padX, centerY - trackH / 2f),
                    size = Size(trackW, trackH),
                    cornerRadius = trackR
                )
                drawRoundRect(
                    color = colors.accent,
                    topLeft = Offset(padX, centerY - trackH / 2f),
                    size = Size((trackW * displayFraction).coerceAtLeast(0f), trackH),
                    cornerRadius = trackR
                )
            }

            // Bookmark diamond markers (reusing single Path instance)
            if (currentBookmarks.isNotEmpty() && durationMs > 0L) {
                val durSec = durationMs / 1000f
                val r = 4.2.dp.toPx()
                val outlineColor = if (colors.isDark) colors.surface else colors.surfaceElevated
                val stroke = Stroke(width = 1.25.dp.toPx())
                for (b in currentBookmarks) {
                    val frac = (b.sec / durSec).coerceIn(0f, 1f)
                    val bx = padX + trackW * frac
                    diamondPath.reset()
                    diamondPath.moveTo(bx, centerY - r)
                    diamondPath.lineTo(bx + r, centerY)
                    diamondPath.lineTo(bx, centerY + r)
                    diamondPath.lineTo(bx - r, centerY)
                    diamondPath.close()
                    drawPath(path = diamondPath, color = colors.warning)
                    drawPath(path = diamondPath, color = outlineColor, style = stroke)
                }
            }

            // Sculptural vertical playhead needle with smooth drag expansion
            val needleW = (2.2f + 0.9f * dragEmphasis).dp.toPx()
            val needleH = size.height * (0.72f + 0.16f * dragEmphasis)
            val haloW = (9f + 3f * dragEmphasis).dp.toPx()
            drawRoundRect(
                color = colors.accent.copy(alpha = 0.16f + 0.10f * dragEmphasis),
                topLeft = Offset(playheadX - haloW / 2f, centerY - needleH / 2f - 2.dp.toPx()),
                size = Size(haloW, needleH + 4.dp.toPx()),
                cornerRadius = CornerRadius(haloW / 2f, haloW / 2f)
            )
            drawRoundRect(
                color = colors.textPrimary,
                topLeft = Offset(playheadX - needleW / 2f, centerY - needleH / 2f),
                size = Size(needleW, needleH),
                cornerRadius = CornerRadius(needleW / 2f, needleW / 2f)
            )
        }
    }
}
