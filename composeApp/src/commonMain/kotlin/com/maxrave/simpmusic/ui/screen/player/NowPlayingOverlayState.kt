package com.maxrave.simpmusic.ui.screen.player

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.maxrave.simpmusic.ui.component.PersistentMarqueeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Persistent marquee state holders for the expanded Now Playing player.
 *
 * Hoisted above [NowPlayingScreen] (at the root `App` scope) so closing and reopening the full
 * player on the same track resumes title/artist scrolling from the exact pixel offset and cycle
 * phase instead of jumping back to `0f`.
 */
@Stable
class NowPlayingMarqueeStates(
    val title: PersistentMarqueeState = PersistentMarqueeState(),
    val artist: PersistentMarqueeState = PersistentMarqueeState(),
    val toolbarTitle: PersistentMarqueeState = PersistentMarqueeState(),
    val toolbarArtist: PersistentMarqueeState = PersistentMarqueeState(),
)

/**
 * Lightweight UI session state hoisted above [NowPlayingScreen] so reopening the player on the
 * same track preserves marquee scroll progress and immediately seeds the backdrop palette color
 * on frame 1 without a black flash.
 */
@Stable
class NowPlayingSessionUiState(
    val marqueeStates: NowPlayingMarqueeStates = NowPlayingMarqueeStates(),
) {
    var lastPaletteKey: String? = null
    var lastStartColor: Color = Color.Black
    var lastSpotShadowColor: Color = Color.White
}

/**
 * Synchronous vertical-offset controller for the single-window [NowPlayingScreen] overlay.
 *
 * Stores [offsetPx] in a [androidx.compose.runtime.MutableFloatState] read only during draw/layer
 * placement (`graphicsLayer { translationY = offsetPx }`), keeping open, drag, and dismiss frames
 * completely free of recomposition and relayout.
 */
@Stable
internal class NowPlayingSheetController(
    initialOffsetPx: Float,
) {
    var offsetPx: Float by mutableFloatStateOf(initialOffsetPx.coerceAtLeast(0f))
        private set

    var isExpanded: Boolean by mutableStateOf(false)
        internal set

    var isDragging: Boolean by mutableStateOf(false)
        internal set

    var isDismissing: Boolean by mutableStateOf(false)
        internal set

    val isMarqueeActive: Boolean
        get() = isExpanded && !isDragging && !isDismissing

    /**
     * True only while the opaque [Color.Black] sheet surface rests completely at `offsetPx == 0`
     * covering 100% of the underlying shell (never during open animation, user drag, or dismiss).
     */
    val isFullyOpaqueCover: Boolean
        get() = isExpanded && !isDragging && !isDismissing && offsetPx <= 0.5f

    private var activeAnimationJob: Job? = null

    fun stopAnimation() {
        activeAnimationJob?.cancel()
        activeAnimationJob = null
    }

    fun launchAnimation(
        scope: CoroutineScope,
        block: suspend () -> Unit,
    ): Job {
        stopAnimation()
        val job = scope.launch { block() }
        activeAnimationJob = job
        return job
    }

    fun dragBy(
        deltaPx: Float,
        maxOffsetPx: Float,
    ): Float {
        if (maxOffsetPx <= 0f) return 0f
        stopAnimation()
        isDismissing = false
        val old = offsetPx
        val updated = (old + deltaPx).coerceIn(0f, maxOffsetPx)
        offsetPx = updated
        isDragging = updated > 0.5f
        return updated - old
    }

    fun snapToTop() {
        stopAnimation()
        offsetPx = 0f
        isDragging = false
        isDismissing = false
    }

    fun snapToOffset(targetPx: Float) {
        stopAnimation()
        offsetPx = targetPx.coerceAtLeast(0f)
    }

    suspend fun animateOffsetTo(
        targetPx: Float,
        durationMillis: Int,
        initialVelocityPxPerSec: Float = 0f,
    ) {
        val clampedTarget = targetPx.coerceAtLeast(0f)
        val start = offsetPx
        if (abs(clampedTarget - start) < 0.5f || durationMillis <= 0) {
            offsetPx = clampedTarget
            return
        }
        animate(
            initialValue = start,
            targetValue = clampedTarget,
            initialVelocity = initialVelocityPxPerSec,
            animationSpec = tween(durationMillis = durationMillis, easing = SheetSlideEasing),
        ) { value, _ ->
            offsetPx = value
        }
        offsetPx = clampedTarget
    }
}

private val SheetSlideEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * Decides whether releasing a dragged Now Playing overlay should dismiss it or snap it back open.
 *
 * - A fast downward fling (`velocityPxPerSec >= dismissVelocityPxPerSec`) dismisses as soon as the
 *   sheet has been pulled down at all (`offsetPx > 0f`).
 * - A fast upward fling (`velocityPxPerSec <= -dismissVelocityPxPerSec`) always cancels dismissal
 *   and snaps back open, even if the finger had dragged past the distance threshold.
 * - Otherwise, dismisses once dragged past `min(22% of container height, dismissDistancePx)`.
 */
internal fun shouldDismissOverlaySheet(
    offsetPx: Float,
    containerHeightPx: Float,
    velocityPxPerSec: Float,
    dismissDistancePx: Float,
    dismissVelocityPxPerSec: Float,
): Boolean {
    if (containerHeightPx <= 0f) return false
    if (velocityPxPerSec >= dismissVelocityPxPerSec && offsetPx > 0f) return true
    if (velocityPxPerSec <= -dismissVelocityPxPerSec) return false
    val effectiveDistance = minOf(containerHeightPx * 0.22f, dismissDistancePx).coerceAtLeast(1f)
    return offsetPx >= effectiveDistance
}

/**
 * Scales settle animation duration proportionally to the remaining travel distance so releasing
 * near the top or bottom feels snappy rather than sluggish.
 */
internal fun computeSheetSettleDurationMs(
    distancePx: Float,
    containerHeightPx: Float,
    minDurationMs: Int = 120,
    maxDurationMs: Int = 260,
): Int {
    if (containerHeightPx <= 0f) return minDurationMs
    val fraction = (abs(distancePx) / containerHeightPx).coerceIn(0f, 1f)
    return (minDurationMs + (maxDurationMs - minDurationMs) * fraction).roundToInt()
}
