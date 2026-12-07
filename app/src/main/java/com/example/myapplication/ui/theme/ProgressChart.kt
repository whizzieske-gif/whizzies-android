package com.example.myapplication

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

private data class Day(val label: String, val answered: Int, val correct: Int)

/** Last 14 days: pale bar = answered, blue part = correct. */
@Composable
fun ProgressChart(refreshKey: Int) {
    var days by remember { mutableStateOf<List<Day>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(refreshKey) {
        try {
            days = withContext(Dispatchers.IO) {
                val a = JSONArray(Backend.rpc("my_progress"))
                (0 until a.length()).map {
                    val o = a.getJSONObject(it)
                    Day(o.getString("day"), o.getInt("answered"), o.getInt("correct"))
                }
            }
            failed = false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }

    SectionTitle("Last 14 days")
    WzCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            if (days.isEmpty()) {
                Text(if (failed) "Couldn't load your progress." else "Loading...")
            } else {
                val top = maxOf(10, days.maxOf { it.answered })
                Text("Most in a day shown: $top questions", style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(8.dp))
                Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                    val slot = size.width / days.size
                    days.forEachIndexed { i, d ->
                        val x = i * slot + slot * 0.2f
                        val w = slot * 0.6f
                        val all = size.height * d.answered / top
                        val ok = size.height * d.correct / top
                        drawRect(WzPale, Offset(x, size.height - all), Size(w, all))
                        drawRect(WzPrimary, Offset(x, size.height - ok), Size(w, ok))
                        drawRect(WzLine, Offset(x, size.height - 2f), Size(w, 2f))
                    }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(days.first().label, style = MaterialTheme.typography.labelSmall)
                    Text("Today", style = MaterialTheme.typography.labelSmall)
                }
                Text("Dark = correct, pale = incorrect", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
