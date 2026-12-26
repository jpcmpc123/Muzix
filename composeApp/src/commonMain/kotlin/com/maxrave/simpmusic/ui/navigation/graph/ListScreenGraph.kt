package com.maxrave.simpmusic.ui.navigation.graph

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import com.maxrave.simpmusic.expect.ui.RootBackdropSurface
import com.maxrave.simpmusic.ui.theme.ForceDarkContent

private val CollectionSlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val COLLECTION_ENTER_SLIDE_MS = 380
private const val COLLECTION_ENTER_FADE_MS = 340
private const val COLLECTION_EXIT_SLIDE_MS = 340
private const val COLLECTION_EXIT_FADE_MS = 260

@ExperimentalMaterial3Api
@ExperimentalFoundationApi
fun NavGraphBuilder.listScreenGraph(
    innerPadding: PaddingValues,
    navController: NavController,
) {
    composable<AlbumDestination>(
        enterTransition = {
            fadeIn(animationSpec = tween(COLLECTION_ENTER_FADE_MS, easing = FastOutSlowInEasing)) +
                slideInHorizontally(animationSpec = tween(COLLECTION_ENTER_SLIDE_MS, easing = CollectionSlideEasing)) { -it }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(COLLECTION_EXIT_FADE_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(animationSpec = tween(COLLECTION_EXIT_SLIDE_MS, easing = CollectionSlideEasing)) { it }
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                slideInHorizontally(animationSpec = tween(360, easing = CollectionSlideEasing)) { -it }
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(COLLECTION_EXIT_FADE_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(animationSpec = tween(COLLECTION_EXIT_SLIDE_MS, easing = CollectionSlideEasing)) { it }
        },
    ) { entry ->
        val data = entry.toRoute<AlbumDestination>()
        RootBackdropSurface {
            ForceDarkContent {
                AlbumScreen(
                    browseId = data.browseId,
                    navController = navController,
                )
            }
        }
    }
    composable<ArtistDestination> { entry ->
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
        enterTransition = {
            fadeIn(animationSpec = tween(COLLECTION_ENTER_FADE_MS, easing = FastOutSlowInEasing)) +
                slideInHorizontally(animationSpec = tween(COLLECTION_ENTER_SLIDE_MS, easing = CollectionSlideEasing)) { -it }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(COLLECTION_EXIT_FADE_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(animationSpec = tween(COLLECTION_EXIT_SLIDE_MS, easing = CollectionSlideEasing)) { it }
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                slideInHorizontally(animationSpec = tween(360, easing = CollectionSlideEasing)) { -it }
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(COLLECTION_EXIT_FADE_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(animationSpec = tween(COLLECTION_EXIT_SLIDE_MS, easing = CollectionSlideEasing)) { it }
        },
    ) { entry ->
        val data = entry.toRoute<LocalPlaylistDestination>()
        RootBackdropSurface {
            ForceDarkContent {
                LocalPlaylistScreen(
                    id = data.id,
                    navController = navController,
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
        enterTransition = {
            fadeIn(animationSpec = tween(COLLECTION_ENTER_FADE_MS, easing = FastOutSlowInEasing)) +
                slideInHorizontally(animationSpec = tween(COLLECTION_ENTER_SLIDE_MS, easing = CollectionSlideEasing)) { -it }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(COLLECTION_EXIT_FADE_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(animationSpec = tween(COLLECTION_EXIT_SLIDE_MS, easing = CollectionSlideEasing)) { it }
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                slideInHorizontally(animationSpec = tween(360, easing = CollectionSlideEasing)) { -it }
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(COLLECTION_EXIT_FADE_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(animationSpec = tween(COLLECTION_EXIT_SLIDE_MS, easing = CollectionSlideEasing)) { it }
        },
    ) { entry ->
        val data = entry.toRoute<PlaylistDestination>()
        RootBackdropSurface {
            ForceDarkContent {
                PlaylistScreen(
                    playlistId = data.playlistId,
                    isYourYouTubePlaylist = data.isYourYouTubePlaylist,
                    navController = navController,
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