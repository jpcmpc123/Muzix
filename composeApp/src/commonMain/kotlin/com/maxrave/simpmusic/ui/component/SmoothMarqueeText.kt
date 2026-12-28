package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive

enum class MarqueePhase {
    INITIAL_DELAY,
    SCROLLING,
    REPEAT_DELAY,
}

/**
 * Holds marquee scroll offset and cycle phase independently of composable focus, container
 * width changes, or visibility transitions. Reset happens ONLY when [bindTrackKey] observes a
 * different track/text key, so pausing the MiniPlayer while Now Playing is open preserves the
 * exact pixel offset and resumes seamlessly on dismiss.
 */
@Stable
class PersistentMarqueeState(
    initialTrackKey: String = "",
) {
    var trackKey: String = initialTrackKey
        private set

    var offsetPx: Float by mutableFloatStateOf(0f)
        internal set

    var phase: MarqueePhase = MarqueePhase.INITIAL_DELAY
        internal set

    var phaseElapsedNanos: Long = 0L
        internal set

    internal var contentWidthPx: Float = 0f
    internal var cycleLengthPx: Float = 0f
    internal val hasOverflowFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)

    fun bindTrackKey(newTrackKey: String) {
        if (trackKey != newTrackKey) {
            trackKey = newTrackKey
            reset()
        }
    }

    fun reset() {
        offsetPx = 0f
        phase = MarqueePhase.INITIAL_DELAY
        phaseElapsedNanos = 0L
    }

    fun effectiveOffsetPx(cycleLengthPx: Float = this.cycleLengthPx): Float {
        if (cycleLengthPx <= 0f) return 0f
        val wrapped = offsetPx % cycleLengthPx
        return if (wrapped < 0f) wrapped + cycleLengthPx else wrapped
    }

    fun step(
        deltaNanos: Long,
        cycleLengthPx: Float,
        velocityPxPerSecond: Float,
        initialDelayMs: Long,
        repeatDelayMs: Long,
    ) {
        if (deltaNanos <= 0L || cycleLengthPx <= 0f || velocityPxPerSecond <= 0f) return

        // Normalize offset softly when the container/cycle width changes without restarting.
        if (offsetPx >= cycleLengthPx || offsetPx < 0f) {
            offsetPx = effectiveOffsetPx(cycleLengthPx)
        }

        // Cap delta so resuming after a pause or frame drop never jumps ahead abruptly.
        var remainingNanos = deltaNanos.coerceAtMost(MAX_FRAME_DELTA_NANOS)
        val initialDelayNanos = initialDelayMs.coerceAtLeast(0L) * NANOS_PER_MILLI
        val repeatDelayNanos = repeatDelayMs.coerceAtLeast(0L) * NANOS_PER_MILLI

        while (remainingNanos > 0L) {
            when (phase) {
                MarqueePhase.INITIAL_DELAY -> {
                    val needed = initialDelayNanos - phaseElapsedNanos
                    if (needed > 0L && remainingNanos < needed) {
                        phaseElapsedNanos += remainingNanos
                        remainingNanos = 0L
                    } else {
                        remainingNanos -= needed.coerceAtLeast(0L)
                        phase = MarqueePhase.SCROLLING
                        phaseElapsedNanos = 0L
                    }
                }

                MarqueePhase.SCROLLING -> {
                    val advancePx = (remainingNanos / NANOS_PER_SECOND * velocityPxPerSecond).toFloat()
                    val distanceLeft = (cycleLengthPx - offsetPx).coerceAtLeast(0f)
                    if (advancePx < distanceLeft) {
                        offsetPx += advancePx
                        remainingNanos = 0L
                    } else {
                        val usedNanos =
                            ((distanceLeft / velocityPxPerSecond) * NANOS_PER_SECOND)
                                .toLong()
                                .coerceAtLeast(0L)
                        remainingNanos = (remainingNanos - usedNanos).coerceAtLeast(0L)
                        offsetPx = 0f
                        phase = MarqueePhase.REPEAT_DELAY
                        phaseElapsedNanos = 0L
                    }
                }

                MarqueePhase.REPEAT_DELAY -> {
                    val needed = repeatDelayNanos - phaseElapsedNanos
                    if (needed > 0L && remainingNanos < needed) {
                        phaseElapsedNanos += remainingNanos
                        remainingNanos = 0L
                    } else {
                        remainingNanos -= needed.coerceAtLeast(0L)
                        phase = MarqueePhase.SCROLLING
                        phaseElapsedNanos = 0L
                    }
                }
            }
        }
    }

    companion object {
        const val MAX_FRAME_DELTA_NANOS: Long = 50_000_000L
        private const val NANOS_PER_MILLI: Long = 1_000_000L
        private const val NANOS_PER_SECOND: Double = 1_000_000_000.0
    }
}

/**
 * YouTube Music-style single-line marquee text:
 * - Zero animation/offscreen overhead when the text fits inside its bounds.
 * - GPU layer translation only (no recomposition or relayout on animation frames).
 * - Smooth edge fading only when truncated/scrolling.
 * - Preserves scroll offset and phase across pause/resume via [PersistentMarqueeState].
 */
@Composable
fun SmoothMarqueeText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    state: PersistentMarqueeState = remember { PersistentMarqueeState() },
    trackKey: String = text,
    isActive: Boolean = true,
    velocity: Dp = 30.dp,
    spacing: Dp = 48.dp,
    fadeEdgeWidth: Dp = 14.dp,
    initialDelayMillis: Int = 1200,
    repeatDelayMillis: Int = 1500,
    textAlign: TextAlign? = null,
) {
    remember(state, trackKey) {
        state.bindTrackKey(trackKey)
        true
    }

    val density = LocalDensity.current
    val velocityPxPerSec = with(density) { velocity.toPx() }
    val spacingPx = with(density) { spacing.toPx() }
    val fadeWidthPx = with(density) { fadeEdgeWidth.toPx() }

    val updatedVelocityPx by rememberUpdatedState(velocityPxPerSec)
    val updatedSpacingPx by rememberUpdatedState(spacingPx)
    val updatedInitialDelayMs by rememberUpdatedState(initialDelayMillis.toLong())
    val updatedRepeatDelayMs by rememberUpdatedState(repeatDelayMillis.toLong())

    val hasOverflow by state.hasOverflowFlow.collectAsStateWithLifecycle()

    LaunchedEffect(state, isActive, trackKey) {
        if (!isActive) return@LaunchedEffect
        state.hasOverflowFlow.collectLatest { overflow ->
            if (!overflow) return@collectLatest
            var lastFrameNanos = withFrameNanos { it }
            while (currentCoroutineContext().isActive) {
                val frameNanos = withFrameNanos { it }
                val deltaNanos = frameNanos - lastFrameNanos
                lastFrameNanos = frameNanos
                state.step(
                    deltaNanos = deltaNanos,
                    cycleLengthPx = state.cycleLengthPx,
                    velocityPxPerSecond = updatedVelocityPx,
                    initialDelayMs = updatedInitialDelayMs,
                    repeatDelayMs = updatedRepeatDelayMs,
                )
            }
        }
    }

    val fadeBrushCache =
        remember {
            object {
                var width: Float = -1f
                var fade: Float = -1f
                var leftFull: Brush? = null
                var rightFull: Brush? = null

                fun ensure(
                    w: Float,
                    f: Float,
                ) {
                    if (width != w || fade != f) {
                        width = w
                        fade = f
                        leftFull =
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.Black),
                                startX = 0f,
                                endX = f,
                            )
                        rightFull =
                            Brush.horizontalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startX = w - f,
                                endX = w,
                            )
                    }
                }
            }
        }

    Layout(
        modifier =
            modifier
                .clipToBounds()
                .graphicsLayer {
                    compositingStrategy =
                        if (hasOverflow) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                }.drawWithContent {
                    drawContent()
                    if (hasOverflow && size.width > 0f && size.height > 0f) {
                        val fade = fadeWidthPx.coerceAtMost(size.width * 0.25f)
                        if (fade > 0.5f) {
                            val cycle = state.cycleLengthPx
                            val effectiveOffset = state.effectiveOffsetPx(cycle)
                            val isRtl = layoutDirection == LayoutDirection.Rtl

                            val startFadeStrength =
                                if (effectiveOffset <= 0.5f) {
                                    0f
                                } else {
                                    (effectiveOffset / fade).coerceIn(0f, 1f)
                                }
                            val firstEnd = state.contentWidthPx - effectiveOffset
                            val secondStart = cycle - effectiveOffset
                            val needsEndFade =
                                firstEnd > size.width - 0.5f ||
                                    (secondStart < size.width - 0.5f && secondStart + state.contentWidthPx > size.width - 0.5f)

                            val leftFadeStrength = if (isRtl) (if (needsEndFade) 1f else 0f) else startFadeStrength
                            val rightFadeStrength = if (isRtl) startFadeStrength else (if (needsEndFade) 1f else 0f)

                            fadeBrushCache.ensure(size.width, fade)

                            if (leftFadeStrength > 0.01f) {
                                val leftBrush =
                                    if (leftFadeStrength >= 0.99f) {
                                        fadeBrushCache.leftFull!!
                                    } else {
                                        Brush.horizontalGradient(
                                            colors =
                                                listOf(
                                                    Color.Black.copy(alpha = 1f - leftFadeStrength),
                                                    Color.Black,
                                                ),
                                            startX = 0f,
                                            endX = fade,
                                        )
                                    }
                                drawRect(
                                    brush = leftBrush,
                                    topLeft = Offset.Zero,
                                    size = Size(fade, size.height),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            if (rightFadeStrength > 0.01f) {
                                val rightBrush =
                                    if (rightFadeStrength >= 0.99f) {
                                        fadeBrushCache.rightFull!!
                                    } else {
                                        Brush.horizontalGradient(
                                            colors =
                                                listOf(
                                                    Color.Black,
                                                    Color.Black.copy(alpha = 1f - rightFadeStrength),
                                                ),
                                            startX = size.width - fade,
                                            endX = size.width,
                                        )
                                    }
                                drawRect(
                                    brush = rightBrush,
                                    topLeft = Offset(size.width - fade, 0f),
                                    size = Size(fade, size.height),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                    }
                },
        content = {
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
                textAlign = textAlign,
            )
            Box(modifier = Modifier.clearAndSetSemantics {}) {
                Text(
                    text = text,
                    style = style,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        },
    ) { measurables, constraints ->
        val unboundedConstraints =
            Constraints(
                minWidth = 0,
                maxWidth = Constraints.Infinity,
                minHeight = constraints.minHeight,
                maxHeight = constraints.maxHeight,
            )
        val mainPlaceable = measurables[0].measure(unboundedConstraints)
        val layoutWidth = constraints.constrainWidth(mainPlaceable.width)
        val layoutHeight = constraints.constrainHeight(mainPlaceable.height)
        val overflow = mainPlaceable.width > layoutWidth && layoutWidth > 0
        val cycle = if (overflow) mainPlaceable.width.toFloat() + updatedSpacingPx else 0f

        state.contentWidthPx = mainPlaceable.width.toFloat()
        state.cycleLengthPx = cycle
        if (state.hasOverflowFlow.value != overflow) {
            state.hasOverflowFlow.value = overflow
        }

        val copyPlaceable = if (overflow) measurables[1].measure(unboundedConstraints) else null
        val yOffset = ((layoutHeight - mainPlaceable.height) / 2).coerceAtLeast(0)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val baseX = if (isRtl) layoutWidth - mainPlaceable.width else 0

        layout(layoutWidth, layoutHeight) {
            if (!overflow) {
                val alignedX =
                    when (textAlign) {
                        TextAlign.Center -> ((layoutWidth - mainPlaceable.width) / 2).coerceAtLeast(0)
                        TextAlign.End, TextAlign.Right -> (layoutWidth - mainPlaceable.width).coerceAtLeast(0)
                        else -> 0
                    }
                mainPlaceable.placeRelative(alignedX, yOffset)
            } else {
                mainPlaceable.placeWithLayer(baseX, yOffset) {
                    val c = state.cycleLengthPx
                    val offset = state.effectiveOffsetPx(c)
                    translationX = if (isRtl) offset else -offset
                }
                copyPlaceable?.placeWithLayer(baseX, yOffset) {
                    val c = state.cycleLengthPx
                    val offset = state.effectiveOffsetPx(c)
                    translationX = if (isRtl) offset - c else c - offset
                }
            }
        }
    }
}
