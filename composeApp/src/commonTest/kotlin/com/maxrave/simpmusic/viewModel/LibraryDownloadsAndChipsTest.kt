package com.maxrave.simpmusic.viewModel

import com.maxrave.common.LibraryChipType
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.SongEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LibraryDownloadsAndChipsTest {
    @Test
    fun orderLibraryFilterChipsHidesInactiveChipsWhenFilteredLikeYouTubeMusic() {
        val baseOrder =
            listOf(
                LibraryChipType.DOWNLOADED_PLAYLIST,
                LibraryChipType.DEVICE_AUDIO,
                LibraryChipType.FAVORITE_PLAYLIST,
                LibraryChipType.FAVORITE_PODCAST,
                LibraryChipType.CHART,
                LibraryChipType.WRAPPED,
            )

        assertEquals(
            baseOrder,
            orderLibraryFilterChips(baseOrder, LibraryChipType.YOUR_LIBRARY, isOffline = false),
        )
        assertEquals(
            listOf(LibraryChipType.DOWNLOADED_PLAYLIST),
            orderLibraryFilterChips(baseOrder, LibraryChipType.DOWNLOADED_PLAYLIST, isOffline = false),
        )
        assertEquals(
            listOf(LibraryChipType.DEVICE_AUDIO),
            orderLibraryFilterChips(baseOrder, LibraryChipType.DEVICE_AUDIO, isOffline = false),
        )

        val offlineOrder =
            listOf(
                LibraryChipType.DOWNLOADED_PLAYLIST,
                LibraryChipType.DEVICE_AUDIO,
            )
        assertEquals(
            offlineOrder,
            orderLibraryFilterChips(offlineOrder, LibraryChipType.DOWNLOADED_PLAYLIST, isOffline = true),
        )
        assertEquals(
            listOf(LibraryChipType.DEVICE_AUDIO),
            orderLibraryFilterChips(offlineOrder, LibraryChipType.DEVICE_AUDIO, isOffline = true),
        )
    }

    @Test
    fun filterStandaloneDownloadedSongsExcludesDownloadedAlbumTracksOnly() {
        val standalone = song(videoId = "s_standalone", albumId = "MPREb_not_downloaded")
        val noAlbumSong = song(videoId = "s_no_album", albumId = null)
        val inAlbumByTrackId = song(videoId = "s_album_track_1", albumId = null)
        val inAlbumByAlbumId = song(videoId = "s_album_track_2", albumId = "MPREb_downloaded")
        val inNotDownloadedAlbum = song(videoId = "s_in_un_dl_album", albumId = "MPREb_not_downloaded")

        val downloadedAlbum =
            album(
                browseId = "MPREb_downloaded",
                audioPlaylistId = "OLAK_downloaded",
                tracks = listOf("s_album_track_1"),
                downloadState = DownloadState.STATE_DOWNLOADED,
            )
        val notDownloadedAlbum =
            album(
                browseId = "MPREb_not_downloaded",
                audioPlaylistId = "OLAK_not_downloaded",
                tracks = listOf("s_standalone", "s_in_un_dl_album"),
                downloadState = DownloadState.STATE_NOT_DOWNLOADED,
            )

        val result =
            filterStandaloneDownloadedSongs(
                downloadedSongs =
                    listOf(
                        standalone,
                        noAlbumSong,
                        inAlbumByTrackId,
                        inAlbumByAlbumId,
                        inNotDownloadedAlbum,
                    ),
                downloadedAlbums = listOf(downloadedAlbum, notDownloadedAlbum),
            )

        assertEquals(
            listOf("s_standalone", "s_no_album", "s_in_un_dl_album"),
            result.map { it.videoId },
        )
    }

    @Test
    fun resolveLibraryTabOnConnectivityChangeSwitchesBetweenDownloadsAndYourLibraryAutomatically() {
        val (offlineTab, autoSwitched) =
            resolveLibraryTabOnConnectivityChange(
                currentTab = LibraryChipType.YOUR_LIBRARY,
                isOffline = true,
                autoSwitchedToDownloadsOffline = false,
            )
        assertEquals(LibraryChipType.DOWNLOADED_PLAYLIST, offlineTab)
        assertTrue(autoSwitched)

        val (backOnlineTab, backOnlineAutoFlag) =
            resolveLibraryTabOnConnectivityChange(
                currentTab = offlineTab,
                isOffline = false,
                autoSwitchedToDownloadsOffline = autoSwitched,
            )
        assertEquals(LibraryChipType.YOUR_LIBRARY, backOnlineTab)
        assertFalse(backOnlineAutoFlag)
    }

    @Test
    fun resolveLibraryTabOnConnectivityChangePreservesManualDownloadsAndDeviceAudio() {
        // Manual Downloads while online should stay on Downloads even if internet flickers back
        val (manualOfflineTab, manualAutoFlag) =
            resolveLibraryTabOnConnectivityChange(
                currentTab = LibraryChipType.DOWNLOADED_PLAYLIST,
                isOffline = true,
                autoSwitchedToDownloadsOffline = false,
            )
        assertEquals(LibraryChipType.DOWNLOADED_PLAYLIST, manualOfflineTab)
        assertFalse(manualAutoFlag)

        val (afterOnlineTab, afterOnlineFlag) =
            resolveLibraryTabOnConnectivityChange(
                currentTab = manualOfflineTab,
                isOffline = false,
                autoSwitchedToDownloadsOffline = manualAutoFlag,
            )
        assertEquals(LibraryChipType.DOWNLOADED_PLAYLIST, afterOnlineTab)
        assertFalse(afterOnlineFlag)

        // Device audio stays accessible when going offline
        val (deviceTab, deviceAutoFlag) =
            resolveLibraryTabOnConnectivityChange(
                currentTab = LibraryChipType.DEVICE_AUDIO,
                isOffline = true,
                autoSwitchedToDownloadsOffline = false,
            )
        assertEquals(LibraryChipType.DEVICE_AUDIO, deviceTab)
        assertFalse(deviceAutoFlag)
    }

    @Test
    fun mergeDownloadedAndCachedSongsIncludesCachedAndDeduplicatesBeforeAlbumFiltering() {
        val downloadedLoose = song(videoId = "s_dl_loose", albumId = null)
        val cachedLoose = song(videoId = "s_cached_loose", albumId = null)
        val duplicateInCache = song(videoId = "s_dl_loose", albumId = null)
        val cachedAlbumTrack = song(videoId = "s_album_track", albumId = "MPREb_downloaded")

        val downloadedAlbum =
            album(
                browseId = "MPREb_downloaded",
                audioPlaylistId = "OLAK_downloaded",
                tracks = listOf("s_album_track"),
                downloadState = DownloadState.STATE_DOWNLOADED,
            )

        val merged =
            mergeDownloadedAndCachedSongs(
                downloadedSongs = listOf(downloadedLoose),
                cachedSongs = listOf(duplicateInCache, cachedLoose, cachedAlbumTrack),
            )
        assertEquals(
            listOf("s_dl_loose", "s_cached_loose", "s_album_track"),
            merged.map { it.videoId },
        )

        val standalone =
            filterStandaloneDownloadedSongs(
                downloadedSongs = merged,
                downloadedAlbums = listOf(downloadedAlbum),
            )
        assertEquals(
            listOf("s_dl_loose", "s_cached_loose"),
            standalone.map { it.videoId },
        )
    }

    private fun song(
        videoId: String,
        albumId: String?,
    ): SongEntity =
        SongEntity(
            videoId = videoId,
            albumId = albumId,
            albumName = "",
            artistName = listOf("Artist"),
            duration = "3:00",
            durationSeconds = 180,
            isAvailable = true,
            isExplicit = false,
            likeStatus = "",
            title = videoId,
            videoType = "SONG",
            category = "Music",
            resultType = "Song",
        )

    private fun album(
        browseId: String,
        audioPlaylistId: String,
        tracks: List<String>,
        downloadState: Int,
    ): AlbumEntity =
        AlbumEntity(
            browseId = browseId,
            audioPlaylistId = audioPlaylistId,
            description = "",
            duration = null,
            durationSeconds = 0,
            thumbnails = null,
            title = browseId,
            trackCount = tracks.size,
            tracks = tracks,
            type = "Album",
            year = null,
            downloadState = downloadState,
        )
}
