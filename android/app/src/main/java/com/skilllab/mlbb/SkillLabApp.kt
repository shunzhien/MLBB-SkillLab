package com.skilllab.mlbb

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.os.SystemClock
import android.view.Choreographer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val Night = Color(0xFF080B16)
private val Panel = Color(0xFF12182A)
private val PanelAlt = Color(0xFF171F36)
private val Blue = Color(0xFF38BDF8)
private val Violet = Color(0xFF9B7BFF)
private val Muted = Color(0xFF9AA8C4)
private val White = Color(0xFFF4F7FF)
private val Green = Color(0xFF55E6A5)

private data class Hero(val name: String, val specialty: String, val mark: String, val drills: List<String>)
private val heroList = listOf(
    Hero("Fanny", "Cable accuracy • energy control", "✦", listOf("Straight cable path", "Diagonal cable path", "Double cable rhythm", "Energy management")),
    Hero("Ling", "Wall movement • ultimate timing", "◈", listOf("Wall-to-wall route", "Ultimate timing", "Sword pickup route", "Fast rotation")),
    Hero("Lancelot", "Dash path • skill timing", "⚔", listOf("Dash direction control", "Puncture reset rhythm", "Skill 2 timing", "Combo sequence")),
    Hero("Hayabusa", "Shadow control • target selection", "影", listOf("Shadow placement", "Shadow switching", "Ultimate target selection", "Combo sequence"))
)

@Composable
fun SkillLabApp(
    onEnableOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("skilllab_stats", Context.MODE_PRIVATE) }
    var selectedHero by rememberSaveable { mutableStateOf(prefs.getString("hero", "Fanny") ?: "Fanny") }
    var page by rememberSaveable { mutableStateOf("home") }
    var swipeCount by rememberSaveable { mutableIntStateOf(prefs.getInt("swipes", 0)) }
    var tapCount by rememberSaveable { mutableIntStateOf(prefs.getInt("taps", 0)) }
    var drillReps by rememberSaveable { mutableIntStateOf(prefs.getInt("drills", 0)) }
    var totalDistance by rememberSaveable { mutableFloatStateOf(prefs.getFloat("distance", 0f)) }
    var totalDuration by rememberSaveable { mutableLongStateOf(prefs.getLong("duration", 0L)) }
    var sensitivityLevel by rememberSaveable { mutableFloatStateOf(1f) }
    var targetHits by rememberSaveable { mutableIntStateOf(0) }
    var targetStartedAt by rememberSaveable { mutableLongStateOf(0L) }
    var targetElapsed by rememberSaveable { mutableLongStateOf(0L) }
    var selectedDrill by rememberSaveable { mutableStateOf("") }
    val latencySamples = remember { mutableStateListOf<Long>() }
    val joystickLatencySamples = remember { mutableStateListOf<Long>() }
    val rapidTouchSamples = remember { mutableStateListOf<Long>() }
    val rapidTouchGaps = remember { mutableStateListOf<Long>() }

    LaunchedEffect(selectedHero, swipeCount, tapCount, drillReps, totalDistance, totalDuration) {
        prefs.edit().putString("hero", selectedHero).putInt("swipes", swipeCount)
            .putInt("taps", tapCount).putInt("drills", drillReps)
            .putFloat("distance", totalDistance).putLong("duration", totalDuration).apply()
    }

    val hero = heroList.first { it.name == selectedHero }
    val averageSpeed = if (totalDuration > 0L) totalDistance / (totalDuration / 1000f) else 0f

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Night) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101A35), Night)))) {
                when (page) {
                    "sensitivity" -> SensitivityPage(
                        level = sensitivityLevel,
                        onLevelChange = { sensitivityLevel = it },
                        swipeCount = swipeCount,
                        averageSpeed = averageSpeed,
                        onSwipe = { distance, duration ->
                            swipeCount++
                            totalDistance += distance
                            totalDuration += duration
                        },
                        onBack = { page = "home" }
                    )
                    "trainer" -> TrainerPage(
                        hero = hero,
                        selectedDrill = selectedDrill,
                        onSelectDrill = { selectedDrill = it },
                        onComplete = { drillReps++ },
                        onBack = { page = "home" }
                    )
                    "simulator" -> SimulatorPage(
                        hits = targetHits,
                        elapsed = targetElapsed,
                        onHit = {
                            if (targetHits < 10) {
                                if (targetStartedAt == 0L) targetStartedAt = System.currentTimeMillis()
                                targetHits++
                                tapCount++
                                targetElapsed = System.currentTimeMillis() - targetStartedAt
                            }
                        },
                        onReset = { targetHits = 0; targetStartedAt = 0L; targetElapsed = 0L },
                        onBack = { page = "home" }
                    )
                    "latency" -> LatencyLabPage(
                        samples = latencySamples,
                        onSample = { latencySamples.add(it) },
                        joystickSamples = joystickLatencySamples,
                        onJoystickSample = { if (joystickLatencySamples.size < 120) joystickLatencySamples.add(it) },
                        rapidTouchSamples = rapidTouchSamples,
                        rapidTouchGaps = rapidTouchGaps,
                        onRapidTouchSample = { frameMs, gapMs ->
                            if (rapidTouchSamples.size < 30) rapidTouchSamples.add(frameMs)
                            if (gapMs >= 0L && rapidTouchGaps.size < 29) rapidTouchGaps.add(gapMs)
                        },
                        onReset = { latencySamples.clear(); joystickLatencySamples.clear(); rapidTouchSamples.clear(); rapidTouchGaps.clear() },
                        onBack = { page = "home" }
                    )
                    "optimizer" -> RealGameOptimizerPage(onBack = { page = "home" })
                    "heroProfile" -> HeroControlProfilePage(heroName = selectedHero, onBack = { page = "home" })
                    "performance" -> PerformancePage(swipeCount, tapCount, drillReps, averageSpeed) { page = "home" }
                    "coach" -> CoachPage(swipeCount, drillReps, averageSpeed) { page = "home" }
                    else -> HomePage(
                        selectedHero = selectedHero,
                        onSelectHero = { selectedHero = it },
                        openSensitivity = { page = "sensitivity" },
                        openTrainer = { page = "trainer" },
                        openSimulator = { page = "simulator" },
                        openPerformance = { page = "performance" },
                        openOptimizer = { page = "optimizer" },
                        openHeroProfile = { page = "heroProfile" },
                        openLatency = { page = "latency" },
                        openCoach = { page = "coach" },
                        onEnableOverlay = onEnableOverlay,
                        onStopOverlay = onStopOverlay,
                        onStartCapture = onStartCapture,
                        onStopCapture = onStopCapture,
                        swipes = swipeCount,
                        drills = drillReps
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePage(
    selectedHero: String, onSelectHero: (String) -> Unit,
    openSensitivity: () -> Unit, openTrainer: () -> Unit, openSimulator: () -> Unit,
    openPerformance: () -> Unit, openCoach: () -> Unit, openLatency: () -> Unit,
    openOptimizer: () -> Unit, openHeroProfile: () -> Unit,
    onEnableOverlay: () -> Unit, onStopOverlay: () -> Unit,
    onStartCapture: () -> Unit, onStopCapture: () -> Unit,
    swipes: Int, drills: Int
) {
    val hero = heroList.first { it.name == selectedHero }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(Brush.linearGradient(listOf(Blue, Violet)), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                Text("SL", color = Night, fontWeight = FontWeight.Black)
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text("MLBB SKILLLAB", color = White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                Text("FANNY ASSISTIVETOUCH • v0.9", color = Muted, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("● READY", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
        Text("LEVEL UP YOUR", color = Muted, fontSize = 12.sp, letterSpacing = 2.sp)
        Text("MECHANICS.", color = White, fontWeight = FontWeight.Black, fontSize = 32.sp)
        Text("Train smarter. Move faster. Play cleaner.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))
        SectionTitle("SELECT YOUR HERO", "Four heroes supported")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            heroList.forEach { item ->
                FilterChip(selected = selectedHero == item.name, onClick = { onSelectHero(item.name) },
                    label = { Text(item.name, fontSize = 10.sp, fontWeight = FontWeight.Bold) })
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = PanelAlt), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp).background(Brush.linearGradient(listOf(Violet, Blue)), CircleShape), contentAlignment = Alignment.Center) {
                    Text(hero.mark, color = Night, fontSize = 24.sp, fontWeight = FontWeight.Black)
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text(hero.name.uppercase(), color = White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text("ASSASSIN", color = Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(hero.specialty, color = Muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        SectionTitle("TRAINING MODULES", "Interactive practice tools • local progress")
        Spacer(Modifier.height(10.dp))
        FeatureCard("01", "Sensitivity Finder", "Measure swipe distance, duration, and average speed.", "TUNE", openSensitivity)
        FeatureCard("02", "Mechanical Trainer", "Hero-specific drills with repetition tracking.", "TRAIN", openTrainer)
        FeatureCard("03", "Sensitivity Simulator", "Complete a 10-target touch-response challenge.", "TEST", openSimulator)
        FeatureCard("04", "Coach Insights", "Offline practice suggestions from your recorded results.", "COACH", openCoach)
        FeatureCard("05", "Performance Analyzer", "Review your practice totals and movement metrics.", "STATS", openPerformance)
        FeatureCard("06", "Latency Lab", "Measure touch-to-next-frame response inside SkillLab.", "TEST", openLatency)
        FeatureCard("07", "Real Game Optimizer", "Check display refresh, thermal state, and Samsung game settings.", "OPTIMIZE", openOptimizer)
        FeatureCard("08", "Hero Control Profiles", "Save and compare your manually applied MLBB control settings per hero.", "PROFILES", openHeroProfile)
        Spacer(Modifier.height(18.dp))
        SectionTitle("LIVE COMPANION", "Floating tools for practice sessions")
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("FLOATING ASSISTANT", color = White, fontWeight = FontWeight.Bold)
                Text("Enable the movable SkillLab bubble above your game. Android will ask for overlay permission.", color = Muted, fontSize = 12.sp)
                Button(onClick = onEnableOverlay, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Text("Enable floating assistant", color = White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onStopOverlay, modifier = Modifier.fillMaxWidth()) { Text("Stop floating assistant", color = White) }
                HorizontalDivider(color = Color(0xFF29334D))
                Text("SCREEN CAPTURE", color = White, fontWeight = FontWeight.Bold)
                Text("Capture requires Android consent. Practice metrics stay on this device; screenshots are not uploaded.", color = Muted, fontSize = 12.sp)
                Button(onClick = onStartCapture, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
                    Text("Start screen capture", color = Night, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onStopCapture, modifier = Modifier.fillMaxWidth()) { Text("Stop screen capture", color = White) }
            }
        }
        Spacer(Modifier.height(18.dp))
        SectionTitle("PERFORMANCE SNAPSHOT", "Saved locally on this phone")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("SWIPES", swipes.toString(), Modifier.weight(1f))
            StatCard("DRILLS", drills.toString(), Modifier.weight(1f))
            StatCard("HERO", selectedHero.uppercase(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun SensitivityPage(
    level: Float, onLevelChange: (Float) -> Unit, swipeCount: Int, averageSpeed: Float,
    onSwipe: (Float, Long) -> Unit, onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        BackHeader("SENSITIVITY FINDER", onBack)
        Spacer(Modifier.height(18.dp))
        Text("PRACTICE CONTROL PROFILE", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Practice multiplier only. It does not change MLBB settings.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Text("Swipe gain • ${String.format("%.2f", level)}x", color = Violet, fontWeight = FontWeight.Bold)
        Slider(value = level, onValueChange = onLevelChange, valueRange = 0.5f..2f,
            colors = SliderDefaults.colors(thumbColor = Violet, activeTrackColor = Blue))
        Spacer(Modifier.height(12.dp))
        Text("SWIPE TEST PAD", color = White, fontWeight = FontWeight.Bold)
        Text("Drag your finger across the pad. Repeat short, medium, and long swipes.", color = Muted, fontSize = 12.sp)
        SwipePad(onSwipe, Modifier.fillMaxWidth().height(250.dp))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("SWIPES", swipeCount.toString(), Modifier.weight(1f))
            StatCard("AVG SPEED", if (averageSpeed > 0f) "${averageSpeed.roundToInt()} px/s" else "--", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        CoachNote(if (swipeCount < 5) "Complete at least 5 controlled swipes before comparing results. Keep your posture and finger consistent."
            else if (averageSpeed < 250f) "Your recorded swipe pace is relatively controlled. Try another set with slightly longer swipes and compare consistency."
            else "Your recorded swipe pace is relatively fast. Try short, deliberate movements and compare repeatability.")
        Text("Use these results as practice indicators. Confirm any sensitivity adjustment inside MLBB Training Camp.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun TrainerPage(
    hero: Hero, selectedDrill: String, onSelectDrill: (String) -> Unit,
    onComplete: () -> Unit, onBack: () -> Unit
) {
    var sessionReps by rememberSaveable(hero.name, selectedDrill) { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        BackHeader("${hero.name.uppercase()} TRAINER", onBack)
        Spacer(Modifier.height(8.dp))
        Text(hero.specialty, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        Text("CHOOSE A DRILL", color = White, fontWeight = FontWeight.Bold)
        hero.drills.forEach { drill ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)
                .background(if (selectedDrill == drill) PanelAlt else Panel, RoundedCornerShape(12.dp))
                .clickable { onSelectDrill(drill) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(drill, color = if (selectedDrill == drill) White else Muted, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                if (selectedDrill == drill) Text("SELECTED", color = Blue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(16.dp))
        CoachNote("Perform this drill in MLBB Training Camp. Tap Record after each clean repetition. Repetitions are self-reported; the app does not yet verify the in-game movement.")
        Spacer(Modifier.height(16.dp))
        Text("SESSION REPETITIONS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(sessionReps.toString(), color = White, fontSize = 42.sp, fontWeight = FontWeight.Black)
        Button(onClick = { sessionReps++; onComplete() }, enabled = selectedDrill.isNotBlank(),
            modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
            Text("Record clean repetition", color = White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SimulatorPage(hits: Int, elapsed: Long, onHit: () -> Unit, onReset: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        BackHeader("SENSITIVITY SIMULATOR", onBack)
        Spacer(Modifier.height(12.dp))
        Text("10-TARGET TOUCH CHALLENGE", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Tap the target ten times. This measures touch response in SkillLab, not MLBB aim directly.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(progress = { hits / 10f }, modifier = Modifier.fillMaxWidth(), color = Blue, trackColor = PanelAlt)
        Spacer(Modifier.height(8.dp))
        Text("$hits / 10 targets", color = Violet, fontWeight = FontWeight.Bold)
        Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 14.dp).background(Panel, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
            if (hits < 10) {
                Button(onClick = onHit, modifier = Modifier.size(145.dp), shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Text("TAP\nTARGET", color = White, fontWeight = FontWeight.Black, fontSize = 17.sp)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CHALLENGE COMPLETE", color = Green, fontWeight = FontWeight.Black)
                    Text("${String.format("%.2f", elapsed / 1000f)} sec", color = White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                    Text("Reset to try again.", color = Muted, fontSize = 12.sp)
                }
            }
        }
        Button(onClick = onReset, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
            Text("Reset challenge", color = Night, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LatencyLabPage(
    samples: List<Long>,
    onSample: (Long) -> Unit,
    joystickSamples: List<Long>,
    onJoystickSample: (Long) -> Unit,
    rapidTouchSamples: List<Long>,
    rapidTouchGaps: List<Long>,
    onRapidTouchSample: (Long, Long) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val sorted = samples.sorted()
    val average = if (sorted.isNotEmpty()) sorted.average() else 0.0
    val worst = sorted.maxOrNull() ?: 0L
    val p95 = if (sorted.isNotEmpty()) sorted[((sorted.size - 1) * 0.95).toInt()] else 0L
    val currentSampleCount by rememberUpdatedState(samples.size)
    val sortedJoystick = joystickSamples.sorted()
    val joystickAverage = if (sortedJoystick.isNotEmpty()) sortedJoystick.average() else 0.0
    val joystickP95 = if (sortedJoystick.isNotEmpty()) sortedJoystick[((sortedJoystick.size - 1) * 0.95).toInt()] else 0L
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        BackHeader("LATENCY LAB", onBack)
        Spacer(Modifier.height(12.dp))
        Text("TOUCH RESPONSE CHECK", color = White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text("Tap the test pad 30 times. SkillLab records the time from touch-down to the next app frame.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { (samples.size.coerceAtMost(30)) / 30f },
            modifier = Modifier.fillMaxWidth(),
            color = Blue,
            trackColor = PanelAlt
        )
        Spacer(Modifier.height(8.dp))
        Text("${samples.size.coerceAtMost(30)} / 30 taps", color = Violet, fontWeight = FontWeight.Bold)
        Box(
            Modifier.fillMaxWidth().height(230.dp).padding(vertical = 12.dp)
                .background(Brush.linearGradient(listOf(Color(0xFF1A2850), PanelAlt)), RoundedCornerShape(22.dp))
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        if (currentSampleCount < 30) {
                            val downTime = SystemClock.uptimeMillis()
                            Choreographer.getInstance().postFrameCallback { frameTimeNanos ->
                                val nextFrameTime = frameTimeNanos / 1_000_000L
                                onSample((nextFrameTime - downTime).coerceAtLeast(0L))
                            }
                        }
                        tryAwaitRelease()
                    })
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TAP HERE", color = White, fontWeight = FontWeight.Black, fontSize = 25.sp)
                Text("Tap steadily • don't swipe", color = Muted, fontSize = 11.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("AVG", if (sorted.isNotEmpty()) "${String.format("%.1f", average)} ms" else "--", Modifier.weight(1f))
            StatCard("P95", if (sorted.isNotEmpty()) "${p95} ms" else "--", Modifier.weight(1f))
            StatCard("MAX", if (sorted.isNotEmpty()) "${worst} ms" else "--", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        if (samples.size >= 30) {
            CoachNote("Test complete. Repeat once with screen capture OFF and once with screen capture ON. Compare the averages and P95 values. Use the same brightness, refresh-rate setting, and background-app state.")
        } else {
            CoachNote("Complete all 30 taps. For a fair comparison, repeat the test under the same conditions. The measurement includes app scheduling and display-frame timing.")
        }
        Spacer(Modifier.height(18.dp))
        Text("JOYSTICK DRAG TEST", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Press and drag around the pad like moving an in-game joystick. We sample movement-event to next-frame timing.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text("${joystickSamples.size.coerceAtMost(120)} / 120 movement samples", color = Violet, fontWeight = FontWeight.Bold)
        JoystickResponsePad(
            enabled = joystickSamples.size < 120,
            onMovementSample = onJoystickSample,
            sampleCount = joystickSamples.size,
            modifier = Modifier.fillMaxWidth().height(230.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("DRAG AVG", if (sortedJoystick.isNotEmpty()) "${String.format("%.1f", joystickAverage)} ms" else "--", Modifier.weight(1f))
            StatCard("DRAG P95", if (sortedJoystick.isNotEmpty()) "${joystickP95} ms" else "--", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        CoachNote("Compare joystick drag results with tap results. If both remain stable in SkillLab while the MLBB joystick feels delayed, the cause may be specific to game rendering, touch-zone behavior, device settings, thermal/power state, or game-side processing. This test cannot isolate those causes by itself.")
        Spacer(Modifier.height(18.dp))
        Text("RAPID TOUCH RE-ENTRY", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Tap, release, then tap again as quickly as you comfortably can. Repeat 30 times to inspect how quickly this app receives separate touch-down events.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text("${rapidTouchSamples.size.coerceAtMost(30)} / 30 touch-down events", color = Violet, fontWeight = FontWeight.Bold)
        RapidTouchReentryPad(
            sampleCount = rapidTouchSamples.size,
            onSample = onRapidTouchSample,
            modifier = Modifier.fillMaxWidth().height(190.dp)
        )
        val sortedGaps = rapidTouchGaps.sorted()
        val averageGap = if (sortedGaps.isNotEmpty()) sortedGaps.average() else 0.0
        val p95Gap = if (sortedGaps.isNotEmpty()) sortedGaps[((sortedGaps.size - 1) * 0.95).toInt()] else 0L
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("RE-TOUCH AVG", if (sortedGaps.isNotEmpty()) "${String.format("%.1f", averageGap)} ms" else "--", Modifier.weight(1f))
            StatCard("RE-TOUCH P95", if (sortedGaps.isNotEmpty()) "${p95Gap} ms" else "--", Modifier.weight(1f))
        }
        val sortedRapidFrame = rapidTouchSamples.sorted()
        val rapidFrameAvg = if (sortedRapidFrame.isNotEmpty()) sortedRapidFrame.average() else 0.0
        CoachNote(if (rapidTouchSamples.size >= 30) "Test complete. Check that you deliberately performed 30 separate tap-release-tap actions. The event counter records touch-downs received by SkillLab; it cannot see touches MLBB may have missed. Repeat with the same rhythm and compare consistency."
            else "Complete 30 quick but separate tap-release-tap actions. Do not hold your finger down between taps. A touch-down event is counted only when Android delivers a new gesture to SkillLab.")
        if (sortedRapidFrame.isNotEmpty()) {
            Text("Touch-down to next app frame average: ${String.format("%.1f", rapidFrameAvg)} ms", color = Blue, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
        CoachNote("Important: all these are app-level measurements. They do not directly measure MLBB input latency or prove a missed game touch. Android may coalesce or route input differently across apps. SkillLab cannot change the game's touch pipeline or overclock the screen.")
        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
            Text("Reset test", color = White)
        }
    }
}

@Composable
private fun RapidTouchReentryPad(
    sampleCount: Int,
    onSample: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentCount by rememberUpdatedState(sampleCount)
    Box(
        modifier
            .padding(vertical = 10.dp)
            .background(Brush.linearGradient(listOf(Color(0xFF1A2850), PanelAlt)), RoundedCornerShape(22.dp))
            .pointerInput(Unit) {
                var previousUpTime = 0L
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downTime = down.uptimeMillis
                    val gap = if (previousUpTime > 0L) (downTime - previousUpTime).coerceAtLeast(0L) else -1L
                    if (currentCount < 30) {
                        Choreographer.getInstance().postFrameCallback { frameTimeNanos ->
                            val frameMs = frameTimeNanos / 1_000_000L
                            onSample((frameMs - downTime).coerceAtLeast(0L), gap)
                        }
                    }
                    var allReleased = false
                    while (!allReleased) {
                        val event = awaitPointerEvent()
                        allReleased = event.changes.none { it.pressed }
                        if (allReleased) {
                            previousUpTime = event.changes.maxOfOrNull { it.uptimeMillis } ?: SystemClock.uptimeMillis()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TAP • RELEASE • TAP", color = White, fontWeight = FontWeight.Black, fontSize = 19.sp)
            Spacer(Modifier.height(6.dp))
            Text("Repeat quickly • keep each touch separate", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            Text("$sampleCount / 30", color = Violet, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
    }
}

@Composable
private fun JoystickResponsePad(
    enabled: Boolean,
    onMovementSample: (Long) -> Unit,
    sampleCount: Int,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val currentSampleCount by rememberUpdatedState(sampleCount)
    Box(
        modifier.padding(vertical = 10.dp).background(Panel, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(174.dp)
                .background(Brush.radialGradient(listOf(Color(0xFF263A68), Color(0xFF111A31))), CircleShape)
                .pointerInput(enabled) {
                    detectDragGestures(
                        onDragStart = { knobOffset = Offset.Zero },
                        onDragEnd = { knobOffset = Offset.Zero },
                        onDragCancel = { knobOffset = Offset.Zero },
                        onDrag = { change, amount ->
                            change.consume()
                            val radius = 58f
                            knobOffset = Offset(
                                (knobOffset.x + amount.x).coerceIn(-radius, radius),
                                (knobOffset.y + amount.y).coerceIn(-radius, radius)
                            )
                            if (enabled && currentSampleCount < 120) {
                                val eventTimeMs = change.uptimeMillis
                                Choreographer.getInstance().postFrameCallback { frameTimeNanos ->
                                    onMovementSample(((frameTimeNanos / 1_000_000L) - eventTimeMs).coerceAtLeast(0L))
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.offset { IntOffset(knobOffset.x.toInt(), knobOffset.y.toInt()) }
                    .size(62.dp)
                    .background(Brush.linearGradient(listOf(Blue, Violet)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("SL", color = Night, fontWeight = FontWeight.Black)
            }
        }
        Text(
            if (enabled) "DRAG LIKE A JOYSTICK" else "SAMPLE LIMIT REACHED",
            color = Muted,
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
        )
    }
}

@Composable
private fun RealGameOptimizerPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val displayManager = remember { context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager }
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var refreshRate by remember { mutableFloatStateOf(0f) }
    var supportedRates by remember { mutableStateOf("") }
    var thermal by remember { mutableStateOf("Unknown") }
    var powerSave by remember { mutableStateOf(false) }
    var battery by remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) {
        while (true) {
            val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
            refreshRate = display?.refreshRate ?: 0f
            supportedRates = display?.supportedModes
                ?.map { it.refreshRate.toInt() }
                ?.distinct()
                ?.sortedDescending()
                ?.joinToString(" / ") { "$it Hz" } ?: "Unavailable"
            powerSave = powerManager.isPowerSaveMode
            thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                when (powerManager.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> "Normal"
                    PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                    PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                    PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                    PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                    PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                    else -> "Unknown"
                }
            } else "Not available on this Android version"
            val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            battery = if (level >= 0 && scale > 0) (level * 100) / scale else -1
            delay(1500)
        }
    }

    fun openSettings(action: String) {
        try {
            context.startActivity(Intent(action))
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun openSamsungGamingHub() {
        val launch = context.packageManager.getLaunchIntentForPackage("com.samsung.android.game.gamehome")
        if (launch != null) context.startActivity(launch)
        else openSettings(Settings.ACTION_SETTINGS)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        BackHeader("REAL GAME OPTIMIZER", onBack)
        Spacer(Modifier.height(12.dp))
        Text("LIVE DEVICE STATUS", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Read-only checks from Android. No root, hidden API, or game modification.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("CURRENT DISPLAY", if (refreshRate > 0f) "${refreshRate.toInt()} Hz" else "--", Modifier.weight(1f))
            StatCard("BATTERY", if (battery >= 0) "$battery%" else "--", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Card(colors = CardDefaults.cardColors(containerColor = PanelAlt), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("SUPPORTED DISPLAY MODES", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(supportedRates, color = White, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = Color(0xFF29334D))
                Text("THERMAL STATUS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(thermal, color = if (thermal == "Normal") Green else Violet, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = Color(0xFF29334D))
                Text("ANDROID POWER SAVER", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(if (powerSave) "ON — may restrict performance" else "OFF", color = if (powerSave) Violet else Green, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("SAFE OPTIMIZATION CHECKLIST", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        CoachNote("1. Set Settings → Display → Motion smoothness to Adaptive. Confirm the current display rate above after returning. Adaptive can change refresh rate dynamically; it does not guarantee MLBB renders at 120 FPS.")
        Spacer(Modifier.height(8.dp))
        CoachNote("2. If you use a screen protector, check Settings → Display → Touch sensitivity. Turn it on only when needed for the protector. It is not a universal input-lag booster.")
        Spacer(Modifier.height(8.dp))
        CoachNote("3. In Samsung Gaming Hub → Game Booster → Game optimization, test Performance against Standard. Performance can increase heat and battery use. Recheck thermal status after a practice match.")
        Spacer(Modifier.height(8.dp))
        CoachNote("4. Stop SkillLab screen capture and close unnecessary floating panels during ranked play. Capture and overlays consume resources and can themselves affect frame pacing.")
        Spacer(Modifier.height(14.dp))
        Button(onClick = { openSettings(Settings.ACTION_DISPLAY_SETTINGS) }, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
            Text("Open Display Settings", color = White, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = { openSamsungGamingHub() }, modifier = Modifier.fillMaxWidth()) {
            Text("Open Samsung Gaming Hub / Game Booster", color = White)
        }
        OutlinedButton(onClick = {
            try {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:com.mobile.legends")))
            } catch (_: Exception) { }
        }, modifier = Modifier.fillMaxWidth()) {
            Text("Open MLBB App Info", color = White)
        }
        Spacer(Modifier.height(10.dp))
        CoachNote("FPS note: this screen does not claim to read MLBB's actual rendered FPS. Use Samsung Game Booster / its available performance monitor or the game's own FPS display for an in-match reading. The refresh rate shown here is the display mode, not the game's FPS.")
    }
}

@Composable
private fun HeroControlProfilePage(heroName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hero_control_profiles", Context.MODE_PRIVATE) }
    var camera by rememberSaveable(heroName) {
        mutableFloatStateOf(prefs.getFloat("${heroName}_camera", 50f))
    }
    var wheel by rememberSaveable(heroName) {
        mutableFloatStateOf(prefs.getFloat("${heroName}_wheel", 50f))
    }
    var slip by rememberSaveable(heroName) {
        mutableFloatStateOf(prefs.getFloat("${heroName}_slip", 50f))
    }
    var saved by rememberSaveable(heroName) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        BackHeader("${heroName.uppercase()} PROFILE", onBack)
        Spacer(Modifier.height(12.dp))
        Text("IN-GAME CONTROL RECORD", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Copy the values you actually set inside MLBB. SkillLab stores a record; it does not write settings into the game.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Text("Camera sensitivity • ${camera.toInt()}", color = Violet, fontWeight = FontWeight.Bold)
        Slider(value = camera, onValueChange = { camera = it; saved = false }, valueRange = 0f..100f, steps = 99,
            colors = SliderDefaults.colors(thumbColor = Violet, activeTrackColor = Blue))
        Text("Skill wheel size • ${wheel.toInt()}", color = Violet, fontWeight = FontWeight.Bold)
        Slider(value = wheel, onValueChange = { wheel = it; saved = false }, valueRange = 0f..100f, steps = 99,
            colors = SliderDefaults.colors(thumbColor = Violet, activeTrackColor = Blue))
        Text("Skill slide protection • ${slip.toInt()}", color = Violet, fontWeight = FontWeight.Bold)
        Slider(value = slip, onValueChange = { slip = it; saved = false }, valueRange = 0f..100f, steps = 99,
            colors = SliderDefaults.colors(thumbColor = Violet, activeTrackColor = Blue))
        Spacer(Modifier.height(8.dp))
        CoachNote("These three sliders are a notebook for your in-game values, not live MLBB controls. Open MLBB → Settings → Controls / Skill Settings, adjust one option at a time, then record the exact values here. Menu names and available controls can vary by game build.")
        Spacer(Modifier.height(10.dp))
        CoachNote(when (heroName) {
            "Fanny" -> "Fanny test: in Training Camp, repeat the same two-cable route ten times. Record clean cable hits, missed cables, energy left, and whether a fast direction change is registered."
            "Ling" -> "Ling test: repeat the same wall-to-wall route ten times. Record failed wall attachments, direction corrections, and time to complete the route."
            "Lancelot" -> "Lancelot test: repeat the same dash route and skill sequence ten times. Record missed target dashes and unintended direction changes."
            else -> "Hayabusa test: repeat the same shadow placement and return sequence ten times. Record failed shadow switches and unintended direction changes."
        })
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            prefs.edit()
                .putFloat("${heroName}_camera", camera)
                .putFloat("${heroName}_wheel", wheel)
                .putFloat("${heroName}_slip", slip)
                .apply()
            saved = true
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
            Text(if (saved) "Profile Saved" else "Save $heroName Profile", color = White, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = {
            val launch = context.packageManager.getLaunchIntentForPackage("com.mobile.legends")
            if (launch != null) context.startActivity(launch)
        }, modifier = Modifier.fillMaxWidth()) {
            Text("Open Mobile Legends", color = White)
        }
        Text("A/B rule: change only one in-game setting per test block. Keep the same hero, route, device temperature, and graphics settings. Compare clean repetitions before keeping a change.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun PerformancePage(swipes: Int, taps: Int, drills: Int, averageSpeed: Float, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        BackHeader("PERFORMANCE ANALYZER", onBack)
        Spacer(Modifier.height(18.dp))
        Text("YOUR PRACTICE TOTALS", color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("SWIPES", swipes.toString(), Modifier.weight(1f))
            StatCard("TAPS", taps.toString(), Modifier.weight(1f))
            StatCard("DRILLS", drills.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("AVERAGE SWIPE SPEED", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(if (averageSpeed > 0f) "${averageSpeed.roundToInt()} px/sec" else "--", color = White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                Text("Calculated from drag distance divided by drag duration in the SkillLab test pad.", color = Muted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        CoachNote("Practice metrics are stored locally on this device. They measure activity inside SkillLab, not actual match performance.")
    }
}

@Composable
private fun CoachPage(swipes: Int, drills: Int, averageSpeed: Float, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        BackHeader("COACH INSIGHTS", onBack)
        Spacer(Modifier.height(14.dp))
        Text("OFFLINE TRAINING COACH", color = Violet, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Text("Your next practice focus", color = White, fontSize = 23.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(14.dp))
        CoachNote(when {
            swipes < 5 -> "Start with Sensitivity Finder and complete at least five controlled swipes. Keep your finger and posture consistent."
            averageSpeed < 250f -> "Your current swipe pace is controlled. Repeat with slightly longer swipes and compare whether the movement stays consistent."
            else -> "Your recorded swipe pace is high. Practice deliberate short and medium swipes, prioritizing repeatability over raw speed."
        })
        Spacer(Modifier.height(12.dp))
        CoachNote(if (drills < 10) "Choose one hero drill and record ten clean repetitions in Training Camp. Stop if execution quality drops."
            else "You have recorded ten or more drill repetitions. Rotate to another drill and compare your consistency.")
        Spacer(Modifier.height(12.dp))
        Text("These are rule-based offline suggestions, not a connected generative AI coach. In-game actions are not automatically detected.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun SwipePad(onSwipe: (Float, Long) -> Unit, modifier: Modifier = Modifier) {
    var lastDistance by remember { mutableFloatStateOf(0f) }
    var lastDuration by remember { mutableLongStateOf(0L) }
    Box(modifier.padding(vertical = 10.dp)
        .background(Brush.linearGradient(listOf(Color(0xFF1A2850), PanelAlt)), RoundedCornerShape(22.dp))
        .pointerInput(Unit) {
            var distance = 0f
            var startedAt = 0L
            detectDragGestures(
                onDragStart = { distance = 0f; startedAt = System.currentTimeMillis() },
                onDragEnd = {
                    val duration = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
                    lastDistance = distance
                    lastDuration = duration
                    onSwipe(distance, duration)
                },
                onDragCancel = { distance = 0f },
                onDrag = { change, amount -> change.consume(); distance += hypot(amount.x, amount.y) }
            )
        }, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("DRAG ANYWHERE", color = White, fontWeight = FontWeight.Black, fontSize = 18.sp)
            Text("Swipe here to record your movement", color = Muted, fontSize = 11.sp)
            if (lastDuration > 0L) {
                Spacer(Modifier.height(12.dp))
                Text("${lastDistance.roundToInt()} px • ${lastDuration} ms", color = Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun BackHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("‹", color = Blue, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
        Text(title, color = White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
    }
}

@Composable
private fun CoachNote(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = PanelAlt), shape = RoundedCornerShape(16.dp)) {
        Text(message, color = Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(15.dp))
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column {
        Text(title, color = White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 0.8.sp)
        Text(subtitle, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun FeatureCard(number: String, title: String, description: String, action: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(number, color = Violet, fontWeight = FontWeight.Black, fontSize = 20.sp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(description, color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
            }
            Text(action, color = Blue, fontWeight = FontWeight.Bold, fontSize = 9.sp)
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = PanelAlt), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
