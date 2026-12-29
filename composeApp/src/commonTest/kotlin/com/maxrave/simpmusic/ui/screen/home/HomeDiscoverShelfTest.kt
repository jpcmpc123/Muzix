package com.maxrave.simpmusic.ui.screen.home

import com.maxrave.domain.data.model.home.Content
import com.maxrave.domain.data.model.home.HomeItem
import com.maxrave.domain.data.model.searchResult.songs.Thumbnail
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeDiscoverShelfTest {
    private fun squareSong(videoId: String) =
        Content(
            album = null,
            artists = emptyList(),
            description = null,
            isExplicit = false,
            playlistId = null,
            browseId = null,
            thumbnails = listOf(Thumbnail(height = 544, url = "https://lh3.googleusercontent.com/s_$videoId", width = 544)),
            title = "Song $videoId",
            videoId = videoId,
            views = null,
        )

    private fun wideVideo(videoId: String) =
        Content(
            album = null,
            artists = emptyList(),
            description = null,
            isExplicit = false,
            playlistId = null,
            browseId = null,
            thumbnails = listOf(Thumbnail(height = 180, url = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg", width = 320)),
            title = "Video $videoId",
            videoId = videoId,
            views = "1.2M views",
        )

    private fun albumOrPlaylist(id: String) =
        Content(
            album = null,
            artists = emptyList(),
            description = "Playlist",
            isExplicit = false,
            playlistId = id,
            browseId = id,
            thumbnails = listOf(Thumbnail(height = 544, url = "https://lh3.googleusercontent.com/p_$id", width = 544)),
            title = "Collection $id",
            videoId = null,
            views = null,
        )

    @Test
    fun matchesNativeDailyDiscoverEvenWithMixedWideVideosOrMoreEndpoint() {
        val ptPureDaily =
            HomeItem(
                contents = List(6) { squareSong("s$it") },
                title = "Suas descobertas diárias",
                itemsPerColumn = null,
                moreEndpoint = null,
            )
        assertTrue(ptPureDaily.isDiscoverCarouselShelf())

        val ptMixedWithVideoAndMore =
            HomeItem(
                contents =
                    listOf(
                        squareSong("s1"),
                        squareSong("s2"),
                        wideVideo("v1"),
                        wideVideo("v2"),
                    ),
                title = "Suas descobertas diárias",
                moreEndpoint = HomeItem.MoreEndpoint(browseId = "FEmusic_discover"),
            )
        assertTrue(ptMixedWithVideoAndMore.isDiscoverCarouselShelf())

        val enMixed =
            HomeItem(
                contents = listOf(squareSong("s1"), wideVideo("v1")),
                title = "Your daily discover",
                itemsPerColumn = 1,
            )
        assertTrue(enMixed.isDiscoverCarouselShelf())

        val onlyWideVideosDaily =
            HomeItem(
                contents = listOf(wideVideo("v1"), wideVideo("v2")),
                title = "Your daily discover",
            )
        assertFalse(onlyWideVideosDaily.isDiscoverCarouselShelf())
    }

    @Test
    fun rejectsNonDailyDiscoverShelvesIncludingLivePerformancesAndGenericSongShelves() {
        val livePerformancesPt =
            HomeItem(
                contents = List(6) { squareSong("live$it") },
                title = "Apresentações ao vivo",
                itemsPerColumn = null,
                moreEndpoint = null,
            )
        assertFalse(livePerformancesPt.isDiscoverCarouselShelf())

        val livePerformancesEn =
            HomeItem(
                contents = List(6) { squareSong("liveEn$it") },
                title = "Live performances",
                itemsPerColumn = null,
                moreEndpoint = null,
            )
        assertFalse(livePerformancesEn.isDiscoverCarouselShelf())

        val genericSquareSongShelf =
            HomeItem(
                contents = List(6) { squareSong("s$it") },
                title = "New music for you",
                itemsPerColumn = null,
                moreEndpoint = null,
            )
        assertFalse(genericSquareSongShelf.isDiscoverCarouselShelf())

        val curatedTracks =
            HomeItem(
                contents =
                    listOf(
                        squareSong("s1"),
                        squareSong("s2"),
                        squareSong("s3"),
                        squareSong("s4"),
                        wideVideo("v1"),
                    ),
                title = "Curated Tracks",
            )
        assertFalse(curatedTracks.isDiscoverCarouselShelf())

        val musicVideos =
            HomeItem(
                contents = List(5) { wideVideo("v$it") },
                title = "Music videos for you",
            )
        assertFalse(musicVideos.isDiscoverCarouselShelf())

        val collections =
            HomeItem(
                contents = List(5) { albumOrPlaylist("PL$it") },
                title = "Recommended playlists",
            )
        assertFalse(collections.isDiscoverCarouselShelf())

        val quickPicksGrid =
            HomeItem(
                contents = List(8) { squareSong("q$it") },
                title = "Quick picks",
                itemsPerColumn = 4,
            )
        assertFalse(quickPicksGrid.isDiscoverCarouselShelf())

        val listenAgainWithMore =
            HomeItem(
                contents = List(8) { squareSong("l$it") },
                title = "Listen again",
                moreEndpoint = HomeItem.MoreEndpoint(browseId = "FEmusic_history"),
            )
        assertFalse(listenAgainWithMore.isDiscoverCarouselShelf())
    }
}
