package com.example.myapplication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun QuizScreen(
    s: UiState,
    onMcq: (Int) -> Unit,
    onType: (String) -> Unit,
    onSubmit: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onQuit: () -> Unit
) {
    BackHandler { onQuit() }
    val q = s.questions[s.index]
    var elapsed by remember { mutableStateOf(0L) }
    LaunchedEffect(s.startedAt) {
        while (true) {
            elapsed = (System.currentTimeMillis() - s.startedAt) / 1000
            delay(1000)
        }
    }
    val last = s.index + 1 >= s.questions.size

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextButton(onClick = onQuit) { Text("✕ Quit") }
            Text("Quiz Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "%02d:%02d".format(elapsed / 60, elapsed % 60),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = WzPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (s.index + 1f) / s.questions.size },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = WzPrimary, trackColor = WzPale
        )
        Text(
            "${s.index + 1} / ${s.questions.size}",
            style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp)
        )

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            WzCard(Modifier.fillMaxWidth()) {
                Text(q.q, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))

            if (q.type == "mcq") {
                q.options.forEachIndexed { i, opt ->
                    val bg = when {
                        s.verdict == null -> if (s.picked == i) WzPale else WzWhite
                        i == q.answerIndex -> WzGood
                        s.picked == i -> WzBad
                        else -> WzWhite
                    }
                    WzCard(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        onClick = if (s.verdict == null) ({ onMcq(i) }) else null,
                        container = bg
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = s.picked == i, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Text("${'A' + i}.", fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                            Text(opt, Modifier.weight(1f))
                            if (s.verdict != null && i == q.answerIndex) Text("✓", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = s.typed, onValueChange = onType,
                    enabled = s.verdict == null && !s.busy,
                    label = { Text("Your answer") }, modifier = Modifier.fillMaxWidth()
                )
                if (s.verdict == null) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onSubmit, enabled = s.typed.isNotBlank() && !s.busy) {
                        Text(if (s.busy) "Marking..." else "Submit")
                    }
                }
            }

            s.error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = MaterialTheme.colorScheme.error) }

            s.verdict?.let { v ->
                Spacer(Modifier.height(14.dp))
                WzCard(Modifier.fillMaxWidth(), container = if (v.correct) WzGood else WzBad) {
                    Column(Modifier.padding(14.dp)) {
                        Text(if (v.correct) "Correct ✓" else "Not quite", fontWeight = FontWeight.Bold)
                        if (v.feedback.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(v.feedback)
                        }
                    }
                }
            }
            if (s.verdict != null) {
                DeepExplain(q)
                ReportQuestion(q)
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(8.dp))
        if (s.verdict != null) {
            Button(
                onClick = onNext, shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WzGreen, contentColor = WzWhite),
                modifier = Modifier.fillMaxWidth().height(58.dp)
            ) { Text(if (last) "Finish" else "Next →") }
        } else {
            OutlinedButton(
                onClick = onSkip, enabled = !s.busy, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Skip Question") }
        }
    }
}

@Composable
fun DoneScreen(s: UiState, stats: Stats, onHome: () -> Unit) {
    BackHandler { onHome() }
    val total = s.questions.size
    val pct = if (total == 0) 0 else s.score * 100 / total
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        Arrangement.Center, Alignment.CenterHorizontally
    ) {
        Text(if (pct >= 80) "🏆" else if (pct >= 50) "👏" else "💪", fontSize = 56.sp)
        Spacer(Modifier.height(8.dp))
        Text("${s.score} / $total", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
        Text("$pct% correct", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(20.dp))
        WzCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Today: ${minOf(stats.todayCount, Store.QUALIFY)}/${Store.QUALIFY} answered", fontWeight = FontWeight.Bold)
                Text("🔥 ${stats.streak}-day streak")
                Spacer(Modifier.height(4.dp))
                Text("Answer ${Store.QUALIFY} questions a day to keep your streak.", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onHome, shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text("Back to Home") }
    }
}
