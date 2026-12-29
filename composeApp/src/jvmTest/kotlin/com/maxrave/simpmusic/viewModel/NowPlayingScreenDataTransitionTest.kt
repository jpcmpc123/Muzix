package com.maxrave.simpmusic.viewModel

import androidx.compose.ui.graphics.ImageBitmap
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.searchResult.songs.Artist
import com.maxrave.domain.data.model.searchResult.songs.Thumbnail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class NowPlayingScreenDataTransitionTest {
    private fun songEntity(
        id: String,
        title: String,
        artist: String,
        thumb: String,
    ) = SongEntity(
        videoId = id,
        artistName = listOf(artist),
        duration = "3:00",
        durationSeconds = 180,
        isAvailable = true,
        isExplicit = false,
        likeStatus = "INDIFFERENT",
        thumbnails = thumb,
        title = title,
        videoType = "MUSIC_VIDEO_TYPE_ATV",
        category = null,
        resultType = null,
    )

    private fun queueTrack(
        id: String,
        title: String,
        artist: String,
        thumb: String,
    ) = Track(
        album = null,
        artists = listOf(Artist(id = "a1", name = artist)),
        duration = "3:00",
        durationSeconds = 180,
        isAvailable = true,
        isExplicit = true,
        likeStatus = null,
        thumbnails = listOf(Thumbnail(height = 544, url = thumb, width = 544)),
        title = title,
        videoId = id,
        videoType = null,
        category = null,
        feedbackTokens = null,
        resultType = null,
    )

    @Test
    fun transitionWithNullSongEntityClearsPreviousBitmapAndUpdatesMetadata() {
        val bitmapA = ImageBitmap(1, 1)
        val prevA =
            NowPlayingScreenData(
                trackId = "trackA",
                playlistName = "Baixadas",
                nowPlayingTitle = "Song A",
                artistName = "Artist A",
                isVideo = false,
                thumbnailURL = "https://img/a.jpg",
                bitmap = bitmapA,
            )

        val nextB =
            reduceNowPlayingScreenData(
                prev = prevA,
                trackId = "trackB",
                songEntity = null,
                queueTrack = queueTrack("trackB", "Song B", "Artist B", "https://img/b.jpg"),
                mediaTitle = "Song B Media",
                mediaArtist = "Artist B Media",
                resolvedThumbnail = "https://img/b.jpg",
                isVideo = false,
                playlistName = "Baixadas",
                isRadioQueue = false,
            )

        assertEquals("trackB", nextB.trackId)
        assertEquals("Song B", nextB.nowPlayingTitle)
        assertEquals("Artist B", nextB.artistName)
        assertEquals("https://img/b.jpg", nextB.thumbnailURL)
        assertNull(nextB.bitmap)
    }

    @Test
    fun songEntityArrivalPreservesDecodedBitmapForSameTrackAndThumbnail() {
        val bitmapB = ImageBitmap(1, 1)
        val loadedB =
            NowPlayingScreenData(
                trackId = "trackB",
                playlistName = "Baixadas",
                nowPlayingTitle = "Song B",
                artistName = "Artist B",
                isVideo = false,
                thumbnailURL = "https://img/b.jpg",
                bitmap = bitmapB,
            )

        val updatedB =
            reduceNowPlayingScreenData(
                prev = loadedB,
                trackId = "trackB",
                songEntity = songEntity("trackB", "Song B", "Artist B", "https://img/b.jpg"),
                queueTrack = null,
                mediaTitle = null,
                mediaArtist = null,
                resolvedThumbnail = "https://img/b.jpg",
                isVideo = false,
                playlistName = "Baixadas",
                isRadioQueue = false,
            )

        assertSame(bitmapB, updatedB.bitmap)
        assertEquals("trackB", updatedB.trackId)
    }

    @Test
    fun applyArtworkBitmapIfMatchingRejectsStaleTrackAndUrlAndAcceptsCurrent() {
        val bitmapA = ImageBitmap(1, 1)
        val bitmapB = ImageBitmap(1, 1)
        val currentB =
            NowPlayingScreenData(
                trackId = "trackB",
                playlistName = "Baixadas",
                nowPlayingTitle = "Song B",
                artistName = "Artist B",
                isVideo = false,
                thumbnailURL = "https://img/b.jpg",
                bitmap = null,
            )

        val afterStaleTrack =
            applyArtworkBitmapIfMatching(
                current = currentB,
                bitmap = bitmapA,
                expectedTrackId = "trackA",
                expectedThumbnailUrl = "https://img/b.jpg",
            )
        assertNull(afterStaleTrack.bitmap)

        val afterStaleUrl =
            applyArtworkBitmapIfMatching(
                current = currentB,
                bitmap = bitmapA,
                expectedTrackId = "trackB",
                expectedThumbnailUrl = "https://img/a.jpg",
            )
        assertNull(afterStaleUrl.bitmap)

        val afterValid =
            applyArtworkBitmapIfMatching(
                current = currentB,
                bitmap = bitmapB,
                expectedTrackId = "trackB",
                expectedThumbnailUrl = "https://img/b.jpg",
            )
        assertSame(bitmapB, afterValid.bitmap)
    }

    @Test
    fun transitionSeedsCachedCanvasDataSynchronouslyWhenAllowedByPreferences() {
        val prevA =
            NowPlayingScreenData(
                trackId = "trackA",
                playlistName = "Mix",
                nowPlayingTitle = "Song A",
                artistName = "Artist A",
                isVideo = false,
                thumbnailURL = "https://img/a.jpg",
            )
        val songWithAnimatedArtwork =
            songEntity("trackB", "Song B", "Artist B", "https://img/b.jpg").copy(
                canvasUrl = "https://mvod.itunes.apple.com/trackB/prog.m3u8",
                canvasThumbUrl = "https://is1-ssl.mzstatic.com/trackB/still.jpg",
            )

        val enabled =
            reduceNowPlayingScreenData(
                prev = prevA,
                trackId = "trackB",
                songEntity = songWithAnimatedArtwork,
                queueTrack = null,
                mediaTitle = null,
                mediaArtist = null,
                resolvedThumbnail = "https://img/b.jpg",
                isVideo = false,
                playlistName = "Mix",
                isRadioQueue = false,
                amAnimatedArtworkEnabled = true,
                spotifyCanvasEnabled = false,
            )
        assertEquals("https://mvod.itunes.apple.com/trackB/prog.m3u8", enabled.canvasData?.url)
        assertEquals("https://is1-ssl.mzstatic.com/trackB/still.jpg", enabled.canvasData?.thumbUrl)
        assertEquals(true, enabled.canvasData?.isVideo)

        val disabled =
            reduceNowPlayingScreenData(
                prev = prevA,
                trackId = "trackB",
                songEntity = songWithAnimatedArtwork,
                queueTrack = null,
                mediaTitle = null,
                mediaArtist = null,
                resolvedThumbnail = "https://img/b.jpg",
                isVideo = false,
                playlistName = "Mix",
                isRadioQueue = false,
                amAnimatedArtworkEnabled = false,
                spotifyCanvasEnabled = false,
            )
        assertNull(disabled.canvasData)
    }
}
