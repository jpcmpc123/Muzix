package com.maxrave.simpmusic.viewModel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewModelScope
import com.maxrave.common.Config
import com.maxrave.common.NetworkCoordinator
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.browse.artist.ResultAlbum
import com.maxrave.domain.data.model.searchResult.songs.Artist
import com.maxrave.domain.extension.now
import com.maxrave.domain.mediaservice.handler.DownloadHandler
import com.maxrave.domain.mediaservice.handler.PlaylistType
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.repository.AlbumRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.Resource
import com.maxrave.domain.utils.mergeOfflineAlbumTracks
import com.maxrave.domain.utils.mergePlaylistTrackIds
import com.maxrave.domain.utils.toAlbumEntity
import com.maxrave.domain.utils.toArrayListTrack
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.logger.LogLevel
import com.maxrave.simpmusic.download.CollectionDownloadCoordinator
import com.maxrave.simpmusic.download.CollectionKey
import com.maxrave.simpmusic.download.CollectionKind
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.inject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.album
import simpmusic.composeapp.generated.resources.download_collection_failed_toast
import simpmusic.composeapp.generated.resources.download_collection_partial_toast
import simpmusic.composeapp.generated.resources.downloaded
import simpmusic.composeapp.generated.resources.downloading
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.playlist_is_empty
import simpmusic.composeapp.generated.resources.removed_download

class AlbumViewModel(
    private val songRepository: SongRepository,
    private val albumRepository: AlbumRepository,
) : BaseViewModel() {
    private val downloadUtils: DownloadHandler by inject<DownloadHandler>()
    private val collectionDownloadCoordinator: CollectionDownloadCoordinator by inject()
    private val _uiState: MutableStateFlow<AlbumUIState> = MutableStateFlow(AlbumUIState.initial())
    val uiState: StateFlow<AlbumUIState> = _uiState

    private var updateJob: Job? = null
    private var job: Job? = null
    private var collectDownloadStateJob: Job? = null

    init {
        viewModelScope.launch {
            collectionDownloadCoordinator.completionEvents.collect { notice ->
                if (notice.key.kind != CollectionKind.ALBUM) return@collect
                if (notice.key.id != uiState.value.browseId) return@collect
                val targetState =
                    if (notice.succeeded) DownloadState.STATE_DOWNLOADED else DownloadState.STATE_NOT_DOWNLOADED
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
    }

    private suspend fun loadMergedOfflineAlbumSongs(
        browseId: String,
        albumEntity: AlbumEntity?,
    ): List<SongEntity> {
        val entitySongs =
            albumEntity?.tracks
                ?.takeIf { it.isNotEmpty() }
                ?.let { songRepository.getSongsByListVideoId(it).firstOrNull() }
                .orEmpty()
        val byBrowseId = songRepository.getSongsByAlbumId(browseId).firstOrNull().orEmpty()
        val audioPlaylistId = albumEntity?.audioPlaylistId?.takeIf { it.isNotBlank() && it != browseId }
        val byAudioPlaylistId =
            audioPlaylistId?.let { songRepository.getSongsByAlbumId(it).firstOrNull() }.orEmpty()
        return mergeOfflineAlbumTracks(entitySongs, byBrowseId + byAudioPlaylistId)
    }

    private fun enrichTrackWithAlbum(
        song: SongEntity,
        browseId: String,
        albumTitle: String,
    ): SongEntity {
        val needsAlbumId = song.albumId.isNullOrBlank()
        val needsAlbumName = song.albumName.isNullOrBlank() || song.albumName == "Album"
        if (!needsAlbumId && !needsAlbumName) return song
        return song.copy(
            albumId = if (needsAlbumId) browseId else song.albumId,
            albumName = if (needsAlbumName && albumTitle.isNotBlank()) albumTitle else song.albumName,
        )
    }

    fun ensureTrackLinkedInAlbum(song: SongEntity) {
        val browseId = uiState.value.browseId
        if (browseId.isBlank() || song.videoId.isBlank()) return
        val albumTitle = uiState.value.title
        val enriched = enrichTrackWithAlbum(song, browseId, albumTitle)
        viewModelScope.launch(Dispatchers.IO) {
            songRepository.insertSong(enriched).firstOrNull()
            val existingAlbum = albumRepository.getAlbum(browseId).firstOrNull()
            val existingTrackIds = existingAlbum?.tracks.orEmpty()
            val lookupIds =
                (existingTrackIds + uiState.value.listTrack.map { it.videoId })
                    .filter { it.isNotBlank() }
                    .distinct()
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
                    incomingSong = enriched,
                    fallbackTrackIds = uiState.value.listTrack.map { it.videoId },
                )
            if (existingAlbum != null) {
                if (existingAlbum.tracks != mergedIds) {
                    albumRepository.updateAlbumTracks(browseId, mergedIds)
                }
            } else {
                val state = uiState.value
                albumRepository
                    .insertAlbum(
                        AlbumEntity(
                            browseId = browseId,
                            artistId = listOfNotNull(state.artist.id),
                            artistName = listOf(state.artist.name),
                            audioPlaylistId = state.audioPlaylistId,
                            description = state.description.orEmpty(),
                            duration = state.length,
                            durationSeconds = 0,
                            thumbnails = state.thumbnail,
                            title = state.title,
                            trackCount = maxOf(state.trackCount, mergedIds.size),
                            tracks = mergedIds,
                            type = "Album",
                            year = state.year,
                            liked = state.liked,
                            downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                        ),
                    ).firstOrNull()
            }
        }
    }

    fun updateBrowseId(browseId: String) {
        if (_uiState.value.browseId == browseId &&
            (_uiState.value.loadState == LocalPlaylistState.PlaylistLoadState.Success || updateJob?.isActive == true)
        ) {
            return
        }
        updateJob?.cancel()
        job?.cancel()
        collectDownloadStateJob?.cancel()
        _uiState.value =
            AlbumUIState.initial().copy(
                browseId = browseId,
                loadState = LocalPlaylistState.PlaylistLoadState.Loading,
            )
        updateJob =
            viewModelScope.launch {
                val (localAlbum, mergedOfflineSongs) =
                    withContext(Dispatchers.IO) {
                        val album = albumRepository.getAlbum(browseId).firstOrNull()
                        album to loadMergedOfflineAlbumSongs(browseId, album)
                    }
                var hasLocalSnapshot = false
                if (localAlbum != null) {
                    hasLocalSnapshot = true
                    _uiState.update {
                        it.copy(
                            browseId = browseId,
                            audioPlaylistId = localAlbum.audioPlaylistId,
                            title = localAlbum.title,
                            thumbnail = localAlbum.thumbnails,
                            artist =
                                Artist(
                                    id = localAlbum.artistId?.firstOrNull(),
                                    name = localAlbum.artistName?.firstOrNull() ?: "",
                                ),
                            year = localAlbum.year ?: now().year.toString(),
                            downloadState = localAlbum.downloadState,
                            liked = localAlbum.liked,
                            trackCount = maxOf(localAlbum.trackCount, mergedOfflineSongs.size),
                            description = localAlbum.description,
                            length = localAlbum.duration ?: "",
                            listTrack = mergedOfflineSongs.toArrayListTrack(),
                            loadState = LocalPlaylistState.PlaylistLoadState.Success,
                        )
                    }
                    getAlbumFlow(browseId)
                } else if (mergedOfflineSongs.isNotEmpty() && !NetworkCoordinator.isOnline) {
                    hasLocalSnapshot = true
                    val first = mergedOfflineSongs.first()
                    _uiState.update {
                        it.copy(
                            browseId = browseId,
                            title = first.albumName.orEmpty(),
                            thumbnail = first.thumbnails,
                            artist =
                                Artist(
                                    id = first.artistId?.firstOrNull(),
                                    name = first.artistName?.firstOrNull().orEmpty(),
                                ),
                            trackCount = mergedOfflineSongs.size,
                            listTrack = mergedOfflineSongs.toArrayListTrack(),
                            loadState = LocalPlaylistState.PlaylistLoadState.Success,
                        )
                    }
                    getAlbumFlow(browseId)
                }

                if (!NetworkCoordinator.isOnline) {
                    if (!hasLocalSnapshot) {
                        _uiState.update {
                            it.copy(
                                loadState = LocalPlaylistState.PlaylistLoadState.Error,
                            )
                        }
                    }
                    return@launch
                }

                albumRepository.getAlbumData(browseId).collectLatest { res ->
                    when (res) {
                        is Resource.Success -> {
                            val data = res.data
                            if (data != null) {
                                val currentLocalAlbum =
                                    withContext(Dispatchers.IO) {
                                        albumRepository.getAlbum(browseId).firstOrNull()
                                    } ?: localAlbum
                                _uiState.update {
                                    it.copy(
                                        browseId = browseId,
                                        audioPlaylistId = data.audioPlaylistId,
                                        title = data.title,
                                        thumbnail = data.thumbnails?.lastOrNull()?.url,
                                        artist =
                                            data.artists.firstOrNull() ?: Artist(
                                                id = null,
                                                name = "",
                                            ),
                                        year = data.year ?: now().year.toString(),
                                        downloadState = currentLocalAlbum?.downloadState ?: DownloadState.STATE_NOT_DOWNLOADED,
                                        liked = currentLocalAlbum?.liked == true,
                                        trackCount = data.trackCount,
                                        description = data.description,
                                        length = data.duration ?: "",
                                        listTrack = data.tracks,
                                        otherVersion = data.otherVersion,
                                        similarAlbums = data.similarAlbums,
                                        loadState = LocalPlaylistState.PlaylistLoadState.Success,
                                    )
                                }
                                launch(Dispatchers.IO) {
                                    val enrichedSongs =
                                        data.tracks.map { track ->
                                            enrichTrackWithAlbum(
                                                song = track.toSongEntity().copy(inLibrary = Config.REMOVED_SONG_DATE_TIME),
                                                browseId = browseId,
                                                albumTitle = data.title,
                                            )
                                        }
                                    if (currentLocalAlbum != null) {
                                        albumRepository.updateAlbumInLibrary(now(), browseId)
                                        val resolvedIds = data.tracks.map { it.videoId }.distinct()
                                        albumRepository.updateAlbumMetadata(
                                            browseId = browseId,
                                            title = data.title,
                                            description = data.description ?: currentLocalAlbum.description,
                                            duration = data.duration,
                                            thumbnails = data.thumbnails?.lastOrNull()?.url ?: currentLocalAlbum.thumbnails,
                                            year = data.year ?: currentLocalAlbum.year,
                                            artistId = data.artists.map { it.id },
                                            artistName = data.artists.map { it.name },
                                            trackCount = maxOf(data.trackCount, resolvedIds.size),
                                            tracks = resolvedIds,
                                        )
                                        songRepository.insertSongs(enrichedSongs)
                                    } else {
                                        albumRepository.insertAlbum(data.toAlbumEntity(browseId)).singleOrNull().let {
                                            log("Insert Album $it")
                                            songRepository.insertSongs(enrichedSongs)
                                        }
                                    }
                                }
                                getAlbumFlow(browseId)
                            } else if (!hasLocalSnapshot) {
                                makeToast(getString(Res.string.error) + ": Null data")
                                _uiState.update {
                                    it.copy(
                                        loadState = LocalPlaylistState.PlaylistLoadState.Error,
                                    )
                                }
                            }
                        }

                        is Resource.Error -> {
                            if (hasLocalSnapshot) {
                                log("Background album refresh skipped/failed for $browseId: ${res.message}", LogLevel.DEBUG)
                                return@collectLatest
                            }
                            val fallbackAlbum =
                                withContext(Dispatchers.IO) {
                                    albumRepository.getAlbum(browseId).firstOrNull()
                                }
                            val fallbackSongs =
                                withContext(Dispatchers.IO) {
                                    loadMergedOfflineAlbumSongs(browseId, fallbackAlbum)
                                }
                            if (fallbackAlbum != null) {
                                _uiState.update {
                                    it.copy(
                                        browseId = browseId,
                                        audioPlaylistId = fallbackAlbum.audioPlaylistId,
                                        title = fallbackAlbum.title,
                                        thumbnail = fallbackAlbum.thumbnails,
                                        artist =
                                            Artist(
                                                id = fallbackAlbum.artistId?.firstOrNull(),
                                                name = fallbackAlbum.artistName?.firstOrNull() ?: "",
                                            ),
                                        year = fallbackAlbum.year ?: now().year.toString(),
                                        downloadState = fallbackAlbum.downloadState,
                                        liked = fallbackAlbum.liked,
                                        trackCount = maxOf(fallbackAlbum.trackCount, fallbackSongs.size),
                                        description = fallbackAlbum.description,
                                        length = fallbackAlbum.duration ?: "",
                                        listTrack = fallbackSongs.toArrayListTrack(),
                                        loadState = LocalPlaylistState.PlaylistLoadState.Success,
                                    )
                                }
                                getAlbumFlow(browseId)
                            } else {
                                log("Error: ${res.message}", LogLevel.ERROR)
                                makeToast(getString(Res.string.error) + ": ${res.message}")
                                _uiState.update {
                                    it.copy(
                                        loadState = LocalPlaylistState.PlaylistLoadState.Error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }

    fun setBrush(brush: List<Color>) {
        _uiState.update {
            it.copy(
                colors = brush,
            )
        }
    }

    fun setAlbumLike() {
        viewModelScope.launch {
            albumRepository.updateAlbumLiked(uiState.value.browseId, if (!uiState.value.liked) 1 else 0)
            _uiState.update {
                it.copy(
                    liked = !it.liked,
                )
            }
        }
    }

    private fun getAlbumFlow(browseId: String) {
        job?.cancel()
        collectDownloadStateJob?.cancel()
        job =
            viewModelScope.launch {
                albumRepository.getAlbumAsFlow(browseId).collectLatest { album ->
                    if (album != null) {
                        _uiState.update {
                            it.copy(
                                downloadState = album.downloadState,
                                liked = album.liked,
                            )
                        }
                    }
                }
            }
        collectDownloadStateJob =
            viewModelScope.launch {
                downloadUtils.downloadTask.collectLatest {
                    val browseId = uiState.value.browseId
                    val tracks = uiState.value.listTrack
                    if (browseId.isBlank() || tracks.isEmpty()) return@collectLatest
                    val key = CollectionKey(CollectionKind.ALBUM, browseId)
                    if (key in collectionDownloadCoordinator.activeCollections.value) {
                        return@collectLatest
                    }
                    val currentState = uiState.value.downloadState
                    if (currentState != DownloadState.STATE_DOWNLOADED) {
                        collectionDownloadCoordinator.reconcileCollectionIfIdle(
                            key = key,
                            knownTrackIds = tracks.map { it.videoId },
                            currentDownloadState = currentState,
                        )
                    }
                }
            }
    }

    fun playTrack(track: Track) {
        setQueueData(
            QueueData.Data(
                listTracks = uiState.value.listTrack.toCollection(ArrayList()),
                firstPlayedTrack = track,
                playlistId = uiState.value.browseId.replaceFirst("VL", ""),
                playlistName = "${getString(Res.string.album)} \"${uiState.value.title}\"",
                playlistType = PlaylistType.ALBUM,
                continuation = null,
            ),
        )
        val index = uiState.value.listTrack.indexOf(track)
        loadMediaItem(track, Config.ALBUM_CLICK, if (index == -1) 0 else index)
    }

    fun shuffle() {
        if (uiState.value.listTrack.isEmpty()) {
            makeToast(getString(Res.string.playlist_is_empty))
            return
        }
        val shuffleList = uiState.value.listTrack.shuffled()
        val randomIndex = shuffleList.indices.random()
        setQueueData(
            QueueData.Data(
                listTracks = shuffleList.toCollection(ArrayList()),
                firstPlayedTrack = shuffleList[randomIndex],
                playlistId = uiState.value.browseId.replaceFirst("VL", ""),
                playlistName = "${getString(Res.string.album)} \"${uiState.value.title}\"",
                // Not ALBUM: shuffling has already thrown away the running order, so the reason to
                // keep transitions gapless is gone. Crossfade behaves as it would for any playlist.
                playlistType = PlaylistType.PLAYLIST,
                continuation = null,
            ),
        )
        loadMediaItem(shuffleList[randomIndex], Config.ALBUM_CLICK, randomIndex)
    }

    fun downloadFullAlbum() {
        viewModelScope.launch {
            val tracks = uiState.value.listTrack
            if (tracks.isEmpty()) {
                makeToast(getString(Res.string.playlist_is_empty))
                return@launch
            }
            makeToast(getString(Res.string.downloading))
            _uiState.update { it.copy(downloadState = DownloadState.STATE_DOWNLOADING) }
            collectionDownloadCoordinator.downloadAlbum(
                browseId = uiState.value.browseId,
                title = uiState.value.title,
                tracks = tracks,
            )
        }
    }

    fun cancelAlbumDownload() {
        val browseId = uiState.value.browseId
        if (browseId.isBlank()) return
        collectionDownloadCoordinator.cancelCollectionDownload(CollectionKey(CollectionKind.ALBUM, browseId))
        _uiState.update { it.copy(downloadState = DownloadState.STATE_NOT_DOWNLOADED) }
    }

    fun removeAlbumDownload() {
        val browseId = uiState.value.browseId
        if (browseId.isBlank()) return
        collectionDownloadCoordinator.removeCollectionDownload(
            CollectionKey(CollectionKind.ALBUM, browseId),
            uiState.value.listTrack.map { it.videoId },
        )
        _uiState.update { it.copy(downloadState = DownloadState.STATE_NOT_DOWNLOADED) }
        viewModelScope.launch {
            makeToast(getString(Res.string.removed_download))
        }
    }
}

data class AlbumUIState(
    val browseId: String = "",
    val audioPlaylistId: String = "",
    val title: String = "",
    val thumbnail: String? = null,
    val colors: List<Color> = listOf(Color.Black, Color.Black),
    val artist: Artist =
        Artist(
            id = null,
            name = "",
        ),
    val year: String = now().year.toString(),
    val downloadState: Int = DownloadState.STATE_NOT_DOWNLOADED,
    val liked: Boolean = false,
    val trackCount: Int = 0,
    val description: String? = null,
    val length: String = "",
    val listTrack: List<Track> = emptyList(),
    val otherVersion: List<ResultAlbum> = emptyList(),
    val similarAlbums: List<ResultAlbum> = emptyList(),
    val loadState: LocalPlaylistState.PlaylistLoadState = LocalPlaylistState.PlaylistLoadState.Loading,
) {
    companion object {
        fun initial(): AlbumUIState = AlbumUIState()
    }
}