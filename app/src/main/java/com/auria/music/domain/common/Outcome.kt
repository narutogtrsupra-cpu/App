package com.auria.music.domain.common

/** Ordinary failures the UI can explain to the user. None of these should ever crash the app. */
sealed interface AppError {
    /** The device is offline, or the server could not be reached in time. */
    data object NoInternet : AppError

    /** A required API key is missing from local.properties. */
    data class MissingApiKey(val keyName: String) : AppError

    /** A key is present but the provider rejected it (wrong, revoked or copied with extra characters). */
    data class InvalidApiKey(val keyName: String) : AppError

    /** The key is fine but the named Google API is not switched on for its Cloud project. */
    data class ApiNotEnabled(val apiName: String) : AppError

    /** Google blocked the request because of the key's restrictions (wrong package, SHA-1 or API list). */
    data class KeyRestricted(val keyName: String) : AppError

    /** Google rejected the OAuth access token: it expired or the user revoked access. */
    data object Unauthorized : AppError

    /** The token is valid but was not granted the permission (scope) the request needs. */
    data object PermissionDenied : AppError

    /** The daily YouTube API quota is used up; it resets at midnight Pacific time. */
    data object QuotaExceeded : AppError

    /** The server answered, but with an error or an unreadable response. */
    data class Api(val detail: String? = null) : AppError

    data class Unknown(val detail: String? = null) : AppError
}

/** Result of an operation that can fail in expected ways. Repositories return this instead of throwing. */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>
}
