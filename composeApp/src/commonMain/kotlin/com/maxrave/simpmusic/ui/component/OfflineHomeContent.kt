package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.PodcastsEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.type.HomeContentType
import com.maxrave.domain.data.type.PlaylistType
import com.maxrave.simpmusic.expect.isDeviceAudioSupported
import com.maxrave.simpmusic.ui.icon.Download
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.Smartphone
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PodcastDestination
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.downloaded_playlists
import simpmusic.composeapp.generated.resources.downloaded_songs
import simpmusic.composeapp.generated.resources.local_playlists
import simpmusic.composeapp.generated.resources.no_downloaded_songs_yet
import simpmusic.composeapp.generated.resources.on_device
import simpmusic.composeapp.generated.resources.play_all
import simpmusic.composeapp.generated.resources.shuffle

@Composable
fun OfflineHomeContent(
    scrollState: LazyListState,
    topPadding: Dp,
    downloadedSongs: List<SongEntity>,
    downloadedPlaylists: List<PlaylistType>,
    localPlaylists: List<LocalPlaylistEntity>,
    navController: NavController,
    onOpenDownloaded: () -> Unit,
    onOpenDeviceAudio: () -> Unit,
    onPlayDownloadedSongs: (songs: List<SongEntity>, startIndex: Int, shuffle: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentPlaylists = downloadedPlaylists.filterIsInstance<HomeContentType>()
    val localHomePlaylists = localPlaylists.filterIsInstance<HomeContentType>()

    LazyColumn(
        state = scrollState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "offline_banner") {
            OfflineModeBanner()
        }

        item(key = "offline_quick_cards") {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OfflineQuickCard(
                    title = stringResource(Res.string.downloaded_songs),
                    subtitle = "${downloadedSongs.size}",
                    icon = SimpIcons.Download,
                    onClick = onOpenDownloaded,
                    modifier = Modifier.weight(1f),
                )
                if (isDeviceAudioSupported()) {
                    OfflineQuickCard(
                        title = stringResource(Res.string.on_device),
                        subtitle = "${localPlaylists.size} playlists",
                        icon = SimpIcons.Smartphone,
                        onClick = onOpenDeviceAudio,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (contentPlaylists.isNotEmpty()) {
            item(key = "offline_downloaded_playlists_header") {
                Text(
                    text = stringResource(Res.string.downloaded_playlists),
                    style = typo().headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            item(key = "offline_downloaded_playlists_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = contentPlaylists,
                        key = { item ->
                            when (item) {
                                is AlbumEntity -> "dl_album_${item.browseId}"
                                is PlaylistEntity -> "dl_pl_${item.id}"
                                is LocalPlaylistEntity -> "dl_local_${item.id}"
                                is PlaylistsResult -> "dl_yt_${item.browseId}"
                                is PodcastsEntity -> "dl_pod_${item.podcastId}"
                                else -> "dl_other_${item.hashCode()}"
                            }
                        },
                    ) { item ->
                        HomeItemContentPlaylist(
                            onClick = {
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
                            data = item,
                            thumbSize = 148.dp,
                        )
                    }
                }
            }
        }

        if (localHomePlaylists.isNotEmpty()) {
            item(key = "offline_local_playlists_header") {
                Text(
                    text = stringResource(Res.string.local_playlists),
                    style = typo().headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            item(key = "offline_local_playlists_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = localHomePlaylists,
                        key = { item ->
                            if (item is LocalPlaylistEntity) "local_pl_${item.id}" else "local_${item.hashCode()}"
                        },
                    ) { item ->
                        HomeItemContentPlaylist(
                            onClick = {
                                if (item is LocalPlaylistEntity) {
                                    navController.navigate(LocalPlaylistDestination(item.id))
                                }
                            },
                            data = item,
                            thumbSize = 148.dp,
                        )
                    }
                }
            }
        }

        item(key = "offline_downloaded_songs_header") {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.downloaded_songs),
                    style = typo().headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (downloadedSongs.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onPlayDownloadedSongs(downloadedSongs, 0, false) }) {
                            Icon(
                                imageVector = SimpIcons.PlayArrow,
                                contentDescription = stringResource(Res.string.play_all),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        IconButton(onClick = { onPlayDownloadedSongs(downloadedSongs, 0, true) }) {
                            Icon(
                                imageVector = SimpIcons.Shuffle,
                                contentDescription = stringResource(Res.string.shuffle),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }
        }

        if (downloadedSongs.isEmpty()) {
            item(key = "offline_downloaded_empty") {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.no_downloaded_songs_yet),
                        style = typo().bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            itemsIndexed(
                items = downloadedSongs,
                key = { _, song -> "offline_song_${song.videoId}" },
            ) { index, song ->
                SongFullWidthItems(
                    songEntity = song,
                    localSongOverride = song,
                    hasLocalSongOverride = true,
                    isPlaying = false,
                    onClickListener = { _ ->
                        onPlayDownloadedSongs(downloadedSongs, index, false)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "offline_end") {
            EndOfPage()
        }
    }
}

@Composable
private fun OfflineQuickCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = typo().labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = typo().labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
