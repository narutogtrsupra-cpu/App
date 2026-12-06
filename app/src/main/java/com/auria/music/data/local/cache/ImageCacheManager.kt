package com.auria.music.data.local.cache

import android.content.Context
import coil3.SingletonImageLoader
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Size and clearing of Coil's artwork cache. Artwork is simply downloaded again when needed. */
@Singleton
class ImageCacheManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** Bytes used by cached artwork on disk, or 0 if it cannot be read. */
    suspend fun sizeBytes(): Long = withContext(Dispatchers.IO) {
        try {
            SingletonImageLoader.get(context).diskCache?.size ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        try {
            val loader = SingletonImageLoader.get(context)
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        } catch (e: Exception) {
            // Nothing to clear, or the cache is busy; the next call can try again.
        }
    }
}
