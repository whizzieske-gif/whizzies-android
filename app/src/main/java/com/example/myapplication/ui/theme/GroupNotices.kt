package com.example.myapplication

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class GroupNotice(val id: Long, val kind: String, val body: String)

/** In-app notifications (kicked, rejoin approved/declined). All calls are blocking: run on Dispatchers.IO. */
object GroupNotices {
    fun fetch(): List<GroupNotice> {
        val a = JSONArray(Backend.rpc("my_notifications"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            GroupNotice(o.getLong("id"), o.getString("kind"), o.getString("body"))
        }
    }

    fun markRead() { Backend.rpc("mark_notifications_read") }
}

/** Polls every 30 s and shows unread notices in a dialog. [onKicked] runs when the user dismisses a "kicked" notice. */
@Composable
fun GroupNoticeHost(onKicked: () -> Unit = {}) {
    var notices by remember { mutableStateOf<List<GroupNotice>>(emptyList()) }
    var seen by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val n = withContext(Dispatchers.IO) { GroupNotices.fetch() }.filter { it.id !in seen }
                if (n.isNotEmpty()) notices = n
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // notifications are best-effort; try again next round
            }
            delay(30_000)
        }
    }

    if (notices.isNotEmpty()) {
        val list = notices
        AlertDialog(
            onDismissRequest = {},
            title = { Text(if (list.any { it.kind == "kicked" }) "Removed from group" else "Group update") },
            text = { Text(list.joinToString("\n\n") { it.body }) },
            confirmButton = {
                TextButton(onClick = {
                    seen = seen + list.map { it.id }
                    notices = emptyList()
                    val kicked = list.any { it.kind == "kicked" }
                    scope.launch {
                        runCatching { withContext(Dispatchers.IO) { GroupNotices.markRead() } }
                        if (kicked) onKicked()
                    }
                }) { Text("OK") }
            }
        )
    }
}
