package com.maxrave.simpmusic.ui.navigation.graph

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.maxrave.simpmusic.ui.navigation.destination.home.AnalyticsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.WrappedDestination
import com.maxrave.simpmusic.ui.theme.ForceDarkContent
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.player.FullscreenDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.screen.home.HomeScreen
import com.maxrave.simpmusic.ui.screen.home.analytics.AnalyticsScreen
import com.maxrave.simpmusic.ui.screen.home.wrapped.WrappedScreen
import com.maxrave.simpmusic.ui.screen.library.LibraryScreen
import com.maxrave.simpmusic.ui.screen.library.MixForYouScreen
import com.maxrave.simpmusic.ui.screen.other.SearchScreen
import com.maxrave.simpmusic.ui.screen.player.FullscreenPlayer

private const val COLLECTION_FADE_OUT_MS = 140
private const val COLLECTION_ENTER_DELAY_MS = 30
private const val COLLECTION_ENTER_MS = 130
private const val COLLECTION_FADE_IN_DELAY_MS = 40
private const val COLLECTION_FADE_IN_MS = 200

internal fun NavDestination.isCollectionDestination(): Boolean =
    hasRoute<AlbumDestination>() ||
        hasRoute<ArtistDestination>() ||
        hasRoute<PlaylistDestination>() ||
        hasRoute<LocalPlaylistDestination>() ||
        hasRoute<LibraryDynamicPlaylistDestination>()

internal fun collectionEnterTransition(): EnterTransition =
    fadeIn(
        animationSpec =
            tween(
                durationMillis = COLLECTION_ENTER_MS,
                delayMillis = COLLECTION_ENTER_DELAY_MS,
                easing = LinearOutSlowInEasing,
            ),
    )

internal fun collectionFadeInTransition(): EnterTransition =
    fadeIn(
        animationSpec =
            tween(
                durationMillis = COLLECTION_FADE_IN_MS,
                delayMillis = COLLECTION_FADE_IN_DELAY_MS,
                easing = LinearOutSlowInEasing,
            ),
    )

internal fun collectionFadeOutTransition(): ExitTransition =
    fadeOut(
        animationSpec =
            tween(
                durationMillis = COLLECTION_FADE_OUT_MS,
                easing = FastOutLinearInEasing,
            ),
    )

@Composable
@ExperimentalMaterial3Api
@ExperimentalFoundationApi
fun AppNavigationGraph(
    innerPadding: PaddingValues,
    navController: NavHostController,
    startDestination: Any = HomeDestination,
    suppressTransitions: () -> Boolean = { false },
    hideNavBar: () -> Unit = { },
    showNavBar: (shouldShowNowPlayingSheet: Boolean) -> Unit = { },
    showNowPlayingSheet: () -> Unit = {},
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    val currentSuppressTransitions by rememberUpdatedState(suppressTransitions)
    val shouldSuppressTransitions: () -> Boolean = { currentSuppressTransitions() }

    NavHost(
        navController,
        startDestination = startDestination,
        enterTransition = {
            if (shouldSuppressTransitions()) {
                EnterTransition.None
            } else {
                fadeIn() + slideInHorizontally { -it }
            }
        },
        exitTransition = {
            if (shouldSuppressTransitions()) {
                ExitTransition.None
            } else if (targetState.destination.isCollectionDestination()) {
                collectionFadeOutTransition()
            } else {
                fadeOut() + slideOutHorizontally { it }
            }
        },
        popEnterTransition = {
            if (shouldSuppressTransitions()) {
                EnterTransition.None
            } else if (initialState.destination.isCollectionDestination()) {
                collectionFadeInTransition()
            } else {
                fadeIn() + slideInHorizontally { -it }
            }
        },
        popExitTransition = {
            if (shouldSuppressTransitions()) {
                ExitTransition.None
            } else {
                fadeOut() + slideOutHorizontally { it }
            }
        },
    ) {
        // Bottom bar destinations
        composable<HomeDestination> {
            HomeScreen(
                onScrolling = onScrolling,
                navController = navController,
            )
        }
        composable<SearchDestination> {
            SearchScreen(
                navController = navController,
                showNowPlayingSheet = showNowPlayingSheet,
            )
        }
        composable<LibraryDestination> {
            LibraryScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while signed in to YouTube
        composable<MixForYouDestination> {
            com.maxrave.simpmusic.expect.ui.RootBackdropSurface {
                MixForYouScreen(
                    innerPadding = innerPadding,
                    navController = navController,
                    onScrolling = onScrolling,
                )
            }
        }
        // Only reachable as a tab while local tracking is enabled.
        // ForceDarkContent for the same reason as album/playlist/artist: the page background comes
        // from the artwork via toImmersiveBackground(), which always lands dark, so the light
        // theme's dark-on-light text and icons would be unreadable on it.
        composable<AnalyticsDestination> {
            com.maxrave.simpmusic.expect.ui.RootBackdropSurface {
                ForceDarkContent {
                    AnalyticsScreen(
                        navController = navController,
                        innerPadding = innerPadding,
                    )
                }
            }
        }
        // Reached only from the Analytics screen's entry banner, so it inherits that screen's
        // gate on local tracking. ForceDarkContent for a different reason than Analytics: the reel
        // is drawn on its own near-black ground whatever the user's theme is, because it is an
        // event and because every card is also a share image that has to survive leaving the app.
        composable<WrappedDestination> {
            com.maxrave.simpmusic.expect.ui.RootBackdropSurface {
                ForceDarkContent {
                    WrappedScreen(
                        navController = navController,
                        hideNavBar = hideNavBar,
                        // Deliberately not the fullscreen player's `showNavBar(true)` + open sheet:
                        // leaving the reel goes back to Analytics, and raising the Now Playing sheet
                        // over it would be a screen the user never asked for.
                        showNavBar = { showNavBar(false) },
                    )
                }
            }
        }
        composable<FullscreenDestination> {
            ForceDarkContent {
                FullscreenPlayer(
                    navController,
                    hideNavBar = hideNavBar,
                    showNavBar = {
                        showNavBar.invoke(true)
                        showNowPlayingSheet.invoke()
                    },
                )
            }
        }
        // Home screen graph
        homeScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // Library screen graph
        libraryScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
            suppressTransitions = shouldSuppressTransitions,
        )
        // List screen graph
        listScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
            suppressTransitions = shouldSuppressTransitions,
        )
        // Login screen graph
        loginScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
            hideBottomBar = hideNavBar,
            showBottomBar = {
                showNavBar(false)
            },
        )
    }
}