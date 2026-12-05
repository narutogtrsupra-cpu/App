package com.auria.music.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auria.music.R
import com.auria.music.ui.theme.Spacing

/** Generic list row: artwork (any shape), title, subtitle and optional trailing content. Used for artists, albums and playlists. */
@Composable
fun MediaRow(
    title: String,
    subtitle: String?,
    artworkUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artworkShape: Shape = MaterialTheme.shapes.small,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .bounceClick(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(url = artworkUrl, modifier = Modifier.size(52.dp), shape = artworkShape)
        Spacer(Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/**
 * "Open on Jamendo" button. Shown on catalog rows so every item links back to its page
 * on the provider's site, as the provider's terms require. Renders nothing without a URL.
 */
@Composable
fun OpenProviderButton(
    url: String?,
    onOpenUrl: (String) -> Unit,
) {
    if (url.isNullOrBlank()) return
    IconButton(onClick = { onOpenUrl(url) }) {
        Icon(
            imageVector = Icons.Rounded.OpenInNew,
            contentDescription = stringResource(R.string.cd_open_provider),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
