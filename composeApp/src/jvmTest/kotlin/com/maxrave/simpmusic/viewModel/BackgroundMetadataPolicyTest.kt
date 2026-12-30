package com.maxrave.simpmusic.viewModel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackgroundMetadataPolicyTest {
    @Test
    fun backgroundPolicy_blocksNetworkMetadataAndLyricsUnlessForegroundOrForced() {
        assertFalse(BackgroundMetadataPolicy.shouldFetchNetworkMetadata(isAppForeground = false))
        assertTrue(BackgroundMetadataPolicy.shouldFetchNetworkMetadata(isAppForeground = true))

        assertFalse(BackgroundMetadataPolicy.shouldFetchLyricsFromNetwork(isAppForeground = false, forceRefresh = false))
        assertTrue(BackgroundMetadataPolicy.shouldFetchLyricsFromNetwork(isAppForeground = false, forceRefresh = true))
        assertTrue(BackgroundMetadataPolicy.shouldFetchLyricsFromNetwork(isAppForeground = true, forceRefresh = false))
    }

    @Test
    fun deferredForegroundEnrichment_flushesOnceOnlyWhenTrackStillActive() {
        val tracker = DeferredForegroundEnrichment()
        assertNull(tracker.consumeIfMatches("trackA"))

        tracker.defer("trackA")
        assertEquals("trackA", tracker.peek())
        // Track changed before returning to foreground -> discard stale pending ID
        assertNull(tracker.consumeIfMatches("trackB"))
        assertNull(tracker.peek())

        // Same track still active when returning to foreground -> consume once
        tracker.defer("trackB")
        assertEquals("trackB", tracker.consumeIfMatches("trackB"))
        assertNull(tracker.consumeIfMatches("trackB"))
    }
}
