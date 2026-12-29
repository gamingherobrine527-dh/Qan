package com.qan.app.system

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class LocalAudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val relativePath: String
)

object MediaAudioScanner {
    private val EXCLUDED_FOLDERS = Regex(
        "(^|/)(ringtones|notifications|alarms|call|call_rec|call recordings)(/|$)",
        RegexOption.IGNORE_CASE
    )

    /**
     * Scans local audio via MediaStore, excluding:
     * - Ringtones/, Notifications/, Alarms/, Call/ folders
     * - System ringtone / alarm / notification flags
     * Short clips (< 30s) are filtered dynamically by the user's Settings toggle (default OFF).
     */
    fun scanTracks(context: Context): List<LocalAudioTrack> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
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
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val pathCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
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
                tracks.add(
                    LocalAudioTrack(
                        id = id,
                        title = cursor.getString(titleCol).orEmpty(),
                        artist = cursor.getString(artistCol).orEmpty().ifBlank { "Unknown" },
                        albumId = albumId,
                        durationMs = cursor.getLong(durCol),
                        contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                        ),
                        albumArtUri = ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"), albumId
                        ),
                        relativePath = path
                    )
                )
            }
        }
        return tracks
    }
}
