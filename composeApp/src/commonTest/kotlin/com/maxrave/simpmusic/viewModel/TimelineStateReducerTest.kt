package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.model.streams.TimeLine
import com.maxrave.domain.mediaservice.handler.SimpleMediaState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimelineStateReducerTest {
    @Test
    fun `paused restored queue clears loading at zero position`() {
        val initial = TimeLine(current = -1L, total = 216_000L, bufferedPercent = 0, loading = true)

        val afterProgressZero =
            reduceTimelineForMediaState(
                current = initial,
                mediaState = SimpleMediaState.Progress(0L),
                wantsToPlay = false,
                playerDurationMs = 216_000L,
                readyProgressMs = 0L,
                bufferedPositionMs = 0L,
            )
        assertFalse(afterProgressZero.loading)
        assertEquals(0L, afterProgressZero.current)
        assertEquals(216_000L, afterProgressZero.total)

        val afterPausedReady =
            reduceTimelineForMediaState(
                current = initial,
                mediaState = SimpleMediaState.Ready(duration = -9_223_372_036_854_775_807L),
                wantsToPlay = false,
                playerDurationMs = -9_223_372_036_854_775_807L,
                readyProgressMs = 0L,
                bufferedPositionMs = 0L,
            )
        assertFalse(afterPausedReady.loading)
        assertEquals(216_000L, afterPausedReady.total)
    }

    @Test
    fun `buffering and loading stay false while paused without playWhenReady`() {
        val paused = TimeLine(current = 12_000L, total = 216_000L, bufferedPercent = 0, loading = true)

        val afterBuffering =
            reduceTimelineForMediaState(
                current = paused,
                mediaState = SimpleMediaState.Buffering(12_000L),
                wantsToPlay = false,
                playerDurationMs = 216_000L,
                readyProgressMs = 12_000L,
                bufferedPositionMs = 12_000L,
            )
        assertFalse(afterBuffering.loading)

        val afterLoadingWithUnsetDuration =
            reduceTimelineForMediaState(
                current = paused,
                mediaState = SimpleMediaState.Loading(bufferedPercentage = 45, duration = -9_223_372_036_854_775_807L),
                wantsToPlay = false,
                playerDurationMs = 216_000L,
                readyProgressMs = 12_000L,
                bufferedPositionMs = 12_000L,
            )
        assertFalse(afterLoadingWithUnsetDuration.loading)
        assertEquals(45, afterLoadingWithUnsetDuration.bufferedPercent)
        assertEquals(216_000L, afterLoadingWithUnsetDuration.total)
    }

    @Test
    fun `playing without network keeps loading true until buffer or progress advances`() {
        val waitingToPlay = TimeLine(current = 0L, total = 216_000L, bufferedPercent = 0, loading = false)

        val buffering =
            reduceTimelineForMediaState(
                current = waitingToPlay,
                mediaState = SimpleMediaState.Buffering(0L),
                wantsToPlay = true,
                playerDurationMs = 216_000L,
                readyProgressMs = 0L,
                bufferedPositionMs = 0L,
            )
        assertTrue(buffering.loading)

        val unbufferedReady =
            reduceTimelineForMediaState(
                current = buffering,
                mediaState = SimpleMediaState.Ready(duration = 216_000L),
                wantsToPlay = true,
                playerDurationMs = 216_000L,
                readyProgressMs = 0L,
                bufferedPositionMs = 0L,
            )
        assertTrue(unbufferedReady.loading)

        val bufferedReady =
            reduceTimelineForMediaState(
                current = unbufferedReady,
                mediaState = SimpleMediaState.Ready(duration = 216_000L),
                wantsToPlay = true,
                playerDurationMs = 216_000L,
                readyProgressMs = 0L,
                bufferedPositionMs = 5_000L,
            )
        assertFalse(bufferedReady.loading)
        assertEquals(216_000L, bufferedReady.total)
    }
}
