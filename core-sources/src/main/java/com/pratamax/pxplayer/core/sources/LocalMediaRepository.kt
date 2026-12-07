package com.pratamax.pxplayer.core.sources

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalVideoItem(
    val id: Long,
    val title: String,
    val uri: Uri,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int
) {
    val mediaKey: String get() = "local:$id"
    val resolutionLabel: String
        get() = when {
            height >= 2160 || width >= 3840 -> "4K"
            height >= 1440 -> "1440p"
            height >= 1080 -> "1080p"
            height >= 720 -> "720p"
            height > 0 -> "${height}p"
            else -> "HD"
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
        get() = when {
            sizeBytes >= 1_073_741_824L -> "%.1f GB".format(sizeBytes / 1_073_741_824.0)
            sizeBytes >= 1_048_576L -> "%.0f MB".format(sizeBytes / 1_048_576.0)
            sizeBytes >= 1024L -> "%.0f KB".format(sizeBytes / 1024.0)
            else -> "$sizeBytes B"
        }
}

data class LocalVideoFolder(
    val name: String,
    val videos: List<LocalVideoItem>
)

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
            MediaStore.Video.Media.HEIGHT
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

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(nameCol) ?: "Video #$id"
                    val folder = cursor.getString(bucketCol) ?: "Internal"
                    val duration = cursor.getLong(durCol).coerceAtLeast(0L)
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val width = cursor.getInt(wCol)
                    val height = cursor.getInt(hCol)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                    result.add(
                        LocalVideoItem(
                            id = id,
                            title = title,
                            uri = contentUri,
                            folderName = folder,
                            durationMs = duration,
                            sizeBytes = size,
                            width = width,
                            height = height
                        )
                    )
                }
            }
        }
        result
    }

    suspend fun scanFolders(): List<LocalVideoFolder> {
        return scanVideos()
            .groupBy { it.folderName }
            .map { (folder, items) -> LocalVideoFolder(folder, items) }
            .sortedBy { it.name.lowercase() }
    }
}
