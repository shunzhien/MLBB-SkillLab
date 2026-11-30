package com.skilllab.mlbb

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF080B16)
private val Panel = Color(0xFF12182A)
private val PanelAlt = Color(0xFF171F36)
private val Blue = Color(0xFF38BDF8)
private val Violet = Color(0xFF9B7BFF)
private val Muted = Color(0xFF9AA8C4)
private val White = Color(0xFFF4F7FF)

private data class Hero(val name: String, val specialty: String, val mark: String)
private val heroList = listOf(
    Hero("Fanny", "Cable accuracy • energy control", "✦"),
    Hero("Ling", "Wall movement • ultimate timing", "◈"),
    Hero("Lancelot", "Dash path • skill timing", "⚔"),
    Hero("Hayabusa", "Shadow control • target selection", "影")
)

@Composable
fun SkillLabApp(
    onEnableOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit
) {
    var selectedHero by remember { mutableStateOf("Fanny") }
    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Night) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101A35), Night)))) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(44.dp).background(Brush.linearGradient(listOf(Blue, Violet)), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) { Text("SL", color = Night, fontWeight = FontWeight.Black) }
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text("MLBB SKILLLAB", color = White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                                    Text("PERSONAL MECHANICAL TRAINER", color = Muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
                                }
                                Spacer(Modifier.weight(1f))
                                Text("● READY", color = Color(0xFF55E6A5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(24.dp))
                            Text("LEVEL UP YOUR", color = Muted, fontSize = 12.sp, letterSpacing = 2.sp)
                            Text("MECHANICS.", color = White, fontWeight = FontWeight.Black, fontSize = 32.sp)
                            Text("Train smarter. Move faster. Play cleaner.", color = Muted, fontSize = 13.sp)
                        }
                    }
                    item {
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            SectionTitle("SELECT YOUR HERO", "Four heroes supported in this first build")
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                heroList.forEach { hero ->
                                    FilterChip(
                                        selected = selectedHero == hero.name,
                                        onClick = { selectedHero = hero.name },
                                        label = { Text(hero.name, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            val hero = heroList.first { it.name == selectedHero }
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
                        }
                    }
                    item {
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            SectionTitle("TRAINING MODULES", "Your mechanical improvement toolkit")
                            Spacer(Modifier.height(10.dp))
                            FeatureCard("01", "Sensitivity Finder", "Guided tests to compare swipe speed, control, and consistency.", "TUNE")
                            FeatureCard("02", "Mechanical Trainer", "Hero-specific drills for cables, wall jumps, dashes, and shadows.", "TRAIN")
                            FeatureCard("03", "Sensitivity Simulator", "Practice target tracking, swipe distance, and reaction timing.", "SIMULATE")
                            FeatureCard("04", "AI Personal Coach", "Convert measured practice results into focused training goals.", "COACH")
                        }
                    }
                    item {
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            SectionTitle("LIVE COMPANION", "Floating tools for practice sessions")
                            Spacer(Modifier.height(10.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("FLOATING ASSISTANT", color = White, fontWeight = FontWeight.Bold)
                                    Text("Enable a movable SkillLab bubble above your game. Android will ask for overlay permission.", color = Muted, fontSize = 12.sp)
                                    Button(onClick = onEnableOverlay, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                                        Text("Enable floating assistant", color = White, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(onClick = onStopOverlay, modifier = Modifier.fillMaxWidth()) {
                                        Text("Stop floating assistant", color = White)
                                    }
                                    HorizontalDivider(color = Color(0xFF29334D))
                                    Text("SCREEN CAPTURE", color = White, fontWeight = FontWeight.Bold)
                                    Text("Capture begins only after you approve Android's system consent prompt. Frames are discarded locally in this MVP.", color = Muted, fontSize = 12.sp)
                                    Button(onClick = onStartCapture, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
                                        Text("Start screen capture", color = Night, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(onClick = onStopCapture, modifier = Modifier.fillMaxWidth()) {
                                        Text("Stop screen capture", color = White)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            SectionTitle("PERFORMANCE SNAPSHOT", "Stats will appear after training data is implemented")
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                StatCard("ACCURACY", "--", Modifier.weight(1f))
                                StatCard("REACTION", "--", Modifier.weight(1f))
                                StatCard("STREAK", "0", Modifier.weight(1f))
                            }
                            Text("No gameplay performance is measured yet. The training engine will be added after the Android foundation is tested.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
                        }
                    }
                }
            }
        }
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
private fun FeatureCard(number: String, title: String, description: String, action: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    ) {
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
            Text(value, color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
