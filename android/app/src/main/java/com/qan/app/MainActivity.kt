package com.qan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import com.qan.app.system.UsageStatsHelper
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Pure native Android entry point for Qan (com.qan.app).
 * Strict white-mode UI with Dot-Matrix Touch Grid + expanding ripple wave,
 * SwiftPieces 7-row Activity Heatmap with empty state, searchable App Selector with 1-3 stars,
 * Row 2 Screen Time + Finance cards, and Row 3 Half-Circle Vinyl Player (360° = 10s scrubbing).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(background = Color.White, surface = Color.White)) {
                QanAppRoot()
            }
        }
    }
}

fun heatmapColor(minutes: Int): Color = when {
    minutes <= 0 -> Color(0xFF38BDF8) // Not opened (0 min): Sky Blue
    minutes <= 60 -> Color(0xFFF1F5F9) // Normal usage (up to ~1h): neutral pale
    minutes <= 120 -> Color(0xFFFCA5A5) // Over 1h
    minutes <= 210 -> Color(0xFFF87171) // 2-3.5h
    minutes < 360 -> Color(0xFFEF4444) // 3.5-6h
    minutes < 480 -> Color(0xFF991B1B) // Heavy >= 6h
    else -> Color(0xFF7F1D1D) // Darkest red swatch
}

private data class DotRipple(val center: Offset, val startedAtMs: Long, val maxRadius: Float)

@Composable
private fun QanAppRoot() {
    var accentColor by remember { mutableStateOf(Color(0xFFEF4444)) }
    var activeTab by remember { mutableStateOf("home") }
    var fanExpanded by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var vinylRotation by remember { mutableFloatStateOf(0f) }
    var showAppPicker by remember { mutableStateOf(false) }
    var selectedPackages by remember { mutableStateOf(emptySet<String>()) }
    var appStars by remember { mutableStateOf(emptyMap<String, Int>()) }
    var pointerPos by remember { mutableStateOf<Offset?>(null) }
    var ripples by remember { mutableStateOf(emptyList<DotRipple>()) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(16L)
            vinylRotation = (vinylRotation + 0.576f) % 36000f // 36°/sec = 1 rotation per 10s
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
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
        // SwiftPieces Dot-Matrix Touch Grid Background with continuous expanding ripple wave
        DotMatrixTouchGrid(accent = accentColor, pointerPos = pointerPos, ripples = ripples)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Row 1 — SwiftPieces Activity Heatmap (empty state when no apps selected)
            if (selectedPackages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xEBFFFFFF))
                        .padding(vertical = 28.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Apps not selected", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color(0xFF171717))
                    Button(
                        onClick = { showAppPicker = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF171717))
                    ) {
                        Text("Choose apps", fontSize = 12.sp)
                    }
                }
            } else {
                val dailyMinutes = remember(selectedPackages, appStars) { List(140) { idx -> if (idx % 5 == 0) 0 else (idx * 29) % 420 } }
                var activeTile by remember { mutableIntStateOf(-1) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xF0FFFFFF))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(Color(0xFFF3F4F6)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                Text("• Current streak", fontSize = 11.sp, color = Color(0xFF525252))
                            }
                            Text("12 days", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Longest", fontSize = 11.sp, color = Color(0xFF737373))
                                Text("18d", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Active", fontSize = 11.sp, color = Color(0xFF737373))
                                Text("96d", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
                            }
                        }
                    }

                    if (activeTile >= 0) {
                        val mins = dailyMinutes.getOrElse(activeTile) { 0 }
                        val dur = if (mins <= 0) "No activity" else if (mins < 60) "$mins min" else "${mins / 60}h ${mins % 60}m"
                        val dayText = if (activeTile == dailyMinutes.lastIndex) "Today" else "Day ${activeTile + 1}"
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.White)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("$dayText · $dur", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF171717))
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
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(heatmapColor(dailyMinutes.getOrElse(idx) { 0 }))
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

                    // Legend: Less -> 5 swatches -> More
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        Text("Less", fontSize = 10.sp, color = Color(0xFFA3A3A3))
                        Spacer(Modifier.width(5.dp))
                        listOf(0xFF38BDF8, 0xFFF1F5F9, 0xFFFCA5A5, 0xFFEF4444, 0xFF7F1D1D).forEach { hex ->
                            Box(modifier = Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(Color(hex)))
                            Spacer(Modifier.width(3.dp))
                        }
                        Text("More", fontSize = 10.sp, color = Color(0xFFA3A3A3))
                    }
                }
            }

            // Row 2 — Ring Breakdown (Left) + Money Received/Spent Cards (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFF9FAFB))
                        .clickable { showAppPicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Choose apps", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF171717))
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FinanceTile(label = "Money Received", value = "₹50,500", onClick = { activeTab = "finance" })
                    FinanceTile(label = "Money Spent", value = "₹14,159", onClick = { activeTab = "finance" })
                }
            }

            // Row 3 — Half-Circle Interactive Vinyl Disc Player (360° = 10s scrubbing)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clipToBounds(),
                contentAlignment = Alignment.TopCenter
            ) {
                var lastAngle by remember { mutableFloatStateOf(0f) }
                Image(
                    painter = painterResource(id = R.drawable.vinyl_disc),
                    contentDescription = "Vinyl disc",
                    modifier = Modifier
                        .size(340.dp)
                        .offset(y = (-170).dp)
                        .graphicsLayer { rotationZ = vinylRotation }
                        .pointerInput(Unit) {
                            detectTapGestures { isPlaying = !isPlaying }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    lastAngle = Math.toDegrees(atan2((start.y - c.y).toDouble(), (start.x - c.x).toDouble())).toFloat()
                                },
                                onDrag = { change, _ ->
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    val next = Math.toDegrees(atan2((change.position.y - c.y).toDouble(), (change.position.x - c.x).toDouble())).toFloat()
                                    var delta = (next - lastAngle) % 360f
                                    if (delta > 180f) delta -= 360f
                                    if (delta <= -180f) delta += 360f
                                    lastAngle = next
                                    vinylRotation += delta
                                    // Seek delta seconds = (delta / 360f) * 10f
                                }
                            )
                        }
                )
            }
        }

        // Transparent Floating Fan Stack Navigation Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { activeTab = "home" }, modifier = Modifier.clip(CircleShape).background(Color(0xD9FFFFFF))) {
                Icon(Icons.Default.Home, contentDescription = "Home", tint = Color(0xFF171717))
            }
            IconButton(onClick = { activeTab = "screentime" }, modifier = Modifier.clip(CircleShape).background(Color(0xD9FFFFFF))) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawArc(Color(0xFF171717), -90f, 240f, false, style = Stroke(width = 4f, cap = StrokeCap.Round))
                }
            }
            IconButton(onClick = { activeTab = "calendar" }, modifier = Modifier.clip(CircleShape).background(Color(0xD9FFFFFF))) {
                Icon(Icons.Default.DateRange, contentDescription = "Calendar", tint = Color(0xFF171717))
            }
            IconButton(
                onClick = { fanExpanded = !fanExpanded },
                modifier = Modifier.clip(CircleShape).background(if (fanExpanded) Color(0xFF171717) else accentColor)
            ) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "More",
                    tint = Color.White,
                    modifier = Modifier.rotate(if (fanExpanded) 45f else 0f)
                )
            }
        }

        if (showAppPicker) {
            val context = LocalContext.current
            val installedApps = remember { UsageStatsHelper.getInstalledApps(context) }
            var query by remember { mutableStateOf("") }
            val filtered = installedApps.filter {
                query.isBlank() || it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
            }
            AlertDialog(
                onDismissRequest = { showAppPicker = false },
                containerColor = Color.White,
                title = { Text("Choose apps", fontWeight = FontWeight.SemiBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search installed apps...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        filtered.take(12).forEach { app ->
                            val isSelected = app.packageName in selectedPackages
                            val stars = appStars[app.packageName] ?: 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color(0xFFF3F4F6) else Color.White)
                                    .clickable {
                                        selectedPackages = if (isSelected) selectedPackages - app.packageName else selectedPackages + app.packageName
                                        if (isSelected) appStars = appStars - app.packageName
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.label, fontSize = 13.sp, color = Color(0xFF171717))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (level in 1..3) {
                                        Text(
                                            text = if (level <= stars) "★" else "☆",
                                            fontSize = 16.sp,
                                            color = if (level <= stars) Color(0xFFF59E0B) else Color(0xFFD4D4D8),
                                            modifier = Modifier.clickable {
                                                val next = if (stars == level) 0 else level
                                                appStars = if (next == 0) appStars - app.packageName else appStars + (app.packageName to next)
                                                if (next > 0) selectedPackages = selectedPackages + app.packageName
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAppPicker = false }) {
                        Text("Done", color = Color(0xFF171717), fontWeight = FontWeight.SemiBold)
                    }
                }
            )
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
                        val bandDist = kotlin.math.abs(dist - waveRadius)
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
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = Color(0xFF525252))
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171717))
    }
}
