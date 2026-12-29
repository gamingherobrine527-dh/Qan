package com.qan.app

import android.Manifest
import android.content.Context
import android.graphics.Color as AndroidColor
import android.media.RingtoneManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.qan.app.system.AlbumArtLoader
import com.qan.app.system.CalendarEntry
import com.qan.app.system.InstalledAppInfo
import com.qan.app.system.LocalAudioTrack
import com.qan.app.system.MusicSortOption
import com.qan.app.system.PlaybackSnapshot
import com.qan.app.system.QanStateHolder
import com.qan.app.system.TouchGridState
import com.qan.app.system.UsageCacheState
import com.qan.app.system.UsageStatsHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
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
 * Zero blocking I/O on the main thread: all SharedPreferences, MediaStore, UsageStatsManager,
 * PackageManager, sorting/filtering, calendar JSON, and MediaPlayer.prepareAsync() live in
 * QanStateHolder on background dispatchers.
 */
class MainActivity : ComponentActivity() {
    private lateinit var stateHolder: QanStateHolder

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        stateHolder = QanStateHolder(applicationContext)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    background = Color.White,
                    surface = Color.White,
                    onBackground = Color(0xFF171717),
                    onSurface = Color(0xFF171717)
                )
            ) {
                QanAppRoot(
                    stateHolder = stateHolder,
                    onFinishApp = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::stateHolder.isInitialized) stateHolder.onResume()
    }

    override fun onPause() {
        if (::stateHolder.isInitialized) stateHolder.onPauseOrStop()
        super.onPause()
    }

    override fun onStop() {
        if (::stateHolder.isInitialized) stateHolder.onPauseOrStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::stateHolder.isInitialized) stateHolder.release()
        super.onDestroy()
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

/**
 * Counts consecutive active days (minutes > 0) ending today, or ending yesterday
 * if today has not yet crossed the active threshold.
 */
private fun computeHeatmapStreaks(days: List<Int>): HeatmapStreaks {
    var activeDays = 0
    var longest = 0
    var running = 0
    for (mins in days) {
        if (mins > 0) {
            activeDays++
            running++
            if (running > longest) longest = running
        } else {
            running = 0
        }
    }
    var current = 0
    if (days.isNotEmpty()) {
        val startIdx = when {
            days.last() > 0 -> days.lastIndex
            days.size >= 2 && days[days.lastIndex - 1] > 0 -> days.lastIndex - 1
            else -> -1
        }
        if (startIdx >= 0) {
            for (i in startIdx downTo 0) {
                if (days[i] > 0) current++ else break
            }
        }
    }
    return HeatmapStreaks(currentStreak = current, longestStreak = longest, activeDays = activeDays)
}

private fun formatHeatmapDayLabel(daysFromEnd: Int): String {
    if (daysFromEnd == 0) return "Today"
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -daysFromEnd)
    return SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
}

/** Formats durations cleanly: H:MM:SS for >= 60 minutes, M:SS otherwise. */
private fun formatDurationMs(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    } else {
        "$m:${s.toString().padStart(2, '0')}"
    }
}

private fun formatMinutes(minutes: Int): String {
    if (minutes <= 0) return "0m"
    val h = minutes / 60
    val m = minutes % 60
    return if (h == 0) "${m}m" else if (m == 0) "${h}h" else "${h}h ${m}m"
}

private fun formatDateKey(cal: Calendar): String {
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return "${y}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

private fun formatAlarmTime(hour24: Int, minute: Int): String {
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "$h12:${minute.toString().padStart(2, '0')} $amPm"
}

private fun dateKeyToPrettyLabel(dateKey: String): String = runCatching {
    val parts = dateKey.split("-")
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, parts[0].toInt())
        set(Calendar.MONTH, parts[1].toInt() - 1)
        set(Calendar.DAY_OF_MONTH, parts[2].toInt())
    }
    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
}.getOrDefault(dateKey)

@Composable
private fun QanAppRoot(
    stateHolder: QanStateHolder,
    onFinishApp: () -> Unit
) {
    val context = LocalContext.current
    val prefsState by stateHolder.prefsState.collectAsState()
    val usageState by stateHolder.usageState.collectAsState()
    val musicState by stateHolder.musicState.collectAsState()
    val calendarEntries by stateHolder.calendarEntries.collectAsState()
    val playbackSnapshot by stateHolder.playbackSnapshot.collectAsState()
    val currentTrack by stateHolder.currentTrack.collectAsState()
    val isPlaying by stateHolder.isPlaying.collectAsState()
    val playNextQueue by stateHolder.playNextQueue.collectAsState()
    val lastPlayedTrackId by stateHolder.lastPlayedTrackId.collectAsState()

    var activeTab by remember { mutableStateOf("home") }
    var fanExpanded by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }

    // Always persist playback snapshot on Back press
    BackHandler {
        stateHolder.persistPlaybackSnapshotNow()
        if (fanExpanded) {
            fanExpanded = false
        } else if (activeTab != "home") {
            activeTab = "home"
        } else {
            onFinishApp()
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        stateHolder.onAudioPermissionResult(granted)
    }

    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.RECEIVE_SMS] == true ||
            result[Manifest.permission.READ_SMS] == true
        stateHolder.setSmsTrackingEnabled(granted)
    }

    val touchGridState = stateHolder.touchGridState

    // Root full-screen Box: edge-to-edge Dot-Matrix behind system bars
    // Pointer updates mutate TouchGridState ONLY (never trigger screen recomposition)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .pointerInput(touchGridState) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null) {
                            if (change.pressed) {
                                touchGridState.onPressOrMove(change.position)
                            } else {
                                val maxR = hypot(size.width.toDouble(), size.height.toDouble()).toFloat()
                                touchGridState.onRelease(change.position, maxR)
                            }
                        }
                    }
                }
            }
    ) {
        // Full-screen edge-to-edge SwiftPieces Dot-Matrix Touch Grid Background
        DotMatrixTouchGrid(accent = prefsState.accentColor, state = touchGridState)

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
                    selectedPackages = prefsState.selectedPackages,
                    usageState = usageState,
                    monthReceived = prefsState.monthReceived,
                    monthSpent = prefsState.monthSpent,
                    currentTrack = currentTrack,
                    snapshot = playbackSnapshot,
                    artRefreshTick = musicState.artRefreshTick,
                    isPlaying = isPlaying,
                    onTogglePlay = { stateHolder.togglePlayback() },
                    onPrevTrack = { stateHolder.stepTrack(-1) },
                    onNextTrack = { stateHolder.stepTrack(1) },
                    onSeekDelta = { delta -> stateHolder.seekBySeconds(delta) },
                    onChooseApps = {
                        stateHolder.refreshInstalledAppsAsync()
                        showAppPicker = true
                    },
                    onOpenScreenTime = {
                        activeTab = "screentime"
                        stateHolder.refreshUsageStatsAsync(force = false)
                    },
                    onGrantUsageAccess = { UsageStatsHelper.openUsageAccessSettings(context) },
                    onOpenFinance = { activeTab = "finance" }
                )

                "screentime" -> ScreenTimeContent(
                    selectedPackages = prefsState.selectedPackages,
                    appStars = prefsState.appStars,
                    usageState = usageState,
                    onChooseApps = {
                        stateHolder.refreshInstalledAppsAsync()
                        showAppPicker = true
                    },
                    onGrantUsageAccess = { UsageStatsHelper.openUsageAccessSettings(context) },
                    onRefreshBackground = { stateHolder.refreshUsageStatsAsync(force = true) }
                )

                "calendar" -> CalendarContent(
                    accentColor = prefsState.accentColor,
                    ringtones = prefsState.ringtones,
                    entries = calendarEntries,
                    onAddEvent = { dateKey, title ->
                        stateHolder.addCalendarEvent(dateKey, title)
                    },
                    onAddAlarm = { dateKey, title, hour, minute, tone ->
                        stateHolder.addCalendarAlarm(dateKey, title, hour, minute, tone)
                    },
                    onRescheduleEntry = { entryId, targetDateKey ->
                        stateHolder.rescheduleCalendarEntry(entryId, targetDateKey)
                    },
                    onDeleteEntry = { entryId ->
                        stateHolder.deleteCalendarEntry(entryId)
                    }
                )

                "finance" -> FinanceContent(
                    monthReceived = prefsState.monthReceived,
                    monthSpent = prefsState.monthSpent,
                    smsTrackingEnabled = prefsState.smsTrackingEnabled,
                    onUpdateTotals = { recv, spent -> stateHolder.updateFinanceTotals(recv, spent) },
                    onBack = { activeTab = "home" }
                )

                "music" -> MusicPlayerContent(
                    accentColor = prefsState.accentColor,
                    hasAudioPermission = musicState.hasAudioPermission,
                    isScanning = musicState.isScanning,
                    tracks = musicState.visibleTracks,
                    hiddenCount = musicState.manuallyHiddenTracks.size,
                    sortOption = prefsState.musicSortOption,
                    favoriteTrackIds = prefsState.favoriteTrackIds,
                    playlistTrackIds = prefsState.playlistTrackIds,
                    playNextQueue = playNextQueue,
                    artRefreshTick = musicState.artRefreshTick,
                    currentTrack = currentTrack,
                    snapshot = playbackSnapshot,
                    lastPlayedTrackId = lastPlayedTrackId,
                    isPlaying = isPlaying,
                    positionMsFlow = stateHolder.positionMs,
                    durationMsFlow = stateHolder.durationMs,
                    onChangeSort = { option -> stateHolder.setMusicSortOption(option) },
                    onRequestPermissionAndScan = {
                        if (musicState.hasAudioPermission) {
                            stateHolder.scanMusicIfNeeded(forceRescan = true)
                        } else {
                            audioPermLauncher.launch(stateHolder.audioPermission)
                        }
                    },
                    onSelectTrack = { track -> stateHolder.selectTrack(track, autoPlay = true) },
                    onTogglePlay = { stateHolder.togglePlayback() },
                    onPrev = { stateHolder.stepTrack(-1) },
                    onNext = { stateHolder.stepTrack(1) },
                    onSeekToMs = { stateHolder.seekToMs(it) },
                    onPlayNext = { track -> stateHolder.queuePlayNext(track) },
                    onTogglePlaylist = { track -> stateHolder.togglePlaylistTrack(track) },
                    onToggleFavorite = { track -> stateHolder.toggleFavoriteTrack(track) },
                    onHideTrack = { track -> stateHolder.hideTrack(track) },
                    onSaveAsRingtone = { title -> stateHolder.addRingtone(title) },
                    onManageHiddenTracks = { activeTab = "settings" }
                )

                "settings" -> SettingsContent(
                    accentColor = prefsState.accentColor,
                    selectedAppCount = prefsState.selectedPackages.size,
                    hasUsageAccess = usageState.hasUsageAccess,
                    smsTrackingEnabled = prefsState.smsTrackingEnabled,
                    ringtones = prefsState.ringtones,
                    hideShortClips = prefsState.hideShortClips,
                    shortClipFilteredCount = musicState.shortClipFilteredCount,
                    hiddenTracks = musicState.manuallyHiddenTracks,
                    hiddenKeyCount = prefsState.hiddenTrackKeys.size,
                    onToggleHideShortClips = { stateHolder.toggleHideShortClips(it) },
                    onRestoreTrack = { stateHolder.restoreTrack(it) },
                    onRestoreAllHiddenTracks = { stateHolder.restoreAllHiddenTracks() },
                    onChangeAccent = { stateHolder.setAccentColor(it) },
                    onChooseApps = {
                        stateHolder.refreshInstalledAppsAsync()
                        showAppPicker = true
                    },
                    onOpenUsageAccess = { UsageStatsHelper.openUsageAccessSettings(context) },
                    onToggleSms = { enable ->
                        if (enable) {
                            smsPermLauncher.launch(
                                arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
                            )
                        } else {
                            stateHolder.setSmsTrackingEnabled(false)
                        }
                    },
                    onAddRingtone = { stateHolder.addRingtone(it) },
                    onRenameRingtone = { oldName, newName -> stateHolder.renameRingtone(oldName, newName) },
                    onDeleteRingtone = { stateHolder.deleteRingtone(it) },
                    onPreviewRingtone = {
                        runCatching {
                            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                            RingtoneManager.getRingtone(context, uri)?.play()
                        }
                    }
                )
            }
        }

        // Full-screen root overlay for Floating Bottom Nav + Fan Stack Menu
        FanStackOverlay(
            activeTab = activeTab,
            accentColor = prefsState.accentColor,
            expanded = fanExpanded,
            onToggleExpanded = { fanExpanded = !fanExpanded },
            onDismiss = { fanExpanded = false },
            onNavigate = { route ->
                // Dismiss Fan Stack IMMEDIATELY before changing route so pills never linger over Music
                fanExpanded = false
                if (route == "home" || route == "screentime") {
                    stateHolder.refreshUsageStatsAsync(force = false)
                }
                if (route == "music" && musicState.hasAudioPermission && !musicState.hasScannedOnce) {
                    stateHolder.scanMusicIfNeeded(forceRescan = false)
                }
                activeTab = route
            }
        )

        // Searchable All-Apps Selector Modal with 1-3 Stars (uses cached installed apps from IO)
        if (showAppPicker) {
            AppSelectorDialog(
                installedApps = usageState.installedApps,
                isLoading = usageState.isLoadingApps,
                selectedPackages = prefsState.selectedPackages,
                appStars = prefsState.appStars,
                onUpdate = { nextSelected, nextStars ->
                    stateHolder.updateSelectedApps(nextSelected, nextStars)
                },
                onDismiss = {
                    showAppPicker = false
                    stateHolder.refreshUsageStatsAsync(force = true)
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
    usageState: UsageCacheState,
    monthReceived: Float,
    monthSpent: Float,
    currentTrack: LocalAudioTrack?,
    snapshot: PlaybackSnapshot,
    artRefreshTick: Int,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSeekDelta: (Float) -> Unit,
    onChooseApps: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onOpenFinance: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val dailyMinutes = usageState.heatmapDailyMinutes
    val todayUsageMap = usageState.todayUsageMap
    val appLabels = usageState.appLabels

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
        // Row 1 — Activity Heatmap (strict empty state, fixed weekday labels, fixed streak math)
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

            !usageState.hasUsageAccess -> {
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
                                "${streaks.currentStreak} ${if (streaks.currentStreak == 1) "day" else "days"}",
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

                    // 7-row rounded square tile grid with fixed 30dp weekday label column matched to tile height
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val labelWidth = 30.dp
                        val labelGap = 6.dp
                        val tileGap = 3.dp
                        val cols = 20
                        val gridWidth = (maxWidth - labelWidth - labelGap).coerceAtLeast(140.dp)
                        val tileSize = ((gridWidth - tileGap * (cols - 1)) / cols).coerceAtLeast(6.dp)
                        val rowLabels = listOf("Mon", "", "Wed", "", "Fri", "", "")

                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Column(
                                modifier = Modifier.width(labelWidth),
                                verticalArrangement = Arrangement.spacedBy(tileGap)
                            ) {
                                rowLabels.forEach { day ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(tileSize),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        if (day.isNotEmpty()) {
                                            Text(
                                                text = day,
                                                fontSize = 9.sp,
                                                lineHeight = 10.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                color = Color(0xFF737373)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(labelGap))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(tileGap),
                                modifier = Modifier.weight(1f)
                            ) {
                                for (c in 0 until cols) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(tileGap),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        for (r in 0 until 7) {
                                            val idx = c * 7 + r
                                            val isSelectedTile = activeTile == idx
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(tileSize)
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

        // Row 3 — True Top Half-Circle Interactive Vinyl Disc Player
        // Local frame-clock rotation stays strictly inside graphicsLayer so Home never recomposes
        HalfCircleVinylRow(
            discDiameter = discDiameter,
            currentTrack = currentTrack,
            fallbackTrackId = snapshot.trackId,
            fallbackTitle = snapshot.title,
            artRefreshTick = artRefreshTick,
            isPlaying = isPlaying,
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
        deg = (deg + 90f + 360f) % 360f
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
    fallbackTrackId: Long,
    fallbackTitle: String,
    artRefreshTick: Int,
    isPlaying: Boolean,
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
    val shimmerOffset = remember { Animatable(-1.5f) }

    // Rotation state read strictly inside Modifier.graphicsLayer { ... } so Home never recomposes
    val vinylRotation = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var prevNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L) {
                    val dtSec = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    vinylRotation.floatValue = (vinylRotation.floatValue + dtSec * 36f) % 36000f
                }
                prevNanos = frameNanos
            }
        }
    }

    // Throttled artwork loader (80ms delay + negative-miss skip + Semaphore(2))
    val activeArtId = currentTrack?.id ?: fallbackTrackId
    val centerArt by produceState<ImageBitmap?>(
        initialValue = if (activeArtId > 0L) AlbumArtLoader.getCached(activeArtId) else null,
        key1 = activeArtId,
        key2 = artRefreshTick
    ) {
        val track = currentTrack
        if (track == null) {
            value = if (fallbackTrackId > 0L) AlbumArtLoader.getCached(fallbackTrackId) else null
        } else if (value == null && !AlbumArtLoader.isKnownMissing(track.id)) {
            delay(80L)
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

        // Exact top 50% semicircle box: unbounded child prevents Compose from squashing height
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
                                val seekDelta = (delta / 360f) * 10f
                                scrubDeltaSec += seekDelta
                                vinylRotation.floatValue = (vinylRotation.floatValue + delta) % 36000f
                                onSeekDelta(seekDelta)
                            }
                        )
                    }
                    .graphicsLayer { rotationZ = vinylRotation.floatValue }
                    .clip(CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.vinyl_disc),
                    contentDescription = if (isPlaying) "Pause vinyl" else "Play vinyl",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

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
                            contentDescription = currentTrack?.title ?: fallbackTitle.ifBlank { "Album art" },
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
                    Box(
                        modifier = Modifier
                            .size(discDiameter * 0.036f)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, Color(0xFF111827), CircleShape)
                    )
                }

                // Draw-phase-only shimmer Canvas so tap shimmer never recomposes Home
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val offsetVal = shimmerOffset.value
                    if (offsetVal in -0.95f..1.95f) {
                        val startX = size.width * offsetVal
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
        animationSpec = if (expanded) {
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
        } else {
            tween(durationMillis = 1)
        },
        label = "fanExpand"
    )
    val toggleRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "fanRotate"
    )
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(10f)
    ) {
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

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(bottom = 16.dp, start = 20.dp, end = 20.dp)
        ) {
            // Only mount floating pills while expanded — prevents ghost pills lingering over Music!
            if (expanded) {
                val p = expandProgress.coerceIn(0f, 1f)
                val musicY = with(density) { (-66.dp * p).roundToPx() }
                val settingsY = with(density) { (-118.dp * p).roundToPx() }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset { IntOffset(x = 0, y = musicY) }
                        .alpha(p)
                        .scale(0.82f + 0.18f * p)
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
                        .alpha(p)
                        .scale(0.82f + 0.18f * p)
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
    installedApps: List<InstalledAppInfo>,
    isLoading: Boolean,
    selectedPackages: Set<String>,
    appStars: Map<String, Int>,
    onUpdate: (Set<String>, Map<String, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(installedApps, query, selectedPackages, appStars) {
        installedApps
            .filter {
                query.isBlank() ||
                    it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { appStars[it.packageName] ?: 0 }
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
                if (isLoading && installedApps.isEmpty()) {
                    Text(
                        "Loading installed apps...",
                        fontSize = 13.sp,
                        color = Color(0xFF737373),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else if (filtered.isEmpty()) {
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

/**
 * Throttled artwork loader per visible row:
 * - Immediate cache hit (zero delay)
 * - Immediate negative-miss short-circuit (zero re-decode churn on reel rips)
 * - 80ms delay before Semaphore(2)-guarded disk I/O so fast scrolling cancels unneeded work
 */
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
        } else if (value == null && !AlbumArtLoader.isKnownMissing(track.id)) {
            delay(80L)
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

/** Isolated progress slider + time readout collecting StateFlow so only this tiny subtree updates. */
@Composable
private fun PlaybackProgressSection(
    accentColor: Color,
    positionMsFlow: StateFlow<Long>,
    durationMsFlow: StateFlow<Long>,
    isPlaying: Boolean,
    isRestoredFromStorage: Boolean,
    onSeekToMs: (Long) -> Unit
) {
    val posMs by positionMsFlow.collectAsState()
    val durMs by durationMsFlow.collectAsState()
    val safeDur = durMs.coerceAtLeast(0L)
    val clampedPos = if (safeDur > 0L) posMs.coerceIn(0L, safeDur) else 0L

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (!isPlaying && (isRestoredFromStorage || clampedPos > 0L) && safeDur > 0L) {
            Text(
                text = if (clampedPos > 0L) {
                    "Last listened · ${formatDurationMs(clampedPos)} / ${formatDurationMs(safeDur)}"
                } else {
                    "Last listened"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = accentColor
            )
        }
        Slider(
            value = if (safeDur > 0L) clampedPos.toFloat() else 0f,
            onValueChange = { onSeekToMs(it.toLong()) },
            valueRange = 0f..(safeDur.coerceAtLeast(1L).toFloat()),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color(0xFFE5E5E5)
            )
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDurationMs(clampedPos), fontSize = 11.sp, color = Color(0xFF737373))
            Text(formatDurationMs(safeDur), fontSize = 11.sp, color = Color(0xFF737373))
        }
    }
}

@Composable
private fun MusicPlayerContent(
    accentColor: Color,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    tracks: List<LocalAudioTrack>,
    hiddenCount: Int,
    sortOption: MusicSortOption,
    favoriteTrackIds: Set<String>,
    playlistTrackIds: Set<String>,
    playNextQueue: List<Long>,
    artRefreshTick: Int,
    currentTrack: LocalAudioTrack?,
    snapshot: PlaybackSnapshot,
    lastPlayedTrackId: Long,
    isPlaying: Boolean,
    positionMsFlow: StateFlow<Long>,
    durationMsFlow: StateFlow<Long>,
    onChangeSort: (MusicSortOption) -> Unit,
    onRequestPermissionAndScan: () -> Unit,
    onSelectTrack: (LocalAudioTrack) -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onPlayNext: (LocalAudioTrack) -> Unit,
    onTogglePlaylist: (LocalAudioTrack) -> Unit,
    onToggleFavorite: (LocalAudioTrack) -> Unit,
    onHideTrack: (LocalAudioTrack) -> Unit,
    onSaveAsRingtone: (String) -> Unit,
    onManageHiddenTracks: () -> Unit
) {
    val activeTitle = currentTrack?.title ?: snapshot.title.ifBlank { "No songs found" }
    val activeArtist = currentTrack?.artist ?: snapshot.artist.ifBlank { "Add music files to your device" }
    val queuedSet = remember(playNextQueue) { playNextQueue.toSet() }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (sortMenuExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "sortChevron"
    )

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 96.dp)
    ) {
        item(key = "music_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Music", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
                if (hasAudioPermission) {
                    TextButton(onClick = onRequestPermissionAndScan) {
                        Text(
                            if (isScanning) "Scanning..." else "Rescan",
                            fontSize = 12.sp,
                            color = Color(0xFF525252),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (!hasAudioPermission) {
            item(key = "permission_card", contentType = "card") {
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
            }
        } else {
            item(key = "now_playing_card", contentType = "now_playing") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xF5FFFFFF))
                        .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TrackArtwork(
                            track = currentTrack,
                            artRefreshTick = artRefreshTick,
                            iconSize = 22.dp,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                activeTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF171717),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                activeArtist,
                                fontSize = 12.sp,
                                color = Color(0xFF737373),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    PlaybackProgressSection(
                        accentColor = accentColor,
                        positionMsFlow = positionMsFlow,
                        durationMsFlow = durationMsFlow,
                        isPlaying = isPlaying,
                        isRestoredFromStorage = snapshot.isRestoredFromStorage,
                        onSeekToMs = onSeekToMs
                    )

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

                    if (currentTrack != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onSaveAsRingtone(currentTrack.title) }) {
                                Text("Save as alarm tone", fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Frosted glass pill "Sort by" dropdown floating over the song list (zIndex + Popup DropdownMenu)
            item(key = "sort_pill", contentType = "sort_pill") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .zIndex(20f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .shadow(6.dp, RoundedCornerShape(99.dp))
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color(0xEFFFFFFF))
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(99.dp))
                            .clickable { sortMenuExpanded = !sortMenuExpanded }
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Sort by:",
                                fontSize = 12.sp,
                                color = Color(0xFF737373)
                            )
                            Text(
                                sortOption.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF171717)
                            )
                        }
                        ChevronIcon(
                            direction = ChevronDirection.DOWN,
                            color = Color(0xFF171717),
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(chevronRotation)
                        )
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        modifier = Modifier
                            .widthIn(min = 240.dp)
                            .background(Color.White)
                    ) {
                        MusicSortOption.entries.forEach { option ->
                            val selected = option == sortOption
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            option.label,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = Color(0xFF171717)
                                        )
                                        if (selected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = Color(0xFFFF0000),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onChangeSort(option)
                                }
                            )
                        }
                    }
                }
            }

            if (tracks.isEmpty()) {
                item(key = "empty_music", contentType = "card") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xF5FFFFFF))
                            .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (isScanning) "Scanning audio files..." else "No songs visible.",
                            fontSize = 13.sp,
                            color = Color(0xFF737373)
                        )
                    }
                }
            } else {
                // Single virtualized LazyColumn song list with stable keys and contentType
                itemsIndexed(
                    items = tracks,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "song" }
                ) { idx, track ->
                    val isFirst = idx == 0
                    val isLast = idx == tracks.lastIndex
                    val active = currentTrack?.id == track.id
                    val isLastPlayedRow = !active && lastPlayedTrackId > 0L && track.id == lastPlayedTrackId
                    val isFav = track.id.toString() in favoriteTrackIds
                    val inPlaylist = track.id.toString() in playlistTrackIds
                    val isQueuedNext = track.id in queuedSet
                    var menuExpanded by remember(track.id) { mutableStateOf(false) }

                    val shape = when {
                        isFirst && isLast -> RoundedCornerShape(20.dp)
                        isFirst -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        isLast -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                        else -> RoundedCornerShape(0.dp)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (active) Color(0xFFF3F4F6) else Color(0xF7FFFFFF))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTrack(track) }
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        track.title + if (isFav) " ★" else "",
                                        fontSize = 14.sp,
                                        fontWeight = if (active || isLastPlayedRow) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (active && !isPlaying && snapshot.isRestoredFromStorage) accentColor else Color(0xFF171717),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isLastPlayedRow || (active && !isPlaying && snapshot.isRestoredFromStorage)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(accentColor.copy(alpha = 0.12f))
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                "Last played",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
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
                                formatDurationMs(track.durationMs),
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
                        if (!isLast) {
                            HorizontalDivider(
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }

            item(key = "manage_hidden_footer", contentType = "footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onManageHiddenTracks) {
                        Text(
                            if (hiddenCount > 0) "Manage hidden tracks ($hiddenCount) · Audio filters"
                            else "Manage hidden tracks · Audio filters",
                            fontSize = 12.sp,
                            color = Color(0xFF737373)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsContent(
    accentColor: Color,
    selectedAppCount: Int,
    hasUsageAccess: Boolean,
    smsTrackingEnabled: Boolean,
    ringtones: List<String>,
    hideShortClips: Boolean,
    shortClipFilteredCount: Int,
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
                    Text(
                        if (hideShortClips && shortClipFilteredCount > 0) {
                            "Filtering $shortClipFilteredCount ${if (shortClipFilteredCount == 1) "clip" else "clips"} under 30s without deleting files."
                        } else {
                            "Filters clips shorter than 30 seconds without deleting them."
                        },
                        fontSize = 11.sp,
                        color = Color(0xFF737373)
                    )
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
                                "${track.artist} · ${formatDurationMs(track.durationMs)}",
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
    selectedPackages: Set<String>,
    appStars: Map<String, Int>,
    usageState: UsageCacheState,
    onChooseApps: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onRefreshBackground: () -> Unit
) {
    var showLast24h by remember { mutableStateOf(false) }

    // Render instantly from cached StateFlow maps; refresh quietly in background on open
    LaunchedEffect(Unit) {
        onRefreshBackground()
    }

    val appLabels = usageState.appLabels
    val usageMap = if (showLast24h) usageState.last24hUsageMap else usageState.todayUsageMap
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

        if (!usageState.hasUsageAccess) {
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val sortedPkgs = remember(selectedPackages, usageMap) {
                    selectedPackages.sortedByDescending { usageMap[it] ?: 0 }
                }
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

private data class CalendarGridCell(
    val dateKey: String,
    val dayNumber: Int,
    val inCurrentMonth: Boolean,
    val isToday: Boolean
)

@Composable
private fun CalendarContent(
    accentColor: Color,
    ringtones: List<String>,
    entries: List<CalendarEntry>,
    onAddEvent: (String, String) -> Unit,
    onAddAlarm: (String, String, Int, Int, String) -> Unit,
    onRescheduleEntry: (String, String) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val todayCal = remember { Calendar.getInstance() }
    val todayKey = remember(todayCal) { formatDateKey(todayCal) }
    val todayLabel = remember(todayCal) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(todayCal.time)
    }

    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }

    var showEventDialog by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }

    // Long-press drag-to-reschedule tracking (cell bounds recorded in root coordinates)
    val cellBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    var draggingEntry by remember { mutableStateOf<CalendarEntry?>(null) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
    var hoveredDateKey by remember { mutableStateOf<String?>(null) }

    // Build all 42 cells (6 rows × 7 cols) strictly using java.util.Calendar
    val monthHeaderLabel = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }
    val gridCells = remember(displayedYear, displayedMonth, todayKey) {
        val firstOfMonth = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val leadingOffset = firstOfMonth.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val cursor = (firstOfMonth.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -leadingOffset)
        }
        List(42) {
            val key = formatDateKey(cursor)
            val cell = CalendarGridCell(
                dateKey = key,
                dayNumber = cursor.get(Calendar.DAY_OF_MONTH),
                inCurrentMonth = cursor.get(Calendar.MONTH) == displayedMonth &&
                    cursor.get(Calendar.YEAR) == displayedYear,
                isToday = key == todayKey
            )
            cursor.add(Calendar.DAY_OF_YEAR, 1)
            cell
        }
    }

    val datesWithEntries = remember(entries) { entries.map { it.dateKey }.toSet() }
    val selectedEntries = remember(entries, selectedDateKey) {
        entries.filter { it.dateKey == selectedDateKey }
            .sortedWith(compareByDescending<CalendarEntry> { it.isAlarm }.thenBy { it.hour * 60 + it.minute })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Single scrollable container (NO nested LazyVerticalGrid or inner verticalScroll)
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Calendar & Alarms", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))

            // Top summary card (preserved)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFE5E5E5), RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(todayLabel, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
                Text(
                    "Saved alarm tones: ${ringtones.joinToString(", ")}",
                    fontSize = 12.sp,
                    color = Color(0xFF737373)
                )
            }

            // Always-visible 6×7 Monthly Calendar Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (displayedMonth == 0) {
                                displayedMonth = 11
                                displayedYear--
                            } else {
                                displayedMonth--
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        ChevronIcon(
                            direction = ChevronDirection.LEFT,
                            color = Color(0xFF0A0A0A),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        monthHeaderLabel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0A0A0A)
                    )
                    IconButton(
                        onClick = {
                            if (displayedMonth == 11) {
                                displayedMonth = 0
                                displayedYear++
                            } else {
                                displayedMonth++
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        ChevronIcon(
                            direction = ChevronDirection.RIGHT,
                            color = Color(0xFF0A0A0A),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Weekday header row (Sun–Sat)
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { wd ->
                        Text(
                            text = wd,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF6B7280),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Non-scrolling Column of 6 Rows × 7 weighted Box cells (44dp tall each)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (row in 0 until 6) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val cell = gridCells[row * 7 + col]
                                val isSelected = cell.dateKey == selectedDateKey
                                val isHovered = draggingEntry != null && hoveredDateKey == cell.dateKey
                                val hasDot = cell.dateKey in datesWithEntries

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .onGloballyPositioned { coords ->
                                            cellBoundsMap[cell.dateKey] = coords.boundsInRoot()
                                        }
                                        .clickable {
                                            selectedDateKey = cell.dateKey
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> Color(0xFF171717)
                                                    isHovered -> accentColor.copy(alpha = 0.16f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .then(
                                                when {
                                                    isHovered -> Modifier.border(1.5.dp, accentColor, CircleShape)
                                                    cell.isToday && !isSelected -> Modifier.border(1.5.dp, accentColor, CircleShape)
                                                    else -> Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cell.dayNumber.toString(),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected || cell.isToday) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> Color.White
                                                cell.inCurrentMonth -> Color(0xFF0A0A0A)
                                                else -> Color(0xFFA3A3A3)
                                            },
                                            maxLines = 1
                                        )
                                    }
                                    if (hasDot) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 2.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else Color(0xFFEF4444))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Events & Alarms section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Events & Alarms · ${dateKeyToPrettyLabel(selectedDateKey)}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF171717)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showEventDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ Add Event", fontSize = 12.sp, color = Color.White, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showAlarmDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ Set Alarm", fontSize = 12.sp, color = Color(0xFF171717), maxLines = 1)
                    }
                }

                if (selectedEntries.isEmpty()) {
                    Text(
                        "No events or alarms on this date.",
                        fontSize = 12.sp,
                        color = Color(0xFF737373)
                    )
                } else {
                    Text(
                        "Long-press an item and drag it onto a calendar date to reschedule.",
                        fontSize = 11.sp,
                        color = Color(0xFF737373)
                    )
                    selectedEntries.forEachIndexed { idx, entry ->
                        var rowOriginRoot by remember(entry.id) { mutableStateOf(Offset.Zero) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { rowOriginRoot = it.boundsInRoot().topLeft }
                                .pointerInput(entry.id, gridCells) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { localOffset ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            draggingEntry = entry
                                            val rootPt = rowOriginRoot + localOffset
                                            dragFingerRoot = rootPt
                                            hoveredDateKey = cellBoundsMap.entries
                                                .firstOrNull { (_, rect) -> rect.contains(rootPt) }?.key
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val rootPt = rowOriginRoot + change.position
                                            dragFingerRoot = rootPt
                                            hoveredDateKey = cellBoundsMap.entries
                                                .firstOrNull { (_, rect) -> rect.contains(rootPt) }?.key
                                        },
                                        onDragEnd = {
                                            val target = hoveredDateKey
                                            val dragged = draggingEntry
                                            if (dragged != null && target != null && target != dragged.dateKey) {
                                                onRescheduleEntry(dragged.id, target)
                                                selectedDateKey = target
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            draggingEntry = null
                                            hoveredDateKey = null
                                        },
                                        onDragCancel = {
                                            draggingEntry = null
                                            hoveredDateKey = null
                                        }
                                    )
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (draggingEntry?.id == entry.id) Color(0xFFF3F4F6)
                                    else Color(0xFFF9FAFB)
                                )
                                .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (entry.isAlarm) accentColor else Color(0xFF171717))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF171717),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (entry.isAlarm) "${formatAlarmTime(entry.hour, entry.minute)} · ${entry.ringtoneName}"
                                        else "Event",
                                        fontSize = 11.sp,
                                        color = Color(0xFF737373),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteEntry(entry.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (idx < selectedEntries.lastIndex) {
                            Spacer(Modifier.height(2.dp))
                        }
                    }
                }
            }
        }

        // Floating pill preview during long-press drag-to-reschedule
        val dragged = draggingEntry
        if (dragged != null) {
            Box(
                modifier = Modifier
                    .zIndex(30f)
                    .offset {
                        IntOffset(
                            x = (dragFingerRoot.x - 80f).roundToInt(),
                            y = (dragFingerRoot.y - 120f).roundToInt()
                        )
                    }
                    .shadow(10.dp, RoundedCornerShape(99.dp))
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF171717))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    dragged.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }

    if (showEventDialog) {
        var eventTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEventDialog = false },
            containerColor = Color.White,
            title = { Text("Add Event", fontWeight = FontWeight.SemiBold, color = Color(0xFF171717)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(dateKeyToPrettyLabel(selectedDateKey), fontSize = 12.sp, color = Color(0xFF737373))
                    OutlinedTextField(
                        value = eventTitle,
                        onValueChange = { eventTitle = it },
                        placeholder = { Text("Event title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddEvent(selectedDateKey, eventTitle.ifBlank { "Event" })
                        showEventDialog = false
                    }
                ) { Text("Save", color = Color(0xFF171717), fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showEventDialog = false }) { Text("Cancel", color = Color(0xFF737373)) }
            }
        )
    }

    if (showAlarmDialog) {
        var alarmTitle by remember { mutableStateOf("") }
        var hour24 by remember { mutableIntStateOf(7) }
        var minute by remember { mutableIntStateOf(30) }
        var selectedTone by remember { mutableStateOf(ringtones.firstOrNull() ?: "Qan Morning") }
        AlertDialog(
            onDismissRequest = { showAlarmDialog = false },
            containerColor = Color.White,
            title = { Text("Set Alarm", fontWeight = FontWeight.SemiBold, color = Color(0xFF171717)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(dateKeyToPrettyLabel(selectedDateKey), fontSize = 12.sp, color = Color(0xFF737373))
                    OutlinedTextField(
                        value = alarmTitle,
                        onValueChange = { alarmTitle = it },
                        placeholder = { Text("Alarm label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Time picker row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TextButton(onClick = { hour24 = (hour24 + 1) % 24 }) { Text("▲", color = Color(0xFF171717)) }
                            Text(
                                (if (hour24 % 12 == 0) 12 else hour24 % 12).toString().padStart(2, '0'),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF171717)
                            )
                            TextButton(onClick = { hour24 = (hour24 + 23) % 24 }) { Text("▼", color = Color(0xFF171717)) }
                        }
                        Text(":", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TextButton(onClick = { minute = (minute + 5) % 60 }) { Text("▲", color = Color(0xFF171717)) }
                            Text(
                                minute.toString().padStart(2, '0'),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF171717)
                            )
                            TextButton(onClick = { minute = (minute + 55) % 60 }) { Text("▼", color = Color(0xFF171717)) }
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { hour24 = (hour24 + 12) % 24 }) {
                            Text(if (hour24 >= 12) "PM" else "AM", fontSize = 12.sp, color = Color(0xFF171717))
                        }
                    }
                    // Saved alarm tones picker (includes Qan Morning)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Alarm tone", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF525252))
                        ringtones.forEach { tone ->
                            val activeTone = tone == selectedTone
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (activeTone) Color(0xFFF3F4F6) else Color.White)
                                    .border(
                                        1.dp,
                                        if (activeTone) Color(0xFF171717) else Color(0xFFE5E7EB),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedTone = tone }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tone, fontSize = 12.sp, color = Color(0xFF171717))
                                if (activeTone) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddAlarm(selectedDateKey, alarmTitle.ifBlank { "Alarm" }, hour24, minute, selectedTone)
                        showAlarmDialog = false
                    }
                ) { Text("Set Alarm", color = Color(0xFF171717), fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showAlarmDialog = false }) { Text("Cancel", color = Color(0xFF737373)) }
            }
        )
    }
}

@Composable
private fun FinanceContent(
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

/**
 * Interactive SwiftPieces Dot-Matrix Touch Grid:
 * - Pre-computes dot coordinates on size change only
 * - Frame loop stops completely when no finger is touching and all ripples have faded
 * - Pointer, ripple, and frame-clock reads happen strictly inside the Canvas draw block
 *   so background motion never triggers recomposition of Home, Music, Calendar, or Screen Time
 */
@Composable
private fun DotMatrixTouchGrid(accent: Color, state: TouchGridState) {
    val density = LocalDensity.current
    val spacingPx = with(density) { 24.dp.toPx() }
    val baseRadius = with(density) { 1.6.dp.toPx() }
    val extraRadius = with(density) { 4.0.dp.toPx() }
    val touchRadius = with(density) { 112.dp.toPx() }
    val waveSpeedPxPerSec = with(density) { 520.dp.toPx() }
    val waveBand = with(density) { 66.dp.toPx() }

    val frameMs = remember { mutableLongStateOf(0L) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val dotOffsets = remember(canvasSize, spacingPx) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0 || spacingPx <= 0f) {
            emptyList()
        } else {
            val pts = ArrayList<Offset>((canvasSize.width / spacingPx).toInt() * (canvasSize.height / spacingPx).toInt())
            var y = spacingPx / 2f
            while (y < canvasSize.height) {
                var x = spacingPx / 2f
                while (x < canvasSize.width) {
                    pts.add(Offset(x, y))
                    x += spacingPx
                }
                y += spacingPx
            }
            pts
        }
    }

    LaunchedEffect(state.activeTick) {
        while (state.pruneExpired(System.currentTimeMillis())) {
            withFrameNanos {
                frameMs.longValue = System.currentTimeMillis()
            }
        }
        frameMs.longValue = System.currentTimeMillis()
    }

    val restColor = Color(0xFFD4D4D8)
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.size != canvasSize) canvasSize = coords.size
            }
    ) {
        val pointerPos = state.pointerPos
        val ripples = state.ripples
        val nowMs = frameMs.longValue
        val halfPi = Math.PI / 2.0

        for (i in dotOffsets.indices) {
            val p = dotOffsets[i]
            var energy = 0f

            if (pointerPos != null) {
                val dx = p.x - pointerPos.x
                val dy = p.y - pointerPos.y
                val distSq = dx * dx + dy * dy
                if (distSq < touchRadius * touchRadius) {
                    val dist = kotlin.math.sqrt(distSq)
                    val t = 1f - dist / touchRadius
                    energy = maxOf(energy, t * t * (3f - 2f * t))
                }
            }

            if (ripples.isNotEmpty()) {
                for (rIdx in ripples.indices) {
                    val rp = ripples[rIdx]
                    val waveRadius = ((nowMs - rp.startedAtMs) / 1000f) * waveSpeedPxPerSec
                    if (waveRadius in 0f..(rp.maxRadius + waveBand)) {
                        val dx = p.x - rp.center.x
                        val dy = p.y - rp.center.y
                        val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                        val bandDist = abs(dist - waveRadius)
                        if (bandDist < waveBand) {
                            val fade = (1f - (waveRadius / rp.maxRadius).coerceIn(0f, 1f))
                            val shape = cos((bandDist / waveBand) * halfPi).toFloat()
                            energy = maxOf(energy, shape * shape * fade)
                        }
                    }
                }
            }

            val r = baseRadius + energy * extraRadius
            val dotColor = if (energy <= 0.001f) {
                restColor
            } else {
                Color(
                    red = restColor.red + (accent.red - restColor.red) * energy,
                    green = restColor.green + (accent.green - restColor.green) * energy,
                    blue = restColor.blue + (accent.blue - restColor.blue) * energy,
                    alpha = 1f
                )
            }
            drawCircle(color = dotColor, radius = r, center = p)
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

private enum class ChevronDirection { LEFT, RIGHT, DOWN }

@Composable
private fun ChevronIcon(direction: ChevronDirection, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            when (direction) {
                ChevronDirection.LEFT -> {
                    moveTo(w * 0.65f, h * 0.20f)
                    lineTo(w * 0.30f, h * 0.50f)
                    lineTo(w * 0.65f, h * 0.80f)
                }
                ChevronDirection.RIGHT -> {
                    moveTo(w * 0.35f, h * 0.20f)
                    lineTo(w * 0.70f, h * 0.50f)
                    lineTo(w * 0.35f, h * 0.80f)
                }
                ChevronDirection.DOWN -> {
                    moveTo(w * 0.20f, h * 0.35f)
                    lineTo(w * 0.50f, h * 0.68f)
                    lineTo(w * 0.80f, h * 0.35f)
                }
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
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
