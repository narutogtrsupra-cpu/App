package com.auria.music.data.remote.youtube

import com.auria.music.domain.common.AppError

/**
 * Turns a failed YouTube Data API response into an error that tells the user what to fix.
 * Google puts the real reason in the JSON body (for example "quotaExceeded" or "API_KEY_INVALID"),
 * so the body is inspected and not only the status code. The key itself is never part of the result.
 */
internal fun classifyYouTubeError(httpCode: Int, body: String): AppError {
    val text = body.lowercase()
    return when {
        "quotaexceeded" in text || "dailylimitexceeded" in text || "ratelimitexceeded" in text ->
            AppError.QuotaExceeded
        "access_token_scope_insufficient" in text || "insufficientpermissions" in text ||
            "insufficient authentication scopes" in text ->
            AppError.PermissionDenied
        httpCode == 401 || "autherror" in text || "invalid credentials" in text || "unauthenticated" in text ->
            AppError.Unauthorized
        "api_key_invalid" in text || "keyinvalid" in text || "api key not valid" in text ->
            AppError.InvalidApiKey(YOUTUBE_KEY_NAME)
        "api_key_android_app_blocked" in text ||
            "api_key_http_referrer_blocked" in text ||
            "api_key_service_blocked" in text ||
            "api_key_ip_address_blocked" in text ||
            "iprefererblocked" in text ||
            "client application" in text && "blocked" in text ->
            AppError.KeyRestricted(YOUTUBE_KEY_NAME)
        "service_disabled" in text || "accessnotconfigured" in text || "has not been used in project" in text ->
            AppError.ApiNotEnabled(YOUTUBE_API_NAME)
        else -> AppError.Api("HTTP $httpCode")
    }
}

internal const val YOUTUBE_KEY_NAME = "YOUTUBE_API_KEY"
internal const val YOUTUBE_API_NAME = "YouTube Data API v3"
