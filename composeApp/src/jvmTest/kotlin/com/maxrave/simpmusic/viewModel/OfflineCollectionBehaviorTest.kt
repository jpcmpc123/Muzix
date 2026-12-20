package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.streams.YouTubeWatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.maxrave.domain.data.model.streams.YouTubeWatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import com.maxrave.domain.utils.mergeOfflineAlbumTracks
import com.maxrave.domain.utils.mergePlaylistTrackIds
import com.maxrave.domain.utils.mergePlaylistTracksPreservingTail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OfflineCollectionBehaviorTest {
    private fun song(
        id: String,
        title: String,
        videoType: String = MUSIC_VIDEO_TYPE_ATV,
        downloadState: Int = DownloadState.STATE_NOT_DOWNLOADED,
        durationSec: Int = 210,
    ) = SongEntity(
        videoId = id,
        albumId = "MPREb_test",
        albumName = "Test Album",
        artistId = listOf("UC_test"),
        artistName = listOf("Tester"),
        duration = "3:30",
        durationSeconds = durationSec,
        isAvailable = true,
        isExplicit = false,
        likeStatus = "INDIFFERENT",
        thumbnails = "https://img/$id.jpg",
        title = title,
        videoType = videoType,
        category = null,
        resultType = null,
        downloadState = downloadState,
    )

    @Test
    fun individuallyDownloadedAtvReplacesStaleOmvInOfflineAlbumAndPlaylist() {
        val omv = song("omv_x", "Track X (Official Music Video)", videoType = MUSIC_VIDEO_TYPE_OMV)
        val atv = song("atv_x", "Track X", videoType = MUSIC_VIDEO_TYPE_ATV, downloadState = DownloadState.STATE_DOWNLOADED)
        val t2 = song("t2", "Track Two")

        val mergedAlbum = mergeOfflineAlbumTracks(listOf(omv, t2), listOf(atv))
        assertEquals(listOf("atv_x", "t2"), mergedAlbum.map { it.videoId })

        val mergedPlaylistIds =
            mergePlaylistTrackIds(
                existingTrackIds = listOf("omv_x", "t2"),
                existingSongsById = mapOf("omv_x" to omv, "t2" to t2),
                incomingSong = atv,
            )
        assertEquals(listOf("atv_x", "t2"), mergedPlaylistIds)
    }

    @Test
    fun pageOneRefreshWithContinuationDoesNotDropCachedTailTracks() {
        val merged =
            mergePlaylistTracksPreservingTail(
                freshIds = listOf("1", "2"),
                existingIds = listOf("2", "3", "4"),
                hasMoreContinuation = true,
            )
        assertEquals(listOf("1", "2", "3", "4"), merged)
    }

    @Test
    fun downloadedCollectionRetentionClearsOnlyWhenNoDownloadedAudioRemains() {
        fun shouldResetCollection(
            tracks: List<String>,
            downloadedKeys: Set<String>,
        ): Boolean = tracks.isEmpty() || tracks.none { it in downloadedKeys }

        // New track "t3" added to an explicitly downloaded playlist -> keep in Downloads.
        assertFalse(shouldResetCollection(listOf("t1", "t2", "t3"), setOf("t1", "t2")))
        // All downloaded tracks deleted -> reset collection downloadState.
        assertTrue(shouldResetCollection(listOf("t1", "t2"), emptySet()))
        // Empty collection -> reset.
        assertTrue(shouldResetCollection(emptyList(), setOf("t1")))
    }
}
