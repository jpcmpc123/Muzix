package com.maxrave.simpmusic.utils

import com.maxrave.domain.data.model.browse.album.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CollectionMetadataFormatterTest {
    private fun trackWithSeconds(seconds: Int?) =
        Track(
            album = null,
            artists = null,
            duration = null,
            durationSeconds = seconds,
            isAvailable = true,
            isExplicit = false,
            likeStatus = null,
            thumbnails = null,
            title = "Track",
            videoId = "id",
            videoType = null,
            category = null,
            feedbackTokens = null,
            resultType = null,
            year = null,
        )

    @Test
    fun `formatTotalSecondsShort formats under minute, minutes only, hours and minutes, and exact hours`() {
        assertNull(formatTotalSecondsShort(0, hoursShort = "h", minutesShort = "min"))
        assertEquals("< 1 min", formatTotalSecondsShort(42, hoursShort = "h", minutesShort = "min"))
        assertEquals("42 min", formatTotalSecondsShort(42 * 60, hoursShort = "h", minutesShort = "min"))
        assertEquals("1 h 14 min", formatTotalSecondsShort(74 * 60, hoursShort = "h", minutesShort = "min"))
        assertEquals("2 h", formatTotalSecondsShort(120 * 60, hoursShort = "h", minutesShort = "min"))
    }

    @Test
    fun `formatCollectionDurationLabel prefers summed track durations and falls back to raw length`() {
        val tracks = listOf(trackWithSeconds(180), trackWithSeconds(240), trackWithSeconds(null))
        assertEquals(
            "7 min",
            formatCollectionDurationLabel(tracks, fallbackRawLength = "42 minutes", hoursShort = "h", minutesShort = "min"),
        )
        assertEquals(
            "42 minutos",
            formatCollectionDurationLabel(emptyList(), fallbackRawLength = " 42 minutos ", hoursShort = "h", minutesShort = "min"),
        )
        assertNull(
            formatCollectionDurationLabel(emptyList(), fallbackRawLength = "   ", hoursShort = "h", minutesShort = "min"),
        )
    }

    @Test
    fun `buildCollectionMetadataSubtitle omits blank parts without dangling bullets`() {
        assertEquals("Álbum • 2026 • 42 min", buildCollectionMetadataSubtitle("Álbum", "2026", "42 min"))
        assertEquals("Playlist • 2026", buildCollectionMetadataSubtitle("Playlist", "2026", null))
        assertEquals("Rádio • Ilimitado", buildCollectionMetadataSubtitle("Rádio", "", "Ilimitado"))
    }
}
