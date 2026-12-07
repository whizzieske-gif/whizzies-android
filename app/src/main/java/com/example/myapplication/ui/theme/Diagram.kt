package com.example.myapplication

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

/** A flowchart written by the AI as text and drawn by the app. */
data class Diagram(val title: String, val steps: List<String>) {
    companion object {
        fun fromJson(o: JSONObject?): Diagram? {
            val a = o?.optJSONArray("steps") ?: return null
            val steps = (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
            return if (steps.isEmpty()) null else Diagram(o.optString("title"), steps)
        }
    }
}

@Composable
fun DiagramView(d: Diagram) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(d.title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        d.steps.forEachIndexed { i, step ->
            if (i > 0) Text("↓", color = WzGreen, style = MaterialTheme.typography.titleLarge)
            WzCard(Modifier.fillMaxWidth(), container = if (i % 2 == 0) WzPale else WzWhite) {
                Text(step, Modifier.fillMaxWidth().padding(12.dp), textAlign = TextAlign.Center)
            }
        }
    }
}

/** "Explain in detail" button shown after a question is answered. */
@Composable
fun DeepExplain(q: Question) {
    var text by remember(q) { mutableStateOf<String?>(null) }
    var diagram by remember(q) { mutableStateOf<Diagram?>(null) }
    var busy by remember(q) { mutableStateOf(false) }
    var error by remember(q) { mutableStateOf<String?>(null) }
    val scope = key(q) { rememberCoroutineScope() }

    Spacer(Modifier.height(10.dp))
    if (text == null) {
        Button(
            enabled = !busy, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = WzGold, contentColor = WzNavy),
            onClick = {
                busy = true; error = null
                scope.launch {
                    try {
                        val r = Api.explain(q)
                        diagram = r.second
                        text = r.first
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = e.message ?: "Couldn't explain"
                    } finally {
                        busy = false
                    }
                }
            }
        ) { Text(if (busy) "Explaining..." else "Explain in detail + diagram") }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    text?.let {
        WzCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(it)
                diagram?.let { d -> Spacer(Modifier.height(14.dp)); DiagramView(d) }
                Spacer(Modifier.height(8.dp))
                Text("AI explanation: check key facts against your notes.", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
