package com.auria.music.data.remote.youtube

import com.auria.music.domain.common.AppError
import org.junit.Assert.assertEquals
import org.junit.Test

class YouTubeErrorsTest {

    private fun body(reason: String, message: String = "") =
        """{"error":{"code":403,"message":"$message","errors":[{"reason":"$reason"}]}}"""

    @Test fun quotaExhaustedIsQuotaExceeded() {
        assertEquals(AppError.QuotaExceeded, classifyYouTubeError(403, body("quotaExceeded")))
        assertEquals(AppError.QuotaExceeded, classifyYouTubeError(403, body("dailyLimitExceeded")))
        assertEquals(AppError.QuotaExceeded, classifyYouTubeError(403, body("rateLimitExceeded")))
    }

    @Test fun badKeyIsInvalidApiKey() {
        val json = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.",
            "details":[{"reason":"API_KEY_INVALID"}]}}"""
        assertEquals(AppError.InvalidApiKey("YOUTUBE_API_KEY"), classifyYouTubeError(400, json))
    }

    @Test fun restrictedKeyIsKeyRestricted() {
        val json = """{"error":{"code":403,"message":"Requests from this Android client application <empty> are blocked.",
            "details":[{"reason":"API_KEY_ANDROID_APP_BLOCKED"}]}}"""
        assertEquals(AppError.KeyRestricted("YOUTUBE_API_KEY"), classifyYouTubeError(403, json))
        assertEquals(
            AppError.KeyRestricted("YOUTUBE_API_KEY"),
            classifyYouTubeError(403, body("x", "Requests from this client application are blocked")),
        )
    }

    @Test fun apiNotEnabledIsReportedAsSuch() {
        val json = """{"error":{"code":403,"message":"YouTube Data API v3 has not been used in project 123 before or it is disabled.",
            "errors":[{"reason":"accessNotConfigured"}]}}"""
        assertEquals(AppError.ApiNotEnabled("YouTube Data API v3"), classifyYouTubeError(403, json))
        assertEquals(AppError.ApiNotEnabled("YouTube Data API v3"), classifyYouTubeError(403, body("SERVICE_DISABLED")))
    }

    @Test fun unknownFailuresKeepOnlyTheStatusCode() {
        assertEquals(AppError.Api("HTTP 500"), classifyYouTubeError(500, "boom"))
        assertEquals(AppError.Api("HTTP 404"), classifyYouTubeError(404, ""))
    }

    @Test fun quotaWinsWhenSeveralMarkersAppear() {
        assertEquals(
            AppError.QuotaExceeded,
            classifyYouTubeError(403, body("quotaExceeded", "api key not valid")),
        )
    }

    @Test fun rejectedTokenIsUnauthorized() {
        val json = """{"error":{"code":401,"message":"Invalid Credentials","errors":[{"reason":"authError"}]}}"""
        assertEquals(AppError.Unauthorized, classifyYouTubeError(401, json))
        assertEquals(AppError.Unauthorized, classifyYouTubeError(401, ""))
    }

    @Test fun missingScopeIsPermissionDenied() {
        val json = """{"error":{"code":403,"message":"Request had insufficient authentication scopes.",
            "errors":[{"reason":"insufficientPermissions"}],"details":[{"reason":"ACCESS_TOKEN_SCOPE_INSUFFICIENT"}]}}"""
        assertEquals(AppError.PermissionDenied, classifyYouTubeError(403, json))
    }
}
