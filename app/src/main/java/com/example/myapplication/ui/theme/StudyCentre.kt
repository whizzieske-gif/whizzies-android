package com.example.myapplication

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StudyCentre(vm: QuizVm, onPick: () -> Unit) {
    var showOpts by remember { mutableStateOf(false) }
    val lib = vm.library
    val sel = lib.firstOrNull { it.id == vm.selectedId }
    val busy = vm.ui.busy
    val ready = sel != null && !busy

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.wz_robot), null, Modifier.size(width = 76.dp, height = 110.dp), contentScale = ContentScale.Fit)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("AI Study Centre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Upload · Generate · Learn", style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(14.dp))

        Column(
            Modifier.fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        WzSky, cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
                    )
                }
                .clickable(enabled = !busy, onClick = onPick)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("☁️⬆️", fontSize = 34.sp)
            Text("Upload Your Notes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("PDF, DOCX, PPTX, XLSX or text", style = MaterialTheme.typography.labelMedium)
        }
        Text("— OR —", Modifier.fillMaxWidth().padding(8.dp), textAlign = TextAlign.Center)
        Button(onClick = onPick, enabled = !busy, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Browse Files") }
        vm.notice?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = WzPrimary, style = MaterialTheme.typography.labelLarge)
        }

        if (lib.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("No notes yet. Upload a file to begin.")
        } else {
            SectionTitle("1. Pick a note")
            lib.forEach { m ->
                WzCard(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    onClick = { vm.select(m.id) }, selected = m.id == sel?.id
                ) {
                    Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.name, fontWeight = FontWeight.Bold, maxLines = 2)
                            Text(
                                if (m.answered == 0) "Not practised yet" else "${m.correct * 100 / m.answered}% accuracy · ${m.answered} answered",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        TextButton(onClick = { vm.deleteMaterial(m.id) }) { Text("Delete") }
                    }
                }
            }

            SectionTitle("2. Choose action")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile("❓", "Generate Questions", ready, Modifier.weight(1f)) { showOpts = true }
                ActionTile("📝", "Summarise Notes", ready, Modifier.weight(1f)) { sel?.let { vm.openNotes(it.id) } }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile("🃏", "Flashcards", ready, Modifier.weight(1f)) { sel?.let { vm.openFlashcards(it.id) } }
                ActionTile("💬", "Ask AI", ready, Modifier.weight(1f)) { sel?.let { vm.openNotes(it.id) } }
            }
            Spacer(Modifier.height(12.dp))
            ActionTile("🗂️", "Practise saved questions", ready, Modifier.fillMaxWidth()) { sel?.let { vm.practiseSaved(it.id) } }
        }
        OpenCourseLibrary(LocalCourse.current)
        Spacer(Modifier.height(24.dp))
    }

    if (showOpts && sel != null) {
        QuizOptionsDialog(
            onDismiss = { showOpts = false },
            onStart = { opts -> showOpts = false; vm.startQuiz(sel.id, opts) }
        )
    }
}

@Composable
private fun QuizOptionsDialog(onDismiss: () -> Unit, onStart: (QuizOpts) -> Unit) {
    var count by remember { mutableStateOf(10) }
    var diff by remember { mutableStateOf("medium") }
    var type by remember { mutableStateOf("mixed") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generate questions") },
        text = {
            Column {
                Text("How many?", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { WzChip("$it", count == it) { count = it } }
                }
                Spacer(Modifier.height(14.dp))
                Text("Difficulty", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("easy" to "Easy", "medium" to "Medium", "hard" to "Hard").forEach { (v, l) ->
                        WzChip(l, diff == v) { diff = v }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Question type", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("mixed" to "Mixed", "mcq" to "MCQ", "short" to "Short").forEach { (v, l) ->
                        WzChip(l, type == v) { type = v }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onStart(QuizOpts(count, diff, type)) }) { Text("Start") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
