package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class GroupRow(val id: String, val course: String, val active: Boolean, val members: Int)

/** Dark pill with the open group (tap to switch or leave) and a "+ Join group" button. */
@Composable
fun GroupSwitcher(current: String, onSwitched: () -> Unit, onJoinAnother: () -> Unit) {
    val t = LocalCourse.current
    var groups by remember { mutableStateOf<List<GroupRow>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var leaving by remember { mutableStateOf<GroupRow?>(null) }
    var open by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload, current) {
        try {
            groups = withContext(Dispatchers.IO) {
                val a = JSONArray(Backend.rpc("my_groups"))
                (0 until a.length()).map {
                    val o = a.getJSONObject(it)
                    GroupRow(o.getString("group_id"), o.getString("course"), o.getBoolean("active"), o.getInt("members"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message
        }
    }

    fun act(fn: String, id: String) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { Backend.rpc(fn, JSONObject().put("p_group", id)) }
                error = null
                reload++
                onSwitched()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message
            }
        }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp))
                        .background(lerp(t.primary, Color.Black, 0.45f)).clickable { open = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("👥", fontSize = 16.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(prettyGroup(current), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("  ▾", color = Color.White)
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    groups.forEach { g ->
                        DropdownMenuItem(
                            text = { Text((if (g.active) "✓  " else "") + prettyGroup(g.course) + "  (${g.members})") },
                            onClick = { open = false; if (!g.active) act("switch_group", g.id) }
                        )
                    }
                    if (groups.size > 1) groups.firstOrNull { it.active }?.let { g ->
                        DropdownMenuItem(
                            text = { Text("Leave this group", color = MaterialTheme.colorScheme.error) },
                            onClick = { open = false; leaving = g }
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Row(
                Modifier.height(48.dp).clip(RoundedCornerShape(24.dp)).background(t.primary.copy(alpha = 0.12f))
                    .clickable(onClick = onJoinAnother).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) { Text("+ Join", color = t.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false) }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
    }
    leaving?.let { g ->
        AlertDialog(
            onDismissRequest = { leaving = null },
            title = { Text("Leave ${prettyGroup(g.course)}?") },
            confirmButton = { TextButton(onClick = { leaving = null; act("leave_group", g.id) }) { Text("Leave") } },
            dismissButton = { TextButton(onClick = { leaving = null }) { Text("Cancel") } }
        )
    }
}
