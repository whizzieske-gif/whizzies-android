package com.example.myapplication

import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Lets a student flag a wrong or unclear AI question. */
@Composable
fun ReportQuestion(q: Question) {
    var open by remember(q) { mutableStateOf(false) }
    var status by remember(q) { mutableStateOf<String?>(null) }
    val scope = key(q) { rememberCoroutineScope() }

    fun send(reason: String) {
        open = false
        status = "Sending..."
        scope.launch {
            status = try {
                withContext(Dispatchers.IO) {
                    Backend.rpc(
                        "report_question",
                        JSONObject().put("p_question", q.q).put("p_answer", q.answer).put("p_reason", reason)
                    )
                }
                "Reported. Thank you."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Couldn't report: ${e.message}"
            }
        }
    }

    TextButton(onClick = { open = true }) { Text("⚑ Report question") }
    status?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("What's wrong?") },
            text = {
                androidx.compose.foundation.layout.Column {
                    listOf("Wrong answer", "Unclear question", "Not in my notes").forEach {
                        TextButton(onClick = { send(it) }) { Text(it) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
        )
    }
}
