package com.auria.music.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.auria.music.ui.AppViewModel
import com.auria.music.ui.screens.gallery.ComponentGalleryRoute
import com.auria.music.ui.screens.onboarding.OnboardingScreen
import com.auria.music.ui.screens.splash.SplashScreen

/**
 * Root navigation: Splash -> (Onboarding on first launch) -> Main.
 * Splash and Onboarding are removed from the back stack once left, so Back never returns to them.
 */
@Composable
fun AuriaNavHost(
    appViewModel: AppViewModel,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val prefs by appViewModel.preferences.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.Splash,
        modifier = modifier,
        enterTransition = { fadeIn(tween(350)) },
        exitTransition = { fadeOut(tween(250)) },
        popEnterTransition = { fadeIn(tween(350)) },
        popExitTransition = { fadeOut(tween(250)) },
    ) {
        composable(Routes.Splash) {
            SplashScreen(
                isReady = prefs != null,
                onFinished = {
                    val destination =
                        if (prefs?.onboardingCompleted == true) Routes.Main else Routes.Onboarding
                    navController.navigate(destination) {
                        popUpTo(Routes.Splash) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Routes.Onboarding) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(Routes.Main) {
                        popUpTo(Routes.Onboarding) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Routes.Main) {
            // Temporary: Phase 5 replaces this with the bottom-navigation shell and Home screen.
            ComponentGalleryRoute()
        }
    }
}
