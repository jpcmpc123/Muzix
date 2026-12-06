package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import coil3.compose.AsyncImage
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.ArrowForwardIos
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.Notifications
import com.maxrave.simpmusic.ui.icon.Person
import com.maxrave.simpmusic.ui.icon.PersonAdd
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.Settings
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.AnalyticsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.AppLogDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.CreditDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.ListenTogetherDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.ListenTogetherSettingsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.MoodDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.NotificationDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.SettingsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.WrappedDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryHistoryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.BrowseDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.MoreAlbumsDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PodcastDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.DiscordLoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LastfmLoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.SpotifyLoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_FAST_MS
import com.maxrave.simpmusic.utils.THUMB_SMALL_PX
import com.maxrave.simpmusic.utils.rememberOptimizedImageRequest
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.app_name
import simpmusic.composeapp.generated.resources.circle_app_icon
import simpmusic.composeapp.generated.resources.desktop_header_back
import simpmusic.composeapp.generated.resources.desktop_header_forward
import simpmusic.composeapp.generated.resources.desktop_header_search_placeholder
import simpmusic.composeapp.generated.resources.desktop_header_sign_in
import simpmusic.composeapp.generated.resources.guest
import simpmusic.composeapp.generated.resources.log_in
import simpmusic.composeapp.generated.resources.notification
import simpmusic.composeapp.generated.resources.settings

internal class DesktopNavHistoryController(
    private val navController: NavController,
) {
    private val forwardStack = mutableStateListOf<Any>()
    private var suppressForwardClear = false

    val canGoForward: Boolean
        get() = forwardStack.isNotEmpty()

    fun onBackStackEntryChanged(entryId: String?) {
        if (suppressForwardClear) {
            suppressForwardClear = false
            return
        }
        forwardStack.clear()
    }

    fun goBack(): Boolean {
        val previous = navController.previousBackStackEntry ?: return false
        val currentDestination = navController.currentBackStackEntry?.toTypedDestinationOrNull()
        suppressForwardClear = true
        val popped = navController.popBackStack()
        if (popped && currentDestination != null) {
            forwardStack.add(currentDestination)
        } else {
            suppressForwardClear = false
        }
        return popped || previous != navController.currentBackStackEntry
    }

    fun goForward(): Boolean {
        if (forwardStack.isEmpty()) return false
        val target = forwardStack.removeAt(forwardStack.lastIndex)
        suppressForwardClear = true
        navController.navigate(target) {
            launchSingleTop = true
        }
        return true
    }
}

@Composable
internal fun rememberDesktopNavHistoryController(navController: NavController): DesktopNavHistoryController {
    val controller = remember(navController) { DesktopNavHistoryController(navController) }
    val currentEntry by navController.currentBackStackEntryAsState()
    var lastEntryId by remember(navController) { mutableStateOf<String?>(null) }
    LaunchedEffect(currentEntry?.id) {
        val currentId = currentEntry?.id
        if (lastEntryId != null && currentId != null && currentId != lastEntryId) {
            controller.onBackStackEntryChanged(currentId)
        }
        lastEntryId = currentId
    }
    return controller
}

@Composable
internal fun DesktopTopBar(
    navController: NavController,
    historyController: DesktopNavHistoryController,
    searchFocusRequester: FocusRequester,
    containerColor: Color,
    isSignedIn: Boolean,
    accountName: String?,
    accountThumbUrl: String?,
    onSubmitSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val canGoBack = currentEntry != null && navController.previousBackStackEntry != null
    val canGoForward = historyController.canGoForward
    val focusManager = LocalFocusManager.current

    var searchQuery by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var accountMenuOpen by remember { mutableStateOf(false) }

    val submitQuery: () -> Unit = {
        val q = searchQuery.trim()
        if (q.isNotEmpty()) {
            onSubmitSearch(q)
            focusManager.clearFocus()
        } else {
            navController.navigate(SearchDestination) {
                launchSingleTop = true
            }
        }
    }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(containerColor)
                .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left: Brand + History (< >)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            navController.navigate(HomeDestination) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.circle_app_icon),
                    contentDescription = stringResource(Res.string.app_name),
                    modifier = Modifier.size(24.dp).clip(CircleShape),
                )
                Text(
                    text = stringResource(Res.string.app_name),
                    style = typo().titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = { historyController.goBack() },
                enabled = canGoBack,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = SimpIcons.ArrowBackIosNew,
                    contentDescription = stringResource(Res.string.desktop_header_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp).alpha(if (canGoBack) 1f else 0.35f),
                )
            }
            IconButton(
                onClick = { historyController.goForward() },
                enabled = canGoForward,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = SimpIcons.ArrowForwardIos,
                    contentDescription = stringResource(Res.string.desktop_header_forward),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp).alpha(if (canGoForward) 1f else 0.35f),
                )
            }
        }

        // Center: Global search pill
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val pillShape = RoundedCornerShape(20.dp)
            val borderColor =
                if (searchFocused) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .height(34.dp)
                        .clip(pillShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, borderColor, pillShape)
                        .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = SimpIcons.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.desktop_header_search_placeholder),
                            style = typo().bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = typo().bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitQuery() }),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { searchFocused = it.isFocused }
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown) {
                                        when (keyEvent.key) {
                                            Key.Escape -> {
                                                focusManager.clearFocus()
                                                true
                                            }
                                            Key.Enter, Key.NumPadEnter -> {
                                                submitQuery()
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                },
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(22.dp),
                    ) {
                        Icon(
                            imageVector = SimpIcons.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        // Right: Settings + Account CTA / Menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = {
                    navController.navigate(SettingsDestination) {
                        launchSingleTop = true
                    }
                },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = SimpIcons.Settings,
                    contentDescription = stringResource(Res.string.settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (!isSignedIn) {
                FilledTonalButton(
                    onClick = {
                        navController.navigate(LoginDestination) {
                            launchSingleTop = true
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp),
                ) {
                    Icon(
                        imageVector = SimpIcons.Person,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.desktop_header_sign_in),
                        style = typo().labelMedium,
                        maxLines = 1,
                    )
                }
            } else {
                val displayName = accountName?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.guest)
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier =
                            Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { accountMenuOpen = true }
                                .padding(start = 4.dp, end = 10.dp),
                    ) {
                        DesktopHeaderAvatar(
                            thumbnailUrl = accountThumbUrl,
                            contentDescription = displayName,
                        )
                        Text(
                            text = displayName,
                            style = typo().labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = accountMenuOpen,
                        onDismissRequest = { accountMenuOpen = false },
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = displayName,
                                style = typo().titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.notification), style = typo().bodyMedium) },
                            leadingIcon = { Icon(SimpIcons.Notifications, contentDescription = null) },
                            onClick = {
                                accountMenuOpen = false
                                navController.navigate(NotificationDestination) { launchSingleTop = true }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.settings), style = typo().bodyMedium) },
                            leadingIcon = { Icon(SimpIcons.Settings, contentDescription = null) },
                            onClick = {
                                accountMenuOpen = false
                                navController.navigate(SettingsDestination) { launchSingleTop = true }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.log_in), style = typo().bodyMedium) },
                            leadingIcon = { Icon(SimpIcons.PersonAdd, contentDescription = null) },
                            onClick = {
                                accountMenuOpen = false
                                navController.navigate(LoginDestination) { launchSingleTop = true }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopHeaderAvatar(
    thumbnailUrl: String?,
    contentDescription: String?,
) {
    val modifier = Modifier.size(26.dp).clip(CircleShape)
    if (!thumbnailUrl.isNullOrBlank()) {
        val request =
            rememberOptimizedImageRequest(
                rawUrl = thumbnailUrl,
                targetPx = THUMB_SMALL_PX,
                crossfadeMs = IMAGE_CROSSFADE_FAST_MS,
            )
        AsyncImage(
            model = request,
            placeholder = rememberHolderPainter(),
            error = rememberHolderPainter(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SimpIcons.Person,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun NavBackStackEntry.toTypedDestinationOrNull(): Any? =
    runCatching {
        when {
            destination.hasRoute<HomeDestination>() -> HomeDestination
            destination.hasRoute<SearchDestination>() -> SearchDestination
            destination.hasRoute<LibraryDestination>() -> LibraryDestination
            destination.hasRoute<MixForYouDestination>() -> MixForYouDestination
            destination.hasRoute<AnalyticsDestination>() -> AnalyticsDestination
            destination.hasRoute<WrappedDestination>() -> WrappedDestination
            destination.hasRoute<NotificationDestination>() -> NotificationDestination
            destination.hasRoute<SettingsDestination>() -> SettingsDestination
            destination.hasRoute<CreditDestination>() -> CreditDestination
            destination.hasRoute<AppLogDestination>() -> AppLogDestination
            destination.hasRoute<ListenTogetherDestination>() -> ListenTogetherDestination
            destination.hasRoute<ListenTogetherSettingsDestination>() -> ListenTogetherSettingsDestination
            destination.hasRoute<LoginDestination>() -> LoginDestination
            destination.hasRoute<SpotifyLoginDestination>() -> SpotifyLoginDestination
            destination.hasRoute<DiscordLoginDestination>() -> DiscordLoginDestination
            destination.hasRoute<LastfmLoginDestination>() -> LastfmLoginDestination
            destination.hasRoute<LibraryHistoryDestination>() -> LibraryHistoryDestination
            destination.hasRoute<LibraryDynamicPlaylistDestination>() -> toRoute<LibraryDynamicPlaylistDestination>()
            destination.hasRoute<MoodDestination>() -> toRoute<MoodDestination>()
            destination.hasRoute<MoreAlbumsDestination>() -> toRoute<MoreAlbumsDestination>()
            destination.hasRoute<BrowseDestination>() -> toRoute<BrowseDestination>()
            destination.hasRoute<AlbumDestination>() -> toRoute<AlbumDestination>()
            destination.hasRoute<ArtistDestination>() -> toRoute<ArtistDestination>()
            destination.hasRoute<PlaylistDestination>() -> toRoute<PlaylistDestination>()
            destination.hasRoute<LocalPlaylistDestination>() -> toRoute<LocalPlaylistDestination>()
            destination.hasRoute<PodcastDestination>() -> toRoute<PodcastDestination>()
            else -> null
        }
    }.getOrNull()
