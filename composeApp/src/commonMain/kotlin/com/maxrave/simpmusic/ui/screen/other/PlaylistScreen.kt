package com.maxrave.simpmusic.ui.screen.other

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.toBitmap
import com.kyant.backdrop.highlight.Highlight
import com.kmpalette.rememberPaletteState
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.extension.barBlurStyle
import com.maxrave.simpmusic.extension.tintedBarBlur
import com.maxrave.simpmusic.ui.component.DownloadingIndicator
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.ui.component.SearchBarExit
import com.maxrave.simpmusic.ui.component.SearchBarEnter
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.component.sizedThumb
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.extension.artworkScrimBrush
import com.maxrave.simpmusic.extension.getColorFromPalette
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.getStringBlocking
import com.maxrave.simpmusic.extension.rememberPaletteColorState
import com.maxrave.simpmusic.ui.component.AddSongToPlaylistRow
import com.maxrave.simpmusic.ui.component.AddSongToPlaylistSheet
import com.maxrave.simpmusic.ui.component.AddToPlaylistModalBottomSheet
import com.maxrave.simpmusic.ui.component.CenterLoadingBox
import com.maxrave.simpmusic.ui.component.DescriptionView
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.HeartCheckBox
import com.maxrave.simpmusic.ui.component.LiquidGlassIconButton
import com.maxrave.simpmusic.ui.component.LoadingDialog
import com.maxrave.simpmusic.ui.component.NowPlayingBottomSheet
import com.maxrave.simpmusic.ui.component.PlaylistBottomSheet
import com.maxrave.simpmusic.ui.component.PlaylistSuggestionsSection
import com.maxrave.simpmusic.ui.component.RelatedPlaylistsSection
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.component.SongFullWidthItems
import com.maxrave.simpmusic.ui.component.rememberSurfaceDarkColors
import com.maxrave.simpmusic.ui.component.isLikedMusicPlaylistId
import com.maxrave.simpmusic.ui.component.liquidGlass
import com.maxrave.simpmusic.ui.component.selection.SelectedSongsBottomSheet
import com.maxrave.simpmusic.ui.component.selection.SongSelectionTopAppBar
import com.maxrave.simpmusic.ui.component.selection.rememberSongSelectionState
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.DownloadForOffline
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.ThumbUp
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.LocalIsDarkTheme
import com.maxrave.simpmusic.ui.theme.seed
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.utils.blurImageBitmap
import com.maxrave.simpmusic.utils.primeCollectionArtworkNavigation
import com.maxrave.simpmusic.viewModel.ListState
import com.maxrave.simpmusic.viewModel.PlaylistUIEvent
import com.maxrave.simpmusic.viewModel.PlaylistUIState
import com.maxrave.simpmusic.viewModel.PlaylistViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.SongSelectionViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import com.maxrave.simpmusic.viewModel.YOUTUBE_LIKED_MUSIC_THUMBNAIL_URL
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import com.maxrave.simpmusic.extension.glassHazeSource
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import com.maxrave.simpmusic.utils.buildCollectionMetadataSubtitle
import com.maxrave.simpmusic.utils.formatCollectionDurationLabel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.baseline_downloaded
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.cancel_download_confirm_body
import simpmusic.composeapp.generated.resources.cancel_download_confirm_title
import simpmusic.composeapp.generated.resources.downloaded
import simpmusic.composeapp.generated.resources.downloading
import simpmusic.composeapp.generated.resources.duration_hours_short
import simpmusic.composeapp.generated.resources.duration_minutes_short
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.playlist
import simpmusic.composeapp.generated.resources.playlist_no_tracks_yet
import simpmusic.composeapp.generated.resources.poppins_bold
import simpmusic.composeapp.generated.resources.radio
import simpmusic.composeapp.generated.resources.remove_collection_download_confirm_body
import simpmusic.composeapp.generated.resources.remove_collection_download_confirm_title
import simpmusic.composeapp.generated.resources.search
import simpmusic.composeapp.generated.resources.unlimited
import simpmusic.composeapp.generated.resources.yes

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    viewModel: PlaylistViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
    playlistId: String,
    isYourYouTubePlaylist: Boolean,
    navController: NavController,
) {
    // Home shelves navigate with the browseEndpoint id, which is "VL" + the playlist id
    // (HomeParser reads title.runs[0].navigationEndpoint.browseEndpoint.browseId). Every radio
    // prefix check and the watch endpoint expect the bare id, so normalise once on the way in
    // rather than stripping "VL" again at each consumer.
    val id = playlistId.removePrefix("VL")
    val tag = "PlaylistScreen"

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val continuation by viewModel.continuation.collectAsStateWithLifecycle()
    val listColors by viewModel.listColors.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val liked by viewModel.liked.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val tracksListState by viewModel.tracksListState.collectAsStateWithLifecycle()
    val suggestedTracks by viewModel.suggestedTracks.collectAsStateWithLifecycle()
    val suggestionsReloadParams by viewModel.suggestionsReloadParams.collectAsStateWithLifecycle()
    val suggestionsLoading by viewModel.suggestionsLoading.collectAsStateWithLifecycle()
    val relatedPlaylists by viewModel.relatedPlaylists.collectAsStateWithLifecycle()
    val addingSuggestionIds by viewModel.addingSuggestionIds.collectAsStateWithLifecycle()
    val localSongById by viewModel.localSongsById.collectAsStateWithLifecycle()

    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var searchBarHeightPx by remember { mutableStateOf(0) }
    var showAddSongSheet by rememberSaveable { mutableStateOf(false) }

    val lazyState = rememberLazyListState()
    val firstItemVisible by remember {
        derivedStateOf {
            lazyState.firstVisibleItemIndex == 0
        }
    }
    var shouldHideTopBar by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    val selectionState = rememberSongSelectionState()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    var showSelectionAddToPlaylist by rememberSaveable { mutableStateOf(false) }
    var showCancelDownloadDialog by rememberSaveable { mutableStateOf(false) }
    var showRemoveDownloadDialog by rememberSaveable { mutableStateOf(false) }

    val filteredTrack by remember {
        derivedStateOf {
            if (query.isEmpty() || !showSearchBar) {
                tracks
            } else {
                tracks.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.artists?.joinToString(", ")?.contains(query, ignoreCase = true) == true
                }
            }
        }
    }

    // Stable, position-free item keys: a track keeps its key when the list is filtered or
    // reordered around it; a repeated track gets an occurrence suffix, never its index.
    val filteredTrackKeys =
        remember(filteredTrack) {
            val seen = HashMap<String, Int>(filteredTrack.size)
            filteredTrack.map { track ->
                val occurrence = seen.getOrDefault(track.videoId, 0)
                seen[track.videoId] = occurrence + 1
                if (occurrence == 0) track.videoId else "${track.videoId}#$occurrence"
            }
        }

    LaunchedEffect(showSearchBar) {
        if (showSearchBar) {
            viewModel.getFullTracks {}
            lazyState.animateScrollToItem(0)
        }
    }

    val shouldStartPaginate =
        remember {
            derivedStateOf {
                tracksListState != ListState.PAGINATION_EXHAUST &&
                    (
                        lazyState.layoutInfo.visibleItemsInfo
                            .lastOrNull()
                            ?.index ?: -9
                    ) >= (lazyState.layoutInfo.totalItemsCount - 25)
            }
        }

    LaunchedEffect(key1 = shouldStartPaginate.value, key2 = tracksListState) {
        if (shouldStartPaginate.value && tracksListState == ListState.IDLE) {
            viewModel.getContinuationTrack(
                id,
                continuation,
            )
        }
    }

    val queueData by sharedViewModel.getQueueDataState().collectAsStateWithLifecycle()
    val playingPlaylistId by remember {
        derivedStateOf {
            queueData?.data?.playlistId
        }
    }

    val playingTrack by sharedViewModel.nowPlayingState
        .mapLatest {
            it?.songEntity
        }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by sharedViewModel.controllerState.map { it.isPlaying }.collectAsStateWithLifecycle(initialValue = false)

    var currentItem by remember {
        mutableStateOf<Track?>(null)
    }

    var itemBottomSheetShow by remember {
        mutableStateOf(false)
    }
    var playlistBottomSheetShow by remember {
        mutableStateOf(false)
    }

    val trackById =
        remember(tracks) {
            tracks.associateBy { it.videoId }
        }
    val onPlaylistItemClick: (videoId: String) -> Unit =
        remember(viewModel) {
            { videoId ->
                viewModel.onUIEvent(
                    PlaylistUIEvent.ItemClick(
                        videoId = videoId,
                    ),
                )
            }
        }
    val onItemMoreClick: (videoId: String) -> Unit =
        remember(trackById) {
            { videoId ->
                currentItem = trackById[videoId]
                if (currentItem != null) {
                    itemBottomSheetShow = true
                }
            }
        }
    val onAddToQueueItem: (videoId: String) -> Unit =
        remember(trackById, sharedViewModel) {
            { videoId ->
                trackById[videoId]?.let { track ->
                    sharedViewModel.addListToQueue(arrayListOf(track))
                }
            }
        }
    val onPlaylistMoreClick: () -> Unit =
        remember {
            { playlistBottomSheetShow = true }
        }

    LaunchedEffect(key1 = id) {
        if (id != uiState.data?.id?.removePrefix("VL")) {
            Logger.w(tag, "new id: $id")
            viewModel.getData(id)
        }
    }
    LaunchedEffect(key1 = firstItemVisible) {
        shouldHideTopBar = !firstItemVisible
    }
    val paletteState = rememberPaletteState()
    var bitmap by remember(id) {
        mutableStateOf<ImageBitmap?>(null)
    }
    // Track which thumbnail identity we've already extracted a palette from.
    // Prevents palette flash when LazyColumn recycles the header item on scroll or
    // when summary vs browse responses vary only in Google image size suffix (=w544 vs =w1200).
    var paletteGeneratedFor by remember(id) {
        mutableStateOf<String?>(null)
    }
    val currentThumbnail =
        (uiState as? PlaylistUIState.Success)?.data?.let { data ->
            if (isLikedMusicPlaylistId(data.id)) {
                YOUTUBE_LIKED_MUSIC_THUMBNAIL_URL
            } else {
                data.thumbnail
            }
        }
    val currentThumbIdentity =
        remember(currentThumbnail) {
            currentThumbnail?.takeIf { it.isNotBlank() }?.let { com.maxrave.simpmusic.utils.artworkIdentityKey(it) }
        }
    val isPlaylistSuccess = uiState is PlaylistUIState.Success

    var heroPrepDone by remember(id) { mutableStateOf(false) }
    var heroVisualReady by remember(id) { mutableStateOf(false) }
    val hintThumbUrl = remember(id) { com.maxrave.simpmusic.utils.ArtworkHintCache.get(id) }
    val openStartedAtMs = remember(id) { System.currentTimeMillis() }
    var loadReadyAtMs by remember(id) { mutableStateOf<Long?>(null) }
    var heroTimingLogged by remember(id) { mutableStateOf(false) }
    val platformContext = coil3.compose.LocalPlatformContext.current

    LaunchedEffect(id, hintThumbUrl, platformContext) {
        if (!hintThumbUrl.isNullOrBlank()) {
            com.maxrave.simpmusic.utils.enqueueArtworkPrefetch(
                platformContext = platformContext,
                rawUrl = hintThumbUrl,
                targetPx = com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX,
            )
        }
    }

    LaunchedEffect(heroVisualReady, isPlaylistSuccess, tracks.isNotEmpty(), platformContext) {
        if (!heroVisualReady || !isPlaylistSuccess || tracks.isEmpty()) return@LaunchedEffect
        kotlinx.coroutines.delay(320L)
        com.maxrave.simpmusic.utils.enqueueTrackArtworkPrefetch(
            platformContext = platformContext,
            rawUrls = tracks.take(8).map { it.thumbnails?.lastOrNull()?.url },
        )
    }

    LaunchedEffect(id, isPlaylistSuccess, currentThumbIdentity, platformContext) {
        if (!isPlaylistSuccess) {
            if (uiState is PlaylistUIState.Loading && !heroPrepDone) {
                heroVisualReady = false
            }
            return@LaunchedEffect
        }
        val thumbUrl = currentThumbnail
        val thumbKey = currentThumbIdentity
        if (thumbUrl.isNullOrBlank() || thumbKey.isNullOrBlank()) {
            heroPrepDone = true
            heroVisualReady = true
            return@LaunchedEffect
        }
        if (paletteGeneratedFor != thumbKey) {
            val prep =
                com.maxrave.simpmusic.utils.prepareHeroArtworkResult(
                    platformContext = platformContext,
                    rawUrl = thumbUrl,
                    hintUrl = hintThumbUrl,
                    targetPx = com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX,
                )
            if (prep.bitmap != null) {
                bitmap = prep.bitmap
                paletteState.generate(prep.bitmap)
                paletteGeneratedFor = thumbKey
                heroVisualReady = true
                if (!heroTimingLogged) {
                    heroTimingLogged = true
                    val nowMs = System.currentTimeMillis()
                    Logger.i(
                        "HeroTiming",
                        "screen=Playlist id=$id afterLoadMs=${nowMs - (loadReadyAtMs ?: nowMs)} totalMs=${nowMs - openStartedAtMs} source=${prep.source}",
                    )
                }
            }
        }
        heroPrepDone = true
        if (loadReadyAtMs == null) {
            loadReadyAtMs = System.currentTimeMillis()
        }
        if (!heroVisualReady) {
            kotlinx.coroutines.delay(500L)
            heroVisualReady = true
        }
    }

    LaunchedEffect(bitmap, currentThumbIdentity) {
        val bm = bitmap
        val thumbKey = currentThumbIdentity
        if (bm != null && thumbKey != null && paletteGeneratedFor != thumbKey) {
            paletteState.generate(bm)
            paletteGeneratedFor = thumbKey
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { paletteState.palette }
            .distinctUntilChanged()
            .collectLatest {
                viewModel.setBrush(listOf(it.getColorFromPalette(), Color.Black))
            }
    }

    // Apple Music-inspired immersive treatment. Which header is used depends on the window's
    // aspect ratio alone, not on the platform: a portrait window (a phone held upright, or a
    // narrow desktop window) gets the edge-to-edge artwork header, a landscape one gets the
    // side-by-side header. Everything else on the page — the palette background, the row
    // dividers, the blurred top bar — is shared by both.
    val screenInfo = getScreenSizeInfo()
    val isPortrait = screenInfo.wDP < screenInfo.hDP
    val dominantColor = listColors.firstOrNull() ?: Color.Black
    // Apple Music-style page background from the artwork's dominant tone, held and faded (see UIExt.rememberPaletteColor).
    val mutedPaletteBgState = rememberPaletteColorState(paletteState.palette)

    // Loading dialog
    val showLoadingDialog by viewModel.showLoadingDialog.collectAsStateWithLifecycle()
    if (showLoadingDialog.first) {
        LoadingDialog(
            true,
            showLoadingDialog.second,
        )
    }

    val effectiveLoadPhase =
        when {
            uiState is PlaylistUIState.Success && heroPrepDone -> PlaylistLoadPhase.Success
            uiState is PlaylistUIState.Error -> PlaylistLoadPhase.Error
            else -> PlaylistLoadPhase.Loading
        }
    val revealScrimAlpha = remember(id) { Animatable(1f) }
    var showRevealCurtain by remember(id) { mutableStateOf(true) }
    val isReadyToReveal = effectiveLoadPhase == PlaylistLoadPhase.Success
    LaunchedEffect(id, isReadyToReveal) {
        if (!isReadyToReveal || !showRevealCurtain) return@LaunchedEffect
        // Let LazyColumn, hero artwork upload, and glass shaders finish their first 2 frames
        // behind the black curtain so every frame of the fade runs in the draw phase only.
        withFrameNanos { }
        withFrameNanos { }
        revealScrimAlpha.animateTo(
            targetValue = 0f,
            animationSpec =
                tween(
                    durationMillis = 260,
                    easing = LinearOutSlowInEasing,
                ),
        )
        showRevealCurtain = false
    }
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
    ) {
        when (effectiveLoadPhase) {
            PlaylistLoadPhase.Success -> {
                val state = uiState as? PlaylistUIState.Success ?: return@Box
                val data = state.data ?: return@Box
                val hazeState =
                    rememberHazeState()
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .drawBehind { drawRect(mutedPaletteBgState.value) }
                            .glassHazeSource(hazeState),
                    state = lazyState,
                ) {
                    if (!showSearchBar) {
                        item(contentType = "header") {
                            val isLikedMusicPlaylist = isLikedMusicPlaylistId(data.id)
                            val uriHandler = LocalUriHandler.current
                            val playlistDescription = state.data.description?.trim().orEmpty()
                            if (isLikedMusicPlaylist) {
                                val normalizedQueueId = playingPlaylistId?.removePrefix("VL")
                                val normalizedDataId = data.id.removePrefix("VL")
                                val shuffleId = data.shuffleEndpoint?.playlistId?.removePrefix("VL")
                                val isThisPlaylist =
                                    normalizedQueueId != null &&
                                        (
                                            normalizedQueueId == normalizedDataId ||
                                                (shuffleId != null && normalizedQueueId == shuffleId)
                                        )
                                val isThisPlaying = isPlaying && isThisPlaylist
                                LaunchedEffect(data.id) {
                                    heroVisualReady = true
                                }
                                LikedMusicPlaylistHeader(
                                    title = data.title,
                                    authorName = data.author.name,
                                    categoryLabel = stringResource(Res.string.playlist),
                                    description = playlistDescription,
                                    initialArtwork = bitmap,
                                    fallbackThumbnailUrl = data.thumbnail,
                                    isPortrait = isPortrait,
                                    isThisPlaying = isThisPlaying,
                                    downloadState = downloadState,
                                    bottomFadeColor = mutedPaletteBgState.value,
                                    onArtworkLoaded = { loaded ->
                                        if (bitmap == null) {
                                            bitmap = loaded
                                        }
                                    },
                                    onBackClick = { navController.navigateUp() },
                                    onSearchClick = { showSearchBar = !showSearchBar },
                                    onMoreClick = onPlaylistMoreClick,
                                    onAuthorClick = {
                                        if (data.author.id.isNotEmpty()) {
                                            navController.navigate(ArtistDestination(data.author.id))
                                        }
                                    },
                                    onDownloadClick = {
                                        when (downloadState) {
                                            DownloadState.STATE_DOWNLOADED ->
                                                showRemoveDownloadDialog = true
                                            DownloadState.STATE_DOWNLOADING ->
                                                showCancelDownloadDialog = true
                                            else ->
                                                viewModel.onUIEvent(PlaylistUIEvent.Download)
                                        }
                                    },
                                    onShuffleClick = { viewModel.onUIEvent(PlaylistUIEvent.Shuffle) },
                                    onPlayClick = {
                                        if (isThisPlaylist) {
                                            sharedViewModel.onUIEvent(UIEvent.PlayPause)
                                        } else {
                                            viewModel.onUIEvent(PlaylistUIEvent.PlayAll)
                                        }
                                    },
                                    onUrlClick = { url -> uriHandler.openUri(url) },
                                )
                            } else {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .wrapContentHeight()
                                        .background(Color.Transparent),
                            ) {
                                Column(
                                    Modifier
                                        .background(Color.Transparent),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.Start,
                                    ) {
                                        if (isPortrait) {
                                            // Apple Music-style: edge-to-edge artwork + liquid glass buttons.
                                            // Glass buttons MUST be siblings of the backdrop source (not children)
                                            // to avoid render feedback loop / RuntimeShader crash.
                                            val artworkBackdrop = rememberBackdrop(Color.Black)
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height((screenInfo.hDP / 2).dp),
                                            ) {
                                                // Inner Box — backdrop SOURCE (artwork + overlays only, NO glass)
                                                Box(modifier = Modifier.fillMaxSize().layerBackdrop(artworkBackdrop)) {
                                                    val playlistHeroRequest =
                                                        com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                                                            rawUrl = data.thumbnail,
                                                            targetPx = com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX,
                                                            crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS,
                                                            fallbackPlaceholderUrl = hintThumbUrl,
                                                        )
                                                    val playlistHeroHolder = rememberHolderPainter()
                                                    AsyncImage(
                                                        model = playlistHeroRequest,
                                                        transform =
                                                            com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                                                                fallbackPlaceholder = playlistHeroHolder,
                                                                error = playlistHeroHolder,
                                                            ),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        onState = { imgState ->
                                                            if (imgState is coil3.compose.AsyncImagePainter.State.Success) {
                                                                bitmap = imgState.result.image.toImageBitmap()
                                                                heroVisualReady = true
                                                                if (!heroTimingLogged) {
                                                                    heroTimingLogged = true
                                                                    val nowMs = System.currentTimeMillis()
                                                                    Logger.i(
                                                                        "HeroTiming",
                                                                        "screen=Playlist id=$id afterLoadMs=${nowMs - (loadReadyAtMs ?: nowMs)} totalMs=${nowMs - openStartedAtMs} source=network",
                                                                    )
                                                                }
                                                            }
                                                        },
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                    // Scrim spans 70% of the artwork (not a fixed 200dp): the
                                                    // shorter the ramp, the steeper the alpha, and a steep ramp
                                                    // is what makes the fade read as an edge. See
                                                    // artworkScrimBrush for the curve itself.
                                                    Box(
                                                        modifier =
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .height((screenInfo.hDP * 0.35f).dp)
                                                                .align(Alignment.BottomCenter)
                                                                .drawWithCache {
                                                                    val scrimBrush = artworkScrimBrush(mutedPaletteBgState.value)
                                                                    onDrawBehind { drawRect(scrimBrush) }
                                                                },
                                                    )
                                                    Column(
                                                        modifier =
                                                            Modifier
                                                                .align(Alignment.BottomCenter)
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 20.dp)
                                                                .padding(bottom = 16.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        Text(
                                                            text = data.title,
                                                            style = typo().titleLarge,
                                                            color = Color.White,
                                                            maxLines = 2,
                                                            textAlign = TextAlign.Center,
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        CompositionLocalProvider(
                                                            LocalMinimumInteractiveComponentSize provides Dp.Unspecified,
                                                        ) {
                                                            TextButton(
                                                                modifier =
                                                                    Modifier
                                                                        .wrapContentHeight()
                                                                        .defaultMinSize(minHeight = 1.dp, minWidth = 1.dp),
                                                                contentPadding = PaddingValues(vertical = 1.dp),
                                                                onClick = {
                                                                    if (data.author.id.isNotEmpty()) {
                                                                        navController.navigate(
                                                                            ArtistDestination(
                                                                                data.author.id,
                                                                            ),
                                                                        )
                                                                    }
                                                                },
                                                            ) {
                                                                Text(
                                                                    text = data.author.name,
                                                                    style = typo().titleSmall,
                                                                    color = Color.White,
                                                                    textAlign = TextAlign.Center,
                                                                )
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        val hoursShort = stringResource(Res.string.duration_hours_short)
                                                        val minutesShort = stringResource(Res.string.duration_minutes_short)
                                                        val playlistDurationLabel =
                                                            remember(tracks, tracksListState, data.trackCount, data.isRadio, hoursShort, minutesShort) {
                                                                if (!data.isRadio &&
                                                                    tracks.isNotEmpty() &&
                                                                    (tracksListState == ListState.PAGINATION_EXHAUST || tracks.size >= data.trackCount)
                                                                ) {
                                                                    formatCollectionDurationLabel(
                                                                        tracks = tracks,
                                                                        fallbackRawLength = null,
                                                                        hoursShort = hoursShort,
                                                                        minutesShort = minutesShort,
                                                                    )
                                                                } else {
                                                                    null
                                                                }
                                                            }
                                                        val categoryLabel =
                                                            if (data.isRadio) {
                                                                stringResource(Res.string.radio)
                                                            } else {
                                                                stringResource(Res.string.playlist)
                                                            }
                                                        val unlimitedLabel = if (data.isRadio) stringResource(Res.string.unlimited) else null
                                                        Text(
                                                            text =
                                                                if (data.isRadio) {
                                                                    buildCollectionMetadataSubtitle(categoryLabel, unlimitedLabel)
                                                                } else {
                                                                    buildCollectionMetadataSubtitle(categoryLabel, data.year, playlistDurationLabel)
                                                                },
                                                            style = typo().bodyMedium,
                                                            color = Color(0xC4FFFFFF),
                                                            textAlign = TextAlign.Center,
                                                        )
                                                    }
                                                }
                                                // Back + Heart + Search button overlays on artwork top — liquid glass
                                                Row(
                                                    modifier =
                                                        Modifier
                                                            .align(Alignment.TopCenter)
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                                            .windowInsetsPadding(WindowInsets.statusBars),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    LiquidGlassIconButton(
                                                        backdrop = artworkBackdrop,
                                                        imageVector = SimpIcons.ArrowBackIosNew,
                                                        modifier =
                                                            Modifier
                                                                .size(48.dp),
                                                    ) {
                                                        navController.navigateUp()
                                                    }
                                                    Spacer(Modifier.weight(1f))
                                                    Row(
                                                        modifier =
                                                            Modifier
                                                                .height(48.dp)
                                                                .liquidGlass(artworkBackdrop, RoundedCornerShape(24.dp)),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        if (!data.isRadio) {
                                                            Box(
                                                                modifier = Modifier.size(48.dp),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                HeartCheckBox(
                                                                    size = 28,
                                                                    checked = liked,
                                                                    onStateChange = {
                                                                        viewModel.onUIEvent(PlaylistUIEvent.Favorite)
                                                                    },
                                                                )
                                                            }
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                showSearchBar = !showSearchBar
                                                            },
                                                        ) {
                                                            Icon(SimpIcons.Search, null, tint = Color.White)
                                                        }
                                                        IconButton(
                                                            onClick = onPlaylistMoreClick,
                                                        ) {
                                                            Icon(
                                                                imageVector = SimpIcons.MoreVert,
                                                                contentDescription = "More",
                                                                tint = Color.White,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            // Apple Music desktop header: back and the overlay actions on
                                            // their own top row, then a square artwork with the text column
                                            // and the action cluster laid out beside it rather than under it.
                                            // Built exactly like the portrait branch, which renders correctly on both
                                            // platforms: the backdrop SOURCE is the content column — artwork included,
                                            // so the recorded layer holds something to refract — and the glass buttons
                                            // are SIBLINGS placed with align(), never children of the source (that
                                            // nesting is the render-feedback loop that kills the RuntimeShader).
                                            val headerBackdrop = rememberBackdrop(Color.Black)
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                Column(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .layerBackdrop(headerBackdrop)
                                                            .windowInsetsPadding(WindowInsets.statusBars)
                                                            .padding(horizontal = 32.dp, vertical = 16.dp),
                                                ) {
                                                    // Reserves the strip the sibling glass buttons are drawn over.
                                                    Spacer(modifier = Modifier.height(48.dp))
                                                    Spacer(modifier = Modifier.height(16.dp))
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                                                        verticalAlignment = Alignment.Top,
                                                    ) {
                                                        val playlistDesktopHeroRequest =
                                                            com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                                                                rawUrl = data.thumbnail,
                                                                targetPx = com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX,
                                                                crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS,
                                                                fallbackPlaceholderUrl = hintThumbUrl,
                                                            )
                                                        val playlistDesktopHeroHolder = rememberHolderPainter()
                                                        AsyncImage(
                                                            model = playlistDesktopHeroRequest,
                                                            transform =
                                                                com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                                                                    fallbackPlaceholder = playlistDesktopHeroHolder,
                                                                    error = playlistDesktopHeroHolder,
                                                                ),
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Crop,
                                                            onState = { imgState ->
                                                                if (imgState is coil3.compose.AsyncImagePainter.State.Success) {
                                                                    bitmap = imgState.result.image.toImageBitmap()
                                                                    heroVisualReady = true
                                                                    if (!heroTimingLogged) {
                                                                        heroTimingLogged = true
                                                                        val nowMs = System.currentTimeMillis()
                                                                        Logger.i(
                                                                            "HeroTiming",
                                                                            "screen=Playlist id=$id afterLoadMs=${nowMs - (loadReadyAtMs ?: nowMs)} totalMs=${nowMs - openStartedAtMs} source=network",
                                                                        )
                                                                    }
                                                                }
                                                            },
                                                            modifier =
                                                                Modifier
                                                                    .size(280.dp)
                                                                    .clip(ArtworkShape),
                                                        )
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                        ) {
                                                            Text(
                                                                text = data.title,
                                                                style = typo().headlineSmall,
                                                                color = Color.White,
                                                                maxLines = 2,
                                                            )
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(
                                                                text = data.author.name,
                                                                style = typo().titleMedium,
                                                                // The app accent, standing in for the brand red
                                                                // Apple uses on this line.
                                                                color = seed,
                                                                modifier =
                                                                    Modifier.clickable {
                                                                        if (data.author.id.isNotEmpty()) {
                                                                            navController.navigate(
                                                                                ArtistDestination(
                                                                                    data.author.id,
                                                                                ),
                                                                            )
                                                                        }
                                                                    },
                                                            )
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            val hoursShort = stringResource(Res.string.duration_hours_short)
                                                            val minutesShort = stringResource(Res.string.duration_minutes_short)
                                                            val playlistDurationLabel =
                                                                remember(tracks, tracksListState, data.trackCount, data.isRadio, hoursShort, minutesShort) {
                                                                    if (!data.isRadio &&
                                                                        tracks.isNotEmpty() &&
                                                                        (tracksListState == ListState.PAGINATION_EXHAUST || tracks.size >= data.trackCount)
                                                                    ) {
                                                                        formatCollectionDurationLabel(
                                                                            tracks = tracks,
                                                                            fallbackRawLength = null,
                                                                            hoursShort = hoursShort,
                                                                            minutesShort = minutesShort,
                                                                        )
                                                                    } else {
                                                                        null
                                                                    }
                                                                }
                                                            val categoryLabel =
                                                                if (data.isRadio) {
                                                                    stringResource(Res.string.radio)
                                                                } else {
                                                                    stringResource(Res.string.playlist)
                                                                }
                                                            val unlimitedLabel = if (data.isRadio) stringResource(Res.string.unlimited) else null
                                                            Text(
                                                                text =
                                                                    if (data.isRadio) {
                                                                        buildCollectionMetadataSubtitle(categoryLabel, unlimitedLabel)
                                                                    } else {
                                                                        buildCollectionMetadataSubtitle(categoryLabel, data.year, playlistDurationLabel)
                                                                    },
                                                                style = typo().labelMedium,
                                                                color = Color(0xC4FFFFFF),
                                                            )
                                                            if (playlistDescription.isNotEmpty()) {
                                                                Spacer(modifier = Modifier.height(10.dp))
                                                                DescriptionView(
                                                                    text = playlistDescription,
                                                                    limitLine = 3,
                                                                    color = Color(0xD9FFFFFF),
                                                                    onTimeClicked = {},
                                                                    onURLClicked = { url -> uriHandler.openUri(url) },
                                                                )
                                                                Spacer(modifier = Modifier.height(12.dp))
                                                            } else {
                                                                Spacer(modifier = Modifier.height(20.dp))
                                                            }
                                                            // Apple Music-style action row:
                                                            // [Shuffle][Play pill][Download/More] (cluster centered, all 48dp matching size)
                                                            val normalizedQueueId = playingPlaylistId?.removePrefix("VL")
                                                            val normalizedDataId = data.id.removePrefix("VL")
                                                            val shuffleId = data.shuffleEndpoint?.playlistId?.removePrefix("VL")
                                                            // The queue can belong to this playlist while paused (or started via
                                                            // shuffle / Home VL-prefixed endpoint); resume instead of restarting.
                                                            val isThisPlaylist =
                                                                normalizedQueueId != null &&
                                                                    (
                                                                        normalizedQueueId == normalizedDataId ||
                                                                            (shuffleId != null && normalizedQueueId == shuffleId)
                                                                    )
                                                            val isThisPlaying = isPlaying && isThisPlaylist
                                                            Row(
                                                                modifier =
                                                                    Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(vertical = 8.dp),
                                                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                if (!data.isRadio) {
                                                                    Box(
                                                                        modifier =
                                                                            Modifier
                                                                                .size(48.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color.White.copy(alpha = 0.12f))
                                                                                .clickable {
                                                                                    viewModel.onUIEvent(PlaylistUIEvent.Shuffle)
                                                                                },
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = SimpIcons.Shuffle,
                                                                            contentDescription = "Shuffle",
                                                                            tint = Color.White,
                                                                            modifier = Modifier.size(22.dp),
                                                                        )
                                                                    }
                                                                }
                                                                Box(
                                                                    modifier =
                                                                        Modifier
                                                                            .height(48.dp)
                                                                            .widthIn(min = 110.dp)
                                                                            .clip(CircleShape)
                                                                            .background(Color.White)
                                                                            .clickable {
                                                                                if (isThisPlaylist) {
                                                                                    sharedViewModel.onUIEvent(UIEvent.PlayPause)
                                                                                } else {
                                                                                    viewModel.onUIEvent(PlaylistUIEvent.PlayAll)
                                                                                }
                                                                            }.padding(horizontal = 20.dp),
                                                                    contentAlignment = Alignment.Center,
                                                                ) {
                                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                                        Icon(
                                                                            imageVector =
                                                                                if (isThisPlaying) SimpIcons.Pause else SimpIcons.PlayArrow,
                                                                            contentDescription = null,
                                                                            tint = Color.Black,
                                                                            modifier = Modifier.size(22.dp),
                                                                        )
                                                                        Spacer(modifier = Modifier.width(4.dp))
                                                                        Text(
                                                                            text = if (isThisPlaying) "Pause" else "Play",
                                                                            color = Color.Black,
                                                                            style = typo().labelLarge,
                                                                        )
                                                                    }
                                                                }
                                                                if (!data.isRadio) {
                                                                    Box(
                                                                        modifier =
                                                                            Modifier
                                                                                .size(48.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color.White.copy(alpha = 0.12f)),
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        Crossfade(targetState = downloadState) { state ->
                                                                            when (state) {
                                                                                DownloadState.STATE_DOWNLOADED -> {
                                                                                    Box(
                                                                                        modifier =
                                                                                            Modifier
                                                                                                .fillMaxSize()
                                                                                                .clickable {
                                                                                                    showRemoveDownloadDialog = true
                                                                                                },
                                                                                        contentAlignment = Alignment.Center,
                                                                                    ) {
                                                                                        Icon(
                                                                                            painter = painterResource(Res.drawable.baseline_downloaded),
                                                                                            tint = Color(0xFF00A0CB),
                                                                                            contentDescription = "",
                                                                                            modifier = Modifier.size(22.dp),
                                                                                        )
                                                                                    }
                                                                                }

                                                                                DownloadState.STATE_DOWNLOADING -> {
                                                                                    Box(
                                                                                        modifier =
                                                                                            Modifier
                                                                                                .fillMaxSize()
                                                                                                .clickable {
                                                                                                    showCancelDownloadDialog = true
                                                                                                },
                                                                                        contentAlignment = Alignment.Center,
                                                                                    ) {
                                                                                        DownloadingIndicator(
                                                                                            modifier = Modifier.size(28.dp),
                                                                                        )
                                                                                    }
                                                                                }

                                                                                else -> {
                                                                                    Box(
                                                                                        modifier =
                                                                                            Modifier
                                                                                                .fillMaxSize()
                                                                                                .clickable {
                                                                                                    Logger.w(
                                                                                                        "PlaylistScreen",
                                                                                                        "downloadState: $downloadState",
                                                                                                    )
                                                                                                    viewModel.onUIEvent(PlaylistUIEvent.Download)
                                                                                                },
                                                                                        contentAlignment = Alignment.Center,
                                                                                    ) {
                                                                                        Icon(
                                                                                            imageVector = SimpIcons.DownloadForOffline,
                                                                                            tint = Color.White,
                                                                                            contentDescription = "Download",
                                                                                            modifier = Modifier.size(22.dp),
                                                                                        )
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                // Glass overlays — siblings of the source, over the strip the column reserved.
                                                Box(Modifier.padding(start = 12.dp)) {
                                                    LiquidGlassIconButton(
                                                        backdrop = headerBackdrop,
                                                        imageVector = SimpIcons.ArrowBackIosNew,
                                                        shape = RoundedCornerShape(24.dp),
                                                        // Same directional style as the like/⋯ pill, a touch thicker. The default
                                                        // width of 0.5.dp becomes a ~2px stroke (HighlightModifier: ceil(width.toPx()) * 2),
                                                        // which reads along the pill's long edge but vanishes around a 48dp circle. 1.dp
                                                        // is the smallest step up that stays visible without looking like a border.
                                                        highlight = Highlight(width = 1.dp),
                                                        modifier =
                                                            Modifier
                                                                .align(Alignment.TopStart)
                                                                .padding(12.dp)
                                                                .windowInsetsPadding(WindowInsets.statusBars)
                                                                .size(48.dp),
                                                    ) {
                                                        navController.navigateUp()
                                                    }
                                                }
                                                Row(
                                                    modifier =
                                                        Modifier
                                                            .align(Alignment.TopEnd)
                                                            .windowInsetsPadding(WindowInsets.statusBars)
                                                            .padding(end = 32.dp, top = 16.dp)
                                                            .height(48.dp)
                                                            .liquidGlass(headerBackdrop, RoundedCornerShape(24.dp)),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (!data.isRadio) {
                                                        Box(
                                                            modifier = Modifier.size(48.dp),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            HeartCheckBox(
                                                                size = 28,
                                                                checked = liked,
                                                                onStateChange = {
                                                                    viewModel.onUIEvent(PlaylistUIEvent.Favorite)
                                                                },
                                                            )
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            showSearchBar = !showSearchBar
                                                        },
                                                    ) {
                                                        Icon(SimpIcons.Search, null, tint = Color.White)
                                                    }
                                                    IconButton(
                                                        onClick = onPlaylistMoreClick,
                                                    ) {
                                                        Icon(
                                                            imageVector = SimpIcons.MoreVert,
                                                            contentDescription = "More",
                                                            tint = Color.White,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .wrapContentHeight(),
                                        ) {
                                            Column(Modifier.padding(horizontal = 32.dp)) {
                                                if (isPortrait) {
                                                    if (playlistDescription.isNotEmpty()) {
                                                        DescriptionView(
                                                            text = playlistDescription,
                                                            limitLine = 2,
                                                            color = Color(0xD9FFFFFF),
                                                            textAlign = TextAlign.Center,
                                                            expandButtonAlignment = Alignment.CenterHorizontally,
                                                            onTimeClicked = {},
                                                            onURLClicked = { url -> uriHandler.openUri(url) },
                                                            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
                                                        )
                                                    }
                                                    // Apple Music-style action row:
                                                    // [Shuffle][Play pill][Download/More] (cluster centered, all 48dp matching size)
                                                    val normalizedQueueId = playingPlaylistId?.removePrefix("VL")
                                                    val normalizedDataId = data.id.removePrefix("VL")
                                                    val shuffleId = data.shuffleEndpoint?.playlistId?.removePrefix("VL")
                                                    // The queue can belong to this playlist while paused (or started via
                                                    // shuffle / Home VL-prefixed endpoint); resume instead of restarting.
                                                    val isThisPlaylist =
                                                        normalizedQueueId != null &&
                                                            (
                                                                normalizedQueueId == normalizedDataId ||
                                                                    (shuffleId != null && normalizedQueueId == shuffleId)
                                                            )
                                                    val isThisPlaying = isPlaying && isThisPlaylist
                                                    Row(
                                                        modifier =
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .padding(top = 8.dp, bottom = 12.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        if (!data.isRadio) {
                                                            Box(
                                                                modifier =
                                                                    Modifier
                                                                        .size(48.dp)
                                                                        .clip(CircleShape)
                                                                        .background(Color.White.copy(alpha = 0.12f))
                                                                        .clickable {
                                                                            viewModel.onUIEvent(PlaylistUIEvent.Shuffle)
                                                                        },
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                Icon(
                                                                    imageVector = SimpIcons.Shuffle,
                                                                    contentDescription = "Shuffle",
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(22.dp),
                                                                )
                                                            }
                                                        }
                                                        Box(
                                                            modifier =
                                                                Modifier
                                                                    .height(48.dp)
                                                                    .widthIn(min = 110.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color.White)
                                                                    .clickable {
                                                                        if (isThisPlaylist) {
                                                                            sharedViewModel.onUIEvent(UIEvent.PlayPause)
                                                                        } else {
                                                                            viewModel.onUIEvent(PlaylistUIEvent.PlayAll)
                                                                        }
                                                                    }.padding(horizontal = 20.dp),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Icon(
                                                                    imageVector =
                                                                        if (isThisPlaying) SimpIcons.Pause else SimpIcons.PlayArrow,
                                                                    contentDescription = null,
                                                                    tint = Color.Black,
                                                                    modifier = Modifier.size(22.dp),
                                                                )
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text(
                                                                    text = if (isThisPlaying) "Pause" else "Play",
                                                                    color = Color.Black,
                                                                    style = typo().labelLarge,
                                                                )
                                                            }
                                                        }
                                                        if (!data.isRadio) {
                                                            Box(
                                                                modifier =
                                                                    Modifier
                                                                        .size(48.dp)
                                                                        .clip(CircleShape)
                                                                        .background(Color.White.copy(alpha = 0.12f)),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                Crossfade(targetState = downloadState) { state ->
                                                                    when (state) {
                                                                        DownloadState.STATE_DOWNLOADED -> {
                                                                            Box(
                                                                                modifier =
                                                                                    Modifier
                                                                                        .fillMaxSize()
                                                                                        .clickable {
                                                                                            showRemoveDownloadDialog = true
                                                                                        },
                                                                                contentAlignment = Alignment.Center,
                                                                            ) {
                                                                                Icon(
                                                                                    painter = painterResource(Res.drawable.baseline_downloaded),
                                                                                    tint = Color(0xFF00A0CB),
                                                                                    contentDescription = "",
                                                                                    modifier = Modifier.size(22.dp),
                                                                                )
                                                                            }
                                                                        }

                                                                        DownloadState.STATE_DOWNLOADING -> {
                                                                            Box(
                                                                                modifier =
                                                                                    Modifier
                                                                                        .fillMaxSize()
                                                                                        .clickable {
                                                                                            showCancelDownloadDialog = true
                                                                                        },
                                                                                contentAlignment = Alignment.Center,
                                                                            ) {
                                                                                DownloadingIndicator(
                                                                                    modifier = Modifier.size(28.dp),
                                                                                )
                                                                            }
                                                                        }

                                                                        else -> {
                                                                            Box(
                                                                                modifier =
                                                                                    Modifier
                                                                                        .fillMaxSize()
                                                                                        .clickable {
                                                                                            Logger.w(
                                                                                                "PlaylistScreen",
                                                                                                "downloadState: $downloadState",
                                                                                            )
                                                                                            viewModel.onUIEvent(PlaylistUIEvent.Download)
                                                                                        },
                                                                                contentAlignment = Alignment.Center,
                                                                            ) {
                                                                                Icon(
                                                                                    imageVector = SimpIcons.DownloadForOffline,
                                                                                    tint = Color.White,
                                                                                    contentDescription = "Download",
                                                                                    modifier = Modifier.size(22.dp),
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }
                    } else {
                        item {
                            val density = LocalDensity.current
                            Spacer(
                                Modifier.height(
                                    with(density) { searchBarHeightPx.toDp() },
                                ),
                            )
                        }
                    }
                    val isEditablePlaylist = isYourYouTubePlaylist && !data.isRadio && data.id.removePrefix("VL") != "LM"
                    if (!showSearchBar && isEditablePlaylist) {
                        if (!selectionState.isActive) {
                            item(key = "add_a_song_row", contentType = "add_a_song_row") {
                                AddSongToPlaylistRow(onClick = { showAddSongSheet = true })
                            }
                        }
                        if (filteredTrack.isEmpty() && tracksListState == ListState.PAGINATION_EXHAUST) {
                            item(key = "playlist_no_tracks_yet", contentType = "empty_hint") {
                                Text(
                                    text = stringResource(Res.string.playlist_no_tracks_yet),
                                    style = typo().bodyMedium,
                                    color = Color(0xC4FFFFFF),
                                    textAlign = TextAlign.Center,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 20.dp),
                                )
                            }
                        }
                    }
                    val onLongClickItem: ((String) -> Unit)? =
                        if (selectionState.isActive) null else { videoId -> selectionState.start(videoId) }
                    val onSelectToggleItem: (String) -> Unit = { videoId -> selectionState.toggle(videoId) }
                    items(
                        count = filteredTrack.size,
                        key = { index -> filteredTrackKeys.getOrNull(index) ?: "item_$index" },
                        contentType = { "track_row" },
                    ) { index ->
                        val item = filteredTrack.getOrNull(index)
                        if (item != null) {
                            SongFullWidthItems(
                                forceDark = true,
                                isPlaying = playingTrack?.videoId == item.videoId,
                                track = item,
                                localSongOverride = localSongById[item.videoId],
                                hasLocalSongOverride = true,
                                onMoreClickListener = onItemMoreClick,
                                onClickListener = onPlaylistItemClick,
                                onAddToQueue = onAddToQueueItem,
                                selectionMode = selectionState.isActive,
                                isSelected = selectionState.isSelected(item.videoId),
                                onLongClick = onLongClickItem,
                                onSelectToggle = onSelectToggleItem,
                                modifier = Modifier,
                            )
                        }
                    }
                    if (!showSearchBar || query.isEmpty()) {
                        if (tracksListState == ListState.PAGINATING && filteredTrack.isNotEmpty()) {
                            item(key = "tracks_loading_more", contentType = "tracks_loading_more") {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        if (isEditablePlaylist && (suggestionsLoading || suggestedTracks.isNotEmpty() || suggestionsReloadParams != null)) {
                            item(key = "playlist_suggestions_section", contentType = "playlist_suggestions") {
                                PlaylistSuggestionsSection(
                                    suggestions = suggestedTracks,
                                    isLoading = suggestionsLoading,
                                    canReload = suggestionsReloadParams != null,
                                    addingVideoIds = addingSuggestionIds,
                                    playingVideoId = playingTrack?.videoId,
                                    isPlaybackActive = isPlaying,
                                    onPlayTrack = { track -> viewModel.playSuggestedTrack(track) },
                                    onAddTrack = { track -> viewModel.addSuggestedTrack(track) },
                                    onReload = { viewModel.reloadSuggestions() },
                                )
                            }
                        }
                        if (relatedPlaylists.isNotEmpty()) {
                            item(key = "related_playlists_section", contentType = "related_playlists") {
                                val platformContext = LocalPlatformContext.current
                                RelatedPlaylistsSection(
                                    relatedPlaylists = relatedPlaylists,
                                    onPlaylistClick = { related ->
                                        primeCollectionArtworkNavigation(
                                            platformContext = platformContext,
                                            collectionId = related.browseId,
                                            rawThumbUrl = related.thumbnails.lastOrNull()?.url,
                                        )
                                        navController.navigate(
                                            PlaylistDestination(
                                                playlistId = related.browseId,
                                                isYourYouTubePlaylist = false,
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                    when (tracksListState) {
                        ListState.ERROR -> {
                            item(contentType = "tracks_error") {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(64.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.error),
                                        style = typo().bodyMedium,
                                    )
                                }
                            }
                            item(contentType = "end_of_page") {
                                EndOfPage()
                            }
                        }

                        else -> {
                            item(contentType = "end_of_page") {
                                EndOfPage()
                            }
                        }
                    }
                }
                VerticalScrollBar(
                    scrollState = lazyState,
                    modifier = Modifier.padding(bottom = DesktopMiniPlayerClearance),
                )

                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = SearchBarEnter,
                    exit = SearchBarExit,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { searchBarHeightPx = it.size.height }
                            .tintedBarBlur(hazeState, mutedPaletteBgState.value, 0.55f),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                                    .windowInsetsPadding(WindowInsets.statusBars),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RippleIconButton(
                                imageVector = SimpIcons.ArrowBackIosNew,
                            ) {
                                navController.navigateUp()
                            }
                            SearchBar(
                                modifier =
                                    Modifier
                                        .height(50.dp)
                                        .padding(horizontal = 12.dp)
                                        .weight(1f),
                                colors =
                                    SearchBarDefaults.colors().copy(
                                        containerColor = Color.Transparent,
                                    ),
                                inputField = {
                                    CompositionLocalProvider(LocalTextStyle provides typo().bodySmall) {
                                        SearchBarDefaults.InputField(
                                            query = query,
                                            onQueryChange = { query = it },
                                            onSearch = { showSearchBar = false },
                                            expanded = showSearchBar,
                                            onExpandedChange = { showSearchBar = it },
                                            placeholder = {
                                                Text(
                                                    stringResource(Res.string.search),
                                                    style = typo().bodyMedium,
                                                )
                                            },
                                        )
                                    }
                                },
                                expanded = false,
                                onExpandedChange = {},
                                windowInsets = WindowInsets(0, 0, 0, 0),
                            ) {
                            }
                            IconButton(
                                onClick = {
                                    showSearchBar = !showSearchBar
                                },
                            ) {
                                Icon(SimpIcons.Close, null, tint = Color.White)
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = selectionState.isActive,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    SongSelectionTopAppBar(
                        state = selectionState,
                        onSelectAll = {
                            selectionState.toggleSelectAll(filteredTrack.map { it.videoId })
                        },
                        onOpenActions = { showSelectionSheet = true },
                        modifier =
                            Modifier.tintedBarBlur(hazeState, mutedPaletteBgState.value, 0.55f),
                    )
                }
                if (showSelectionSheet) {
                    val selectedIds = selectionState.selected.toList()
                    SelectedSongsBottomSheet(
                        count = selectedIds.size,
                        onDismiss = { showSelectionSheet = false },
                        onPlayNext = {
                            selectionViewModel.playNext(selectedIds)
                            selectionState.exit()
                        },
                        onAddToQueue = {
                            selectionViewModel.addToQueue(selectedIds)
                            selectionState.exit()
                        },
                        onAddToPlaylist = { showSelectionAddToPlaylist = true },
                        onDownload = {
                            selectionViewModel.download(selectedIds)
                            selectionState.exit()
                        },
                        onAddToFavorite = {
                            selectionViewModel.addToFavorite(selectedIds)
                            selectionState.exit()
                        },
                    )
                }
                if (showSelectionAddToPlaylist) {
                    val selectedIds = selectionState.selected.toList()
                    val localPlaylists by selectionViewModel.listLocalPlaylist.collectAsStateWithLifecycle()
                    AddToPlaylistModalBottomSheet(
                        isBottomSheetVisible = true,
                        listLocalPlaylist = localPlaylists,
                        listYouTubePlaylist = emptyList(),
                        onDismiss = { showSelectionAddToPlaylist = false },
                        onClick = { playlist ->
                            selectionViewModel.addToPlaylist(playlist.id, selectedIds)
                            selectionState.exit()
                        },
                        onYTPlaylistClick = {},
                    )
                }
                if (showAddSongSheet) {
                    AddSongToPlaylistSheet(
                        existingVideoIds = trackById.keys,
                        onAddTrack = { track -> viewModel.addTrackToPlaylist(track) },
                        onDismiss = { showAddSongSheet = false },
                    )
                }
                if (itemBottomSheetShow && currentItem != null) {
                    val track = currentItem?.toSongEntity() ?: return@Box
                    NowPlayingBottomSheet(
                        onDismiss = {
                            itemBottomSheetShow = false
                            currentItem = null
                        },
                        navController = navController,
                        song = track,
                        onDownloadTrack = { song ->
                            viewModel.ensureTrackLinkedInPlaylist(song)
                        },
                    )
                }
                if (playlistBottomSheetShow) {
                    Logger.w("PlaylistScreen", "PlaylistBottomSheet")
                    val addToQueue = {
                        viewModel.getFullTracks { track ->
                            sharedViewModel.addListToQueue(
                                track.toCollection(arrayListOf()),
                            )
                        }
                    }
                    PlaylistBottomSheet(
                        onDismiss = { playlistBottomSheetShow = false },
                        playlistId = data.id,
                        playlistName = data.title,
                        isYourYouTubePlaylist = isYourYouTubePlaylist && !data.isRadio,
                        onSaveToLocal = {
                            viewModel.getFullTracks { track ->
                                viewModel.saveToLocal(track)
                            }
                        },
                        onEditTitle = { newTitle ->
                            viewModel.updatePlaylistTitle(newTitle, data.id)
                        },
                        onAddToQueue = if (data.isRadio) null else addToQueue,
                        onDeletePlaylist =
                            if (isYourYouTubePlaylist && !data.isRadio && !isLikedMusicPlaylistId(data.id)) {
                                {
                                    viewModel.deletePlaylist(data.id) {
                                        navController.navigateUp()
                                    }
                                }
                            } else {
                                null
                            },
                    )
                }
                if (showCancelDownloadDialog) {
                    AlertDialog(
                        containerColor = rememberSurfaceDarkColors().container,
                        titleContentColor = rememberSurfaceDarkColors().content,
                        textContentColor = rememberSurfaceDarkColors().content,
                        title = { Text(text = stringResource(Res.string.cancel_download_confirm_title)) },
                        text = { Text(text = stringResource(Res.string.cancel_download_confirm_body, data.title)) },
                        onDismissRequest = { showCancelDownloadDialog = false },
                        confirmButton = {
                            TextButton(onClick = {
                                showCancelDownloadDialog = false
                                viewModel.cancelPlaylistDownload()
                            }) {
                                Text(text = stringResource(Res.string.yes))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCancelDownloadDialog = false }) {
                                Text(text = stringResource(Res.string.cancel))
                            }
                        },
                    )
                }
                if (showRemoveDownloadDialog) {
                    AlertDialog(
                        containerColor = rememberSurfaceDarkColors().container,
                        titleContentColor = rememberSurfaceDarkColors().content,
                        textContentColor = rememberSurfaceDarkColors().content,
                        title = { Text(text = stringResource(Res.string.remove_collection_download_confirm_title)) },
                        text = { Text(text = stringResource(Res.string.remove_collection_download_confirm_body, data.title)) },
                        onDismissRequest = { showRemoveDownloadDialog = false },
                        confirmButton = {
                            TextButton(onClick = {
                                showRemoveDownloadDialog = false
                                viewModel.removePlaylistDownload()
                            }) {
                                Text(text = stringResource(Res.string.yes))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showRemoveDownloadDialog = false }) {
                                Text(text = stringResource(Res.string.cancel))
                            }
                        },
                    )
                }
                AnimatedVisibility(
                    visible = shouldHideTopBar && !showSearchBar && !selectionState.isActive,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    TopAppBar(
                        windowInsets =
                            TopAppBarDefaults.windowInsets.exclude(
                                TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Start),
                            ),
                        title = {
                            Text(
                                text = data.title,
                                style = typo().titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .wrapContentHeight(
                                            align = Alignment.CenterVertically,
                                        ),
                            )
                        },
                        navigationIcon = {
                            Box(Modifier.padding(horizontal = 5.dp)) {
                                RippleIconButton(
                                    SimpIcons.ArrowBackIosNew,
                                    Modifier
                                        .size(32.dp),
                                    true,
                                ) {
                                    navController.navigateUp()
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    showSearchBar = !showSearchBar
                                },
                            ) {
                                Icon(SimpIcons.Search, null, tint = Color.White)
                            }
                        },
                        colors =
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                            ),
                        modifier =
                            Modifier.tintedBarBlur(hazeState, mutedPaletteBgState.value, 0.55f),
                    )
                }
            }

            PlaylistLoadPhase.Loading -> {
                var showSpinner by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(150L)
                    showSpinner = true
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                ) {
                    AnimatedVisibility(
                        visible = showSpinner,
                        enter = fadeIn(animationSpec = tween(180)),
                        exit = fadeOut(animationSpec = tween(120)),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        CenterLoadingBox(
                            modifier = Modifier.size(80.dp),
                        )
                    }
                    AnimatedVisibility(
                        visible = showSpinner,
                        enter = fadeIn(animationSpec = tween(180)),
                        exit = fadeOut(animationSpec = tween(120)),
                        modifier =
                            Modifier
                                .align(Alignment.TopStart)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        RippleIconButton(
                            imageVector = SimpIcons.ArrowBackIosNew,
                            modifier = Modifier.size(48.dp),
                        ) {
                            navController.navigateUp()
                        }
                    }
                }
            }

            PlaylistLoadPhase.Error -> {
                val errState = uiState as? PlaylistUIState.Error
                val errMsg = "${stringResource(Res.string.error)}: ${errState?.message}"
                LaunchedEffect(errState) {
                    viewModel.makeToast(errMsg)
                    navController.navigateUp()
                }
            }
        }
        if (isReadyToReveal && showRevealCurtain) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(Color.Black.copy(alpha = revealScrimAlpha.value))
                        },
            )
        }
    }
}

private enum class PlaylistLoadPhase {
    Loading,
    Success,
    Error,
}

private const val LIKED_HEADER_BLUR_TEX_PX = 144
private const val LIKED_HEADER_BLUR_RADIUS = 13

@Composable
private fun LikedMusicPlaylistHeader(
    title: String,
    authorName: String,
    categoryLabel: String,
    description: String,
    initialArtwork: ImageBitmap?,
    fallbackThumbnailUrl: String?,
    isPortrait: Boolean,
    isThisPlaying: Boolean,
    downloadState: Int,
    bottomFadeColor: Color,
    onArtworkLoaded: (ImageBitmap) -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    onMoreClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onPlayClick: () -> Unit,
    onUrlClick: (String) -> Unit,
) {
    val headerBackdrop = rememberBackdrop(Color.Black)
    val horizontalPadding = if (isPortrait) 16.dp else 32.dp
    val headerGradient =
        remember(bottomFadeColor) {
            Brush.verticalGradient(
                colors =
                    listOf(
                        Color(0xFF3E1F5E),
                        Color(0xFF231037),
                        bottomFadeColor,
                    ),
            )
        }
    val headerScrim =
        remember(bottomFadeColor) {
            Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.48f),
                0.42f to Color.Black.copy(alpha = 0.52f),
                0.72f to bottomFadeColor.copy(alpha = 0.84f),
                0.90f to bottomFadeColor.copy(alpha = 0.96f),
                1.0f to bottomFadeColor,
            )
        }
    val likedBadgeBrush =
        remember {
            Brush.linearGradient(
                colors =
                    listOf(
                        Color(0xFF7B68EE),
                        Color(0xFFE048A7),
                    ),
            )
        }
    val likedTitleFont = Font(Res.font.poppins_bold, FontWeight.Bold, FontStyle.Normal)
    val baseTitleStyle = typo().headlineSmall
    val likedTitleStyle =
        remember(likedTitleFont, baseTitleStyle) {
            baseTitleStyle.copy(
                fontFamily = FontFamily(likedTitleFont),
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.25).sp,
            )
        }

    var activeArtworkUrl by remember { mutableStateOf(YOUTUBE_LIKED_MUSIC_THUMBNAIL_URL) }
    var loadedArtwork by remember { mutableStateOf<ImageBitmap?>(null) }
    val sourceArtwork = initialArtwork ?: loadedArtwork
    var blurredBackdrop by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(sourceArtwork) {
        val art = sourceArtwork ?: return@LaunchedEffect
        val frosted =
            withContext(Dispatchers.Default) {
                runCatching {
                    blurImageBitmap(
                        source = art,
                        targetWidth = LIKED_HEADER_BLUR_TEX_PX,
                        targetHeight = LIKED_HEADER_BLUR_TEX_PX,
                        radius = LIKED_HEADER_BLUR_RADIUS,
                    )
                }.getOrNull()
            }
        if (frosted != null) {
            blurredBackdrop = frosted
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Backdrop SOURCE (blurred "like" artwork + scrim + foreground content — NO Liquid Glass here).
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .layerBackdrop(headerBackdrop)
                    .background(headerGradient),
        ) {
            if (initialArtwork == null) {
                val likedArtworkRequest =
                    com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                        rawUrl = activeArtworkUrl,
                        targetPx = com.maxrave.simpmusic.utils.THUMB_BACKDROP_PX,
                        crossfadeMs = 0,
                        reuseExistingRamPlaceholder = false,
                    )
                AsyncImage(
                    model = likedArtworkRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onSuccess = { result ->
                        val bmp = result.result.image.toImageBitmap()
                        loadedArtwork = bmp
                        onArtworkLoaded(bmp)
                    },
                    onError = {
                        val fallback = fallbackThumbnailUrl?.takeIf { it.isNotBlank() && it != activeArtworkUrl }
                        if (fallback != null) {
                            activeArtworkUrl = fallback
                        }
                    },
                    modifier = Modifier.size(1.dp).graphicsLayer { alpha = 0f },
                )
            }

            Crossfade(
                targetState = blurredBackdrop,
                animationSpec = tween(350),
                label = "likedMusicBlurredBackdrop",
                modifier = Modifier.matchParentSize(),
            ) { frosted ->
                if (frosted != null) {
                    Image(
                        bitmap = frosted,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Medium,
                        alpha = 0.58f,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .background(headerScrim),
            )

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = horizontalPadding)
                        .padding(top = 68.dp, bottom = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(likedBadgeBrush),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SimpIcons.ThumbUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = likedTitleStyle,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle = buildCollectionMetadataSubtitle(authorName, categoryLabel)
                        if (subtitle.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = typo().bodyMedium,
                                color = Color(0xC4FFFFFF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(onClick = onAuthorClick),
                            )
                        }
                    }
                }

                if (description.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    DescriptionView(
                        text = description,
                        limitLine = 3,
                        color = Color(0xC4FFFFFF),
                        onTimeClicked = {},
                        onURLClicked = onUrlClick,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable(onClick = onDownloadClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Crossfade(targetState = downloadState) { state ->
                            when (state) {
                                DownloadState.STATE_DOWNLOADED -> {
                                    Icon(
                                        painter = painterResource(Res.drawable.baseline_downloaded),
                                        tint = Color(0xFF00A0CB),
                                        contentDescription = "",
                                        modifier = Modifier.size(22.dp),
                                    )
                                }

                                DownloadState.STATE_DOWNLOADING -> {
                                    DownloadingIndicator(
                                        modifier = Modifier.size(28.dp),
                                    )
                                }

                                else -> {
                                    Icon(
                                        imageVector = SimpIcons.DownloadForOffline,
                                        tint = Color.White,
                                        contentDescription = "Download",
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable(onClick = onShuffleClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = SimpIcons.Shuffle,
                                contentDescription = "Shuffle",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Box(
                            modifier =
                                Modifier
                                    .height(48.dp)
                                    .widthIn(min = 110.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable(onClick = onPlayClick)
                                    .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isThisPlaying) SimpIcons.Pause else SimpIcons.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isThisPlaying) "Pause" else "Play",
                                    color = Color.Black,
                                    style = typo().labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Liquid Glass overlays (siblings of backdrop source; Search + More only, no Heart on LM).
        Row(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .windowInsetsPadding(WindowInsets.statusBars),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassIconButton(
                backdrop = headerBackdrop,
                imageVector = SimpIcons.ArrowBackIosNew,
                modifier = Modifier.size(48.dp),
                onClick = onBackClick,
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier =
                    Modifier
                        .height(48.dp)
                        .liquidGlass(headerBackdrop, RoundedCornerShape(24.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onSearchClick) {
                    Icon(SimpIcons.Search, null, tint = Color.White)
                }
                IconButton(onClick = onMoreClick) {
                    Icon(
                        imageVector = SimpIcons.MoreVert,
                        contentDescription = "More",
                        tint = Color.White,
                    )
                }
            }
        }
    }
}