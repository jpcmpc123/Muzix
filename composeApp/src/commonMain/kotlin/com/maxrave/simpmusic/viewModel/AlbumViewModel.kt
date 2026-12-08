package com.maxrave.simpmusic.viewModel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewModelScope
import com.maxrave.common.Config
import com.maxrave.domain.data.entities.DownloadState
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

    fun updateBrowseId(browseId: String) {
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
                albumRepository.getAlbumData(browseId).collectLatest { res ->
                    when (res) {
                        is Resource.Success -> {
                            val data = res.data
                            if (data != null) {
                                val localAlbum =
                                    withContext(Dispatchers.IO) {
                                        albumRepository.getAlbum(browseId).lastOrNull()
                                    }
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
                                        downloadState = localAlbum?.downloadState ?: DownloadState.STATE_NOT_DOWNLOADED,
                                        liked = localAlbum?.liked == true,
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
                                    if (localAlbum != null) {
                                        albumRepository.updateAlbumInLibrary(now(), browseId)
                                        val resolvedIds = data.tracks.map { it.videoId }
                                        if (localAlbum.tracks != resolvedIds) {
                                            albumRepository.updateAlbumTracks(browseId, resolvedIds)
                                            data.tracks.forEach { track ->
                                                songRepository
                                                    .insertSong(
                                                        track.toSongEntity().copy(
                                                            inLibrary = Config.REMOVED_SONG_DATE_TIME,
                                                        ),
                                                    ).singleOrNull()
                                            }
                                        }
                                    } else {
                                        albumRepository.insertAlbum(data.toAlbumEntity(browseId)).singleOrNull().let {
                                            log("Insert Album $it")
                                            data.tracks.forEach { track ->
                                                songRepository
                                                    .insertSong(
                                                        track.toSongEntity().copy(
                                                            inLibrary = Config.REMOVED_SONG_DATE_TIME,
                                                        ),
                                                    ).singleOrNull()
                                                    ?.let {
                                                        log("Insert Song $it")
                                                    }
                                            }
                                        }
                                    }
                                }
                                getAlbumFlow(browseId)
                            } else {
                                makeToast(getString(Res.string.error) + ": Null data")
                                _uiState.update {
                                    it.copy(
                                        loadState = LocalPlaylistState.PlaylistLoadState.Error,
                                    )
                                }
                            }
                        }

                        is Resource.Error -> {
                            val albumEntity =
                                withContext(Dispatchers.IO) {
                                    albumRepository.getAlbum(browseId).singleOrNull()
                                }
                            if (albumEntity != null) {
                                val cachedTracks =
                                    withContext(Dispatchers.IO) {
                                        songRepository
                                            .getSongsByListVideoId(albumEntity.tracks ?: emptyList())
                                            .singleOrNull() ?: emptyList()
                                    }.toArrayListTrack()
                                _uiState.update {
                                    it.copy(
                                        browseId = browseId,
                                        audioPlaylistId = albumEntity.audioPlaylistId,
                                        title = albumEntity.title,
                                        thumbnail = albumEntity.thumbnails,
                                        artist =
                                            Artist(
                                                id = albumEntity.artistId?.firstOrNull(),
                                                name = albumEntity.artistName?.firstOrNull() ?: "",
                                            ),
                                        year = albumEntity.year ?: now().year.toString(),
                                        downloadState = albumEntity.downloadState,
                                        liked = albumEntity.liked,
                                        trackCount = albumEntity.trackCount,
                                        description = albumEntity.description,
                                        length = albumEntity.duration ?: "",
                                        listTrack = cachedTracks,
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
                downloadUtils.downloadTask.collectLatest { downloadTask ->
                    val tracks = uiState.value.listTrack
                    if (tracks.isEmpty()) return@collectLatest
                    if (CollectionKey(CollectionKind.ALBUM, uiState.value.browseId) in collectionDownloadCoordinator.activeCollections.value) {
                        return@collectLatest
                    }
                    var count = 0
                    tracks.forEach { track ->
                        if (downloadTask[track.videoId] == DownloadState.STATE_DOWNLOADED) {
                            count++
                        }
                    }
                    if (count == tracks.size && uiState.value.downloadState != DownloadState.STATE_DOWNLOADED) {
                        albumRepository.updateAlbumDownloadState(uiState.value.browseId, DownloadState.STATE_DOWNLOADED)
                        _uiState.update {
                            it.copy(
                                downloadState = DownloadState.STATE_DOWNLOADED,
                            )
                        }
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