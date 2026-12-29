package com.maxrave.simpmusic.ui.screen.player.content.applemusic

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tiny bounded in-memory LRU cache used so `AppleMusicAnimatedArtworkPage`, `AppleMusicMainView`,
 * `AnimatedArtworkFrame`, and adjacent `HorizontalPager` pages can initialize synchronously on
 * Frame 1 without flashing the square static cover or skipping back to a small cover during swipes.
 */
internal class BoundedLruCache<K, V>(
    private val maxEntries: Int,
) {
    private val map = LinkedHashMap<K, V>(maxEntries + 1)

    fun get(key: K): V? {
        val value = map.remove(key) ?: return null
        map[key] = value
        return value
    }

    fun put(
        key: K,
        value: V,
    ) {
        map.remove(key)
        map[key] = value
        while (map.size > maxEntries) {
            val oldest = map.entries.firstOrNull()?.key ?: break
            map.remove(oldest)
        }
    }

    fun clear() {
        map.clear()
    }

    val size: Int
        get() = map.size
}

internal data class AnimatedArtworkVisualSnapshot(
    val aspect: Float,
    val still: ImageBitmap,
    val mesh: AppleMusicMesh?,
)

internal object AnimatedArtworkVisualCache {
    private const val MAX_VISUAL_ENTRIES = 12
    private const val MAX_MESH_ENTRIES = 16
    private const val MAX_TRACK_URL_ENTRIES = 32

    private val visuals = BoundedLruCache<String, AnimatedArtworkVisualSnapshot>(MAX_VISUAL_ENTRIES)
    private val meshes = BoundedLruCache<Int, AppleMusicMesh>(MAX_MESH_ENTRIES)
    private val trackCanvasUrls = BoundedLruCache<String, String>(MAX_TRACK_URL_ENTRIES)
    private val spotifyCanvasStills = BoundedLruCache<String, ImageBitmap>(MAX_VISUAL_ENTRIES)
    private val trackFullscreenCanvasUrls = BoundedLruCache<String, String>(MAX_TRACK_URL_ENTRIES)
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun getVisual(canvasUrl: String?): AnimatedArtworkVisualSnapshot? {
        val key = canvasUrl?.takeIf { it.isNotBlank() } ?: return null
        return synchronized(this) { visuals.get(key) }
    }

    fun putTrackCanvasUrl(
        trackId: String?,
        canvasUrl: String?,
    ) {
        val id = trackId?.takeIf { it.isNotBlank() } ?: return
        val url = canvasUrl?.takeIf { it.isNotBlank() } ?: return
        val changed =
            synchronized(this) {
                val previous = trackCanvasUrls.get(id)
                trackCanvasUrls.put(id, url)
                previous != url
            }
        if (changed) _revision.value = _revision.value + 1
    }

    fun getCanvasUrlForTrack(trackId: String?): String? {
        val id = trackId?.takeIf { it.isNotBlank() } ?: return null
        return synchronized(this) { trackCanvasUrls.get(id) }
    }

    fun getVisualForTrack(trackId: String?): AnimatedArtworkVisualSnapshot? {
        val id = trackId?.takeIf { it.isNotBlank() } ?: return null
        return synchronized(this) {
            val url = trackCanvasUrls.get(id) ?: return@synchronized null
            visuals.get(url)
        }
    }

    fun putTrackFullscreenCanvasUrl(
        trackId: String?,
        canvasUrl: String?,
    ) {
        val id = trackId?.takeIf { it.isNotBlank() } ?: return
        val url = canvasUrl?.takeIf { it.isNotBlank() } ?: return
        val changed =
            synchronized(this) {
                val previous = trackFullscreenCanvasUrls.get(id)
                trackFullscreenCanvasUrls.put(id, url)
                previous != url
            }
        if (changed) _revision.value = _revision.value + 1
    }

    fun hasFullscreenCanvasForTrack(trackId: String?): Boolean {
        val id = trackId?.takeIf { it.isNotBlank() } ?: return false
        return synchronized(this) { trackFullscreenCanvasUrls.get(id) != null }
    }

    fun getSpotifyCanvasStill(canvasUrl: String?): ImageBitmap? {
        val key = canvasUrl?.takeIf { it.isNotBlank() } ?: return null
        return synchronized(this) { spotifyCanvasStills.get(key) }
    }

    fun getSpotifyCanvasStillForTrack(trackId: String?): ImageBitmap? {
        val id = trackId?.takeIf { it.isNotBlank() } ?: return null
        return synchronized(this) {
            val url = trackFullscreenCanvasUrls.get(id) ?: return@synchronized null
            spotifyCanvasStills.get(url)
        }
    }

    fun putSpotifyCanvasStill(
        canvasUrl: String,
        still: ImageBitmap,
    ) {
        if (canvasUrl.isBlank()) return
        synchronized(this) {
            spotifyCanvasStills.put(canvasUrl, still)
        }
        _revision.value = _revision.value + 1
    }

    fun putVisual(
        canvasUrl: String,
        aspect: Float,
        still: ImageBitmap,
        mesh: AppleMusicMesh? = null,
    ) {
        if (canvasUrl.isBlank() || aspect <= 0f || !aspect.isFinite()) return
        synchronized(this) {
            val existingMesh = mesh ?: visuals.get(canvasUrl)?.mesh ?: meshes.get(canvasUrl.hashCode())
            visuals.put(canvasUrl, AnimatedArtworkVisualSnapshot(aspect = aspect, still = still, mesh = existingMesh))
            if (existingMesh != null) {
                meshes.put(canvasUrl.hashCode(), existingMesh)
            }
        }
        _revision.value = _revision.value + 1
    }

    fun getMesh(seed: Int): AppleMusicMesh? = synchronized(this) { meshes.get(seed) }

    fun putMesh(
        seed: Int,
        mesh: AppleMusicMesh,
    ) {
        synchronized(this) {
            meshes.put(seed, mesh)
        }
    }
}
