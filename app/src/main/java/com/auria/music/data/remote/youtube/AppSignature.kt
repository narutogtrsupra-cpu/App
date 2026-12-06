package com.auria.music.data.remote.youtube

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * SHA-1 fingerprint of the key this app is signed with, as 40 uppercase hex characters.
 * Sent with YouTube requests so an API key restricted to "Android apps" in Google Cloud works.
 * Returns null if it cannot be read, in which case the headers are simply left out.
 */
internal fun signingCertSha1(context: Context): String? {
    return try {
        val packageManager = context.packageManager
        val signature = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners?.firstOrNull()
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                .signatures?.firstOrNull()
        }) ?: return null
        MessageDigest.getInstance("SHA-1").digest(signature.toByteArray())
            .joinToString("") { "%02X".format(it) }
    } catch (e: Exception) {
        null
    }
}
