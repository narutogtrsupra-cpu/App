package com.auria.music.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.auria.music.R

/** Routes inside the main shell that are not bottom-navigation tabs. */
object MainRoutes {
    const val GenreArg = "tag"
    const val Genre = "genre/{$GenreArg}"
    fun genre(tag: String) = "genre/$tag"
}

/** The five bottom-navigation tabs, in display order. */
enum class MainDestination(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    Home("home", R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    Search("search", R.string.nav_search, Icons.Outlined.Search, Icons.Filled.Search),
    Explore("explore", R.string.nav_explore, Icons.Outlined.Explore, Icons.Filled.Explore),
    Library("library", R.string.nav_library, Icons.Outlined.LibraryMusic, Icons.Filled.LibraryMusic),
    Settings("settings", R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings),
}
