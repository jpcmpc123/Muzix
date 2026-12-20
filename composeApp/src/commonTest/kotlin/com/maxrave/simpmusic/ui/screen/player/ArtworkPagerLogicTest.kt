package com.maxrave.simpmusic.ui.screen.player

import com.maxrave.domain.data.model.browse.album.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArtworkPagerLogicTest {
    private fun track(id: String) =
        Track(
            album = null,
            artists = emptyList(),
            duration = "3:00",
            durationSeconds = 180,
            isAvailable = true,
            isExplicit = false,
            likeStatus = null,
            thumbnails = emptyList(),
            title = "Track $id",
            videoId = id,
            videoType = null,
            category = null,
            feedbackTokens = null,
            resultType = null,
        )

    @Test
    fun deriveOrderIndexFindsTrackWhenPlayerIndexStaleAtZero() {
        val queue = listOf(track("m0"), track("m1"), track("m42"), track("m99"))
        assertEquals(
            2,
            deriveOrderIndex(
                queue = queue,
                nowPlayingVideoId = "m42",
                playerOrderIndex = 0,
            ),
        )
    }

    @Test
    fun deriveOrderIndexPrefersPlayerIndexForDuplicateTrackIds() {
        val queue = listOf(track("dup"), track("other"), track("dup"))
        assertEquals(
            0,
            deriveOrderIndex(
                queue = queue,
                nowPlayingVideoId = "dup",
                playerOrderIndex = 0,
            ),
        )
    }

    @Test
    fun shouldAnimatePagerSyncOnlyForAdjacentTrackChangeInSameQueue() {
        assertTrue(
            shouldAnimatePagerSync(
                currentPage = 10,
                targetPage = 11,
                previousVideoId = "m10",
                currentVideoId = "m11",
                queueChanged = false,
            ),
        )
        assertTrue(
            shouldAnimatePagerSync(
                currentPage = 10,
                targetPage = 9,
                previousVideoId = "m10",
                currentVideoId = "m9",
                queueChanged = false,
            ),
        )
    }

    @Test
    fun shouldAnimatePagerSyncReturnsFalseForQueueChangeSameTrackOrFarJump() {
        // Queue replaced
        assertFalse(
            shouldAnimatePagerSync(
                currentPage = 0,
                targetPage = 1,
                previousVideoId = "a0",
                currentVideoId = "b1",
                queueChanged = true,
            ),
        )
        // Same track shifted index after reorder/trim
        assertFalse(
            shouldAnimatePagerSync(
                currentPage = 0,
                targetPage = 1,
                previousVideoId = "m1",
                currentVideoId = "m1",
                queueChanged = false,
            ),
        )
        // Far jump
        assertFalse(
            shouldAnimatePagerSync(
                currentPage = 0,
                targetPage = 42,
                previousVideoId = "m0",
                currentVideoId = "m42",
                queueChanged = false,
            ),
        )
        // Missing ids
        assertFalse(
            shouldAnimatePagerSync(
                currentPage = 0,
                targetPage = 1,
                previousVideoId = null,
                currentVideoId = "m1",
                queueChanged = false,
            ),
        )
    }
}
