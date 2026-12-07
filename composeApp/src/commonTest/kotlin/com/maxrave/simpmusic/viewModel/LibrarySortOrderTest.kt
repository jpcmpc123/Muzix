package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.simpmusic.localaudio.DeviceAudioTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LibrarySortOrderTest {
    @Test
    fun parseLibrarySortOrderDefaultsToRecentActivityOnUnknown() {
        assertEquals(LibrarySortOrder.RECENT_ACTIVITY, parseLibrarySortOrder(null))
        assertEquals(LibrarySortOrder.RECENT_ACTIVITY, parseLibrarySortOrder("UNKNOWN"))
        assertEquals(LibrarySortOrder.TITLE_ASC, parseLibrarySortOrder("TITLE_ASC"))
        assertEquals(LibrarySortOrder.TITLE_DESC, parseLibrarySortOrder("TITLE_DESC"))
    }

    @Test
    fun sortYouTubePlaylistsRespectsRequestedOrder() {
        val list =
            listOf(
                playlist("VL1", "Rock Classics"),
                playlist("VL2", "acoustic chill"),
                playlist("VL3", "Zeta Mix"),
            )

        assertEquals(
            listOf("VL1", "VL2", "VL3"),
            sortYouTubePlaylists(list, LibrarySortOrder.RECENT_ACTIVITY).map { it.browseId },
        )
        assertEquals(
            listOf("VL2", "VL1", "VL3"),
            sortYouTubePlaylists(list, LibrarySortOrder.TITLE_ASC).map { it.browseId },
        )
        assertEquals(
            listOf("VL3", "VL1", "VL2"),
            sortYouTubePlaylists(list, LibrarySortOrder.TITLE_DESC).map { it.browseId },
        )
    }

    @Test
    fun filterOfflineSearchResultsMatchesSongsPlaylistsAndDeviceTracks() {
        val downloaded =
            listOf(
                song("s1", title = "Bohemian Rhapsody", artist = "Queen", album = "A Night at the Opera"),
                song("s2", title = "So What", artist = "Miles Davis", album = "Kind of Blue"),
            )
        val localPlaylists =
            listOf(
                LocalPlaylistEntity(id = 1L, title = "Queen Favorites"),
                LocalPlaylistEntity(id = 2L, title = "Late Night Jazz"),
            )
        val deviceTracks =
            listOf(
                deviceTrack(10L, title = "Radio Ga Ga", artist = "Queen", album = "The Works"),
                deviceTrack(11L, title = "Blue in Green", artist = "Bill Evans", album = "Portrait"),
            )

        val blankResult = filterOfflineSearchResults("   ", downloaded, localPlaylists, deviceTracks)
        assertEquals(2, blankResult.downloadedSongs.size)
        assertEquals(2, blankResult.localPlaylists.size)
        assertEquals(2, blankResult.deviceTracks.size)

        val queenResult = filterOfflineSearchResults("queen", downloaded, localPlaylists, deviceTracks)
        assertFalse(queenResult.isEmpty)
        assertEquals(listOf("s1"), queenResult.downloadedSongs.map { it.videoId })
        assertEquals(listOf(1L), queenResult.localPlaylists.map { it.id })
        assertEquals(listOf(10L), queenResult.deviceTracks.map { it.mediaStoreId })

        val albumMatch = filterOfflineSearchResults("kind of blue", downloaded, localPlaylists, deviceTracks)
        assertEquals(listOf("s2"), albumMatch.downloadedSongs.map { it.videoId })
        assertTrue(albumMatch.localPlaylists.isEmpty())
        assertTrue(albumMatch.deviceTracks.isEmpty())

        val emptyResult = filterOfflineSearchResults("nonexistent-xyz", downloaded, localPlaylists, deviceTracks)
        assertTrue(emptyResult.isEmpty)
    }

    private fun playlist(
        browseId: String,
        title: String,
    ): PlaylistsResult =
        PlaylistsResult(
            author = "Tester",
            browseId = browseId,
            category = "Playlist",
            itemCount = "10",
            resultType = "Playlist",
            thumbnails = emptyList(),
            title = title,
        )

    private fun song(
        videoId: String,
        title: String,
        artist: String,
        album: String,
    ): SongEntity =
        SongEntity(
            videoId = videoId,
            albumName = album,
            artistName = listOf(artist),
            duration = "3:30",
            durationSeconds = 210,
            isAvailable = true,
            isExplicit = false,
            likeStatus = "",
            title = title,
            videoType = "SONG",
            category = "Music",
            resultType = "Song",
        )

    private fun deviceTrack(
        id: Long,
        title: String,
        artist: String,
        album: String,
    ): DeviceAudioTrack =
        DeviceAudioTrack(
            mediaStoreId = id,
            title = title,
            artist = artist,
            album = album,
            albumId = 0L,
            durationMs = 180_000L,
            sizeBytes = 4_000_000L,
            dateAddedSeconds = 1_700_000_000L,
            relativePath = "Music/",
            folderPath = "/storage/emulated/0/Music",
            folderName = "Music",
            displayName = "$title.mp3",
        )
}
