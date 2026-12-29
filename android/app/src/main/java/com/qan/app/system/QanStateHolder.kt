package com.qan.app.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID
import kotlin.math.roundToInt

data class DotRipple(
    val center: Offset,
    val startedAtMs: Long,
    val maxRadius: Float
)

@Stable
class TouchGridState {
    var pointerPos: Offset? by mutableStateOf(null)
    var ripples: List<DotRipple> by mutableStateOf(emptyList())
    var activeTick: Int by mutableIntStateOf(0)

    fun onPressOrMove(position: Offset) {
        pointerPos = position
        activeTick++
    }

    fun onRelease(position: Offset, maxRadius: Float) {
        val now = System.currentTimeMillis()
        val live = ripples.filter { (now - it.startedAtMs) < RIPPLE_LIFETIME_MS }
        ripples = (live + DotRipple(position, now, maxRadius)).takeLast(4)
        pointerPos = null
        activeTick++
    }

    fun pruneExpired(nowMs: Long): Boolean {
        val live = ripples.filter { (nowMs - it.startedAtMs) < RIPPLE_LIFETIME_MS }
        if (live.size != ripples.size) {
            ripples = live
        }
        return pointerPos != null || live.isNotEmpty()
    }

    companion object {
        const val RIPPLE_LIFETIME_MS = 2200L
    }
}

data class CalendarEntry(
    val id: String,
    val dateKey: String,
    val title: String,
    val isAlarm: Boolean,
    val hour: Int = 7,
    val minute: Int = 30,
    val ringtoneName: String = "Qan Morning",
    val alarmRequestCode: Int = 0
)

data class PlaybackSnapshot(
    val trackId: Long = -1L,
    val trackUri: String = "",
    val title: String = "",
    val artist: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playedAtMs: Long = 0L,
    val playNextIds: List<Long> = emptyList(),
    val isRestoredFromStorage: Boolean = false
)

data class AppPrefsState(
    val hydrated: Boolean = false,
    val accentColor: Color = Color(0xFFEF4444),
    val selectedPackages: Set<String> = emptySet(),
    val appStars: Map<String, Int> = emptyMap(),
    val smsTrackingEnabled: Boolean = false,
    val ringtones: List<String> = listOf("Qan Morning"),
    val hiddenTrackKeys: Set<String> = emptySet(),
    val hideShortClips: Boolean = false,
    val favoriteTrackIds: Set<String> = emptySet(),
    val playlistTrackIds: Set<String> = emptySet(),
    val musicSortOption: MusicSortOption = MusicSortOption.ALPHABETICAL,
    val monthReceived: Float = 0f,
    val monthSpent: Float = 0f
)

data class UsageCacheState(
    val hasUsageAccess: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val appLabels: Map<String, String> = emptyMap(),
    val heatmapDailyMinutes: List<Int> = emptyList(),
    val todayUsageMap: Map<String, Int> = emptyMap(),
    val last24hUsageMap: Map<String, Int> = emptyMap(),
    val isLoadingApps: Boolean = false,
    val isLoadingUsage: Boolean = false
)

data class MusicLibraryState(
    val hasAudioPermission: Boolean = false,
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
    val allTracks: List<LocalAudioTrack> = emptyList(),
    val visibleTracks: List<LocalAudioTrack> = emptyList(),
    val manuallyHiddenTracks: List<LocalAudioTrack> = emptyList(),
    val shortClipFilteredCount: Int = 0,
    val artRefreshTick: Int = 0
)

/**
 * Single lifecycle-aware state holder keeping ALL blocking I/O (SharedPreferences,
 * MediaStore scanning, UsageStatsManager queries, PackageManager enumeration,
 * sorting/filtering, calendar JSON, and async MediaPlayer preparation) strictly off
 * the main/UI thread. Uses zero extra Gradle dependencies.
 */
class QanStateHolder(context: Context) {
    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val touchGridState = TouchGridState()

    val audioPermission: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    private val _prefsState = MutableStateFlow(AppPrefsState())
    val prefsState: StateFlow<AppPrefsState> = _prefsState.asStateFlow()

    private val _usageState = MutableStateFlow(UsageCacheState())
    val usageState: StateFlow<UsageCacheState> = _usageState.asStateFlow()

    private val _musicState = MutableStateFlow(MusicLibraryState())
    val musicState: StateFlow<MusicLibraryState> = _musicState.asStateFlow()

    private val _calendarEntries = MutableStateFlow<List<CalendarEntry>>(emptyList())
    val calendarEntries: StateFlow<List<CalendarEntry>> = _calendarEntries.asStateFlow()

    private val _playbackSnapshot = MutableStateFlow(PlaybackSnapshot())
    val playbackSnapshot: StateFlow<PlaybackSnapshot> = _playbackSnapshot.asStateFlow()

    private val _currentTrack = MutableStateFlow<LocalAudioTrack?>(null)
    val currentTrack: StateFlow<LocalAudioTrack?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _playNextQueue = MutableStateFlow<List<Long>>(emptyList())
    val playNextQueue: StateFlow<List<Long>> = _playNextQueue.asStateFlow()

    private val _lastPlayedTrackId = MutableStateFlow(-1L)
    val lastPlayedTrackId: StateFlow<Long> = _lastPlayedTrackId.asStateFlow()

    // Async MediaPlayer managed strictly via prepareAsync()
    private val mediaPlayer = MediaPlayer()
    private var preparedTrackId: Long? = null
    private var isPlayerPrepared = false
    private var pendingSeekMs: Long = 0L
    private var prepareGeneration: Int = 0
    private var failedTrackIds = mutableSetOf<Long>()

    private var sortJob: Job? = null
    private var usageJob: Job? = null
    private var appsJob: Job? = null
    private var scanJob: Job? = null
    private var progressJob: Job? = null
    private var lastPeriodicSaveMs: Long = 0L

    private val mainPrefs by lazy {
        appContext.getSharedPreferences("qan_prefs", Context.MODE_PRIVATE)
    }
    private val playbackPrefs by lazy {
        appContext.getSharedPreferences("playback_state", Context.MODE_PRIVATE)
    }
    private val calendarPrefs by lazy {
        appContext.getSharedPreferences("qan_calendar", Context.MODE_PRIVATE)
    }

    init {
        mediaPlayer.setOnCompletionListener {
            handleTrackCompleted()
        }
        mediaPlayer.setOnErrorListener { _, _, _ ->
            val failedId = preparedTrackId ?: _currentTrack.value?.id
            preparedTrackId = null
            isPlayerPrepared = false
            _isPlaying.value = false
            stopProgressTicker()
            if (failedId != null && failedId > 0L) {
                failedTrackIds.add(failedId)
                if (_playbackSnapshot.value.trackId == failedId) {
                    clearStalePlaybackTrackAndFallback()
                }
            }
            true
        }
        hydrateAllAsync()
    }

    private fun hydrateAllAsync() {
        scope.launch {
            val loadedPrefs = withContext(Dispatchers.IO) { readPrefsFromDisk() }
            _prefsState.value = loadedPrefs

            val savedSnap = withContext(Dispatchers.IO) { readPlaybackSnapshotFromDisk() }
            _playbackSnapshot.value = savedSnap
            _playNextQueue.value = savedSnap.playNextIds
            _lastPlayedTrackId.value = savedSnap.trackId
            if (savedSnap.trackId > 0L || savedSnap.title.isNotBlank()) {
                _positionMs.value = savedSnap.positionMs.coerceAtLeast(0L)
                _durationMs.value = savedSnap.durationMs.coerceAtLeast(0L)
                pendingSeekMs = savedSnap.positionMs.coerceAtLeast(0L)
            }

            val savedCalendar = withContext(Dispatchers.IO) { readCalendarEntriesFromDisk() }
            _calendarEntries.value = savedCalendar

            val hasAudioPerm = checkAudioPermission()
            val hasUsage = withContext(Dispatchers.IO) { UsageStatsHelper.hasUsageAccess(appContext) }
            _musicState.value = _musicState.value.copy(hasAudioPermission = hasAudioPerm)
            _usageState.value = _usageState.value.copy(hasUsageAccess = hasUsage)

            // Kick off cached background loads without blocking first frame
            refreshInstalledAppsAsync()
            if (hasUsage && loadedPrefs.selectedPackages.isNotEmpty()) {
                refreshUsageStatsAsync(force = true)
            }
            if (hasAudioPerm) {
                scanMusicIfNeeded(forceRescan = false)
            }
        }
    }

    private fun readPrefsFromDisk(): AppPrefsState = runCatching {
        val accent = Color(mainPrefs.getInt("accent_color", Color(0xFFEF4444).toArgb()))
        val selected = mainPrefs.getStringSet("selected_packages", emptySet()).orEmpty().toSet()
        val stars = loadAppStarsMap(mainPrefs.getString("app_stars", ""))
        val sms = mainPrefs.getBoolean("sms_tracking_enabled", false)
        val ringtones = mainPrefs.getStringSet("saved_ringtones", null)?.toList()?.sorted()
            ?: listOf("Qan Morning")
        val hiddenKeys = mainPrefs.getStringSet("hidden_track_ids", emptySet()).orEmpty().toSet()
        val hideShort = mainPrefs.getBoolean("hide_short_clips", false)
        val favorites = mainPrefs.getStringSet("favorite_track_ids", emptySet()).orEmpty().toSet()
        val playlist = mainPrefs.getStringSet("playlist_track_ids", emptySet()).orEmpty().toSet()
        val sort = MusicSortOption.fromPref(mainPrefs.getString("music_sort_option", null))
        val recv = mainPrefs.getFloat("month_received", 0f)
        val spent = mainPrefs.getFloat("month_spent", 0f)
        AppPrefsState(
            hydrated = true,
            accentColor = accent,
            selectedPackages = selected,
            appStars = stars,
            smsTrackingEnabled = sms,
            ringtones = ringtones,
            hiddenTrackKeys = hiddenKeys,
            hideShortClips = hideShort,
            favoriteTrackIds = favorites,
            playlistTrackIds = playlist,
            musicSortOption = sort,
            monthReceived = recv,
            monthSpent = spent
        )
    }.getOrDefault(AppPrefsState(hydrated = true))

    private fun readPlaybackSnapshotFromDisk(): PlaybackSnapshot = runCatching {
        val trackId = playbackPrefs.getLong("last_track_id", -1L)
        val trackUri = playbackPrefs.getString("last_track_uri", "").orEmpty()
        val title = playbackPrefs.getString("last_track_title", "").orEmpty()
        val artist = playbackPrefs.getString("last_track_artist", "").orEmpty()
        val posMs = playbackPrefs.getLong("last_position_ms", 0L).coerceAtLeast(0L)
        val durMs = playbackPrefs.getLong("last_duration_ms", 0L).coerceAtLeast(0L)
        val playedAt = playbackPrefs.getLong("last_played_at_ms", 0L)
        val queueRaw = playbackPrefs.getString("last_play_next_ids", "").orEmpty()
        val queue = queueRaw.split(",").mapNotNull { it.trim().toLongOrNull() }.filter { it > 0L }
        PlaybackSnapshot(
            trackId = trackId,
            trackUri = trackUri,
            title = title,
            artist = artist,
            positionMs = posMs,
            durationMs = durMs,
            playedAtMs = playedAt,
            playNextIds = queue,
            isRestoredFromStorage = trackId > 0L || title.isNotBlank()
        )
    }.getOrDefault(PlaybackSnapshot())

    private fun writePlaybackSnapshotAsync(snapshot: PlaybackSnapshot) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                playbackPrefs.edit()
                    .putLong("last_track_id", snapshot.trackId)
                    .putString("last_track_uri", snapshot.trackUri)
                    .putString("last_track_title", snapshot.title)
                    .putString("last_track_artist", snapshot.artist)
                    .putLong("last_position_ms", snapshot.positionMs.coerceAtLeast(0L))
                    .putLong("last_duration_ms", snapshot.durationMs.coerceAtLeast(0L))
                    .putLong("last_played_at_ms", snapshot.playedAtMs)
                    .putString("last_play_next_ids", snapshot.playNextIds.joinToString(","))
                    .apply()
            }
        }
    }

    private fun readCalendarEntriesFromDisk(): List<CalendarEntry> = runCatching {
        val raw = calendarPrefs.getString("entries_json", null) ?: return@runCatching emptyList()
        val arr = JSONArray(raw)
        val out = mutableListOf<CalendarEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val dateKey = obj.optString("dateKey").takeIf { it.isNotBlank() } ?: continue
            val title = obj.optString("title").ifBlank { if (obj.optBoolean("isAlarm")) "Alarm" else "Event" }
            out.add(
                CalendarEntry(
                    id = id,
                    dateKey = dateKey,
                    title = title,
                    isAlarm = obj.optBoolean("isAlarm", false),
                    hour = obj.optInt("hour", 7).coerceIn(0, 23),
                    minute = obj.optInt("minute", 0).coerceIn(0, 59),
                    ringtoneName = obj.optString("ringtoneName", "Qan Morning").ifBlank { "Qan Morning" },
                    alarmRequestCode = obj.optInt("alarmRequestCode", id.hashCode())
                )
            )
        }
        out
    }.getOrDefault(emptyList())

    private fun writeCalendarEntriesAsync(entries: List<CalendarEntry>) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val arr = JSONArray()
                for (entry in entries) {
                    val obj = JSONObject().apply {
                        put("id", entry.id)
                        put("dateKey", entry.dateKey)
                        put("title", entry.title)
                        put("isAlarm", entry.isAlarm)
                        put("hour", entry.hour)
                        put("minute", entry.minute)
                        put("ringtoneName", entry.ringtoneName)
                        put("alarmRequestCode", entry.alarmRequestCode)
                    }
                    arr.put(obj)
                }
                calendarPrefs.edit().putString("entries_json", arr.toString()).apply()
            }
        }
    }

    private fun saveMainPref(action: (android.content.SharedPreferences.Editor) -> Unit) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val editor = mainPrefs.edit()
                action(editor)
                editor.apply()
            }
        }
    }

    fun checkAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, audioPermission) == PackageManager.PERMISSION_GRANTED

    fun onAudioPermissionResult(granted: Boolean) {
        _musicState.value = _musicState.value.copy(hasAudioPermission = granted)
        if (granted) {
            scanMusicIfNeeded(forceRescan = true)
        }
    }

    fun onResume() {
        scope.launch {
            val hasUsage = withContext(Dispatchers.IO) { UsageStatsHelper.hasUsageAccess(appContext) }
            val hasAudio = checkAudioPermission()
            val prevUsage = _usageState.value.hasUsageAccess
            val prevAudio = _musicState.value.hasAudioPermission
            _usageState.value = _usageState.value.copy(hasUsageAccess = hasUsage)
            _musicState.value = _musicState.value.copy(hasAudioPermission = hasAudio)

            if (hasUsage && (!prevUsage || _prefsState.value.selectedPackages.isNotEmpty())) {
                refreshUsageStatsAsync(force = true)
            }
            if (_usageState.value.installedApps.isEmpty()) {
                refreshInstalledAppsAsync()
            }
            if (hasAudio && (!prevAudio || !_musicState.value.hasScannedOnce)) {
                scanMusicIfNeeded(forceRescan = !prevAudio)
            }
        }
    }

    fun onPauseOrStop() {
        persistPlaybackSnapshotNow()
    }

    fun refreshInstalledAppsAsync(force: Boolean = false) {
        if (!force && _usageState.value.installedApps.isNotEmpty()) return
        if (appsJob?.isActive == true) return
        appsJob = scope.launch {
            _usageState.value = _usageState.value.copy(isLoadingApps = true)
            val apps = withContext(Dispatchers.IO) { UsageStatsHelper.getInstalledApps(appContext) }
            val labels = withContext(Dispatchers.Default) { apps.associate { it.packageName to it.label } }
            _usageState.value = _usageState.value.copy(
                installedApps = apps,
                appLabels = labels,
                isLoadingApps = false
            )
        }
    }

    fun refreshUsageStatsAsync(force: Boolean = false) {
        val prefs = _prefsState.value
        if (prefs.selectedPackages.isEmpty()) {
            _usageState.value = _usageState.value.copy(
                heatmapDailyMinutes = emptyList(),
                todayUsageMap = emptyMap(),
                last24hUsageMap = emptyMap(),
                isLoadingUsage = false
            )
            return
        }
        if (!force && usageJob?.isActive == true) return
        usageJob?.cancel()
        usageJob = scope.launch {
            val hasAccess = withContext(Dispatchers.IO) { UsageStatsHelper.hasUsageAccess(appContext) }
            if (!hasAccess) {
                _usageState.value = _usageState.value.copy(hasUsageAccess = false, isLoadingUsage = false)
                return@launch
            }
            _usageState.value = _usageState.value.copy(hasUsageAccess = true, isLoadingUsage = true)
            val selected = prefs.selectedPackages
            val starred = prefs.appStars.filter { it.value > 0 && it.key in selected }.keys
            val targetHeatmap = if (starred.isNotEmpty()) starred else selected

            val (heatmap, today, last24) = withContext(Dispatchers.IO) {
                Triple(
                    UsageStatsHelper.getStarredAppsHeatmapMinutes(appContext, targetHeatmap, 140),
                    UsageStatsHelper.getTodayAppUsageMinutes(appContext, selected),
                    UsageStatsHelper.getLast24HoursAppUsageMinutes(appContext, selected)
                )
            }
            _usageState.value = _usageState.value.copy(
                heatmapDailyMinutes = heatmap,
                todayUsageMap = today,
                last24hUsageMap = last24,
                isLoadingUsage = false
            )
        }
    }

    /**
     * Scans device audio strictly on Dispatchers.IO.
     * Cached in memory: reopening Music never re-scans unless forceRescan = true.
     */
    fun scanMusicIfNeeded(forceRescan: Boolean) {
        if (!checkAudioPermission()) {
            _musicState.value = _musicState.value.copy(hasAudioPermission = false)
            return
        }
        if (!forceRescan && _musicState.value.hasScannedOnce) {
            return
        }
        if (scanJob?.isActive == true && !forceRescan) return
        scanJob?.cancel()
        scanJob = scope.launch {
            _musicState.value = _musicState.value.copy(
                hasAudioPermission = true,
                isScanning = true
            )
            if (forceRescan) {
                AlbumArtLoader.clearCache()
                failedTrackIds.clear()
            }
            val scanned = withContext(Dispatchers.IO) {
                runCatching { MediaAudioScanner.scanTracks(appContext) }.getOrDefault(emptyList())
            }
            val nextTick = if (forceRescan) _musicState.value.artRefreshTick + 1 else _musicState.value.artRefreshTick
            _musicState.value = _musicState.value.copy(
                allTracks = scanned,
                isScanning = false,
                hasScannedOnce = true,
                artRefreshTick = nextTick
            )
            recomputeVisibleTracksAsync(scanned, _prefsState.value, matchSavedTrack = true)
        }
    }

    private fun recomputeVisibleTracksAsync(
        source: List<LocalAudioTrack>,
        prefs: AppPrefsState,
        matchSavedTrack: Boolean = false
    ) {
        sortJob?.cancel()
        sortJob = scope.launch {
            val (visible, hidden, shortFiltered) = withContext(Dispatchers.Default) {
                val hiddenList = mutableListOf<LocalAudioTrack>()
                val filtered = mutableListOf<LocalAudioTrack>()
                var shortCount = 0
                for (track in source) {
                    if (isTrackHidden(track, prefs.hiddenTrackKeys)) {
                        hiddenList.add(track)
                    } else if (!prefs.hideShortClips || track.durationMs >= 30_000L) {
                        filtered.add(track)
                    } else {
                        shortCount++
                    }
                }
                val sorted = when (prefs.musicSortOption) {
                    MusicSortOption.ALPHABETICAL -> filtered.sortedWith(
                        compareBy<LocalAudioTrack> { it.title.lowercase() }.thenBy { it.artist.lowercase() }
                    )
                    MusicSortOption.NEWEST_FIRST -> filtered.sortedWith(
                        compareByDescending<LocalAudioTrack> { it.dateAddedSec }.thenByDescending { it.id }
                    )
                    MusicSortOption.OLDEST_FIRST -> filtered.sortedWith(
                        compareBy<LocalAudioTrack> { it.dateAddedSec }.thenBy { it.id }
                    )
                    MusicSortOption.RECENTLY_MODIFIED -> filtered.sortedWith(
                        compareByDescending<LocalAudioTrack> { it.dateModifiedSec }.thenByDescending { it.id }
                    )
                }
                Triple(sorted, hiddenList, shortCount)
            }
            _musicState.value = _musicState.value.copy(
                visibleTracks = visible,
                manuallyHiddenTracks = hidden,
                shortClipFilteredCount = shortFiltered
            )

            // Match saved playback state cleanly after scan or filter change (never auto-play)
            val active = _currentTrack.value
            if (matchSavedTrack && active == null && !_isPlaying.value) {
                val snap = _playbackSnapshot.value
                val matched = if (snap.trackId > 0L || snap.trackUri.isNotBlank()) {
                    visible.firstOrNull {
                        (snap.trackId > 0L && it.id == snap.trackId) ||
                            (snap.trackUri.isNotBlank() && it.contentUri.toString() == snap.trackUri)
                    }
                } else {
                    null
                }
                if (matched != null) {
                    _currentTrack.value = matched
                    _lastPlayedTrackId.value = matched.id
                    val dur = matched.durationMs.coerceAtLeast(snap.durationMs)
                    val safePos = clampResumePosition(snap.positionMs, dur)
                    _durationMs.value = dur
                    _positionMs.value = safePos
                    pendingSeekMs = safePos
                } else if (visible.isNotEmpty()) {
                    // Saved file deleted/moved or hidden: gracefully clear stale track ID and fall back
                    if (snap.trackId > 0L && source.none { it.id == snap.trackId }) {
                        clearStalePlaybackTrackAndFallback()
                    } else {
                        val fallback = visible.first()
                        _currentTrack.value = fallback
                        _durationMs.value = fallback.durationMs
                        _positionMs.value = 0L
                        pendingSeekMs = 0L
                    }
                }
            } else if (active != null && visible.none { it.id == active.id }) {
                val fallback = visible.firstOrNull()
                if (fallback == null) {
                    _currentTrack.value = null
                    _positionMs.value = 0L
                    _durationMs.value = 0L
                    pendingSeekMs = 0L
                    preparedTrackId = null
                    isPlayerPrepared = false
                    _isPlaying.value = false
                    runCatching { mediaPlayer.reset() }
                    stopProgressTicker()
                } else {
                    prepareAndMaybePlay(fallback, autoPlay = _isPlaying.value, seekToMs = 0L)
                }
            }
        }
    }

    private fun clearStalePlaybackTrackAndFallback() {
        val visible = _musicState.value.visibleTracks.filterNot { it.id in failedTrackIds }
        val fallback = visible.firstOrNull()
        val clearedSnap = PlaybackSnapshot(
            trackId = fallback?.id ?: -1L,
            trackUri = fallback?.contentUri?.toString().orEmpty(),
            title = fallback?.title.orEmpty(),
            artist = fallback?.artist.orEmpty(),
            positionMs = 0L,
            durationMs = fallback?.durationMs ?: 0L,
            playedAtMs = 0L,
            playNextIds = _playNextQueue.value.filterNot { it in failedTrackIds },
            isRestoredFromStorage = false
        )
        _playbackSnapshot.value = clearedSnap
        _playNextQueue.value = clearedSnap.playNextIds
        _lastPlayedTrackId.value = clearedSnap.trackId
        _currentTrack.value = fallback
        _positionMs.value = 0L
        _durationMs.value = fallback?.durationMs ?: 0L
        pendingSeekMs = 0L
        writePlaybackSnapshotAsync(clearedSnap)
    }

    private fun clampResumePosition(posMs: Long, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        if (posMs >= durationMs - 2000L) return 0L
        return posMs.coerceIn(0L, (durationMs - 1000L).coerceAtLeast(0L))
    }

    fun selectTrack(track: LocalAudioTrack, autoPlay: Boolean = true) {
        prepareAndMaybePlay(track, autoPlay = autoPlay, seekToMs = 0L)
    }

    fun togglePlayback() {
        val target = _currentTrack.value ?: _musicState.value.visibleTracks.firstOrNull() ?: return
        if (_isPlaying.value) {
            runCatching {
                if (isPlayerPrepared && mediaPlayer.isPlaying) {
                    _positionMs.value = mediaPlayer.currentPosition.toLong().coerceAtLeast(0L)
                    mediaPlayer.pause()
                }
            }
            _isPlaying.value = false
            stopProgressTicker()
            persistPlaybackSnapshotNow()
        } else {
            if (preparedTrackId == target.id && isPlayerPrepared) {
                runCatching {
                    val dur = _durationMs.value.coerceAtLeast(target.durationMs)
                    val safe = clampResumePosition(_positionMs.value, dur)
                    if (safe > 0L) mediaPlayer.seekTo(safe.toInt())
                    mediaPlayer.start()
                    _isPlaying.value = true
                    _lastPlayedTrackId.value = target.id
                    startProgressTicker()
                    persistPlaybackSnapshotNow()
                }.onFailure {
                    prepareAndMaybePlay(target, autoPlay = true, seekToMs = _positionMs.value)
                }
            } else {
                val resumePos = if (_playbackSnapshot.value.trackId == target.id) {
                    _positionMs.value
                } else {
                    0L
                }
                prepareAndMaybePlay(target, autoPlay = true, seekToMs = resumePos)
            }
        }
    }

    private fun prepareAndMaybePlay(track: LocalAudioTrack, autoPlay: Boolean, seekToMs: Long) {
        val gen = ++prepareGeneration
        _currentTrack.value = track
        _lastPlayedTrackId.value = track.id
        pendingSeekMs = seekToMs.coerceAtLeast(0L)
        _positionMs.value = pendingSeekMs
        _durationMs.value = track.durationMs
        isPlayerPrepared = false
        preparedTrackId = track.id

        // Snapshot immediately so switching tracks survives an immediate Recents swipe
        val nextSnap = PlaybackSnapshot(
            trackId = track.id,
            trackUri = track.contentUri.toString(),
            title = track.title,
            artist = track.artist,
            positionMs = pendingSeekMs,
            durationMs = track.durationMs,
            playedAtMs = System.currentTimeMillis(),
            playNextIds = _playNextQueue.value,
            isRestoredFromStorage = false
        )
        _playbackSnapshot.value = nextSnap
        writePlaybackSnapshotAsync(nextSnap)

        stopProgressTicker()
        runCatching {
            mediaPlayer.reset()
            mediaPlayer.setDataSource(appContext, track.contentUri)
            mediaPlayer.setOnPreparedListener { mp ->
                if (gen != prepareGeneration) return@setOnPreparedListener
                isPlayerPrepared = true
                val realDur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                    .coerceAtLeast(track.durationMs)
                _durationMs.value = realDur
                val safeSeek = clampResumePosition(pendingSeekMs, realDur)
                _positionMs.value = safeSeek
                if (safeSeek > 0L) {
                    runCatching { mp.seekTo(safeSeek.toInt()) }
                }
                if (autoPlay) {
                    runCatching {
                        mp.start()
                        _isPlaying.value = true
                        startProgressTicker()
                    }.onFailure {
                        _isPlaying.value = false
                    }
                } else {
                    _isPlaying.value = false
                }
                persistPlaybackSnapshotNow()
            }
            mediaPlayer.prepareAsync()
        }.onFailure {
            preparedTrackId = null
            isPlayerPrepared = false
            _isPlaying.value = false
            failedTrackIds.add(track.id)
            if (autoPlay) {
                clearStalePlaybackTrackAndFallback()
            }
        }
    }

    private fun handleTrackCompleted() {
        val visible = _musicState.value.visibleTracks
        if (visible.isEmpty()) {
            _isPlaying.value = false
            stopProgressTicker()
            return
        }
        val nextQueued = popNextQueuedTrack(visible)
        if (nextQueued != null) {
            prepareAndMaybePlay(nextQueued, autoPlay = true, seekToMs = 0L)
            return
        }
        val activeId = _currentTrack.value?.id
        val curIdx = visible.indexOfFirst { it.id == activeId }.takeIf { it >= 0 } ?: 0
        val nextIdx = (curIdx + 1) % visible.size
        prepareAndMaybePlay(visible[nextIdx], autoPlay = true, seekToMs = 0L)
    }

    private fun popNextQueuedTrack(visible: List<LocalAudioTrack>): LocalAudioTrack? {
        val queue = _playNextQueue.value.toMutableList()
        while (queue.isNotEmpty()) {
            val id = queue.removeAt(0)
            val found = visible.firstOrNull { it.id == id }
            if (found != null) {
                _playNextQueue.value = queue
                return found
            }
        }
        if (queue.size != _playNextQueue.value.size) {
            _playNextQueue.value = emptyList()
        }
        return null
    }

    fun stepTrack(offset: Int) {
        val visible = _musicState.value.visibleTracks
        if (visible.isEmpty()) return
        val shouldPlay = _isPlaying.value
        if (offset > 0) {
            val queued = popNextQueuedTrack(visible)
            if (queued != null) {
                prepareAndMaybePlay(queued, autoPlay = shouldPlay, seekToMs = 0L)
                return
            }
        }
        val activeId = _currentTrack.value?.id
        val curIdx = visible.indexOfFirst { it.id == activeId }.takeIf { it >= 0 } ?: 0
        val nextIdx = (curIdx + offset + visible.size) % visible.size
        prepareAndMaybePlay(visible[nextIdx], autoPlay = shouldPlay, seekToMs = 0L)
    }

    fun seekToMs(targetMs: Long) {
        val dur = _durationMs.value
        val safe = if (dur > 0L) targetMs.coerceIn(0L, dur) else targetMs.coerceAtLeast(0L)
        _positionMs.value = safe
        pendingSeekMs = safe
        if (isPlayerPrepared && preparedTrackId == _currentTrack.value?.id) {
            runCatching { mediaPlayer.seekTo(safe.toInt()) }
        }
        persistPlaybackSnapshotNow()
    }

    fun seekBySeconds(deltaSeconds: Float) {
        val dur = _durationMs.value
        if (dur <= 0L) return
        val target = (_positionMs.value + (deltaSeconds * 1000f).roundToInt()).coerceIn(0L, dur)
        seekToMs(target)
    }

    fun queuePlayNext(track: LocalAudioTrack) {
        val next = (listOf(track.id) + _playNextQueue.value.filterNot { it == track.id }).take(25)
        _playNextQueue.value = next
        persistPlaybackSnapshotNow()
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        lastPeriodicSaveMs = System.currentTimeMillis()
        progressJob = scope.launch {
            while (isActive && _isPlaying.value) {
                delay(300L)
                if (!_isPlaying.value) break
                val pos = runCatching {
                    if (isPlayerPrepared && mediaPlayer.isPlaying) mediaPlayer.currentPosition.toLong()
                    else _positionMs.value
                }.getOrDefault(_positionMs.value)
                _positionMs.value = pos.coerceAtLeast(0L)

                val now = System.currentTimeMillis()
                if (now - lastPeriodicSaveMs >= 2500L) {
                    lastPeriodicSaveMs = now
                    persistPlaybackSnapshotNow()
                }
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun persistPlaybackSnapshotNow() {
        val active = _currentTrack.value
        val existing = _playbackSnapshot.value
        val trackId = active?.id ?: existing.trackId
        if (trackId <= 0L && existing.title.isBlank()) return

        val pos = if (active != null && isPlayerPrepared && preparedTrackId == active.id) {
            runCatching { mediaPlayer.currentPosition.toLong() }.getOrDefault(_positionMs.value)
        } else {
            _positionMs.value
        }
        val snap = PlaybackSnapshot(
            trackId = trackId,
            trackUri = active?.contentUri?.toString() ?: existing.trackUri,
            title = active?.title ?: existing.title,
            artist = active?.artist ?: existing.artist,
            positionMs = pos.coerceAtLeast(0L),
            durationMs = (_durationMs.value.takeIf { it > 0L } ?: active?.durationMs ?: existing.durationMs),
            playedAtMs = System.currentTimeMillis(),
            playNextIds = _playNextQueue.value,
            isRestoredFromStorage = existing.isRestoredFromStorage && !_isPlaying.value
        )
        _playbackSnapshot.value = snap
        writePlaybackSnapshotAsync(snap)
    }

    // ---- Preferences mutations (all persisted asynchronously on Dispatchers.IO) ----

    fun setAccentColor(color: Color) {
        _prefsState.value = _prefsState.value.copy(accentColor = color)
        saveMainPref { it.putInt("accent_color", color.toArgb()) }
    }

    fun updateSelectedApps(nextSelected: Set<String>, nextStars: Map<String, Int>) {
        val cleaned = nextSelected.toSet()
        val starsCopy = nextStars.toMap()
        _prefsState.value = _prefsState.value.copy(selectedPackages = cleaned, appStars = starsCopy)
        saveMainPref {
            it.putStringSet("selected_packages", cleaned)
            it.putString("app_stars", saveAppStarsMap(starsCopy))
        }
        refreshUsageStatsAsync(force = true)
    }

    fun setSmsTrackingEnabled(enabled: Boolean) {
        _prefsState.value = _prefsState.value.copy(smsTrackingEnabled = enabled)
        saveMainPref { it.putBoolean("sms_tracking_enabled", enabled) }
    }

    fun updateFinanceTotals(received: Float, spent: Float) {
        _prefsState.value = _prefsState.value.copy(monthReceived = received, monthSpent = spent)
        saveMainPref {
            it.putFloat("month_received", received)
            it.putFloat("month_spent", spent)
        }
    }

    fun setMusicSortOption(option: MusicSortOption) {
        if (_prefsState.value.musicSortOption == option) return
        val next = _prefsState.value.copy(musicSortOption = option)
        _prefsState.value = next
        saveMainPref { it.putString("music_sort_option", option.prefKey) }
        recomputeVisibleTracksAsync(_musicState.value.allTracks, next)
    }

    fun toggleHideShortClips(enabled: Boolean) {
        val next = _prefsState.value.copy(hideShortClips = enabled)
        _prefsState.value = next
        saveMainPref { it.putBoolean("hide_short_clips", enabled) }
        recomputeVisibleTracksAsync(_musicState.value.allTracks, next)
    }

    fun hideTrack(track: LocalAudioTrack) {
        // Persist id + URI string fallback ONLY — never delete or modify any file on storage
        val updated = _prefsState.value.hiddenTrackKeys + track.id.toString() + track.contentUri.toString()
        val next = _prefsState.value.copy(hiddenTrackKeys = updated)
        _prefsState.value = next
        _playNextQueue.value = _playNextQueue.value.filterNot { it == track.id }
        saveMainPref { it.putStringSet("hidden_track_ids", updated) }
        recomputeVisibleTracksAsync(_musicState.value.allTracks, next)
    }

    fun restoreTrack(track: LocalAudioTrack) {
        val updated = _prefsState.value.hiddenTrackKeys - track.id.toString() - track.contentUri.toString()
        val next = _prefsState.value.copy(hiddenTrackKeys = updated)
        _prefsState.value = next
        saveMainPref { it.putStringSet("hidden_track_ids", updated) }
        recomputeVisibleTracksAsync(_musicState.value.allTracks, next)
    }

    fun restoreAllHiddenTracks() {
        val next = _prefsState.value.copy(hiddenTrackKeys = emptySet())
        _prefsState.value = next
        saveMainPref { it.putStringSet("hidden_track_ids", emptySet()) }
        recomputeVisibleTracksAsync(_musicState.value.allTracks, next)
    }

    fun toggleFavoriteTrack(track: LocalAudioTrack) {
        val key = track.id.toString()
        val cur = _prefsState.value.favoriteTrackIds
        val updated = if (key in cur) cur - key else cur + key
        _prefsState.value = _prefsState.value.copy(favoriteTrackIds = updated)
        saveMainPref { it.putStringSet("favorite_track_ids", updated) }
    }

    fun togglePlaylistTrack(track: LocalAudioTrack) {
        val key = track.id.toString()
        val cur = _prefsState.value.playlistTrackIds
        val updated = if (key in cur) cur - key else cur + key
        _prefsState.value = _prefsState.value.copy(playlistTrackIds = updated)
        saveMainPref { it.putStringSet("playlist_track_ids", updated) }
    }

    fun addRingtone(name: String) {
        val updated = (_prefsState.value.ringtones + name).distinct()
        _prefsState.value = _prefsState.value.copy(ringtones = updated)
        saveMainPref { it.putStringSet("saved_ringtones", updated.toSet()) }
    }

    fun renameRingtone(oldName: String, newName: String) {
        val updated = _prefsState.value.ringtones.map { if (it == oldName) newName else it }.distinct()
        _prefsState.value = _prefsState.value.copy(ringtones = updated)
        saveMainPref { it.putStringSet("saved_ringtones", updated.toSet()) }
    }

    fun deleteRingtone(name: String) {
        val updated = _prefsState.value.ringtones.filterNot { it == name }
        _prefsState.value = _prefsState.value.copy(ringtones = updated)
        saveMainPref { it.putStringSet("saved_ringtones", updated.toSet()) }
    }

    // ---- Calendar & Alarms mutations ----

    fun addCalendarEvent(dateKey: String, title: String) {
        val entry = CalendarEntry(
            id = UUID.randomUUID().toString(),
            dateKey = dateKey,
            title = title.trim().ifBlank { "Event" },
            isAlarm = false
        )
        val updated = _calendarEntries.value + entry
        _calendarEntries.value = updated
        writeCalendarEntriesAsync(updated)
    }

    fun addCalendarAlarm(dateKey: String, title: String, hour: Int, minute: Int, ringtoneName: String) {
        val reqCode = ((System.currentTimeMillis() and 0x7FFFFFFFL).toInt()).coerceAtLeast(1)
        val entry = CalendarEntry(
            id = UUID.randomUUID().toString(),
            dateKey = dateKey,
            title = title.trim().ifBlank { "Alarm" },
            isAlarm = true,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            ringtoneName = ringtoneName.ifBlank { "Qan Morning" },
            alarmRequestCode = reqCode
        )
        val updated = _calendarEntries.value + entry
        _calendarEntries.value = updated
        writeCalendarEntriesAsync(updated)
        scheduleAlarmSafely(entry)
    }

    fun rescheduleCalendarEntry(entryId: String, targetDateKey: String) {
        val updated = _calendarEntries.value.map { entry ->
            if (entry.id == entryId) {
                val moved = entry.copy(dateKey = targetDateKey)
                if (moved.isAlarm) scheduleAlarmSafely(moved)
                moved
            } else {
                entry
            }
        }
        _calendarEntries.value = updated
        writeCalendarEntriesAsync(updated)
    }

    fun deleteCalendarEntry(entryId: String) {
        val updated = _calendarEntries.value.filterNot { it.id == entryId }
        _calendarEntries.value = updated
        writeCalendarEntriesAsync(updated)
    }

    private fun scheduleAlarmSafely(entry: CalendarEntry) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val parts = entry.dateKey.split("-")
                if (parts.size != 3) return@runCatching
                val cal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, parts[0].toInt())
                    set(Calendar.MONTH, (parts[1].toInt() - 1).coerceIn(0, 11))
                    set(Calendar.DAY_OF_MONTH, parts[2].toInt())
                    set(Calendar.HOUR_OF_DAY, entry.hour)
                    set(Calendar.MINUTE, entry.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cal.timeInMillis > System.currentTimeMillis()) {
                    val matchedTrack = _musicState.value.allTracks.firstOrNull { it.title == entry.ringtoneName }
                    AlarmScheduler.schedule(
                        context = appContext,
                        alarmId = entry.alarmRequestCode,
                        triggerAtMillis = cal.timeInMillis,
                        label = entry.title,
                        ringtoneUri = matchedTrack?.contentUri?.toString()
                    )
                }
            }
        }
    }

    fun release() {
        persistPlaybackSnapshotNow()
        stopProgressTicker()
        runCatching { mediaPlayer.stop() }
        runCatching { mediaPlayer.release() }
        scope.cancel()
    }

    companion object {
        fun isTrackHidden(track: LocalAudioTrack, hiddenKeys: Set<String>): Boolean =
            track.id.toString() in hiddenKeys || track.contentUri.toString() in hiddenKeys

        private fun loadAppStarsMap(raw: String?): Map<String, Int> {
            if (raw.isNullOrBlank()) return emptyMap()
            return raw.split(";")
                .mapNotNull { entry ->
                    val parts = entry.split("=")
                    if (parts.size != 2) return@mapNotNull null
                    val stars = parts[1].toIntOrNull()?.coerceIn(1, 3) ?: return@mapNotNull null
                    parts[0] to stars
                }
                .toMap()
        }

        private fun saveAppStarsMap(stars: Map<String, Int>): String =
            stars.entries.joinToString(";") { "${it.key}=${it.value}" }
    }
}
