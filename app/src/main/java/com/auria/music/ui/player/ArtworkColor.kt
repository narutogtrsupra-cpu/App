package com.auria.music.ui.player

import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Remembers the accent picked for each artwork URL so a track is analysed only once. */
private object ArtworkColorCache {
    private val cache = LruCache<String, Int>(64)
    fun get(url: String): Int? = cache.get(url)
    fun put(url: String, color: Int) {
        cache.put(url, color)
    }
}

/**
 * The color to tint the full player with for the artwork at [url].
 *
 * The image is loaded small (it is usually already in Coil's memory cache from the artwork
 * itself), analysed with Palette off the main thread, and the result is animated, so track
 * changes blend instead of jumping. When [enabled] is false, or the image cannot be loaded,
 * [fallback] is used, which keeps the player on the theme accent.
 */
@Composable
fun rememberArtworkColor(url: String?, enabled: Boolean, fallback: Color): State<Color> {
    val context = LocalContext.current
    var picked by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(url, enabled) {
        if (!enabled || url.isNullOrBlank()) {
            picked = null
            return@LaunchedEffect
        }
        val cached = ArtworkColorCache.get(url)
        if (cached != null) {
            picked = Color(cached)
            return@LaunchedEffect
        }
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(96) // Palette only needs a small image
            .allowHardware(false) // Palette reads pixels, which hardware bitmaps do not allow
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        val argb = (result as? SuccessResult)?.let { success ->
            withContext(Dispatchers.Default) {
                val bitmap = success.image.toBitmap()
                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                palette.getVibrantColor(palette.getDominantColor(0)).takeIf { it != 0 }
            }
        }
        if (argb != null) ArtworkColorCache.put(url, argb)
        picked = argb?.let { Color(it) }
    }

    return animateColorAsState(
        targetValue = picked ?: fallback,
        animationSpec = tween(durationMillis = 600),
        label = "artworkColor",
    )
}
