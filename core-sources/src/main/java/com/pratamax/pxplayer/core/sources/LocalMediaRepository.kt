package com.pratamax.pxplayer.core.sources

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalVideoItem(
    val id: Long,
    val title: String,
    val uri: Uri,
    val folderName: String,
    val relativePath: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateModifiedSec: Long
) {
    val mediaKey: String get() = "local:$id"

    val cleanTitle: String
        get() = title.substringBeforeLast('.').ifBlank { title }

    val extensionLabel: String
        get() = title.substringAfterLast('.', "").uppercase().take(4).ifBlank { "VID" }

    val resolutionLabel: String
        get() {
            val shortSide = minOf(width, height).takeIf { it > 0 } ?: height
            val longSide = maxOf(width, height)
            return when {
                longSide >= 3800 || shortSide >= 2100 -> "4K"
                shortSide >= 1400 -> "1440p"
                shortSide >= 1000 || longSide >= 1900 -> "1080p"
                shortSide >= 700 || longSide >= 1200 -> "720p"
                shortSide >= 460 -> "480p"
                shortSide > 0 -> "${shortSide}p"
                else -> ""
            }
        }

    val durationLabel: String
        get() {
            val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
            val h = totalSec / 3600
            val m = (totalSec % 3600) / 60
            val s = totalSec % 60
            return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
        }

    val sizeLabel: String
        get() = formatBytes(sizeBytes)

    val dateLabel: String
        get() {
            if (dateModifiedSec <= 0L) return ""
            return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(dateModifiedSec * 1000L))
        }

    val isRecentlyAdded: Boolean
        get() {
            val nowSec = System.currentTimeMillis() / 1000L
            return dateModifiedSec > 0L && (nowSec - dateModifiedSec) <= 3 * 86_400L
        }

    companion object {
        fun formatBytes(bytes: Long): String = when {
            bytes >= 1_073_741_824L -> "%.1f GB".format(bytes / 1_073_741_824.0)
            bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
            bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}

data class LocalVideoFolder(
    val name: String,
    val pathHint: String,
    val videos: List<LocalVideoItem>
) {
    val totalSizeBytes: Long get() = videos.sumOf { it.sizeBytes }
    val totalSizeLabel: String get() = LocalVideoItem.formatBytes(totalSizeBytes)
    val latestModifiedSec: Long get() = videos.maxOfOrNull { it.dateModifiedSec } ?: 0L
}

class LocalMediaRepository(private val context: Context) {

    suspend fun scanVideos(): List<LocalVideoItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<LocalVideoItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DATE_MODIFIED
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(nameCol) ?: "Video #$id"
                    val folder = cursor.getString(bucketCol)?.takeIf { it.isNotBlank() } ?: "Penyimpanan Internal"
                    val duration = cursor.getLong(durCol).coerceAtLeast(0L)
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val width = cursor.getInt(wCol)
                    val height = cursor.getInt(hCol)
                    val dateSec = cursor.getLong(dateCol).coerceAtLeast(0L)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                    result.add(
                        LocalVideoItem(
                            id = id,
                            title = title,
                            uri = contentUri,
                            folderName = folder,
                            relativePath = "/storage/emulated/0/$folder",
                            durationMs = duration,
                            sizeBytes = size,
                            width = width,
                            height = height,
                            dateModifiedSec = dateSec
                        )
                    )
                }
            }
        }
        result
    }
}
