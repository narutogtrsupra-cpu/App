package com.auria.music.ui.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.auria.music.R
import com.auria.music.ui.components.MiniPlayerSlot
import com.auria.music.ui.screens.explore.ExploreScreen
import com.auria.music.ui.screens.explore.GenreScreen
import com.auria.music.ui.screens.gallery.ComponentGalleryRoute
import com.auria.music.ui.screens.home.HomeScreen
import com.auria.music.ui.screens.placeholder.ComingSoonScreen
import com.auria.music.ui.screens.search.SearchScreen
import kotlinx.coroutines.launch

/**
 * The app shell after onboarding: five tabs with a persistent bottom area
 * (mini-player slot above the navigation bar).
 *
 * Tab state is saved and restored when switching tabs. Pressing Back on any tab
 * returns to Home first, then leaves the app.
 */
@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val uriHandler = LocalUriHandler.current
    val playbackSoon = stringResource(R.string.msg_playback_soon)
    val artistSoon = stringResource(R.string.msg_artist_soon)
    val detailsSoon = stringResource(R.string.msg_details_soon)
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Screens handle the status bar themselves; the bottom bar handles the navigation bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                MiniPlayerSlot()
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
                    onTrackClick = { showMessage(playbackSoon) },
                    onArtistClick = { showMessage(artistSoon) },
                )
            }
            composable(MainDestination.Search.route) {
                SearchScreen(
                    onTrackClick = { showMessage(playbackSoon) },
                    onArtistClick = { showMessage(artistSoon) },
                    onAlbumClick = { showMessage(detailsSoon) },
                    onPlaylistClick = { showMessage(detailsSoon) },
                    onOpenUrl = ::openUrl,
                )
            }
            composable(MainDestination.Explore.route) {
                ExploreScreen(
                    onGenreClick = { genre -> navController.navigate(MainRoutes.genre(genre.tag)) },
                    onTrackClick = { showMessage(playbackSoon) },
                    onOpenUrl = ::openUrl,
                )
            }
            composable(
                route = MainRoutes.Genre,
                arguments = listOf(navArgument(MainRoutes.GenreArg) { type = NavType.StringType }),
            ) {
                GenreScreen(
                    onBack = { navController.popBackStack() },
                    onTrackClick = { showMessage(playbackSoon) },
                    onOpenUrl = ::openUrl,
                )
            }
            composable(MainDestination.Library.route) {
                ComingSoonScreen(
                    icon = MainDestination.Library.selectedIcon,
                    title = stringResource(R.string.soon_library_title),
                    message = stringResource(R.string.soon_library_message),
                )
            }
            composable(MainDestination.Settings.route) {
                // Temporary: the Settings screen is built in Phase 13. Until then this tab
                // hosts the component gallery, which already has working theme controls.
                ComponentGalleryRoute()
            }
        }
    }
}

@Composable
private fun AuriaBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        MainDestination.entries.forEach { destination ->
            val currentRoute = currentDestination?.route
            // The genre page belongs to the Explore tab, so Explore stays highlighted there.
            val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true ||
                (destination == MainDestination.Explore && currentRoute == MainRoutes.Genre)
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
                        // On a sub-screen of this tab (a genre page): go back to the tab's root.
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
