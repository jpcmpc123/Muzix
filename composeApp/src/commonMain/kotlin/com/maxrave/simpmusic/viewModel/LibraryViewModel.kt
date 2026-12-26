package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.maxrave.common.Config
import com.maxrave.common.LibraryChipType
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.playlist.DualPlaylistCreationResult
import com.maxrave.domain.data.model.library.LibraryCollectionPreview
import com.maxrave.domain.data.model.library.LibraryOverview
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.type.ChartItem
import com.maxrave.domain.data.type.MonthlyRecapItem
import com.maxrave.domain.data.type.PlaylistType
import com.maxrave.domain.data.type.RecentlyType
import com.maxrave.domain.extension.now
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.AlbumRepository
import com.maxrave.domain.repository.AnalyticsRepository
import com.maxrave.domain.repository.CacheRepository
import com.maxrave.domain.repository.CommonRepository
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.PodcastRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.LocalResource
import com.maxrave.domain.utils.Resource
import com.maxrave.domain.utils.isRadioPlaylistId
import com.maxrave.domain.utils.toTrack
import com.maxrave.simpmusic.expect.isNetworkOnline
import com.maxrave.simpmusic.expect.observeNetworkOnline
import com.maxrave.simpmusic.ui.screen.home.analytics.monthFullNameResource
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.added_local_playlist
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.playlist_created_local_sync_failed
import simpmusic.composeapp.generated.resources.playlist_created_synced
import simpmusic.composeapp.generated.resources.playlist_delete_failed_toast
import simpmusic.composeapp.generated.resources.playlist_deleted_toast
import simpmusic.composeapp.generated.resources.wrapped_recap_month
import simpmusic.composeapp.generated.resources.wrapped_recap_month_year

class LibraryViewModel(
    private val dataStoreManager: DataStoreManager,
    private val analyticsRepository: AnalyticsRepository,
    private val songRepository: SongRepository,
    private val commonRepository: CommonRepository,
    private val playlistRepository: PlaylistRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val albumRepository: AlbumRepository,
    private val podcastRepository: PodcastRepository,
    private val cacheRepository: CacheRepository,
) : BaseViewModel() {
    private val _currentScreen: MutableStateFlow<LibraryChipType> = MutableStateFlow(LibraryChipType.YOUR_LIBRARY)
    val currentScreen: StateFlow<LibraryChipType> get() = _currentScreen.asStateFlow()

    // A chip was picked (a tap, or a deep link) before the one saved last time finished loading.
    private var screenChosen = false
    private val _recentlyAdded: MutableStateFlow<LocalResource<List<RecentlyType>>> =
        MutableStateFlow(LocalResource.Loading())
    val recentlyAdded: StateFlow<LocalResource<List<RecentlyType>>> get() = _recentlyAdded.asStateFlow()

    private val _yourLocalPlaylist: MutableStateFlow<LocalResource<List<LocalPlaylistEntity>>> =
        MutableStateFlow(LocalResource.Loading())
    val yourLocalPlaylist: StateFlow<LocalResource<List<LocalPlaylistEntity>>> get() = _yourLocalPlaylist.asStateFlow()

    private val _youTubePlaylist: MutableStateFlow<LocalResource<List<PlaylistsResult>>> =
        MutableStateFlow(LocalResource.Loading())
    val youTubePlaylist: StateFlow<LocalResource<List<PlaylistsResult>>> get() = _youTubePlaylist.asStateFlow()

    private val _isRefreshingYouTubePlaylists: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isRefreshingYouTubePlaylists: StateFlow<Boolean> get() = _isRefreshingYouTubePlaylists.asStateFlow()

    private val _isCreatingPlaylist: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isCreatingPlaylist: StateFlow<Boolean> get() = _isCreatingPlaylist.asStateFlow()

    private val _libraryLayoutMode: MutableStateFlow<LibraryLayoutMode> = MutableStateFlow(LibraryLayoutMode.LIST)

    /** Rows or a two-column grid for the YouTube playlists in Your library; remembered across launches. */
    val libraryLayoutMode: StateFlow<LibraryLayoutMode> get() = _libraryLayoutMode.asStateFlow()

    private val _librarySortOrder: MutableStateFlow<LibrarySortOrder> = MutableStateFlow(LibrarySortOrder.RECENT_ACTIVITY)
    val librarySortOrder: StateFlow<LibrarySortOrder> get() = _librarySortOrder.asStateFlow()

    val isOffline: StateFlow<Boolean> =
        observeNetworkOnline()
            .map { online -> !online }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), !isNetworkOnline())

    private var autoSwitchedToDownloadsOffline = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val downloadedSongs: StateFlow<List<SongEntity>> =
        songRepository.getDownloadedSongs()
            .mapLatest { it.orEmpty() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var youTubePlaylistJob: Job? = null
    private var syncedYouTubeCookieHash: Int? = null
    private var lastAppliedCookieHash: Int? = null

    private val _youTubeMixForYou: MutableStateFlow<LocalResource<List<PlaylistsResult>>> =
        MutableStateFlow(LocalResource.Loading())
    val youTubeMixForYou: StateFlow<LocalResource<List<PlaylistsResult>>> get() = _youTubeMixForYou.asStateFlow()

    private val _favoritePlaylist: MutableStateFlow<LocalResource<List<PlaylistType>>> =
        MutableStateFlow(LocalResource.Loading())
    val favoritePlaylist: StateFlow<LocalResource<List<PlaylistType>>> get() = _favoritePlaylist.asStateFlow()

    private val _favoritePodcasts: MutableStateFlow<LocalResource<List<PlaylistType>>> =
        MutableStateFlow(LocalResource.Loading())
    val favoritePodcasts: StateFlow<LocalResource<List<PlaylistType>>> get() = _favoritePodcasts.asStateFlow()

    private val _downloadedPlaylist: MutableStateFlow<LocalResource<List<PlaylistType>>> =
        MutableStateFlow(LocalResource.Loading())
    val downloadedPlaylist: StateFlow<LocalResource<List<PlaylistType>>> get() = _downloadedPlaylist.asStateFlow()

    private val _cachedSongs: MutableStateFlow<List<SongEntity>> = MutableStateFlow(emptyList())
    private var downloadedPlaylistJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val standaloneDownloadedSongs: StateFlow<List<SongEntity>> =
        combine(
            downloadedSongs,
            _cachedSongs,
            downloadedPlaylist,
        ) { songs, cached, collections ->
            val downloadedAlbums =
                (collections as? LocalResource.Success)?.data.orEmpty().filterIsInstance<AlbumEntity>()
            val combined = mergeDownloadedAndCachedSongs(songs, cached)
            filterStandaloneDownloadedSongs(combined, downloadedAlbums)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _chartPlaylists: MutableStateFlow<LocalResource<List<ChartItem>>> =
        MutableStateFlow(LocalResource.Loading())
    val chartPlaylists: StateFlow<LocalResource<List<ChartItem>>> get() = _chartPlaylists.asStateFlow()

    private val _listCanvasSong: MutableStateFlow<LocalResource<List<SongEntity>>> =
        MutableStateFlow(LocalResource.Loading())
    val listCanvasSong: StateFlow<LocalResource<List<SongEntity>>> get() = _listCanvasSong.asStateFlow()

    /**
     * The months the Wrapped tab offers a recap for, newest first.
     *
     * A [MonthlyRecapItem] rather than the destination's own
     * [LibraryDynamicPlaylistType.MonthlyRecap]: the tab draws these through the shared
     * `GridLibraryPlaylist`, which renders only [PlaylistType]s, and a tile needs a title and a
     * cover on top of the year and month the destination carries. The destination is rebuilt from
     * the year and month when a tile is tapped.
     */
    private val _monthlyRecaps: MutableStateFlow<LocalResource<List<MonthlyRecapItem>>> =
        MutableStateFlow(LocalResource.Loading())
    val monthlyRecaps: StateFlow<LocalResource<List<MonthlyRecapItem>>> get() = _monthlyRecaps.asStateFlow()

    private val _accountThumbnail: MutableStateFlow<String?> = MutableStateFlow(null)
    val accountThumbnail: StateFlow<String?> get() = _accountThumbnail.asStateFlow()

    /** Counts and newest artwork for the four Your library cards; null until the first read lands. */
    private val _libraryOverview: MutableStateFlow<LibraryOverview?> = MutableStateFlow(null)
    val libraryOverview: StateFlow<LibraryOverview?> get() = _libraryOverview.asStateFlow()

    /**
     * The Cached card's count and newest artwork. Kept apart from [libraryOverview] because the
     * player cache is no table to observe: the screen asks again each time it is shown.
     */
    private val _cachedPreview: MutableStateFlow<LibraryCollectionPreview?> = MutableStateFlow(null)
    val cachedPreview: StateFlow<LibraryCollectionPreview?> get() = _cachedPreview.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val youtubeLoggedIn: StateFlow<Boolean> =
        dataStoreManager.loggedIn
            .mapLatest { it == DataStoreManager.TRUE }
            .stateIn(
                scope = viewModelScope,
                started = kotlinx.coroutines.flow.SharingStarted.Eagerly,
                initialValue = runCatching { getYouTubeLoggedIn() }.getOrDefault(false),
            )

    /**
     * Whether the Wrapped chip has anything behind it.
     *
     * The same setting the Analytics tab follows, read the same way — Wrapped and the recaps are
     * built entirely from `playback_event`, which local tracking is what fills.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val localTrackingEnabled: StateFlow<Boolean> =
        dataStoreManager.localTrackingEnabled
            .mapLatest { it == DataStoreManager.TRUE }
            .stateIn(
                scope = viewModelScope,
                started = kotlinx.coroutines.flow.SharingStarted.Eagerly,
                initialValue = false,
            )

    init {
        viewModelScope.launch {
            _libraryLayoutMode.value = parseLibraryLayoutMode(dataStoreManager.getString(LIBRARY_LAYOUT_MODE_KEY).first())
            dataStoreManager.librarySortOrder.collectLatest { raw ->
                _librarySortOrder.value = parseLibrarySortOrder(raw)
            }
        }
    }

    fun setLibraryLayoutMode(mode: LibraryLayoutMode) {
        _libraryLayoutMode.value = mode
        viewModelScope.launch { dataStoreManager.putString(LIBRARY_LAYOUT_MODE_KEY, mode.storedValue) }
    }

    fun setLibrarySortOrder(order: LibrarySortOrder) {
        _librarySortOrder.value = order
        viewModelScope.launch { dataStoreManager.setLibrarySortOrder(order.storedValue) }
    }

    fun clearFilter() {
        val target =
            if (isOffline.value) {
                LibraryChipType.DOWNLOADED_PLAYLIST
            } else {
                autoSwitchedToDownloadsOffline = false
                LibraryChipType.YOUR_LIBRARY
            }
        setCurrentScreen(target)
    }

    init {
        viewModelScope.launch {
            val currentScreenJob =
                launch {
                    dataStoreManager.getString("library_current_screen").first()?.let { chipType ->
                        LibraryChipType.fromStringValue(chipType)?.let { saved ->
                            val normalized =
                                when (saved) {
                                    LibraryChipType.YOUTUBE_MUSIC_PLAYLIST,
                                    LibraryChipType.YOUTUBE_MIX_FOR_YOU,
                                    LibraryChipType.LOCAL_PLAYLIST -> LibraryChipType.YOUR_LIBRARY
                                    LibraryChipType.DEVICE_AUDIO ->
                                        if (com.maxrave.simpmusic.expect.isDeviceAudioSupported()) saved else LibraryChipType.YOUR_LIBRARY
                                    else -> saved
                                }
                            // The chip picked meanwhile wins over the one saved last time.
                            if (!screenChosen) {
                                val (resolved, autoFlag) =
                                    resolveLibraryTabOnConnectivityChange(
                                        currentTab = normalized,
                                        isOffline = isOffline.value,
                                        autoSwitchedToDownloadsOffline = false,
                                    )
                                autoSwitchedToDownloadsOffline = autoFlag
                                _currentScreen.value = resolved
                            }
                        }
                    }
                }
            val downloadCompletionJob =
                launch {
                    getKoin()
                        .getOrNull<com.maxrave.simpmusic.download.CollectionDownloadCoordinator>()
                        ?.completionEvents
                        ?.collect {
                            getDownloadedPlaylist()
                        }
                }
            val connectivityJob =
                launch {
                    isOffline.collectLatest { offline ->
                        val (nextTab, nextAutoFlag) =
                            resolveLibraryTabOnConnectivityChange(
                                currentTab = _currentScreen.value,
                                isOffline = offline,
                                autoSwitchedToDownloadsOffline = autoSwitchedToDownloadsOffline,
                            )
                        autoSwitchedToDownloadsOffline = nextAutoFlag
                        if (nextTab != _currentScreen.value) {
                            _currentScreen.value = nextTab
                        }
                        if (offline) {
                            getDownloadedPlaylist()
                        } else if (dataStoreManager.loggedIn.first() == DataStoreManager.TRUE) {
                            warmUpYouTubePlaylists(forceRefresh = false)
                        }
                    }
                }
            val sessionJob =
                launch {
                    var lastAppliedLanguage: String? = null
                    combine(
                        dataStoreManager.loggedIn.distinctUntilChanged(),
                        dataStoreManager.cookie.distinctUntilChanged(),
                        dataStoreManager.pageId.distinctUntilChanged(),
                        dataStoreManager.authUser.distinctUntilChanged(),
                        dataStoreManager.language.distinctUntilChanged(),
                    ) { logged, cookie, pageId, authUser, language ->
                        Triple(
                            logged == DataStoreManager.TRUE,
                            computeLibraryPlaylistsCacheHash(cookie, pageId, authUser, language),
                            language,
                        )
                    }.collect { (isLogged, cacheHash, language) ->
                        _accountThumbnail.value = dataStoreManager.getString("AccountThumbUrl").first().takeIf { !it.isNullOrEmpty() }
                        val languageChanged = lastAppliedLanguage != null && lastAppliedLanguage != language
                        lastAppliedLanguage = language
                        if (languageChanged) {
                            syncedYouTubeCookieHash = null
                            dataStoreManager.putString(YT_PLAYLISTS_CACHE_KEY, "")
                            if (_youTubeMixForYou.value is LocalResource.Success) getYouTubeMixedForYou()
                            if (_chartPlaylists.value is LocalResource.Success) getChartPlaylists()
                            if (_monthlyRecaps.value is LocalResource.Success) getMonthlyRecaps()
                            if (_downloadedPlaylist.value is LocalResource.Success) getDownloadedPlaylist()
                            if (_favoritePlaylist.value is LocalResource.Success) getPlaylistFavorite()
                            if (_recentlyAdded.value is LocalResource.Success) getRecentlyAdded()
                        }
                        if (!isLogged) {
                            lastAppliedCookieHash = null
                            syncedYouTubeCookieHash = null
                            youTubePlaylistJob?.cancel()
                            _isRefreshingYouTubePlaylists.value = false
                            _youTubePlaylist.value = LocalResource.Success(emptyList())
                            dataStoreManager.putString(YT_PLAYLISTS_CACHE_KEY, "")
                        } else {
                            if (languageChanged || (lastAppliedCookieHash != null && lastAppliedCookieHash != cacheHash)) {
                                syncedYouTubeCookieHash = null
                                _youTubePlaylist.value = LocalResource.Loading()
                            }
                            lastAppliedCookieHash = cacheHash
                            warmUpYouTubePlaylists(forceRefresh = languageChanged)
                        }
                    }
                }
            currentScreenJob.join()
            connectivityJob.join()
            sessionJob.join()
        }
        viewModelScope.launch {
            commonRepository.getLibraryOverview().collect { _libraryOverview.value = it }
        }
        refreshCachedSongs()
    }

    fun refreshCachedSongs() {
        viewModelScope.launch {
            val songs = runCatching { loadCachedSongs(cacheRepository, songRepository) }.getOrDefault(emptyList())
            _cachedSongs.value = songs
            // The same three the other cards fan out.
            _cachedPreview.value = LibraryCollectionPreview(songs.size, songs.mapNotNull { it.thumbnails }.take(3))
        }
    }

    fun refreshCachedPreview() {
        refreshCachedSongs()
    }

    fun setCurrentScreen(chipType: LibraryChipType) {
        screenChosen = true
        if (!isOffline.value) {
            autoSwitchedToDownloadsOffline = false
        }
        _currentScreen.value = chipType
        if (!isOffline.value || chipType != LibraryChipType.DOWNLOADED_PLAYLIST) {
            viewModelScope.launch {
                dataStoreManager.putString("library_current_screen", chipType.toStringValue())
            }
        }
    }

    fun getRecentlyAdded() {
        viewModelScope.launch {
            commonRepository.getAllRecentData().collectLatest { data ->
                val temp: MutableList<RecentlyType> = mutableListOf()
                temp.addAll(data)
                temp
                    .find {
                        it is PlaylistEntity && it.id.isRadioPlaylistId()
                    }.let {
                        temp.remove(it)
                    }
                temp.removeIf { it is SongEntity && it.inLibrary == Config.REMOVED_SONG_DATE_TIME }
                temp.reverse()
                _recentlyAdded.value = LocalResource.Success(temp.toImmutableList())
            }
        }
    }

    fun warmUpYouTubePlaylists(forceRefresh: Boolean = false) {
        if (!forceRefresh && youTubePlaylistJob?.isActive == true) return
        youTubePlaylistJob?.cancel()
        youTubePlaylistJob =
            viewModelScope.launch {
                val isLogged = dataStoreManager.loggedIn.first() == DataStoreManager.TRUE
                if (!isLogged) {
                    syncedYouTubeCookieHash = null
                    _isRefreshingYouTubePlaylists.value = false
                    _youTubePlaylist.value = LocalResource.Success(emptyList())
                    return@launch
                }
                val cookie = dataStoreManager.cookie.first()
                val pageId = dataStoreManager.pageId.first()
                val authUser = dataStoreManager.authUser.first()
                val language = dataStoreManager.language.first()
                val cookieHash = computeLibraryPlaylistsCacheHash(cookie, pageId, authUser, language)
                val cachedFromDisk =
                    if (!forceRefresh && (_youTubePlaylist.value !is LocalResource.Success || _youTubePlaylist.value.data.isNullOrEmpty())) {
                        decodeYouTubePlaylistsCache(
                            raw = dataStoreManager.getString(YT_PLAYLISTS_CACHE_KEY).first(),
                            expectedAccountHash = cookieHash,
                        )?.also { restored ->
                            _youTubePlaylist.value = LocalResource.Success(restored)
                        }
                    } else {
                        null
                    }
                val hasVisibleData =
                    !_youTubePlaylist.value.data.isNullOrEmpty() || !cachedFromDisk.isNullOrEmpty()
                if (isOffline.value) {
                    if (!hasVisibleData) {
                        _youTubePlaylist.value = LocalResource.Success(emptyList())
                    }
                    _isRefreshingYouTubePlaylists.value = false
                    return@launch
                }
                if (!forceRefresh && syncedYouTubeCookieHash == cookieHash && hasVisibleData) {
                    return@launch
                }
                if (forceRefresh) {
                    _isRefreshingYouTubePlaylists.value = true
                } else if (!hasVisibleData) {
                    _youTubePlaylist.value = LocalResource.Loading()
                }
                try {
                    playlistRepository.getLibraryPlaylist().collect { data ->
                        if (data != null) {
                            syncedYouTubeCookieHash = cookieHash
                            val current = _youTubePlaylist.value.data
                            if (_youTubePlaylist.value !is LocalResource.Success || current != data) {
                                _youTubePlaylist.value = LocalResource.Success(data)
                            }
                            dataStoreManager.putString(
                                YT_PLAYLISTS_CACHE_KEY,
                                encodeYouTubePlaylistsCache(cookieHash, data),
                            )
                            launch {
                                syncExistingPlaylistSummaries(data)
                            }
                        } else if (!hasVisibleData) {
                            _youTubePlaylist.value = LocalResource.Success(emptyList())
                        }
                    }
                } finally {
                    _isRefreshingYouTubePlaylists.value = false
                }
            }
    }

    private suspend fun syncExistingPlaylistSummaries(playlists: List<PlaylistsResult>) {
        for (item in playlists) {
            val bareId = item.browseId.removePrefix("VL")
            val candidateIds =
                linkedSetOf(item.browseId, bareId, "VL$bareId").apply {
                    if (bareId == "LM") {
                        add("LM")
                        add("VLLM")
                    }
                }
            val thumb = item.thumbnails.lastOrNull()?.url.orEmpty()
            for (candidateId in candidateIds) {
                val existing = playlistRepository.getPlaylist(candidateId).firstOrNull() ?: continue
                val thumbChanged =
                    thumb.isNotBlank() &&
                        com.maxrave.simpmusic.utils.artworkIdentityKey(existing.thumbnails) !=
                        com.maxrave.simpmusic.utils.artworkIdentityKey(thumb)
                if (item.title.isNotBlank() && existing.title != item.title ||
                    item.author.isNotBlank() && existing.author != item.author ||
                    thumbChanged
                ) {
                    playlistRepository.updatePlaylistSummary(
                        playlistId = candidateId,
                        title = item.title,
                        author = item.author,
                        thumbnails = if (thumbChanged) thumb else "",
                    )
                }
            }
        }
    }

    fun getYouTubePlaylist() {
        warmUpYouTubePlaylists(forceRefresh = true)
    }

    fun clearYouTubePlaylist() {
        youTubePlaylistJob?.cancel()
        syncedYouTubeCookieHash = null
        _isRefreshingYouTubePlaylists.value = false
        _youTubePlaylist.value = LocalResource.Success(emptyList())
    }

    fun getYouTubeMixedForYou() {
        _youTubeMixForYou.value = LocalResource.Loading()
        viewModelScope.launch {
            playlistRepository.getMixedForYou().collect { data ->
                _youTubeMixForYou.value = LocalResource.Success(data ?: emptyList())
            }
        }
    }

    fun getYouTubeLoggedIn(): Boolean = runBlocking { dataStoreManager.loggedIn.first() } == DataStoreManager.TRUE

    fun getPlaylistFavorite() {
        viewModelScope.launch {
            albumRepository.getLikedAlbums().collect { album ->
                val temp: MutableList<PlaylistType> = mutableListOf()
                temp.addAll(album)
                playlistRepository.getLikedPlaylists().collect { playlist ->
                    temp.addAll(playlist)
                    val sortedList =
                        temp.sortedWith<PlaylistType>(
                            Comparator { p0, p1 ->
                                val timeP0: LocalDateTime? =
                                    when (p0) {
                                        is AlbumEntity -> p0.favoriteAt ?: p0.inLibrary
                                        is PlaylistEntity -> p0.favoriteAt ?: p0.inLibrary
                                        else -> null
                                    }
                                val timeP1: LocalDateTime? =
                                    when (p1) {
                                        is AlbumEntity -> p1.favoriteAt ?: p1.inLibrary
                                        is PlaylistEntity -> p1.favoriteAt ?: p1.inLibrary
                                        else -> null
                                    }
                                if (timeP0 == null || timeP1 == null) {
                                    return@Comparator if (timeP0 == null && timeP1 == null) {
                                        0
                                    } else if (timeP0 == null) {
                                        -1
                                    } else {
                                        1
                                    }
                                }
                                timeP0.compareTo(timeP1) // Sort in descending order by inLibrary time
                            },
                        )
                    _favoritePlaylist.value = LocalResource.Success(sortedList)
                }
            }
        }
    }

    fun getFavoritePodcasts() {
        viewModelScope.launch {
            podcastRepository.getFavoritePodcasts().collectLatest { podcasts ->
                val sortedList = podcasts.sortedByDescending { it.favoriteTime }
                _favoritePodcasts.value = LocalResource.Success(sortedList)
            }
        }
    }

    fun getCanvasSong() {
        _listCanvasSong.value = LocalResource.Loading()
        viewModelScope.launch {
            songRepository.getCanvasSong(max = 5).collect { data ->
                _listCanvasSong.value = LocalResource.Success(data)
            }
        }
    }

    fun getLocalPlaylist() {
        _yourLocalPlaylist.value = LocalResource.Loading()
        viewModelScope.launch {
            localPlaylistRepository.getAllLocalPlaylists().collect { values ->
//                    _listLocalPlaylist.postValue(values)
                _yourLocalPlaylist.value = LocalResource.Success(values.reversed())
            }
        }
    }

    fun getDownloadedPlaylist() {
        refreshCachedSongs()
        downloadedPlaylistJob?.cancel()
        downloadedPlaylistJob =
            viewModelScope.launch {
                combine(
                    playlistRepository.getAllDownloadedPlaylist(),
                    localPlaylistRepository.getAllLocalPlaylists(),
                ) { remoteAndAlbums, localList ->
                    val downloadedLocals =
                        localList.filter { it.downloadState == DownloadState.STATE_DOWNLOADED }
                    val seenIds = HashSet<String>()
                    val merged = ArrayList<PlaylistType>(remoteAndAlbums.size + downloadedLocals.size)
                    remoteAndAlbums.forEach { item ->
                        val key =
                            when (item) {
                                is AlbumEntity -> "album:${item.browseId}"
                                is PlaylistEntity -> "pl:${item.id}"
                                is LocalPlaylistEntity -> "local:${item.id}"
                                else -> "other:${item.hashCode()}"
                            }
                        if (seenIds.add(key)) merged.add(item)
                    }
                    downloadedLocals.forEach { local ->
                        if (seenIds.add("local:${local.id}")) merged.add(local)
                    }
                    merged
                }.collectLatest { values ->
                    _downloadedPlaylist.value = LocalResource.Success(values)
                }
            }
    }

    /**
     * Which of the last twelve months the user actually listened in, and what each tile shows.
     *
     * A month with no plays is left out rather than shown empty: a "Recap March" that opens onto
     * nothing is worse than no row at all. Twelve is a cap, not a quota — a new install shows one
     * row, or none.
     *
     * The count comes first and gates everything after it: twelve `COUNT`s over an indexed
     * timestamp range are cheap, so the months with nothing in them are dropped before anything
     * asks them for a ranking. Only the survivors pay for a cover.
     *
     * Title and cover are resolved here rather than in the tile, which cannot suspend: the title
     * needs a month name out of a string resource with a format argument, and the cover needs a
     * ranking query followed by a song lookup.
     */
    fun getMonthlyRecaps() {
        _monthlyRecaps.value = LocalResource.Loading()
        viewModelScope.launch {
            val today = now().date
            val thisMonth = LocalDate(today.year, today.month, 1)
            val months =
                (0 until MONTHS_OF_RECAP)
                    .map { thisMonth.minus(it, DateTimeUnit.MONTH) }
                    .mapNotNull { firstDay ->
                        val lastDay = firstDay.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
                        val start = firstDay.atTime(0, 0)
                        val end = lastDay.atTime(23, 59, 59)
                        val plays =
                            analyticsRepository
                                .getPlaybackEventCountInRange(
                                    startTimestamp = start,
                                    endTimestamp = end,
                                ).firstOrNull() ?: 0L
                        if (plays <= 0L) return@mapNotNull null
                        MonthlyRecapItem(
                            year = firstDay.year,
                            month = firstDay.month.number,
                            title = recapTitle(firstDay.year, firstDay.month, today.year),
                        )
                    }
            _monthlyRecaps.value = LocalResource.Success(months)
        }
    }

    /**
     * "Recap January", or "Recap January 2025" once the year stops being obvious.
     *
     * The same rule and the same two format strings as the header the tile opens — see
     * [LibraryDynamicPlaylistType.title]. Fully qualified because [BaseViewModel] has a `getString`
     * of its own that takes no format argument and wraps `runBlocking`, which has no business
     * running inside a coroutine that is already suspended here.
     */
    private suspend fun recapTitle(
        year: Int,
        month: Month,
        currentYear: Int,
    ): String {
        val monthName =
            org.jetbrains.compose.resources
                .getString(monthFullNameResource(month))
        return if (year == currentYear) {
            org.jetbrains.compose.resources
                .getString(Res.string.wrapped_recap_month, monthName)
        } else {
            org.jetbrains.compose.resources
                .getString(Res.string.wrapped_recap_month_year, monthName, year.toString())
        }
    }

    fun getChartPlaylists() {
        _chartPlaylists.value = LocalResource.Loading()
        viewModelScope.launch {
            playlistRepository.getChartPlaylist().collectLatest {
                when (it) {
                    is Resource.Success -> _chartPlaylists.value = LocalResource.Success(it.data ?: emptyList())
                    is Resource.Error -> _chartPlaylists.value = LocalResource.Error(it.message ?: "Unknown error")
                }
            }
        }
    }

    fun createPlaylist(title: String) {
        viewModelScope.launch {
            val localPlaylistEntity = LocalPlaylistEntity(title = title)
            localPlaylistRepository
                .insertLocalPlaylist(
                    localPlaylistEntity,
                    getString(Res.string.added_local_playlist),
                ).lastOrNull()
                ?.let {
                    log("Created playlist with id: $it")
                }
            getLocalPlaylist()
        }
    }

    fun createSyncedPlaylist(
        title: String,
        privacyStatus: String,
        onCreated: (DualPlaylistCreationResult) -> Unit,
    ) {
        if (_isCreatingPlaylist.value) return
        viewModelScope.launch {
            _isCreatingPlaylist.value = true
            try {
                val isLogged = dataStoreManager.loggedIn.first() == DataStoreManager.TRUE
                val resource =
                    localPlaylistRepository
                        .createPlaylistSyncedWithYouTube(
                            title = title,
                            description = null,
                            privacyStatus = privacyStatus,
                            isLoggedIn = isLogged,
                        ).firstOrNull { it !is LocalResource.Loading<*> }
                when (resource) {
                    is LocalResource.Success -> {
                        val created = resource.data
                        if (created != null) {
                            val ytId = created.youtubePlaylistId
                            if (ytId != null) {
                                val optimistic =
                                    PlaylistsResult(
                                        author = "",
                                        browseId = ytId,
                                        category = "",
                                        itemCount = "",
                                        resultType = "PLAYLIST",
                                        thumbnails = emptyList(),
                                        title = title,
                                    )
                                val updated =
                                    prependCreatedYouTubePlaylist(
                                        existing = _youTubePlaylist.value.data ?: emptyList(),
                                        created = optimistic,
                                    )
                                _youTubePlaylist.value = LocalResource.Success(updated)
                                val cookieHash =
                                    computeLibraryPlaylistsCacheHash(
                                        cookie = dataStoreManager.cookie.first(),
                                        pageId = dataStoreManager.pageId.first(),
                                        authUser = dataStoreManager.authUser.first(),
                                        language = dataStoreManager.language.first(),
                                    )
                                dataStoreManager.putString(
                                    YT_PLAYLISTS_CACHE_KEY,
                                    encodeYouTubePlaylistsCache(cookieHash, updated),
                                )
                                warmUpYouTubePlaylists(forceRefresh = true)
                                makeToast(getString(Res.string.playlist_created_synced))
                            } else if (isLogged) {
                                makeToast(getString(Res.string.playlist_created_local_sync_failed))
                            } else {
                                makeToast(getString(Res.string.added_local_playlist))
                            }
                            getLocalPlaylist()
                            onCreated(created)
                        } else {
                            makeToast(getString(Res.string.error))
                        }
                    }

                    is LocalResource.Error -> {
                        makeToast(resource.message ?: getString(Res.string.error))
                    }

                    else -> Unit
                }
            } finally {
                _isCreatingPlaylist.value = false
            }
        }
    }

    fun removeYouTubePlaylistLocally(browseId: String) {
        val bareId = browseId.removePrefix("VL")
        val updated =
            (_youTubePlaylist.value.data ?: emptyList())
                .filterNot { it.browseId.removePrefix("VL") == bareId }
        _youTubePlaylist.value = LocalResource.Success(updated)
        viewModelScope.launch {
            val cookieHash =
                computeLibraryPlaylistsCacheHash(
                    cookie = dataStoreManager.cookie.first(),
                    pageId = dataStoreManager.pageId.first(),
                    authUser = dataStoreManager.authUser.first(),
                    language = dataStoreManager.language.first(),
                )
            dataStoreManager.putString(
                YT_PLAYLISTS_CACHE_KEY,
                encodeYouTubePlaylistsCache(cookieHash, updated),
            )
            val linkedLocal =
                localPlaylistRepository
                    .getAllLocalPlaylists()
                    .firstOrNull()
                    ?.firstOrNull { it.youtubePlaylistId?.removePrefix("VL") == bareId }
            if (linkedLocal != null) {
                localPlaylistRepository.deleteLocalPlaylist(linkedLocal.id, "").lastOrNull()
                getLocalPlaylist()
            }
        }
    }

    fun deleteYouTubePlaylist(browseId: String) {
        val bareId = browseId.removePrefix("VL")
        if (bareId == "LM") return
        viewModelScope.launch {
            playlistRepository.deleteYouTubePlaylist(bareId).collect { res ->
                when (res) {
                    is Resource.Success -> {
                        removeYouTubePlaylistLocally(bareId)
                        makeToast(getString(Res.string.playlist_deleted_toast))
                    }

                    is Resource.Error -> {
                        makeToast(getString(Res.string.playlist_delete_failed_toast))
                    }
                }
            }
        }
    }

    fun deleteLocalPlaylist(id: Long) {
        viewModelScope.launch {
            val toastMsg = getString(Res.string.playlist_deleted_toast)
            localPlaylistRepository.deleteLocalPlaylist(id, toastMsg).collect { res ->
                when (res) {
                    is LocalResource.Success -> {
                        getLocalPlaylist()
                        makeToast(toastMsg)
                    }

                    is LocalResource.Error -> {
                        makeToast(res.message ?: getString(Res.string.playlist_delete_failed_toast))
                    }

                    else -> Unit
                }
            }
        }
    }

    fun playDownloadedSongs(
        songs: List<SongEntity>,
        startIndex: Int = 0,
        queueTitle: String,
        shuffle: Boolean = false,
    ) {
        if (songs.isEmpty()) return
        viewModelScope.launch {
            val orderedSongs =
                if (shuffle) {
                    val shuffled = songs.toMutableList()
                    if (shuffled.size > 1) {
                        val picked = shuffled.removeAt(kotlin.random.Random.nextInt(shuffled.size))
                        shuffled.shuffle()
                        shuffled.add(0, picked)
                    }
                    shuffled
                } else {
                    songs
                }
            val safeIndex = if (shuffle) 0 else startIndex.coerceIn(0, orderedSongs.lastIndex)
            val trackList = orderedSongs.map { it.toTrack() }
            val firstTrack = trackList[safeIndex]
            mediaPlayerHandler.setQueueData(
                com.maxrave.domain.mediaservice.handler.QueueData.Data(
                    listTracks = ArrayList(trackList),
                    firstPlayedTrack = firstTrack,
                    playlistId = null,
                    playlistName = queueTitle,
                    playlistType = com.maxrave.domain.mediaservice.handler.PlaylistType.LOCAL_PLAYLIST,
                    continuation = null,
                    allowEndlessQueue = false,
                ),
            )
            mediaPlayerHandler.loadMediaItem(
                firstTrack,
                Config.PLAYLIST_CLICK,
                safeIndex,
            )
        }
    }

    fun deleteSong(videoId: String) {
        _recentlyAdded.value = LocalResource.Loading()
        viewModelScope.launch {
            songRepository.setInLibrary(videoId, Config.REMOVED_SONG_DATE_TIME)
            songRepository.resetTotalPlayTime(videoId)
            delay(500) // Wait for the database to update
            getRecentlyAdded()
        }
    }

    companion object {
        /** How far back the Wrapped tab offers recaps, counting the current month as the first. */
        private const val MONTHS_OF_RECAP = 12
        private const val YT_PLAYLISTS_CACHE_KEY = "yt_library_playlists_cache_v1"
        private const val LIBRARY_LAYOUT_MODE_KEY = "library_yt_playlist_layout_v1"
    }
}