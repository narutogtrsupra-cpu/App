package com.auria.music.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.selection.SelectionContainer
import com.auria.music.domain.model.SignInDiagnostics
import com.auria.music.domain.model.YouTubeConnection
import com.auria.music.domain.model.YouTubeProblem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auria.music.R
import com.auria.music.ui.components.ArtistImage
import com.auria.music.ui.components.PrimaryButton
import com.auria.music.ui.components.SecondaryButton
import com.auria.music.ui.theme.Spacing

/** Bottom sheet with the Google account, the optional YouTube connection and sign out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    state: AuthUiState,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onConnectYouTube: () -> Unit,
    onDisconnectYouTube: () -> Unit,
    diagnostics: SignInDiagnostics,
) {
    var showDiagnostics by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl)
                .padding(bottom = Spacing.xl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val profile = state.profile
            if (profile == null) {
                Text(
                    text = stringResource(R.string.account_guest_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.account_guest_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PrimaryButton(
                    text = stringResource(R.string.onboarding_google),
                    onClick = onSignIn,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.busy,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ArtistImage(url = profile.photoUrl, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.width(Spacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = stringResource(R.string.youtube_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                when (val connection = state.youTube) {
                    YouTubeConnection.Disconnected -> {
                        Text(
                            text = stringResource(R.string.youtube_connect_message),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (state.busy) {
                            BusyRow(stringResource(R.string.youtube_connecting))
                        } else {
                            SecondaryButton(
                                text = stringResource(R.string.youtube_connect),
                                onClick = onConnectYouTube,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    is YouTubeConnection.Connected -> {
                        val channel = connection.channel
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (channel != null) {
                                ArtistImage(url = channel.thumbnailUrl, modifier = Modifier.size(40.dp))
                                Spacer(Modifier.width(Spacing.md))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = channel?.title ?: stringResource(R.string.youtube_connected),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.youtube_connected_label),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = onDisconnectYouTube, enabled = !state.busy) {
                                Text(stringResource(R.string.youtube_disconnect))
                            }
                        }
                        val problem = connection.problem
                        if (problem != null) {
                            Text(
                                text = stringResource(problem.messageRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (state.busy) {
                            BusyRow(stringResource(R.string.youtube_checking))
                        } else if (problem != null || channel == null) {
                            SecondaryButton(
                                text = stringResource(R.string.action_retry),
                                onClick = onConnectYouTube,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SecondaryButton(
                    text = stringResource(R.string.account_sign_out),
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.busy,
                )
            }

            TextButton(onClick = { showDiagnostics = !showDiagnostics }) {
                Text(stringResource(R.string.diag_title))
            }
            if (showDiagnostics) {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        val unknown = stringResource(R.string.diag_unknown)
                        DiagLine(stringResource(R.string.diag_package), diagnostics.packageName)
                        DiagLine(stringResource(R.string.diag_sha1), diagnostics.signingSha1 ?: unknown)
                        DiagLine(
                            stringResource(R.string.diag_web_client),
                            stringResource(if (diagnostics.webClientIdSet) R.string.diag_set else R.string.diag_missing),
                        )
                        DiagLine(stringResource(R.string.diag_project), diagnostics.projectNumber ?: unknown)
                        DiagLine(
                            stringResource(R.string.diag_build),
                            stringResource(if (diagnostics.isDebugBuild) R.string.diag_debug else R.string.diag_release),
                        )
                        Text(
                            text = stringResource(
                                if (diagnostics.isDebugBuild) R.string.diag_debug_note else R.string.diag_release_note,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.account_youtube_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DiagLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun BusyRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(Spacing.md))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun YouTubeProblem.messageRes(): Int = when (this) {
    YouTubeProblem.NoInternet -> R.string.youtube_problem_network
    YouTubeProblem.ApiNotEnabled -> R.string.youtube_error_api_disabled
    YouTubeProblem.KeyProblem -> R.string.youtube_problem_key
    YouTubeProblem.QuotaExceeded -> R.string.error_quota
    YouTubeProblem.Other -> R.string.youtube_problem_other
}
