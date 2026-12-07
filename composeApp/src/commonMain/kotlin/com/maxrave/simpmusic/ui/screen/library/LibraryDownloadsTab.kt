package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.PodcastsEntity
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.type.PlaylistType
import com.maxrave.domain.utils.LocalResource
import com.maxrave.domain.utils.connectArtists
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.extension.isScrollingUp
import com.maxrave.simpmusic.ui.component.CenterLoadingBox
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.LibraryPlaylistGridItem
import com.maxrave.simpmusic.ui.component.LibraryPlaylistGridRow
import com.maxrave.simpmusic.ui.component.LibraryPlaylistsToolbar
import com.maxrave.simpmusic.ui.component.LibrarySortOptions
import com.maxrave.simpmusic.ui.component.PlaylistFullWidthItems
import com.maxrave.simpmusic.ui.icon.CheckCircle
import com.maxrave.simpmusic.ui.icon.CloudOff
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.utils.THUMB_CARD_PX
import com.maxrave.simpmusic.utils.enqueueArtworkPrefetch
import com.maxrave.simpmusic.viewModel.LibraryLayoutMode
import com.maxrave.simpmusic.viewModel.LibrarySortOrder
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.album
import simpmusic.composeapp.generated.resources.automatic_playlist
import simpmusic.composeapp.generated.resources.downloaded_songs
import simpmusic.composeapp.generated.resources.no_downloads_yet
import simpmusic.composeapp.generated.resources.offline_showing_downloads
import simpmusic.composeapp.generated.resources.playlist
import simpmusic.composeapp.generated.resources.songs
import simpmusic.composeapp.generated.resources.you

private sealed interface DownloadsGridCell {
    data object StandaloneSongs : DownloadsGridCell

    data class Collection(
        val item: PlaylistType,
    ) : DownloadsGridCell
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryDownloadsTab(
    contentPadding: PaddingValues,
    isOffline: Boolean,
    layoutMode: LibraryLayoutMode,
    sortOrder: LibrarySortOrder,
    downloadedCollections: LocalResource<List<PlaylistType>>,
    standaloneSongsCount: Int,
    onToggleLayoutMode: () -> Unit,
    onOpenSortSheet: () -> Unit,
    onOpenStandaloneDownloaded: () -> Unit,
    onOpenCollection: (PlaylistType) -> Unit,
    onRefresh: () -> Unit,
    onScrolling: (onTop: Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    val isScrollingUpState = listState.isScrollingUp()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex <= 1 || isScrollingUpState.value }
            .distinctUntilChanged()
            .collect { onScrolling(it) }
    }

    val pullToRefreshState = rememberPullToRefreshState()
    var userRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(downloadedCollections) {
        if (downloadedCollections !is LocalResource.Loading) {
            userRefreshing = false
        }
    }
    val showTopSpinner = userRefreshing && downloadedCollections is LocalResource.Loading

    val rawCollections = downloadedCollections.data.orEmpty()
    val sortedCollections =
        remember(rawCollections, sortOrder) {
            when (sortOrder) {
                LibrarySortOrder.RECENT_ACTIVITY -> rawCollections
                LibrarySortOrder.TITLE_ASC -> rawCollections.sortedBy { collectionTitleOf(it).lowercase() }
                LibrarySortOrder.TITLE_DESC -> rawCollections.sortedByDescending { collectionTitleOf(it).lowercase() }
            }
        }

    val platformContext = LocalPlatformContext.current
    LaunchedEffect(sortedCollections, layoutMode) {
        if (layoutMode == LibraryLayoutMode.GRID && sortedCollections.isNotEmpty()) {
            sortedCollections.mapNotNull(::collectionThumbOf).take(16).forEach { url ->
                enqueueArtworkPrefetch(
                    platformContext = platformContext,
                    rawUrl = url,
                    targetPx = THUMB_CARD_PX,
                )
            }
        }
    }

    val hasAnyContent = standaloneSongsCount > 0 || sortedCollections.isNotEmpty()
    val showLoadingOnly = downloadedCollections is LocalResource.Loading && !hasAnyContent

    PullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        state = pullToRefreshState,
        onRefresh = {
            userRefreshing = true
            onRefresh()
        },
        isRefreshing = showTopSpinner,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullToRefreshState,
                isRefreshing = showTopSpinner,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = contentPadding.calculateTopPadding()),
                containerColor = PullToRefreshDefaults.indicatorContainerColor,
                color = PullToRefreshDefaults.indicatorColor,
                maxDistance = PullToRefreshDefaults.PositionalThreshold,
            )
        },
    ) {
        if (showLoadingOnly) {
            Box(
                modifier = Modifier.fillMaxSize().padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                CenterLoadingBox(Modifier.size(36.dp))
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                ) {
                    if (isOffline) {
                        item(key = "downloads_offline_status") {
                            OfflineStatusStrip(
                                text = stringResource(Res.string.offline_showing_downloads),
                            )
                        }
                    }

                    if (!hasAnyContent) {
                        item(key = "downloads_empty") {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 28.dp, vertical = 64.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(Res.string.no_downloads_yet),
                                    style = typo().bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        item(key = "downloads_toolbar", contentType = "downloads_toolbar") {
                            LibraryPlaylistsToolbar(
                                sortLabel = LibrarySortOptions.getOrNull(sortOrder.ordinal)?.label ?: LibrarySortOptions[0].label,
                                layoutMode = layoutMode,
                                onSortClick = onOpenSortSheet,
                                onLayoutToggle = onToggleLayoutMode,
                            )
                        }

                        if (layoutMode == LibraryLayoutMode.GRID) {
                            val gridCells =
                                buildList<DownloadsGridCell> {
                                    if (standaloneSongsCount > 0) {
                                        add(DownloadsGridCell.StandaloneSongs)
                                    }
                                    sortedCollections.forEach { item ->
                                        add(DownloadsGridCell.Collection(item))
                                    }
                                }
                            items(
                                items = gridCells.chunked(2),
                                key = { row ->
                                    val firstKey =
                                        when (val c = row.first()) {
                                            DownloadsGridCell.StandaloneSongs -> "standalone"
                                            is DownloadsGridCell.Collection -> collectionKeyOf(c.item)
                                        }
                                    "dlgrid_$firstKey"
                                },
                                contentType = { "downloads_grid_row" },
                            ) { row ->
                                LibraryPlaylistGridRow(
                                    left = {
                                        DownloadGridCellView(
                                            cell = row[0],
                                            standaloneSongsCount = standaloneSongsCount,
                                            onOpenStandaloneDownloaded = onOpenStandaloneDownloaded,
                                            onOpenCollection = onOpenCollection,
                                        )
                                    },
                                    right = {
                                        if (row.size > 1) {
                                            DownloadGridCellView(
                                                cell = row[1],
                                                standaloneSongsCount = standaloneSongsCount,
                                                onOpenStandaloneDownloaded = onOpenStandaloneDownloaded,
                                                onOpenCollection = onOpenCollection,
                                            )
                                        }
                                    },
                                )
                            }
                        } else {
                            if (standaloneSongsCount > 0) {
                                item(key = "downloads_standalone_row", contentType = "standalone_downloads_row") {
                                    StandaloneDownloadedRow(
                                        songsCount = standaloneSongsCount,
                                        onClick = onOpenStandaloneDownloaded,
                                    )
                                }
                            }
                            items(
                                items = sortedCollections,
                                key = { item -> "dlrow_${collectionKeyOf(item)}" },
                                contentType = { "download_collection_row" },
                            ) { item ->
                                PlaylistFullWidthItems(
                                    data = item,
                                    thumbSize = 64.dp,
                                    compactStartPadding = true,
                                    onClickListener = { onOpenCollection(item) },
                                )
                            }
                        }
                    }

                    item(key = "downloads_end") {
                        EndOfPage()
                    }
                }
                VerticalScrollBar(
                    scrollState = listState,
                    modifier =
                        Modifier.padding(
                            top = contentPadding.calculateTopPadding(),
                            bottom = DesktopMiniPlayerClearance,
                        ),
                )
            }
        }
    }
}

@Composable
private fun OfflineStatusStrip(text: String) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = SimpIcons.CloudOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = typo().labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StandaloneDownloadedRow(
    songsCount: Int,
    onClick: () -> Unit,
) {
    val autoLabel = stringResource(Res.string.automatic_playlist)
    val songsWord = stringResource(Res.string.songs).lowercase()
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(64.dp)
                    .clip(ArtworkShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF536DFE), Color(0xFF7C4DFF)),
                        ),
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SimpIcons.CheckCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.downloaded_songs),
                style = typo().titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$autoLabel • $songsCount $songsWord",
                style = typo().bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DownloadGridCellView(
    cell: DownloadsGridCell,
    standaloneSongsCount: Int,
    onOpenStandaloneDownloaded: () -> Unit,
    onOpenCollection: (PlaylistType) -> Unit,
) {
    when (cell) {
        DownloadsGridCell.StandaloneSongs -> {
            val autoLabel = stringResource(Res.string.automatic_playlist)
            val songsWord = stringResource(Res.string.songs).lowercase()
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(ArtworkShape)
                        .clickable(onClick = onOpenStandaloneDownloaded),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(ArtworkShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF536DFE), Color(0xFF7C4DFF)),
                                ),
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SimpIcons.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(56.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.downloaded_songs),
                    style = typo().titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "$autoLabel • $standaloneSongsCount $songsWord",
                    style = typo().bodySmall,
                    maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is DownloadsGridCell.Collection -> {
            val item = cell.item
            LibraryPlaylistGridItem(
                title = collectionTitleOf(item),
                subtitle = collectionSubtitleOf(item),
                thumbnailUrl = collectionThumbOf(item).orEmpty(),
                pinned = false,
                onClick = { onOpenCollection(item) },
            )
        }
    }
}

private fun collectionKeyOf(item: PlaylistType): String =
    when (item) {
        is AlbumEntity -> "album_${item.browseId}"
        is PlaylistEntity -> "pl_${item.id}"
        is LocalPlaylistEntity -> "local_${item.id}"
        is PlaylistsResult -> "ytpl_${item.browseId}"
        is PodcastsEntity -> "pod_${item.podcastId}"
        else -> "other_${item.hashCode()}"
    }

private fun collectionTitleOf(item: PlaylistType): String =
    when (item) {
        is AlbumEntity -> item.title
        is PlaylistEntity -> item.title
        is LocalPlaylistEntity -> item.title
        is PlaylistsResult -> item.title
        is PodcastsEntity -> item.title
        else -> ""
    }

private fun collectionThumbOf(item: PlaylistType): String? =
    when (item) {
        is AlbumEntity -> item.thumbnails
        is PlaylistEntity -> item.thumbnails
        is LocalPlaylistEntity -> item.thumbnail
        is PlaylistsResult -> item.thumbnails.lastOrNull()?.url
        is PodcastsEntity -> item.thumbnail
        else -> null
    }

@Composable
private fun collectionSubtitleOf(item: PlaylistType): String {
    val albumLabel = stringResource(Res.string.album)
    val playlistLabel = stringResource(Res.string.playlist)
    val youLabel = stringResource(Res.string.you)
    return when (item) {
        is AlbumEntity ->
            listOf(albumLabel, item.artistName?.connectArtists().orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        is PlaylistEntity ->
            listOf(playlistLabel, item.author.orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        is LocalPlaylistEntity -> "$playlistLabel • $youLabel"
        is PlaylistsResult ->
            listOf(playlistLabel, item.author)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        is PodcastsEntity -> item.authorName
        else -> ""
    }
}
