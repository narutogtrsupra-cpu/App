package com.auria.music.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.auria.music.R
import com.auria.music.ui.components.AuriaLogo
import com.auria.music.ui.theme.Spacing
import kotlinx.coroutines.delay

/**
 * Animated splash: the logo draws itself, then the name and tagline fade in.
 * It always uses a black background and white text so it continues seamlessly from the
 * system splash screen, whatever theme the user picked.
 *
 * [onFinished] is called once, after the animation has played AND [isReady] is true
 * (settings loaded), so the next destination can be chosen correctly.
 */
@Composable
fun SplashScreen(
    isReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    var animationDone by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        logoProgress.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        textAlpha.animateTo(1f, tween(durationMillis = 450))
        delay(350)
        animationDone = true
    }

    LaunchedEffect(animationDone, isReady) {
        if (animationDone && isReady && !finished) {
            finished = true
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AuriaLogo(logoSize = 128.dp, progress = { logoProgress.value })
            Spacer(Modifier.height(Spacing.xl))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value },
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.splash_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value },
            )
        }
    }
}
