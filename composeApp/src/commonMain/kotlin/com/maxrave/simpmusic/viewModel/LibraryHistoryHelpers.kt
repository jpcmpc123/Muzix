package com.maxrave.simpmusic.viewModel

import com.maxrave.common.LibraryChipType
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.ArtistEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.PodcastsEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.model.searchResult.songs.Thumbnail
import com.maxrave.domain.data.type.RecentlyType
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal const val YOUTUBE_LIKED_MUSIC_THUMBNAIL_URL =
    "https://www.gstatic.com/youtube/media/ytm/images/pbg/liked-songs-delhi-1200.png"

private val LIBRARY_CACHE_JSON =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

@Serializable
internal data class CachedYouTubePlaylistEntry(
    val browseId: String,
    val title: String,
    val author: String = "",
    val itemCount: String = "",
    val thumbnailUrl: String = "",
    val category: String = "",
    val resultType: String = "",
)

@Serializable
internal data class CachedYouTubePlaylistsSnapshot(
    val accountHash: Int,
    val items: List<CachedYouTubePlaylistEntry> = emptyList(),
)

internal fun computeLibraryPlaylistsCacheHash(
    cookie: String,
    pageId: String = "",
    authUser: Int = 0,
    language: String = "",
): Int = "$cookie|$pageId|$authUser|$language".hashCode()

internal fun encodeYouTubePlaylistsCache(
    accountHash: Int,
    playlists: List<PlaylistsResult>,
): String {
    val entries =
        playlists.map { item ->
            CachedYouTubePlaylistEntry(
                browseId = item.browseId,
                title = item.title,
                author = item.author,
                itemCount = item.itemCount,
                thumbnailUrl = item.thumbnails.lastOrNull()?.url ?: "",
                category = item.category,
                resultType = item.resultType,
            )
        }
    return LIBRARY_CACHE_JSON.encodeToString(
        CachedYouTubePlaylistsSnapshot.serializer(),
        CachedYouTubePlaylistsSnapshot(accountHash = accountHash, items = entries),
    )
}

internal fun decodeYouTubePlaylistsCache(
    raw: String?,
    expectedAccountHash: Int,
): List<PlaylistsResult>? {
    if (raw.isNullOrBlank()) return null
    val snapshot =
        runCatching {
            LIBRARY_CACHE_JSON.decodeFromString(CachedYouTubePlaylistsSnapshot.serializer(), raw)
        }.getOrNull() ?: return null
    if (snapshot.accountHash != expectedAccountHash) return null
    return snapshot.items.map { entry ->
        PlaylistsResult(
            author = entry.author,
            browseId = entry.browseId,
            category = entry.category,
            itemCount = entry.itemCount,
            resultType = entry.resultType,
            thumbnails =
                if (entry.thumbnailUrl.isNotBlank()) {
                    listOf(Thumbnail(height = 240, url = entry.thumbnailUrl, width = 240))
                } else {
                    emptyList()
                },
            title = entry.title,
        )
    }
}

enum class HistoryDateBucket {
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    THIS_MONTH,
    OLDER,
}

data class HistorySection(
    val bucket: HistoryDateBucket,
    val items: List<RecentlyType>,
)

internal fun deduplicateYouTubePlaylistsWithoutLiked(playlists: List<PlaylistsResult>): List<PlaylistsResult> =
    playlists
        .filterNot { item ->
            item.browseId == "LM" || item.browseId == "VLLM"
        }.distinctBy { it.browseId }

internal fun RecentlyType.inLibraryDateOrNull(): LocalDate? =
    when (this) {
        is SongEntity -> inLibrary.date
        is ArtistEntity -> inLibrary.date
        is AlbumEntity -> inLibrary.date
        is PlaylistEntity -> inLibrary.date
        is PodcastsEntity -> inLibrary.date
        else -> null
    }

internal fun classifyHistoryBucket(
    itemDate: LocalDate?,
    today: LocalDate,
): HistoryDateBucket {
    if (itemDate == null) return HistoryDateBucket.OLDER
    val yesterday = today.minus(DatePeriod(days = 1))
    val weekStart = today.minus(DatePeriod(days = 6))
    return when {
        itemDate >= today -> HistoryDateBucket.TODAY
        itemDate == yesterday -> HistoryDateBucket.YESTERDAY
        itemDate >= weekStart -> HistoryDateBucket.THIS_WEEK
        itemDate.year == today.year && itemDate.month == today.month -> HistoryDateBucket.THIS_MONTH
        else -> HistoryDateBucket.OLDER
    }
}

internal fun groupRecentlyAddedByDate(
    items: List<RecentlyType>,
    today: LocalDate,
): List<HistorySection> {
    if (items.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<HistoryDateBucket, MutableList<RecentlyType>>(HistoryDateBucket.entries.size)
    for (item in items) {
        val bucket = classifyHistoryBucket(item.inLibraryDateOrNull(), today)
        grouped.getOrPut(bucket) { ArrayList() }.add(item)
    }
    return HistoryDateBucket.entries.mapNotNull { bucket ->
        val entries = grouped[bucket]
        if (entries.isNullOrEmpty()) null else HistorySection(bucket, entries)
    }
}

/** How Your library draws the YouTube playlists: one row each, or two covers per row. */
enum class LibraryLayoutMode(
    val storedValue: String,
) {
    LIST("list"),
    GRID("grid"),
    ;

    fun toggled(): LibraryLayoutMode = if (this == LIST) GRID else LIST
}

/** The saved layout, falling back to the list for anything missing, unknown or corrupt. */
internal fun parseLibraryLayoutMode(raw: String?): LibraryLayoutMode = LibraryLayoutMode.entries.firstOrNull { it.storedValue == raw } ?: LibraryLayoutMode.LIST

internal fun prependCreatedYouTubePlaylist(
    existing: List<PlaylistsResult>,
    created: PlaylistsResult,
): List<PlaylistsResult> {
    val cleanNewId = created.browseId.removePrefix("VL")
    return listOf(created) + existing.filterNot { it.browseId.removePrefix("VL") == cleanNewId }
}

enum class LibrarySortOrder(
    val storedValue: String,
) {
    RECENT_ACTIVITY("RECENT_ACTIVITY"),
    TITLE_ASC("TITLE_ASC"),
    TITLE_DESC("TITLE_DESC"),
}

internal fun parseLibrarySortOrder(raw: String?): LibrarySortOrder =
    LibrarySortOrder.entries.firstOrNull { it.storedValue == raw } ?: LibrarySortOrder.RECENT_ACTIVITY

internal fun sortYouTubePlaylists(
    playlists: List<PlaylistsResult>,
    order: LibrarySortOrder,
): List<PlaylistsResult> =
    when (order) {
        LibrarySortOrder.RECENT_ACTIVITY -> playlists
        LibrarySortOrder.TITLE_ASC -> playlists.sortedBy { it.title.lowercase() }
        LibrarySortOrder.TITLE_DESC -> playlists.sortedByDescending { it.title.lowercase() }
    }

/**
 * Orders and filters the library chips to match YouTube Music:
 * - In the default state ([LibraryChipType.YOUR_LIBRARY] online, or
 *   [LibraryChipType.DOWNLOADED_PLAYLIST] offline), all visible chips stay on screen.
 * - As soon as the user picks any other filter, every other chip disappears and only `[activeFilter]`
 *   remains so it can slide smoothly right beside the `[✕]` clear button.
 */
internal fun orderLibraryFilterChips(
    chips: List<LibraryChipType>,
    activeFilter: LibraryChipType,
    isOffline: Boolean = false,
): List<LibraryChipType> {
    val defaultFilter =
        if (isOffline) {
            LibraryChipType.DOWNLOADED_PLAYLIST
        } else {
            LibraryChipType.YOUR_LIBRARY
        }
    if (activeFilter == defaultFilter || activeFilter !in chips) {
        return chips
    }
    return listOf(activeFilter)
}

/**
 * Merges explicitly downloaded songs with fully cached songs, deduplicating by `videoId` while
 * keeping explicitly downloaded entries first.
 */
internal fun mergeDownloadedAndCachedSongs(
    downloadedSongs: List<SongEntity>,
    cachedSongs: List<SongEntity>,
): List<SongEntity> {
    if (cachedSongs.isEmpty()) return downloadedSongs
    if (downloadedSongs.isEmpty()) return cachedSongs.distinctBy { it.videoId }
    val seen = HashSet<String>(downloadedSongs.size + cachedSongs.size)
    val merged = ArrayList<SongEntity>(downloadedSongs.size + cachedSongs.size)
    for (song in downloadedSongs) {
        if (seen.add(song.videoId)) {
            merged.add(song)
        }
    }
    for (song in cachedSongs) {
        if (seen.add(song.videoId)) {
            merged.add(song)
        }
    }
    return merged
}

/**
 * Returns only standalone downloaded/cached songs, excluding tracks that belong to downloaded albums.
 */
internal fun filterStandaloneDownloadedSongs(
    downloadedSongs: List<SongEntity>,
    downloadedAlbums: List<AlbumEntity>,
): List<SongEntity> {
    val activeAlbums = downloadedAlbums.filter { it.downloadState == DownloadState.STATE_DOWNLOADED }
    if (activeAlbums.isEmpty()) return downloadedSongs
    val albumTrackIds =
        activeAlbums
            .flatMap { it.tracks.orEmpty() }
            .filter { it.isNotBlank() }
            .toHashSet()
    val albumIds =
        activeAlbums
            .flatMap { listOf(it.browseId, it.audioPlaylistId) }
            .filter { it.isNotBlank() }
            .toHashSet()
    return downloadedSongs.filter { song ->
        song.videoId !in albumTrackIds &&
            (song.albumId.isNullOrBlank() || song.albumId !in albumIds)
    }
}

/**
 * Resolves the Library chip when device connectivity changes:
 * - Going offline switches to [LibraryChipType.DOWNLOADED_PLAYLIST] ("Downloads") as default
 *   (unless the user is already viewing [LibraryChipType.DEVICE_AUDIO]), and marks
 *   `autoSwitchedToDownloadsOffline = true`.
 * - Coming back online returns automatically to [LibraryChipType.YOUR_LIBRARY] only if the app
 *   had previously auto-switched to Downloads because of losing internet.
 */
internal fun resolveLibraryTabOnConnectivityChange(
    currentTab: LibraryChipType,
    isOffline: Boolean,
    autoSwitchedToDownloadsOffline: Boolean,
): Pair<LibraryChipType, Boolean> =
    if (isOffline) {
        when (currentTab) {
            LibraryChipType.DEVICE_AUDIO -> LibraryChipType.DEVICE_AUDIO to false
            LibraryChipType.DOWNLOADED_PLAYLIST ->
                LibraryChipType.DOWNLOADED_PLAYLIST to autoSwitchedToDownloadsOffline
            else -> LibraryChipType.DOWNLOADED_PLAYLIST to true
        }
    } else {
        if (autoSwitchedToDownloadsOffline && currentTab == LibraryChipType.DOWNLOADED_PLAYLIST) {
            LibraryChipType.YOUR_LIBRARY to false
        } else {
            currentTab to false
        }
    }
