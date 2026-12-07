package com.auria.music.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.activity.result.IntentSenderRequest
import com.auria.music.BuildConfig
import com.auria.music.R
import com.auria.music.ui.screens.settings.SettingsScreen
import com.auria.music.domain.model.Track
import com.auria.music.domain.model.YouTubeVideo
import com.auria.music.ui.library.LibraryScreen
import com.auria.music.ui.library.LocalOnTrackMore
import com.auria.music.ui.library.LocalShowMessage
import com.auria.music.ui.library.PlaylistScreen
import com.auria.music.ui.library.TrackActionsSheet
import com.auria.music.ui.library.TrackActionsViewModel
import com.auria.music.ui.library.text
import com.auria.music.ui.account.AccountSheet
import com.auria.music.ui.account.AuthViewModel
import com.auria.music.ui.account.messageRes
import com.auria.music.ui.common.findActivity
import com.auria.music.ui.youtube.YouTubePlayerDialog
import com.auria.music.domain.model.PlaybackError
import com.auria.music.ui.player.FullPlayerScreen
import com.auria.music.ui.player.MiniPlayerSlot
import com.auria.music.ui.player.PlayerViewModel
import com.auria.music.ui.screens.explore.ExploreScreen
import com.auria.music.ui.screens.explore.GenreScreen
import com.auria.music.ui.screens.gallery.ComponentGalleryRoute
import com.auria.music.ui.screens.home.HomeScreen
import com.auria.music.ui.screens.search.SearchScreen
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The app shell after onboarding: five tabs with a persistent bottom area
 * (mini-player above the navigation bar) and the full-screen player, which slides
 * over everything when the mini-player is tapped.
 *
 * Tab state is saved and restored when switching tabs. Back closes the full player first;
 * then on any tab it returns to Home, then leaves the app.
 */
/** Detail screens (genre, playlist) slide in a little from the right while fading; back reverses it. */
private val detailEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideInHorizontally(tween(durationMillis = 300)) { it / 6 } + fadeIn(tween(durationMillis = 300))
}
private val detailPopExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutHorizontally(tween(durationMillis = 250)) { it / 6 } + fadeOut(tween(durationMillis = 200))
}

@Composable
fun MainScreen(
    playerViewModel: PlayerViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    trackActionsViewModel: TrackActionsViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var playerExpanded by rememberSaveable { mutableStateOf(false) }
    var showAccountSheet by rememberSaveable { mutableStateOf(false) }
    // The YouTube video being shown in the embedded player (id and title survive rotation).
    var youTubeId by rememberSaveable { mutableStateOf<String?>(null) }
    var youTubeTitle by rememberSaveable { mutableStateOf("") }
    var youTubeChannel by rememberSaveable { mutableStateOf<String?>(null) }
    var youTubeThumb by rememberSaveable { mutableStateOf<String?>(null) }
    // The song whose actions sheet (like, add to playlist) is open.
    var actionTrack by remember { mutableStateOf<Track?>(null) }

    val uriHandler = LocalUriHandler.current
    val noPage = stringResource(R.string.msg_no_page)
    val openFailed = stringResource(R.string.msg_open_failed)

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }
    // Opens a provider page in the browser; a device with no browser must not crash the app.
    fun openUrl(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (e: Exception) {
            showMessage(openFailed)
        }
    }

    // Artist, album and playlist pages are the provider's own pages (Jamendo), opened in the browser.
    fun openProviderPage(webUrl: String?) {
        if (webUrl.isNullOrBlank()) showMessage(noPage) else openUrl(webUrl)
    }

    // Google account: notices, and the consent screen Google asks us to show for YouTube access.
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        authViewModel.onConsentResult(it.resultCode, it.data)
    }
    val authMessages = authViewModel.messages
    val consentRequests = authViewModel.consentRequests
    val resources = LocalContext.current.resources
    LaunchedEffect(authViewModel) {
        authMessages.collect { showMessage(resources.getString(it.messageRes())) }
    }
    LaunchedEffect(trackActionsViewModel) {
        trackActionsViewModel.messages.collect { showMessage(it.text(resources)) }
    }
    LaunchedEffect(authViewModel) {
        consentRequests.collect { consentLauncher.launch(IntentSenderRequest.Builder(it).build()) }
    }

    fun playYouTube(video: YouTubeVideo) {
        playerViewModel.pause() // YouTube plays in its own player; stop Auria's audio first
        youTubeTitle = video.title
        youTubeChannel = video.channelTitle
        youTubeThumb = video.thumbnailUrl
        youTubeId = video.id
    }

    BackHandler(enabled = playerExpanded) { playerExpanded = false }

    // Playback failures (offline, unsupported format) are reported, never fatal.
    val playbackNetworkError = stringResource(R.string.error_playback_network)
    val playbackFormatError = stringResource(R.string.error_playback_format)
    val playbackUnknownError = stringResource(R.string.error_playback_unknown)
    LaunchedEffect(playerViewModel) {
        playerViewModel.errors.collect { error ->
            showMessage(
                when (error) {
                    PlaybackError.Network -> playbackNetworkError
                    PlaybackError.UnsupportedFormat -> playbackFormatError
                    PlaybackError.Unknown -> playbackUnknownError
                },
            )
        }
    }

    // Android 13+: ask once, the first time music starts, for permission to show the playback
    // notification. Playback itself works either way. Only "is anything loaded" is observed,
    // so the shell does not recompose on every play/pause.
    val context = LocalContext.current
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val hasTrack by remember(playerViewModel) {
        playerViewModel.state.map { it.currentTrack != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    LaunchedEffect(hasTrack) {
        if (hasTrack &&
            !askedNotificationPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            askedNotificationPermission = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    CompositionLocalProvider(
        LocalShowMessage provides ::showMessage,
        LocalOnTrackMore provides { track -> actionTrack = track },
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            // Screens handle the status bar themselves; the bottom bar handles the navigation bar.
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column {
                    MiniPlayerSlot(
                        viewModel = playerViewModel,
                        onExpand = { playerExpanded = true },
                    )
                    AuriaBottomBar(navController)
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = MainDestination.Home.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn(tween(durationMillis = 220, delayMillis = 60)) },
                exitTransition = { fadeOut(tween(durationMillis = 90)) },
                popEnterTransition = { fadeIn(tween(durationMillis = 220, delayMillis = 60)) },
                popExitTransition = { fadeOut(tween(durationMillis = 90)) },
            ) {
                composable(MainDestination.Home.route) {
                    HomeScreen(
                        onPlayTracks = playerViewModel::playTracks,
                        onArtistClick = { openProviderPage(it.webUrl) },
                        profile = authState.profile,
                        onAccountClick = { showAccountSheet = true },
                    )
                }
                composable(MainDestination.Search.route) {
                    SearchScreen(
                        onPlayTracks = playerViewModel::playTracks,
                        onArtistClick = { openProviderPage(it.webUrl) },
                        onAlbumClick = { openProviderPage(it.webUrl) },
                        onPlaylistClick = { openProviderPage(it.webUrl) },
                        onOpenUrl = ::openUrl,
                        onPlayYouTube = ::playYouTube,
                    )
                }
                composable(MainDestination.Explore.route) {
                    ExploreScreen(
                        onGenreClick = { genre -> navController.navigate(MainRoutes.genre(genre.tag)) },
                        onPlayTracks = playerViewModel::playTracks,
                        onOpenUrl = ::openUrl,
                    )
                }
                composable(
                    route = MainRoutes.Genre,
                    arguments = listOf(navArgument(MainRoutes.GenreArg) { type = NavType.StringType }),
                    enterTransition = detailEnter,
                    popExitTransition = detailPopExit,
                ) {
                    GenreScreen(
                        onBack = { navController.popBackStack() },
                        onPlayTracks = playerViewModel::playTracks,
                        onOpenUrl = ::openUrl,
                    )
                }
                composable(MainDestination.Library.route) {
                    LibraryScreen(
                        onPlayTracks = playerViewModel::playTracks,
                        onPlaylistClick = { id -> navController.navigate(MainRoutes.playlist(id)) },
                    )
                }
                composable(
                    route = MainRoutes.Playlist,
                    arguments = listOf(navArgument(MainRoutes.PlaylistArg) { type = NavType.LongType }),
                    enterTransition = detailEnter,
                    popExitTransition = detailPopExit,
                ) {
                    PlaylistScreen(
                        onBack = { navController.popBackStack() },
                        onPlayTracks = playerViewModel::playTracks,
                        onOpenUrl = ::openUrl,
                    )
                }
                composable(MainDestination.Settings.route) {
                    SettingsScreen(
                        profile = authState.profile,
                        onOpenAccount = { showAccountSheet = true },
                        onOpenUrl = ::openUrl,
                        onOpenGallery = if (BuildConfig.DEBUG) {
                            { navController.navigate(MainRoutes.Gallery) }
                        } else {
                            null
                        },
                    )
                }
                if (BuildConfig.DEBUG) {
                    composable(MainRoutes.Gallery) { ComponentGalleryRoute() }
                }
            }
        }

        // Full-screen player: slides up over the whole app, including the bottom bar.
        AnimatedVisibility(
            visible = playerExpanded,
            enter = slideInVertically(tween(durationMillis = 320, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(durationMillis = 200)),
            exit = slideOutVertically(tween(durationMillis = 260, easing = FastOutSlowInEasing)) { it } +
                fadeOut(tween(durationMillis = 200)),
        ) {
            FullPlayerScreen(
                viewModel = playerViewModel,
                onCollapse = { playerExpanded = false },
                onOpenUrl = ::openUrl,
            )
        }

        if (showAccountSheet) {
            AccountSheet(
                state = authState,
                onDismiss = { showAccountSheet = false },
                onSignIn = {
                    if (activity != null) scope.launch { authViewModel.signIn(activity) }
                },
                onSignOut = authViewModel::signOut,
                onConnectYouTube = authViewModel::connectYouTube,
                onDisconnectYouTube = authViewModel::disconnectYouTube,
                diagnostics = remember { authViewModel.diagnostics() },
            )
        }

        youTubeId?.let { id ->
            YouTubePlayerDialog(
                videoId = id,
                title = youTubeTitle,
                channelTitle = youTubeChannel,
                thumbnailUrl = youTubeThumb,
                onDismiss = { youTubeId = null },
                onOpenUrl = ::openUrl,
            )
        }

        actionTrack?.let { track ->
            TrackActionsSheet(
                track = track,
                viewModel = trackActionsViewModel,
                onDismiss = { actionTrack = null },
                onOpenUrl = ::openUrl,
            )
        }
    }
    }
}

@Composable
private fun AuriaBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route

    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        MainDestination.entries.forEach { destination ->
            // The genre page belongs to the Explore tab, so Explore stays highlighted there.
            val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true ||
                (destination == MainDestination.Explore && currentRoute == MainRoutes.Genre) ||
                (destination == MainDestination.Library && currentRoute == MainRoutes.Playlist) ||
                (destination == MainDestination.Settings && currentRoute == MainRoutes.Gallery)
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.12f else 1f,
                label = "navIconScale",
            )
            NavigationBarItem(
                selected = selected,
                onClick = {
                    when {
                        // Already on this tab's root screen: nothing to do.
                        currentRoute == destination.route -> Unit
                        // On a sub-screen of this tab (a genre or playlist page): go back to the tab's root.
                        selected -> navController.popBackStack(destination.route, inclusive = false)
                        else -> navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.icon,
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                    )
                },
                label = { Text(stringResource(destination.label)) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
