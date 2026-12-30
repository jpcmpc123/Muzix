package com.maxrave.simpmusic.viewModel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for whether the app UI is in foreground (`ON_START`..`ON_STOP`).
 *
 * On Android, updated exclusively by `MainActivity.onStart()` / `MainActivity.onStop()` (ignoring
 * configuration changes such as rotation) so opening/closing `NowPlayingScreen` never triggers
 * false background transitions. Defaults to `true` on Desktop/JVM and in unit tests.
 */
object AppForegroundState {
    private val _isForeground = MutableStateFlow(true)
    val isForeground: StateFlow<Boolean> = _isForeground.asStateFlow()

    fun setForeground(foreground: Boolean) {
        _isForeground.value = foreground
    }
}

/**
 * Pure policy deciding when non-audio visual/metadata network fetches (`getLikeStatus`,
 * `getSongInfo`, `getCanvas`, artwork pre-cache, and online lyrics lookup) may wake the radio.
 *
 * When the screen is off / app is in `ON_STOP`, only local Room cache reads are permitted; network
 * enrichment is deferred until the user returns to foreground (`ON_START`), avoiding 4G LTE
 * modem tail-energy bursts during background track changes.
 */
object BackgroundMetadataPolicy {
    fun shouldFetchNetworkMetadata(isAppForeground: Boolean): Boolean = isAppForeground

    fun shouldFetchLyricsFromNetwork(
        isAppForeground: Boolean,
        forceRefresh: Boolean,
    ): Boolean = isAppForeground || forceRefresh
}

/**
 * Tracks a single deferred track ID whose visual/metadata network enrichment was postponed while
 * the app was in background, so returning to `ON_START` flushes it at most once if still active.
 */
class DeferredForegroundEnrichment {
    private var pendingTrackId: String? = null

    fun defer(trackId: String?) {
        if (trackId.isNullOrBlank()) return
        pendingTrackId = trackId
    }

    fun consumeIfMatches(activeTrackId: String?): String? {
        val pending = pendingTrackId ?: return null
        if (activeTrackId.isNullOrBlank() || pending != activeTrackId) {
            pendingTrackId = null
            return null
        }
        pendingTrackId = null
        return pending
    }

    fun clear() {
        pendingTrackId = null
    }

    fun peek(): String? = pendingTrackId
}
