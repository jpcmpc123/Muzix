package com.maxrave.simpmusic.download

import com.maxrave.common.Config
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.mediaservice.handler.DownloadHandler
import com.maxrave.domain.repository.AlbumRepository
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.isLive
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "CollectionDownload"
private const val ENQUEUE_SETTLE_GRACE_MS = 1_500L
internal const val MAX_BATCH_DOWNLOAD_DURATION_SECONDS = 3_600

internal fun parseCollectionTrackDurationSeconds(duration: String?): Int? {
    val raw = duration?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val parts = raw.split(':')
    if (parts.size !in 2..3) return null
    var total = 0L
    for (part in parts) {
        val value = part.toLongOrNull() ?: return null
        if (value < 0L) return null
        total = total * 60L + value
    }
    return total.takeIf { it > 0L && it <= Int.MAX_VALUE }?.toInt()
}

internal fun exceedsBatchDownloadDurationLimit(
    durationSeconds: Int?,
    duration: String?,
): Boolean {
    val resolvedSeconds = durationSeconds?.takeIf { it > 0 } ?: parseCollectionTrackDurationSeconds(duration) ?: return false
    return resolvedSeconds > MAX_BATCH_DOWNLOAD_DURATION_SECONDS
}

enum class CollectionKind {
    PLAYLIST,
    ALBUM,
    LOCAL_PLAYLIST,
}

data class CollectionKey(
    val kind: CollectionKind,
    val id: String,
)

data class ActiveCollectionDownload(
    val key: CollectionKey,
    val title: String,
    val trackIds: List<String>,
    val skippedLiveCount: Int = 0,
)

data class CollectionDownloadNotice(
    val key: CollectionKey,
    val title: String,
    val downloadedCount: Int,
    val failedCount: Int,
    val succeeded: Boolean,
)

/**
 * Global coordinator for downloading Playlists, Albums, and Local Playlists.
 *
 * Lives in Koin as a singleton so navigating away from a screen never cancels download tracking,
 * tracks are persisted to Room *before* enqueueing, and collections with 1–2 unavailable/deleted
 * YouTube videos still complete cleanly instead of remaining stuck in `STATE_DOWNLOADING` forever.
 */
class CollectionDownloadCoordinator(
    private val downloadHandler: DownloadHandler,
    private val songRepository: SongRepository,
    private val playlistRepository: PlaylistRepository,
    private val albumRepository: AlbumRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val enqueueGraceMs: Long = ENQUEUE_SETTLE_GRACE_MS,
) {
    private val scope = CoroutineScope(dispatcher + SupervisorJob())
    private val stateMutex = Mutex()
    private val activeJobs = HashMap<CollectionKey, Job>()
    private val watcherJobs = HashMap<CollectionKey, Job>()

    private val _activeCollections = MutableStateFlow<Map<CollectionKey, ActiveCollectionDownload>>(emptyMap())
    val activeCollections: StateFlow<Map<CollectionKey, ActiveCollectionDownload>> = _activeCollections.asStateFlow()

    private val _collectionProgress = MutableStateFlow<Map<CollectionKey, Pair<Int, Int>>>(emptyMap())
    val collectionProgress: StateFlow<Map<CollectionKey, Pair<Int, Int>>> = _collectionProgress.asStateFlow()

    private val _completionEvents = MutableSharedFlow<CollectionDownloadNotice>(replay = 0, extraBufferCapacity = 16)
    val completionEvents: SharedFlow<CollectionDownloadNotice> = _completionEvents.asSharedFlow()

    fun isTrackFailedInSession(videoId: String): Boolean = videoId in downloadHandler.permanentFailures.value

    fun downloadPlaylist(
        playlistId: String,
        title: String,
        tracks: List<Track>,
    ): Job =
        startCollectionDownload(
            key = CollectionKey(CollectionKind.PLAYLIST, playlistId),
            title = title,
            tracks = tracks,
        )

    fun downloadAlbum(
        browseId: String,
        title: String,
        tracks: List<Track>,
    ): Job =
        startCollectionDownload(
            key = CollectionKey(CollectionKind.ALBUM, browseId),
            title = title,
            tracks = tracks,
        )

    fun downloadLocalPlaylist(
        localPlaylistId: Long,
        title: String,
        tracks: List<Track>,
    ): Job =
        startCollectionDownload(
            key = CollectionKey(CollectionKind.LOCAL_PLAYLIST, localPlaylistId.toString()),
            title = title,
            tracks = tracks,
        )

    private fun startCollectionDownload(
        key: CollectionKey,
        title: String,
        tracks: List<Track>,
    ): Job {
        activeJobs[key]?.cancel()
        watcherJobs[key]?.cancel()

        val job =
            scope.launch {
                val targetKey = resolveCollectionWithKey(key).first
                val existingActive = _activeCollections.value[targetKey]
                if (existingActive != null) {
                    val downloadsSnapshot = downloadHandler.downloads.value
                    val hasRealActive = existingActive.trackIds.any { isDownloadEntryActive(downloadsSnapshot[it]) }
                    if (hasRealActive) {
                        return@launch
                    }
                    Logger.w(TAG, "Evicting orphan active collection entry for $targetKey (no active downloads)")
                    _activeCollections.update { it - targetKey }
                    _collectionProgress.update { it - targetKey }
                    watcherJobs.remove(targetKey)?.cancel()
                }
                if (targetKey != key) {
                    activeJobs.remove(key)
                    activeJobs[targetKey]?.cancel()
                    watcherJobs[targetKey]?.cancel()
                    currentCoroutineContext()[Job]?.let { activeJobs[targetKey] = it }
                }
                val uniqueTracks =
                    tracks
                        .filter { it.videoId.isNotBlank() }
                        .distinctBy { it.videoId }
                val eligibleTracks =
                    uniqueTracks.filterNot {
                        val oversized = exceedsBatchDownloadDurationLimit(it.durationSeconds, it.duration)
                        if (oversized) {
                            Logger.i(TAG, "Skipping ${it.videoId} in batch download for $targetKey (duration exceeds 60 min limit)")
                        }
                        it.isLive || it.isUnavailable || oversized
                    }
                val upfrontSkippedCount = uniqueTracks.size - eligibleTracks.size

                if (eligibleTracks.isEmpty()) {
                    setCollectionDownloadState(targetKey, DownloadState.STATE_NOT_DOWNLOADED)
                    _completionEvents.tryEmit(
                        CollectionDownloadNotice(
                            key = targetKey,
                            title = title,
                            downloadedCount = 0,
                            failedCount = upfrontSkippedCount,
                            succeeded = false,
                        ),
                    )
                    return@launch
                }

                // 1. Persist song rows before enqueueing so DownloadUtils state updates never miss rows.
                songRepository.insertSongs(
                    eligibleTracks.map {
                        it.toSongEntity().copy(inLibrary = Config.REMOVED_SONG_DATE_TIME)
                    },
                )

                val candidateIds = eligibleTracks.map { it.videoId }.distinct()
                val existingSongs =
                    songRepository
                        .getSongsByListVideoId(candidateIds)
                        .firstOrNull()
                        .orEmpty()
                        .associateBy { it.videoId }

                val downloadableTracks =
                    eligibleTracks.filterNot { track ->
                        val song = existingSongs[track.videoId]
                        val oversized = song != null && exceedsBatchDownloadDurationLimit(song.durationSeconds, song.duration)
                        if (oversized) {
                            Logger.i(TAG, "Skipping ${track.videoId} in batch download for $targetKey (Room duration exceeds 60 min limit)")
                        }
                        song?.isUnavailable == true || oversized
                    }
                val skippedCount = upfrontSkippedCount + (eligibleTracks.size - downloadableTracks.size)

                if (downloadableTracks.isEmpty()) {
                    setCollectionDownloadState(targetKey, DownloadState.STATE_NOT_DOWNLOADED)
                    _completionEvents.tryEmit(
                        CollectionDownloadNotice(
                            key = targetKey,
                            title = title,
                            downloadedCount = 0,
                            failedCount = skippedCount,
                            succeeded = false,
                        ),
                    )
                    return@launch
                }

                val trackIds = downloadableTracks.map { it.videoId }.distinct()

                val alreadyDownloadedIds = HashSet<String>()
                val toQueue = ArrayList<Track>()
                for (track in downloadableTracks) {
                    val entity = existingSongs[track.videoId]
                    val handlerDone = downloadHandler.isFullyDownloaded(track.videoId)
                    if (entity?.downloadState == DownloadState.STATE_DOWNLOADED || handlerDone) {
                        alreadyDownloadedIds += track.videoId
                        if (entity?.downloadState != DownloadState.STATE_DOWNLOADED) {
                            songRepository.updateDownloadState(track.videoId, DownloadState.STATE_DOWNLOADED)
                        }
                    } else {
                        toQueue += track
                    }
                }

                if (toQueue.isEmpty()) {
                    setCollectionDownloadState(targetKey, DownloadState.STATE_DOWNLOADED)
                    _collectionProgress.update { it - targetKey }
                    _completionEvents.tryEmit(
                        CollectionDownloadNotice(
                            key = targetKey,
                            title = title,
                            downloadedCount = alreadyDownloadedIds.size,
                            failedCount = skippedCount,
                            succeeded = true,
                        ),
                    )
                    return@launch
                }

                setCollectionDownloadState(targetKey, DownloadState.STATE_DOWNLOADING)

                val active =
                    ActiveCollectionDownload(
                        key = targetKey,
                        title = title,
                        trackIds = trackIds,
                        skippedLiveCount = skippedCount,
                    )
                _activeCollections.update { it + (targetKey to active) }
                _collectionProgress.update { it + (targetKey to (alreadyDownloadedIds.size to trackIds.size)) }

                val enqueueDone = MutableStateFlow(false)
                val enqueueJobs = ArrayList<Job>(toQueue.size)

                // Start watcher before enqueueing so no early completion/failure event is missed.
                val watcherJob =
                    launchWatcher(
                        active = active,
                        initialCompletedIds = alreadyDownloadedIds,
                        enqueueReady = enqueueDone,
                    )
                watcherJobs[targetKey] = watcherJob

                for (track in toQueue) {
                    downloadHandler.clearPermanentFailure(track.videoId)
                    songRepository.updateDownloadState(track.videoId, DownloadState.STATE_PREPARING)
                    val thumb = track.thumbnails?.lastOrNull()?.url.orEmpty()
                    val enqueueJob =
                        launch {
                            try {
                                downloadHandler.downloadTrack(track.videoId, track.title, thumb)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Logger.e(TAG, "Failed to enqueue ${track.videoId} in $key", e)
                                songRepository.updateDownloadState(track.videoId, DownloadState.STATE_NOT_DOWNLOADED)
                            }
                        }
                    enqueueJobs += enqueueJob
                }
                enqueueJobs.forEach { it.join() }
                if (enqueueGraceMs > 0L) {
                    delay(enqueueGraceMs)
                }
                enqueueDone.value = true
            }
        activeJobs[key] = job
        return job
    }

    private fun launchWatcher(
        active: ActiveCollectionDownload,
        initialCompletedIds: Set<String>,
        enqueueReady: StateFlow<Boolean>,
    ): Job {
        val key = active.key
        val trackSet = active.trackIds.toHashSet()
        return scope.launch {
            combine(
                downloadHandler.downloads,
                downloadHandler.permanentFailures,
                enqueueReady,
            ) { downloadsMap, failuresMap, ready ->
                Triple(downloadsMap, failuresMap, ready)
            }.collectLatest { (downloadsMap, failuresMap, ready) ->
                if (!ready) {
                    // Still update progress bar while enqueueing
                    val completedNow =
                        active.trackIds.count { id ->
                            id in initialCompletedIds ||
                                isDownloadEntryCompleted(downloadsMap[id], downloadHandler.isFullyDownloaded(id))
                        }
                    _collectionProgress.update { it + (key to (completedNow to active.trackIds.size)) }
                    return@collectLatest
                }

                var completedCount = 0
                var inProgressCount = 0
                var failedCount = 0

                for (videoId in active.trackIds) {
                    val entry = downloadsMap[videoId]
                    val failedReason = failuresMap[videoId]
                    when {
                        isDownloadEntryCompleted(entry, downloadHandler.isFullyDownloaded(videoId)) -> {
                            completedCount++
                        }
                        failedReason != null || isDownloadEntryFailed(entry) -> {
                            failedCount++
                        }
                        isDownloadEntryActive(entry) -> {
                            inProgressCount++
                        }
                        videoId in initialCompletedIds -> {
                            completedCount++
                        }
                        else -> {
                            // Track is absent from DownloadManager and not in initialCompletedIds
                            // (e.g. UnrecoverableDownloadException already auto-removed its entry or
                            // background service refused start).
                            failedCount++
                        }
                    }
                }

                _collectionProgress.update { it + (key to (completedCount to active.trackIds.size)) }

                if (inProgressCount == 0 && trackSet.isNotEmpty()) {
                    // Small debounce so rapid multi-track transitions don't settle prematurely
                    delay(200L)
                    stateMutex.withLock {
                        if (_activeCollections.value[key] != active) return@withLock
                        val succeeded = completedCount > 0
                        val targetState =
                            if (succeeded) {
                                DownloadState.STATE_DOWNLOADED
                            } else {
                                DownloadState.STATE_NOT_DOWNLOADED
                            }
                        setCollectionDownloadState(key, targetState)
                        _activeCollections.update { it - key }
                        _collectionProgress.update { it - key }
                        _completionEvents.tryEmit(
                            CollectionDownloadNotice(
                                key = key,
                                title = active.title,
                                downloadedCount = completedCount,
                                failedCount = failedCount + active.skippedLiveCount,
                                succeeded = succeeded,
                            ),
                        )
                        watcherJobs.remove(key)?.cancel()
                    }
                }
            }
        }
    }

    fun cancelCollectionDownload(key: CollectionKey): Job =
        scope.launch {
            val targetKey = resolveCollectionWithKey(key).first
            activeJobs.remove(key)?.cancel()
            activeJobs.remove(targetKey)?.cancel()
            watcherJobs.remove(key)?.cancel()
            watcherJobs.remove(targetKey)?.cancel()
            val removedActive = _activeCollections.value[targetKey] ?: _activeCollections.value[key]
            _activeCollections.update { it - key - targetKey }
            _collectionProgress.update { it - key - targetKey }

            val otherActiveTrackIds =
                _activeCollections.value.values
                    .flatMap { it.trackIds }
                    .toHashSet()

            val trackIds = (removedActive?.trackIds ?: resolveCollectionTrackIds(targetKey)).distinct()
            val downloadsSnapshot = downloadHandler.downloads.value
            for (videoId in trackIds) {
                if (videoId in otherActiveTrackIds) continue
                val entry = downloadsSnapshot[videoId]
                if (isDownloadEntryActive(entry)) {
                    downloadHandler.removeDownload(videoId)
                }
            }
            setCollectionDownloadState(targetKey, DownloadState.STATE_NOT_DOWNLOADED)
        }

    fun removeCollectionDownload(
        key: CollectionKey,
        knownTrackIds: List<String> = emptyList(),
    ): Job =
        scope.launch {
            val targetKey = resolveCollectionWithKey(key).first
            activeJobs.remove(key)?.cancel()
            activeJobs.remove(targetKey)?.cancel()
            watcherJobs.remove(key)?.cancel()
            watcherJobs.remove(targetKey)?.cancel()
            _activeCollections.update { it - key - targetKey }
            _collectionProgress.update { it - key - targetKey }

            setCollectionDownloadState(targetKey, DownloadState.STATE_NOT_DOWNLOADED)

            val trackIds =
                knownTrackIds
                    .ifEmpty { resolveCollectionTrackIds(targetKey) }
                    .distinct()
            if (trackIds.isEmpty()) return@launch

            val protectedTrackIds = collectTracksProtectedByOtherDownloadedCollections(excludingKey = targetKey)
            for (videoId in trackIds) {
                if (videoId !in protectedTrackIds) {
                    downloadHandler.removeDownload(videoId)
                    songRepository.updateDownloadState(videoId, DownloadState.STATE_NOT_DOWNLOADED)
                }
            }
        }

    fun reconcileOnStartup(): Job =
        scope.launch {
            try {
                val downloadsSnapshot = downloadHandler.downloads.value

                val staleSongs =
                    (songRepository.getDownloadingSongs().firstOrNull().orEmpty() +
                        songRepository.getPreparingSongs().firstOrNull().orEmpty())
                        .distinctBy { it.videoId }
                for (song in staleSongs) {
                    val entry = downloadsSnapshot[song.videoId]
                    val targetState =
                        when {
                            isDownloadEntryCompleted(entry, downloadHandler.isFullyDownloaded(song.videoId)) ->
                                DownloadState.STATE_DOWNLOADED
                            isDownloadEntryActive(entry) ->
                                DownloadState.STATE_DOWNLOADING
                            else ->
                                DownloadState.STATE_NOT_DOWNLOADED
                        }
                    if (targetState != song.downloadState) {
                        songRepository.updateDownloadState(song.videoId, targetState)
                    }
                }

                val downloadingCollections = playlistRepository.getAllDownloadingPlaylist().firstOrNull().orEmpty()
                for (item in downloadingCollections) {
                    when (item) {
                        is PlaylistEntity -> {
                            reconcileCollection(
                                key = CollectionKey(CollectionKind.PLAYLIST, item.id),
                                title = item.title,
                                trackIds = item.tracks.orEmpty(),
                                downloadsSnapshot = downloadsSnapshot,
                            )
                        }
                        is AlbumEntity -> {
                            reconcileCollection(
                                key = CollectionKey(CollectionKind.ALBUM, item.browseId),
                                title = item.title,
                                trackIds = item.tracks.orEmpty(),
                                downloadsSnapshot = downloadsSnapshot,
                            )
                        }
                        else -> Unit
                    }
                }

                val downloadingLocals = localPlaylistRepository.getAllDownloadingLocalPlaylists().firstOrNull().orEmpty()
                for (local in downloadingLocals) {
                    reconcileCollection(
                        key = CollectionKey(CollectionKind.LOCAL_PLAYLIST, local.id.toString()),
                        title = local.title,
                        trackIds = local.tracks.orEmpty(),
                        downloadsSnapshot = downloadsSnapshot,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(TAG, "Failed to reconcile downloads on startup", e)
            }
        }

    /**
     * Reconciles a collection that is NOT currently tracked in [activeCollections] and has no
     * active entries in [DownloadHandler.downloads]. Always merges the full `tracks` list stored
     * in Room so paginated playlists (such as `LM` with >100 tracks) are never evaluated solely
     * against their first loaded page.
     *
     * Preserves the Library → Downloads invariant: if [currentDownloadState] is
     * `STATE_NOT_DOWNLOADED` and not all playable tracks are downloaded, state is left unchanged.
     */
    fun reconcileCollectionIfIdle(
        key: CollectionKey,
        knownTrackIds: List<String> = emptyList(),
        currentDownloadState: Int = DownloadState.STATE_NOT_DOWNLOADED,
        onStateResolved: ((Int) -> Unit)? = null,
    ): Job =
        scope.launch {
            if (key in _activeCollections.value) return@launch
            val (targetKey, roomTrackIds) = resolveCollectionWithKey(key)
            if (targetKey in _activeCollections.value) return@launch
            val cleanIds = (roomTrackIds + knownTrackIds).filter { it.isNotBlank() }.distinct()
            if (cleanIds.isEmpty()) {
                if (currentDownloadState == DownloadState.STATE_DOWNLOADING) {
                    setCollectionDownloadState(targetKey, DownloadState.STATE_NOT_DOWNLOADED)
                    onStateResolved?.invoke(DownloadState.STATE_NOT_DOWNLOADED)
                }
                return@launch
            }
            val downloadsSnapshot = downloadHandler.downloads.value
            if (cleanIds.any { isDownloadEntryActive(downloadsSnapshot[it]) }) {
                return@launch
            }
            val targetState =
                resolveIdleCollectionState(
                    cleanIds = cleanIds,
                    currentDownloadState = currentDownloadState,
                )
            if (targetState != currentDownloadState) {
                setCollectionDownloadState(targetKey, targetState)
                onStateResolved?.invoke(targetState)
            } else if (targetState == DownloadState.STATE_DOWNLOADED && currentDownloadState != DownloadState.STATE_DOWNLOADED) {
                setCollectionDownloadState(targetKey, DownloadState.STATE_DOWNLOADED)
                onStateResolved?.invoke(DownloadState.STATE_DOWNLOADED)
            }
        }

    private suspend fun resolveIdleCollectionState(
        cleanIds: List<String>,
        currentDownloadState: Int,
    ): Int {
        val songsById =
            songRepository
                .getSongsByListVideoId(cleanIds)
                .firstOrNull()
                .orEmpty()
                .associateBy { it.videoId }
        val playableIds =
            cleanIds.filterNot { id ->
                val song = songsById[id]
                song?.isUnavailable == true ||
                    song?.isLive == true ||
                    (song != null && exceedsBatchDownloadDurationLimit(song.durationSeconds, song.duration))
            }
        if (playableIds.isEmpty()) {
            return DownloadState.STATE_NOT_DOWNLOADED
        }
        val sessionFailures = downloadHandler.permanentFailures.value
        var downloadedCount = 0
        var sessionFailedCount = 0
        for (id in playableIds) {
            val isDownloaded =
                songsById[id]?.downloadState == DownloadState.STATE_DOWNLOADED ||
                    downloadHandler.isFullyDownloaded(id)
            if (isDownloaded) {
                downloadedCount++
            } else if (id in sessionFailures) {
                sessionFailedCount++
            }
        }
        if (downloadedCount == playableIds.size) {
            return DownloadState.STATE_DOWNLOADED
        }
        // Anti-loop: if a collection was actively downloading and every remaining non-downloaded
        // track already exhausted retries in this session (e.g. a private Upload without isUnavailable),
        // settle on STATE_DOWNLOADED (partial) instead of oscillating back to STATE_NOT_DOWNLOADED.
        if (currentDownloadState == DownloadState.STATE_DOWNLOADING &&
            downloadedCount > 0 &&
            downloadedCount + sessionFailedCount >= playableIds.size
        ) {
            return DownloadState.STATE_DOWNLOADED
        }
        return if (currentDownloadState == DownloadState.STATE_DOWNLOADING) {
            DownloadState.STATE_NOT_DOWNLOADED
        } else {
            currentDownloadState
        }
    }

    private suspend fun areAllPlayableTracksDownloaded(cleanIds: List<String>): Boolean =
        resolveIdleCollectionState(cleanIds, DownloadState.STATE_NOT_DOWNLOADED) == DownloadState.STATE_DOWNLOADED

    private suspend fun reconcileCollection(
        key: CollectionKey,
        title: String,
        trackIds: List<String>,
        downloadsSnapshot: Map<String, Pair<DownloadHandler.Download?, DownloadHandler.Download?>>,
    ) {
        val (targetKey, roomTrackIds) = resolveCollectionWithKey(key)
        val cleanIds = (roomTrackIds + trackIds).filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) {
            setCollectionDownloadState(targetKey, DownloadState.STATE_NOT_DOWNLOADED)
            return
        }
        val anyActive = cleanIds.any { isDownloadEntryActive(downloadsSnapshot[it]) }
        if (anyActive) {
            val active = ActiveCollectionDownload(key = targetKey, title = title, trackIds = cleanIds)
            _activeCollections.update { it + (targetKey to active) }
            val readyFlow = MutableStateFlow(true)
            watcherJobs[targetKey]?.cancel()
            watcherJobs[targetKey] = launchWatcher(active, emptySet(), readyFlow)
            return
        }
        val targetState =
            resolveIdleCollectionState(
                cleanIds = cleanIds,
                currentDownloadState = DownloadState.STATE_DOWNLOADING,
            )
        setCollectionDownloadState(targetKey, targetState)
    }

    private suspend fun resolveCollectionWithKey(key: CollectionKey): Pair<CollectionKey, List<String>> =
        when (key.kind) {
            CollectionKind.PLAYLIST -> {
                val bareId = key.id.removePrefix("VL")
                val resolved =
                    playlistRepository.getPlaylist(key.id).firstOrNull()
                        ?: playlistRepository.getPlaylist(bareId).firstOrNull()
                        ?: playlistRepository.getPlaylist("VL$bareId").firstOrNull()
                if (resolved != null) {
                    CollectionKey(CollectionKind.PLAYLIST, resolved.id) to resolved.tracks.orEmpty().distinct()
                } else {
                    key to emptyList()
                }
            }
            CollectionKind.ALBUM -> key to albumRepository.getAlbum(key.id).firstOrNull()?.tracks.orEmpty().distinct()
            CollectionKind.LOCAL_PLAYLIST ->
                key to
                    key.id
                        .toLongOrNull()
                        ?.let { id ->
                            localPlaylistRepository.getLocalPlaylist(id).firstOrNull()?.data?.tracks?.distinct()
                        }.orEmpty()
        }

    private suspend fun resolveCollectionTrackIds(key: CollectionKey): List<String> = resolveCollectionWithKey(key).second

    private suspend fun collectTracksProtectedByOtherDownloadedCollections(
        excludingKey: CollectionKey,
    ): Set<String> {
        val protectedIds = HashSet<String>()
        val downloadedCollections = playlistRepository.getAllDownloadedPlaylist().firstOrNull().orEmpty()
        for (item in downloadedCollections) {
            when (item) {
                is PlaylistEntity -> {
                    val k = CollectionKey(CollectionKind.PLAYLIST, item.id)
                    if (k != excludingKey) protectedIds.addAll(item.tracks.orEmpty())
                }
                is AlbumEntity -> {
                    val k = CollectionKey(CollectionKind.ALBUM, item.browseId)
                    if (k != excludingKey) protectedIds.addAll(item.tracks.orEmpty())
                }
                else -> Unit
            }
        }
        val localPlaylists = localPlaylistRepository.getAllLocalPlaylists().firstOrNull().orEmpty()
        for (local in localPlaylists) {
            if (local.downloadState == DownloadState.STATE_DOWNLOADED) {
                val k = CollectionKey(CollectionKind.LOCAL_PLAYLIST, local.id.toString())
                if (k != excludingKey) protectedIds.addAll(local.tracks.orEmpty())
            }
        }
        return protectedIds
    }

    private suspend fun setCollectionDownloadState(
        key: CollectionKey,
        state: Int,
    ) {
        when (key.kind) {
            CollectionKind.PLAYLIST -> {
                playlistRepository.updatePlaylistDownloadState(key.id, state)
                val bareId = key.id.removePrefix("VL")
                val vlId = "VL$bareId"
                if (key.id != bareId && playlistRepository.getPlaylist(bareId).firstOrNull() != null) {
                    playlistRepository.updatePlaylistDownloadState(bareId, state)
                }
                if (key.id != vlId && playlistRepository.getPlaylist(vlId).firstOrNull() != null) {
                    playlistRepository.updatePlaylistDownloadState(vlId, state)
                }
            }
            CollectionKind.ALBUM -> albumRepository.updateAlbumDownloadState(key.id, state)
            CollectionKind.LOCAL_PLAYLIST ->
                key.id.toLongOrNull()?.let { id ->
                    localPlaylistRepository.updateLocalPlaylistDownloadState(state, id)
                }
        }
    }

    private fun isDownloadEntryCompleted(
        entry: Pair<DownloadHandler.Download?, DownloadHandler.Download?>?,
        fullyCachedOnDisk: Boolean,
    ): Boolean {
        if (fullyCachedOnDisk) return true
        if (entry == null) return false
        val audio = entry.first?.state
        val video = entry.second?.state
        return audio == DownloadHandler.STATE_COMPLETED &&
            (video == null || video == DownloadHandler.STATE_COMPLETED)
    }

    private fun isDownloadEntryFailed(
        entry: Pair<DownloadHandler.Download?, DownloadHandler.Download?>?,
    ): Boolean {
        if (entry == null) return false
        val audio = entry.first?.state
        val video = entry.second?.state
        return audio == DownloadHandler.STATE_FAILED || video == DownloadHandler.STATE_FAILED
    }

    private fun isDownloadEntryActive(
        entry: Pair<DownloadHandler.Download?, DownloadHandler.Download?>?,
    ): Boolean {
        if (entry == null) return false
        val audio = entry.first?.state
        val video = entry.second?.state
        return audio in ACTIVE_STATES || video in ACTIVE_STATES
    }

    private companion object {
        val ACTIVE_STATES =
            setOf(
                DownloadHandler.STATE_QUEUED,
                DownloadHandler.STATE_DOWNLOADING,
                DownloadHandler.STATE_RESTARTING,
            )
    }
}
