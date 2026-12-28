package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import com.maxrave.common.LibraryChipType
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.PodcastsEntity
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.model.taste.TasteProfile
import com.maxrave.domain.utils.LocalResource
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.isDeviceAudioSupported
import com.maxrave.simpmusic.expect.shareUrl
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.extension.copy
import com.maxrave.simpmusic.extension.glassHazeSource
import com.maxrave.simpmusic.extension.isScrollingUp
import com.maxrave.simpmusic.extension.ultraThinBackdropBarBlur
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.ActionButton
import com.maxrave.simpmusic.ui.component.CenterLoadingBox
import com.maxrave.simpmusic.ui.component.Chip
import com.maxrave.simpmusic.ui.component.ClearFilterChip
import com.maxrave.simpmusic.ui.component.CreateDualPlaylistDialog
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.GridLibraryPlaylist
import com.maxrave.simpmusic.ui.component.LibraryPlaylistGridItem
import com.maxrave.simpmusic.ui.component.LibraryPlaylistGridRow
import com.maxrave.simpmusic.ui.component.LibraryPlaylistsToolbar
import com.maxrave.simpmusic.ui.component.LibrarySortOptions
import com.maxrave.simpmusic.ui.component.LibrarySortSheet
import com.maxrave.simpmusic.ui.component.LibraryTilingBox
import com.maxrave.simpmusic.ui.component.ListenTogetherIconButton
import com.maxrave.simpmusic.ui.component.PlaylistFullWidthItems
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.component.taste.ShareTasteSheet
import com.maxrave.simpmusic.ui.component.taste.TasteCard
import com.maxrave.simpmusic.ui.icon.Add
import com.maxrave.simpmusic.ui.icon.Delete
import com.maxrave.simpmusic.ui.icon.History
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PeopleAlt
import com.maxrave.simpmusic.ui.icon.Refresh
import com.maxrave.simpmusic.ui.icon.Share
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.ListenTogetherDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.SettingsDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryHistoryDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PodcastDestination
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.LocalLiquidGlassEnabled
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.utils.THUMB_CARD_PX
import com.maxrave.simpmusic.utils.THUMB_SMALL_PX
import com.maxrave.simpmusic.utils.enqueueArtworkPrefetch
import com.maxrave.simpmusic.utils.enqueueTrackArtworkPrefetch
import com.maxrave.simpmusic.utils.primeCollectionArtworkNavigation
import com.maxrave.simpmusic.viewModel.LibraryLayoutMode
import com.maxrave.simpmusic.viewModel.LibrarySortOrder
import com.maxrave.simpmusic.viewModel.LibraryViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.TasteUiState
import com.maxrave.simpmusic.viewModel.TasteViewModel
import com.maxrave.simpmusic.viewModel.YOUTUBE_LIKED_MUSIC_THUMBNAIL_URL
import com.maxrave.simpmusic.viewModel.deduplicateYouTubePlaylistsWithoutLiked
import com.maxrave.simpmusic.viewModel.orderLibraryFilterChips
import com.maxrave.simpmusic.viewModel.sortYouTubePlaylists
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.clear_filter
import simpmusic.composeapp.generated.resources.create_playlist_action
import simpmusic.composeapp.generated.resources.delete
import simpmusic.composeapp.generated.resources.delete_playlist
import simpmusic.composeapp.generated.resources.delete_playlist_confirm_title
import simpmusic.composeapp.generated.resources.delete_playlist_confirm_youtube_body
import simpmusic.composeapp.generated.resources.downloaded_playlists
import simpmusic.composeapp.generated.resources.downloads_tab
import simpmusic.composeapp.generated.resources.favorite_playlists
import simpmusic.composeapp.generated.resources.favorite_podcasts
import simpmusic.composeapp.generated.resources.library
import simpmusic.composeapp.generated.resources.mix_for_you
import simpmusic.composeapp.generated.resources.no_charts_found
import simpmusic.composeapp.generated.resources.no_favorite_playlists
import simpmusic.composeapp.generated.resources.no_favorite_podcasts
import simpmusic.composeapp.generated.resources.on_device
import simpmusic.composeapp.generated.resources.playlist
import simpmusic.composeapp.generated.resources.share
import simpmusic.composeapp.generated.resources.simpmusic_charts
import simpmusic.composeapp.generated.resources.wrapped
import simpmusic.composeapp.generated.resources.your_library
import simpmusic.composeapp.generated.resources.your_playlists
import simpmusic.composeapp.generated.resources.your_youtube_playlists
import simpmusic.composeapp.generated.resources.youtube_liked_music

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    innerPadding: PaddingValues,
    viewModel: LibraryViewModel = koinInject(),
    sharedViewModel: SharedViewModel = koinInject(),
    navController: NavController,
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    val density = LocalDensity.current

    val loggedIn by viewModel.youtubeLoggedIn.collectAsStateWithLifecycle()
    // Wrapped and its recaps are built entirely from playback_event, so the chip follows the same
    // setting the Analytics tab does.
    val localTrackingEnabled by viewModel.localTrackingEnabled.collectAsStateWithLifecycle()
    val monthlyRecaps by viewModel.monthlyRecaps.collectAsStateWithLifecycle()
    val youTubePlaylist by viewModel.youTubePlaylist.collectAsStateWithLifecycle()
    val isRefreshingYouTubePlaylists by viewModel.isRefreshingYouTubePlaylists.collectAsStateWithLifecycle()
    val isCreatingPlaylist by viewModel.isCreatingPlaylist.collectAsStateWithLifecycle()
    val favoritePlaylist by viewModel.favoritePlaylist.collectAsStateWithLifecycle()
    val downloadedPlaylist by viewModel.downloadedPlaylist.collectAsStateWithLifecycle()
    val favoritePodcasts by viewModel.favoritePodcasts.collectAsStateWithLifecycle()
    val chartPlaylists by viewModel.chartPlaylists.collectAsStateWithLifecycle()
    val layoutMode by viewModel.libraryLayoutMode.collectAsStateWithLifecycle()
    val sortOrder by viewModel.librarySortOrder.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val standaloneDownloadedSongs by viewModel.standaloneDownloadedSongs.collectAsStateWithLifecycle()
    val localPlaylists by viewModel.yourLocalPlaylist.collectAsStateWithLifecycle()
    val libraryOverview by viewModel.libraryOverview.collectAsStateWithLifecycle()
    val cachedPreview by viewModel.cachedPreview.collectAsStateWithLifecycle()
    // The player cache is no table to observe, so refresh cached songs each time Library is shown
    // — keeping the Downloads tab ("Músicas baixadas") accurate after playback or removal.
    if (getPlatform() == Platform.Android) {
        LaunchedEffect(Unit) { viewModel.refreshCachedSongs() }
    }

    val tasteViewModel: TasteViewModel = koinViewModel()
    // Held here rather than inside the list item, so the sheet does not close if its card scrolls
    // out of composition behind it.
    var sharingTaste by remember { mutableStateOf<TasteProfile?>(null) }
    var menuYouTubePlaylist by remember { mutableStateOf<PlaylistsResult?>(null) }
    var pendingDeleteYouTubePlaylist by remember { mutableStateOf<PlaylistsResult?>(null) }
    val accountThumbnail by viewModel.accountThumbnail.collectAsStateWithLifecycle()

    var topAppBarHeight by remember {
        mutableStateOf(0.dp)
    }
    var showAddSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }

    val chipRowState = rememberLazyListState()
    val currentFilter by viewModel.currentScreen.collectAsStateWithLifecycle()
    // A chip asked for by a deep link (simpmusic://library?tab=…), applied once and cleared.
    val libraryTabRequest by sharedViewModel.libraryTabRequest.collectAsStateWithLifecycle()
    LaunchedEffect(libraryTabRequest) {
        libraryTabRequest?.let {
            val target =
                if (it == LibraryChipType.YOUTUBE_MUSIC_PLAYLIST ||
                    it == LibraryChipType.YOUTUBE_MIX_FOR_YOU ||
                    it == LibraryChipType.LOCAL_PLAYLIST ||
                    (it == LibraryChipType.DEVICE_AUDIO && !isDeviceAudioSupported())
                ) {
                    LibraryChipType.YOUR_LIBRARY
                } else {
                    it
                }
            viewModel.setCurrentScreen(target)
            sharedViewModel.requestLibraryTab(null)
        }
    }

    LaunchedEffect(currentFilter, loggedIn, isOffline) {
        when (currentFilter) {
            // Your YouTube Playlists now lives directly inside Your library, Mix for you has
            // its own nav tab, and Local Playlists was removed as a standalone chip. Redirect
            // persisted or deep-linked selections back to YOUR_LIBRARY.
            LibraryChipType.YOUTUBE_MUSIC_PLAYLIST,
            LibraryChipType.YOUTUBE_MIX_FOR_YOU,
            LibraryChipType.LOCAL_PLAYLIST -> {
                viewModel.setCurrentScreen(LibraryChipType.YOUR_LIBRARY)
            }

            LibraryChipType.DEVICE_AUDIO -> {
                if (!isDeviceAudioSupported()) {
                    viewModel.setCurrentScreen(LibraryChipType.YOUR_LIBRARY)
                } else {
                    viewModel.getLocalPlaylist()
                }
            }

            LibraryChipType.YOUR_LIBRARY -> {
                if (loggedIn) {
                    viewModel.warmUpYouTubePlaylists(forceRefresh = false)
                }
            }

            LibraryChipType.FAVORITE_PLAYLIST -> {
                viewModel.getPlaylistFavorite()
            }

            LibraryChipType.DOWNLOADED_PLAYLIST -> {
                viewModel.getDownloadedPlaylist()
            }

            LibraryChipType.FAVORITE_PODCAST -> {
                viewModel.getFavoritePodcasts()
            }

            LibraryChipType.CHART -> {
                if (!isOffline && chartPlaylists.data.isNullOrEmpty()) {
                    viewModel.getChartPlaylists()
                }
            }

            LibraryChipType.WRAPPED -> {
                viewModel.getMonthlyRecaps()
            }
        }
    }

    // Share the root phone backdrop directly so Library is recorded ONCE per frame for top bar,
    // chips, MiniPlayer, and bottom bar (zero nested full-screen offscreen layers).
    val chipBackdrop =
        com.maxrave.simpmusic.expect.ui.LocalRootBackdrop.current
            ?: rememberBackdrop(MaterialTheme.colorScheme.background)
    Crossfade(
        modifier =
            Modifier.layerBackdrop(
                chipBackdrop,
                enabled =
                    com.maxrave.simpmusic.ui.component.LocalGlassEffectsEnabled.current &&
                        !com.maxrave.simpmusic.expect.ui.LocalRootBackdropOccluded.current,
            ),
        targetState = currentFilter,
    ) { filter ->
        when (filter) {
            LibraryChipType.YOUR_LIBRARY -> {
                val state = rememberLazyListState()
                val isScrollingUpState = state.isScrollingUp()
                LaunchedEffect(state) {
                    snapshotFlow { state.firstVisibleItemIndex <= 1 || isScrollingUpState.value }
                        .distinctUntilChanged()
                        .collect { onScrolling.invoke(it) }
                }

                val pullToRefreshState = rememberPullToRefreshState()
                val visibleYouTubePlaylists =
                    remember(youTubePlaylist.data, sortOrder) {
                        sortYouTubePlaylists(
                            playlists = deduplicateYouTubePlaylistsWithoutLiked(youTubePlaylist.data ?: emptyList()),
                            order = sortOrder,
                        )
                    }
                val platformContext = LocalPlatformContext.current
                LaunchedEffect(loggedIn, visibleYouTubePlaylists, layoutMode) {
                    if (loggedIn) {
                        if (layoutMode == LibraryLayoutMode.GRID) {
                            // The grid draws bigger covers than the rows do.
                            enqueueArtworkPrefetch(
                                platformContext = platformContext,
                                rawUrl = YOUTUBE_LIKED_MUSIC_THUMBNAIL_URL,
                                targetPx = THUMB_CARD_PX,
                            )
                            visibleYouTubePlaylists.take(12).forEach {
                                enqueueArtworkPrefetch(
                                    platformContext = platformContext,
                                    rawUrl = it.thumbnails.lastOrNull()?.url,
                                    targetPx = THUMB_CARD_PX,
                                )
                            }
                        }
                        enqueueArtworkPrefetch(
                            platformContext = platformContext,
                            rawUrl = YOUTUBE_LIKED_MUSIC_THUMBNAIL_URL,
                            targetPx = THUMB_SMALL_PX,
                        )
                        enqueueTrackArtworkPrefetch(
                            platformContext = platformContext,
                            rawUrls = visibleYouTubePlaylists.map { it.thumbnails.lastOrNull()?.url },
                            maxCount = 24,
                        )
                    }
                }
                val showTopIndicator = isRefreshingYouTubePlaylists

                PullToRefreshBox(
                    modifier = Modifier.fillMaxSize(),
                    state = pullToRefreshState,
                    onRefresh = {
                        if (SHOW_LIBRARY_TILING_BOX && getPlatform() == Platform.Android) {
                            viewModel.refreshCachedPreview()
                        }
                        if (loggedIn) {
                            viewModel.getYouTubePlaylist()
                        }
                    },
                    isRefreshing = showTopIndicator,
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = pullToRefreshState,
                            isRefreshing = showTopIndicator,
                            modifier =
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = topAppBarHeight),
                            containerColor = PullToRefreshDefaults.indicatorContainerColor,
                            color = PullToRefreshDefaults.indicatorColor,
                            maxDistance = PullToRefreshDefaults.PositionalThreshold,
                        )
                    },
                ) {
                    // Desktop windows run wide; this tab keeps to the floating capsule player's width
                    // so its cards line up with the capsule instead of stretching edge to edge. Done
                    // as content padding rather than by narrowing the list, so the side gutters stay
                    // part of it and the wheel still scrolls there.
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val layoutDirection = LocalLayoutDirection.current
                        val innerStart = innerPadding.calculateStartPadding(layoutDirection)
                        val innerEnd = innerPadding.calculateEndPadding(layoutDirection)
                        val sideInset =
                            if (getPlatform() == Platform.Desktop) {
                                ((maxWidth - innerStart - innerEnd - YOUR_LIBRARY_MAX_WIDTH) / 2).coerceAtLeast(0.dp)
                            } else {
                                0.dp
                            }
                        val likedMusicTitle = stringResource(Res.string.youtube_liked_music)
                        val likedPlaylist =
                            remember(likedMusicTitle) {
                                PlaylistEntity(
                                    title = likedMusicTitle,
                                    author = "YouTube Music",
                                    id = "LM",
                                    description = "PIN",
                                    thumbnails = YOUTUBE_LIKED_MUSIC_THUMBNAIL_URL,
                                )
                            }

                        LazyColumn(
                            contentPadding =
                                innerPadding.copy(
                                    start = innerStart + sideInset,
                                    top = topAppBarHeight,
                                    end = innerEnd + sideInset,
                                ),
                            state = state,
                        ) {
                            // Hidden for now, kept so the cards can come back: flip SHOW_LIBRARY_TILING_BOX.
                            if (SHOW_LIBRARY_TILING_BOX) {
                                item {
                                    LibraryTilingBox(navController, libraryOverview, cachedPreview)
                                }
                            }

                            // The reading is drawn from playback_event, so the card follows the same
                            // setting the Wrapped chip and the Analytics tab do.
                            if (localTrackingEnabled) {
                                item(key = "taste") {
                                    val tasteState by tasteViewModel.uiState.collectAsStateWithLifecycle()
                                    if (tasteState != TasteUiState.Hidden) {
                                        TasteCard(
                                            state = tasteState,
                                            onGenerate = tasteViewModel::generate,
                                            onOpenSettings = { navController.navigate(SettingsDestination) },
                                            onShare = { sharingTaste = it },
                                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                                        )
                                    }
                                }
                            }

                            if (loggedIn) {
                                // Replaces the old "Your YouTube Playlists" header: sort order and
                                // list/grid switch. Refreshing stays on pull-to-refresh above.
                                item(key = "youtube_playlists_toolbar", contentType = "library_playlists_toolbar") {
                                    LibraryPlaylistsToolbar(
                                        sortLabel = LibrarySortOptions.getOrNull(sortOrder.ordinal)?.label ?: LibrarySortOptions[0].label,
                                        layoutMode = layoutMode,
                                        onSortClick = { showSortSheet = true },
                                        onLayoutToggle = { viewModel.setLibraryLayoutMode(layoutMode.toggled()) },
                                    )
                                }

                                if (layoutMode == LibraryLayoutMode.GRID) {
                                    // Two covers per line; Create playlist first, then Liked Music, then playlists.
                                    val gridCells: List<YourLibraryGridCell> =
                                        listOf(YourLibraryGridCell.CreatePlaylist, YourLibraryGridCell.LikedMusic) +
                                            visibleYouTubePlaylists.map { YourLibraryGridCell.RemotePlaylist(it) }
                                    itemsIndexed(
                                        items = gridCells.chunked(2),
                                        key = { index, row ->
                                            val firstKey =
                                                when (val c = row.first()) {
                                                    YourLibraryGridCell.CreatePlaylist -> "create"
                                                    YourLibraryGridCell.LikedMusic -> "liked"
                                                    is YourLibraryGridCell.RemotePlaylist -> c.playlist.browseId
                                                }
                                            "ytgrid_${firstKey}_$index"
                                        },
                                        contentType = { _, _ -> "youtube_playlist_grid_row" },
                                    ) { _, row ->
                                        LibraryPlaylistGridRow(
                                            left = {
                                                YouTubePlaylistGridCell(
                                                    cell = row[0],
                                                    likedPlaylist = likedPlaylist,
                                                    navController = navController,
                                                    onCreatePlaylist = { showAddSheet = true },
                                                    onLongClickRemote = { menuYouTubePlaylist = it },
                                                )
                                            },
                                            right = {
                                                if (row.size > 1) {
                                                    YouTubePlaylistGridCell(
                                                        cell = row[1],
                                                        likedPlaylist = likedPlaylist,
                                                        navController = navController,
                                                        onCreatePlaylist = { showAddSheet = true },
                                                        onLongClickRemote = { menuYouTubePlaylist = it },
                                                    )
                                                }
                                            },
                                        )
                                    }
                                    if (youTubePlaylist is LocalResource.Loading && visibleYouTubePlaylists.isEmpty()) {
                                        item(key = "yt_playlists_loading") {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(96.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                CenterLoadingBox(Modifier.size(32.dp))
                                            }
                                        }
                                    }
                                } else {
                                    item(key = "yt_create_playlist_row", contentType = "create_playlist_row") {
                                        CreatePlaylistLibraryRow(onClick = { showAddSheet = true })
                                    }

                                    item(key = "yt_liked_music_pinned", contentType = "youtube_playlist_row") {
                                        PlaylistFullWidthItems(
                                            data = likedPlaylist,
                                            thumbSize = 64.dp,
                                            compactStartPadding = true,
                                            onClickListener = {
                                                primeCollectionArtworkNavigation(
                                                    platformContext = platformContext,
                                                    collectionId = likedPlaylist.id,
                                                    rawThumbUrl = likedPlaylist.thumbnails,
                                                )
                                                navController.navigate(PlaylistDestination(likedPlaylist.id)) {
                                                    launchSingleTop = true
                                                }
                                            },
                                        )
                                    }

                                    if (youTubePlaylist is LocalResource.Loading && visibleYouTubePlaylists.isEmpty()) {
                                        item(key = "yt_playlists_loading") {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(96.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                CenterLoadingBox(Modifier.size(32.dp))
                                            }
                                        }
                                    } else {
                                        itemsIndexed(
                                            items = visibleYouTubePlaylists,
                                            key = { index, item -> "ytpl_${item.browseId}_$index" },
                                            contentType = { _, _ -> "youtube_playlist_row" },
                                        ) { _, playlist ->
                                            PlaylistFullWidthItems(
                                                data = playlist,
                                                thumbSize = 64.dp,
                                                compactStartPadding = true,
                                                onClickListener = {
                                                    primeCollectionArtworkNavigation(
                                                        platformContext = platformContext,
                                                        collectionId = playlist.browseId,
                                                        rawThumbUrl = playlist.thumbnails.lastOrNull()?.url,
                                                    )
                                                    navController.navigate(
                                                        PlaylistDestination(
                                                            playlistId = playlist.browseId,
                                                            isYourYouTubePlaylist = true,
                                                        ),
                                                    ) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                rightView = {
                                                    IconButton(onClick = { menuYouTubePlaylist = playlist }) {
                                                        Icon(
                                                            imageVector = SimpIcons.MoreVert,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            } else {
                                item(key = "yt_create_playlist_row", contentType = "create_playlist_row") {
                                    CreatePlaylistLibraryRow(onClick = { showAddSheet = true })
                                }
                            }

                            item {
                                EndOfPage()
                            }
                        }
                        VerticalScrollBar(
                            scrollState = state,
                            modifier = Modifier.padding(top = topAppBarHeight, bottom = DesktopMiniPlayerClearance),
                        )
                    }
                }
            }

            // Nothing to draw: YouTube playlists live in YOUR_LIBRARY, MixForYouScreen owns Mix
            // for you, and the standalone Local Playlists tab was removed.
            LibraryChipType.YOUTUBE_MUSIC_PLAYLIST,
            LibraryChipType.YOUTUBE_MIX_FOR_YOU,
            LibraryChipType.LOCAL_PLAYLIST -> Unit

            LibraryChipType.FAVORITE_PLAYLIST -> {
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    favoritePlaylist,
                    emptyText = Res.string.no_favorite_playlists,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getPlaylistFavorite()
                }
            }

            LibraryChipType.DOWNLOADED_PLAYLIST -> {
                LibraryDownloadsTab(
                    contentPadding = innerPadding.copy(top = topAppBarHeight),
                    isOffline = isOffline,
                    layoutMode = layoutMode,
                    sortOrder = sortOrder,
                    downloadedCollections = downloadedPlaylist,
                    standaloneSongsCount = standaloneDownloadedSongs.size,
                    onToggleLayoutMode = { viewModel.setLibraryLayoutMode(layoutMode.toggled()) },
                    onOpenSortSheet = { showSortSheet = true },
                    onOpenStandaloneDownloaded = {
                        navController.navigate(
                            LibraryDynamicPlaylistDestination(
                                type = LibraryDynamicPlaylistType.StandaloneDownloaded.toStringParams(),
                            ),
                        )
                    },
                    onOpenCollection = { item ->
                        when (item) {
                            is AlbumEntity ->
                                navController.navigate(AlbumDestination(item.browseId)) {
                                    launchSingleTop = true
                                }
                            is PlaylistEntity ->
                                navController.navigate(PlaylistDestination(item.id)) {
                                    launchSingleTop = true
                                }
                            is LocalPlaylistEntity -> navController.navigate(LocalPlaylistDestination(item.id))
                            is PlaylistsResult ->
                                navController.navigate(
                                    PlaylistDestination(
                                        playlistId = item.browseId,
                                        isYourYouTubePlaylist = true,
                                    ),
                                ) {
                                    launchSingleTop = true
                                }
                            is PodcastsEntity -> navController.navigate(PodcastDestination(item.podcastId))
                        }
                    },
                    onRefresh = { viewModel.getDownloadedPlaylist() },
                    onScrolling = onScrolling,
                )
            }

            LibraryChipType.FAVORITE_PODCAST -> {
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    favoritePodcasts,
                    emptyText = Res.string.no_favorite_podcasts,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getFavoritePodcasts()
                }
            }

            LibraryChipType.CHART -> {
                GridLibraryPlaylist(
                    navController,
                    innerPadding.copy(top = topAppBarHeight),
                    chartPlaylists,
                    emptyText = Res.string.no_charts_found,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getChartPlaylists()
                }
            }

            LibraryChipType.WRAPPED -> {
                LibraryWrappedTab(
                    navController = navController,
                    contentPadding = innerPadding.copy(top = topAppBarHeight),
                    recaps = monthlyRecaps,
                    onScrolling = onScrolling,
                ) {
                    viewModel.getMonthlyRecaps()
                }
            }

            LibraryChipType.DEVICE_AUDIO -> {
                if (isDeviceAudioSupported()) {
                    DeviceAudioLibraryTab(
                        contentPadding = innerPadding.copy(top = topAppBarHeight),
                        onScrolling = onScrolling,
                        localPlaylists = localPlaylists,
                        onOpenLocalPlaylist = { localPlaylist ->
                            navController.navigate(LocalPlaylistDestination(id = localPlaylist.id))
                        },
                        onCreateLocalPlaylist = { showAddSheet = true },
                        onDeleteLocalPlaylist = { localPlaylist ->
                            viewModel.deleteLocalPlaylist(localPlaylist.id)
                        },
                    )
                }
            }
        }
    }
    sharingTaste?.let { profile ->
        ShareTasteSheet(profile = profile, onDismiss = { sharingTaste = null })
    }
    menuYouTubePlaylist?.let { targetPlaylist ->
        val shareTitle = stringResource(Res.string.share)
        ModalBottomSheet(
            onDismissRequest = { menuYouTubePlaylist = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                ActionButton(
                    icon = SimpIcons.Delete,
                    text = Res.string.delete_playlist,
                ) {
                    menuYouTubePlaylist = null
                    pendingDeleteYouTubePlaylist = targetPlaylist
                }
                ActionButton(
                    icon = SimpIcons.Share,
                    text = Res.string.share,
                ) {
                    val url = "https://music.youtube.com/playlist?list=${targetPlaylist.browseId.removePrefix("VL")}"
                    shareUrl(shareTitle, url)
                    menuYouTubePlaylist = null
                }
            }
        }
    }
    pendingDeleteYouTubePlaylist?.let { targetPlaylist ->
        AlertDialog(
            onDismissRequest = { pendingDeleteYouTubePlaylist = null },
            title = { Text(stringResource(Res.string.delete_playlist_confirm_title)) },
            text = { Text(stringResource(Res.string.delete_playlist_confirm_youtube_body, targetPlaylist.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteYouTubePlaylist = null
                        viewModel.deleteYouTubePlaylist(targetPlaylist.browseId)
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteYouTubePlaylist = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }
    if (showSortSheet) {
        LibrarySortSheet(
            selectedIndex = sortOrder.ordinal,
            onSelect = { index ->
                LibrarySortOrder.entries.getOrNull(index)?.let { viewModel.setLibrarySortOrder(it) }
            },
            onDismiss = { showSortSheet = false },
        )
    }
    if (showAddSheet) {
        CreateDualPlaylistDialog(
            isYouTubeLoggedIn = loggedIn,
            isCreating = isCreatingPlaylist,
            onDismiss = { showAddSheet = false },
            onCreate = { title, privacyStatus ->
                viewModel.createSyncedPlaylist(
                    title = title,
                    privacyStatus = privacyStatus,
                ) { result ->
                    showAddSheet = false
                    val ytId = result.youtubePlaylistId
                    if (ytId != null) {
                        navController.navigate(
                            PlaylistDestination(
                                playlistId = ytId,
                                isYourYouTubePlaylist = true,
                            ),
                        )
                    } else {
                        navController.navigate(LocalPlaylistDestination(id = result.localId))
                    }
                }
            },
        )
    }
    Column(
        Modifier
            .background(Color.Transparent)
            .ultraThinBackdropBarBlur(chipBackdrop).onGloballyPositioned { coordinates ->
                topAppBarHeight = with(density) { coordinates.size.height.toDp() }
            },
    ) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(Res.string.library),
                    style = typo().titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            },
            colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            navigationIcon = {
                AnimatedVisibility(
                    !accountThumbnail.isNullOrEmpty(),
                    modifier = Modifier.padding(horizontal = 12.dp),
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val accountRequest =
                        com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                            rawUrl = accountThumbnail,
                            targetPx = com.maxrave.simpmusic.utils.THUMB_SMALL_PX,
                            crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_FAST_MS,
                        )
                    AsyncImage(
                        model = accountRequest,
                        placeholder = rememberVectorPainter(SimpIcons.PeopleAlt),
                        error = rememberVectorPainter(SimpIcons.PeopleAlt),
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(26.dp)
                                .clip(CircleShape),
                    )
                }
            },
            actions = {
                RippleIconButton(
                    imageVector = SimpIcons.History,
                    tint = MaterialTheme.colorScheme.onBackground,
                    onClick = { navController.navigate(LibraryHistoryDestination) },
                )
                ListenTogetherIconButton { navController.navigate(ListenTogetherDestination) }
            },
        )
        val visibleChipTypes =
            remember(localTrackingEnabled, isOffline) {
                if (isOffline) {
                    listOfNotNull(
                        LibraryChipType.DOWNLOADED_PLAYLIST,
                        LibraryChipType.DEVICE_AUDIO.takeIf { isDeviceAudioSupported() },
                    )
                } else {
                    listOfNotNull(
                        LibraryChipType.DOWNLOADED_PLAYLIST,
                        LibraryChipType.DEVICE_AUDIO.takeIf { isDeviceAudioSupported() },
                        LibraryChipType.FAVORITE_PLAYLIST,
                        LibraryChipType.FAVORITE_PODCAST,
                        LibraryChipType.CHART,
                        LibraryChipType.WRAPPED.takeIf { localTrackingEnabled },
                    )
                }
            }
        val orderedChipTypes =
            remember(visibleChipTypes, currentFilter, isOffline) {
                orderLibraryFilterChips(visibleChipTypes, currentFilter, isOffline = isOffline)
            }
        val showClearChip =
            if (isOffline) {
                currentFilter != LibraryChipType.DOWNLOADED_PLAYLIST
            } else {
                currentFilter != LibraryChipType.YOUR_LIBRARY
            }
        LaunchedEffect(currentFilter, isOffline) {
            if (chipRowState.firstVisibleItemIndex != 0 || chipRowState.firstVisibleItemScrollOffset != 0) {
                chipRowState.animateScrollToItem(0)
            }
        }
        val chipFadeInSpec = remember { tween<Float>(durationMillis = 220) }
        val chipFadeOutSpec = remember { tween<Float>(durationMillis = 180) }
        val chipPlacementSpec = remember { spring<androidx.compose.ui.unit.IntOffset>(stiffness = Spring.StiffnessMediumLow) }
        LazyRow(
            state = chipRowState,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .background(Color.Transparent),
            contentPadding = PaddingValues(horizontal = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showClearChip) {
                item(key = "clear_filter") {
                    ClearFilterChip(
                        contentDescription = stringResource(Res.string.clear_filter),
                        backdrop = chipBackdrop,
                        modifier =
                            Modifier.animateItem(
                                fadeInSpec = chipFadeInSpec,
                                placementSpec = chipPlacementSpec,
                                fadeOutSpec = chipFadeOutSpec,
                            ),
                        onClick = { viewModel.clearFilter() },
                    )
                }
            }
            items(
                items = orderedChipTypes,
                key = { it.name },
            ) { type ->
                val isSelected = type == currentFilter
                Chip(
                    isAnimated = false,
                    isSelected = isSelected,
                    text =
                        when (type) {
                            LibraryChipType.YOUR_LIBRARY -> stringResource(Res.string.your_library)
                            LibraryChipType.DEVICE_AUDIO -> stringResource(Res.string.on_device)
                            LibraryChipType.YOUTUBE_MUSIC_PLAYLIST -> stringResource(Res.string.your_youtube_playlists)
                            LibraryChipType.YOUTUBE_MIX_FOR_YOU -> stringResource(Res.string.mix_for_you)
                            LibraryChipType.LOCAL_PLAYLIST -> stringResource(Res.string.your_playlists)
                            LibraryChipType.FAVORITE_PLAYLIST -> stringResource(Res.string.favorite_playlists)
                            LibraryChipType.DOWNLOADED_PLAYLIST -> stringResource(Res.string.downloads_tab)
                            LibraryChipType.FAVORITE_PODCAST -> stringResource(Res.string.favorite_podcasts)
                            LibraryChipType.CHART -> stringResource(Res.string.simpmusic_charts)
                            LibraryChipType.WRAPPED -> stringResource(Res.string.wrapped)
                        },
                    backdrop = chipBackdrop,
                    modifier =
                        Modifier.animateItem(
                            fadeInSpec = chipFadeInSpec,
                            placementSpec = chipPlacementSpec,
                            fadeOutSpec = chipFadeOutSpec,
                        ),
                ) {
                    if (isSelected) {
                        viewModel.clearFilter()
                    } else {
                        viewModel.setCurrentScreen(type)
                    }
                }
            }
        }
    }
}

/**
 * How wide the Your Library tab may get on Desktop: the floating capsule player's own width plus
 * the 10dp gutter every row of this list already carries, so the cards' edges land on the
 * capsule's. The capsule has no width constant of its own — `MiniPlayer`'s Desktop row sums to
 * 16 + 200 (controls) + 29 (divider) + 300 (track) + 29 (divider) + 232 (heart cell 40 + four
 * 48dp icon buttons) + 16 = 822dp — so this must follow if that row changes.
 */
internal val YOUR_LIBRARY_MAX_WIDTH = 842.dp

/**
 * Whether the Favorite / Followed / Most played / Downloaded / Cached cards ([LibraryTilingBox])
 * show at the top of Your library. Off for now; set to true to bring them back.
 */
internal const val SHOW_LIBRARY_TILING_BOX = false

private sealed interface YourLibraryGridCell {
    data object CreatePlaylist : YourLibraryGridCell

    data object LikedMusic : YourLibraryGridCell

    data class RemotePlaylist(
        val playlist: PlaylistsResult,
    ) : YourLibraryGridCell
}

/**
 * Spotify-style "+ Criar playlist" row placed directly above Liked Music in [LibraryScreen].
 */
@Composable
private fun CreatePlaylistLibraryRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(64.dp)
                    .clip(ArtworkShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SimpIcons.Add,
                contentDescription = stringResource(Res.string.create_playlist_action),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = stringResource(Res.string.create_playlist_action),
            style = typo().titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/**
 * Square dark tile matching [LibraryPlaylistGridItem] for creating a playlist in Grid layout.
 */
@Composable
private fun CreatePlaylistGridCell(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ArtworkShape)
                .clickable(onClick = onClick),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(ArtworkShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SimpIcons.Add,
                contentDescription = stringResource(Res.string.create_playlist_action),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(44.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.create_playlist_action),
            style = typo().titleSmall,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** One cell of the grid layout: Create Playlist, Liked Music, or a remote playlist. */
@Composable
private fun YouTubePlaylistGridCell(
    cell: YourLibraryGridCell,
    likedPlaylist: PlaylistEntity,
    navController: NavController,
    onCreatePlaylist: () -> Unit,
    onLongClickRemote: (PlaylistsResult) -> Unit,
) {
    val platformContext = LocalPlatformContext.current
    val playlistLabel = stringResource(Res.string.playlist)
    when (cell) {
        YourLibraryGridCell.CreatePlaylist -> {
            CreatePlaylistGridCell(onClick = onCreatePlaylist)
        }

        YourLibraryGridCell.LikedMusic -> {
            LibraryPlaylistGridItem(
                title = likedPlaylist.title,
                subtitle = "$playlistLabel • ${likedPlaylist.author.orEmpty()}",
                thumbnailUrl = likedPlaylist.thumbnails,
                pinned = true,
                onClick = {
                    primeCollectionArtworkNavigation(
                        platformContext = platformContext,
                        collectionId = likedPlaylist.id,
                        rawThumbUrl = likedPlaylist.thumbnails,
                    )
                    navController.navigate(PlaylistDestination(likedPlaylist.id)) {
                        launchSingleTop = true
                    }
                },
            )
        }

        is YourLibraryGridCell.RemotePlaylist -> {
            val playlist = cell.playlist
            val thumb = playlist.thumbnails.lastOrNull()?.url.orEmpty()
            LibraryPlaylistGridItem(
                title = playlist.title,
                subtitle = (listOf(playlistLabel) + listOf(playlist.author, playlist.itemCount).filter { it.isNotBlank() }).joinToString(" • "),
                thumbnailUrl = thumb,
                pinned = false,
                onClick = {
                    primeCollectionArtworkNavigation(
                        platformContext = platformContext,
                        collectionId = playlist.browseId,
                        rawThumbUrl = thumb,
                    )
                    navController.navigate(
                        PlaylistDestination(
                            playlistId = playlist.browseId,
                            isYourYouTubePlaylist = true,
                        ),
                    ) {
                        launchSingleTop = true
                    }
                },
                onLongClick = { onLongClickRemote(playlist) },
            )
        }
    }
}
