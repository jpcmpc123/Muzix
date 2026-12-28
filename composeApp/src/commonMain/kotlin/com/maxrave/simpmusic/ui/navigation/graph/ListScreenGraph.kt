package com.maxrave.simpmusic.ui.navigation.graph

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.BrowseDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.MoreAlbumsDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PodcastDestination
import com.maxrave.simpmusic.ui.screen.library.LocalPlaylistScreen
import com.maxrave.simpmusic.ui.screen.other.AlbumScreen
import com.maxrave.simpmusic.ui.screen.other.ArtistScreen
import com.maxrave.simpmusic.ui.screen.other.BrowseScreen
import com.maxrave.simpmusic.ui.screen.other.MoreAlbumsScreen
import com.maxrave.simpmusic.ui.screen.other.PlaylistScreen
import com.maxrave.simpmusic.ui.screen.other.PodcastScreen
import androidx.compose.runtime.getValue
import com.maxrave.simpmusic.expect.ui.RootBackdropSurface
import com.maxrave.simpmusic.ui.component.rememberIsNavEnterSettled
import com.maxrave.simpmusic.ui.theme.ForceDarkContent

@ExperimentalMaterial3Api
@ExperimentalFoundationApi
fun NavGraphBuilder.listScreenGraph(
    innerPadding: PaddingValues,
    navController: NavController,
    suppressTransitions: () -> Boolean = { false },
) {
    composable<AlbumDestination>(
        enterTransition = { if (suppressTransitions()) EnterTransition.None else collectionEnterTransition() },
        exitTransition = { if (suppressTransitions()) ExitTransition.None else collectionFadeOutTransition() },
        popEnterTransition = { if (suppressTransitions()) EnterTransition.None else collectionEnterTransition() },
        popExitTransition = { if (suppressTransitions()) ExitTransition.None else collectionFadeOutTransition() },
    ) { entry ->
        val data = entry.toRoute<AlbumDestination>()
        val isNavEnterSettled by rememberIsNavEnterSettled(transition)
        RootBackdropSurface {
            ForceDarkContent {
                AlbumScreen(
                    browseId = data.browseId,
                    navController = navController,
                    isNavEnterSettled = isNavEnterSettled,
                )
            }
        }
    }
    composable<ArtistDestination>(
        enterTransition = { if (suppressTransitions()) EnterTransition.None else collectionEnterTransition() },
        exitTransition = { if (suppressTransitions()) ExitTransition.None else collectionFadeOutTransition() },
        popEnterTransition = { if (suppressTransitions()) EnterTransition.None else collectionEnterTransition() },
        popExitTransition = { if (suppressTransitions()) ExitTransition.None else collectionFadeOutTransition() },
    ) { entry ->
        val data = entry.toRoute<ArtistDestination>()
        RootBackdropSurface {
            ForceDarkContent {
                ArtistScreen(
                    channelId = data.channelId,
                    navController = navController,
                )
            }
        }
    }
    composable<LocalPlaylistDestination>(
        enterTransition = { if (suppressTransitions()) EnterTransition.None else collectionEnterTransition() },
        exitTransition = { if (suppressTransitions()) ExitTransition.None else collectionFadeOutTransition() },
        popEnterTransition = { if (suppressTransitions()) EnterTransition.None else collectionEnterTransition() },
        popExitTransition = { if (suppressTransitions()) ExitTransition.None else collectionFadeOutTransition() },
    ) { entry ->
        val data = entry.toRoute<LocalPlaylistDestination>()
        val isNavEnterSettled by rememberIsNavEnterSettled(transition)
        RootBackdropSurface {
            ForceDarkContent {
                LocalPlaylistScreen(
                    id = data.id,
                    navController = navController,
                    isNavEnterSettled = isNavEnterSettled,
                )
            }
        }
    }
    composable<MoreAlbumsDestination> { entry ->
        val data = entry.toRoute<MoreAlbumsDestination>()
        RootBackdropSurface {
            MoreAlbumsScreen(
                innerPadding = innerPadding,
                navController = navController,
                type = data.type,
                id = data.id,
            )
        }
    }
    composable<BrowseDestination> { entry ->
        val data = entry.toRoute<BrowseDestination>()
        RootBackdropSurface {
            BrowseScreen(
                innerPadding = innerPadding,
                navController = navController,
                browseId = data.browseId,
                params = data.params,
                title = data.title,
            )
        }
    }
    composable<PlaylistDestination>(
        enterTransition = { if (suppressTransitions()) EnterTransition.None else collectionEnterTransition() },
        exitTransition = { if (suppressTransitions()) ExitTransition.None else collectionFadeOutTransition() },
        popEnterTransition = { if (suppressTransitions()) EnterTransition.None else collectionEnterTransition() },
        popExitTransition = { if (suppressTransitions()) ExitTransition.None else collectionFadeOutTransition() },
    ) { entry ->
        val data = entry.toRoute<PlaylistDestination>()
        val isNavEnterSettled by rememberIsNavEnterSettled(transition)
        RootBackdropSurface {
            ForceDarkContent {
                PlaylistScreen(
                    playlistId = data.playlistId,
                    isYourYouTubePlaylist = data.isYourYouTubePlaylist,
                    navController = navController,
                    isNavEnterSettled = isNavEnterSettled,
                )
            }
        }
    }
    composable<PodcastDestination> { entry ->
        val data = entry.toRoute<PodcastDestination>()
        RootBackdropSurface {
            ForceDarkContent {
                PodcastScreen(
                    podcastId = data.podcastId,
                    navController = navController,
                )
            }
        }
    }
}