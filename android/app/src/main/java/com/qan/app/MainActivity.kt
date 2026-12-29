package com.qan.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.qan.app.system.AlbumArtLoader
import com.qan.app.system.LocalAudioTrack
import com.qan.app.system.MediaAudioScanner
import com.qan.app.system.UsageStatsHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure native Android entry point for Qan (com.qan.app).
 * Strict white-mode UI with edge-to-edge Dot-Matrix Touch Grid + expanding ripple wave,
 * SwiftPieces 7-row Activity Heatmap gated by real Usage Access & starred apps,
 * unclipped Row 3 Half-Circle Vinyl Disc Player (top half visible, 360° = 10s scrubbing),
 * searchable All-Apps Selector with 1-3 stars, and floating Fan Stack overlay (Music & Settings).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    background = Color.White,
                    surface = Color.White,
                    onBackground = Color(0xFF171717),
                    onSurface = Color(0xFF171717)
                )
            ) {
                QanAppRoot()
            }
        }
    }
}

private data class AccentOption(val id: String, val name: String, val color: Color)

private val ACCENT_OPTIONS = listOf(
    AccentOption("red", "Crimson", Color(0xFFEF4444)),
    AccentOption("sky", "Sky", Color(0xFF0EA5E9)),
    AccentOption("violet", "Iris", Color(0xFF7C3AED)),
    AccentOption("emerald", "Mint", Color(0xFF10B981)),
    AccentOption("amber", "Amber", Color(0xFFF59E0B)),
    AccentOption("slate", "Graphite", Color(0xFF334155))
)

private data class DotRipple(val center: Offset, val startedAtMs: Long, val maxRadius: Float)

private data class HeatmapStreaks(
    val currentStreak: Int,
    val longestStreak: Int,
    val activeDays: Int
)

private fun heatmapColor(minutes: Int): Color = when {
    minutes <= 0 -> Color(0xFF38BDF8) // Not opened (0 min): Sky Blue
    minutes <= 60 -> Color(0xFFF1F5F9) // Normal usage (up to ~1h): neutral pale
    minutes <= 120 -> Color(0xFFFCA5A5) // Over 1h
    minutes <= 210 -> Color(0xFFF87171) // 2-3.5h
    minutes < 360 -> Color(0xFFEF4444) // 3.5-6h
    minutes < 480 -> Color(0xFF991B1B) // Heavy >= 6h
    else -> Color(0xFF7F1D1D) // Darkest red swatch
}

private fun computeHeatmapStreaks(days: List<Int>): HeatmapStreaks {
    var activeDays = 0
    var longest = 0
    var running = 0
    for (mins in days) {
        if (mins > 0) activeDays++
        if (mins <= 60) {
            running++
            if (running > longest) longest = running
        } else {
            running = 0
        }
    }
    var current = 0
    for (i in days.lastIndex downTo 0) {
        if (days[i] <= 60) current++ else break
    }
    return HeatmapStreaks(currentStreak = current, longestStreak = longest, activeDays = activeDays)
}

private fun formatHeatmapDayLabel(daysFromEnd: Int): String {
    if (daysFromEnd == 0) return "Today"
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -daysFromEnd)
    return SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
}

private fun formatDurationSec(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
}

private fun formatMinutes(minutes: Int): String {
    if (minutes <= 0) return "0m"
    val h = minutes / 60
    val m = minutes % 60
    return if (h == 0) "${m}m" else if (m == 0) "${h}h" else "${h}h ${m}m"
}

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

private fun isTrackHidden(track: LocalAudioTrack, hiddenKeys: Set<String>): Boolean =
    track.id.toString() in hiddenKeys || track.contentUri.toString() in hiddenKeys

@Suppress("DEPRECATION")
@Composable
private fun QanAppRoot() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("qan_prefs", Context.MODE_PRIVATE) }

    var accentColor by remember {
        mutableStateOf(Color(prefs.getInt("accent_color", Color(0xFFEF4444).toArgb())))
    }
    var activeTab by remember { mutableStateOf("home") }
    var fanExpanded by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }

    var selectedPackages by remember {
        mutableStateOf(prefs.getStringSet("selected_packages", emptySet()).orEmpty().toSet())
    }
    var appStars by remember {
        mutableStateOf(loadAppStarsMap(prefs.getString("app_stars", "")))
    }
    var smsTrackingEnabled by remember {
        mutableStateOf(prefs.getBoolean("sms_tracking_enabled", false))
    }
    var ringtones by remember {
        val saved = prefs.getStringSet("saved_ringtones", null)
        mutableStateOf(saved?.toList()?.sorted() ?: listOf("Qan Morning"))
    }
    var hasUsageAccess by remember { mutableStateOf(UsageStatsHelper.hasUsageAccess(context)) }
    var usageRefreshTick by remember { mutableIntStateOf(0) }

    // Hidden tracks, short-clip filter (default OFF), favorites, and playlist persistence
    var hiddenTrackKeys by remember {
        mutableStateOf(prefs.getStringSet("hidden_track_ids", emptySet()).orEmpty().toSet())
    }
    var hideShortClips by remember {
        mutableStateOf(prefs.getBoolean("hide_short_clips", false))
    }
    var favoriteTrackIds by remember {
        mutableStateOf(prefs.getStringSet("favorite_track_ids", emptySet()).orEmpty().toSet())
    }
    var playlistTrackIds by remember {
        mutableStateOf(prefs.getStringSet("playlist_track_ids", emptySet()).orEmpty().toSet())
    }
    var playNextTrackId by remember { mutableStateOf<Long?>(null) }
    var artRefreshTick by remember { mutableIntStateOf(0) }

    // Refresh Usage Access, foreground stats, and finance totals whenever returning from system Settings
    var monthReceived by remember { mutableFloatStateOf(prefs.getFloat("month_received", 0f)) }
    var monthSpent by remember { mutableFloatStateOf(prefs.getFloat("month_spent", 0f)) }

    // Real audio tracks via MediaAudioScanner (loaded only when permission granted)
    var allAudioTracks by remember { mutableStateOf(emptyList<LocalAudioTrack>()) }
    var currentTrackIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var vinylRotation by remember { mutableFloatStateOf(0f) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val visibleTracks = remember(allAudioTracks, hiddenTrackKeys, hideShortClips) {
        allAudioTracks.filter { track ->
            !isTrackHidden(track, hiddenTrackKeys) && (!hideShortClips || track.durationMs >= 30_000L)
        }
    }
    val manuallyHiddenTracks = remember(allAudioTracks, hiddenTrackKeys) {
        allAudioTracks.filter { isTrackHidden(it, hiddenTrackKeys) }
    }

    val latestVisibleTracks by rememberUpdatedState(visibleTracks)
    val latestPlayNextId by rememberUpdatedState(playNextTrackId)
    val latestCurrentIdx by rememberUpdatedState(currentTrackIndex)

    LaunchedEffect(visibleTracks.size) {
        if (visibleTracks.isEmpty()) {
            currentTrackIndex = 0
        } else if (currentTrackIndex >= visibleTracks.size) {
            currentTrackIndex = visibleTracks.lastIndex
        }
    }

    val mediaPlayer = remember { MediaPlayer() }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { mediaPlayer.stop() }
            mediaPlayer.release()
        }
    }

    fun scanDeviceMusic(clearArtCache: Boolean = false) {
        if (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) {
            hasAudioPermission = true
            if (clearArtCache) {
                AlbumArtLoader.clearCache()
                artRefreshTick++
            }
            allAudioTracks = runCatching { MediaAudioScanner.scanTracks(context) }.getOrDefault(emptyList())
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = UsageStatsHelper.hasUsageAccess(context)
                usageRefreshTick++
                monthReceived = prefs.getFloat("month_received", 0f)
                monthSpent = prefs.getFloat("month_spent", 0f)
                val grantedNow = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
                if (grantedNow && (!hasAudioPermission || allAudioTracks.isEmpty())) {
                    scanDeviceMusic(clearArtCache = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) scanDeviceMusic()
    }

    val currentTrack = visibleTracks.getOrNull(currentTrackIndex)
    var loadedTrackId by remember { mutableStateOf<Long?>(null) }

    fun loadAndOptionallyPlay(track: LocalAudioTrack?, autoPlay: Boolean) {
        if (track == null) {
            runCatching { mediaPlayer.reset() }
            loadedTrackId = null
            durationMs = 0
            currentPositionMs = 0
            isPlaying = false
            return
        }
        if (loadedTrackId == track.id && durationMs > 0) {
            runCatching {
                if (autoPlay && !mediaPlayer.isPlaying) {
                    mediaPlayer.start()
                    isPlaying = true
                } else if (!autoPlay && mediaPlayer.isPlaying) {
                    mediaPlayer.pause()
                    isPlaying = false
                }
            }
            return
        }
        runCatching {
            mediaPlayer.reset()
            mediaPlayer.setDataSource(context, track.contentUri)
            mediaPlayer.prepare()
            loadedTrackId = track.id
            durationMs = mediaPlayer.duration.coerceAtLeast(track.durationMs.toInt())
            currentPositionMs = 0
            mediaPlayer.setOnCompletionListener {
                val list = latestVisibleTracks
                if (list.isEmpty()) {
                    isPlaying = false
                    return@setOnCompletionListener
                }
                val queuedId = latestPlayNextId
                val queuedIdx = if (queuedId != null) list.indexOfFirst { it.id == queuedId } else -1
                if (queuedIdx >= 0) {
                    playNextTrackId = null
                    currentTrackIndex = queuedIdx
                    loadAndOptionallyPlay(list[queuedIdx], autoPlay = true)
                } else {
                    val nextIdx = (latestCurrentIdx + 1) % list.size
                    currentTrackIndex = nextIdx
                    loadAndOptionallyPlay(list[nextIdx], autoPlay = true)
                }
            }
            if (autoPlay) {
                mediaPlayer.start()
                isPlaying = true
            } else {
                isPlaying = false
            }
        }.onFailure {
            loadedTrackId = null
            isPlaying = false
        }
    }

    LaunchedEffect(currentTrack?.id) {
        if (currentTrack?.id != loadedTrackId) {
            loadAndOptionallyPlay(currentTrack, autoPlay = isPlaying)
        }
    }

    fun togglePlayback() {
        if (currentTrack == null) {
            isPlaying = !isPlaying
            return
        }
        runCatching {
            if (isPlaying) {
                mediaPlayer.pause()
                isPlaying = false
            } else {
                if (mediaPlayer.duration <= 0) {
                    loadAndOptionallyPlay(currentTrack, autoPlay = true)
                } else {
                    mediaPlayer.start()
                    isPlaying = true
                }
            }
        }.onFailure { isPlaying = false }
    }

    fun seekBySeconds(deltaSeconds: Float) {
        if (durationMs <= 0) return
        val target = (currentPositionMs + (deltaSeconds * 1000f).roundToInt()).coerceIn(0, durationMs)
        currentPositionMs = target
        runCatching { mediaPlayer.seekTo(target) }
    }

    fun seekToMs(targetMs: Int) {
        if (durationMs <= 0) return
        val safe = targetMs.coerceIn(0, durationMs)
        currentPositionMs = safe
        runCatching { mediaPlayer.seekTo(safe) }
    }

    fun stepTrack(offset: Int) {
        val list = latestVisibleTracks
        if (list.isEmpty()) return
        if (offset > 0) {
            val queuedId = latestPlayNextId
            val queuedIdx = if (queuedId != null) list.indexOfFirst { it.id == queuedId } else -1
            if (queuedIdx >= 0) {
                playNextTrackId = null
                currentTrackIndex = queuedIdx
                loadAndOptionallyPlay(list[queuedIdx], autoPlay = isPlaying)
                return
            }
        }
        val nextIdx = (latestCurrentIdx + offset + list.size) % list.size
        currentTrackIndex = nextIdx
        loadAndOptionallyPlay(list[nextIdx], autoPlay = isPlaying)
    }

    fun hideTrack(track: LocalAudioTrack) {
        // Persist id + URI string fallback ONLY — never delete or touch any file on storage
        val updated = hiddenTrackKeys + track.id.toString() + track.contentUri.toString()
        hiddenTrackKeys = updated
        prefs.edit().putStringSet("hidden_track_ids", updated).apply()
        if (playNextTrackId == track.id) playNextTrackId = null

        val remaining = allAudioTracks.filter { candidate ->
            !isTrackHidden(candidate, updated) && (!hideShortClips || candidate.durationMs >= 30_000L)
        }
        val wasCurrent = currentTrack?.id == track.id || loadedTrackId == track.id
        if (wasCurrent) {
            if (remaining.isEmpty()) {
                currentTrackIndex = 0
                loadAndOptionallyPlay(null, autoPlay = false)
            } else {
                val safeIdx = currentTrackIndex.coerceIn(0, remaining.lastIndex)
                currentTrackIndex = safeIdx
                loadAndOptionallyPlay(remaining[safeIdx], autoPlay = isPlaying)
            }
        }
    }

    fun restoreTrack(track: LocalAudioTrack) {
        val updated = hiddenTrackKeys - track.id.toString() - track.contentUri.toString()
        hiddenTrackKeys = updated
        prefs.edit().putStringSet("hidden_track_ids", updated).apply()
    }

    fun restoreAllHiddenTracks() {
        hiddenTrackKeys = emptySet()
        prefs.edit().putStringSet("hidden_track_ids", emptySet()).apply()
    }

    // Playback rotation + progress polling (36°/sec = 1 full rotation per 10s)
    LaunchedEffect(isPlaying, currentTrack?.id) {
        while (isPlaying) {
            delay(16L)
            vinylRotation = (vinylRotation + 0.576f) % 36000f
            if (currentTrack != null) {
                runCatching {
                    if (mediaPlayer.isPlaying) {
                        currentPositionMs = mediaPlayer.currentPosition
                    }
                }
            }
        }
    }

    // Touch Grid dot-matrix background pointer & ripple state
    var pointerPos by remember { mutableStateOf<Offset?>(null) }
    var ripples by remember { mutableStateOf(emptyList<DotRipple>()) }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            // Clear any stale cache and reload Music list immediately after permission grant
            scanDeviceMusic(clearArtCache = true)
        }
    }

    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.RECEIVE_SMS] == true ||
            result[Manifest.permission.READ_SMS] == true
        smsTrackingEnabled = granted
        prefs.edit().putBoolean("sms_tracking_enabled", granted).apply()
    }

    // Root full-screen Box: edge-to-edge Dot-Matrix behind system bars
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null) {
                            if (change.pressed) {
                                pointerPos = change.position
                            } else {
                                val release = change.position
                                val maxR = hypot(size.width.toDouble(), size.height.toDouble()).toFloat()
                                ripples = (ripples + DotRipple(release, System.currentTimeMillis(), maxR)).takeLast(4)
                                pointerPos = null
                            }
                        }
                    }
                }
            }
    ) {
        // Full-screen edge-to-edge SwiftPieces Dot-Matrix Touch Grid Background
        DotMatrixTouchGrid(accent = accentColor, pointerPos = pointerPos, ripples = ripples)

        // Foreground active screen with dynamic system-bar & cutout padding
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val boundedWidth = minOf(maxWidth, 560.dp)
            val availableHeight = maxHeight

            when (activeTab) {
                "home" -> HomeContent(
                    boundedWidth = boundedWidth,
                    availableHeight = availableHeight,
                    selectedPackages = selectedPackages,
                    appStars = appStars,
                    hasUsageAccess = hasUsageAccess,
                    usageRefreshTick = usageRefreshTick,
                    monthReceived = monthReceived,
                    monthSpent = monthSpent,
                    currentTrack = currentTrack,
                    artRefreshTick = artRefreshTick,
                    isPlaying = isPlaying,
                    currentPositionMs = currentPositionMs,
                    durationMs = durationMs,
                    vinylRotation = vinylRotation,
                    onRotateVinyl = { delta -> vinylRotation += delta },
                    onTogglePlay = { togglePlayback() },
                    onPrevTrack = { stepTrack(-1) },
                    onNextTrack = { stepTrack(1) },
                    onSeekDelta = { delta -> seekBySeconds(delta) },
                    onChooseApps = { showAppPicker = true },
                    onOpenScreenTime = {
                        usageRefreshTick++
                        activeTab = "screentime"
                    },
                    onGrantUsageAccess = { UsageStatsHelper.openUsageAccessSettings(context) },
                    onOpenFinance = { activeTab = "finance" }
                )

                "screentime" -> ScreenTimeContent(
                    boundedWidth = boundedWidth,
                    selectedPackages = selectedPackages,
                    appStars = appStars,
                    hasUsageAccess = hasUsageAccess,
                    usageRefreshTick = usageRefreshTick,
                    onChooseApps = { showAppPicker = true },
                    onGrantUsageAccess = { UsageStatsHelper.openUsageAccessSettings(context) }
                )

                "calendar" -> CalendarContent(
                    boundedWidth = boundedWidth,
                    ringtones = ringtones
                )

                "finance" -> FinanceContent(
                    boundedWidth = boundedWidth,
                    monthReceived = monthReceived,
                    monthSpent = monthSpent,
                    smsTrackingEnabled = smsTrackingEnabled,
                    onUpdateTotals = { recv, spent ->
                        monthReceived = recv
                        monthSpent = spent
                        prefs.edit()
                            .putFloat("month_received", recv)
                            .putFloat("month_spent", spent)
                            .apply()
                    },
                    onBack = { activeTab = "home" }
                )

                "music" -> MusicPlayerContent(
                    boundedWidth = boundedWidth,
                    accentColor = accentColor,
                    hasAudioPermission = hasAudioPermission,
                    tracks = visibleTracks,
                    hiddenCount = manuallyHiddenTracks.size,
                    favoriteTrackIds = favoriteTrackIds,
                    playlistTrackIds = playlistTrackIds,
                    playNextTrackId = playNextTrackId,
                    artRefreshTick = artRefreshTick,
                    currentTrackIndex = currentTrackIndex,
                    isPlaying = isPlaying,
                    currentPositionMs = currentPositionMs,
                    durationMs = durationMs,
                    onRequestPermissionAndScan = {
                        if (hasAudioPermission) scanDeviceMusic(clearArtCache = true)
                        else audioPermLauncher.launch(audioPermission)
                    },
                    onSelectTrack = { idx ->
                        currentTrackIndex = idx
                        loadAndOptionallyPlay(visibleTracks.getOrNull(idx), autoPlay = true)
                    },
                    onTogglePlay = { togglePlayback() },
                    onPrev = { stepTrack(-1) },
                    onNext = { stepTrack(1) },
                    onSeekToMs = { seekToMs(it) },
                    onPlayNext = { track -> playNextTrackId = track.id },
                    onTogglePlaylist = { track ->
                        val key = track.id.toString()
                        val updated = if (key in playlistTrackIds) playlistTrackIds - key else playlistTrackIds + key
                        playlistTrackIds = updated
                        prefs.edit().putStringSet("playlist_track_ids", updated).apply()
                    },
                    onToggleFavorite = { track ->
                        val key = track.id.toString()
                        val updated = if (key in favoriteTrackIds) favoriteTrackIds - key else favoriteTrackIds + key
                        favoriteTrackIds = updated
                        prefs.edit().putStringSet("favorite_track_ids", updated).apply()
                    },
                    onHideTrack = { track -> hideTrack(track) },
                    onSaveAsRingtone = { title ->
                        val updated = (ringtones + title).distinct()
                        ringtones = updated
                        prefs.edit().putStringSet("saved_ringtones", updated.toSet()).apply()
                    },
                    onManageHiddenTracks = { activeTab = "settings" }
                )

                "settings" -> SettingsContent(
                    boundedWidth = boundedWidth,
                    accentColor = accentColor,
                    selectedAppCount = selectedPackages.size,
                    hasUsageAccess = hasUsageAccess,
                    smsTrackingEnabled = smsTrackingEnabled,
                    ringtones = ringtones,
                    hideShortClips = hideShortClips,
                    hiddenTracks = manuallyHiddenTracks,
                    hiddenKeyCount = hiddenTrackKeys.size,
                    onToggleHideShortClips = { enabled ->
                        hideShortClips = enabled
                        prefs.edit().putBoolean("hide_short_clips", enabled).apply()
                    },
                    onRestoreTrack = { track -> restoreTrack(track) },
                    onRestoreAllHiddenTracks = { restoreAllHiddenTracks() },
                    onChangeAccent = { color ->
                        accentColor = color
                        prefs.edit().putInt("accent_color", color.toArgb()).apply()
                    },
                    onChooseApps = { showAppPicker = true },
                    onOpenUsageAccess = { UsageStatsHelper.openUsageAccessSettings(context) },
                    onToggleSms = { enable ->
                        if (enable) {
                            smsPermLauncher.launch(
                                arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
                            )
                        } else {
                            smsTrackingEnabled = false
                            prefs.edit().putBoolean("sms_tracking_enabled", false).apply()
                        }
                    },
                    onAddRingtone = { name ->
                        val updated = (ringtones + name).distinct()
                        ringtones = updated
                        prefs.edit().putStringSet("saved_ringtones", updated.toSet()).apply()
                    },
                    onRenameRingtone = { oldName, newName ->
                        val updated = ringtones.map { if (it == oldName) newName else it }.distinct()
                        ringtones = updated
                        prefs.edit().putStringSet("saved_ringtones", updated.toSet()).apply()
                    },
                    onDeleteRingtone = { name ->
                        val updated = ringtones.filterNot { it == name }
                        ringtones = updated
                        prefs.edit().putStringSet("saved_ringtones", updated.toSet()).apply()
                    },
                    onPreviewRingtone = {
                        runCatching {
                            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                            RingtoneManager.getRingtone(context, uri)?.play()
                        }
                    }
                )
            }
        }

        // Full-screen root overlay for Floating Bottom Nav + Fan Stack Menu (NEVER clipped)
        FanStackOverlay(
            activeTab = activeTab,
            accentColor = accentColor,
            expanded = fanExpanded,
            onToggleExpanded = { fanExpanded = !fanExpanded },
            onDismiss = { fanExpanded = false },
            onNavigate = { route ->
                fanExpanded = false
                if (route == "home" || route == "screentime") usageRefreshTick++
                activeTab = route
            }
        )

        // Searchable All-Apps Selector Modal with 1-3 Stars
        if (showAppPicker) {
            AppSelectorDialog(
                selectedPackages = selectedPackages,
                appStars = appStars,
                onUpdate = { nextSelected, nextStars ->
                    selectedPackages = nextSelected
                    appStars = nextStars
                    usageRefreshTick++
                    prefs.edit()
                        .putStringSet("selected_packages", nextSelected)
                        .putString("app_stars", saveAppStarsMap(nextStars))
                        .apply()
                },
                onDismiss = {
                    usageRefreshTick++
                    showAppPicker = false
                }
            )
        }
    }
}

@Composable
private fun HomeContent(
    boundedWidth: Dp,
    availableHeight: Dp,
    selectedPackages: Set<String>,
    appStars: Map<String, Int>,
    hasUsageAccess: Boolean,
    usageRefreshTick: Int,
    monthReceived: Float,
    monthSpent: Float,
    currentTrack: LocalAudioTrack?,
    artRefreshTick: Int,
    isPlaying: Boolean,
    currentPositionMs: Int,
    durationMs: Int,
    vinylRotation: Float,
    onRotateVinyl: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSeekDelta: (Float) -> Unit,
    onChooseApps: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onOpenFinance: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Cached labels so Ring Breakdown displays readable app names (Instagram, YouTube, etc.)
    val appLabels = remember(usageRefreshTick) {
        UsageStatsHelper.getInstalledApps(context).associate { it.packageName to it.label }
    }

    // Only query real UsageStatsManager data when apps are selected AND Usage Access is granted
    val targetPackages = remember(selectedPackages, appStars) {
        val starred = appStars.filter { it.value > 0 && it.key in selectedPackages }.keys
        if (starred.isNotEmpty()) starred else selectedPackages
    }
    val dailyMinutes = remember(targetPackages, hasUsageAccess, usageRefreshTick) {
        if (targetPackages.isNotEmpty() && hasUsageAccess) {
            UsageStatsHelper.getStarredAppsHeatmapMinutes(context, targetPackages, 140)
        } else {
            emptyList()
        }
    }
    val todayUsageMap = remember(selectedPackages, hasUsageAccess, usageRefreshTick) {
        if (selectedPackages.isNotEmpty() && hasUsageAccess) {
            UsageStatsHelper.getTodayAppUsageMinutes(context, selectedPackages)
        } else {
            emptyMap()
        }
    }

    // True top half-circle vinyl disc sizing (250–300dp target on phone, capped cleanly on tablets)
    val contentHorizontalPadding = 20.dp
    val usableWidth = (boundedWidth - contentHorizontalPadding * 2).coerceAtLeast(280.dp)
    val maxDiscByWidth = (usableWidth - 88.dp).coerceIn(232.dp, 316.dp)
    val maxDiscByHeight = ((availableHeight - 84.dp) * 0.44f).coerceIn(220.dp, 316.dp)
    val discDiameter = minOf(maxDiscByWidth, maxDiscByHeight)

    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .heightIn(min = availableHeight)
            .padding(horizontal = contentHorizontalPadding)
            .padding(top = 24.dp, bottom = 78.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Row 1 — Activity Heatmap (strict empty state, zero fake data)
        when {
            selectedPackages.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xF2FFFFFF))
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(24.dp))
                        .padding(vertical = 28.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Apps not selected",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Color(0xFF171717)
                    )
                    Button(
                        onClick = onChooseApps,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
                    ) {
                        Text("Choose apps", fontSize = 12.sp, color = Color.White)
                    }
                }
            }

            !hasUsageAccess -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xF2FFFFFF))
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(24.dp))
                        .padding(vertical = 24.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "${selectedPackages.size} apps selected",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Color(0xFF171717)
                    )
                    Text(
                        "Grant Usage Access to display daily activity.",
                        fontSize = 12.sp,
                        color = Color(0xFF737373)
                    )
                    Button(
                        onClick = onGrantUsageAccess,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
                    ) {
                        Text("Grant Usage Access", fontSize = 12.sp, color = Color.White)
                    }
                }
            }

            else -> {
                val streaks = remember(dailyMinutes) { computeHeatmapStreaks(dailyMinutes) }
                var activeTile by remember { mutableIntStateOf(-1) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xF2FFFFFF))
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color(0xFFF3F4F6))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("• Current streak", fontSize = 11.sp, color = Color(0xFF525252))
                            }
                            Text(
                                "${streaks.currentStreak} days",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF171717)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Longest", fontSize = 11.sp, color = Color(0xFF737373))
                                Text(
                                    "${streaks.longestStreak}d",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF171717)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Active", fontSize = 11.sp, color = Color(0xFF737373))
                                Text(
                                    "${streaks.activeDays}d",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF171717)
                                )
                            }
                        }
                    }

                    // Active tile pill callout cleanly separated below header stats
                    if (activeTile in dailyMinutes.indices) {
                        val mins = dailyMinutes[activeTile]
                        val dur = if (mins <= 0) "No activity" else if (mins < 60) "$mins min" else "${mins / 60}h ${mins % 60}m"
                        val dayText = formatHeatmapDayLabel(dailyMinutes.lastIndex - activeTile)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            Box(
                                modifier = Modifier
                                    .shadow(4.dp, RoundedCornerShape(99.dp))
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(99.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "$dayText · $dur",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF171717)
                                )
                            }
                        }
                    }

                    // 7-row rounded square tile grid
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf("Mon", "", "Wed", "", "Fri", "", "").forEach { day ->
                                Text(day, fontSize = 9.sp, color = Color(0xFFA3A3A3), modifier = Modifier.height(12.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                            for (c in 0 until 20) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                                    for (r in 0 until 7) {
                                        val idx = c * 7 + r
                                        val isSelectedTile = activeTile == idx
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(heatmapColor(dailyMinutes.getOrElse(idx) { 0 }))
                                                .then(
                                                    if (isSelectedTile) {
                                                        Modifier.border(1.5.dp, Color(0xFF171717), RoundedCornerShape(3.dp))
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clickable {
                                                    activeTile = idx
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom-right legend: Less -> 5 swatches -> More
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Less", fontSize = 10.sp, color = Color(0xFFA3A3A3))
                        Spacer(Modifier.width(5.dp))
                        listOf(0xFF38BDF8, 0xFFF1F5F9, 0xFFFCA5A5, 0xFFEF4444, 0xFF7F1D1D).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(hex))
                            )
                            Spacer(Modifier.width(3.dp))
                        }
                        Text("More", fontSize = 10.sp, color = Color(0xFFA3A3A3))
                    }
                }
            }
        }

        // Row 2 — SwiftPieces Ring Breakdown Donut Chart (Left) + Money Received/Spent Cards (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedPackages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFF9FAFB))
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                        .clickable { onChooseApps() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Choose apps",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF171717)
                    )
                }
            } else {
                val ringSlices = remember(selectedPackages, todayUsageMap, appLabels) {
                    buildRingSlices(selectedPackages, todayUsageMap, appLabels)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xF5FFFFFF))
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RingBreakdownChart(
                        slices = ringSlices,
                        selectedCount = selectedPackages.size,
                        strokeWidth = 17.dp,
                        onLongPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenScreenTime()
                        },
                        onCenterTap = { onChooseApps() }
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceTile(
                    label = "Money Received",
                    value = "₹${monthReceived.roundToInt()}",
                    onClick = onOpenFinance
                )
                FinanceTile(
                    label = "Money Spent",
                    value = "₹${monthSpent.roundToInt()}",
                    onClick = onOpenFinance
                )
            }
        }

        // Row 3 — True Top Half-Circle Interactive Vinyl Disc Player (no stray line, unclipped semicircle)
        HalfCircleVinylRow(
            discDiameter = discDiameter,
            currentTrack = currentTrack,
            artRefreshTick = artRefreshTick,
            isPlaying = isPlaying,
            vinylRotation = vinylRotation,
            onRotateVinyl = onRotateVinyl,
            onTogglePlay = onTogglePlay,
            onPrev = onPrevTrack,
            onNext = onNextTrack,
            onSeekDelta = onSeekDelta
        )
    }
}

private data class RingSlice(
    val packageName: String,
    val label: String,
    val minutes: Int,
    val color: Color
)

private val RING_PALETTE = listOf(
    Color(0xFFEF4444),
    Color(0xFF38BDF8),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFF7C3AED),
    Color(0xFFF97316),
    Color(0xFF0EA5E9),
    Color(0xFF171717),
    Color(0xFFEC4899),
    Color(0xFF14B8A6)
)

private fun buildRingSlices(
    selectedPackages: Set<String>,
    usageMap: Map<String, Int>,
    appLabels: Map<String, String>
): List<RingSlice> = selectedPackages
    .mapNotNull { pkg ->
        val mins = usageMap[pkg] ?: 0
        if (mins <= 0) return@mapNotNull null
        val label = appLabels[pkg]?.takeIf { it.isNotBlank() } ?: pkg.substringAfterLast('.')
        Triple(pkg, label, mins)
    }
    .sortedByDescending { it.third }
    .mapIndexed { idx, (pkg, label, mins) ->
        RingSlice(
            packageName = pkg,
            label = label,
            minutes = mins,
            color = RING_PALETTE[idx % RING_PALETTE.size]
        )
    }

@Composable
private fun RingBreakdownChart(
    slices: List<RingSlice>,
    selectedCount: Int,
    strokeWidth: Dp,
    onLongPress: (() -> Unit)? = null,
    onCenterTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val totalMinutes = remember(slices) { slices.sumOf { it.minutes } }
    var activeSliceIdx by remember(slices) { mutableIntStateOf(-1) }

    val sliceAngles = remember(slices, totalMinutes) {
        if (totalMinutes <= 0) emptyList()
        else {
            val gapDeg = if (slices.size > 1) minOf(20f, (360f / slices.size) * 0.35f) else 0f
            var cursor = -90f
            slices.map { slice ->
                val rawSweep = (slice.minutes.toFloat() / totalMinutes.toFloat()) * 360f
                val sweep = (rawSweep - gapDeg).coerceAtLeast(1.5f)
                val start = cursor + gapDeg / 2f
                cursor += rawSweep
                start to sweep
            }
        }
    }

    fun pickSliceAt(pos: Offset, size: Size): Int {
        if (sliceAngles.isEmpty()) return -1
        val cx = size.width / 2f
        val cy = size.height / 2f
        var deg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
        deg = (deg + 90f + 360f) % 360f // 0° at top, clockwise
        var acc = 0f
        slices.forEachIndexed { idx, s ->
            val sweep = (s.minutes.toFloat() / totalMinutes.toFloat()) * 360f
            if (deg >= acc && deg <= acc + sweep) return idx
            acc += sweep
        }
        return slices.lastIndex
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(slices, onLongPress, onCenterTap) {
                detectTapGestures(
                    onLongPress = { onLongPress?.invoke() },
                    onTap = { pos ->
                        val dx = pos.x - size.width / 2f
                        val dy = pos.y - size.height / 2f
                        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        val innerRadius = minOf(size.width, size.height) * 0.27f
                        if (dist < innerRadius && onCenterTap != null) {
                            onCenterTap()
                        } else if (slices.isNotEmpty()) {
                            val picked = pickSliceAt(pos, Size(size.width.toFloat(), size.height.toFloat()))
                            if (picked >= 0) {
                                activeSliceIdx = if (activeSliceIdx == picked) -1 else picked
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        } else {
                            onCenterTap?.invoke()
                        }
                    }
                )
            }
            .pointerInput(slices) {
                if (slices.isNotEmpty()) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val picked = pickSliceAt(start, Size(size.width.toFloat(), size.height.toFloat()))
                            if (picked != activeSliceIdx) {
                                activeSliceIdx = picked
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDrag = { change, _ ->
                            val picked = pickSliceAt(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                            if (picked != activeSliceIdx) {
                                activeSliceIdx = picked
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.84f)) {
            val baseStroke = strokeWidth.toPx()
            val inset = baseStroke / 2f + 2f
            val diameter = minOf(size.width, size.height) - inset * 2f
            if (diameter <= 0f) return@Canvas
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            // Always draw neutral light-gray base ring track (stays visible even at 0m!)
            drawArc(
                color = Color(0xFFE5E7EB),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStroke, cap = StrokeCap.Round)
            )

            // Distinct colored rounded-end slices when usage > 0
            if (totalMinutes > 0) {
                sliceAngles.forEachIndexed { idx, (startAngle, sweepAngle) ->
                    val isActive = idx == activeSliceIdx
                    val dimmed = activeSliceIdx >= 0 && !isActive
                    val sliceColor = if (dimmed) slices[idx].color.copy(alpha = 0.30f) else slices[idx].color
                    val stroke = if (isActive) baseStroke + 4f else baseStroke
                    drawArc(
                        color = sliceColor,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Center hole readout (active scrubbed slice OR total duration + app count)
        val activeSlice = slices.getOrNull(activeSliceIdx)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (activeSlice != null) {
                Text(
                    activeSlice.label,
                    fontSize = 11.sp,
                    color = Color(0xFF737373),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    formatMinutes(activeSlice.minutes),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = activeSlice.color
                )
            } else {
                Text(
                    formatMinutes(totalMinutes),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF171717)
                )
                Text(
                    "$selectedCount ${if (selectedCount == 1) "app" else "apps"}",
                    fontSize = 11.sp,
                    color = Color(0xFF737373)
                )
            }
        }
    }
}

@Composable
private fun HalfCircleVinylRow(
    discDiameter: Dp,
    currentTrack: LocalAudioTrack?,
    artRefreshTick: Int,
    isPlaying: Boolean,
    vinylRotation: Float,
    onRotateVinyl: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekDelta: (Float) -> Unit
) {
    val context = LocalContext.current
    val discRadius = discDiameter / 2f
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubDeltaSec by remember { mutableFloatStateOf(0f) }
    var shimmerTrigger by remember { mutableIntStateOf(0) }
    val shimmerOffset = remember { Animatable(-1f) }
    val centerArt by produceState<ImageBitmap?>(
        initialValue = currentTrack?.let { AlbumArtLoader.getCached(it.id) },
        key1 = currentTrack?.id,
        key2 = artRefreshTick
    ) {
        val track = currentTrack
        if (track == null) {
            value = null
        } else if (value == null) {
            value = AlbumArtLoader.load(context, track)
        }
    }

    LaunchedEffect(shimmerTrigger) {
        if (shimmerTrigger > 0) {
            shimmerOffset.snapTo(-1f)
            shimmerOffset.animateTo(2f, animationSpec = tween(durationMillis = 520))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(discRadius + 16.dp)
    ) {
        // Fleeting scrub feedback pill shown only while actively rotating the disc
        if (isScrubbing && abs(scrubDeltaSec) >= 0.05f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(5f)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xE6171717))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                val sign = if (scrubDeltaSec > 0f) "+" else ""
                Text(
                    "$sign${String.format(Locale.US, "%.1f", scrubDeltaSec)}s",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }

        // Far-left Previous button (icon only, aligned near lower half of semicircle)
        IconButton(
            onClick = onPrev,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .zIndex(2f)
                .padding(bottom = 14.dp)
                .size(42.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), CircleShape)
        ) {
            SkipIcon(forward = false, color = Color(0xFF171717), modifier = Modifier.size(18.dp))
        }

        // Far-right Next button (icon only, aligned near lower half of semicircle)
        IconButton(
            onClick = onNext,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .zIndex(2f)
                .padding(bottom = 14.dp)
                .size(42.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), CircleShape)
        ) {
            SkipIcon(forward = true, color = Color(0xFF171717), modifier = Modifier.size(18.dp))
        }

        // Exact top 50% semicircle box: unbounded child prevents Compose from squashing height!
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(discDiameter)
                .height(discRadius)
                .clipToBounds()
        ) {
            Box(
                modifier = Modifier
                    .wrapContentSize(align = Alignment.TopCenter, unbounded = true)
                    .size(discDiameter)
                    .offset(y = 0.dp)
                    .pointerInput(Unit) {
                        detectTapGestures {
                            shimmerTrigger++
                            onTogglePlay()
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                isScrubbing = true
                                scrubDeltaSec = 0f
                                val c = Offset(size.width / 2f, size.height / 2f)
                                lastAngle = Math.toDegrees(
                                    atan2((start.y - c.y).toDouble(), (start.x - c.x).toDouble())
                                ).toFloat()
                            },
                            onDragEnd = { isScrubbing = false },
                            onDragCancel = { isScrubbing = false },
                            onDrag = { change, _ ->
                                change.consume()
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val next = Math.toDegrees(
                                    atan2((change.position.y - c.y).toDouble(), (change.position.x - c.x).toDouble())
                                ).toFloat()
                                var delta = (next - lastAngle) % 360f
                                if (delta > 180f) delta -= 360f
                                if (delta <= -180f) delta += 360f
                                lastAngle = next
                                val seekDelta = (delta / 360f) * 10f // 360° = 10s
                                scrubDeltaSec += seekDelta
                                onRotateVinyl(delta)
                                onSeekDelta(seekDelta)
                            }
                        )
                    }
                    .graphicsLayer { rotationZ = vinylRotation }
                    .clip(CircleShape)
            ) {
                // Full circular vinyl record image filling exact discDiameter x discDiameter
                Image(
                    painter = painterResource(id = R.drawable.vinyl_disc),
                    contentDescription = if (isPlaying) "Pause vinyl" else "Play vinyl",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Circular center album-art cover (real song cover art or music-note placeholder)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(discDiameter * 0.36f)
                        .clip(CircleShape)
                        .background(Color(0xFF1F2937))
                        .border(2.5.dp, Color(0xFF111827), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = centerArt
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = currentTrack?.title ?: "Album art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        MusicNoteIcon(
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = discDiameter * 0.052f)
                                .size(discDiameter * 0.095f)
                        )
                    }
                    // Center spindle hole at exact equator
                    Box(
                        modifier = Modifier
                            .size(discDiameter * 0.036f)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, Color(0xFF111827), CircleShape)
                    )
                }

                // Linear gradient shimmer feedback triggered on play/pause tap
                if (shimmerOffset.value in -0.95f..1.95f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val startX = size.width * shimmerOffset.value
                        val bandW = size.width * 0.42f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.30f),
                                    Color.Transparent
                                ),
                                start = Offset(startX, 0f),
                                end = Offset(startX + bandW, size.height)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FanStackOverlay(
    activeTab: String,
    accentColor: Color,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val expandProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "fanExpand"
    )
    val toggleRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "fanRotate"
    )
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(10f)
    ) {
        // Subtle dismiss-on-outside-tap backdrop so menu never gets stuck open
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x16000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // Floating Bottom Navigation + Expanded Music & Settings Fan Stack
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(bottom = 16.dp, start = 20.dp, end = 20.dp)
        ) {
            // Expanded Music & Settings pills anchored outside the 4-button Row so nav never shifts
            if (expandProgress > 0.01f) {
                val musicY = with(density) { (-66.dp * expandProgress).roundToPx() }
                val settingsY = with(density) { (-118.dp * expandProgress).roundToPx() }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset { IntOffset(x = 0, y = musicY) }
                        .alpha(expandProgress)
                        .scale(0.75f + 0.25f * expandProgress)
                        .shadow(8.dp, RoundedCornerShape(99.dp))
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (activeTab == "music") accentColor else Color.White)
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(99.dp))
                        .clickable { onNavigate("music") }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MusicNoteIcon(
                        color = if (activeTab == "music") Color.White else Color(0xFF171717),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Music",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeTab == "music") Color.White else Color(0xFF171717),
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset { IntOffset(x = 0, y = settingsY) }
                        .alpha(expandProgress)
                        .scale(0.75f + 0.25f * expandProgress)
                        .shadow(8.dp, RoundedCornerShape(99.dp))
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (activeTab == "settings") accentColor else Color.White)
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(99.dp))
                        .clickable { onNavigate("settings") }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = if (activeTab == "settings") Color.White else Color(0xFF171717),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Settings",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeTab == "settings") Color.White else Color(0xFF171717),
                        maxLines = 1
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavCircleButton(
                    active = activeTab == "home" || activeTab == "finance",
                    onClick = { onNavigate("home") }
                ) { tint ->
                    Icon(Icons.Default.Home, contentDescription = "Home", tint = tint, modifier = Modifier.size(20.dp))
                }

                NavCircleButton(
                    active = activeTab == "screentime",
                    onClick = { onNavigate("screentime") }
                ) { tint ->
                    Canvas(modifier = Modifier.size(19.dp)) {
                        drawArc(
                            color = tint,
                            startAngle = -90f,
                            sweepAngle = 240f,
                            useCenter = false,
                            style = Stroke(width = 3.6f, cap = StrokeCap.Round)
                        )
                    }
                }

                NavCircleButton(
                    active = activeTab == "calendar",
                    onClick = { onNavigate("calendar") }
                ) { tint ->
                    Icon(Icons.Default.DateRange, contentDescription = "Calendar", tint = tint, modifier = Modifier.size(19.dp))
                }

                // 4th trigger button (+ rotates to ×, red ↔ black)
                IconButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier
                        .size(50.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(if (expanded) Color(0xFF171717) else accentColor)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = if (expanded) "Close menu" else "More",
                        tint = Color.White,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(toggleRotation)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavCircleButton(
    active: Boolean,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val bg = if (active) Color(0xFF171717) else Color(0xEBFFFFFF)
    val fg = if (active) Color.White else Color(0xFF262626)
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (active) Color(0xFF171717) else Color(0xFFE5E5E5), CircleShape)
    ) {
        content(fg)
    }
}

@Composable
private fun AppSelectorDialog(
    selectedPackages: Set<String>,
    appStars: Map<String, Int>,
    onUpdate: (Set<String>, Map<String, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val installedApps = remember { UsageStatsHelper.getInstalledApps(context) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(installedApps, query, selectedPackages, appStars) {
        installedApps
            .filter {
                query.isBlank() ||
                    it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<com.qan.app.system.InstalledAppInfo> { appStars[it.packageName] ?: 0 }
                    .thenByDescending { it.packageName in selectedPackages }
                    .thenBy { it.label.lowercase() }
            )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Choose apps", fontWeight = FontWeight.SemiBold, color = Color(0xFF171717)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        "No apps match \"$query\".",
                        fontSize = 13.sp,
                        color = Color(0xFF737373),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            val isSelected = app.packageName in selectedPackages
                            val stars = appStars[app.packageName] ?: 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color(0xFFF3F4F6) else Color.White)
                                    .clickable {
                                        val nextSelected = if (isSelected) selectedPackages - app.packageName else selectedPackages + app.packageName
                                        val nextStars = if (isSelected) appStars - app.packageName else appStars
                                        onUpdate(nextSelected, nextStars)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isSelected) Color(0xFF171717) else Color(0xFFE5E5E5)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            app.label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF171717),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            app.packageName,
                                            fontSize = 10.sp,
                                            color = Color(0xFF737373),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (level in 1..3) {
                                        Text(
                                            text = if (level <= stars) "★" else "☆",
                                            fontSize = 18.sp,
                                            color = if (level <= stars) Color(0xFFF59E0B) else Color(0xFFD4D4D8),
                                            modifier = Modifier
                                                .clickable {
                                                    val next = if (stars == level) 0 else level
                                                    val nextStars = if (next == 0) appStars - app.packageName else appStars + (app.packageName to next)
                                                    val nextSelected = if (next > 0) selectedPackages + app.packageName else selectedPackages
                                                    onUpdate(nextSelected, nextStars)
                                                }
                                                .padding(horizontal = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    "${selectedPackages.size} selected · ${appStars.count { it.value > 0 }} starred",
                    fontSize = 11.sp,
                    color = Color(0xFF737373)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = Color(0xFF171717), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun TrackArtwork(
    track: LocalAudioTrack?,
    artRefreshTick: Int,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp
) {
    val context = LocalContext.current
    val art by produceState<ImageBitmap?>(
        initialValue = track?.let { AlbumArtLoader.getCached(it.id) },
        key1 = track?.id,
        key2 = artRefreshTick
    ) {
        if (track == null) {
            value = null
        } else if (value == null) {
            value = AlbumArtLoader.load(context, track)
        }
    }

    Box(
        modifier = modifier.background(Color(0xFF171717)),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = art
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = track?.title ?: "Album art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MusicNoteIcon(color = Color.White, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
private fun MusicPlayerContent(
    boundedWidth: Dp,
    accentColor: Color,
    hasAudioPermission: Boolean,
    tracks: List<LocalAudioTrack>,
    hiddenCount: Int,
    favoriteTrackIds: Set<String>,
    playlistTrackIds: Set<String>,
    playNextTrackId: Long?,
    artRefreshTick: Int,
    currentTrackIndex: Int,
    isPlaying: Boolean,
    currentPositionMs: Int,
    durationMs: Int,
    onRequestPermissionAndScan: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekToMs: (Int) -> Unit,
    onPlayNext: (LocalAudioTrack) -> Unit,
    onTogglePlaylist: (LocalAudioTrack) -> Unit,
    onToggleFavorite: (LocalAudioTrack) -> Unit,
    onHideTrack: (LocalAudioTrack) -> Unit,
    onSaveAsRingtone: (String) -> Unit,
    onManageHiddenTracks: () -> Unit
) {
    val activeTrack = tracks.getOrNull(currentTrackIndex)
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Music", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))

        if (!hasAudioPermission) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Scan local music", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
                Text(
                    "Allow audio access to play songs from your device.",
                    fontSize = 12.sp,
                    color = Color(0xFF737373)
                )
                Button(
                    onClick = onRequestPermissionAndScan,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
                ) {
                    Text("Allow & Scan", color = Color.White, fontSize = 12.sp)
                }
            }
        } else {
            // Active Track Card (Now Playing)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TrackArtwork(
                        track = activeTrack,
                        artRefreshTick = artRefreshTick,
                        iconSize = 22.dp,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            activeTrack?.title ?: "No songs found",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF171717),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            activeTrack?.artist ?: "Add music files to your device",
                            fontSize = 12.sp,
                            color = Color(0xFF737373),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Slider(
                    value = if (durationMs > 0) currentPositionMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f,
                    onValueChange = { onSeekToMs(it.roundToInt()) },
                    valueRange = 0f..(durationMs.coerceAtLeast(1).toFloat()),
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color(0xFFE5E5E5)
                    )
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDurationSec(currentPositionMs / 1000), fontSize = 11.sp, color = Color(0xFF737373))
                    Text(formatDurationSec(durationMs / 1000), fontSize = 11.sp, color = Color(0xFF737373))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrev) {
                        SkipIcon(forward = false, color = Color(0xFF171717), modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF171717))
                    ) {
                        if (isPlaying) {
                            PauseIcon(color = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    IconButton(onClick = onNext) {
                        SkipIcon(forward = true, color = Color(0xFF171717), modifier = Modifier.size(20.dp))
                    }
                }

                if (activeTrack != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onSaveAsRingtone(activeTrack.title) }) {
                            Text("Save as alarm tone", fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Track Library with 44.dp rounded album-art thumbnails & expanded 3-dot menu
            if (tracks.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xF5FFFFFF))
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                        .padding(vertical = 6.dp)
                ) {
                    tracks.forEachIndexed { idx, track ->
                        val active = idx == currentTrackIndex
                        val isFav = track.id.toString() in favoriteTrackIds
                        val inPlaylist = track.id.toString() in playlistTrackIds
                        val isQueuedNext = playNextTrackId == track.id
                        var menuExpanded by remember(track.id) { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTrack(idx) }
                                .background(if (active) Color(0xFFF3F4F6) else Color.Transparent)
                                .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                track = track,
                                artRefreshTick = artRefreshTick,
                                iconSize = 18.dp,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.title + if (isFav) " ★" else "",
                                    fontSize = 14.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = Color(0xFF171717),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    buildString {
                                        append(track.artist)
                                        if (isQueuedNext) append(" · Next")
                                        else if (inPlaylist) append(" · Playlist")
                                    },
                                    fontSize = 11.sp,
                                    color = Color(0xFF737373),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                formatDurationSec((track.durationMs / 1000L).toInt()),
                                fontSize = 11.sp,
                                color = Color(0xFF737373)
                            )
                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    MoreDotsIcon(
                                        color = Color(0xFF525252),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Play Next", fontSize = 13.sp, color = Color(0xFF171717)) },
                                        onClick = {
                                            menuExpanded = false
                                            onPlayNext(track)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (inPlaylist) "Remove from Playlist" else "Add to Playlist",
                                                fontSize = 13.sp,
                                                color = Color(0xFF171717)
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onTogglePlaylist(track)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Set as Ringtone", fontSize = 13.sp, color = Color(0xFF171717)) },
                                        onClick = {
                                            menuExpanded = false
                                            onSaveAsRingtone(track.title)
                                        }
                                    )
                                    HorizontalDivider(color = Color(0xFFF3F4F6))
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (isFav) "Remove from Favorites" else "Favorite",
                                                fontSize = 13.sp,
                                                color = Color(0xFF171717)
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onToggleFavorite(track)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Do not show in app (Hide)",
                                                fontSize = 13.sp,
                                                color = Color(0xFFEF4444)
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onHideTrack(track)
                                        }
                                    )
                                }
                            }
                        }
                        if (idx < tracks.lastIndex) {
                            HorizontalDivider(color = Color(0xFFF3F4F6))
                        }
                    }
                }
            }

            // Small link at bottom of Music screen to manage hidden tracks in Settings
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onManageHiddenTracks) {
                    Text(
                        if (hiddenCount > 0) "Manage hidden tracks ($hiddenCount)" else "Manage hidden tracks",
                        fontSize = 12.sp,
                        color = Color(0xFF737373)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsContent(
    boundedWidth: Dp,
    accentColor: Color,
    selectedAppCount: Int,
    hasUsageAccess: Boolean,
    smsTrackingEnabled: Boolean,
    ringtones: List<String>,
    hideShortClips: Boolean,
    hiddenTracks: List<LocalAudioTrack>,
    hiddenKeyCount: Int,
    onToggleHideShortClips: (Boolean) -> Unit,
    onRestoreTrack: (LocalAudioTrack) -> Unit,
    onRestoreAllHiddenTracks: () -> Unit,
    onChangeAccent: (Color) -> Unit,
    onChooseApps: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onToggleSms: (Boolean) -> Unit,
    onAddRingtone: (String) -> Unit,
    onRenameRingtone: (String, String) -> Unit,
    onDeleteRingtone: (String) -> Unit,
    onPreviewRingtone: () -> Unit
) {
    var newTone by remember { mutableStateOf("") }
    var editingTone by remember { mutableStateOf<String?>(null) }
    var editingValue by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
            Text("Hold for Shortcuts", fontSize = 12.sp, color = Color(0xFF737373))
        }

        // Touch Grid Dot Accent Color Palette (live-updates background dots immediately)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text("Touch Grid Accent", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
                Text("Live-updates the dot-matrix ripple color.", fontSize = 12.sp, color = Color(0xFF737373))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ACCENT_OPTIONS.forEach { opt ->
                    val selected = opt.color.toArgb() == accentColor.toArgb()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color(0xFF171717) else Color(0xFFE5E5E5),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onChangeAccent(opt.color) }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(opt.color),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(opt.name, fontSize = 10.sp, color = Color(0xFF525252))
                    }
                }
            }
        }

        // Screen Time Apps Shortcut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Screen Time Apps", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
                Text(
                    if (hasUsageAccess) "$selectedAppCount selected · Usage Access enabled"
                    else "$selectedAppCount selected · Usage Access off",
                    fontSize = 12.sp,
                    color = Color(0xFF737373)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!hasUsageAccess) {
                    OutlinedButton(onClick = onOpenUsageAccess) {
                        Text("Access", fontSize = 12.sp, color = Color(0xFF171717))
                    }
                }
                Button(
                    onClick = onChooseApps,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
                ) {
                    Text("Edit apps", fontSize = 12.sp, color = Color.White)
                }
            }
        }

        // Hidden tracks & audio filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hidden tracks & audio filters", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
                    Text("Files stay safely on your phone storage.", fontSize = 12.sp, color = Color(0xFF737373))
                }
                if (hiddenTracks.isNotEmpty() || hiddenKeyCount > 0) {
                    TextButton(onClick = onRestoreAllHiddenTracks) {
                        Text("Restore all", fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Hide short clips (under 30s)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF171717))
                    Text("Filters clips shorter than 30 seconds without deleting them.", fontSize = 11.sp, color = Color(0xFF737373))
                }
                Switch(
                    checked = hideShortClips,
                    onCheckedChange = onToggleHideShortClips,
                    colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF171717))
                )
            }

            HorizontalDivider(color = Color(0xFFF3F4F6))

            if (hiddenTracks.isEmpty()) {
                Text(
                    if (hiddenKeyCount > 0) "Hidden tracks will appear here once audio permission is enabled."
                    else "No hidden songs.",
                    fontSize = 12.sp,
                    color = Color(0xFF737373)
                )
            } else {
                hiddenTracks.forEachIndexed { idx, track ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                track.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF171717),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${track.artist} · ${formatDurationSec((track.durationMs / 1000L).toInt())}",
                                fontSize = 11.sp,
                                color = Color(0xFF737373),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(onClick = { onRestoreTrack(track) }) {
                            Text("Restore", fontSize = 11.sp, color = Color(0xFF171717))
                        }
                    }
                    if (idx < hiddenTracks.lastIndex) {
                        HorizontalDivider(color = Color(0xFFF3F4F6))
                    }
                }
            }
        }

        // Local SMS Finance Tracking Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Local SMS Finance Tracking", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
                Text("Parses bank & UPI SMS strictly on-device when enabled.", fontSize = 12.sp, color = Color(0xFF737373))
            }
            Switch(
                checked = smsTrackingEnabled,
                onCheckedChange = onToggleSms,
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF171717))
            )
        }

        // Alarm Ringtone Manager
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Alarm Ringtones", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newTone,
                    onValueChange = { newTone = it },
                    placeholder = { Text("New ringtone name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newTone.isNotBlank()) {
                            onAddRingtone(newTone.trim())
                            newTone = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
                ) {
                    Text("Add", fontSize = 12.sp, color = Color.White)
                }
            }
            ringtones.forEach { tone ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (editingTone == tone) {
                        OutlinedTextField(
                            value = editingValue,
                            onValueChange = { editingValue = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (editingValue.isNotBlank()) onRenameRingtone(tone, editingValue.trim())
                            editingTone = null
                        }) {
                            Icon(Icons.Default.Check, contentDescription = "Save name", tint = Color(0xFF171717))
                        }
                    } else {
                        Text(tone, fontSize = 13.sp, color = Color(0xFF171717), modifier = Modifier.weight(1f))
                        Row {
                            IconButton(onClick = onPreviewRingtone) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Preview", tint = Color(0xFF525252), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                editingTone = tone
                                editingValue = tone
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename", tint = Color(0xFF525252), modifier = Modifier.size(16.dp))
                            }
                            if (ringtones.size > 1) {
                                IconButton(onClick = { onDeleteRingtone(tone) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenTimeContent(
    boundedWidth: Dp,
    selectedPackages: Set<String>,
    appStars: Map<String, Int>,
    hasUsageAccess: Boolean,
    usageRefreshTick: Int,
    onChooseApps: () -> Unit,
    onGrantUsageAccess: () -> Unit
) {
    val context = LocalContext.current
    var showLast24h by remember { mutableStateOf(false) }

    val appLabels = remember(usageRefreshTick) {
        UsageStatsHelper.getInstalledApps(context).associate { it.packageName to it.label }
    }
    val usageMap = remember(selectedPackages, hasUsageAccess, usageRefreshTick, showLast24h) {
        if (hasUsageAccess && selectedPackages.isNotEmpty()) {
            if (showLast24h) UsageStatsHelper.getLast24HoursAppUsageMinutes(context, selectedPackages)
            else UsageStatsHelper.getTodayAppUsageMinutes(context, selectedPackages)
        } else {
            emptyMap()
        }
    }
    val ringSlices = remember(selectedPackages, usageMap, appLabels) {
        buildRingSlices(selectedPackages, usageMap, appLabels)
    }

    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Screen Time", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
            Button(
                onClick = onChooseApps,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
            ) {
                Text("Choose apps", fontSize = 12.sp, color = Color.White)
            }
        }

        if (!hasUsageAccess) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Usage Access needed", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
                Text("Enable Usage Access in Android Settings to measure screen time.", fontSize = 12.sp, color = Color(0xFF737373))
                Button(
                    onClick = onGrantUsageAccess,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
                ) {
                    Text("Grant Usage Access", fontSize = 12.sp, color = Color.White)
                }
            }
        } else {
            // Today vs Last 24h fallback toggle (handy right after midnight)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val todayActive = !showLast24h
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (todayActive) Color(0xFF171717) else Color(0xFFF3F4F6))
                        .clickable { showLast24h = false }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text("Today", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (todayActive) Color.White else Color(0xFF525252))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (!todayActive) Color(0xFF171717) else Color(0xFFF3F4F6))
                        .clickable { showLast24h = true }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text("Last 24h", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (!todayActive) Color.White else Color(0xFF525252))
                }
            }

            // Ring Breakdown donut chart matching Home Row 2
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(24.dp))
                    .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                RingBreakdownChart(
                    slices = ringSlices,
                    selectedCount = selectedPackages.size,
                    strokeWidth = 20.dp,
                    modifier = Modifier.size(212.dp)
                )
            }

            // Vertical app usage list
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val sortedPkgs = selectedPackages.sortedByDescending { usageMap[it] ?: 0 }
                if (sortedPkgs.isEmpty()) {
                    Text("No apps selected yet.", fontSize = 13.sp, color = Color(0xFF737373))
                } else {
                    sortedPkgs.forEachIndexed { idx, pkg ->
                        val mins = usageMap[pkg] ?: 0
                        val stars = appStars[pkg] ?: 0
                        val label = appLabels[pkg]?.takeIf { it.isNotBlank() } ?: pkg.substringAfterLast('.')
                        val dotColor = ringSlices.firstOrNull { it.packageName == pkg }?.color ?: Color(0xFFD4D4D8)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    label + if (stars > 0) " " + "★".repeat(stars) else "",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF171717),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                formatMinutes(mins),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF525252)
                            )
                        }
                        if (idx < sortedPkgs.lastIndex) {
                            HorizontalDivider(color = Color(0xFFF3F4F6))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarContent(boundedWidth: Dp, ringtones: List<String>) {
    val todayLabel = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Calendar.getInstance().time)
    }
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Calendar & Alarms", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(todayLabel, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
            Text(
                "Saved alarm tones: ${ringtones.joinToString(", ")}",
                fontSize = 12.sp,
                color = Color(0xFF737373)
            )
        }
    }
}

@Composable
private fun FinanceContent(
    boundedWidth: Dp,
    monthReceived: Float,
    monthSpent: Float,
    smsTrackingEnabled: Boolean,
    onUpdateTotals: (Float, Float) -> Unit,
    onBack: () -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Monthly Finance", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
            TextButton(onClick = onBack) { Text("Done", color = Color(0xFF171717)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f)) {
                FinanceTile("Received", "₹${monthReceived.roundToInt()}") {}
            }
            Box(modifier = Modifier.weight(1f)) {
                FinanceTile("Spent", "₹${monthSpent.roundToInt()}") {}
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF5FFFFFF))
                .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (smsTrackingEnabled) "On-device SMS tracking is enabled." else "Manual entry (SMS tracking off in Settings).",
                fontSize = 12.sp,
                color = Color(0xFF737373)
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                placeholder = { Text("Enter amount (₹)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val v = amountText.toFloatOrNull() ?: return@Button
                        if (v > 0f) {
                            onUpdateTotals(monthReceived + v, monthSpent)
                            amountText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
                ) { Text("+ Received", color = Color.White, fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        val v = amountText.toFloatOrNull() ?: return@OutlinedButton
                        if (v > 0f) {
                            onUpdateTotals(monthReceived, monthSpent + v)
                            amountText = ""
                        }
                    }
                ) { Text("+ Spent", color = Color(0xFF171717), fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun DotMatrixTouchGrid(accent: Color, pointerPos: Offset?, ripples: List<DotRipple>) {
    var frameMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(pointerPos, ripples) {
        while (pointerPos != null || ripples.any { (System.currentTimeMillis() - it.startedAtMs) < 2200L }) {
            frameMs = System.currentTimeMillis()
            delay(16L)
        }
    }

    val restColor = Color(0xFFD4D4D8)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val spacing = 24.dp.toPx()
        val baseRadius = 1.6.dp.toPx()
        val extraRadius = 4.0.dp.toPx()
        val touchRadius = 112.dp.toPx()
        val waveSpeedPxPerSec = 520.dp.toPx()
        val waveBand = 66.dp.toPx()

        var y = spacing / 2f
        while (y < size.height) {
            var x = spacing / 2f
            while (x < size.width) {
                val p = Offset(x, y)
                var energy = 0f

                if (pointerPos != null) {
                    val dist = hypot((x - pointerPos.x).toDouble(), (y - pointerPos.y).toDouble()).toFloat()
                    if (dist < touchRadius) {
                        val t = 1f - dist / touchRadius
                        energy = maxOf(energy, t * t * (3f - 2f * t))
                    }
                }

                for (rp in ripples) {
                    val waveRadius = ((frameMs - rp.startedAtMs) / 1000f) * waveSpeedPxPerSec
                    if (waveRadius < rp.maxRadius + waveBand) {
                        val dist = hypot((x - rp.center.x).toDouble(), (y - rp.center.y).toDouble()).toFloat()
                        val bandDist = abs(dist - waveRadius)
                        if (bandDist < waveBand) {
                            val fade = (1f - (waveRadius / rp.maxRadius).coerceIn(0f, 1f))
                            val shape = cos((bandDist / waveBand) * (Math.PI / 2.0)).toFloat()
                            energy = maxOf(energy, shape * shape * fade)
                        }
                    }
                }

                val r = baseRadius + energy * extraRadius
                val dotColor = Color(
                    red = restColor.red + (accent.red - restColor.red) * energy,
                    green = restColor.green + (accent.green - restColor.green) * energy,
                    blue = restColor.blue + (accent.blue - restColor.blue) * energy,
                    alpha = 1f
                )
                drawCircle(color = dotColor, radius = r, center = p)
                x += spacing
            }
            y += spacing
        }
    }
}

@Composable
private fun FinanceTile(label: String, value: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFF3F4F6))
            .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = Color(0xFF525252))
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
    }
}

/** Lightweight Canvas vector icons (keeps APK lean with material-icons-core only). */
@Composable
private fun SkipIcon(forward: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (forward) {
                moveTo(w * 0.16f, h * 0.18f)
                lineTo(w * 0.68f, h * 0.50f)
                lineTo(w * 0.16f, h * 0.82f)
                close()
            } else {
                moveTo(w * 0.84f, h * 0.18f)
                lineTo(w * 0.32f, h * 0.50f)
                lineTo(w * 0.84f, h * 0.82f)
                close()
            }
        }
        drawPath(path, color = color, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
        val barX = if (forward) w * 0.82f else w * 0.18f
        drawLine(
            color = color,
            start = Offset(barX, h * 0.20f),
            end = Offset(barX, h * 0.80f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun PauseIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val barW = size.width * 0.24f
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.16f, size.height * 0.12f),
            size = Size(barW, size.height * 0.76f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.60f, size.height * 0.12f),
            size = Size(barW, size.height * 0.76f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
}

@Composable
private fun MoreDotsIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val r = size.minDimension * 0.11f
        drawCircle(color = color, radius = r, center = Offset(cx, size.height * 0.22f))
        drawCircle(color = color, radius = r, center = Offset(cx, size.height * 0.50f))
        drawCircle(color = color, radius = r, center = Offset(cx, size.height * 0.78f))
    }
}

@Composable
private fun MusicNoteIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stemX = w * 0.58f
        drawLine(
            color = color,
            start = Offset(stemX, h * 0.18f),
            end = Offset(stemX, h * 0.72f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )
        val flag = Path().apply {
            moveTo(stemX, h * 0.18f)
            lineTo(w * 0.86f, h * 0.30f)
        }
        drawPath(flag, color = color, style = Stroke(width = w * 0.10f, cap = StrokeCap.Round))
        drawOval(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.58f),
            size = Size(w * 0.44f, h * 0.30f)
        )
    }
}
