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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Throttled, fault-tolerant, dependency-free album artwork loader.
 * - Max decoded dimension: 192px (inJustDecodeBounds + inSampleSize)
 * - Bounded LruCache (36 entries)
 * - Negative-miss cache (cleared only on manual Rescan or permission grant) so tracks
 *   with no embedded cover art aren't re-decoded on every scroll
 * - Semaphore(2) caps concurrent disk I/O / MediaMetadataRetriever decodes on Dispatchers.IO
 */
object AlbumArtLoader {
    private const val TARGET_SIZE_PX = 192
    private const val CACHE_MAX_ENTRIES = 36

    private val memoryCache = object : LruCache<Long, ImageBitmap>(CACHE_MAX_ENTRIES) {}
    private val missedTrackIds: MutableSet<Long> = ConcurrentHashMap.newKeySet()
    private val decodeSemaphore = Semaphore(permits = 2)

    fun getCached(songId: Long): ImageBitmap? = memoryCache.get(songId)

    fun isKnownMissing(songId: Long): Boolean = songId in missedTrackIds

    fun clearCache() {
        memoryCache.evictAll()
        missedTrackIds.clear()
    }

    suspend fun load(context: Context, track: LocalAudioTrack): ImageBitmap? {
        getCached(track.id)?.let { return it }
        if (isKnownMissing(track.id)) return null

        val appContext = context.applicationContext
        return decodeSemaphore.withPermit {
            // Re-check caches after acquiring permit in case another row just finished
            getCached(track.id)?.let { return@withPermit it }
            if (isKnownMissing(track.id)) return@withPermit null

            val loaded: ImageBitmap? = withContext(Dispatchers.IO) {
                val bitmap = decodeFromThreeSources(appContext, track)
                bitmap?.asImageBitmap()
            }

            if (loaded != null) {
                missedTrackIds.remove(track.id)
                memoryCache.put(track.id, loaded)
            } else {
                missedTrackIds.add(track.id)
            }
            loaded
        }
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
                if (thumb != null) return scaleDownIfNeeded(thumb, TARGET_SIZE_PX)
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
                    if (albumThumb != null) return scaleDownIfNeeded(albumThumb, TARGET_SIZE_PX)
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
                // All 3 sources failed; caller records ID in negative-miss set
            }
        }

        return null
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimPx: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDimPx) return bitmap
        val ratio = maxDimPx.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
        if (scaled !== bitmap) {
            bitmap.recycle()
        }
        return scaled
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
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
        return scaleDownIfNeeded(decoded, maxDimPx)
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDimPx: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        while ((largest / (inSampleSize * 2)) >= maxDimPx) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
