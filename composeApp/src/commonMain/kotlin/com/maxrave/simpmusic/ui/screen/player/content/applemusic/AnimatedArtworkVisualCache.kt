package com.maxrave.simpmusic.ui.screen.player.content.applemusic

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Tiny bounded in-memory LRU cache used so `AppleMusicAnimatedArtworkPage`, `AppleMusicMainView`,
 * and `AnimatedArtworkFrame` can initialize synchronously on Frame 1 when `NowPlayingScreen`
 * opens or reopens on the same track — eliminating any flash of the square static cover and
 * skipping the 420 ms fade-in.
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
    private const val MAX_VISUAL_ENTRIES = 6
    private const val MAX_MESH_ENTRIES = 8

    private val visuals = BoundedLruCache<String, AnimatedArtworkVisualSnapshot>(MAX_VISUAL_ENTRIES)
    private val meshes = BoundedLruCache<Int, AppleMusicMesh>(MAX_MESH_ENTRIES)

    fun getVisual(canvasUrl: String?): AnimatedArtworkVisualSnapshot? {
        val key = canvasUrl?.takeIf { it.isNotBlank() } ?: return null
        return visuals.get(key)
    }

    fun putVisual(
        canvasUrl: String,
        aspect: Float,
        still: ImageBitmap,
        mesh: AppleMusicMesh? = null,
    ) {
        if (canvasUrl.isBlank() || aspect <= 0f || !aspect.isFinite()) return
        val existingMesh = mesh ?: visuals.get(canvasUrl)?.mesh ?: meshes.get(canvasUrl.hashCode())
        visuals.put(canvasUrl, AnimatedArtworkVisualSnapshot(aspect = aspect, still = still, mesh = existingMesh))
        if (existingMesh != null) {
            meshes.put(canvasUrl.hashCode(), existingMesh)
        }
    }

    fun getMesh(seed: Int): AppleMusicMesh? = meshes.get(seed)

    fun putMesh(
        seed: Int,
        mesh: AppleMusicMesh,
    ) {
        meshes.put(seed, mesh)
    }
}
