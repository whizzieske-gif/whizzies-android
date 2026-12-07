package com.example.myapplication

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProfileTab(
    a: AuthUi, vm: QuizVm, stats: Stats, reminder: ReminderPref,
    planLabel: String, onPlans: () -> Unit, onSignOut: () -> Unit,
    onChangeGroup: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val g = a.group
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun enable(h: Int, m: Int) {
        if (Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(ctx)) {
            perm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vm.setReminder(true, h, m)
    }

    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("menu") }
    androidx.activity.compose.BackHandler(enabled = page != "menu") { page = "menu" }
    val scored = vm.library.filter { it.answered > 0 }
        .sortedByDescending { it.correct.toFloat() / it.answered }
    val weakest = scored.filter { it.answered >= 5 }
        .minByOrNull { it.correct.toFloat() / it.answered }
        ?.takeIf { it.correct * 100 / it.answered < 80 }

    var isAdmin by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isAdmin = checkAdmin() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        if (page != "menu") {
            TextButton(onClick = { page = "menu" }) { Text("‹  Profile") }
        }
        if (page == "progress") {
        // Progress
        SectionTitle("Your progress")
        WzCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { (stats.accuracy ?: 0) / 100f },
                        modifier = Modifier.size(92.dp), strokeWidth = 9.dp,
                        color = WzPrimary, trackColor = WzPale
                    )
                    Text(
                        stats.accuracy?.let { "$it%" } ?: "–",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(18.dp))
                Column {
                    Text("🔥 ${stats.streak} day streak", fontWeight = FontWeight.Bold)
                    Text("Best: ${stats.best} days", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("${stats.answered} answered · ${stats.correct} correct", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        ProgressChart(stats.answered)

        if (weakest != null) {
            Spacer(Modifier.height(10.dp))
            WzCard(Modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.tertiaryContainer) {
                Column(Modifier.padding(14.dp)) {
                    Text("Focus area", fontWeight = FontWeight.Bold)
                    Text(
                        "${weakest.name} is at ${weakest.correct * 100 / weakest.answered}%. A short revision round will help.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.startQuiz(weakest.id) }) { Text("Practise now") }
                }
            }
        }

        if (scored.isNotEmpty()) {
            SectionTitle("Performance by notes")
            scored.forEach { m ->
                val pct = m.correct * 100 / m.answered
                Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(m.name, maxLines = 1, modifier = Modifier.weight(1f))
                        Text("$pct%", fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (pct >= 70) WzPrimary else WzGold, trackColor = WzPale
                    )
                }
            }
        }

        } else if (page == "settings") {
        // Settings
        SectionTitle("Settings")
        WzCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                Arrangement.SpaceBetween, Alignment.CenterVertically
            ) {
                Column {
                    Text("Daily reminder", fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        TimePickerDialog(ctx, { _, h, m -> enable(h, m) }, reminder.hour, reminder.minute, true).show()
                    }) { Text("%02d:%02d  (tap to change)".format(reminder.hour, reminder.minute)) }
                }
                Switch(
                    checked = reminder.on,
                    onCheckedChange = { on ->
                        if (on) enable(reminder.hour, reminder.minute)
                        else vm.setReminder(false, reminder.hour, reminder.minute)
                    }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        WzCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                TextButton(onClick = { vm.testAi() }) { Text("Test AI connection") }
                vm.aiStatus?.let {
                    Text(
                        it,
                        color = if (it.startsWith("✓")) WzPrimary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

            TextButton(onClick = onChangeGroup) { Text("Join another study group") }
        } else if (page == "awards") {
            SectionTitle("Achievements")
            listOf(
                Triple("🎯", "First answer", stats.answered >= 1),
                Triple("💯", "100 questions answered", stats.answered >= 100),
                Triple("🔥", "3-day streak", stats.best >= 3),
                Triple("🏆", "7-day streak", stats.best >= 7),
                Triple("👑", "30-day streak", stats.best >= 30)
            ).forEach { (icon, label, won) -> MenuRow(if (won) icon else "🔒", label, if (won) "Earned" else "Locked") {} }
        } else if (page == "admin") {
            AdminScreen()
        } else if (page == "help") {
            SectionTitle("Help & Support")
            Text("• Upload notes in Study, then choose an action.\n• Answer ${Store.QUALIFY} questions a day to keep your streak.\n• Report wrong questions or messages with the ⚑ button.\n• AI can make mistakes: check key facts against your notes.")
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(g?.name.orEmpty(), 96.dp, editable = true)
                Spacer(Modifier.height(10.dp))
                Text(g?.name?.ifBlank { "Student" } ?: "Student", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (g != null) Text(g.course + " · " + if (g.isLeader) "Group leader" else "Member", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.height(18.dp))
            if (planLabel.isNotEmpty()) MenuRow("💳", planLabel, "›", onPlans)
            MenuRow("📊", "My Progress", "›") { page = "progress" }
            MenuRow("🏆", "Achievements", "›") { page = "awards" }
            MenuRow("🎓", "Change year of study", "›", onChangeGroup)
            MenuRow("⚙️", "Settings & Notifications", "›") { page = "settings" }
            MenuRow("❓", "Help & Support", "›") { page = "help" }
            if (isAdmin) MenuRow("🛡️", "Admin: reports", "›") { page = "admin" }
            MenuRow("✕", "Log Out", "", onSignOut)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MenuRow(icon: String, label: String, end: String, onClick: () -> Unit) {
    WzCard(Modifier.fillMaxWidth().padding(vertical = 3.dp), onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 20.sp)
            Spacer(Modifier.width(14.dp))
            Text(label, Modifier.weight(1f))
            Text(end, color = WzSky)
        }
    }
}
