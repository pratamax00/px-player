package com.pratamax.pxplayer.core.sources

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VideoThumbnailCache {
    private val memoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024L).toInt() / 10).coerceIn(8 * 1024, 32 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun getCached(key: String): Bitmap? = memoryCache.get(key)

    suspend fun loadThumbnail(
        context: Context,
        uri: Uri,
        cacheKey: String = uri.toString(),
        width: Int = 480,
        height: Int = 270
    ): Bitmap? {
        memoryCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            val bitmap: Bitmap? = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uri.scheme == "content") {
                    context.contentResolver.loadThumbnail(uri, Size(width, height), null)
                } else if (uri.scheme == "content" || uri.scheme == "file") {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        retriever.getFrameAtTime(2_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: retriever.frameAtTime
                    } finally {
                        runCatching { retriever.release() }
                    }
                } else {
                    null
                }
            }.getOrNull() ?: runCatching {
                if (uri.scheme == "content") {
                    val id = uri.lastPathSegment?.toLongOrNull()
                    if (id != null) {
                        @Suppress("DEPRECATION")
                        MediaStore.Video.Thumbnails.getThumbnail(
                            context.contentResolver,
                            id,
                            MediaStore.Video.Thumbnails.MINI_KIND,
                            null
                        )
                    } else null
                } else null
            }.getOrNull()

            if (bitmap != null) {
                memoryCache.put(cacheKey, bitmap)
            }
            bitmap
        }
    }
}
