package com.maxrave.simpmusic.ui.screen.player

import com.maxrave.simpmusic.ui.component.MarqueePhase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NowPlayingOverlayStateTest {

    @Test
    fun fastDownwardFlingDismissesOverlay() {
        assertTrue(
            shouldDismissOverlaySheet(
                offsetPx = 40f,
                containerHeightPx = 2000f,
                velocityPxPerSec = 1800f,
                dismissDistancePx = 390f,
                dismissVelocityPxPerSec = 1350f,
            ),
        )
    }

    @Test
    fun fastUpwardFlingCancelsDismissEvenPastDistanceThreshold() {
        assertFalse(
            shouldDismissOverlaySheet(
                offsetPx = 700f,
                containerHeightPx = 2000f,
                velocityPxPerSec = -1600f,
                dismissDistancePx = 390f,
                dismissVelocityPxPerSec = 1350f,
            ),
        )
    }

    @Test
    fun slowReleaseUsesEffectiveDistanceThreshold() {
        // min(2000 * 0.22 = 440, 390) = 390px
        assertFalse(
            shouldDismissOverlaySheet(
                offsetPx = 300f,
                containerHeightPx = 2000f,
                velocityPxPerSec = 100f,
                dismissDistancePx = 390f,
                dismissVelocityPxPerSec = 1350f,
            ),
        )
        assertTrue(
            shouldDismissOverlaySheet(
                offsetPx = 400f,
                containerHeightPx = 2000f,
                velocityPxPerSec = 0f,
                dismissDistancePx = 390f,
                dismissVelocityPxPerSec = 1350f,
            ),
        )
    }

    @Test
    fun zeroContainerHeightNeverDismisses() {
        assertFalse(
            shouldDismissOverlaySheet(
                offsetPx = 500f,
                containerHeightPx = 0f,
                velocityPxPerSec = 2000f,
                dismissDistancePx = 300f,
                dismissVelocityPxPerSec = 1000f,
            ),
        )
    }

    @Test
    fun settleDurationScalesAndClampsCleanly() {
        assertEquals(120, computeSheetSettleDurationMs(0f, 1000f, minDurationMs = 120, maxDurationMs = 260))
        assertEquals(190, computeSheetSettleDurationMs(500f, 1000f, minDurationMs = 120, maxDurationMs = 260))
        assertEquals(260, computeSheetSettleDurationMs(1500f, 1000f, minDurationMs = 120, maxDurationMs = 260))
    }

    @Test
    fun sheetControllerDragPausesMarqueeAndSnapToTopResumesIt() {
        val controller = NowPlayingSheetController(initialOffsetPx = 1000f)
        assertFalse(controller.isExpanded)
        assertFalse(controller.isMarqueeActive)

        controller.snapToTop()
        controller.isExpanded = true
        assertTrue(controller.isMarqueeActive)

        val consumedDown = controller.dragBy(deltaPx = 120f, maxOffsetPx = 1000f)
        assertEquals(120f, consumedDown, 0.01f)
        assertEquals(120f, controller.offsetPx, 0.01f)
        assertTrue(controller.isDragging)
        assertFalse(controller.isMarqueeActive)

        // Dragging past bounds clamps cleanly to [0f, maxOffsetPx]
        val consumedUp = controller.dragBy(deltaPx = -200f, maxOffsetPx = 1000f)
        assertEquals(-120f, consumedUp, 0.01f)
        assertEquals(0f, controller.offsetPx, 0.01f)
        assertFalse(controller.isDragging)
        assertTrue(controller.isMarqueeActive)
    }

    @Test
    fun hoistedLargePlayerMarqueeStatesPreserveOffsetAcrossReopen() {
        val sessionState = NowPlayingSessionUiState()
        val titleState = sessionState.marqueeStates.title
        val artistState = sessionState.marqueeStates.artist

        titleState.bindTrackKey("vid123:Very Long Song Title")
        artistState.bindTrackKey("vid123:Very Long Artist Name")

        // Advance past 1200ms initial delay + 800ms scrolling @ 100px/s -> 80px
        repeat(100) {
            titleState.step(
                deltaNanos = 20_000_000L,
                cycleLengthPx = 500f,
                velocityPxPerSecond = 100f,
                initialDelayMs = 1200L,
                repeatDelayMs = 1500L,
            )
            artistState.step(
                deltaNanos = 20_000_000L,
                cycleLengthPx = 420f,
                velocityPxPerSecond = 100f,
                initialDelayMs = 1200L,
                repeatDelayMs = 1500L,
            )
        }
        assertEquals(MarqueePhase.SCROLLING, titleState.phase)
        assertEquals(80f, titleState.offsetPx, 0.01f)
        assertEquals(80f, artistState.offsetPx, 0.01f)

        // Simulates closing & reopening the full player on the exact same track:
        sessionState.marqueeStates.title.bindTrackKey("vid123:Very Long Song Title")
        sessionState.marqueeStates.artist.bindTrackKey("vid123:Very Long Artist Name")
        assertEquals(80f, sessionState.marqueeStates.title.offsetPx, 0.01f)
        assertEquals(80f, sessionState.marqueeStates.artist.offsetPx, 0.01f)
        assertEquals(MarqueePhase.SCROLLING, sessionState.marqueeStates.title.phase)

        // Switching to a new track resets cleanly to 0f / INITIAL_DELAY
        sessionState.marqueeStates.title.bindTrackKey("vid456:Another Song")
        assertEquals(0f, sessionState.marqueeStates.title.offsetPx, 0.01f)
        assertEquals(MarqueePhase.INITIAL_DELAY, sessionState.marqueeStates.title.phase)
    }

    @Test
    fun fullOcclusionOnlyWhenSettledAtTopAndPreservesIsExpanded() {
        val controller = NowPlayingSheetController(initialOffsetPx = 1000f)
        // Opening animation (offsetPx > 0.5f) -> never occluded
        assertFalse(controller.isFullyOpaqueCover)

        // Settled at top -> fully occluded
        controller.snapToTop()
        controller.isExpanded = true
        assertTrue(controller.isFullyOpaqueCover)

        // User starts dragging -> occlusion drops immediately while isExpanded stays true
        controller.isDragging = true
        assertFalse(controller.isFullyOpaqueCover)
        assertTrue(controller.isExpanded)

        // User drags down then snaps back to top -> occluded again
        controller.dragBy(deltaPx = 80f, maxOffsetPx = 1000f)
        assertFalse(controller.isFullyOpaqueCover)
        assertTrue(controller.isExpanded)
        controller.snapToTop()
        assertTrue(controller.isFullyOpaqueCover)

        // Programmatic dismiss starts -> occlusion drops immediately while isExpanded stays true until done
        controller.isDismissing = true
        assertFalse(controller.isFullyOpaqueCover)
        assertTrue(controller.isExpanded)
    }
}
