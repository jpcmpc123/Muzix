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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.kmpalette.rememberPaletteState
import com.kyant.backdrop.highlight.Highlight
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.extension.barBlurStyle
import com.maxrave.simpmusic.extension.tintedBarBlur
import com.maxrave.simpmusic.ui.component.DownloadingIndicator
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.extension.artworkScrimBrush
import com.maxrave.simpmusic.extension.getColorFromPalette
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.mouseDragScroll
import com.maxrave.simpmusic.extension.rememberPaletteColorState
import com.maxrave.simpmusic.ui.component.AddToPlaylistModalBottomSheet
import com.maxrave.simpmusic.ui.component.CenterLoadingBox
import com.maxrave.simpmusic.ui.component.DescriptionView
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.HeartCheckBox
import com.maxrave.simpmusic.ui.component.HomeItemContentPlaylist
import com.maxrave.simpmusic.ui.component.LiquidGlassIconButton
import com.maxrave.simpmusic.ui.component.NowPlayingBottomSheet
import com.maxrave.simpmusic.ui.component.PlaylistBottomSheet
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.component.SongFullWidthItems
import com.maxrave.simpmusic.ui.component.liquidGlass
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.component.rememberSurfaceDarkColors
import com.maxrave.simpmusic.ui.component.selection.SelectedSongsBottomSheet
import com.maxrave.simpmusic.ui.component.selection.SongSelectionTopAppBar
import com.maxrave.simpmusic.ui.component.selection.rememberSongSelectionState
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.DownloadForOffline
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.seed
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.AlbumViewModel
import com.maxrave.simpmusic.viewModel.LocalPlaylistState
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.SongSelectionViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import com.maxrave.simpmusic.extension.glassHazeSource
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.maxrave.domain.repository.SongRepository
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import com.maxrave.simpmusic.utils.buildCollectionMetadataSubtitle
import com.maxrave.simpmusic.utils.formatCollectionDurationLabel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.album
import simpmusic.composeapp.generated.resources.album_recommendations_title
import simpmusic.composeapp.generated.resources.baseline_downloaded
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.cancel_download_confirm_body
import simpmusic.composeapp.generated.resources.cancel_download_confirm_title
import simpmusic.composeapp.generated.resources.duration_hours_short
import simpmusic.composeapp.generated.resources.duration_minutes_short
import simpmusic.composeapp.generated.resources.other_version
import simpmusic.composeapp.generated.resources.remove_collection_download_confirm_body
import simpmusic.composeapp.generated.resources.remove_collection_download_confirm_title
import simpmusic.composeapp.generated.resources.yes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumScreen(
    browseId: String,
    navController: NavController,
    viewModel: AlbumViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val uriHandler = LocalUriHandler.current

    val playingVideoId by viewModel.nowPlayingVideoId.collectAsStateWithLifecycle()

    val queueData by sharedViewModel.getQueueDataState().collectAsStateWithLifecycle()
    val playingPlaylistId by remember {
        derivedStateOf {
            queueData?.data?.playlistId
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val songRepository: SongRepository = koinInject()

    var showBottomSheet by rememberSaveable { mutableStateOf(false) }
    var albumBottomSheetShow by rememberSaveable { mutableStateOf(false) }
    var chosenSong: Track? by remember { mutableStateOf(null) }
    var showCancelDownloadDialog by rememberSaveable { mutableStateOf(false) }
    var showRemoveDownloadDialog by rememberSaveable { mutableStateOf(false) }

    val selectionState = rememberSongSelectionState()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    var showSelectionAddToPlaylist by rememberSaveable { mutableStateOf(false) }


    LaunchedEffect(browseId) {
        if (uiState.browseId != browseId || uiState.loadState == LocalPlaylistState.PlaylistLoadState.Error) {
            viewModel.updateBrowseId(browseId)
        }
    }

    val lazyState = rememberLazyListState()
    val firstItemVisible by remember {
        derivedStateOf {
            lazyState.firstVisibleItemIndex == 0
        }
    }
    var shouldHideTopBar by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(key1 = firstItemVisible) {
        shouldHideTopBar = !firstItemVisible
    }
    val paletteState = rememberPaletteState()
    val hazeState =
        rememberHazeState()
    var bitmap by remember(browseId) {
        mutableStateOf<ImageBitmap?>(null)
    }
    // Track which thumbnail identity we've already extracted a palette from.
    // Prevents palette flash when LazyColumn recycles the header item on scroll or
    // when cached vs browse responses vary only in Google image size suffix (=w544 vs =w1200).
    var paletteGeneratedFor by remember(browseId) {
        mutableStateOf<String?>(null)
    }
    val thumbIdentity =
        remember(uiState.thumbnail) {
            uiState.thumbnail?.takeIf { it.isNotBlank() }?.let { com.maxrave.simpmusic.utils.artworkIdentityKey(it) }
        }
    val isAlbumSuccess = uiState.loadState == LocalPlaylistState.PlaylistLoadState.Success

    var heroPrepDone by remember(browseId) { mutableStateOf(false) }
    var heroVisualReady by remember(browseId) { mutableStateOf(false) }
    val hintThumbUrl = remember(browseId) { com.maxrave.simpmusic.utils.ArtworkHintCache.get(browseId) }
    val openStartedAtMs = remember(browseId) { System.currentTimeMillis() }
    var loadReadyAtMs by remember(browseId) { mutableStateOf<Long?>(null) }
    var heroTimingLogged by remember(browseId) { mutableStateOf(false) }
    val platformContext = coil3.compose.LocalPlatformContext.current

    LaunchedEffect(browseId, hintThumbUrl, platformContext) {
        if (!hintThumbUrl.isNullOrBlank()) {
            com.maxrave.simpmusic.utils.enqueueArtworkPrefetch(
                platformContext = platformContext,
                rawUrl = hintThumbUrl,
                targetPx = com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX,
            )
        }
    }

    LaunchedEffect(heroVisualReady, isAlbumSuccess, uiState.listTrack, uiState.otherVersion, uiState.similarAlbums, platformContext) {
        if (!heroVisualReady || !isAlbumSuccess) return@LaunchedEffect
        if (uiState.listTrack.isEmpty() && uiState.otherVersion.isEmpty() && uiState.similarAlbums.isEmpty()) return@LaunchedEffect
        kotlinx.coroutines.delay(320L)
        com.maxrave.simpmusic.utils.enqueueTrackArtworkPrefetch(
            platformContext = platformContext,
            rawUrls =
                uiState.listTrack.map { it.thumbnails?.lastOrNull()?.url } +
                    uiState.otherVersion.map { it.thumbnails?.lastOrNull()?.url } +
                    uiState.similarAlbums.map { it.thumbnails?.lastOrNull()?.url },
        )
    }

    LaunchedEffect(browseId, isAlbumSuccess, thumbIdentity, platformContext) {
        if (!isAlbumSuccess) {
            if (uiState.loadState == LocalPlaylistState.PlaylistLoadState.Loading && !heroPrepDone) {
                heroVisualReady = false
            }
            return@LaunchedEffect
        }
        val thumbUrl = uiState.thumbnail
        val thumbKey = thumbIdentity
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
                        "screen=Album id=$browseId afterLoadMs=${nowMs - (loadReadyAtMs ?: nowMs)} totalMs=${nowMs - openStartedAtMs} source=${prep.source}",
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

    LaunchedEffect(bitmap, thumbIdentity) {
        val bm = bitmap
        val thumbKey = thumbIdentity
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
    val dominantColor = uiState.colors.firstOrNull() ?: Color.Black
    // Apple Music-style page background from the artwork's dominant tone, held and faded (see UIExt.rememberPaletteColor).
    val mutedPaletteBgState = rememberPaletteColorState(paletteState.palette)

    // Stable, position-free item keys: a track keeps its key when the list changes around
    // it; a repeated track gets an occurrence suffix, never its index.
    val albumTrackKeys =
        remember(uiState.listTrack) {
            val seen = mutableMapOf<String, Int>()
            uiState.listTrack.map { track ->
                val occurrence = seen.getOrDefault(track.videoId, 0)
                seen[track.videoId] = occurrence + 1
                if (occurrence == 0) track.videoId else "${track.videoId}#$occurrence"
            }
        }

    // One batch query for the stored rows of every track on this screen; rows used to
    // run one Room flow each just to learn their download state and live flag.
    val albumTrackIds = remember(uiState.listTrack) { uiState.listTrack.map { it.videoId }.distinct() }
    val localSongs by remember(albumTrackIds) {
        if (albumTrackIds.isEmpty()) flowOf(emptyList()) else songRepository.getSongsByListVideoIdAsFlow(albumTrackIds)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val localSongById = remember(localSongs) { localSongs.associateBy { it.videoId } }

    val effectiveLoadState =
        when {
            uiState.loadState == LocalPlaylistState.PlaylistLoadState.Error -> LocalPlaylistState.PlaylistLoadState.Error
            uiState.loadState == LocalPlaylistState.PlaylistLoadState.Success && heroPrepDone -> LocalPlaylistState.PlaylistLoadState.Success
            else -> LocalPlaylistState.PlaylistLoadState.Loading
        }

    val revealScrimAlpha = remember(browseId) { Animatable(1f) }
    var showRevealCurtain by remember(browseId) { mutableStateOf(true) }
    val isReadyToReveal = effectiveLoadState == LocalPlaylistState.PlaylistLoadState.Success
    LaunchedEffect(browseId, isReadyToReveal) {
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
        when (effectiveLoadState) {
            LocalPlaylistState.PlaylistLoadState.Success -> {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .drawBehind { drawRect(mutedPaletteBgState.value) }
                            .glassHazeSource(hazeState),
                    state = lazyState,
                ) {
                    item(contentType = "header") {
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
                                        // Apple Music-style: edge-to-edge artwork (taller than square,
                                        // ~half screen height) with title overlay + liquid glass buttons.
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
                                                val albumHeroRequest =
                                                    com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                                                        rawUrl = uiState.thumbnail,
                                                        targetPx = com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX,
                                                        crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS,
                                                        fallbackPlaceholderUrl = hintThumbUrl,
                                                    )
                                                val albumHeroHolder = rememberHolderPainter()
                                                AsyncImage(
                                                    model = albumHeroRequest,
                                                    transform =
                                                        com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                                                            fallbackPlaceholder = albumHeroHolder,
                                                            error = albumHeroHolder,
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
                                                                    "screen=Album id=$browseId afterLoadMs=${nowMs - (loadReadyAtMs ?: nowMs)} totalMs=${nowMs - openStartedAtMs} source=network",
                                                                )
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                                // Subtle bottom gradient — keeps artwork visible behind
                                                // the title text and blends artwork edge seamlessly into
                                                // the muted palette page background (Apple Music style).
                                                // Spans 70% of the artwork (not a fixed 200dp): the shorter
                                                // the ramp, the steeper the alpha, and a steep ramp is what
                                                // makes the fade read as an edge.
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
                                                // Title/artist/year overlay (centered horizontally like Apple Music)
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
                                                        text = uiState.title,
                                                        style = typo().titleLarge,
                                                        color = Color.White,
                                                        maxLines = 2,
                                                        textAlign = TextAlign.Center,
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = uiState.artist.name,
                                                        style = typo().titleSmall,
                                                        color = Color.White,
                                                        textAlign = TextAlign.Center,
                                                        modifier =
                                                            Modifier.clickable {
                                                                uiState.artist.id?.let { channelId ->
                                                                    navController.navigate(
                                                                        ArtistDestination(
                                                                            channelId = channelId,
                                                                        ),
                                                                    )
                                                                }
                                                            },
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    val hoursShort = stringResource(Res.string.duration_hours_short)
                                                    val minutesShort = stringResource(Res.string.duration_minutes_short)
                                                    val albumDurationLabel =
                                                        remember(uiState.listTrack, uiState.length, hoursShort, minutesShort) {
                                                            formatCollectionDurationLabel(
                                                                tracks = uiState.listTrack,
                                                                fallbackRawLength = uiState.length,
                                                                hoursShort = hoursShort,
                                                                minutesShort = minutesShort,
                                                            )
                                                        }
                                                    Text(
                                                        text =
                                                            buildCollectionMetadataSubtitle(
                                                                stringResource(Res.string.album),
                                                                uiState.year,
                                                                albumDurationLabel,
                                                            ),
                                                        style = typo().bodyMedium,
                                                        color = Color(0xC4FFFFFF),
                                                        textAlign = TextAlign.Center,
                                                    )
                                                }
                                            }
                                            // Back button — liquid glass effect (Kyant backdrop)
                                            LiquidGlassIconButton(
                                                backdrop = artworkBackdrop,
                                                imageVector = SimpIcons.ArrowBackIosNew,
                                                modifier =
                                                    Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(12.dp)
                                                        .windowInsetsPadding(WindowInsets.statusBars)
                                                        .size(48.dp),
                                            ) {
                                                navController.navigateUp()
                                            }
                                            // Heart + More — liquid glass pill
                                            Row(
                                                modifier =
                                                    Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(12.dp)
                                                        .windowInsetsPadding(WindowInsets.statusBars)
                                                        .height(48.dp)
                                                        .liquidGlass(artworkBackdrop, RoundedCornerShape(24.dp)),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier.size(48.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    HeartCheckBox(
                                                        size = 28,
                                                        checked = uiState.liked,
                                                        onStateChange = {
                                                            viewModel.setAlbumLike()
                                                        },
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { albumBottomSheetShow = true },
                                                ) {
                                                    Icon(
                                                        imageVector = SimpIcons.MoreVert,
                                                        contentDescription = "More",
                                                        tint = Color.White,
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        // Apple Music desktop header: back and the like/more pair on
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
                                                    val albumDesktopHeroRequest =
                                                        com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                                                            rawUrl = uiState.thumbnail,
                                                            targetPx = com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX,
                                                            crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS,
                                                            fallbackPlaceholderUrl = hintThumbUrl,
                                                        )
                                                    val albumDesktopHeroHolder = rememberHolderPainter()
                                                    AsyncImage(
                                                        model = albumDesktopHeroRequest,
                                                        transform =
                                                            com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                                                                fallbackPlaceholder = albumDesktopHeroHolder,
                                                                error = albumDesktopHeroHolder,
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
                                                                        "screen=Album id=$browseId afterLoadMs=${nowMs - (loadReadyAtMs ?: nowMs)} totalMs=${nowMs - openStartedAtMs} source=network",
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
                                                            text = uiState.title,
                                                            style = typo().headlineSmall,
                                                            color = Color.White,
                                                            maxLines = 2,
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = uiState.artist.name,
                                                            style = typo().titleMedium,
                                                            // The app accent, standing in for the brand red
                                                            // Apple uses on this line.
                                                            color = seed,
                                                            modifier =
                                                                Modifier.clickable {
                                                                    uiState.artist.id?.let { channelId ->
                                                                        navController.navigate(
                                                                            ArtistDestination(
                                                                                channelId = channelId,
                                                                            ),
                                                                        )
                                                                    }
                                                                },
                                                        )
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        val hoursShort = stringResource(Res.string.duration_hours_short)
                                                        val minutesShort = stringResource(Res.string.duration_minutes_short)
                                                        val albumDurationLabel =
                                                            remember(uiState.listTrack, uiState.length, hoursShort, minutesShort) {
                                                                formatCollectionDurationLabel(
                                                                    tracks = uiState.listTrack,
                                                                    fallbackRawLength = uiState.length,
                                                                    hoursShort = hoursShort,
                                                                    minutesShort = minutesShort,
                                                                )
                                                            }
                                                        Text(
                                                            text =
                                                                buildCollectionMetadataSubtitle(
                                                                    stringResource(Res.string.album),
                                                                    uiState.year,
                                                                    albumDurationLabel,
                                                                ),
                                                            style = typo().labelMedium,
                                                            color = Color(0xC4FFFFFF),
                                                        )
                                                        val landscapeDescription = uiState.description?.trim().orEmpty()
                                                        if (landscapeDescription.isNotEmpty()) {
                                                            Spacer(modifier = Modifier.height(10.dp))
                                                            DescriptionView(
                                                                text = landscapeDescription,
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
                                                        // [Shuffle][Play pill][Download] (cluster centered, all 48dp matching size)
                                                        val normalizedQueueId = playingPlaylistId?.removePrefix("VL")
                                                        val isThisAlbum =
                                                            normalizedQueueId != null &&
                                                                (
                                                                    normalizedQueueId == browseId.removePrefix("VL") ||
                                                                        normalizedQueueId == uiState.audioPlaylistId?.removePrefix("VL")
                                                                )
                                                        val isThisPlaying = playingVideoId.isNotEmpty() && isThisAlbum
                                                        Row(
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(vertical = 8.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Box(
                                                                modifier =
                                                                    Modifier
                                                                        .size(48.dp)
                                                                        .clip(CircleShape)
                                                                        .background(Color.White.copy(alpha = 0.12f))
                                                                        .clickable { viewModel.shuffle() },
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
                                                                        .clickable {
                                                                            if (isThisAlbum) {
                                                                                sharedViewModel.onUIEvent(UIEvent.PlayPause)
                                                                            } else {
                                                                                uiState.listTrack.firstOrNull()?.let {
                                                                                    viewModel.playTrack(it)
                                                                                }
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
                                                            Box(
                                                                modifier =
                                                                    Modifier
                                                                        .size(48.dp)
                                                                        .clip(CircleShape)
                                                                        .background(Color.White.copy(alpha = 0.12f)),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                Crossfade(targetState = uiState.downloadState) { state ->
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
                                                                                        .clickable { viewModel.downloadFullAlbum() },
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
                                                Box(
                                                    modifier = Modifier.size(48.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    HeartCheckBox(
                                                        size = 28,
                                                        checked = uiState.liked,
                                                        onStateChange = {
                                                            viewModel.setAlbumLike()
                                                        },
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { albumBottomSheetShow = true },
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
                                            // Apple Music-style action row:
                                            // [Shuffle][Play pill][Download] (cluster centered, all 48dp matching size).
                                            // The landscape header carries its own copy of this cluster beside the
                                            // artwork, so it only belongs here in portrait.
                                            if (isPortrait) {
                                                val albumDescription = uiState.description?.trim().orEmpty()
                                                if (albumDescription.isNotEmpty()) {
                                                    DescriptionView(
                                                        text = albumDescription,
                                                        limitLine = 2,
                                                        color = Color(0xD9FFFFFF),
                                                        textAlign = TextAlign.Center,
                                                        expandButtonAlignment = Alignment.CenterHorizontally,
                                                        onTimeClicked = {},
                                                        onURLClicked = { url -> uriHandler.openUri(url) },
                                                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
                                                    )
                                                }
                                                val normalizedQueueId = playingPlaylistId?.removePrefix("VL")
                                                val isThisAlbum =
                                                    normalizedQueueId != null &&
                                                        (
                                                            normalizedQueueId == browseId.removePrefix("VL") ||
                                                                normalizedQueueId == uiState.audioPlaylistId?.removePrefix("VL")
                                                        )
                                                val isThisPlaying = playingVideoId.isNotEmpty() && isThisAlbum
                                                Row(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .padding(top = 8.dp, bottom = 12.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Box(
                                                        modifier =
                                                            Modifier
                                                                .size(48.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.White.copy(alpha = 0.12f))
                                                                .clickable { viewModel.shuffle() },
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
                                                                .clickable {
                                                                    if (isThisAlbum) {
                                                                        sharedViewModel.onUIEvent(UIEvent.PlayPause)
                                                                    } else {
                                                                        uiState.listTrack.firstOrNull()?.let {
                                                                            viewModel.playTrack(it)
                                                                        }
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
                                                    Box(
                                                        modifier =
                                                            Modifier
                                                                .size(48.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.White.copy(alpha = 0.12f)),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Crossfade(targetState = uiState.downloadState) { state ->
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
                                                                                .clickable { viewModel.downloadFullAlbum() },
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
                    items(count = uiState.trackCount, key = { index ->
                        val item = uiState.listTrack.getOrNull(index)
                        albumTrackKeys.getOrNull(index) ?: "item_$index"
                    }) { index ->
                        val item = uiState.listTrack.getOrNull(index)
                        if (item != null) {
                            SongFullWidthItems(
                                forceDark = true,
                                isPlaying = item.videoId == playingVideoId,
                                index = index,
                                track = item,
                                localSongOverride = localSongById[item.videoId],
                                hasLocalSongOverride = true,
                                onMoreClickListener = {
                                    chosenSong = item
                                    showBottomSheet = true
                                },
                                onClickListener = {
                                    viewModel.playTrack(item)
                                },
                                onAddToQueue = {
                                    sharedViewModel.addListToQueue(
                                        arrayListOf(item),
                                    )
                                },
                                selectionMode = selectionState.isActive,
                                isSelected = selectionState.isSelected(item.videoId),
                                onLongClick = { selectionState.start(it) },
                                onSelectToggle = { selectionState.toggle(it) },
                                modifier = Modifier,
                            )
                        }
                    }
                    item(contentType = "other_version") {
                        AnimatedVisibility(uiState.otherVersion.isNotEmpty()) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(Res.string.other_version),
                                    style = typo().labelMedium,
                                    modifier =
                                        Modifier.padding(
                                            horizontal = 24.dp,
                                            vertical = 8.dp,
                                        ),
                                )
                                val otherVersionRowState = rememberLazyListState()
                                LazyRow(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp).mouseDragScroll(otherVersionRowState),
                                    state = otherVersionRowState,
                                ) {
                                    itemsIndexed(uiState.otherVersion, key = { idx, album -> "other_${album.browseId}_$idx" }) { _, album ->
                                        HomeItemContentPlaylist(
                                            forceDark = true,
                                            onClick = {
                                                navController.navigate(
                                                    AlbumDestination(
                                                        browseId = album.browseId,
                                                    ),
                                                )
                                            },
                                            data = album,
                                            thumbSize = 180.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(contentType = "similar_albums") {
                        AnimatedVisibility(uiState.similarAlbums.isNotEmpty()) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(Res.string.album_recommendations_title),
                                    style = typo().labelMedium,
                                    modifier =
                                        Modifier.padding(
                                            horizontal = 24.dp,
                                            vertical = 8.dp,
                                        ),
                                )
                                val similarAlbumsRowState = rememberLazyListState()
                                LazyRow(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp).mouseDragScroll(similarAlbumsRowState),
                                    state = similarAlbumsRowState,
                                ) {
                                    itemsIndexed(uiState.similarAlbums, key = { idx, album -> "similar_${album.browseId}_$idx" }) { _, album ->
                                        HomeItemContentPlaylist(
                                            forceDark = true,
                                            onClick = {
                                                navController.navigate(
                                                    AlbumDestination(
                                                        browseId = album.browseId,
                                                    ),
                                                )
                                            },
                                            data = album,
                                            thumbSize = 148.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        EndOfPage()
                    }
                }
                VerticalScrollBar(
                    scrollState = lazyState,
                    modifier = Modifier.padding(bottom = DesktopMiniPlayerClearance),
                )
                AnimatedVisibility(
                    visible = shouldHideTopBar && !selectionState.isActive,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    TopAppBar(
                        title = {
                            Text(
                                text = uiState.title,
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
                        colors =
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                            ),
                        modifier =
                            Modifier.tintedBarBlur(hazeState, mutedPaletteBgState.value, 0.55f),
                    )
                }
                AnimatedVisibility(
                    visible = selectionState.isActive,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    SongSelectionTopAppBar(
                        state = selectionState,
                        onSelectAll = {
                            selectionState.toggleSelectAll(uiState.listTrack.map { it.videoId })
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
                        // Deliberately does not exit yet: the playlist picker opens next and
                        // still needs the selection alive.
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
                if (showBottomSheet) {
                    val enrichedSong =
                        chosenSong?.toSongEntity()?.let { raw ->
                            val needsId = raw.albumId.isNullOrBlank()
                            val needsName = raw.albumName.isNullOrBlank() || raw.albumName == "Album"
                            if (needsId || needsName) {
                                raw.copy(
                                    albumId = if (needsId) browseId else raw.albumId,
                                    albumName = if (needsName && uiState.title.isNotBlank()) uiState.title else raw.albumName,
                                )
                            } else {
                                raw
                            }
                        }
                    NowPlayingBottomSheet(
                        onDismiss = {
                            showBottomSheet = false
                            chosenSong = null
                        },
                        navController = navController,
                        song = enrichedSong,
                        onDownloadTrack = { song ->
                            viewModel.ensureTrackLinkedInAlbum(song)
                        },
                    )
                }
                if (albumBottomSheetShow) {
                    PlaylistBottomSheet(
                        onDismiss = { albumBottomSheetShow = false },
                        playlistId = uiState.audioPlaylistId.ifEmpty { browseId },
                        playlistName = uiState.title,
                        isYourYouTubePlaylist = false,
                        onSaveToLocal = {},
                        onAddToQueue = {
                            sharedViewModel.addListToQueue(
                                uiState.listTrack.toCollection(arrayListOf()),
                            )
                        },
                    )
                }
                if (showCancelDownloadDialog) {
                    AlertDialog(
                        containerColor = rememberSurfaceDarkColors().container,
                        titleContentColor = rememberSurfaceDarkColors().content,
                        textContentColor = rememberSurfaceDarkColors().content,
                        title = { Text(text = stringResource(Res.string.cancel_download_confirm_title)) },
                        text = { Text(text = stringResource(Res.string.cancel_download_confirm_body, uiState.title)) },
                        onDismissRequest = { showCancelDownloadDialog = false },
                        confirmButton = {
                            TextButton(onClick = {
                                showCancelDownloadDialog = false
                                viewModel.cancelAlbumDownload()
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
                        text = { Text(text = stringResource(Res.string.remove_collection_download_confirm_body, uiState.title)) },
                        onDismissRequest = { showRemoveDownloadDialog = false },
                        confirmButton = {
                            TextButton(onClick = {
                                showRemoveDownloadDialog = false
                                viewModel.removeAlbumDownload()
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
            }

            LocalPlaylistState.PlaylistLoadState.Error -> {
                com.maxrave.simpmusic.ui.component.ScreenErrorState(
                    forceDark = true,
                    onRetry = { viewModel.updateBrowseId(browseId) },
                    onBack = { navController.navigateUp() },
                )
            }

            LocalPlaylistState.PlaylistLoadState.Loading -> {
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
                                .padding(12.dp)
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