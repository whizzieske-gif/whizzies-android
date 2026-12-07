package com.example.myapplication

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeTab(
    name: String, stats: Stats, library: List<MaterialMeta>, events: List<GroupEvent>,
    onDaily: () -> Unit, onOpen: (String) -> Unit, onGo: (tab: Int, sub: Int) -> Unit
) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greet = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val first = name.trim().split(" ").firstOrNull().orEmpty()
    val btn = ButtonDefaults.buttonColors(containerColor = WzGold, contentColor = WzNavy)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (first.isBlank()) greet else "$greet,\n$first 🔥",
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
                )
                Text("Keep learning, keep winning!", style = MaterialTheme.typography.labelLarge)
            }
            Avatar(name, 64.dp)
        }
        Spacer(Modifier.height(16.dp))

        // Daily challenge
        Card(
            Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = WzGreen, contentColor = WzWhite)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("📅  Daily Challenge", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                if (library.isEmpty()) {
                    Text("Upload your notes to unlock your daily challenge.")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { onGo(1, 0) }, colors = btn) { Text("Upload notes") }
                } else {
                    Text("${Store.QUALIFY} questions · about 5 min")
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { minOf(1f, stats.todayCount / Store.QUALIFY.toFloat()) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = WzGold, trackColor = WzWhite.copy(alpha = 0.3f)
                    )
                    Text(
                        "${minOf(stats.todayCount, Store.QUALIFY)}/${Store.QUALIFY} answered today",
                        style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onDaily, colors = btn, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Start Quiz →") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("🔥", "${stats.streak}", "Day streak", Modifier.weight(1f))
            StatTile("🎯", stats.accuracy?.let { "$it%" } ?: "–", "Accuracy", Modifier.weight(1f))
        }
        Text(
            "Streak rule: answer ${Store.QUALIFY} questions in a day to keep it going.",
            style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp)
        )

        if (library.isNotEmpty()) {
            SectionTitle("Continue learning", "See all") { onGo(1, 0) }
            library.take(3).forEach { m ->
                WzCard(Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = { onOpen(m.id) }) {
                    Column(Modifier.padding(14.dp)) {
                        Text(m.name, fontWeight = FontWeight.Bold, maxLines = 1)
                        val acc = if (m.answered == 0) null else m.correct * 100 / m.answered
                        Text(
                            if (acc == null) "Not practised yet · tap for a quiz" else "$acc% accuracy · ${m.answered} answered",
                            style = MaterialTheme.typography.labelMedium
                        )
                        if (acc != null) {
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { acc / 100f },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = WzPrimary, trackColor = WzPale
                            )
                        }
                    }
                }
            }
        }

        SectionTitle("Quick actions")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickTile("⬆️", "Upload notes", Modifier.weight(1f)) { onGo(1, 0) }
            QuickTile("⚔️", "Join match", Modifier.weight(1f)) { onGo(2, 0) }
            QuickTile("👥", "My group", Modifier.weight(1f)) { onGo(3, 0) }
            QuickTile("📖", "Library", Modifier.weight(1f)) { onGo(3, 3) }
        }

        if (events.isNotEmpty()) {
            SectionTitle("Upcoming discussions", "View") { onGo(3, 0) }
            events.take(2).forEach { e ->
                WzCard(Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = { onGo(3, 0) }) {
                    Column(Modifier.padding(14.dp)) {
                        Text(e.title, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            SimpleDateFormat("EEE d MMM · HH:mm", Locale.getDefault()).format(Date(e.startsAt)) + " · by ${e.by}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun QuickTile(icon: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    WzCard(modifier, onClick = onClick) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 4.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 22.sp)
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}
