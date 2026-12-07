package com.example.myapplication

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Group leader only (the server checks this too). Remove members and approve or decline rejoin requests. */
@Composable
fun ManageMembers() {
    var members by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var requests by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var target by remember { mutableStateOf<Pair<String, String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    /** Optionally runs [act] first (blocking, on IO), then reloads members and rejoin requests. */
    fun run(act: (() -> Unit)? = null) {
        scope.launch {
            try {
                val res = withContext(Dispatchers.IO) {
                    act?.invoke()
                    val a = JSONArray(Backend.rpc("group_members"))
                    val m = (0 until a.length()).map {
                        val o = a.getJSONObject(it)
                        o.getString("user_id") to o.getString("name")
                    }
                    val r = runCatching {
                        val q = JSONArray(Backend.rpc("list_join_requests"))
                        (0 until q.length()).map {
                            val o = q.getJSONObject(it)
                            o.getString("user_id") to o.optString("name", "Student")
                        }
                    }.getOrDefault(emptyList())
                    m to r
                }
                members = res.first
                requests = res.second
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message
            }
        }
    }

    fun decide(userId: String, approve: Boolean) = run {
        Backend.rpc("decide_join_request", JSONObject().put("p_user", userId).put("p_approve", approve))
    }

    LaunchedEffect(Unit) { run() }

    Spacer(Modifier.height(16.dp))
    if (requests.isNotEmpty()) {
        Text("Rejoin requests (${requests.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        requests.forEach { r ->
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(r.second, Modifier.weight(1f))
                TextButton(onClick = { decide(r.first, true) }) { Text("Approve") }
                TextButton(onClick = { decide(r.first, false) }) { Text("Decline", color = MaterialTheme.colorScheme.error) }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
    Text("Members", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    TextButton(onClick = { run() }) { Text(if (members == null) "Manage members" else "Refresh members") }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    members?.forEach { m ->
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(m.second, Modifier.weight(1f))
            TextButton(onClick = { target = m }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
        }
    }
    target?.let { m ->
        AlertDialog(
            onDismissRequest = { target = null },
            title = { Text("Remove ${m.second}?") },
            text = { Text("They will be notified and need your approval to rejoin.") },
            confirmButton = {
                TextButton(onClick = {
                    target = null
                    run { Backend.rpc("kick_member", JSONObject().put("p_user", m.first)) }
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { target = null }) { Text("Cancel") } }
        )
    }
}
