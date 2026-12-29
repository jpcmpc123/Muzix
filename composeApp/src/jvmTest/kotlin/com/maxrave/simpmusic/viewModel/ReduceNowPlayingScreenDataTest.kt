package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.entities.SongEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class ReduceNowPlayingScreenDataTest {
    private fun songEntity(id: String) =
        SongEntity(
            videoId = id,
            artistName = listOf("Artist"),
            duration = "3:00",
            durationSeconds = 180,
            isAvailable = true,
            isExplicit = false,
            likeStatus = "INDIFFERENT",
            thumbnails = "https://img/$id.jpg",
            title = "Title $id",
            videoType = "MUSIC_VIDEO_TYPE_ATV",
            category = null,
            resultType = null,
        )

    @Test
    fun sameTrackPreservesCanvasDataAvoidingDoubleMediaPlayerInit() {
        val canvas =
            NowPlayingScreenData.CanvasData(
                isVideo = true,
                url = "https://canvaz.scdn.co/upload/video/trackA.mp4",
                thumbUrl = "https://img/thumbA.jpg",
            )
        val prev =
            NowPlayingScreenData(
                trackId = "trackA",
                playlistName = "Queue",
                nowPlayingTitle = "Title trackA",
                artistName = "Artist",
                isVideo = false,
                thumbnailURL = "https://img/trackA.jpg",
                canvasData = canvas,
            )

        val updated =
            reduceNowPlayingScreenData(
                prev = prev,
                trackId = "trackA",
                songEntity = songEntity("trackA"),
                queueTrack = null,
                mediaTitle = "Title trackA",
                mediaArtist = "Artist",
                resolvedThumbnail = "https://img/trackA.jpg",
                isVideo = false,
                playlistName = "Queue",
                isRadioQueue = false,
            )

        assertEquals("trackA", updated.trackId)
        assertSame(canvas, updated.canvasData)
    }

    @Test
    fun differentTrackClearsCanvasData() {
        val canvas =
            NowPlayingScreenData.CanvasData(
                isVideo = true,
                url = "https://canvaz.scdn.co/upload/video/trackA.mp4",
                thumbUrl = null,
            )
        val prev =
            NowPlayingScreenData(
                trackId = "trackA",
                playlistName = "Queue",
                nowPlayingTitle = "Title trackA",
                artistName = "Artist",
                isVideo = false,
                thumbnailURL = "https://img/trackA.jpg",
                canvasData = canvas,
            )

        val next =
            reduceNowPlayingScreenData(
                prev = prev,
                trackId = "trackB",
                songEntity = songEntity("trackB"),
                queueTrack = null,
                mediaTitle = "Title trackB",
                mediaArtist = "Artist",
                resolvedThumbnail = "https://img/trackB.jpg",
                isVideo = false,
                playlistName = "Queue",
                isRadioQueue = false,
            )

        assertEquals("trackB", next.trackId)
        assertNull(next.canvasData)
    }
}
