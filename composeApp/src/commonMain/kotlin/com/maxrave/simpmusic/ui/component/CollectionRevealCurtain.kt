package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/**
 * Duration the collection screen stays on pure black + full-brightness back arrow
 * AFTER the NavHost enter/exit transition has completely finished.
 */
internal const val COLLECTION_PURE_BLACK_HOLD_MS = 200L

/** Draw-phase fade duration lifting the black curtain off the pre-warmed collection content. */
internal const val COLLECTION_REVEAL_FADE_MS = 240

/**
 * Delay after pure black + back arrow settles before showing the center loading spinner on
 * genuinely slow network opens. Strictly greater than [COLLECTION_PURE_BLACK_HOLD_MS] so cached
 * or moderately fast opens never flash a spinner during the black hold.
 */
internal const val COLLECTION_SPINNER_DELAY_AFTER_BLACK_MS = 280L

/** Safety bound in case a navigation transition is interrupted before reporting settled. */
internal const val COLLECTION_NAV_SETTLE_FALLBACK_MS = 600L

internal fun isNavEnterTransitionSettled(
    currentState: EnterExitState,
    targetState: EnterExitState,
    isRunning: Boolean,
): Boolean =
    currentState == EnterExitState.Visible &&
        targetState == EnterExitState.Visible &&
        !isRunning

internal fun latchNavEnterCompleted(
    alreadyCompleted: Boolean,
    isNowSettled: Boolean,
): Boolean = alreadyCompleted || isNowSettled

internal fun computeRemainingBlackHoldMs(
    elapsedSinceBlackSettledMs: Long,
    targetHoldMs: Long = COLLECTION_PURE_BLACK_HOLD_MS,
): Long = (targetHoldMs - elapsedSinceBlackSettledMs.coerceAtLeast(0L)).coerceAtLeast(0L)

@Composable
internal fun rememberIsNavEnterSettled(transition: Transition<EnterExitState>): State<Boolean> =
    remember(transition) {
        derivedStateOf {
            isNavEnterTransitionSettled(
                currentState = transition.currentState,
                targetState = transition.targetState,
                isRunning = transition.isRunning,
            )
        }
    }

@Stable
internal class CollectionRevealState(
    val canMountContent: Boolean,
    val showRevealCurtain: Boolean,
    val showLoadingSpinner: Boolean,
    val scrimAlpha: Animatable<Float, AnimationVector1D>,
)

/**
 * Deterministic 3-stage reveal controller for Album / Playlist / LocalPlaylist screens:
 *
 * 1. While the NavHost enter transition is running, [canMountContent] stays `false` so the
 *    heavy `LazyColumn` + artwork + glass shaders never contend with the outgoing fade-out.
 *    Data loading and hero artwork prep still run in parallel in the background.
 * 2. The exact frame [isNavEnterSettled] reports `true`, [navEnterCompleted] latches permanently
 *    (so pressing Back / `PostExit` never unmounts content) and a monotonic 200 ms pure-black
 *    hold starts while [canMountContent] mounts the ready content invisibly behind the opaque
 *    black curtain and warms up 2 real GPU frames.
 * 3. Only after BOTH the full 200 ms pure-black hold AND 2 rendered content frames complete does
 *    [scrimAlpha] animate `1f -> 0f` purely in the draw phase — making cold, warm, and repeated
 *    cached opens feel identical across all Android animation scales.
 */
@Composable
internal fun rememberCollectionRevealState(
    key: Any?,
    isDataReady: Boolean,
    isNavEnterSettled: Boolean = true,
): CollectionRevealState {
    var navEnterCompleted by remember(key) { mutableStateOf(isNavEnterSettled) }
    val latched = latchNavEnterCompleted(navEnterCompleted, isNavEnterSettled)
    if (latched != navEnterCompleted) {
        navEnterCompleted = latched
    }

    LaunchedEffect(key) {
        if (!navEnterCompleted) {
            delay(COLLECTION_NAV_SETTLE_FALLBACK_MS)
            navEnterCompleted = true
        }
    }

    var blackHoldElapsed by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, navEnterCompleted) {
        if (!navEnterCompleted || blackHoldElapsed) return@LaunchedEffect
        val blackSettledMark = TimeSource.Monotonic.markNow()
        while (true) {
            val remaining =
                computeRemainingBlackHoldMs(
                    elapsedSinceBlackSettledMs = blackSettledMark.elapsedNow().inWholeMilliseconds,
                )
            if (remaining <= 0L) break
            delay(remaining)
        }
        blackHoldElapsed = true
    }

    var showLoadingSpinner by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, navEnterCompleted) {
        if (!navEnterCompleted || showLoadingSpinner) return@LaunchedEffect
        delay(COLLECTION_SPINNER_DELAY_AFTER_BLACK_MS)
        showLoadingSpinner = true
    }

    val canMountContent = navEnterCompleted && isDataReady
    var contentWarmedUp by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, canMountContent) {
        if (!canMountContent || contentWarmedUp) return@LaunchedEffect
        // Let LazyColumn, hero artwork upload, and glass shaders finish their first full frame
        // behind the opaque black curtain; the reveal effect below aligns the next vsync frame
        // (2 frames total instead of 3, avoiding extra lag on cold first opens).
        withFrameNanos { }
        contentWarmedUp = true
    }

    val scrimAlpha = remember(key) { Animatable(1f) }
    var showRevealCurtain by remember(key) { mutableStateOf(true) }
    LaunchedEffect(key, contentWarmedUp, blackHoldElapsed) {
        if (!contentWarmedUp || !blackHoldElapsed || !showRevealCurtain) return@LaunchedEffect
        // Align reveal start to a clean vsync boundary (2nd frame after content mount on cold opens).
        withFrameNanos { }
        scrimAlpha.animateTo(
            targetValue = 0f,
            animationSpec =
                tween(
                    durationMillis = COLLECTION_REVEAL_FADE_MS,
                    easing = LinearOutSlowInEasing,
                ),
        )
        showRevealCurtain = false
    }

    return remember(canMountContent, showRevealCurtain, showLoadingSpinner, scrimAlpha) {
        CollectionRevealState(
            canMountContent = canMountContent,
            showRevealCurtain = showRevealCurtain,
            showLoadingSpinner = showLoadingSpinner,
            scrimAlpha = scrimAlpha,
        )
    }
}

@Composable
internal fun CollectionRevealCurtain(
    scrimAlpha: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .drawBehind {
                    val alpha = scrimAlpha.value
                    if (alpha > 0f) {
                        drawRect(Color.Black.copy(alpha = alpha))
                    }
                },
    )
}
