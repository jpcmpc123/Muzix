package com.maxrave.simpmusic.ui.screen.player.content.applemusic

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class AnimatedArtworkVisualCacheTest {
    @Test
    fun boundedLruCacheEvictsOldestAndPromotesRecentHits() {
        val cache = BoundedLruCache<String, Int>(maxEntries = 3)
        cache.put("a", 1)
        cache.put("b", 2)
        cache.put("c", 3)

        // Touch "a" so "b" becomes the oldest entry.
        assertEquals(1, cache.get("a"))
        cache.put("d", 4)

        assertNull(cache.get("b"))
        assertEquals(1, cache.get("a"))
        assertEquals(3, cache.get("c"))
        assertEquals(4, cache.get("d"))
        assertEquals(3, cache.size)
    }

    @Test
    fun visualCachePreservesMeshAcrossStillUpdatesAndIgnoresInvalidAspect() {
        val url = "https://mvod.itunes.apple.com/test/768/prog.m3u8"
        val bmp = ImageBitmap(4, 4)
        val mesh = AppleMusicMesh(image = bmp, topLuminance = 0.5f, topEdge = bmp)

        AnimatedArtworkVisualCache.putVisual(url, aspect = 0.75f, still = bmp, mesh = mesh)
        val first = AnimatedArtworkVisualCache.getVisual(url)
        assertEquals(0.75f, first?.aspect)
        assertSame(bmp, first?.still)
        assertSame(mesh, first?.mesh)

        // Updating still without mesh preserves previously cached mesh.
        val bmp2 = ImageBitmap(4, 4)
        AnimatedArtworkVisualCache.putVisual(url, aspect = 1.0f, still = bmp2, mesh = null)
        val second = AnimatedArtworkVisualCache.getVisual(url)
        assertEquals(1.0f, second?.aspect)
        assertSame(bmp2, second?.still)
        assertSame(mesh, second?.mesh)

        // Invalid aspect is ignored.
        AnimatedArtworkVisualCache.putVisual("https://mvod.itunes.apple.com/bad.m3u8", aspect = 0f, still = bmp)
        assertNull(AnimatedArtworkVisualCache.getVisual("https://mvod.itunes.apple.com/bad.m3u8"))
    }

    @Test
    fun trackIdLookupReturnsCachedVisualAndBumpsRevision() {
        val url = "https://mvod.itunes.apple.com/track-lookup/prog.m3u8"
        val bmp = ImageBitmap(4, 4)
        val revBefore = AnimatedArtworkVisualCache.revision.value

        AnimatedArtworkVisualCache.putVisual(url, aspect = 0.75f, still = bmp)
        AnimatedArtworkVisualCache.putTrackCanvasUrl("vid_neighbor_1", url)

        val visual = AnimatedArtworkVisualCache.getVisualForTrack("vid_neighbor_1")
        assertSame(bmp, visual?.still)
        assertEquals(0.75f, visual?.aspect)
        assertEquals(url, AnimatedArtworkVisualCache.getCanvasUrlForTrack("vid_neighbor_1"))
        assert(AnimatedArtworkVisualCache.revision.value > revBefore)
        assertNull(AnimatedArtworkVisualCache.getVisualForTrack("unknown_track"))
    }

    @Test
    fun spotifyCanvasStillCacheTracksFullscreenUrlAndStill() {
        val url = "https://canvaz.scdn.co/upload/artist/test_canvas.mp4"
        val bmp = ImageBitmap(4, 8)
        val revBefore = AnimatedArtworkVisualCache.revision.value

        AnimatedArtworkVisualCache.putTrackFullscreenCanvasUrl("vid_spotify_1", url)
        assert(AnimatedArtworkVisualCache.hasFullscreenCanvasForTrack("vid_spotify_1"))
        assertNull(AnimatedArtworkVisualCache.getSpotifyCanvasStillForTrack("vid_spotify_1"))

        AnimatedArtworkVisualCache.putSpotifyCanvasStill(url, bmp)
        assertSame(bmp, AnimatedArtworkVisualCache.getSpotifyCanvasStill(url))
        assertSame(bmp, AnimatedArtworkVisualCache.getSpotifyCanvasStillForTrack("vid_spotify_1"))
        assert(AnimatedArtworkVisualCache.revision.value > revBefore)
        assert(!AnimatedArtworkVisualCache.hasFullscreenCanvasForTrack("unknown_spotify"))
    }
}
