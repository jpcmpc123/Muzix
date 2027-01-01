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

    @Test
    fun lyricsRequestDeduplicator_firesOnceInBackgroundAndUpgradesOnceOnForeground() {
        val dedupe = LyricsRequestDeduplicator()

        // First background cache-only call dispatches; 2nd & 3rd identical calls are dropped.
        assertTrue(dedupe.shouldDispatch("vid1", allowNetwork = false))
        dedupe.markDispatched("vid1", allowNetwork = false)
        assertFalse(dedupe.shouldDispatch("vid1", allowNetwork = false))
        assertFalse(dedupe.shouldDispatch("vid1", allowNetwork = false))

        // Returning to foreground upgrades allowNetwork false -> true exactly once.
        assertTrue(dedupe.shouldDispatch("vid1", allowNetwork = true))
        dedupe.markDispatched("vid1", allowNetwork = true)
        assertFalse(dedupe.shouldDispatch("vid1", allowNetwork = true))
        assertFalse(dedupe.shouldDispatch("vid1", allowNetwork = false))

        // Explicit forceRefresh still dispatches; new track resets cleanly.
        assertTrue(dedupe.shouldDispatch("vid1", allowNetwork = true, forceRefresh = true))
        assertTrue(dedupe.shouldDispatch("vid2", allowNetwork = false))
    }
}
