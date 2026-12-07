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
        is AppError.InvalidApiKey ->
            if (keyName == "YOUTUBE_API_KEY") R.string.youtube_error_invalid_key else R.string.error_invalid_key
        AppError.Unauthorized -> R.string.youtube_problem_revoked
        AppError.PermissionDenied -> R.string.youtube_problem_permission
        is AppError.ApiNotEnabled -> R.string.youtube_error_api_disabled
        is AppError.KeyRestricted -> R.string.youtube_error_key_restricted
        AppError.QuotaExceeded -> R.string.error_quota
        is AppError.Api -> R.string.error_api
        is AppError.Unknown -> R.string.error_unknown
    },
)
