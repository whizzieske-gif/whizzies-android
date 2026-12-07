package com.example.myapplication

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class Item(val id: Long, val title: String, val detail: String, val reason: String, val count: Int)

/** True when this account is in the admins table (hides the menu entry for everyone else). */
suspend fun checkAdmin(): Boolean = try {
    withContext(Dispatchers.IO) { Backend.rpc("is_admin").trim() == "true" }
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    false
}

/** Review reported questions, messages and library files. */
@Composable
fun AdminScreen() {
    val kinds = listOf("questions" to "Questions", "messages" to "Messages", "library" to "Library")
    var kind by remember { mutableStateOf("questions") }
    var items by remember { mutableStateOf<List<Item>>(emptyList()) }
    var counts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(kind, reload) {
        try {
            val (c, list) = withContext(Dispatchers.IO) {
                val c = JSONObject(Backend.rpc("admin_counts"))
                val a = JSONArray(Backend.rpc("admin_list", JSONObject().put("p_kind", kind)))
                val l = (0 until a.length()).map {
                    val o = a.getJSONObject(it)
                    Item(o.getLong("id"), o.getString("title"), o.optString("detail"), o.optString("reason"), o.optInt("count", 1))
                }
                kinds.associate { (k, _) -> k to c.getInt(k) } to l
            }
            counts = c; items = list
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            status = e.message
        }
    }

    fun resolve(id: Long, action: String) {
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Backend.rpc("admin_resolve", JSONObject().put("p_kind", kind).put("p_id", id).put("p_action", action))
                }
                status = null
                reload++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = e.message
            } finally {
                busy = false
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Text("Admin: reports", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kinds.forEach { (k, l) -> WzChip("$l (${counts[k] ?: 0})", kind == k) { kind = k } }
        }
        status?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        if (items.isEmpty()) Text("No open reports.", Modifier.padding(vertical = 16.dp))
        items.forEach { r ->
            WzCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(r.title, fontWeight = FontWeight.Bold)
                    if (r.detail.isNotBlank()) Text(r.detail, style = MaterialTheme.typography.labelMedium)
                    Text(
                        "Reason: ${r.reason}" + if (r.count > 1) "  ·  ${r.count} reports" else "",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Row {
                        TextButton(enabled = !busy, onClick = { resolve(r.id, "dismiss") }) {
                            Text(if (kind == "questions") "Mark done" else "Dismiss")
                        }
                        if (kind != "questions") TextButton(enabled = !busy, onClick = { resolve(r.id, "remove") }) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
