@file:OptIn(ExperimentalMaterial3Api::class)

package com.maxrave.simpmusic.ui.screen.player

import androidx.compose.animation.Animatable
import com.maxrave.simpmusic.utils.sizedArtworkUrl
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.kmpalette.rememberPaletteState
import com.maxrave.common.Config.MAIN_PLAYER
import com.maxrave.common.MERGING_DATA_TYPE
import com.maxrave.domain.extension.isVideo
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.PlatformBackHandler
import com.maxrave.simpmusic.expect.ui.rememberVideoAspectRatio
import com.maxrave.simpmusic.expect.ui.toReadableBitmap
import com.maxrave.simpmusic.extension.GradientAngle
import com.maxrave.simpmusic.extension.GradientOffset
import com.maxrave.simpmusic.extension.KeepScreenOn
import com.maxrave.simpmusic.extension.getColorFromPalette
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.hsvToColor
import com.maxrave.simpmusic.extension.parseTimestampToMilliseconds
import com.maxrave.simpmusic.extension.rememberIsInPipMode
import com.maxrave.simpmusic.extension.toReadableLyricsBackdrop
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.AddLyricsSheet
import com.maxrave.simpmusic.ui.component.AddToPlaylistModalBottomSheet
import com.maxrave.simpmusic.ui.component.FullscreenLyricsContent
import com.maxrave.simpmusic.ui.component.FullscreenLyricsSheet
import com.maxrave.simpmusic.ui.component.CommentsBottomSheet
import com.maxrave.simpmusic.ui.component.InfoPlayerBottomSheet
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.utils.YouTubeLikeStatus
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.simpmusic.ui.component.NowPlayingBottomSheet
import com.maxrave.simpmusic.ui.component.QueueBottomSheet
import com.maxrave.simpmusic.ui.component.QueuePosition
import com.maxrave.simpmusic.ui.component.VoteLyricsDialog
import com.maxrave.simpmusic.ui.component.YouTubeDislikeState
import com.maxrave.simpmusic.ui.icon.KeyboardArrowDown
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.ListenTogetherDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.player.FullscreenDestination
import com.maxrave.simpmusic.ui.screen.player.content.NowPlayingContentActions
import com.maxrave.simpmusic.ui.screen.player.content.NowPlayingContentAppleMusic
import com.maxrave.simpmusic.ui.screen.player.content.NowPlayingContentSoundCloud
import com.maxrave.simpmusic.ui.screen.player.content.NowPlayingContentM3Expressive
import com.maxrave.simpmusic.ui.screen.player.content.NowPlayingContentSpotify
import com.maxrave.simpmusic.ui.screen.player.content.NowPlayingContentState
import com.maxrave.simpmusic.ui.screen.player.content.PlayerBackdropColor
import com.maxrave.simpmusic.ui.screen.player.content.fullscreenCanvas
import com.maxrave.simpmusic.ui.screen.player.content.toAudioQualityLabel
import com.maxrave.simpmusic.viewModel.LyricsProvider
import com.maxrave.simpmusic.viewModel.NowPlayingBottomSheetUIEvent
import com.maxrave.simpmusic.viewModel.NowPlayingBottomSheetViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

private const val TAG = "NowPlayingScreen"

// Desktop's fullscreen lyrics page: in a little slower than out, so opening reads as arriving and
// closing gets out of the way.
private const val FULLSCREEN_LYRICS_ENTER_MS = 300
private const val FULLSCREEN_LYRICS_EXIT_MS = 220

// Single-window Now Playing overlay motion constants (YouTube Music-style transitions).
private const val SHEET_OPEN_DURATION_MS = 300
private const val SHEET_CLOSE_MIN_DURATION_MS = 160
private const val SHEET_CLOSE_MAX_DURATION_MS = 320
private val SHEET_DISMISS_DISTANCE = 130.dp
private val SHEET_DISMISS_VELOCITY = 450.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    visible: Boolean,
    sessionUiState: NowPlayingSessionUiState = remember { NowPlayingSessionUiState() },
    sharedViewModel: SharedViewModel = koinInject(),
    navController: NavController,
    onFullOcclusionChange: (Boolean) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    // Keep mounted while opening, open, or animating closed; dispose completely once hidden
    // so video surfaces, KeepScreenOn, and background effects consume zero resources when closed.
    val activeCanvasEntry by remember(sharedViewModel) {
        sharedViewModel.nowPlayingScreenData
            .map { it.trackId to it.canvasData }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null to null)
    val activeCanvasTrackId = activeCanvasEntry.first
    val activeCanvasData = activeCanvasEntry.second
    val activeCanvasVideoUrl = activeCanvasData?.takeIf { it.isVideo }?.url
    val isVideoModeActiveForWarmup by sharedViewModel.isVideoModeActive.collectAsStateWithLifecycle()
    com.maxrave.simpmusic.expect.ui.AnimatedArtworkHostWarmupEffect(
        isOpen = visible && !isVideoModeActiveForWarmup,
        url = activeCanvasVideoUrl,
    )
    // Pre-warm both Apple Music animated artwork (still + mesh) and Spotify Canvas (still/1st frame)
    // in RAM even while NowPlayingScreen is closed, so opening, reopening, and swiping never flash
    // the small square cover underneath.
    val warmupPlatformContext = coil3.compose.LocalPlatformContext.current
    LaunchedEffect(activeCanvasTrackId, activeCanvasData?.url, activeCanvasData?.thumbUrl, activeCanvasData?.isVideo) {
        val canvas = activeCanvasData ?: return@LaunchedEffect
        val loader = coil3.SingletonImageLoader.get(warmupPlatformContext)
        if (canvas.url.contains(".m3u8", ignoreCase = true)) {
            com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                .putTrackCanvasUrl(activeCanvasTrackId, canvas.url)
            val thumbUrl = canvas.thumbUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
            if (com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache.getVisual(canvas.url) != null) {
                return@LaunchedEffect
            }
            val request =
                com.maxrave.simpmusic.utils.buildOptimizedImageRequest(
                    platformContext = warmupPlatformContext,
                    rawUrl = thumbUrl,
                    targetPx = com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                    crossfadeMs = 0,
                    preserveAspectRatio = true,
                    reuseExistingRamPlaceholder = false,
                ) ?: return@LaunchedEffect
            val result =
                withContext(Dispatchers.IO) {
                    runCatching { loader.execute(request) }.getOrNull()
                }
            if (result is coil3.request.SuccessResult) {
                val image = result.image
                if (image.width > 0 && image.height > 0) {
                    val aspect = image.width.toFloat() / image.height
                    val bitmap = image.toImageBitmap()
                    val mesh =
                        withContext(Dispatchers.Default) {
                            com.maxrave.simpmusic.ui.screen.player.content.applemusic.computeAppleMusicMesh(
                                artwork = bitmap,
                                seed = canvas.url.hashCode(),
                            )
                        }
                    com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache.putVisual(
                        canvasUrl = canvas.url,
                        aspect = aspect,
                        still = bitmap,
                        mesh = mesh,
                    )
                }
            }
        } else {
            com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                .putTrackFullscreenCanvasUrl(activeCanvasTrackId, canvas.url)
            if (com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                    .getSpotifyCanvasStill(canvas.url) != null
            ) {
                return@LaunchedEffect
            }
            val imageUrl =
                if (!canvas.isVideo) {
                    canvas.url
                } else {
                    canvas.thumbUrl?.takeIf { it.isNotBlank() }
                }
            var stillBitmap: androidx.compose.ui.graphics.ImageBitmap? = null
            if (imageUrl != null) {
                val request =
                    com.maxrave.simpmusic.utils.buildOptimizedImageRequest(
                        platformContext = warmupPlatformContext,
                        rawUrl = imageUrl,
                        targetPx = com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                        crossfadeMs = 0,
                        preserveAspectRatio = true,
                        reuseExistingRamPlaceholder = false,
                    )
                if (request != null) {
                    val result = withContext(Dispatchers.IO) { runCatching { loader.execute(request) }.getOrNull() }
                    if (result is coil3.request.SuccessResult) {
                        stillBitmap = result.image.toImageBitmap()
                    }
                }
            }
            if (stillBitmap == null && canvas.isVideo) {
                stillBitmap =
                    withContext(Dispatchers.IO) {
                        com.maxrave.simpmusic.expect.ui.extractSpotifyCanvasStillFrame(canvas.url)
                    }
            }
            if (stillBitmap != null) {
                com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                    .putSpotifyCanvasStill(canvas.url, stillBitmap)
            }
        }
    }
    var isMounted by remember { mutableStateOf(visible) }
    val latestOnFullOcclusionChange by rememberUpdatedState(onFullOcclusionChange)
    if (!visible && !isMounted) {
        LaunchedEffect(Unit) {
            latestOnFullOcclusionChange(false)
            com.maxrave.simpmusic.expect.ui.pauseAnimatedArtworkHost()
        }
        return
    }

    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissDistancePx = with(density) { SHEET_DISMISS_DISTANCE.toPx() }
    val dismissVelocityPxPerSec = with(density) { SHEET_DISMISS_VELOCITY.toPx() }
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val latestHeightPx by rememberUpdatedState(containerHeightPx)

        // Start cleanly offscreen below on Frame 1 (height is already known from BoxWithConstraints),
        // preventing any 1-frame full-screen flash before the slide-up animation begins.
        val sheetController = remember { NowPlayingSheetController(initialOffsetPx = containerHeightPx) }

        LaunchedEffect(sheetController) {
            snapshotFlow { sheetController.isFullyOpaqueCover }
                .distinctUntilChanged()
                .collect { occluded ->
                    latestOnFullOcclusionChange(occluded)
                }
        }
        androidx.compose.runtime.DisposableEffect(Unit) {
            onDispose { latestOnFullOcclusionChange(false) }
        }

        val animateDismiss: (Float, (() -> Unit)?) -> Unit = { initialVelocity, onBeforeDismiss ->
            sheetController.launchAnimation(coroutineScope) {
                sheetController.isDragging = false
                sheetController.isDismissing = true
                if (onBeforeDismiss != null) {
                    // Navigate while the opaque player still covers 100% of the screen so NavHost
                    // swaps instantaneously underneath (zero flash of the previous screen) and
                    // finishes composing the destination before the dismiss slide starts.
                    onBeforeDismiss()
                    withFrameNanos {}
                    withFrameNanos {}
                }
                val targetHeight = latestHeightPx
                val remaining = (targetHeight - sheetController.offsetPx).coerceAtLeast(0f)
                val duration =
                    computeSheetSettleDurationMs(
                        distancePx = remaining,
                        containerHeightPx = targetHeight,
                        minDurationMs = SHEET_CLOSE_MIN_DURATION_MS,
                        maxDurationMs = SHEET_CLOSE_MAX_DURATION_MS,
                    )
                sheetController.animateOffsetTo(
                    targetPx = targetHeight,
                    durationMillis = duration,
                    initialVelocityPxPerSec = initialVelocity.coerceAtLeast(0f),
                )
                sheetController.isDismissing = false
                sheetController.isExpanded = false
                isMounted = false
                latestOnDismiss()
            }
        }

        val animateOpen: (Float) -> Unit = { initialVelocity ->
            sheetController.launchAnimation(coroutineScope) {
                sheetController.isDragging = false
                sheetController.isDismissing = false
                val remaining = sheetController.offsetPx
                val duration =
                    computeSheetSettleDurationMs(
                        distancePx = remaining,
                        containerHeightPx = latestHeightPx,
                        minDurationMs = SHEET_CLOSE_MIN_DURATION_MS,
                        maxDurationMs = SHEET_OPEN_DURATION_MS,
                    )
                sheetController.animateOffsetTo(
                    targetPx = 0f,
                    durationMillis = duration,
                    initialVelocityPxPerSec = initialVelocity.coerceAtMost(0f),
                )
                sheetController.isExpanded = true
            }
        }

        val settleSheet: (Float) -> Unit = { velocityY ->
            val shouldDismiss =
                shouldDismissOverlaySheet(
                    offsetPx = sheetController.offsetPx,
                    containerHeightPx = latestHeightPx,
                    velocityPxPerSec = velocityY,
                    dismissDistancePx = dismissDistancePx,
                    dismissVelocityPxPerSec = dismissVelocityPxPerSec,
                )
            if (shouldDismiss) {
                animateDismiss(velocityY, null)
            } else {
                animateOpen(velocityY)
            }
        }
        val latestSettleSheet by rememberUpdatedState(settleSheet)

        LaunchedEffect(visible) {
            if (visible) {
                isMounted = true
                animateOpen(0f)
            } else {
                val targetHeight = latestHeightPx
                if (sheetController.offsetPx >= targetHeight - 0.5f) {
                    sheetController.isDismissing = false
                    sheetController.isExpanded = false
                    sheetController.isDragging = false
                    isMounted = false
                } else {
                    sheetController.launchAnimation(coroutineScope) {
                        sheetController.isDragging = false
                        sheetController.isDismissing = true
                        val remaining = (targetHeight - sheetController.offsetPx).coerceAtLeast(0f)
                        val duration =
                            computeSheetSettleDurationMs(
                                distancePx = remaining,
                                containerHeightPx = targetHeight,
                                minDurationMs = SHEET_CLOSE_MIN_DURATION_MS,
                                maxDurationMs = SHEET_CLOSE_MAX_DURATION_MS,
                            )
                        sheetController.animateOffsetTo(
                            targetPx = targetHeight,
                            durationMillis = duration,
                        )
                        sheetController.isDismissing = false
                        sheetController.isExpanded = false
                        isMounted = false
                    }
                }
            }
        }

        // Registered before NowPlayingScreenContent so deeper BackHandlers (e.g. SoundCloud lyrics
        // subpage) keep higher LIFO priority while Back on the main player smoothly closes the overlay.
        PlatformBackHandler(enabled = visible) {
            animateDismiss(0f, null)
        }

        val nestedScrollConnection =
            remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(
                        available: Offset,
                        source: NestedScrollSource,
                    ): Offset {
                        val deltaY = available.y
                        return if (deltaY < 0f && source == NestedScrollSource.UserInput && sheetController.offsetPx > 0f) {
                            val consumed = sheetController.dragBy(deltaY, latestHeightPx)
                            if (sheetController.offsetPx <= 0.5f) {
                                sheetController.snapToTop()
                            }
                            Offset(0f, consumed)
                        } else {
                            Offset.Zero
                        }
                    }

                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource,
                    ): Offset {
                        val deltaY = available.y
                        return if (deltaY > 0f && source == NestedScrollSource.UserInput) {
                            val consumedY = sheetController.dragBy(deltaY, latestHeightPx)
                            Offset(0f, consumedY)
                        } else {
                            Offset.Zero
                        }
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        if (sheetController.offsetPx > 0f) {
                            latestSettleSheet(available.y)
                            return Velocity(0f, available.y)
                        }
                        return Velocity.Zero
                    }

                    override suspend fun onPostFling(
                        consumed: Velocity,
                        available: Velocity,
                    ): Velocity {
                        if (sheetController.offsetPx > 0f) {
                            latestSettleSheet(available.y)
                            return Velocity(0f, available.y)
                        }
                        return Velocity.Zero
                    }
                }
            }

        val draggableState =
            rememberDraggableState { delta ->
                sheetController.dragBy(delta, latestHeightPx)
            }

        // Scrim drawn strictly in draw phase (zero recompositions while sliding/dragging) and
        // swallows stray taps so background Home/Library screens never receive clicks through it.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val h = size.height
                        if (h > 0f) {
                            val progress = (1f - sheetController.offsetPx / h).coerceIn(0f, 1f)
                            drawRect(Color.Black.copy(alpha = 0.5f * progress))
                        }
                    }.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
        )

        // Single-window player sheet surface: pure GPU translationY + nested scroll + vertical drag.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = sheetController.offsetPx
                    }.background(Color.Black)
                    .nestedScroll(nestedScrollConnection)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = draggableState,
                        onDragStarted = {
                            sheetController.stopAnimation()
                            sheetController.isDragging = true
                        },
                        onDragStopped = { velocity ->
                            if (sheetController.offsetPx > 0f) {
                                settleSheet(velocity)
                            } else {
                                sheetController.snapToTop()
                            }
                        },
                    ).clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
        ) {
            NowPlayingScreenContent(
                sharedViewModel = sharedViewModel,
                navController = navController,
                isExpanded = sheetController.isExpanded,
                isMarqueeActive = sheetController.isMarqueeActive,
                sessionUiState = sessionUiState,
                dismissIcon = SimpIcons.KeyboardArrowDown,
                onDismiss = {
                    animateDismiss(0f, null)
                },
                onDismissAndNavigate = { navigate ->
                    animateDismiss(0f, navigate)
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreenContent(
    sharedViewModel: SharedViewModel = koinInject(),
    mediaPlayerHandler: MediaPlayerHandler = koinInject(),
    navController: NavController,
    isExpanded: Boolean,
    dismissIcon: ImageVector,
    isMarqueeActive: Boolean = isExpanded,
    sessionUiState: NowPlayingSessionUiState = remember { NowPlayingSessionUiState() },
    onDismiss: () -> Unit = {},
    onDismissAndNavigate: ((() -> Unit) -> Unit)? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val dismissAndNavigate: (() -> Unit) -> Unit = { navigate ->
        if (onDismissAndNavigate != null) {
            onDismissAndNavigate(navigate)
        } else {
            onDismiss()
            navigate()
        }
    }

    // ViewModel State
    val controllerState by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val screenDataState by sharedViewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val slowTimeline by remember(sharedViewModel) {
        sharedViewModel.timeline.distinctUntilChanged { old, new ->
            old.total == new.total &&
                old.bufferedPercent == new.bufferedPercent &&
                old.loading == new.loading &&
                old.isCrossfading == new.isCrossfading &&
                old.isLive == new.isLive
        }
    }.collectAsStateWithLifecycle(initialValue = sharedViewModel.timeline.value)
    // Audio-delay correction, read here and applied ONLY to the lyric line below. The seek bar and
    // the elapsed-time readout keep the raw position: they report where the player is, while a
    // lyric reports what the ear is hearing, and those two are what the offset separates.
    val lyricsOffsetMs by sharedViewModel.getLyricsOffsetMs().collectAsStateWithLifecycle(0)
    val likeStatus by sharedViewModel.likeStatus.collectAsStateWithLifecycle()
    val isDislikePending by sharedViewModel.isDislikePending.collectAsStateWithLifecycle()
    val castState by sharedViewModel.castState.collectAsStateWithLifecycle()
    // Apple Music style's quality line under the progress bar — see NowPlayingContentState.toAudioQualityLabel.
    val formatState by sharedViewModel.format.collectAsStateWithLifecycle(initialValue = null)

    val shouldShowVideo by sharedViewModel.isVideoModeActive.collectAsStateWithLifecycle()
    val canSwitchToVideo by sharedViewModel.canSwitchToVideo.collectAsStateWithLifecycle()
    val videoQuality by sharedViewModel.videoQuality.collectAsStateWithLifecycle()
    val suppressSyncedLyricsForCounterpart by sharedViewModel.suppressSyncedLyricsForCounterpart.collectAsStateWithLifecycle()
    val translatedVoteState by sharedViewModel.translatedVoteState.collectAsStateWithLifecycle()
    val lyricsVoteState by sharedViewModel.lyricsVoteState.collectAsStateWithLifecycle()
    val isUserLoggedIn by sharedViewModel
        .isUserLoggedInFlow()
        .collectAsStateWithLifecycle(initialValue = false)

    // Which Now Playing style renders the content layer (Settings → Now Playing style).
    val nowPlayingStyle by sharedViewModel
        .getNowPlayingStyle()
        .collectAsStateWithLifecycle(initialValue = DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY)

    // Artwork Pager state — Spotify-style horizontal swipe between queue tracks.
    // The pager wraps the Canvas + Thumbnail layers. Controller layout below stays fixed.
    val nowPlayingState by sharedViewModel.nowPlayingState.collectAsStateWithLifecycle()
    val queueDataState by sharedViewModel.getQueueDataState().collectAsStateWithLifecycle()
    val artworkQueue by remember {
        derivedStateOf { queueDataState?.data?.listTracks ?: emptyList() }
    }
    // The comments sheet reads the id off the media item instead: track is null whenever the item
    // was not in the queue list at the moment it started, and comments exist for every track.
    val commentsVideoId: String? =
        nowPlayingState
            ?.mediaItem
            ?.let { if (it.isVideo()) it.mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO) else it.mediaId }
            ?.takeIf { it.isNotEmpty() }
    // ⚠️ Use track.videoId (already prefix-stripped at MediaServiceHandlerImpl.kt:386), falling back
    // to commentsVideoId if track is transiently null during queue rebuilds.
    // Do NOT use raw mediaItem.mediaId — it carries the "Video" prefix for video items.
    val nowPlayingVideoId: String? = nowPlayingState?.track?.videoId ?: commentsVideoId
    // currentOrderIndex() is a plain getter over the player, NOT Compose state, so it is read
    // inside this remember block — whose keys (the queue, and the track now playing) are exactly
    // the two things that can move the player's position. nowPlayingState is published FROM the
    // player's own transition callback, so by the time nowPlayingVideoId changes here the player
    // index has already moved; reading it any earlier would sample the outgoing track.
    val currentOrderIndex by remember(artworkQueue, nowPlayingVideoId) {
        derivedStateOf {
            deriveOrderIndex(
                queue = artworkQueue,
                nowPlayingVideoId = nowPlayingVideoId,
                playerOrderIndex = mediaPlayerHandler.currentOrderIndex(),
            )
        }
    }
    val platformContext = coil3.compose.LocalPlatformContext.current
    LaunchedEffect(artworkQueue, currentOrderIndex, platformContext) {
        if (currentOrderIndex < 0 || artworkQueue.isEmpty()) return@LaunchedEffect
        val loader = coil3.SingletonImageLoader.get(platformContext)
        listOf(currentOrderIndex + 1, currentOrderIndex - 1)
            .distinct()
            .filter { it in artworkQueue.indices }
            .forEach { idx ->
                val rawUrl =
                    artworkQueue[idx].thumbnails?.maxByOrNull { it.width * it.height }?.url
                        ?: return@forEach
                val sizedUrl =
                    rawUrl.sizedArtworkUrl(com.maxrave.simpmusic.utils.THUMB_HERO_PX)
                        ?: return@forEach
                loader.enqueue(
                    coil3.request.ImageRequest
                        .Builder(platformContext)
                        .data(sizedUrl)
                        .size(com.maxrave.simpmusic.utils.THUMB_HERO_PX, com.maxrave.simpmusic.utils.THUMB_HERO_PX)
                        .precision(coil3.size.Precision.INEXACT)
                        .diskCachePolicy(coil3.request.CachePolicy.ENABLED)
                        .memoryCachePolicy(coil3.request.CachePolicy.ENABLED)
                        .diskCacheKey(sizedUrl)
                        .memoryCacheKey(
                            com.maxrave.simpmusic.utils.artworkMemoryCacheKey(
                                rawUrl,
                                com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                            ),
                        ).build(),
                )
                val neighborId = artworkQueue[idx].videoId
                val visualCache = com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                if (neighborId.isNotBlank() &&
                    visualCache.getVisualForTrack(neighborId) == null &&
                    visualCache.getSpotifyCanvasStillForTrack(neighborId) == null
                ) {
                    launch(Dispatchers.IO) {
                        val cached = sharedViewModel.getCachedCanvasArtwork(neighborId) ?: return@launch
                        val canvasUrl = cached.url
                        if (canvasUrl.contains(".m3u8", ignoreCase = true)) {
                            visualCache.putTrackCanvasUrl(neighborId, canvasUrl)
                            if (visualCache.getVisual(canvasUrl) != null) return@launch
                            val validThumb = cached.thumbUrl?.takeIf { it.isNotBlank() } ?: return@launch
                            val stillReq =
                                com.maxrave.simpmusic.utils.buildOptimizedImageRequest(
                                    platformContext = platformContext,
                                    rawUrl = validThumb,
                                    targetPx = com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                                    crossfadeMs = 0,
                                    preserveAspectRatio = true,
                                    reuseExistingRamPlaceholder = false,
                                ) ?: return@launch
                            val result = runCatching { loader.execute(stillReq) }.getOrNull()
                            if (result is coil3.request.SuccessResult) {
                                val image = result.image
                                if (image.width > 0 && image.height > 0) {
                                    val aspect = image.width.toFloat() / image.height
                                    val bitmap = image.toImageBitmap()
                                    val mesh =
                                        withContext(Dispatchers.Default) {
                                            com.maxrave.simpmusic.ui.screen.player.content.applemusic.computeAppleMusicMesh(
                                                artwork = bitmap,
                                                seed = canvasUrl.hashCode(),
                                            )
                                        }
                                    visualCache.putVisual(
                                        canvasUrl = canvasUrl,
                                        aspect = aspect,
                                        still = bitmap,
                                        mesh = mesh,
                                    )
                                }
                            }
                        } else {
                            visualCache.putTrackFullscreenCanvasUrl(neighborId, canvasUrl)
                            if (visualCache.getSpotifyCanvasStill(canvasUrl) != null) return@launch
                            val imageUrl =
                                if (!cached.isVideo) {
                                    canvasUrl
                                } else {
                                    cached.thumbUrl?.takeIf { it.isNotBlank() }
                                }
                            var stillBitmap: androidx.compose.ui.graphics.ImageBitmap? = null
                            if (imageUrl != null) {
                                val stillReq =
                                    com.maxrave.simpmusic.utils.buildOptimizedImageRequest(
                                        platformContext = platformContext,
                                        rawUrl = imageUrl,
                                        targetPx = com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                                        crossfadeMs = 0,
                                        preserveAspectRatio = true,
                                        reuseExistingRamPlaceholder = false,
                                    )
                                if (stillReq != null) {
                                    val result = runCatching { loader.execute(stillReq) }.getOrNull()
                                    if (result is coil3.request.SuccessResult) {
                                        stillBitmap = result.image.toImageBitmap()
                                    }
                                }
                            }
                            if (stillBitmap == null && cached.isVideo) {
                                stillBitmap = com.maxrave.simpmusic.expect.ui.extractSpotifyCanvasStillFrame(canvasUrl)
                            }
                            if (stillBitmap != null) {
                                visualCache.putSpotifyCanvasStill(canvasUrl, stillBitmap)
                            }
                        }
                    }
                }
            }
    }
    // Single PagerState — the unified ArtworkPager renders BOTH the fullscreen canvas
    // background and the centered square thumbnail in each page, so we don't need two
    // pagers + state mirroring.
    val artworkPagerState =
        rememberPagerState(
            initialPage = currentOrderIndex.coerceAtLeast(0),
            pageCount = { artworkQueue.size.coerceAtLeast(1) },
        )
    var isAnimatingFromPlayer by remember { mutableStateOf(false) }
    var isUserDraggingActive by remember { mutableStateOf(false) }
    // Whether a real finger-drag is waiting to be turned into a seek. See the latch below.
    var pendingUserSwipe by remember { mutableStateOf(false) }

    // Drag detection — `isScrollInProgress` is `true` for both user drags (forwarded
    // by the outer Modifier.scrollable on the Column) and programmatic
    // `animateScrollToPage`. We disambiguate via `isAnimatingFromPlayer`, which we
    // set explicitly around the player → pager animation (try/finally).
    LaunchedEffect(artworkPagerState) {
        snapshotFlow {
            artworkPagerState.isScrollInProgress to isAnimatingFromPlayer
        }.collect { (scrolling, animating) ->
            isUserDraggingActive = scrolling && !animating
            // Latched, and cleared only once a seek has been dispatched for it. settledPage can
            // move for reasons that are NOT a swipe — the pager being composed for the first time,
            // or re-composed after the Apple Music style spent a while on its Queue/Lyrics tab,
            // where the pager does not exist at all and its settledPage stays frozen on the track
            // that was playing when the user left MAIN. Without this latch, coming back from that
            // tab replays a stale page as though it had just been swiped to.
            if (isUserDraggingActive) pendingUserSwipe = true
        }
    }

    // ① Player → Pager: animate to new track when player advances.
    //
    // Keyed on the track ALONE. It used to be keyed on the queue SIZE as well, and a changing key
    // cancels the running effect — including the animateScrollToPage in flight. A cancelled scroll
    // simply stops where it is; nothing snaps it to a page afterwards, because snapping belongs to
    // the gesture path, not to a programmatic scroll. Turning on the radio appends to the queue
    // repeatedly, so the size changed again and again and cut the animation short each time,
    // leaving the pager parked between two pages. The size is still read below — just as a value,
    // not as a trigger; ③ handles the case where the queue shrinks under the current page.
    // Keyed on the track and queue-emptiness ALONE (never queue.size — radio appends must not
    // cancel an in-flight slide). Animates only genuine adjacent track changes in the same queue.
    var lastSyncedVideoId by remember { mutableStateOf(nowPlayingVideoId) }
    var lastSyncedFirstTrackId by remember { mutableStateOf(artworkQueue.firstOrNull()?.videoId) }
    LaunchedEffect(currentOrderIndex, artworkQueue.isNotEmpty()) {
        val target = currentOrderIndex
        val currentFirstTrackId = artworkQueue.firstOrNull()?.videoId
        val queueChanged =
            lastSyncedFirstTrackId != null &&
                currentFirstTrackId != null &&
                lastSyncedFirstTrackId != currentFirstTrackId
        if (!isUserDraggingActive &&
            artworkQueue.isNotEmpty() &&
            target in 0 until artworkQueue.size &&
            target != artworkPagerState.currentPage
        ) {
            isAnimatingFromPlayer = true
            try {
                if (shouldAnimatePagerSync(
                        currentPage = artworkPagerState.currentPage,
                        targetPage = target,
                        previousVideoId = lastSyncedVideoId,
                        currentVideoId = nowPlayingVideoId,
                        queueChanged = queueChanged,
                    )
                ) {
                    artworkPagerState.animateScrollToPage(target)
                } else {
                    artworkPagerState.scrollToPage(target)
                }
            } finally {
                isAnimatingFromPlayer = false
            }
        }
        if (artworkQueue.isNotEmpty()) {
            lastSyncedVideoId = nowPlayingVideoId
            lastSyncedFirstTrackId = currentFirstTrackId
        }
    }

    // ② Pager → Player: seek when user settles on a different page.
    // Adjacent (±1) → Next/Previous (preserves crossfade flow on Android).
    // Far skip → playMediaItemInMediaSource (handles unshuffling internally).
    //
    // Keyed on artworkPagerState ALONE — deliberately NOT on currentOrderIndex/queue size, which
    // are read through rememberUpdatedState instead. This effect exists to catch a user SWIPE, and
    // the only thing that moves settledPage is the pager. Re-keying it on the track built a NEW
    // snapshotFlow on every track change, and a new flow's FIRST emission is whatever settledPage
    // happens to hold — distinctUntilChanged has no previous value to suppress it against — so a
    // STALE page was dispatched as though the user had just swiped to it.
    //
    // That is what broke the Apple Music queue: its pager lives inside MAIN, so while QUEUE is on
    // screen the pager is not composed at all and settledPage still points at the previous track.
    // Tapping a row seeked correctly, the track changed, this effect was rebuilt, and it
    // immediately read the stale page — computeSeekAction(previous, current) == Previous — which
    // sent the player straight back to the song that had just been playing.
    // AppleMusicQueueView already uses rememberUpdatedState for exactly this hazard (its offset).
    val latestOrderIndex by rememberUpdatedState(currentOrderIndex)
    val latestQueueSize by rememberUpdatedState(artworkQueue.size)
    LaunchedEffect(artworkPagerState) {
        snapshotFlow { artworkPagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (isAnimatingFromPlayer) return@collect
                // The seek is a response to a SWIPE, so there must have been one. This is what
                // stops the Apple Music queue from being overruled: tapping a row seeks correctly,
                // the track changes, and then this effect would otherwise notice the pager sitting
                // on the old page and "correct" it right back.
                if (!pendingUserSwipe) return@collect
                pendingUserSwipe = false
                val queueSize = latestQueueSize
                val orderIndex = latestOrderIndex
                if (queueSize == 0) return@collect
                if (settled !in 0 until queueSize) return@collect
                if (settled == orderIndex) return@collect

                runCatching {
                    when (val action = computeSeekAction(settled, orderIndex)) {
                        ArtworkSeekAction.Next -> {
                            sharedViewModel.onUIEvent(UIEvent.Next)
                        }
                        // Use SkipToPrevious so a swipe always goes to the previous track —
                        // UIEvent.Previous would seek to 0 of the current track once the
                        // playhead has passed the 3-second mark.
                        ArtworkSeekAction.Previous -> {
                            sharedViewModel.onUIEvent(UIEvent.SkipToPrevious)
                        }
                        is ArtworkSeekAction.Skip -> {
                            mediaPlayerHandler.playMediaItemInMediaSource(action.index)
                        }
                        ArtworkSeekAction.NoOp -> {
                            Unit
                        }
                    }
                }.onFailure { error ->
                    Logger.w(TAG, "ArtworkPager seek failed: ${error.message}")
                }
            }
    }

    // ③ Queue mutation guard — when queue shrinks below currentPage, scroll to last index
    // to avoid IndexOutOfBoundsException during recomposition.
    LaunchedEffect(artworkQueue.size) {
        if (artworkQueue.isNotEmpty() && artworkPagerState.currentPage >= artworkQueue.size) {
            runCatching { artworkPagerState.scrollToPage(artworkQueue.lastIndex) }
        }
    }

    // State
    val isInPipMode = rememberIsInPipMode()

    val mainScrollState = rememberScrollState()

    var showHideMiddleLayout by rememberSaveable {
        mutableStateOf(true)
    }

    var showSheet by rememberSaveable {
        mutableStateOf(false)
    }

    var showFullscreenLyrics by rememberSaveable {
        mutableStateOf(false)
    }
    val fullscreenLyricsRequested by sharedViewModel.fullscreenLyricsRequest.collectAsStateWithLifecycle()
    LaunchedEffect(fullscreenLyricsRequested) {
        if (fullscreenLyricsRequested) {
            showFullscreenLyrics = true
            sharedViewModel.consumeFullscreenLyricsRequest()
        }
    }

    var showQueueBottomSheet by rememberSaveable {
        mutableStateOf(false)
    }
    // A queue row's ⋯ in the Apple Music style, whose queue is a tab of this screen rather than a
    // sheet: its position and the track that was there. The other styles' queue sheet hosts its own.
    var queueMoreFor by remember { mutableStateOf<Pair<Int, Track>?>(null) }
    // The song Add lyrics was opened for, as its id, title and artist. Typing a song's lyrics by hand
    // can outlast the song, and Save must still go to this one; saveable, because a rotation or a
    // theme change recreates the activity mid-typing.
    var addLyricsFor by rememberSaveable { mutableStateOf<List<String>?>(null) }

    var showInfoBottomSheet by rememberSaveable {
        mutableStateOf(false)
    }

    var showCommentsSheet by rememberSaveable {
        mutableStateOf(false)
    }
    var commentDraft by rememberSaveable { mutableStateOf("") }

    var showVoteDialog by rememberSaveable {
        mutableStateOf(false)
    }

    // NEW: Add to Playlist state
    var showAddToPlaylistDirectly by rememberSaveable {
        mutableStateOf(false)
    }

    var shouldShowToolbar by remember {
        mutableStateOf(false)
    }

    // Palette state
    val paletteState = rememberPaletteState()
    val isPureBlack = com.maxrave.simpmusic.ui.theme.LocalPureBlack.current
    val paletteKey = commentsVideoId ?: screenDataState.thumbnailURL
    val latestPaletteKey by rememberUpdatedState(paletteKey)
    val omvSquareArtworkOverride by sharedViewModel.omvSquareArtworkOverride.collectAsStateWithLifecycle()
    val effectiveThumbnailUrl =
        remember(screenDataState.trackId, commentsVideoId, screenDataState.thumbnailURL, screenDataState.isVideo, omvSquareArtworkOverride) {
            val currentId = screenDataState.trackId ?: commentsVideoId
            val overrideUrl =
                omvSquareArtworkOverride
                    ?.takeIf { (id, _) -> currentId != null && id == currentId }
                    ?.second
            overrideUrl
                ?: if (screenDataState.isVideo &&
                    com.maxrave.domain.data.player.VideoModePolicy.isYouTubeVideoThumbnailUrl(screenDataState.thumbnailURL)
                ) {
                    com.maxrave.domain.data.player.VideoModePolicy.preferCleanFallbackVideoThumbnailUrl(screenDataState.thumbnailURL)
                } else {
                    screenDataState.thumbnailURL
                }
        }
    val effectiveBitmap =
        remember(screenDataState.trackId, effectiveThumbnailUrl, screenDataState.bitmap, platformContext) {
            screenDataState.bitmap
                ?: com.maxrave.simpmusic.utils.findExistingArtworkBitmap(platformContext, effectiveThumbnailUrl)
        }
    val latestEffectiveBitmap by rememberUpdatedState(effectiveBitmap)
    val effectiveScreenData =
        remember(screenDataState, effectiveBitmap, effectiveThumbnailUrl) {
            if (screenDataState.bitmap === effectiveBitmap && screenDataState.thumbnailURL == effectiveThumbnailUrl) {
                screenDataState
            } else {
                screenDataState.copy(
                    bitmap = effectiveBitmap,
                    thumbnailURL = effectiveThumbnailUrl,
                )
            }
        }

    val startColor =
        remember {
            val initial =
                if (paletteKey != null && sessionUiState.lastPaletteKey == paletteKey) {
                    sessionUiState.lastStartColor
                } else {
                    Color.Black
                }
            Animatable(initial)
        }
    val endColor =
        remember {
            Animatable(if (isPureBlack) Color.Black else PlayerBackdropColor)
        }
    val gradientOffset by remember {
        mutableStateOf(GradientOffset(GradientAngle.CW135))
    }

    var spotShadowColor by remember {
        mutableStateOf(
            if (paletteKey != null && sessionUiState.lastPaletteKey == paletteKey) {
                sessionUiState.lastSpotShadowColor
            } else {
                Color.White
            },
        )
    }

    LaunchedEffect(screenDataState) {
        Logger.d(TAG, "ScreenDataState: $screenDataState")
        // Only a canvas that fills the page replaces it; animated artwork sits at its top.
        showHideMiddleLayout = screenDataState.fullscreenCanvas() == null
    }

    // Palette generation lives in its own NEVER-restarting effect. Keyed on screenDataState it
    // was cancelled mid-generate every time ANOTHER field of the data class arrived (canvasData,
    // lyrics, songInfo), and kmpalette parks on Loading when generate() is cancelled — palette
    // stays null, startColor stays black, and the M3E style falls back to the app seed (the
    // "canvas songs are always cyan" bug). Canvas songs hit this deterministically because the
    // canvas fetch always lands after the artwork bitmap.
    // Must read rememberUpdatedState values inside snapshotFlow so Track #2+ actually triggers.
    var resolvedPalette by remember {
        mutableStateOf<Pair<String?, com.kmpalette.palette.graphics.Palette?>?>(null)
    }
    LaunchedEffect(Unit) {
        snapshotFlow { latestPaletteKey to latestEffectiveBitmap }
            .distinctUntilChanged()
            .collectLatest { (key, bmp) ->
                if (bmp != null) {
                    val readableBmp =
                        withContext(Dispatchers.Default) {
                            runCatching { bmp.toReadableBitmap(128, 128) }.getOrNull() ?: bmp
                        }
                    paletteState.generate(readableBmp)
                    resolvedPalette = key to paletteState.palette
                }
            }
    }

    LaunchedEffect(isPureBlack) {
        snapshotFlow { resolvedPalette to latestPaletteKey }
            .distinctUntilChanged()
            .collectLatest { (entry, activeKey) ->
                val palette = entry?.takeIf { it.first == activeKey }?.second
                if (palette == null) {
                    // Keep the previous track's colors until the new palette resolves so track
                    // transitions glide smoothly without flashing black.
                    return@collectLatest
                }
                val safePaletteColor = palette.getColorFromPalette().toReadableLyricsBackdrop(maxLuminance = 0.16f)
                spotShadowColor = safePaletteColor
                if (activeKey != null) {
                    sessionUiState.lastPaletteKey = activeKey
                    sessionUiState.lastStartColor = safePaletteColor
                    sessionUiState.lastSpotShadowColor = safePaletteColor
                }
                startColor.animateTo(safePaletteColor)
                // Lands on the same backdrop colour the fade and the area below the gradient
                // use, so the palette ramp resolves into the surface instead of a black patch.
                endColor.animateTo(if (isPureBlack) Color.Black else PlayerBackdropColor)
            }
    }

    LaunchedEffect(spotShadowColor) {
        Logger.d(TAG, "spotShadowColor: $spotShadowColor")
    }

    // Seek bookkeeping for the progress leaves. The leaves keep their own
    // on-screen position from timelineFlow; these plain holders only carry the
    // drag value across the onSliderChange -> onSliderChangeFinished pair, so a
    // drag never recomposes the shell.
    val latestSliderValue = remember { mutableFloatStateOf(0f) }
    val isSliding = remember { mutableStateOf(false) }

    // Crossfade: RGB rainbow color cycling when transitioning between tracks.
    // Only compose the InfiniteTransition while crossfading so idle playback
    // does not keep the Choreographer awake at 60-120fps.
    val rainbowColor =
        if (slowTimeline.isCrossfading) {
            val infiniteTransition = rememberInfiniteTransition(label = "crossfadeRainbow")
            val rainbowHue by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(1000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "rainbowHue",
            )
            hsvToColor(rainbowHue, 1f, 1f)
        } else {
            Color.White
        }
    val sliderTrackColor by animateColorAsState(
        targetValue = rainbowColor,
        animationSpec = tween(300),
        label = "sliderCrossfadeColor",
    )

    // Show ControlLayout Or Show Artist Badge
    var showHideControlLayout by rememberSaveable {
        mutableStateOf(true)
    }
    val controlLayoutAlpha: Float by animateFloatAsState(
        targetValue = if (showHideControlLayout) 1f else 0f,
        animationSpec =
            tween(
                durationMillis = 500,
                easing = LinearEasing,
            ),
        label = "ControlLayoutAlpha",
    )

    var showHideJob by remember {
        mutableStateOf(true)
    }

    LaunchedEffect(key1 = showHideJob) {
        if (!showHideJob) {
            delay(5000)
            if (mainScrollState.value == 0) showHideControlLayout = false
            showHideJob = true
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow {
            screenDataState
        }.distinctUntilChangedBy {
            it.canvasData?.url
        }.collectLatest {
            if (it.fullscreenCanvas() != null && mainScrollState.value == 0) {
                showHideJob = false
            } else {
                showHideJob = true
                showHideControlLayout = true
            }
        }
    }

    LaunchedEffect(key1 = showHideControlLayout) {
        if (showHideControlLayout && screenDataState.fullscreenCanvas() != null && mainScrollState.value == 0) {
            showHideJob = false
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { mainScrollState.value }
            .distinctUntilChanged()
            .collect {
                if (it > 0 && !showHideControlLayout && screenDataState.fullscreenCanvas() != null) {
                    showHideJob = true
                    showHideControlLayout = true
                } else if (showHideControlLayout && it == 0 && screenDataState.fullscreenCanvas() != null) {
                    showHideJob = false
                }
            }
    }

    var currentLyricLineIndex by rememberSaveable {
        mutableIntStateOf(-1)
    }

    // Canvas subtitle sync: pre-parse start timestamps once per track and collect
    // timeline inside the coroutine so NowPlayingScreenContent skips 5Hz recompositions.
    LaunchedEffect(screenDataState.lyricsData?.lyrics, lyricsOffsetMs) {
        val lyrics = screenDataState.lyricsData?.lyrics
        if (lyrics == null || lyrics.syncType == "UNSYNCED" || lyrics.syncType == null) {
            currentLyricLineIndex = -1
            return@LaunchedEffect
        }
        val lines = lyrics.lines
        if (lines.isNullOrEmpty()) {
            currentLyricLineIndex = -1
            return@LaunchedEffect
        }
        val startTimes = LongArray(lines.size) { idx -> lines[idx].startTimeMs.toLongOrNull() ?: 0L }
        sharedViewModel.timeline.collect { timeline ->
            // What the ear is hearing right now, which is what a lyric answers to. Keyed on the offset
            // as well so dragging the setting while paused still moves the line.
            val nowMs = timeline.current - lyricsOffsetMs
            if (nowMs > 0L) {
                if (nowMs < startTimes[0]) {
                    if (currentLyricLineIndex != -1) {
                        currentLyricLineIndex = -1
                    }
                } else {
                    var low = 0
                    var high = startTimes.size - 1
                    var found = -1
                    while (low <= high) {
                        val mid = (low + high) ushr 1
                        if (startTimes[mid] <= nowMs) {
                            found = mid
                            low = mid + 1
                        } else {
                            high = mid - 1
                        }
                    }
                    if (found >= 0) {
                        val endTimeMs =
                            if (found < startTimes.size - 1) {
                                startTimes[found + 1]
                            } else {
                                startTimes[found] + 60_000L
                            }
                        if (nowMs <= endTimeMs && currentLyricLineIndex != found) {
                            currentLyricLineIndex = found
                        }
                    }
                }
            } else if (currentLyricLineIndex != -1) {
                currentLyricLineIndex = -1
            }
        }
    }

    if (isExpanded && screenDataState.lyricsData != null && controllerState.isPlaying) {
        KeepScreenOn()
    }
    val state =
        NowPlayingContentState(
            screenData = effectiveScreenData,
            controllerState = controllerState,
            timelineState = slowTimeline,
            timelineFlow = sharedViewModel.timeline,
            likeStatus = likeStatus == YouTubeLikeStatus.LIKE,
            castState = castState,
            shouldShowVideo = shouldShowVideo,
            isUserLoggedIn = isUserLoggedIn,
            artworkQueue = artworkQueue,
            currentOrderIndex = currentOrderIndex,
            artworkPagerState = artworkPagerState,
            startColor = startColor,
            endColor = endColor,
            spotShadowColor = spotShadowColor,
            gradientOffset = gradientOffset,
            sliderTrackColor = sliderTrackColor,
            sliderValue =
                if (slowTimeline.total > 0L) {
                    slowTimeline.current.toFloat() * 100 / slowTimeline.total.toFloat()
                } else {
                    0f
                },
            currentLyricLineIndex = currentLyricLineIndex,
            showControlLayout = showHideControlLayout,
            controlLayoutAlpha = controlLayoutAlpha,
            showHideMiddleLayout = showHideMiddleLayout,
            shouldShowToolbar = shouldShowToolbar,
            isInPipMode = isInPipMode,
            mainScrollState = mainScrollState,
            isExpanded = isExpanded,
            dismissIcon = dismissIcon,
            audioQualityLabel = formatState.toAudioQualityLabel(),
            lyricsOffsetMs = lyricsOffsetMs.toLong(),
            videoAspectRatio = rememberVideoAspectRatio(MAIN_PLAYER) ?: 16f / 9,
            videoId = commentsVideoId,
            lyricsTranslationStateFlow = sharedViewModel.lyricsTranslationUiState,
            isMarqueeActive = isMarqueeActive && !showFullscreenLyrics,
            marqueeStates = sessionUiState.marqueeStates,
            isVideoModeActive = shouldShowVideo,
            canSwitchToVideo = canSwitchToVideo,
            videoQuality = videoQuality,
            suppressSyncedLyricsForCounterpart = suppressSyncedLyricsForCounterpart,
        )
    // Remembered once: a fresh actions object per recomposition would defeat the
    // frozen content state (the contents compare both parameters). Every callback
    // writes snapshot state or reads a ViewModel flow at call time, so the single
    // instance never goes stale.
    val actions =
        remember {
            NowPlayingContentActions(
            onUIEvent = { sharedViewModel.onUIEvent(it) },
            onSeekToQueueIndex = { index ->
                mediaPlayerHandler.playMediaItemInMediaSource(index)
            },
            onArtworkBitmap = { bitmap, trackId, artworkUrl ->
                sharedViewModel.setBitmap(
                    bitmap = bitmap,
                    expectedTrackId = trackId,
                    expectedThumbnailUrl = artworkUrl,
                )
            },
            onSliderChange = { newValue ->
                isSliding.value = true
                latestSliderValue.value = newValue
            },
            onSliderChangeFinished = {
                isSliding.value = false
                sharedViewModel.onUIEvent(
                    UIEvent.UpdateProgress(latestSliderValue.value),
                )
            },
            onToggleControls = {
                showHideJob = true
                showHideControlLayout = !showHideControlLayout
            },
            onNavigateToArtist = {
                val song = sharedViewModel.nowPlayingState.value?.songEntity
                (
                    song?.artistId?.firstOrNull()?.takeIf { it.isNotEmpty() }
                        ?: sharedViewModel.nowPlayingScreenData.value.songInfoData?.authorId
                )?.let { channelId ->
                    dismissAndNavigate {
                        navController.navigate(
                            ArtistDestination(
                                channelId = channelId,
                            ),
                        )
                    }
                }
            },
            onOpenListenTogether = {
                dismissAndNavigate {
                    navController.navigate(ListenTogetherDestination)
                }
            },
            onAddToYouTubeLiked = { sharedViewModel.addToYouTubeLiked() },
            onShowMoreSheet = { showSheet = true },
            onShowQueue = { showQueueBottomSheet = true },
            onShowInfo = { showInfoBottomSheet = true },
            onShowAddToPlaylist = { showAddToPlaylistDirectly = true },
            onShowComments = {
                commentDraft = ""
                showCommentsSheet = true
            },
            onWriteComment = { draft ->
                commentDraft = draft
                showCommentsSheet = true
            },
            onShowFullscreenLyrics = { showFullscreenLyrics = true },
            onShowVoteDialog = { showVoteDialog = true },
            onLyricsOffsetChange = { sharedViewModel.setLyricsOffsetMs(it) },
            onToggleLyricsTranslation = { sharedViewModel.toggleLyricsTranslation() },
            onRetranslateLyrics = { sharedViewModel.retranslateLyrics() },
            onRetryLyrics = { sharedViewModel.retryLyrics() },
            onEnterFullscreenVideo = {
                dismissAndNavigate {
                    navController.navigate(FullscreenDestination)
                }
            },
            onDismiss = onDismiss,
            onToolbarVisibilityChange = { shouldShowToolbar = it },
            onMoveQueueItem = { from, to ->
                coroutineScope.launch {
                    mediaPlayerHandler.swap(from, to)
                }
            },
            onRemoveQueueItem = { index ->
                mediaPlayerHandler.removeMediaItem(index)
            },
            onQueueItemMore = { index, track -> queueMoreFor = index to track },
            onCanvasUrlDefinitiveFailure = { failedUrl ->
                val currentId =
                    sharedViewModel.nowPlayingScreenData.value.trackId
                        ?: sharedViewModel.nowPlayingState.value?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
                if (!currentId.isNullOrBlank()) {
                    sharedViewModel.onCanvasUrlDefinitiveFailure(currentId, failedUrl)
                }
            },
            onToggleVideoMode = { sharedViewModel.toggleVideoMode() },
            onSelectVideoQuality = { quality -> sharedViewModel.selectVideoQuality(quality) },
            )
        }

    // Below `state`/`actions`: the landscape lyrics layout renders the current style's own track row
    // and playback controls, so it takes the same contract the style content does.
    if (showFullscreenLyrics) {
        if (getPlatform() == Platform.Desktop) {
            // Desktop's Now Playing is a side panel, not a sheet, so the page opens as a Popup over
            // the whole window — the custom title bar included. A Popup that stops below the bar
            // leaves the bar outside it, and a focusable Popup dismisses on any press outside
            // itself, so a click on the bar used to close the page.
            val windowSize = LocalWindowInfo.current.containerSize
            val density = LocalDensity.current
            // DesktopApp makes the window transparent and clips its content to 12dp corners exactly
            // when it draws the custom title bar (both macOS-only). A Popup is a layer of its own
            // that clip never reaches, so the page rounds itself. getScreenSizeInfo() subtracts that
            // same bar, which makes the height difference the one signal commonMain can read.
            val windowIsRounded = windowSize.height > getScreenSizeInfo().hPX
            val popupPositionProvider =
                remember {
                    object : PopupPositionProvider {
                        override fun calculatePosition(
                            anchorBounds: IntRect,
                            windowSize: IntSize,
                            layoutDirection: LayoutDirection,
                            popupContentSize: IntSize,
                        ): IntOffset = IntOffset.Zero
                    }
                }
            // A Popup appears in a single frame, which reads as a flash over the whole window. The
            // page fades and scales in instead, and a close plays the reverse first: the flag only
            // drops once the exit has finished, or the Popup would leave mid-animation.
            val pageVisibility = remember { MutableTransitionState(false).apply { targetState = true } }
            val closePage = { pageVisibility.targetState = false }
            LaunchedEffect(pageVisibility.currentState, pageVisibility.isIdle) {
                if (pageVisibility.isIdle && !pageVisibility.currentState) {
                    showFullscreenLyrics = false
                }
            }
            Popup(
                popupPositionProvider = popupPositionProvider,
                onDismissRequest = closePage,
                properties = PopupProperties(focusable = true),
            ) {
                AnimatedVisibility(
                    visibleState = pageVisibility,
                    enter =
                        fadeIn(tween(FULLSCREEN_LYRICS_ENTER_MS)) +
                            scaleIn(tween(FULLSCREEN_LYRICS_ENTER_MS, easing = FastOutSlowInEasing), initialScale = 0.96f),
                    exit =
                        fadeOut(tween(FULLSCREEN_LYRICS_EXIT_MS)) +
                            scaleOut(tween(FULLSCREEN_LYRICS_EXIT_MS, easing = FastOutSlowInEasing), targetScale = 0.96f),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(
                                    with(density) { windowSize.width.toDp() },
                                    with(density) { windowSize.height.toDp() },
                                ).then(
                                    if (windowIsRounded) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier,
                                ),
                    ) {
                        FullscreenLyricsContent(
                            sharedViewModel = sharedViewModel,
                            navController = navController,
                            color = startColor.value,
                            state = state,
                            actions = actions,
                            nowPlayingStyle = nowPlayingStyle,
                            onDismiss = closePage,
                        )
                    }
                }
            }
        } else {
            FullscreenLyricsSheet(
                sharedViewModel = sharedViewModel,
                navController = navController,
                color = startColor.value,
                state = state,
                actions = actions,
                nowPlayingStyle = nowPlayingStyle,
            ) {
                showFullscreenLyrics = false
            }
        }
    }

    // Declared AFTER the lyrics host on purpose. A rotation recreates the activity, so every open
    // sheet re-enters composition in one pass and attaches in declaration order: the landscape
    // lyrics page opens these same sheets (more, queue, add to playlist) on top of itself, and
    // declaring them first would bury them under the page after the device is turned.
    if (showSheet) {
        NowPlayingBottomSheet(
            onDismiss = {
                showSheet = false
            },
            navController = navController,
            onNavigateToOtherScreen = {
                onDismiss()
            },
            song = null, // Auto set now playing
            setSleepTimerEnable = true,
            changeMainLyricsProviderEnable = true,
            // Offered only once every provider and the offline cache came back empty for this song.
            onAddLyrics =
                nowPlayingState
                    ?.songEntity
                    ?.takeIf { screenDataState.lyricsNotFound && screenDataState.lyricsData == null }
                    ?.let { song ->
                        { addLyricsFor = arrayListOf(song.videoId, song.title, song.artistName?.joinToString(", ").orEmpty()) }
                    },
            youTubeDislike =
                when {
                    !isUserLoggedIn -> null
                    likeStatus == YouTubeLikeStatus.DISLIKE -> YouTubeDislikeState.DISLIKED
                    isDislikePending -> YouTubeDislikeState.DISLIKING
                    else -> YouTubeDislikeState.DISLIKE
                },
            onYouTubeDislike = { videoId -> sharedViewModel.addToYouTubeDisliked(videoId) },
        )
    }

    if (showQueueBottomSheet) {
        QueueBottomSheet(
            onDismiss = {
                showQueueBottomSheet = false
            },
            navController = navController,
            onNavigateToOtherScreen = {
                showQueueBottomSheet = false
                onDismiss()
            },
        )
    }

    queueMoreFor?.let { (index, track) ->
        NowPlayingBottomSheet(
            onDismiss = { queueMoreFor = null },
            navController = navController,
            song = track.toSongEntity(),
            queuePosition = QueuePosition(index, track.videoId),
            onNavigateToOtherScreen = { onDismiss() },
        )
    }

    if (showInfoBottomSheet) {
        InfoPlayerBottomSheet(
            onDismiss = {
                showInfoBottomSheet = false
            },
        )
    }

    if (showCommentsSheet) {
        val videoId = commentsVideoId
        if (videoId == null) {
            // Nothing is playing: drop the request rather than open it on whatever plays next.
            LaunchedEffect(Unit) { showCommentsSheet = false }
        } else {
            CommentsBottomSheet(
                videoId = videoId,
                isLoggedIn = isUserLoggedIn,
                onTimestamp = { raw ->
                    // The rule the Info card's description follows: only a time inside the track seeks.
                    val timestamp = parseTimestampToMilliseconds(raw)
                    val total = slowTimeline.total
                    if (timestamp != 0.0 && timestamp < total) {
                        sharedViewModel.onUIEvent(UIEvent.UpdateProgress(((timestamp * 100) / total).toFloat()))
                    }
                },
                onLogIn = {
                    showCommentsSheet = false
                    dismissAndNavigate {
                        navController.navigate(LoginDestination)
                    }
                },
                onDismiss = { showCommentsSheet = false },
                initialDraft = commentDraft,
            )
        }
    }

    addLyricsFor?.let { (videoId, title, artist) ->
        AddLyricsSheet(
            songTitle = title,
            artist = artist,
            onSave = { lyrics -> sharedViewModel.saveUserLyrics(videoId, lyrics) },
            onDismiss = { addLyricsFor = null },
        )
    }

    // NEW: Add to Playlist Bottom Sheet
    if (showAddToPlaylistDirectly) {
        val viewModel: NowPlayingBottomSheetViewModel = koinViewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.resetPlaylists()
            viewModel.setSongEntity(null) // Uses current playing song
        }

        AddToPlaylistModalBottomSheet(
            isBottomSheetVisible = true,
            listLocalPlaylist = uiState.listLocalPlaylist,
            listYouTubePlaylist = uiState.listYouTubePlaylist,
            onDismiss = { showAddToPlaylistDirectly = false },
            onClick = { playlist ->
                viewModel.onUIEvent(NowPlayingBottomSheetUIEvent.AddToPlaylist(playlist.id))
                showAddToPlaylistDirectly = false
            },
            onYTPlaylistClick = { playlist ->
                viewModel.onUIEvent(NowPlayingBottomSheetUIEvent.AddToYouTubePlaylist(playlist.browseId))
                showAddToPlaylistDirectly = false
            },
            videoId = uiState.songUIState.videoId,
        )
    }

    // Vote Dialog
    if (showVoteDialog) {
        val canVoteLyrics =
            screenDataState.lyricsData?.lyricsProvider == LyricsProvider.SIMPMUSIC &&
                screenDataState.lyricsData
                    ?.lyrics
                    ?.simpMusicLyrics != null
        val canVoteTranslatedLyrics =
            screenDataState.lyricsData?.translatedLyrics?.second == LyricsProvider.SIMPMUSIC &&
                screenDataState.lyricsData
                    ?.translatedLyrics
                    ?.first
                    ?.simpMusicLyrics != null

        VoteLyricsDialog(
            canVoteLyrics = canVoteLyrics,
            canVoteTranslatedLyrics = canVoteTranslatedLyrics,
            lyricsVoteState = lyricsVoteState,
            translatedLyricsVoteState = translatedVoteState,
            onVoteLyrics = { upvote ->
                sharedViewModel.voteLyrics(upvote)
            },
            onVoteTranslatedLyrics = { upvote ->
                sharedViewModel.voteTranslatedLyrics(upvote)
            },
            onDismiss = {
                showVoteDialog = false
            },
        )
    }

    when (nowPlayingStyle) {
        DataStoreManager.NOW_PLAYING_STYLE_M3_EXPRESSIVE ->
            NowPlayingContentM3Expressive(
                state = state,
                actions = actions,
            )

        DataStoreManager.NOW_PLAYING_STYLE_APPLE_MUSIC ->
            NowPlayingContentAppleMusic(
                state = state,
                actions = actions,
            )

        DataStoreManager.NOW_PLAYING_STYLE_SOUNDCLOUD ->
            NowPlayingContentSoundCloud(
                state = state,
                actions = actions,
            )

        else ->
            NowPlayingContentSpotify(
                state = state,
                actions = actions,
            )
    }
}
