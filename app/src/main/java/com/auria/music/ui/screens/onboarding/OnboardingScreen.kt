package com.auria.music.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.R
import com.auria.music.domain.model.AccountMode
import com.auria.music.domain.model.SignInResult
import com.auria.music.domain.model.UserPreferences
import com.auria.music.ui.account.AuthViewModel
import com.auria.music.ui.account.messageRes
import com.auria.music.ui.common.findActivity
import com.auria.music.ui.components.AccentPicker
import com.auria.music.ui.components.AuriaLogo
import com.auria.music.ui.components.PrimaryButton
import com.auria.music.ui.components.SecondaryButton
import com.auria.music.ui.components.ThemeModePicker
import com.auria.music.ui.components.bounceClick
import com.auria.music.ui.theme.AccentColor
import com.auria.music.ui.theme.Spacing
import com.auria.music.ui.theme.ThemeSettingsViewModel
import kotlin.math.abs
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 5
private const val LAST_PAGE = PAGE_COUNT - 1
private const val THEME_PAGE = 3

/**
 * Five-page introduction: welcome, search, library, theme selection, account choice.
 * Theme choices are saved immediately, so the app restyles live while the user picks.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeSettingsViewModel = hiltViewModel(),
    onboardingViewModel: OnboardingViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
) {
    val prefs by themeViewModel.preferences.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    var finishing by remember { mutableStateOf(false) }
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    var authMessageRes by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(authViewModel) {
        authViewModel.messages.collect { authMessageRes = it.messageRes() }
    }
    val currentPage = pagerState.currentPage

    BackHandler(enabled = currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = Spacing.lg),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (currentPage < LAST_PAGE) {
                Text(
                    text = stringResource(R.string.onboarding_skip),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .bounceClick { scope.launch { pagerState.animateScrollToPage(LAST_PAGE) } }
                        .padding(Spacing.sm),
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            OnboardingPage(
                page = page,
                pagerState = pagerState,
                prefs = prefs,
                themeViewModel = themeViewModel,
            )
        }

        PageIndicator(
            pageCount = PAGE_COUNT,
            currentPage = currentPage,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = Spacing.lg),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.xl, end = Spacing.xl, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (currentPage < LAST_PAGE) {
                PrimaryButton(
                    text = stringResource(R.string.onboarding_next),
                    onClick = { scope.launch { pagerState.animateScrollToPage(currentPage + 1) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                PrimaryButton(
                    text = stringResource(R.string.onboarding_continue_guest),
                    onClick = {
                        if (!finishing) {
                            finishing = true
                            scope.launch {
                                onboardingViewModel.finish(AccountMode.Guest)
                                onFinished()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !finishing,
                )
                SecondaryButton(
                    text = stringResource(R.string.onboarding_google),
                    onClick = {
                        if (!finishing && !authState.busy && activity != null) {
                            authMessageRes = null
                            scope.launch {
                                val result = authViewModel.signIn(activity)
                                if (result is SignInResult.Success) {
                                    finishing = true
                                    onboardingViewModel.finish(AccountMode.Google)
                                    onFinished()
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !finishing && !authState.busy,
                )
                authMessageRes?.let { res ->
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPage(
    page: Int,
    pagerState: PagerState,
    prefs: UserPreferences,
    themeViewModel: ThemeSettingsViewModel,
) {
    val title = stringResource(
        when (page) {
            0 -> R.string.onboarding_welcome_title
            1 -> R.string.onboarding_search_title
            2 -> R.string.onboarding_library_title
            THEME_PAGE -> R.string.onboarding_theme_title
            else -> R.string.onboarding_account_title
        },
    )
    val message = stringResource(
        when (page) {
            0 -> R.string.onboarding_welcome_message
            1 -> R.string.onboarding_search_message
            2 -> R.string.onboarding_library_message
            THEME_PAGE -> R.string.onboarding_theme_message
            else -> R.string.onboarding_account_message
        },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Illustration fades, shrinks and lags slightly while swiping between pages.
        Box(
            modifier = Modifier.graphicsLayer {
                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                val distance = abs(offset).coerceIn(0f, 1f)
                alpha = 1f - distance
                val scale = 0.85f + 0.15f * (1f - distance)
                scaleX = scale
                scaleY = scale
                translationX = distance * size.width * 0.3f
            },
        ) {
            when (page) {
                0 -> AuriaLogo(logoSize = 144.dp)
                1 -> IconIllustration(Icons.Rounded.Search)
                2 -> IconIllustration(Icons.Rounded.LibraryMusic)
                THEME_PAGE -> IconIllustration(Icons.Rounded.Palette)
                else -> IconIllustration(Icons.Rounded.AccountCircle)
            }
        }
        Spacer(Modifier.height(Spacing.xxl))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (page == THEME_PAGE) {
            Spacer(Modifier.height(Spacing.xl))
            ThemeModePicker(
                selected = prefs.themeMode,
                onSelect = themeViewModel::setThemeMode,
            )
            Spacer(Modifier.height(Spacing.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.theme_amoled),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Switch(checked = prefs.amoled, onCheckedChange = themeViewModel::setAmoled)
            }
            Spacer(Modifier.height(Spacing.lg))
            AccentPicker(
                selected = AccentColor.fromName(prefs.accentName),
                onSelect = themeViewModel::setAccent,
            )
        }
    }
}

@Composable
private fun IconIllustration(icon: ImageVector) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(160.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(listOf(primary.copy(alpha = 0.30f), primary.copy(alpha = 0.06f))),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(72.dp),
        )
    }
}

@Composable
private fun PageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val dotWidth by animateDpAsState(
                targetValue = if (selected) 24.dp else 8.dp,
                label = "dotWidth",
            )
            val dotColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                label = "dotColor",
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(dotWidth)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}
