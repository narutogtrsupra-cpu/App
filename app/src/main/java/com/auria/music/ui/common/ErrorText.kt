package com.auria.music.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.auria.music.R
import com.auria.music.domain.common.AppError

/** User-facing explanation for an [AppError]. */
@Composable
fun AppError.message(): String = stringResource(
    when (this) {
        AppError.NoInternet -> R.string.error_no_internet
        is AppError.MissingApiKey ->
            if (keyName == "YOUTUBE_API_KEY") R.string.youtube_error_missing_key else R.string.error_missing_key
        is AppError.InvalidApiKey -> R.string.error_invalid_key
        AppError.QuotaExceeded -> R.string.error_quota
        is AppError.Api -> R.string.error_api
        is AppError.Unknown -> R.string.error_unknown
    },
)
