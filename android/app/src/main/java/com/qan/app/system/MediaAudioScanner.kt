package com.qan.app.system

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

enum class MusicSortOption(val prefKey: String, val label: String) {
    ALPHABETICAL("alpha", "Alphabetical (A–Z)"),
    NEWEST_FIRST("newest", "Newest first"),
    OLDEST_FIRST("oldest", "Oldest first"),
    RECENTLY_MODIFIED("modified", "Recently modified");

    companion object {
        fun fromPref(raw: String?): MusicSortOption =
            entries.firstOrNull { it.prefKey == raw } ?: ALPHABETICAL
    }
}

data class LocalAudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val relativePath: String,
    val dateAddedSec: Long = 0L,
    val dateModifiedSec: Long = 0L
)

object MediaAudioScanner {
    private val EXCLUDED_FOLDERS = Regex(
        "(^|/)(ringtones|notifications|alarms|call|call_rec|call recordings)(/|$)",
        RegexOption.IGNORE_CASE
    )

    /**
     * Scans local audio via MediaStore (call strictly on Dispatchers.IO).
     * Never decodes bitmaps during scanning. Excludes system ringtones/alarms/notifications
     * and excluded folders; short clips (< 30s) are filtered dynamically by Settings toggle.
     */
    fun scanTracks(context: Context): List<LocalAudioTrack> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_NOTIFICATION
        )

        val tracks = mutableListOf<LocalAudioTrack>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val pathCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val addedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val modCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
            val ringCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_RINGTONE)
            val alarmCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_ALARM)
            val notifCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_NOTIFICATION)

            while (cursor.moveToNext()) {
                val path = cursor.getString(pathCol).orEmpty()
                val isSystemFlag = cursor.getInt(ringCol) == 1 ||
                    cursor.getInt(alarmCol) == 1 ||
                    cursor.getInt(notifCol) == 1
                if (isSystemFlag || EXCLUDED_FOLDERS.containsMatchIn(path)) continue

                val id = cursor.getLong(idCol)
                val albumId = cursor.getLong(albumCol)
                val added = if (addedCol >= 0) cursor.getLong(addedCol) else 0L
                val modified = if (modCol >= 0) cursor.getLong(modCol) else 0L
                tracks.add(
                    LocalAudioTrack(
                        id = id,
                        title = cursor.getString(titleCol).orEmpty().ifBlank { "Untitled" },
                        artist = cursor.getString(artistCol).orEmpty().ifBlank { "Unknown" },
                        albumId = albumId,
                        durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                        contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                        ),
                        albumArtUri = ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"), albumId
                        ),
                        relativePath = path,
                        dateAddedSec = added,
                        dateModifiedSec = modified
                    )
                )
            }
        }
        return tracks
    }
}
