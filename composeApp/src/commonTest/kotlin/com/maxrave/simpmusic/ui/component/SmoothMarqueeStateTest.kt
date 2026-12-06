package com.maxrave.simpmusic.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals

class SmoothMarqueeStateTest {

    @Test
    fun pauseAndResumePreservesOffsetAndPhaseForSameTrack() {
        val state = PersistentMarqueeState("trackA:Long Song Title")

        // Advance past the 1200ms initial delay in 20ms frame steps.
        repeat(60) {
            state.step(
                deltaNanos = 20_000_000L,
                cycleLengthPx = 400f,
                velocityPxPerSecond = 100f,
                initialDelayMs = 1200L,
                repeatDelayMs = 1500L,
            )
        }
        assertEquals(MarqueePhase.SCROLLING, state.phase)
        assertEquals(0f, state.offsetPx)

        // Scroll for 1 second (50 steps x 20ms @ 100 px/s -> 100 px).
        repeat(50) {
            state.step(
                deltaNanos = 20_000_000L,
                cycleLengthPx = 400f,
                velocityPxPerSecond = 100f,
                initialDelayMs = 1200L,
                repeatDelayMs = 1500L,
            )
        }
        val offsetBeforePause = state.offsetPx
        assertEquals(100f, offsetBeforePause, 0.01f)

        // Re-binding the exact same trackKey (e.g. player opens and then closes back to MiniPlayer)
        // must NOT reset offsetPx or phase.
        state.bindTrackKey("trackA:Long Song Title")
        assertEquals(MarqueePhase.SCROLLING, state.phase)
        assertEquals(100f, state.offsetPx, 0.01f)

        // Resuming continues cleanly from 100f -> 150f over 500ms.
        repeat(25) {
            state.step(
                deltaNanos = 20_000_000L,
                cycleLengthPx = 400f,
                velocityPxPerSecond = 100f,
                initialDelayMs = 1200L,
                repeatDelayMs = 1500L,
            )
        }
        assertEquals(150f, state.offsetPx, 0.01f)
    }

    @Test
    fun bindTrackKeyResetsOnlyWhenTrackChanges() {
        val state = PersistentMarqueeState("trackA:Song A")
        state.phase = MarqueePhase.SCROLLING
        state.offsetPx = 120f

        state.bindTrackKey("trackA:Song A")
        assertEquals(120f, state.offsetPx)
        assertEquals(MarqueePhase.SCROLLING, state.phase)

        state.bindTrackKey("trackB:Song B")
        assertEquals(0f, state.offsetPx)
        assertEquals(MarqueePhase.INITIAL_DELAY, state.phase)
        assertEquals(0L, state.phaseElapsedNanos)
    }

    @Test
    fun cycleWidthShrinkNormalizesOffsetWithoutResettingToZero() {
        val state = PersistentMarqueeState("trackA:Title")
        state.phase = MarqueePhase.SCROLLING
        state.offsetPx = 350f

        state.step(
            deltaNanos = 10_000_000L,
            cycleLengthPx = 300f,
            velocityPxPerSecond = 100f,
            initialDelayMs = 1200L,
            repeatDelayMs = 1500L,
        )
        // 350 % 300 = 50 + 1px for the 10ms frame = 51f (does NOT jump back to 0f).
        assertEquals(51f, state.offsetPx, 0.01f)
        assertEquals(MarqueePhase.SCROLLING, state.phase)
    }
}
