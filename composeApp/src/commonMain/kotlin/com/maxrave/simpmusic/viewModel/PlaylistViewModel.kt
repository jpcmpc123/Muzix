@file:Suppress("ktlint:standard:no-wildcard-imports")

package com.maxrave.simpmusic.viewModel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewModelScope
import com.maxrave.common.Config
import com.maxrave.common.NetworkCoordinator
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.DownloadState.STATE_DOWNLOADED
import com.maxrave.domain.data.entities.DownloadState.STATE_DOWNLOADING
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.browse.playlist.Author
import com.maxrave.domain.data.model.browse.playlist.PlaylistBrowse
import com.maxrave.domain.data.model.browse.playlist.PlaylistExtras
import com.maxrave.domain.data.model.browse.playlist.PlaylistState
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.extension.now
import com.maxrave.domain.mediaservice.handler.DownloadHandler
import com.maxrave.domain.mediaservice.handler.PlaylistType
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.Resource
import com.maxrave.domain.utils.collectLatestResource
import com.maxrave.domain.utils.isRadioPlaylistId
import com.maxrave.domain.utils.mergePlaylistTrackIds
import com.maxrave.domain.utils.mergePlaylistTracksPreservingTail
import com.maxrave.domain.utils.toListVideoId
import com.maxrave.domain.utils.toPlaylistEntity
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.download.CollectionDownloadCoordinator
import com.maxrave.simpmusic.download.CollectionKey
import com.maxrave.simpmusic.download.CollectionKind
import com.maxrave.simpmusic.viewModel.PlaylistUIState.Error
import com.maxrave.simpmusic.viewModel.PlaylistUIState.Loading
import com.maxrave.simpmusic.viewModel.PlaylistUIState.Success
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted.Companion.WhileSubscribed
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.component.inject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.added_to_playlist
import simpmusic.composeapp.generated.resources.auto_created_by_youtube_music
import simpmusic.composeapp.generated.resources.download_collection_failed_toast
import simpmusic.composeapp.generated.resources.download_collection_partial_toast
import simpmusic.composeapp.generated.resources.downloading
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.playlist
import simpmusic.composeapp.generated.resources.playlist_delete_failed_toast
import simpmusic.composeapp.generated.resources.playlist_deleted_toast
import simpmusic.composeapp.generated.resources.playlist_is_empty
import simpmusic.composeapp.generated.resources.radio
import simpmusic.composeapp.generated.resources.radio_not_available
import simpmusic.composeapp.generated.resources.removed_download
import simpmusic.composeapp.generated.resources.shuffle
import simpmusic.composeapp.generated.resources.shuffle_not_available
import simpmusic.composeapp.generated.resources.suggest
import simpmusic.composeapp.generated.resources.synced
import simpmusic.composeapp.generated.resources.syncing
import simpmusic.composeapp.generated.resources.view_count

class PlaylistViewModel(
    private val songRepository: SongRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val playlistRepository: PlaylistRepository,
) : BaseViewModel() {
    val downloadUtils: DownloadHandler by inject<DownloadHandler>()
    private val collectionDownloadCoordinator: CollectionDownloadCoordinator by inject()
    private var _uiState = MutableStateFlow<PlaylistUIState>(Loading)
    val uiState: StateFlow<PlaylistUIState> = _uiState

    private var _listColors = MutableStateFlow<List<Color>>(emptyList())
    val listColors: StateFlow<List<Color>> = _listColors

    private var _continuation = MutableStateFlow<String?>(null)
    val continuation: StateFlow<String?> = _continuation

    private var _playlistEntity: MutableStateFlow<PlaylistEntity?> = MutableStateFlow(null)
    var playlistEntity: StateFlow<PlaylistEntity?> = _playlistEntity

    val downloadState = _playlistEntity.map { it?.downloadState ?: 0 }.stateIn(viewModelScope, WhileSubscribed(1000), 0)
    val liked = _playlistEntity.map { it?.liked == true }.stateIn(viewModelScope, WhileSubscribed(1000), false)

    private var _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks

    private var _tracksListState = MutableStateFlow<ListState>(ListState.IDLE)
    val tracksListState: StateFlow<ListState> = _tracksListState

    private val _suggestedTracks = MutableStateFlow<List<Track>>(emptyList())
    val suggestedTracks: StateFlow<List<Track>> = _suggestedTracks.asStateFlow()

    private val _suggestionsReloadParams = MutableStateFlow<String?>(null)
    val suggestionsReloadParams: StateFlow<String?> = _suggestionsReloadParams.asStateFlow()

    private val _suggestionsLoading = MutableStateFlow(false)
    val suggestionsLoading: StateFlow<Boolean> = _suggestionsLoading.asStateFlow()

    private val _relatedPlaylists = MutableStateFlow<List<PlaylistsResult>>(emptyList())
    val relatedPlaylists: StateFlow<List<PlaylistsResult>> = _relatedPlaylists.asStateFlow()

    private val _addingSuggestionIds = MutableStateFlow<Set<String>>(emptySet())
    val addingSuggestionIds: StateFlow<Set<String>> = _addingSuggestionIds.asStateFlow()

    private val _localSongsById = MutableStateFlow<Map<String, SongEntity>>(emptyMap())
    val localSongsById: StateFlow<Map<String, SongEntity>> = _localSongsById.asStateFlow()

    private var collectDownloadedJob: Job? = null
    private var _downloadedList = MutableStateFlow<List<String>>(emptyList())
    val downloadedList: StateFlow<List<String>> = _downloadedList

    private var playlistEntityJob: Job? = null
    private var newUpdateJob: Job? = null
    private var checkDownloadedPlaylist: Job? = null
    private var loadDataJob: Job? = null
    private var continuationBgJob: Job? = null
    private var continuationJob: Job? = null
    private var fullTracksJob: Job? = null
    private var extrasJob: Job? = null
    private var localSongsLookupJob: Job? = null

    private val paginationMutex = Mutex()
    private val seenContinuationTokens = HashSet<String>()
    private val pendingFullTracksCallbacks = mutableListOf<(List<Track>) -> Unit>()
    private var activePlaylistId: String? = null

    private fun List<Track>.distinctByVideoId(): List<Track> = filter { it.videoId.isNotBlank() }.distinctBy { it.videoId }

    private fun samePlaylistId(
        a: String?,
        b: String?,
    ): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        return a.removePrefix("VL") == b.removePrefix("VL")
    }

    private suspend fun getPlaylistNormalized(id: String): PlaylistEntity? {
        val bareId = id.removePrefix("VL")
        return playlistRepository.getPlaylist(id).firstOrNull()
            ?: playlistRepository.getPlaylist(bareId).firstOrNull()
            ?: playlistRepository.getPlaylist("VL$bareId").firstOrNull()
    }

    private companion object {
        const val MAX_BG_CONTINUATION_PAGES = 2
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeLocalSongsForTracks() {
        localSongsLookupJob?.cancel()
        localSongsLookupJob =
            viewModelScope.launch(Dispatchers.IO) {
                _tracks
                    .map { list -> list.map { it.videoId }.filter { it.isNotBlank() }.distinct() }
                    .distinctUntilChanged()
                    .flatMapLatest { ids ->
                        if (ids.isEmpty()) flowOf(emptyList()) else songRepository.getSongsByListVideoIdAsFlow(ids)
                    }.collectLatest { songs ->
                        _localSongsById.value = songs.associateBy { it.videoId }
                    }
            }
    }

    init {
        observeLocalSongsForTracks()
        viewModelScope.launch {
            launch {
                combine(
                    _playlistEntity.map { it?.id }.distinctUntilChanged(),
                    collectionDownloadCoordinator.activeCollections,
                ) { id, active ->
                    id?.let { playlistId ->
                        active.keys.any { it.kind == CollectionKind.PLAYLIST && samePlaylistId(it.id, playlistId) }
                    } == true
                }.distinctUntilChanged()
                    .collectLatest { isActive ->
                        val id = _playlistEntity.value?.id ?: return@collectLatest
                        if (isActive) {
                            _playlistEntity.update { it?.copy(downloadState = STATE_DOWNLOADING) }
                        } else {
                            val fresh = withContext(Dispatchers.IO) { getPlaylistNormalized(id) }
                            if (fresh != null) {
                                _playlistEntity.value = fresh
                            }
                        }
                    }
            }
            launch {
                collectionDownloadCoordinator.completionEvents.collect { notice ->
                    if (notice.key.kind != CollectionKind.PLAYLIST) return@collect
                    val currentId = _playlistEntity.value?.id ?: return@collect
                    if (!samePlaylistId(notice.key.id, currentId)) return@collect
                    val targetState =
                        if (notice.succeeded) STATE_DOWNLOADED else DownloadState.STATE_NOT_DOWNLOADED
                    _playlistEntity.update { it?.copy(downloadState = targetState) }
                    if (notice.succeeded && notice.failedCount > 0) {
                        makeToast(
                            org.jetbrains.compose.resources.getString(
                                Res.string.download_collection_partial_toast,
                                notice.downloadedCount,
                                notice.failedCount,
                            ),
                        )
                    } else if (!notice.succeeded) {
                        makeToast(
                            org.jetbrains.compose.resources.getString(
                                Res.string.download_collection_failed_toast,
                                notice.title,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun updatePlaylistDownloadState(
        id: String,
        state: Int,
    ) {
        _playlistEntity.update {
            it?.copy(downloadState = state)
        }
        viewModelScope.launch(Dispatchers.IO) {
            playlistRepository.updatePlaylistDownloadState(id, state)
        }
    }

    fun ensureTrackLinkedInPlaylist(song: SongEntity) {
        val playlistId = uiState.value.data?.id?.removePrefix("VL") ?: _playlistEntity.value?.id?.removePrefix("VL") ?: return
        if (playlistId.isBlank() || song.videoId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            songRepository.insertSong(song).firstOrNull()
            val existingEntity =
                playlistRepository.getPlaylist(playlistId).firstOrNull()
                    ?: playlistRepository.getPlaylist("VL$playlistId").firstOrNull()
            val targetId = existingEntity?.id ?: playlistId
            val existingTrackIds = existingEntity?.tracks.orEmpty()
            val currentLoadedIds = _tracks.value.map { it.videoId }
            val lookupIds = (existingTrackIds + currentLoadedIds).filter { it.isNotBlank() }.distinct()
            val existingSongsById =
                if (lookupIds.isEmpty()) {
                    emptyMap()
                } else {
                    songRepository.getSongsByListVideoId(lookupIds).firstOrNull().orEmpty().associateBy { it.videoId }
                }
            val mergedIds =
                mergePlaylistTrackIds(
                    existingTrackIds = existingTrackIds,
                    existingSongsById = existingSongsById,
                    incomingSong = song,
                    fallbackTrackIds = currentLoadedIds,
                )
            val resolvedCount = maxOf(existingEntity?.trackCount ?: 0, uiState.value.data?.trackCount ?: 0, mergedIds.size)
            if (existingEntity != null) {
                playlistRepository.updatePlaylistTracks(
                    playlistId = targetId,
                    tracks = mergedIds,
                    trackCount = resolvedCount,
                )
                _playlistEntity.update { current ->
                    if (current?.id == targetId) current.copy(tracks = mergedIds, trackCount = resolvedCount) else current
                }
            } else {
                val state = uiState.value.data
                val newEntity =
                    PlaylistEntity(
                        id = targetId,
                        author = state?.author?.name.orEmpty(),
                        description = state?.description.orEmpty(),
                        thumbnails = state?.thumbnail.orEmpty(),
                        title = state?.title.orEmpty(),
                        trackCount = resolvedCount,
                        tracks = mergedIds,
                        year = state?.year,
                        downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                    )
                playlistRepository.insertPlaylist(newEntity)
                _playlistEntity.value = newEntity
            }
        }
    }

    private fun resetData() {
        loadDataJob?.cancel()
        loadDataJob = null
        continuationBgJob?.cancel()
        continuationBgJob = null
        continuationJob?.cancel()
        continuationJob = null
        fullTracksJob?.cancel()
        fullTracksJob = null
        pendingFullTracksCallbacks.clear()
        seenContinuationTokens.clear()
        activePlaylistId = null
        extrasJob?.cancel()
        extrasJob = null
        playlistEntityJob?.cancel()
        playlistEntityJob = null
        checkDownloadedPlaylist?.cancel()
        checkDownloadedPlaylist = null
        _uiState.value = Loading
        _tracks.value = emptyList()
        _continuation.value = null
        _tracksListState.value = ListState.IDLE
        _suggestedTracks.value = emptyList()
        _suggestionsReloadParams.value = null
        _suggestionsLoading.value = false
        _relatedPlaylists.value = emptyList()
        _addingSuggestionIds.value = emptySet()
        _localSongsById.value = emptyMap()
        _playlistEntity.value = null
        _downloadedList.value = emptyList()
        _listColors.value = emptyList()
    }

    private fun refreshLocalSongsIncremental(tracksToCheck: List<Track>) {
        // Reactive observer in observeLocalSongsForTracks() tracks all _tracks IDs continuously.
        if (localSongsLookupJob?.isActive != true) {
            observeLocalSongsForTracks()
        }
    }

    private suspend fun renderCachedPlaylistSnapshot(
        id: String,
        playlistEntity: PlaylistEntity,
    ) {
        val cachedSongs =
            withContext(Dispatchers.IO) {
                playlistEntity.tracks
                    ?.filter { it.isNotBlank() }
                    ?.distinct()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { trackIds ->
                        songRepository
                            .getSongsByListVideoId(trackIds)
                            .firstOrNull()
                    }.orEmpty()
                    .distinctBy { it.videoId }
            }
        _playlistEntity.value = playlistEntity
        _localSongsById.value = cachedSongs.associateBy { it.videoId }
        _tracks.value = cachedSongs.map { it.toTrack() }.distinctByVideoId()
        _continuation.value = null
        _tracksListState.value = ListState.PAGINATION_EXHAUST
        _uiState.value =
            Success(
                data =
                    PlaylistState(
                        id = playlistEntity.id,
                        title = playlistEntity.title,
                        isRadio = false,
                        author =
                            Author(
                                id = "",
                                name = playlistEntity.author ?: "",
                            ),
                        thumbnail = playlistEntity.thumbnails,
                        description = playlistEntity.description,
                        trackCount = maxOf(playlistEntity.trackCount, cachedSongs.size),
                        year = playlistEntity.year ?: now().year.toString(),
                    ),
            )
    }

    fun getData(id: String) {
        val normalizedId = id.removePrefix("VL")
        if (samePlaylistId(activePlaylistId, normalizedId) &&
            (_uiState.value is Success || loadDataJob?.isActive == true)
        ) {
            return
        }
        resetData()
        activePlaylistId = normalizedId
        loadDataJob =
            viewModelScope.launch {
                // Check radio
                if (id.isRadioPlaylistId()) {
                    playlistRepository
                        .getRadio(
                            id,
                            radioString = getString(Res.string.radio),
                            defaultDescription = getString(Res.string.auto_created_by_youtube_music),
                            viewString = getString(Res.string.view_count),
                        ).collect { res ->
                            val data = res.data
                            when (res) {
                                is Resource.Success if (data != null) -> {
                                    val uniqueTracks = data.first.tracks.distinctByVideoId()
                                    Logger.d(tag, "Radio data: ${uniqueTracks.size} tracks")
                                    _tracks.value = uniqueTracks
                                    _continuation.value = data.second
                                    _tracksListState.value =
                                        if (data.second.isNullOrEmpty()) ListState.PAGINATION_EXHAUST else ListState.IDLE
                                    refreshLocalSongsIncremental(uniqueTracks)
                                    _uiState.value =
                                        Success(
                                            data =
                                                PlaylistState(
                                                    id = data.first.id,
                                                    title = data.first.title,
                                                    isRadio = true,
                                                    author = data.first.author,
                                                    thumbnail =
                                                        data.first.thumbnails
                                                            .lastOrNull()
                                                            ?.url,
                                                    description = data.first.description,
                                                    trackCount = data.first.trackCount,
                                                    year = data.first.year,
                                                ),
                                        )
                                    launch(Dispatchers.IO) {
                                        playlistRepository.insertRadioPlaylist(data.first.toPlaylistEntity())
                                    }
                                }

                                else -> {
                                    _uiState.value = Error(res.message ?: "Empty response")
                                }
                            }
                        }
                } else {
                    // Cache-First: render Room snapshot immediately before checking the network.
                    val cachedEntity =
                        withContext(Dispatchers.IO) {
                            getPlaylistNormalized(id)
                        }
                    if (cachedEntity != null) {
                        renderCachedPlaylistSnapshot(id, cachedEntity)
                        launch(Dispatchers.IO) {
                            playlistRepository.updatePlaylistInLibrary(
                                playlistId = cachedEntity.id,
                                inLibrary = now(),
                            )
                        }
                        if (cachedEntity.downloadState != STATE_DOWNLOADED) {
                            checkDownloadedPlaylist =
                                collectionDownloadCoordinator.reconcileCollectionIfIdle(
                                    key = CollectionKey(CollectionKind.PLAYLIST, cachedEntity.id),
                                    knownTrackIds = cachedEntity.tracks.orEmpty(),
                                    currentDownloadState = cachedEntity.downloadState,
                                    onStateResolved = { resolvedState ->
                                        _playlistEntity.update { current ->
                                            if (samePlaylistId(current?.id, cachedEntity.id)) current?.copy(downloadState = resolvedState) else current
                                        }
                                    },
                                )
                        }
                    }

                    if (!NetworkCoordinator.isOnline) {
                        if (cachedEntity == null) {
                            _uiState.value = Error("Offline")
                        }
                        return@launch
                    }

                    // Silent background revalidation when online (no spinner if cachedEntity already shown).
                    playlistRepository
                        .getPlaylistData(id, getString(Res.string.view_count))
                        .collect { res ->
                            val data = res.data
                            when (res) {
                                is Resource.Success if (data != null) -> {
                                    log("Playlist endpoint: ${data.first.shuffleEndpoint}")
                                    val initialTracks = data.first.tracks.distinctByVideoId()
                                    val nextCont = data.second
                                    val existingEntity =
                                        withContext(Dispatchers.IO) {
                                            getPlaylistNormalized(data.first.id)
                                        } ?: cachedEntity
                                    val mergedTrackIds =
                                        mergePlaylistTracksPreservingTail(
                                            freshIds = initialTracks.toListVideoId(),
                                            existingIds = existingEntity?.tracks.orEmpty(),
                                            hasMoreContinuation = !nextCont.isNullOrEmpty(),
                                        )
                                    val resolvedCount = maxOf(data.first.trackCount, initialTracks.size, mergedTrackIds.size)
                                    val entityToInsert =
                                        if (existingEntity == null) data.first.toPlaylistEntity().copy(tracks = mergedTrackIds, trackCount = resolvedCount) else null
                                    _playlistEntity.value =
                                        existingEntity?.copy(tracks = mergedTrackIds, trackCount = resolvedCount)
                                            ?: entityToInsert
                                    _tracks.value = initialTracks
                                    _continuation.value = nextCont
                                    _tracksListState.value =
                                        if (nextCont.isNullOrEmpty()) ListState.PAGINATION_EXHAUST else ListState.IDLE
                                    refreshLocalSongsIncremental(initialTracks)
                                    _uiState.value =
                                        Success(
                                            data =
                                                PlaylistState(
                                                    id = data.first.id,
                                                    title = data.first.title,
                                                    isRadio = false,
                                                    author = data.first.author,
                                                    thumbnail =
                                                        data.first.thumbnails
                                                            .lastOrNull()
                                                            ?.url,
                                                    description = data.first.description,
                                                    trackCount = resolvedCount,
                                                    year = data.first.year,
                                                    shuffleEndpoint = data.first.shuffleEndpoint,
                                                    radioEndpoint = data.first.radioEndpoint,
                                                ),
                                        )
                                    observeAndPersistPlaylistEntity(
                                        id = data.first.id,
                                        entityToInsert = entityToInsert,
                                        freshBrowse = data.first,
                                        tracksToPersist = initialTracks,
                                        mergedTrackIds = mergedTrackIds,
                                        resolvedCount = resolvedCount,
                                    )
                                    if (!nextCont.isNullOrEmpty()) {
                                        preloadRemainingContinuationInBackground(data.first.id, nextCont)
                                    }
                                    if (data.first.id.removePrefix("VL") != "LM") {
                                        loadPlaylistExtras(
                                            playlistId = data.first.id,
                                            extrasContinuation = data.first.extrasContinuation,
                                            initialExtras = data.first.initialExtras,
                                        )
                                    }
                                }

                                else -> {
                                    if (cachedEntity == null) {
                                        getPlaylistEntity(id)
                                    } else {
                                        Logger.d(tag, "Background playlist refresh failed for $id; keeping cached snapshot")
                                    }
                                }
                            }
                        }
                }
            }
    }

    private fun observeAndPersistPlaylistEntity(
        id: String,
        entityToInsert: PlaylistEntity?,
        freshBrowse: PlaylistBrowse,
        tracksToPersist: List<Track>,
        mergedTrackIds: List<String>,
        resolvedCount: Int,
    ) {
        playlistEntityJob?.cancel()
        playlistEntityJob =
            viewModelScope.launch(Dispatchers.IO) {
                val freshThumb = freshBrowse.thumbnails.lastOrNull()?.url.orEmpty()
                val freshAuthor = freshBrowse.author.name
                val freshDescription = freshBrowse.description.orEmpty()
                val freshYear = freshBrowse.year
                if (entityToInsert != null) {
                    playlistRepository.insertAndReplacePlaylist(entityToInsert)
                } else {
                    playlistRepository.updatePlaylistMetadata(
                        playlistId = id,
                        title = freshBrowse.title,
                        author = freshAuthor,
                        description = freshDescription,
                        thumbnails = freshThumb,
                        year = freshYear,
                        tracks = mergedTrackIds,
                        trackCount = resolvedCount,
                    )
                }
                val aliasId =
                    when {
                        id == "LM" -> "VLLM"
                        id == "VLLM" -> "LM"
                        id.startsWith("VL") -> id.removePrefix("VL")
                        else -> "VL$id"
                    }
                if (aliasId != id && playlistRepository.getPlaylist(aliasId).firstOrNull() != null) {
                    playlistRepository.updatePlaylistMetadata(
                        playlistId = aliasId,
                        title = freshBrowse.title,
                        author = freshAuthor,
                        description = freshDescription,
                        thumbnails = freshThumb,
                        year = freshYear,
                        tracks = mergedTrackIds,
                        trackCount = resolvedCount,
                    )
                }
                playlistRepository.updatePlaylistInLibrary(
                    playlistId = id,
                    inLibrary = now(),
                )
                if (tracksToPersist.isNotEmpty()) {
                    launch {
                        songRepository.insertSongs(
                            tracksToPersist.map {
                                it.toSongEntity().copy(inLibrary = Config.REMOVED_SONG_DATE_TIME)
                            },
                        )
                    }
                }
                playlistRepository.getPlaylist(id).collectLatest { playlist ->
                    if (playlist != null) {
                        _playlistEntity.value = playlist
                    }
                }
            }
    }

    private fun preloadRemainingContinuationInBackground(
        playlistId: String,
        initialContinuation: String,
    ) {
        continuationBgJob?.cancel()
        continuationBgJob =
            viewModelScope.launch {
                // Yield initial mobile bandwidth so header hero artwork and extras complete cleanly first.
                delay(600L)
                var pagesLoaded = 0
                while (pagesLoaded < MAX_BG_CONTINUATION_PAGES) {
                    if (!NetworkCoordinator.isOnline || !samePlaylistId(activePlaylistId, playlistId)) break
                    var exhausted = false
                    val loadedPage =
                        paginationMutex.withLock {
                            val token = _continuation.value ?: if (pagesLoaded == 0) initialContinuation else null
                            if (token.isNullOrEmpty() || !seenContinuationTokens.add(token)) {
                                if (token.isNullOrEmpty()) {
                                    _continuation.value = null
                                    _tracksListState.value = ListState.PAGINATION_EXHAUST
                                }
                                exhausted = true
                                return@withLock false
                            }
                            _tracksListState.value = ListState.PAGINATING
                            val res =
                                songRepository
                                    .getContinueTrack(
                                        playlistId,
                                        token,
                                        fromPlaylist = true,
                                    ).firstOrNull()
                            val moreTracks = res?.first.orEmpty().distinctByVideoId()
                            val nextCont = res?.second
                            if (res == null || moreTracks.isEmpty()) {
                                _continuation.value = null
                                _tracksListState.value = ListState.PAGINATION_EXHAUST
                                exhausted = true
                                return@withLock false
                            }
                            _tracks.update { existing -> (existing + moreTracks).distinctByVideoId() }
                            refreshLocalSongsIncremental(moreTracks)
                            _continuation.value = nextCont
                            pagesLoaded++
                            val currentIds = _tracks.value.toListVideoId().distinct()
                            val existingIds = _playlistEntity.value?.tracks.orEmpty()
                            val mergedIds =
                                mergePlaylistTracksPreservingTail(
                                    freshIds = currentIds,
                                    existingIds = existingIds,
                                    hasMoreContinuation = !nextCont.isNullOrEmpty(),
                                )
                            val resolvedCount = maxOf(_playlistEntity.value?.trackCount ?: 0, mergedIds.size)
                            launch(Dispatchers.IO) {
                                songRepository.insertSongs(
                                    moreTracks.map {
                                        it.toSongEntity().copy(inLibrary = Config.REMOVED_SONG_DATE_TIME)
                                    },
                                )
                                playlistRepository.updatePlaylistTracks(
                                    playlistId = playlistId,
                                    tracks = mergedIds,
                                    trackCount = resolvedCount,
                                )
                            }
                            if (nextCont.isNullOrEmpty()) {
                                _continuation.value = null
                                _tracksListState.value = ListState.PAGINATION_EXHAUST
                                exhausted = true
                            } else {
                                _tracksListState.value = ListState.IDLE
                            }
                            true
                        }
                    if (!loadedPage || exhausted) break
                    if (pagesLoaded < MAX_BG_CONTINUATION_PAGES && !_continuation.value.isNullOrEmpty()) {
                        delay(250L)
                    }
                }
            }
    }

    fun getContinuationTrack(
        playlistId: String,
        continuation: String?,
    ) {
        if (continuation.isNullOrEmpty()) {
            _tracksListState.value = ListState.PAGINATION_EXHAUST
            return
        }
        if (!samePlaylistId(activePlaylistId, playlistId) ||
            fullTracksJob?.isActive == true ||
            continuationJob?.isActive == true
        ) {
            return
        }
        continuationBgJob?.cancel()
        continuationBgJob = null
        continuationJob =
            viewModelScope.launch {
                paginationMutex.withLock {
                    if (!samePlaylistId(activePlaylistId, playlistId)) return@withLock
                    val token = _continuation.value ?: continuation
                    if (token.isNullOrEmpty() || !seenContinuationTokens.add(token)) {
                        if (token.isNullOrEmpty()) {
                            _tracksListState.value = ListState.PAGINATION_EXHAUST
                        } else {
                            _tracksListState.value = ListState.IDLE
                        }
                        return@withLock
                    }
                    _tracksListState.value = ListState.PAGINATING
                    val res =
                        songRepository
                            .getContinueTrack(
                                playlistId,
                                token,
                                fromPlaylist = true,
                            ).firstOrNull()
                    val addedTracks = res?.first.orEmpty().distinctByVideoId()
                    val nextCont = res?.second
                    if (addedTracks.isNotEmpty()) {
                        _tracks.update { existing -> (existing + addedTracks).distinctByVideoId() }
                        refreshLocalSongsIncremental(addedTracks)
                        val mergedIds =
                            mergePlaylistTracksPreservingTail(
                                freshIds = _tracks.value.toListVideoId().distinct(),
                                existingIds = _playlistEntity.value?.tracks.orEmpty(),
                                hasMoreContinuation = !nextCont.isNullOrEmpty(),
                            )
                        val resolvedCount = maxOf(_playlistEntity.value?.trackCount ?: 0, mergedIds.size)
                        launch(Dispatchers.IO) {
                            songRepository.insertSongs(
                                addedTracks.map {
                                    it.toSongEntity().copy(inLibrary = Config.REMOVED_SONG_DATE_TIME)
                                },
                            )
                            playlistRepository.updatePlaylistTracks(
                                playlistId = playlistId,
                                tracks = mergedIds,
                                trackCount = resolvedCount,
                            )
                        }
                    }
                    if (res == null || nextCont.isNullOrEmpty() || (addedTracks.isEmpty() && nextCont == token)) {
                        _continuation.value = null
                        _tracksListState.value = ListState.PAGINATION_EXHAUST
                    } else {
                        _continuation.value = nextCont
                        _tracksListState.value = ListState.IDLE
                    }
                }
            }
    }

    private fun getPlaylistEntity(
        id: String,
        playlistBrowse: PlaylistBrowse? = null,
    ) {
        playlistEntityJob?.cancel()
        playlistEntityJob =
            viewModelScope.launch {
                val playlistEntity =
                    withContext(Dispatchers.IO) {
                        getPlaylistNormalized(id)
                    }
                if (playlistEntity != null) {
                    val cachedSongsMap: Map<String, SongEntity>
                    val cachedSongs =
                        withContext(Dispatchers.IO) {
                            playlistEntity.tracks
                                ?.filter { it.isNotBlank() }
                                ?.distinct()
                                ?.let { trackIds ->
                                    songRepository
                                        .getSongsByListVideoId(trackIds)
                                        .singleOrNull()
                                }?.distinctBy { it.videoId } ?: emptyList()
                        }
                    cachedSongsMap = cachedSongs.associateBy { it.videoId }
                    _playlistEntity.value = playlistEntity
                    _localSongsById.value = cachedSongsMap
                    _tracks.value = cachedSongs.map { it.toTrack() }.distinctByVideoId()
                    _continuation.value = null
                    _tracksListState.value = ListState.PAGINATION_EXHAUST
                    _uiState.value =
                        Success(
                            data =
                                PlaylistState(
                                    id = playlistEntity.id,
                                    title = playlistEntity.title,
                                    isRadio = false,
                                    author =
                                        Author(
                                            id = "",
                                            name = playlistEntity.author ?: "",
                                        ),
                                    thumbnail = playlistEntity.thumbnails,
                                    description = playlistEntity.description,
                                    trackCount = playlistEntity.trackCount,
                                    year = playlistEntity.year ?: now().year.toString(),
                                ),
                        )
                    launch(Dispatchers.IO) {
                        playlistRepository.updatePlaylistInLibrary(
                            playlistId = id,
                            inLibrary = now(),
                        )
                    }
                    if (playlistEntity.downloadState != STATE_DOWNLOADED) {
                        checkDownloadedPlaylist =
                            collectionDownloadCoordinator.reconcileCollectionIfIdle(
                                key = CollectionKey(CollectionKind.PLAYLIST, playlistEntity.id),
                                knownTrackIds = playlistEntity.tracks.orEmpty().distinct(),
                                currentDownloadState = playlistEntity.downloadState,
                                onStateResolved = { resolvedState ->
                                    _playlistEntity.update { current ->
                                        if (samePlaylistId(current?.id, playlistEntity.id)) current?.copy(downloadState = resolvedState) else current
                                    }
                                },
                            )
                    }
                } else {
                    _uiState.value = Error("Empty response")
                }
            }
    }

    fun setBrush(listColors: List<Color>) {
        _listColors.value = listColors
    }

    fun updatePlaylistLiked(
        liked: Boolean,
        id: String,
    ) {
        viewModelScope.launch {
            val tempLiked = if (liked) 1 else 0
            playlistRepository.updatePlaylistLiked(id, tempLiked)
            _playlistEntity.update {
                it?.copy(
                    liked = tempLiked == 1,
                )
            }
            getFullTracks { }
        }
    }

    fun onUIEvent(event: PlaylistUIEvent) {
        val data = uiState.value.data ?: return
        when (event) {
            is PlaylistUIEvent.ItemClick -> {
                val videoId = event.videoId
                val loadedList = tracks.value.distinctByVideoId()
                val index = loadedList.indexOfFirst { it.videoId == videoId }
                if (index < 0) return
                val clickedSong = loadedList[index]
                setQueueData(
                    QueueData.Data(
                        listTracks = loadedList.toCollection(arrayListOf<Track>()),
                        firstPlayedTrack = clickedSong,
                        playlistId = data.id,
                        playlistName = "${
                            getString(
                                Res.string.playlist,
                            )
                        } \"${data.title}\"",
                        playlistType = PlaylistType.PLAYLIST,
                        continuation = continuation.value,
                    ),
                )
                loadMediaItem(
                    clickedSong,
                    Config.PLAYLIST_CLICK,
                    index,
                )
            }

            PlaylistUIEvent.PlayAll -> {
                val loadedList = tracks.value.distinctByVideoId()
                if (loadedList.isEmpty()) {
                    makeToast(
                        getString(Res.string.playlist_is_empty),
                    )
                    return
                }
                val clickedSong = loadedList.first()
                setQueueData(
                    QueueData.Data(
                        listTracks = loadedList.toCollection(arrayListOf<Track>()),
                        firstPlayedTrack = clickedSong,
                        playlistId = data.id,
                        playlistName = "${
                            getString(
                                Res.string.playlist,
                            )
                        } \"${data.title}\"",
                        playlistType = PlaylistType.PLAYLIST,
                        continuation = continuation.value,
                    ),
                )
                loadMediaItem(
                    clickedSong,
                    Config.PLAYLIST_CLICK,
                    0,
                )
            }

            PlaylistUIEvent.Shuffle -> {
                val shuffleEndpoint = data.shuffleEndpoint
                if (shuffleEndpoint == null || !NetworkCoordinator.isOnline) {
                    val loadedList = tracks.value.distinctByVideoId()
                    if (loadedList.isEmpty()) {
                        makeToast(getString(Res.string.playlist_is_empty))
                        return
                    }
                    val shuffledList = loadedList.shuffled()
                    val firstTrack = shuffledList.first()
                    setQueueData(
                        QueueData.Data(
                            listTracks = shuffledList.toCollection(arrayListOf<Track>()),
                            firstPlayedTrack = firstTrack,
                            playlistId = data.id,
                            playlistName = "\"${data.title}\" ${getString(Res.string.shuffle)}",
                            playlistType = PlaylistType.PLAYLIST,
                            continuation = null,
                        ),
                    )
                    loadMediaItem(
                        firstTrack,
                        Config.PLAYLIST_CLICK,
                        0,
                    )
                    return
                } else {
                    viewModelScope.launch {
                        songRepository.getRadioFromEndpoint(shuffleEndpoint).collectLatest { res ->
                            val result = res.data
                            when (res) {
                                is Resource.Success if (result != null) -> {
                                    Logger.d(tag, "Shuffle data: ${result.first.size}")
                                    setQueueData(
                                        QueueData.Data(
                                            listTracks = result.first.toCollection(arrayListOf<Track>()),
                                            firstPlayedTrack = result.first.firstOrNull() ?: return@collectLatest,
                                            playlistId = shuffleEndpoint.playlistId,
                                            playlistName = "\"${data.title}\" ${getString(Res.string.shuffle)}",
                                            playlistType = PlaylistType.RADIO,
                                            continuation = result.second,
                                        ),
                                    )
                                    loadMediaItem(
                                        result.first.firstOrNull() ?: return@collectLatest,
                                        Config.RADIO_CLICK,
                                        0,
                                    )
                                }

                                else -> {
                                    makeToast(
                                        res.message ?: getString(Res.string.error),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PlaylistUIEvent.StartRadio -> {
                val radioEndpoint = data.radioEndpoint
                if (radioEndpoint == null) {
                    makeToast(
                        getString(Res.string.radio_not_available),
                    )
                    return
                } else {
                    viewModelScope.launch {
                        songRepository.getRadioFromEndpoint(radioEndpoint).collectLatest { res ->
                            val result = res.data
                            when (res) {
                                is Resource.Success if (result != null) -> {
                                    Logger.d(tag, "Radio data: ${result.first.size}")
                                    setQueueData(
                                        QueueData.Data(
                                            listTracks = result.first.toCollection(arrayListOf<Track>()),
                                            firstPlayedTrack = result.first.firstOrNull() ?: return@collectLatest,
                                            playlistId = radioEndpoint.playlistId,
                                            playlistName = "\"${data.title}\" ${getString(Res.string.radio)}",
                                            playlistType = PlaylistType.RADIO,
                                            continuation = result.second,
                                        ),
                                    )
                                    loadMediaItem(
                                        result.first.firstOrNull() ?: return@collectLatest,
                                        Config.RADIO_CLICK,
                                        0,
                                    )
                                }

                                else -> {
                                    makeToast(
                                        res.message ?: getString(Res.string.error),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PlaylistUIEvent.Download -> {
                downloadFullPlaylist()
            }

            PlaylistUIEvent.Favorite -> {
                updatePlaylistLiked(!liked.value, data.id)
            }
        }
    }

    fun getFullTracks(callback: (List<Track>) -> Unit) {
        val id = uiState.value.data?.id ?: return
        pendingFullTracksCallbacks.add(callback)
        if (fullTracksJob?.isActive == true) {
            return
        }
        continuationBgJob?.cancel()
        continuationBgJob = null
        continuationJob?.cancel()
        continuationJob = null
        fullTracksJob =
            viewModelScope.launch {
                val finalTracks =
                    paginationMutex.withLock {
                        if (!samePlaylistId(activePlaylistId, id)) {
                            return@withLock emptyList()
                        }
                        if (tracksListState.value != ListState.PAGINATION_EXHAUST) {
                            while (tracksListState.value != ListState.PAGINATION_EXHAUST) {
                                if (!samePlaylistId(activePlaylistId, id)) break
                                val cont = continuation.value
                                if (cont.isNullOrEmpty() || !seenContinuationTokens.add(cont)) {
                                    _continuation.value = null
                                    _tracksListState.value = ListState.PAGINATION_EXHAUST
                                    break
                                }
                                _tracksListState.value = ListState.PAGINATING
                                val res =
                                    songRepository
                                        .getContinueTrack(
                                            id,
                                            cont,
                                            fromPlaylist = true,
                                        ).firstOrNull()
                                val addedTracks = res?.first.orEmpty().distinctByVideoId()
                                if (addedTracks.isNotEmpty()) {
                                    _tracks.update { existing -> (existing + addedTracks).distinctByVideoId() }
                                    refreshLocalSongsIncremental(addedTracks)
                                    launch(Dispatchers.IO) {
                                        songRepository.insertSongs(
                                            addedTracks.map {
                                                it.toSongEntity().copy(inLibrary = Config.REMOVED_SONG_DATE_TIME)
                                            },
                                        )
                                    }
                                }
                                val nextCont = res?.second
                                if (res == null || nextCont.isNullOrEmpty() || (addedTracks.isEmpty() && nextCont == cont)) {
                                    _continuation.value = null
                                    _tracksListState.value = ListState.PAGINATION_EXHAUST
                                    break
                                } else {
                                    _continuation.value = nextCont
                                }
                            }
                        }
                        val dedupedTracks = tracks.value.distinctByVideoId()
                        _tracks.value = dedupedTracks
                        val dedupedIds = dedupedTracks.toListVideoId().distinct()
                        _playlistEntity.value
                            ?.copy(
                                tracks = dedupedIds,
                                trackCount = dedupedIds.size,
                            )?.let {
                                _playlistEntity.value = it
                                playlistRepository.insertAndReplacePlaylist(it)
                            }
                        dedupedTracks
                    }
                val callbacks = pendingFullTracksCallbacks.toList()
                pendingFullTracksCallbacks.clear()
                callbacks.forEach { it(finalTracks) }
            }
    }

    fun saveToLocal(tracks: List<Track>) {
        viewModelScope.launch {
            val data = uiState.value.data ?: return@launch
            localPlaylistRepository
                .syncYouTubePlaylistToLocalPlaylist(
                    data,
                    tracks,
                    getString(Res.string.synced),
                    getString(Res.string.error),
                ).collectLatestResource(
                    onSuccess = {
                        makeToast(it)
                    },
                    onLoading = {
                        makeToast(getString(Res.string.syncing))
                    },
                    onError = {
                        makeToast(it)
                    },
                )
        }
    }

    fun downloadFullPlaylist() {
        val currentEntity = playlistEntity.value ?: return
        if (currentEntity.downloadState == STATE_DOWNLOADING || fullTracksJob?.isActive == true) {
            return
        }
        viewModelScope.launch {
            val id = currentEntity.id
            val title = uiState.value.data?.title ?: currentEntity.title
            makeToast(getString(Res.string.downloading))
            getFullTracks { fullTracks ->
                if (fullTracks.isNotEmpty()) {
                    collectionDownloadCoordinator.downloadPlaylist(id, title, fullTracks.distinctByVideoId())
                }
            }
        }
    }

    fun cancelPlaylistDownload() {
        val id = playlistEntity.value?.id ?: return
        collectionDownloadCoordinator.cancelCollectionDownload(CollectionKey(CollectionKind.PLAYLIST, id))
        _playlistEntity.update { it?.copy(downloadState = DownloadState.STATE_NOT_DOWNLOADED) }
    }

    fun removePlaylistDownload() {
        val id = playlistEntity.value?.id ?: return
        val trackIds = tracks.value.map { it.videoId }.ifEmpty { playlistEntity.value?.tracks.orEmpty() }.distinct()
        collectionDownloadCoordinator.removeCollectionDownload(CollectionKey(CollectionKind.PLAYLIST, id), trackIds)
        _playlistEntity.update { it?.copy(downloadState = DownloadState.STATE_NOT_DOWNLOADED) }
        viewModelScope.launch {
            makeToast(getString(Res.string.removed_download))
        }
    }

    fun updatePlaylistTitle(
        title: String,
        id: String,
    ) {
        viewModelScope.launch {
            playlistRepository
                .updateYourYouTubePlaylistTitle(
                    id,
                    title,
                ).collect {
                    when (it) {
                        is Resource.Success -> {
                            getData(id)
                            makeToast(it.data ?: getString(Res.string.synced))
                        }

                        is Resource.Error -> {
                            makeToast(it.message ?: getString(Res.string.error))
                        }
                    }
                }
        }
    }

    fun deletePlaylist(
        id: String,
        onDeleted: () -> Unit,
    ) {
        val bareId = id.removePrefix("VL")
        if (bareId == "LM") return
        viewModelScope.launch {
            playlistRepository.deleteYouTubePlaylist(bareId).collect { res ->
                when (res) {
                    is Resource.Success -> {
                        getKoin().getOrNull<LibraryViewModel>()?.removeYouTubePlaylistLocally(bareId)
                        makeToast(getString(Res.string.playlist_deleted_toast))
                        onDeleted()
                    }

                    is Resource.Error -> {
                        makeToast(getString(Res.string.playlist_delete_failed_toast))
                    }
                }
            }
        }
    }

    private fun loadPlaylistExtras(
        playlistId: String,
        extrasContinuation: String? = null,
        initialExtras: PlaylistExtras? = null,
    ) {
        val bareId = playlistId.removePrefix("VL")
        extrasJob?.cancel()
        extrasJob =
            viewModelScope.launch {
                if (extrasContinuation == null && initialExtras == null) {
                    delay(150L)
                }
                _suggestionsLoading.value = true
                try {
                    playlistRepository
                        .getPlaylistExtras(
                            playlistId = bareId,
                            initialContinuation = extrasContinuation,
                            initialExtras = initialExtras,
                        ).collectLatest { res ->
                            if (res is Resource.Success && res.data != null) {
                                val extras = res.data!!
                                if (bareId != "LM") {
                                    _suggestionsReloadParams.value = extras.reloadParams
                                    _suggestedTracks.value = extras.suggestions
                                }
                                _relatedPlaylists.value = extras.relatedPlaylists
                            }
                        }
                } finally {
                    _suggestionsLoading.value = false
                }
            }
    }

    fun reloadSuggestions() {
        val reloadParams = _suggestionsReloadParams.value ?: return
        if (_suggestionsLoading.value) return
        viewModelScope.launch {
            _suggestionsLoading.value = true
            try {
                playlistRepository.reloadPlaylistSuggestions(reloadParams).collectLatest { res ->
                    if (res is Resource.Success && res.data != null) {
                        val (nextParam, newTracks) = res.data!!
                        if (nextParam != null) _suggestionsReloadParams.value = nextParam
                        if (newTracks.isNotEmpty()) _suggestedTracks.value = newTracks
                    } else if (res is Resource.Error) {
                        makeToast(res.message ?: getString(Res.string.error))
                    }
                }
            } finally {
                _suggestionsLoading.value = false
            }
        }
    }

    suspend fun addTrackToPlaylist(track: Track): Boolean {
        val playlistId = uiState.value.data?.id?.removePrefix("VL") ?: return false
        var added = false
        playlistRepository.addTrackToYouTubePlaylist(playlistId, track.videoId).collectLatest { res ->
            when (res) {
                is Resource.Success -> added = true
                is Resource.Error -> makeToast(res.message ?: getString(Res.string.error))
            }
        }
        if (added) {
            _suggestedTracks.update { list -> list.filterNot { it.videoId == track.videoId } }
            _tracks.update { list -> if (list.any { it.videoId == track.videoId }) list else list + track }
            _uiState.update { state ->
                val data = state.data ?: return@update state
                Success(data.copy(trackCount = maxOf(data.trackCount + 1, _tracks.value.size)))
            }
            launchSongPersist(track)
            val entityId = _playlistEntity.value?.id ?: playlistId
            val existingIds = _playlistEntity.value?.tracks.orEmpty()
            val updatedIds =
                (existingIds + _tracks.value.toListVideoId() + track.videoId)
                    .filter { it.isNotBlank() }
                    .distinct()
            val updatedCount = maxOf(_playlistEntity.value?.trackCount ?: 0, updatedIds.size)
            _playlistEntity.update { it?.copy(tracks = updatedIds, trackCount = updatedCount) }
            viewModelScope.launch(Dispatchers.IO) {
                playlistRepository.updatePlaylistTracks(
                    playlistId = entityId,
                    tracks = updatedIds,
                    trackCount = updatedCount,
                )
            }
            refreshLocalSongsIncremental(listOf(track))
            makeToast(getString(Res.string.added_to_playlist))
        }
        return added
    }

    private fun launchSongPersist(track: Track) {
        viewModelScope.launch(Dispatchers.IO) {
            songRepository
                .insertSong(
                    track.toSongEntity().copy(
                        inLibrary = Config.REMOVED_SONG_DATE_TIME,
                    ),
                ).firstOrNull()
        }
    }

    fun addSuggestedTrack(track: Track) {
        if (track.videoId in _addingSuggestionIds.value) return
        viewModelScope.launch {
            _addingSuggestionIds.update { it + track.videoId }
            try {
                addTrackToPlaylist(track)
            } finally {
                _addingSuggestionIds.update { it - track.videoId }
            }
        }
    }

    fun playSuggestedTrack(track: Track) {
        val data = uiState.value.data ?: return
        val list = _suggestedTracks.value.ifEmpty { listOf(track) }
        val index = list.indexOfFirst { it.videoId == track.videoId }.coerceAtLeast(0)
        setQueueData(
            QueueData.Data(
                listTracks = ArrayList(list),
                firstPlayedTrack = track,
                playlistId = null,
                playlistName = "${getString(Res.string.playlist)} \"${data.title}\" ${getString(Res.string.suggest)}",
                playlistType = PlaylistType.PLAYLIST,
                continuation = null,
            ),
        )
        loadMediaItem(
            track,
            Config.PLAYLIST_CLICK,
            index,
        )
    }

    override fun onCleared() {
        super.onCleared()
        continuationBgJob?.cancel()
        continuationJob?.cancel()
        fullTracksJob?.cancel()
        pendingFullTracksCallbacks.clear()
        collectDownloadedJob?.cancel()
        localSongsLookupJob?.cancel()
        playlistEntityJob?.cancel()
        extrasJob?.cancel()
    }
}

sealed class PlaylistUIState(
    val data: PlaylistState? = null,
    val message: String? = null,
) {
    data object Loading : PlaylistUIState()

    class Success(
        data: PlaylistState,
    ) : PlaylistUIState(
            data = data,
        )

    class Error(
        message: String? = null,
    ) : PlaylistUIState(
            message = message,
        )
}

sealed class PlaylistUIEvent {
    data object PlayAll : PlaylistUIEvent()

    data object Shuffle : PlaylistUIEvent()

    data object StartRadio : PlaylistUIEvent()

    data class ItemClick(
        val videoId: String,
    ) : PlaylistUIEvent()

    data object Favorite : PlaylistUIEvent()

    data object Download : PlaylistUIEvent()
}

enum class ListState {
    IDLE,
    LOADING,
    PAGINATING,
    ERROR,
    PAGINATION_EXHAUST,
}