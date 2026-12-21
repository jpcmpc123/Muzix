package com.maxrave.simpmusic.viewModel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.LazyPagingItems
import androidx.paging.filter
import androidx.paging.insertFooterItem
import com.maxrave.common.ASC
import com.maxrave.common.CUSTOM_ORDER
import com.maxrave.common.Config
import com.maxrave.common.DESC
import com.maxrave.common.LOCAL_PLAYLIST_ID
import com.maxrave.common.TITLE
import com.maxrave.data.db.Converters
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.DownloadState.STATE_DOWNLOADED
import com.maxrave.domain.data.entities.DownloadState.STATE_DOWNLOADING
import com.maxrave.domain.data.entities.DownloadState.STATE_NOT_DOWNLOADED
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.PairSongLocalPlaylist
import com.maxrave.domain.data.entities.SetVideoIdEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.mediaservice.handler.DownloadHandler
import com.maxrave.domain.mediaservice.handler.PlaylistType
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.FilterState
import com.maxrave.domain.utils.LocalResource
import com.maxrave.domain.utils.Resource
import com.maxrave.domain.utils.collectLatestResource
import com.maxrave.domain.utils.collectResource
import com.maxrave.domain.utils.isLive
import com.maxrave.domain.utils.toArrayListTrack
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import com.maxrave.logger.LogLevel
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.pagination.PagingActions
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.maxrave.simpmusic.download.CollectionDownloadCoordinator
import com.maxrave.simpmusic.download.CollectionKey
import com.maxrave.simpmusic.download.CollectionKind
import kotlinx.datetime.LocalDateTime
import org.koin.core.component.inject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.add_to_queue
import simpmusic.composeapp.generated.resources.added_to_playlist
import simpmusic.composeapp.generated.resources.added_to_queue
import simpmusic.composeapp.generated.resources.added_to_youtube_playlist
import simpmusic.composeapp.generated.resources.can_t_add_to_youtube_playlist
import simpmusic.composeapp.generated.resources.can_t_delete_from_youtube_playlist
import simpmusic.composeapp.generated.resources.delete
import simpmusic.composeapp.generated.resources.delete_song_from_playlist
import simpmusic.composeapp.generated.resources.download_collection_failed_toast
import simpmusic.composeapp.generated.resources.download_collection_partial_toast
import simpmusic.composeapp.generated.resources.downloading
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.playlist
import simpmusic.composeapp.generated.resources.playlist_is_empty
import simpmusic.composeapp.generated.resources.removed_download
import simpmusic.composeapp.generated.resources.removed_from_YouTube_playlist
import simpmusic.composeapp.generated.resources.suggest
import simpmusic.composeapp.generated.resources.synced
import simpmusic.composeapp.generated.resources.syncing
import simpmusic.composeapp.generated.resources.unsynced
import simpmusic.composeapp.generated.resources.unsyncing
import simpmusic.composeapp.generated.resources.updated
import simpmusic.composeapp.generated.resources.updated_to_youtube_playlist
import simpmusic.composeapp.generated.resources.updating

class LocalPlaylistViewModel(
    private val dataStoreManager: DataStoreManager,
    private val songRepository: SongRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
) : BaseViewModel() {
    private val converter = Converters()
    private val downloadUtils: DownloadHandler by inject<DownloadHandler>()
    private val playlistRepository: PlaylistRepository by inject<PlaylistRepository>()
    private val collectionDownloadCoordinator: CollectionDownloadCoordinator by inject()

    private var _offset: MutableStateFlow<Int> = MutableStateFlow(0)
    val offset: StateFlow<Int> = _offset

    fun setOffset(offset: Int) {
        _offset.value = offset
    }

    var loading: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private val _relatedPlaylists = MutableStateFlow<List<PlaylistsResult>>(emptyList())
    val relatedPlaylists: StateFlow<List<PlaylistsResult>> = _relatedPlaylists.asStateFlow()

    private val _addingSuggestionIds = MutableStateFlow<Set<String>>(emptySet())
    val addingSuggestionIds: StateFlow<Set<String>> = _addingSuggestionIds.asStateFlow()

    private var extrasJob: Job? = null

    private val _uiState: MutableStateFlow<LocalPlaylistState> = MutableStateFlow(LocalPlaylistState.initial())
    val uiState: StateFlow<LocalPlaylistState> get() = _uiState

    private fun setFilter(filterState: FilterState) {
        _uiState.update {
            it.copy(
                filterState = filterState,
            )
        }
    }

    fun setBrush(brush: List<Color>) {
        _uiState.update {
            it.copy(
                colors = brush,
            )
        }
    }

    private var newUpdateJob: Job? = null

    init {
        viewModelScope.launch {
            setFilter(
                when (dataStoreManager.localPlaylistFilter.first()) {
                    DataStoreManager.LOCAL_PLAYLIST_FILTER_OLDER_FIRST -> FilterState.OlderFirst
                    DataStoreManager.LOCAL_PLAYLIST_FILTER_NEWER_FIRST -> FilterState.NewerFirst
                    DataStoreManager.LOCAL_PLAYLIST_FILTER_TITLE -> FilterState.Title
                    DataStoreManager.LOCAL_PLAYLIST_FILTER_CUSTOM_ORDER -> FilterState.CustomOrder
                    else -> FilterState.OlderFirst
                },
            )
            val completionJob =
                launch {
                    collectionDownloadCoordinator.completionEvents.collect { notice ->
                        if (notice.key.kind != CollectionKind.LOCAL_PLAYLIST) return@collect
                        if (notice.key.id != uiState.value.id.toString()) return@collect
                        val targetState =
                            if (notice.succeeded) STATE_DOWNLOADED else STATE_NOT_DOWNLOADED
                        _uiState.update { it.copy(downloadState = targetState) }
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
            val listTrackStringJob =
                launch {
                    uiState
                        .map { it.downloadState }
                        .distinctUntilChanged()
                        .collectLatest { downloadState ->
                            if (downloadState == STATE_DOWNLOADED || downloadState == STATE_DOWNLOADING) {
                                newUpdateJob?.cancel()
                                newUpdateJob =
                                    launch(Dispatchers.IO) {
                                        localPlaylistRepository
                                            .listTrackFlow(uiState.value.id)
                                            .distinctUntilChanged()
                                            .collectLatest { list ->
                                                delay(500)
                                                val key = CollectionKey(CollectionKind.LOCAL_PLAYLIST, uiState.value.id.toString())
                                                if (key in collectionDownloadCoordinator.activeCollections.value) {
                                                    return@collectLatest
                                                }
                                                val currentList = uiState.value.trackCount
                                                val newList = list.size
                                                log("newList: $list")
                                                log("currentList: $currentList, newList: $newList")
                                                if (newList > currentList) {
                                                    updatePlaylistState(uiState.value.id, refresh = true)
                                                }
                                                delay(500)
                                                val fullTracks = localPlaylistRepository.getFullPlaylistTracks(id = uiState.value.id)
                                                val playableTracks =
                                                    fullTracks.filterNot {
                                                        it.isUnavailable || it.isLive
                                                    }
                                                val notDownloadedList =
                                                    playableTracks
                                                        .filter {
                                                            it.downloadState != STATE_DOWNLOADED &&
                                                                !collectionDownloadCoordinator.isTrackFailedInSession(it.videoId)
                                                        }.map { it.videoId }
                                                val downloadedCount = playableTracks.count { it.downloadState == STATE_DOWNLOADED }
                                                if (fullTracks.isEmpty() || playableTracks.isEmpty()) {
                                                    updatePlaylistDownloadState(uiState.value.id, STATE_NOT_DOWNLOADED)
                                                } else if (notDownloadedList.isEmpty() && downloadedCount > 0 &&
                                                    downloadState != STATE_DOWNLOADED
                                                ) {
                                                    updatePlaylistDownloadState(uiState.value.id, STATE_DOWNLOADED)
                                                } else if (
                                                    playableTracks.any { it.downloadState == STATE_DOWNLOADING } &&
                                                    notDownloadedList.isNotEmpty() &&
                                                    downloadState != STATE_DOWNLOADING
                                                ) {
                                                    updatePlaylistDownloadState(uiState.value.id, STATE_DOWNLOADING)
                                                } else if (notDownloadedList.isNotEmpty()) {
                                                    val tracksToDownload =
                                                        playableTracks
                                                            .filter { it.videoId in notDownloadedList }
                                                            .map { it.toTrack() }
                                                    _uiState.update { it.copy(downloadState = STATE_DOWNLOADING) }
                                                    collectionDownloadCoordinator.downloadLocalPlaylist(
                                                        uiState.value.id,
                                                        uiState.value.title,
                                                        tracksToDownload,
                                                    )
                                                }
                                            }
                                    }
                            }
                        }
                }
            val resetSuggestions =
                launch {
                    uiState
                        .map {
                            it.id
                        }.distinctUntilChanged()
                        .collectLatest {
                            _uiState.update {
                                it.copy(
                                    suggestions = null,
                                )
                            }
                        }
                }
            completionJob.join()
            listTrackStringJob.join()
            resetSuggestions.join()
        }
    }

    private val _tracksPagingState: MutableStateFlow<PagingData<Pair<SongEntity, PairSongLocalPlaylist>>> =
        MutableStateFlow(
            PagingData.empty(),
        )
    val tracksPagingState: StateFlow<PagingData<Pair<SongEntity, PairSongLocalPlaylist>>> get() = _tracksPagingState

    private val _searchQuery: MutableStateFlow<String> = MutableStateFlow("")
    val searchQuery: StateFlow<String> get() = _searchQuery

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * Results for the search box, entirely separate from [tracksPagingState].
     *
     * Deliberately not a filter over the paged list: PagingData.filter only sees pages already
     * loaded, so on a long playlist a track would be findable or not depending on how far the
     * user had scrolled. This queries the database instead and returns a plain list.
     *
     * Below two characters it emits nothing — a single letter matches most of a playlist, which
     * is neither useful to read nor cheap to fetch.
     */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<Pair<SongEntity, PairSongLocalPlaylist>>> =
        _searchQuery
            .debounce(250)
            .distinctUntilChanged()
            .flatMapLatest { raw ->
                val query = raw.trim()
                if (query.length < 2) {
                    flowOf(emptyList())
                } else {
                    localPlaylistRepository.searchTracks(uiState.value.id, query)
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val lazyTrackPagingItems: MutableStateFlow<LazyPagingItems<Pair<SongEntity, PairSongLocalPlaylist>>?> = MutableStateFlow(null)

    fun setLazyTrackPagingItems(lazyPagingItems: LazyPagingItems<Pair<SongEntity, PairSongLocalPlaylist>>) {
        lazyTrackPagingItems.value = lazyPagingItems
        Logger.d(tag, "setLazyTrackPagingItems: ${lazyTrackPagingItems.value?.itemCount}")
    }

    private val modifications = MutableStateFlow<List<PagingActions<Pair<SongEntity, PairSongLocalPlaylist>>>>(emptyList())
    private var pagingCollectJob: Job? = null
    private var updateStateJob: Job? = null

    private fun getTracksPagingState(
        id: Long,
        filterState: FilterState,
    ) {
        pagingCollectJob?.cancel()
        pagingCollectJob =
            viewModelScope.launch {
                Logger.w("LocalPlaylistViewModel", "getTracksPagingState: ${uiState.value}")
                modifications.value = listOf()
                localPlaylistRepository
                    .getTracksPaging(
                        id,
                        filterState,
                    ).distinctUntilChanged()
                    .cachedIn(viewModelScope)
                    .combine(modifications) { pagingData, modifications ->
                        modifications.fold(pagingData) { data, actions ->
                            applyActions(data, actions)
                        }
                    }.collect {
                        _tracksPagingState.value = it
                    }
            }
    }

    private fun applyActions(
        pagingData: PagingData<Pair<SongEntity, PairSongLocalPlaylist>>,
        actions: PagingActions<Pair<SongEntity, PairSongLocalPlaylist>>,
    ): PagingData<Pair<SongEntity, PairSongLocalPlaylist>> =
        when (actions) {
            is PagingActions.Insert -> {
                val loadState = lazyTrackPagingItems.value?.loadState
                val list =
                    lazyTrackPagingItems.value
                        ?.itemSnapshotList
                        ?.toList()
                        ?.filterNotNull()
                        ?.map { it.first.videoId }
                        ?: emptyList()
                Logger.w(tag, "applyActions: $loadState")
                if (loadState?.refresh is LoadState.NotLoading &&
                    loadState.append is LoadState.NotLoading &&
                    !list.contains(actions.item.first.videoId)
                ) {
                    pagingData
                        .insertFooterItem(item = actions.item)
                } else {
                    pagingData
                }
            }

            is PagingActions.Remove -> {
                pagingData.filter {
                    actions.item.first.videoId != it.first.videoId
                }
            }
        }

    private fun onApplyActions(actions: PagingActions<Pair<SongEntity, PairSongLocalPlaylist>>) {
        modifications.value += actions
    }

    fun getSuggestions(playlistId: Long) {
        loading.value = true
        viewModelScope.launch {
            localPlaylistRepository.getSuggestionsTrackForPlaylist(playlistId).collectLatestResource(
                onSuccess = { res ->
                    val reloadParams = res?.first
                    val songs = res?.second
                    if (reloadParams != null && songs != null) {
                        _uiState.update {
                            it.copy(
                                suggestions =
                                    LocalPlaylistState.SuggestionSongs(
                                        reloadParams = reloadParams,
                                        songs = songs,
                                    ),
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                suggestions = null,
                            )
                        }
                    }
                    loading.value = false
                },
                onError = { e ->
                    makeToast(e)
                    loading.value = false
                    _uiState.update {
                        it.copy(
                            suggestions = null,
                        )
                    }
                },
            )
        }
    }

    fun reloadSuggestion() {
        loading.value = true
        viewModelScope.launch {
            val param = uiState.value.suggestions?.reloadParams
            if (param != null) {
                localPlaylistRepository.reloadSuggestionPlaylist(param).collectLatestResource(
                    onSuccess = { res ->
                        val reloadParams = res?.first
                        val songs = res?.second
                        if (reloadParams != null && songs != null) {
                            _uiState.update {
                                it.copy(
                                    suggestions =
                                        LocalPlaylistState.SuggestionSongs(
                                            reloadParams = reloadParams,
                                            songs = songs,
                                        ),
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    suggestions = null,
                                )
                            }
                        }
                        loading.value = false
                    },
                    onError = {
                        _uiState.update { it.copy(suggestions = null) }
                        makeToast(getString(Res.string.error))
                        loading.value = false
                    },
                )
            }
        }
    }

    fun updatePlaylistDownloadState(
        id: Long,
        state: Int,
    ) {
        viewModelScope.launch {
            localPlaylistRepository
                .updateDownloadState(
                    id,
                    state,
                    getString(Res.string.updated),
                ).collectLatestResource(
                    onSuccess = { mess ->
                        Logger.d(tag, "updatePlaylistDownloadState: $mess")
                        _uiState.update {
                            it.copy(
                                downloadState = state,
                            )
                        }
                    },
                )
        }
    }

    val listJob: MutableStateFlow<ArrayList<SongEntity>> = MutableStateFlow(arrayListOf())

//        var downloadState: StateFlow<List<Download?>>
//        viewModelScope.launch {
//            downloadState = downloadUtils.getAllDownloads().stateIn(viewModelScope)
//            downloadState.collectLatest { down ->
//                if (down.isNotEmpty()){
//                    var count = 0
//                    down.forEach { downloadItem ->
//                        if (downloadItem?.state == Download.STATE_COMPLETED) {
//                            count++
//                        }
//                        else if (downloadItem?.state == Download.STATE_FAILED) {
//                            updatePlaylistDownloadState(id, DownloadState.STATE_DOWNLOADING)
//                        }
//                    }
//                    if (count == down.size) {
//                        mainRepository.getLocalPlaylist(id).collect{ playlist ->
//                            mainRepository.getSongsByListVideoId(playlist.tracks!!).collect{ tracks ->
//                                tracks.forEach { track ->
//                                    if (track.downloadState != DownloadState.STATE_DOWNLOADED) {
//                                        mainRepository.updateDownloadState(track.videoId, DownloadState.STATE_NOT_DOWNLOADED)
//                                        Toast.makeText(getApplication(), "Download Failed", Toast.LENGTH_SHORT).show()
//                                    }
//                                }
//                            }
//                        }
//                        Logger.d("Check Downloaded", "Downloaded")
//                        updatePlaylistDownloadState(id, DownloadState.STATE_DOWNLOADED)
//                        Toast.makeText(getApplication(), "Download Completed", Toast.LENGTH_SHORT).show()
//                    }
//                    else {
//                        updatePlaylistDownloadState(id, DownloadState.STATE_DOWNLOADING)
//                    }
//                }
//                else {
//                    updatePlaylistDownloadState(id, DownloadState.STATE_NOT_DOWNLOADED)
//                }
//            }
//        }
//    }

    fun updatePlaylistTitle(
        title: String,
        id: Long,
    ) {
        viewModelScope.launch {
            showLoadingDialog(message = getString(Res.string.updating))
            localPlaylistRepository
                .updateTitleLocalPlaylist(
                    id,
                    title,
                    getString(Res.string.updated),
                    getString(Res.string.updated_to_youtube_playlist),
                    getString(Res.string.error),
                ).collectResource(
                    onSuccess = {
                        makeToast(it)
                        updatePlaylistState(id)
                        hideLoadingDialog()
                    },
                    onError = {
                        makeToast(it)
                        hideLoadingDialog()
                    },
                )
        }
    }

    fun deletePlaylist(id: Long) {
        showLoadingDialog(message = getString(Res.string.delete))
        viewModelScope.launch {
            _uiState.value = LocalPlaylistState.initial()
            localPlaylistRepository
                .deleteLocalPlaylist(id, getString(Res.string.delete))
                .collectLatestResource(
                    onSuccess = {
                        makeToast(it)
                        hideLoadingDialog()
                    },
                    onError = {
                        makeToast(it)
                        hideLoadingDialog()
                    },
                )
        }
    }

    fun updatePlaylistThumbnail(
        uri: String,
        id: Long,
    ) {
        showLoadingDialog(message = getString(Res.string.updating))
        viewModelScope.launch {
            localPlaylistRepository
                .updateThumbnailLocalPlaylist(id, uri, getString(Res.string.updated))
                .collectResource(
                    onSuccess = {
                        makeToast(it)
                        updatePlaylistState(id)
                        hideLoadingDialog()
                    },
                    onError = {
                        makeToast(it)
                        hideLoadingDialog()
                    },
                )
        }
    }

    fun deleteItem(
        id: Long,
        song: SongEntity,
    ) {
        viewModelScope.launch {
            val pair = localPlaylistRepository.getPlaylistPairOfSong(id, song.videoId).lastOrNull() ?: return@launch
            localPlaylistRepository
                .removeTrackFromLocalPlaylist(
                    id,
                    song,
                    getString(Res.string.delete_song_from_playlist),
                    getString(Res.string.removed_from_YouTube_playlist),
                    getString(Res.string.can_t_delete_from_youtube_playlist),
                ).collectLatestResource(
                    onSuccess = {
                        makeToast(it)
                        onApplyActions(PagingActions.Remove(song to pair))
                        updatePlaylistState(id)
                    },
                    onError = {
                        makeToast(it)
                    },
                )
        }
    }

    /**
     * Mirrors the download state of [listJob] onto the playlist while the batch runs.
     *
     * A missing entry in `downloadTask` means "nothing reported yet", which is NOT the same as
     * "finished and not downloaded" — collapsing the two into a trailing `else` is what pinned
     * every playlist to STATE_NOT_DOWNLOADED whenever the map had not been populated. An
     * unresolved batch therefore leaves the current state alone instead of overwriting it.
     *
     * The repository write also has to happen OUTSIDE `_uiState.update`: that helper is a
     * compare-and-set retry loop, so a lambda with a suspending side effect in it can run more
     * than once per emission and issue duplicate writes.
     */
    fun downloadFullPlaylistState(
        id: Long,
        listJob: List<String>,
    ) {
        if (listJob.isEmpty()) return
        viewModelScope.launch {
            downloadUtils.downloadTask.collect { download ->
                val states = listJob.map { download[it] }
                val resolved =
                    when {
                        // Checked before completeness: one track actively downloading is enough
                        // to call the playlist downloading, even if the rest are still unreported.
                        states.any { it == STATE_DOWNLOADING } -> STATE_DOWNLOADING
                        states.all { it == STATE_DOWNLOADED } -> STATE_DOWNLOADED
                        states.any { it == null } -> null
                        else -> STATE_NOT_DOWNLOADED
                    }
                if (resolved == null || resolved == uiState.value.downloadState) return@collect
                localPlaylistRepository.updateLocalPlaylistDownloadState(resolved, id)
                _uiState.update { it.copy(downloadState = resolved) }
            }
        }
    }

    private var _listSetVideoId: MutableStateFlow<List<SetVideoIdEntity>?> =
        MutableStateFlow(null)
    val listSetVideoId: StateFlow<List<SetVideoIdEntity>?> = _listSetVideoId

    fun getSetVideoId(youtubePlaylistId: String) {
        viewModelScope.launch {
            localPlaylistRepository.getYouTubeSetVideoId(youtubePlaylistId).collect {
                _listSetVideoId.value = it
            }
        }
    }

    fun syncPlaylistWithYouTubePlaylist(id: Long) {
        makeToast(getString(Res.string.syncing))
        showLoadingDialog(message = getString(Res.string.syncing))
        viewModelScope.launch {
            localPlaylistRepository
                .syncLocalPlaylistToYouTubePlaylist(id, getString(Res.string.synced), getString(Res.string.error))
                .collectLatestResource(
                    onSuccess = { ytId ->
                        _uiState.update {
                            it.copy(
                                syncState = LocalPlaylistEntity.YouTubeSyncState.Synced,
                                ytPlaylistId = ytId,
                            )
                        }
                        makeToast(getString(Res.string.synced))
                        hideLoadingDialog()
                    },
                    onError = {
                        makeToast(it)
                        updateLocalPlaylistSyncState(id, LocalPlaylistEntity.YouTubeSyncState.NotSynced)
                        hideLoadingDialog()
                    },
                )
//            mainRepository.createYouTubePlaylist(playlist).collect {
//                if (it != null) {
//                    val ytId = "VL$it"
//                    mainRepository.updateLocalPlaylistYouTubePlaylistId(playlist.id, ytId)
//                    mainRepository.updateLocalPlaylistYouTubePlaylistSynced(playlist.id, 1)
//                    mainRepository.getLocalPlaylistByYoutubePlaylistId(ytId).collect { yt ->
//                        if (yt != null) {
//                            mainRepository.updateLocalPlaylistYouTubePlaylistSyncState(
//                                yt.id,
//                                LocalPlaylistEntity.YouTubeSyncState.Synced,
//                            )
//                            mainRepository.getLocalPlaylist(playlist.id).collect { last ->
//                                _localPlaylist.emit(last)
//                                Toast
//                                    .makeText(
//                                        application,
//                                        application.getString(Res.string.synced),
//                                        Toast.LENGTH_SHORT,
//                                    ).show()
//                            }
//                        }
//                    }
//                } else {
//                    Toast
//                        .makeText(
//                            application,
//                            application.getString(Res.string.error),
//                            Toast.LENGTH_SHORT,
//                        ).show()
//                }
//            }
        }
    }

    private fun updateLocalPlaylistSyncState(
        id: Long,
        syncState: Int,
        ytId: String? = null,
    ) {
        showLoadingDialog()
        viewModelScope.launch {
            localPlaylistRepository
                .updateSyncState(id, syncState, getString(Res.string.synced))
                .collectLatestResource(
                    onSuccess = { mess ->
                        makeToast(mess)
                        _uiState.update {
                            it.copy(
                                syncState = syncState,
                            )
                        }
                        hideLoadingDialog()
                    },
                    onError = {
                        makeToast(it)
                        hideLoadingDialog()
                    },
                )
            if (ytId != null) {
                localPlaylistRepository
                    .updateYouTubePlaylistId(id, ytId, getString(Res.string.updated))
                    .collectLatestResource(
                        onSuccess = { mess ->
                            Logger.d(tag, "updateLocalPlaylistSyncState: $mess")
                            _uiState.update {
                                it.copy(
                                    ytPlaylistId = ytId,
                                )
                            }
                        },
                    )
            }
        }
    }

    fun unsyncPlaylistWithYouTubePlaylist(id: Long) {
        makeToast(getString(Res.string.unsyncing))
        showLoadingDialog(message = getString(Res.string.unsyncing))
        viewModelScope.launch {
            localPlaylistRepository
                .unsyncLocalPlaylist(id, getString(Res.string.unsynced))
                .collectLatestResource(
                    onSuccess = { mess ->
                        makeToast(mess)
                        _uiState.update {
                            it.copy(
                                syncState = LocalPlaylistEntity.YouTubeSyncState.NotSynced,
                                ytPlaylistId = null,
                            )
                        }
                        hideLoadingDialog()
                    },
                    onError = {
                        makeToast(it)
                        hideLoadingDialog()
                    },
                )
        }
    }

    fun updateListTrackSynced(id: Long) {
        makeToast(getString(Res.string.syncing))
        showLoadingDialog(message = getString(Res.string.syncing))
        viewModelScope.launch {
            localPlaylistRepository.updateListTrackSynced(id).collectLatest { done ->
                if (done) {
                    makeToast(getString(Res.string.updated))
                    updatePlaylistState(id, refresh = true)
                }
                hideLoadingDialog()
            }
        }
    }

    fun loadYouTubeExtras(
        ytPlaylistId: String,
        includeSuggestions: Boolean = true,
    ) {
        val bareId = ytPlaylistId.removePrefix("VL")
        extrasJob?.cancel()
        val needsSuggestions = includeSuggestions && _uiState.value.suggestions == null
        if (!needsSuggestions && _relatedPlaylists.value.isNotEmpty()) return
        extrasJob =
            viewModelScope.launch {
                if (needsSuggestions) loading.value = true
                try {
                    playlistRepository.getPlaylistExtras(bareId).collectLatest { res ->
                        if (res is Resource.Success && res.data != null) {
                            val extras = res.data!!
                            _relatedPlaylists.value = extras.relatedPlaylists
                            if (includeSuggestions &&
                                _uiState.value.suggestions == null &&
                                !extras.reloadParams.isNullOrEmpty() &&
                                extras.suggestions.isNotEmpty()
                            ) {
                                val resolvedReloadParams = extras.reloadParams ?: return@collectLatest
                                _uiState.update {
                                    it.copy(
                                        suggestions =
                                            LocalPlaylistState.SuggestionSongs(
                                                reloadParams = resolvedReloadParams,
                                                songs = extras.suggestions,
                                            ),
                                    )
                                }
                            }
                        }
                    }
                } finally {
                    if (needsSuggestions) loading.value = false
                }
            }
    }

    fun removeListSuggestion() {
        extrasJob?.cancel()
        _relatedPlaylists.value = emptyList()
        _uiState.update { it.copy(suggestions = null) }
    }

    suspend fun addTrackFromSearch(track: Track): Boolean {
        val id = _uiState.value.id
        var added = false
        var toastMsg: String? = null
        localPlaylistRepository
            .addTrackToLocalPlaylist(
                id,
                track.toSongEntity(),
                getString(Res.string.added_to_playlist),
                getString(Res.string.added_to_youtube_playlist),
                getString(Res.string.can_t_add_to_youtube_playlist),
            ).firstOrNull { it !is LocalResource.Loading<*> }
            ?.let { res ->
                when (res) {
                    is LocalResource.Success -> {
                        added = true
                        toastMsg = res.data
                    }
                    is LocalResource.Error -> toastMsg = res.message
                    else -> Unit
                }
            }
        if (added) {
            localPlaylistRepository.getPlaylistPairOfSong(id, track.videoId).lastOrNull()?.let { pair ->
                onApplyActions(PagingActions.Insert(track.toSongEntity() to pair))
            }
            _uiState.update { state ->
                state.copy(
                    suggestions =
                        state.suggestions?.copy(
                            songs = state.suggestions.songs.filterNot { it.videoId == track.videoId },
                        ),
                )
            }
        }
        toastMsg?.let { makeToast(it) }
        return added
    }

    fun addSuggestTrackToListTrack(track: Track) {
        if (track.videoId in _addingSuggestionIds.value) return
        viewModelScope.launch {
            _addingSuggestionIds.update { it + track.videoId }
            _uiState.update { state ->
                state.copy(
                    suggestions =
                        state.suggestions?.copy(
                            songs = state.suggestions.songs.filter { it.videoId != track.videoId },
                        ),
                )
            }
            try {
                _uiState.value.id.let { id ->
                    localPlaylistRepository
                        .addTrackToLocalPlaylist(
                            id,
                            track.toSongEntity(),
                            getString(Res.string.added_to_playlist),
                            getString(Res.string.added_to_youtube_playlist),
                            getString(Res.string.can_t_add_to_youtube_playlist),
                        ).collectLatestResource(
                            onSuccess = {
                                makeToast(it)
                                viewModelScope.launch {
                                    localPlaylistRepository.getPlaylistPairOfSong(id, track.videoId).lastOrNull()?.let { pair ->
                                        // Add to UI
                                        onApplyActions(PagingActions.Insert(track.toSongEntity() to pair))
                                    }
                                }
                            },
                            onError = {
                                makeToast(it)
                            },
                        )
                }
            } finally {
                _addingSuggestionIds.update { it - track.videoId }
            }
        }
    }

    fun onUIEvent(ev: LocalPlaylistUIEvent) {
        when (ev) {
            is LocalPlaylistUIEvent.ChangeFilter -> {
                viewModelScope.launch {
                    dataStoreManager.setLocalPlaylistFilter(
                        when (ev.filterState) {
                            FilterState.OlderFirst -> DataStoreManager.LOCAL_PLAYLIST_FILTER_OLDER_FIRST
                            FilterState.NewerFirst -> DataStoreManager.LOCAL_PLAYLIST_FILTER_NEWER_FIRST
                            FilterState.Title -> DataStoreManager.LOCAL_PLAYLIST_FILTER_TITLE
                            FilterState.CustomOrder -> DataStoreManager.LOCAL_PLAYLIST_FILTER_CUSTOM_ORDER
                        },
                    )
                }
                setFilter(ev.filterState)
                Logger.w("PlaylistScreen", "new filterState: ${ev.filterState}")
                getTracksPagingState(uiState.value.id, ev.filterState)
            }

            is LocalPlaylistUIEvent.ItemClick -> {
                val loadedList = lazyTrackPagingItems.value?.itemSnapshotList?.toList() ?: return
                val clickedSong = loadedList.find { it?.first?.videoId == ev.videoId }?.first ?: return

                setQueueData(
                    QueueData.Data(
                        listTracks = loadedList.mapNotNull { it?.first }.toArrayListTrack(),
                        firstPlayedTrack = clickedSong.toTrack(),
                        playlistId = LOCAL_PLAYLIST_ID + uiState.value.id,
                        playlistName = "${
                            getString(
                                Res.string.playlist,
                            )
                        } \"${uiState.value.title}\"",
                        playlistType = PlaylistType.LOCAL_PLAYLIST,
                        continuation =
                            if (offset.value > 0) {
                                when (uiState.value.filterState) {
                                    FilterState.OlderFirst -> {
                                        ASC + converter.dateToTimestamp(loadedList.lastOrNull()?.second?.inPlaylist)
                                    }

                                    FilterState.NewerFirst -> {
                                        DESC + converter.dateToTimestamp(loadedList.lastOrNull()?.second?.inPlaylist)
                                    }

                                    FilterState.CustomOrder -> {
                                        CUSTOM_ORDER + offset.value.toString()
                                    }

                                    FilterState.Title -> {
                                        TITLE + offset.value.toString()
                                    }
                                }
                            } else {
                                null
                            },
                    ),
                )
                loadMediaItem(
                    clickedSong,
                    Config.PLAYLIST_CLICK,
                    loadedList.map { it?.first }.indexOf(clickedSong),
                )
            }

            is LocalPlaylistUIEvent.SuggestionsItemClick -> {
                val suggestionsList = uiState.value.suggestions?.songs ?: return
                val clickedSong = suggestionsList.find { it.videoId == ev.videoId } ?: return
                val clickedIndex = suggestionsList.indexOfFirst { it.videoId == clickedSong.videoId }.coerceAtLeast(0)

                setQueueData(
                    QueueData.Data(
                        listTracks = suggestionsList.toCollection(ArrayList()),
                        firstPlayedTrack = clickedSong,
                        playlistId = null,
                        playlistName = "${
                            getString(
                                Res.string.playlist,
                            )
                        } \"${uiState.value.title}\" ${
                            getString(Res.string.suggest)
                        }",
                        playlistType = PlaylistType.PLAYLIST,
                        continuation = null,
                    ),
                )
                loadMediaItem(
                    clickedSong,
                    Config.PLAYLIST_CLICK,
                    clickedIndex,
                )
            }

            is LocalPlaylistUIEvent.PlayClick -> {
                val loadedList =
                    lazyTrackPagingItems.value?.itemSnapshotList?.toList() ?: run {
                        makeToast(getString(Res.string.playlist_is_empty))
                        return
                    }

                val firstPlayTrack = loadedList.firstOrNull()?.first?.toTrack()
                setQueueData(
                    QueueData.Data(
                        listTracks = loadedList.mapNotNull { it?.first }.toArrayListTrack(),
                        firstPlayedTrack = firstPlayTrack,
                        playlistId = LOCAL_PLAYLIST_ID + uiState.value.id,
                        playlistName = "${
                            getString(
                                Res.string.playlist,
                            )
                        } \"${uiState.value.title}\"",
                        playlistType = PlaylistType.LOCAL_PLAYLIST,
                        continuation =
                            if (offset.value > 0) {
                                if (offset.value > 0) {
                                    when (uiState.value.filterState) {
                                        FilterState.OlderFirst -> {
                                            ASC + converter.dateToTimestamp(loadedList.lastOrNull()?.second?.inPlaylist)
                                        }

                                        FilterState.NewerFirst -> {
                                            DESC + converter.dateToTimestamp(loadedList.lastOrNull()?.second?.inPlaylist)
                                        }

                                        FilterState.CustomOrder -> {
                                            CUSTOM_ORDER + offset.value.toString()
                                        }

                                        FilterState.Title -> {
                                            TITLE + offset.value.toString()
                                        }
                                    }
                                } else {
                                    null
                                }
                            } else {
                                null
                            },
                    ),
                )
                loadMediaItem(
                    firstPlayTrack,
                    Config.PLAYLIST_CLICK,
                    0,
                )
            }

            is LocalPlaylistUIEvent.ShuffleClick -> {
                viewModelScope.launch {
                    val listVideoId = localPlaylistRepository.getListTrackVideoId(uiState.value.id)
                    log("ShuffleClick: uiState id ${uiState.value.id}")
                    log("ShuffleClick: $listVideoId")
                    if (listVideoId.isEmpty()) {
                        makeToast(getString(Res.string.playlist_is_empty))
                        return@launch
                    }
                    val random = listVideoId.random()
                    val randomIndex = listVideoId.indexOf(random)
                    val firstPlayedTrack = songRepository.getSongById(random).singleOrNull()?.toTrack() ?: return@launch
                    setQueueData(
                        QueueData.Data(
                            listTracks = arrayListOf(firstPlayedTrack),
                            firstPlayedTrack = firstPlayedTrack,
                            playlistId = LOCAL_PLAYLIST_ID + uiState.value.id,
                            playlistName = "${
                                getString(
                                    Res.string.playlist,
                                )
                            } \"${uiState.value.title}\"",
                            playlistType = PlaylistType.LOCAL_PLAYLIST,
                            continuation = "",
                        ),
                    )
                    shufflePlaylist(randomIndex)
                }
            }
        }
    }

    fun updatePlaylistState(
        id: Long,
        refresh: Boolean = false,
    ) {
        updateStateJob?.cancel()
        if (_uiState.value.id != id) {
            _uiState.value =
                LocalPlaylistState.initial().copy(
                    id = id,
                    filterState = _uiState.value.filterState,
                    loadState = LocalPlaylistState.PlaylistLoadState.Loading,
                )
        }
        updateStateJob =
            viewModelScope.launch {
                localPlaylistRepository.getLocalPlaylist(id).collectLatestResource(
                    onSuccess = { pl ->
                        if (pl != null) {
                            if (refresh) {
                                getTracksPagingState(id, _uiState.value.filterState)
                            }
                            _uiState.update {
                                it.copy(
                                    id = pl.id,
                                    title = pl.title,
                                    thumbnail = pl.thumbnail,
                                    inLibrary = pl.inLibrary,
                                    downloadState = pl.downloadState,
                                    syncState = pl.syncState,
                                    ytPlaylistId = pl.youtubePlaylistId,
                                    trackCount = pl.tracks?.size ?: 0,
                                    loadState = LocalPlaylistState.PlaylistLoadState.Success,
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(loadState = LocalPlaylistState.PlaylistLoadState.Error)
                            }
                        }
                    },
                    onError = {
                        _uiState.update {
                            it.copy(loadState = LocalPlaylistState.PlaylistLoadState.Error)
                        }
                    },
                )
            }
    }

    fun downloadFullPlaylist() {
        viewModelScope.launch {
            val fullTracks = localPlaylistRepository.getFullPlaylistTracks(id = uiState.value.id)
            if (fullTracks.isEmpty()) {
                makeToast(getString(Res.string.playlist_is_empty))
                return@launch
            }
            makeToast(getString(Res.string.downloading))
            _uiState.update { it.copy(downloadState = STATE_DOWNLOADING) }
            collectionDownloadCoordinator.downloadLocalPlaylist(
                localPlaylistId = uiState.value.id,
                title = uiState.value.title,
                tracks = fullTracks.map { it.toTrack() },
            )
        }
    }

    fun cancelPlaylistDownload() {
        val id = uiState.value.id
        collectionDownloadCoordinator.cancelCollectionDownload(CollectionKey(CollectionKind.LOCAL_PLAYLIST, id.toString()))
        _uiState.update { it.copy(downloadState = STATE_NOT_DOWNLOADED) }
    }

    fun removePlaylistDownload() {
        val id = uiState.value.id
        viewModelScope.launch {
            val trackIds = localPlaylistRepository.getFullPlaylistTracks(id).map { it.videoId }
            collectionDownloadCoordinator.removeCollectionDownload(
                CollectionKey(CollectionKind.LOCAL_PLAYLIST, id.toString()),
                trackIds,
            )
            _uiState.update { it.copy(downloadState = STATE_NOT_DOWNLOADED) }
            makeToast(getString(Res.string.removed_download))
        }
    }

    fun addAllToQueue() {
        viewModelScope.launch {
            showLoadingDialog(getString(Res.string.add_to_queue))
            val fullTracks = localPlaylistRepository.getFullPlaylistTracks(id = uiState.value.id)
            if (fullTracks.isNotEmpty()) {
                mediaPlayerHandler.loadMoreCatalog(fullTracks.toArrayListTrack(), true)
                makeToast(getString(Res.string.added_to_queue))
                hideLoadingDialog()
            } else {
                makeToast(getString(Res.string.playlist_is_empty))
                hideLoadingDialog()
            }
        }
    }

    suspend fun changeLocalPlaylistItemPosition(
        from: Int,
        to: Int,
    ) {
        val isSynced =
            uiState.value.syncState == LocalPlaylistEntity.YouTubeSyncState.Synced
        if (isSynced) {
            // Synced playlist: show loading dialog to block user interaction during API call
            showLoadingDialog(message = getString(Res.string.updating))
            localPlaylistRepository
                .moveItemInSyncedPlaylist(
                    playlistId = uiState.value.id,
                    fromIndex = from,
                    toIndex = to,
                ).collectResource(
                    onLoading = {
                        log("changeLocalPlaylistItemPosition (synced): loading")
                    },
                    onSuccess = {
                        log("changeLocalPlaylistItemPosition (synced): success $it")
                        hideLoadingDialog()
                    },
                    onError = { message ->
                        log("changeLocalPlaylistItemPosition (synced): error $message", LogLevel.WARN)
                        makeToast(message ?: getString(Res.string.error))
                        hideLoadingDialog()
                    },
                )
        } else {
            // Unsynced playlist: local only, no loading dialog needed
            localPlaylistRepository
                .moveItemInLocalPlaylist(
                    playlistId = uiState.value.id,
                    fromIndex = from,
                    toIndex = to,
                ).collectResource(
                    onLoading = {
                        log("changeLocalPlaylistItemPosition (local): loading")
                    },
                    onSuccess = {
                        log("changeLocalPlaylistItemPosition (local): success $it")
                    },
                    onError = { message ->
                        log("changeLocalPlaylistItemPosition (local): error $message", LogLevel.WARN)
                        makeToast(message)
                    },
                )
        }
    }
}

sealed class LocalPlaylistUIEvent {
    data class ChangeFilter(
        val filterState: FilterState,
    ) : LocalPlaylistUIEvent()

    data class ItemClick(
        val videoId: String,
    ) : LocalPlaylistUIEvent()

    data class SuggestionsItemClick(
        val videoId: String,
    ) : LocalPlaylistUIEvent()

    data object PlayClick : LocalPlaylistUIEvent()

    data object ShuffleClick : LocalPlaylistUIEvent()
}

data class LocalPlaylistState(
    val id: Long,
    val title: String,
    val thumbnail: String? = null,
    val colors: List<Color> =
        listOf(
            Color.Black,
            Color.Black,
        ),
    val inLibrary: LocalDateTime? = null,
    val downloadState: Int = DownloadState.STATE_NOT_DOWNLOADED,
    val syncState: Int = LocalPlaylistEntity.YouTubeSyncState.NotSynced,
    val ytPlaylistId: String? = null,
    val trackCount: Int = 0,
    val page: Int = 0,
    val isLoadedFull: Boolean = false,
    val loadState: PlaylistLoadState = PlaylistLoadState.Loading,
    val filterState: FilterState = FilterState.OlderFirst,
    val suggestions: SuggestionSongs? = null,
) {
    sealed class SuggestionState {
        data object Loading : SuggestionState()

        data object Error : SuggestionState()

        data class Success(
            val suggestSongs: SuggestionSongs,
        ) : SuggestionState()
    }

    sealed class PlaylistLoadState {
        data object Loading : PlaylistLoadState()

        data object Error : PlaylistLoadState()

        data object Success : PlaylistLoadState()
    }

    data class SuggestionSongs(
        val reloadParams: String,
        val songs: List<Track>,
    )

    companion object {
        fun initial(): LocalPlaylistState =
            LocalPlaylistState(
                id = 0,
                title = "",
                thumbnail = null,
                inLibrary = null,
                downloadState = 0,
                syncState = 0,
                trackCount = 0,
            )
    }
}