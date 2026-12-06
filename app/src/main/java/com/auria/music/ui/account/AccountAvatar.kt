package com.auria.music.ui.account

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.auria.music.R
import com.auria.music.domain.model.UserProfile
import com.auria.music.ui.components.ArtworkImage

/** Round profile photo (or a generic icon for guests) that opens the account sheet. */
@Composable
fun AccountAvatar(
    profile: UserProfile?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
        if (profile?.photoUrl != null) {
            ArtworkImage(
                url = profile.photoUrl,
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                contentDescription = stringResource(R.string.cd_account),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = stringResource(R.string.cd_account),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}
