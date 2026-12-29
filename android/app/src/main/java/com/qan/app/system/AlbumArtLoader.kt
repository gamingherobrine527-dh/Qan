package com.qan.app.system

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fault-tolerant, dependency-free album artwork loader backed by an LruCache on Dispatchers.IO.
 * Tries three independent sources per track (loadThumbnail -> embeddedPicture -> legacy albumart).
 * Never caches null results so re-scans or newly granted permissions can retry cleanly.
 */
object AlbumArtLoader {
    private const val TARGET_SIZE_PX = 256
    private const val CACHE_MAX_ENTRIES = 56

    private val memoryCache = object : LruCache<Long, ImageBitmap>(CACHE_MAX_ENTRIES) {}

    fun getCached(songId: Long): ImageBitmap? = memoryCache.get(songId)

    fun clearCache() {
        memoryCache.evictAll()
    }

    suspend fun load(context: Context, track: LocalAudioTrack): ImageBitmap? {
        getCached(track.id)?.let { return it }

        val appContext = context.applicationContext
        val loaded: ImageBitmap? = withContext(Dispatchers.IO) {
            val bitmap = decodeFromThreeSources(appContext, track)
            bitmap?.asImageBitmap()
        }

        if (loaded != null) {
            memoryCache.put(track.id, loaded)
        }
        return loaded
    }

    private fun decodeFromThreeSources(context: Context, track: LocalAudioTrack): Bitmap? {
        val songContentUri = ContentUris.withAppendedId(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            track.id
        )
        val resolver = context.contentResolver

        // 1. Android 10+ ContentResolver.loadThumbnail (song URI first, then album URI)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val thumb = resolver.loadThumbnail(
                    songContentUri,
                    Size(TARGET_SIZE_PX, TARGET_SIZE_PX),
                    null
                )
                if (thumb != null) return thumb
            } catch (_: Exception) {
                // Fall through to album URI / embedded picture
            }

            if (track.albumId > 0L) {
                try {
                    val albumUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI,
                        track.albumId
                    )
                    val albumThumb = resolver.loadThumbnail(
                        albumUri,
                        Size(TARGET_SIZE_PX, TARGET_SIZE_PX),
                        null
                    )
                    if (albumThumb != null) return albumThumb
                } catch (_: Exception) {
                    // Fall through to embedded picture
                }
            }
        }

        // 2. Direct embedded cover art (most reliable for downloaded MP3 / M4A files)
        try {
            val retriever = MediaMetadataRetriever()
            val embeddedBytes = try {
                retriever.setDataSource(context, songContentUri)
                retriever.embeddedPicture
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                    // Ignore release failure
                }
            }
            if (embeddedBytes != null && embeddedBytes.isNotEmpty()) {
                val decoded = decodeSampledByteArray(embeddedBytes, TARGET_SIZE_PX)
                if (decoded != null) return decoded
            }
        } catch (_: Exception) {
            // Fall through to legacy MediaStore album art URI
        }

        // 3. Legacy MediaStore album art fallback
        if (track.albumId > 0L) {
            try {
                val legacyUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    track.albumId
                )
                val rawBytes = resolver.openInputStream(legacyUri)?.use { input ->
                    input.readBytes()
                }
                if (rawBytes != null && rawBytes.isNotEmpty()) {
                    val decoded = decodeSampledByteArray(rawBytes, TARGET_SIZE_PX)
                    if (decoded != null) return decoded
                }
            } catch (_: Exception) {
                // All 3 sources failed; return null (never cached)
            }
        }

        return null
    }

    private fun decodeSampledByteArray(bytes: ByteArray, maxDimPx: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        val sampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimPx)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDimPx: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        while ((largest / inSampleSize) > maxDimPx) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
