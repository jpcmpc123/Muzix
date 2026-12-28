package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.EnterExitState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CollectionRevealCurtainTest {
    @Test
    fun navEnterTransitionNotSettledWhileEntering() {
        assertFalse(
            isNavEnterTransitionSettled(
                currentState = EnterExitState.PreEnter,
                targetState = EnterExitState.Visible,
                isRunning = true,
            ),
        )
        assertFalse(
            isNavEnterTransitionSettled(
                currentState = EnterExitState.Visible,
                targetState = EnterExitState.Visible,
                isRunning = true,
            ),
        )
    }

    @Test
    fun navEnterTransitionSettledOnlyWhenVisibleAndIdle() {
        assertTrue(
            isNavEnterTransitionSettled(
                currentState = EnterExitState.Visible,
                targetState = EnterExitState.Visible,
                isRunning = false,
            ),
        )
    }

    @Test
    fun navEnterLatchStaysTrueOnBackExit() {
        val entering = latchNavEnterCompleted(alreadyCompleted = false, isNowSettled = false)
        assertFalse(entering)

        val settled = latchNavEnterCompleted(alreadyCompleted = entering, isNowSettled = true)
        assertTrue(settled)

        // Pressing Back moves transition to Visible -> PostExit (isNowSettled = false);
        // the latch must keep content mounted so popExitTransition fades cleanly without black flash.
        val exitingSettled =
            isNavEnterTransitionSettled(
                currentState = EnterExitState.Visible,
                targetState = EnterExitState.PostExit,
                isRunning = true,
            )
        assertFalse(exitingSettled)
        assertTrue(latchNavEnterCompleted(alreadyCompleted = settled, isNowSettled = exitingSettled))
    }

    @Test
    fun pureBlackHoldEnforcesFull200MsAfterSettlement() {
        assertEquals(200L, COLLECTION_PURE_BLACK_HOLD_MS)
        assertEquals(200L, computeRemainingBlackHoldMs(elapsedSinceBlackSettledMs = 0L))
        assertEquals(125L, computeRemainingBlackHoldMs(elapsedSinceBlackSettledMs = 75L))
        assertEquals(0L, computeRemainingBlackHoldMs(elapsedSinceBlackSettledMs = 200L))
        assertEquals(0L, computeRemainingBlackHoldMs(elapsedSinceBlackSettledMs = 350L))
        // Negative clock jitter never adds extra hold beyond target.
        assertEquals(200L, computeRemainingBlackHoldMs(elapsedSinceBlackSettledMs = -10L))
    }

    @Test
    fun spinnerDelayExceedsPureBlackHoldSoCachedOpensNeverFlashSpinner() {
        assertTrue(COLLECTION_SPINNER_DELAY_AFTER_BLACK_MS > COLLECTION_PURE_BLACK_HOLD_MS)
    }
}
