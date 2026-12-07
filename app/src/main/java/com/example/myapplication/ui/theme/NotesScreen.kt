package com.example.myapplication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun NotesScreen(vm: QuizVm) {
    BackHandler { vm.closeNotes() }
    val n = vm.notes
    if (n == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text("No notes to show")
            TextButton(onClick = { vm.closeNotes() }) { Text("Back") }
        }
        return
    }
    var q by remember { mutableStateOf("") }
    val ui = vm.ui

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            TextButton(onClick = { vm.closeNotes() }) { Text("← Back") }
            TextButton(
                onClick = { vm.notesId?.let { vm.openNotes(it, force = true) } },
                enabled = !ui.busy
            ) { Text("Regenerate") }
        }
        if (ui.busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Writing new notes...")
            }
        }
        ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Text(n.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (n.summary.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth()) { Text(n.summary, Modifier.padding(14.dp)) }
        }

        n.sections.forEach { s ->
            Spacer(Modifier.height(16.dp))
            Text(
                s.heading, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
            )
            s.points.forEach { p ->
                Row(Modifier.padding(top = 4.dp)) {
                    Text("•  ")
                    Text(p, Modifier.weight(1f))
                }
            }
        }

        n.diagrams.forEach {
            Spacer(Modifier.height(16.dp))
            DiagramView(it)
        }

        if (n.keyTerms.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Key terms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            n.keyTerms.forEach { k ->
                Column(Modifier.padding(top = 6.dp)) {
                    Text(k.term, fontWeight = FontWeight.Bold)
                    Text(k.meaning)
                }
            }
        }
        if (n.mnemonics.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Mnemonics", fontWeight = FontWeight.Bold)
                    n.mnemonics.forEach { Text("• $it", Modifier.padding(top = 4.dp)) }
                }
            }
        }
        if (n.examTips.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Exam tips", fontWeight = FontWeight.Bold)
                    n.examTips.forEach { Text("• $it", Modifier.padding(top = 4.dp)) }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Button(onClick = { vm.notesId?.let { vm.openMaterial(it) } }, enabled = !ui.busy) {
            Text("Quiz me on this")
        }

        Spacer(Modifier.height(24.dp))
        Text("Ask about these notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Answers come from the notes above.", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = q, onValueChange = { q = it.take(500) },
                label = { Text("Your question") }, modifier = Modifier.weight(1f), maxLines = 3
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { vm.ask(q); q = "" },
                enabled = !vm.asking && q.isNotBlank()
            ) { Text("Ask") }
        }
        if (vm.asking) {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        vm.qa.asReversed().forEach { (question, answer) ->
            Spacer(Modifier.height(10.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(question, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(answer)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
