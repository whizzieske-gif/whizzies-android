package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Group chat page.
 * onBack / onVideo are optional: pass them to show the back arrow and the video button
 * (video can open MeetingScreen).
 */
@Composable
fun ChatScreen(g: MyGroup, vm: ChatVm, onBack: (() -> Unit)? = null, onVideo: (() -> Unit)? = null) {
    DisposableEffect(Unit) {
        vm.start()
        onDispose { vm.stop() }
    }
    var text by remember { mutableStateOf("") }
    val canType = !vm.locked || g.isLeader

    WhizziesBackdrop(bottomPad = 90.dp) {
        Column(Modifier.fillMaxSize().imePadding()) {
            WzChatHeader(
                title = g.name.ifBlank { g.course },
                subtitle = "${g.members} members",
                group = true,
                onBack = onBack,
                onVideo = onVideo,
                menu = if (g.isLeader) listOf((if (vm.locked) "Unlock chat" else "Lock chat") to { vm.lockChat(!vm.locked) })
                else emptyList()
            )
            if (vm.locked) {
                Text(
                    if (g.isLeader) "Chat is locked: only you can post." else "Chat is locked by your group leader.",
                    style = MaterialTheme.typography.labelMedium, color = DmInk,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)).background(Color(0xFFF6EBD0)).padding(8.dp)
                )
            }
            WzMessageList(vm.msgs, "chat", "No messages yet. Say hi!", Modifier.weight(1f))
            vm.error?.let {
                Text(
                    it, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            WzInputBar(
                text = text, onText = { text = it }, enabled = canType,
                placeholder = if (canType) "Message..." else "Chat locked",
                canSend = canType && !vm.sending && text.isNotBlank(),
                onSend = { vm.send(text) { text = "" } }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Shared pieces (also used by DmScreen)
// ---------------------------------------------------------------------------------------------

@Composable
private fun RoundBtn(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(DmGreen).clickable(onClick = onClick),
        Alignment.Center
    ) { content() }
}

@Composable
fun WzChatHeader(
    title: String,
    subtitle: String,
    group: Boolean,
    onBack: (() -> Unit)?,
    onVideo: (() -> Unit)?,
    menu: List<Pair<String, () -> Unit>>
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 34.dp, bottom = 6.dp)
            .shadow(4.dp, RoundedCornerShape(40.dp)).clip(RoundedCornerShape(40.dp))
            .background(DmCard).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            RoundBtn(onBack) { Text("\u2190", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(8.dp))
        }
        RingAvatar(title, 52.dp, group = group)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = DmGreen, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, maxLines = 1)
            Text(subtitle, color = DmInk.copy(alpha = 0.75f), fontSize = 14.sp, maxLines = 1)
        }
        if (onVideo != null) {
            RoundBtn(onVideo) { VideoGlyph(Color.White, Modifier.size(24.dp)) }
            Spacer(Modifier.width(8.dp))
        }
        if (menu.isNotEmpty()) {
            Box {
                RoundBtn({ menuOpen = true }) { Text("\u22EE", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    menu.forEach { (label, action) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = { menuOpen = false; action() })
                    }
                }
            }
        }
    }
}

@Composable
fun WzMessageList(msgs: List<ChatMsg>, kind: String, emptyText: String, modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    LaunchedEffect(msgs.size) {
        if (msgs.isNotEmpty()) state.animateScrollToItem(msgs.size - 1)
    }
    LazyColumn(state = state, modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        if (msgs.isEmpty()) item { Text(emptyText, Modifier.padding(16.dp), color = DmGreen, fontStyle = FontStyle.Italic) }
        itemsIndexed(msgs, key = { _, m -> m.id }) { i, m ->
            val label = dayLabel(m.createdAt)
            if (label != null && (i == 0 || dayLabel(msgs[i - 1].createdAt) != label)) DayChip(label)
            Bubble(m, kind)
        }
    }
}

@Composable
private fun DayChip(label: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(DmGreen.copy(alpha = 0.25f)))
        Text(
            label, color = DmInk, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
            modifier = Modifier.padding(horizontal = 10.dp).clip(RoundedCornerShape(20.dp))
                .background(DmMint).padding(horizontal = 22.dp, vertical = 6.dp)
        )
        Box(Modifier.weight(1f).height(1.dp).background(DmGreen.copy(alpha = 0.25f)))
    }
}

@Composable
fun WzInputBar(
    text: String, onText: (String) -> Unit, enabled: Boolean, placeholder: String,
    canSend: Boolean, onSend: () -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(30.dp), color = DmCard, shadowElevation = 4.dp,
            modifier = Modifier.weight(1f)
        ) {
            TextField(
                value = text, onValueChange = onText, enabled = enabled, maxLines = 4,
                placeholder = { Text(placeholder, fontStyle = FontStyle.Italic, color = Color(0xFF6B7280)) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedTextColor = DmInk, unfocusedTextColor = DmInk, cursorColor = DmGreen
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(56.dp).shadow(4.dp, CircleShape).clip(CircleShape)
                .background(if (canSend) DmGreen else DmGreen.copy(alpha = 0.4f))
                .clickable(enabled = canSend, onClick = onSend),
            Alignment.Center
        ) { SendGlyph(Color.White, Modifier.size(24.dp)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Bubble(m: ChatMsg, kind: String) {
    var open by remember(m.id) { mutableStateOf(false) }
    var status by remember(m.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Report message") },
            text = {
                Column {
                    listOf("Abuse or harassment", "Spam", "Inappropriate content").forEach { reason ->
                        TextButton(onClick = {
                            open = false
                            scope.launch {
                                status = try {
                                    withContext(Dispatchers.IO) {
                                        Backend.rpc(
                                            "report_message",
                                            JSONObject().put("p_kind", kind).put("p_id", m.id).put("p_reason", reason)
                                        )
                                    }
                                    "Reported"
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    "Couldn't report"
                                }
                            }
                        }) { Text(reason) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
        )
    }
    val big = 22.dp
    val small = 6.dp
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!m.mine) {
            RingAvatar(m.name, 36.dp)
            Spacer(Modifier.width(8.dp))
        }
        Surface(
            shape = RoundedCornerShape(big, big, if (m.mine) big else small, if (m.mine) small else big),
            color = if (m.mine) DmMint else DmCard,
            shadowElevation = 2.dp,
            modifier = Modifier.widthIn(max = 280.dp).then(
                if (!m.mine) Modifier.combinedClickable(onClick = {}, onLongClick = { open = true }) else Modifier
            )
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                if (!m.mine) Text(m.name, color = DmGreen, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(m.body, color = DmInk, fontSize = 17.sp, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(10.dp))
                    Text(clockTime(m.createdAt), color = Color(0xFF6B7280), fontSize = 12.sp)
                    if (m.mine) {
                        Spacer(Modifier.width(4.dp))
                        Text("\u2713\u2713", color = DmTick, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            status ?: "\u2691", color = Color(0xFF9CA3AF), fontSize = 12.sp,
                            modifier = Modifier.clickable { open = true }
                        )
                    }
                }
            }
        }
    }
}
