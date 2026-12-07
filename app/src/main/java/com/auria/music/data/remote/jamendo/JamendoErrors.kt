package com.auria.music.data.remote.jamendo

import com.auria.music.domain.common.AppError

/** Jamendo reports "Invalid Client Id" with this code, inside an otherwise normal response. */
internal const val JAMENDO_INVALID_CLIENT_ID = 5

/**
 * Turns a Jamendo response header into an error, or null when the call succeeded (code 0).
 * A rejected client ID gets its own error so the app can tell the user which key to fix.
 */
internal fun JamendoHeaders.toAppError(): AppError? = when {
    code == 0 -> null
    code == JAMENDO_INVALID_CLIENT_ID -> AppError.InvalidApiKey("JAMENDO_CLIENT_ID")
    else -> AppError.Api(errorMessage.ifBlank { "Jamendo error $code" })
}
