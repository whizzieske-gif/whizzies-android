package com.example.myapplication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * @param groups      the groups the signed-in user belongs to (e.g. listOfNotNull(auth.group)).
 *                    Shown in the Group button's list and as pinned rows at the top of Chats.
 * @param onOpenGroup called when a group is tapped: navigate to that group's ChatScreen.
 * @param onVideo     optional: shows the video button in a DM thread header.
 */
@Composable
fun DmScreen(
    vm: DmVm,
    groups: List<MyGroup> = emptyList(),
    onOpenGroup: (MyGroup) -> Unit = {},
    onVideo: (() -> Unit)? = null
) {
    DisposableEffect(Unit) {
        vm.start()
        onDispose { vm.stop() }
    }
    val t = vm.current
    BackHandler(enabled = t != null) { vm.closeThread() }
    if (t != null) DmThreadScreen(t, vm, onVideo) else DmInbox(vm, groups, onOpenGroup)
}

private fun groupTitle(g: MyGroup) = g.name.ifBlank { g.course }

@Composable
private fun GoldUnderline(width: Dp) {
    Box(Modifier.width(width).height(3.dp).clip(CircleShape).background(WzGold))
}

@Composable
private fun PlusButton(size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).shadow(6.dp, CircleShape).clip(CircleShape).background(DmGreen).clickable(onClick = onClick),
        Alignment.Center
    ) { Text("\uFF0B", color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.5f).sp) }
}

@Composable
private fun SpeechBubbleIcon() {
    Box(Modifier.size(width = 66.dp, height = 58.dp).clip(RoundedCornerShape(50)).background(DmGreen), Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { Box(Modifier.size(10.dp).background(Color.White, CircleShape)) }
        }
    }
}

@Composable
private fun CardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 6.dp)
            .shadow(5.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(DmCard),
        content = content
    )
}

@Composable
private fun ChatRow(
    name: String, preview: String, time: String, unread: Int, group: Boolean, onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 7.dp)
            .shadow(6.dp, RoundedCornerShape(30.dp)).clip(RoundedCornerShape(30.dp))
            .background(DmCard).clickable(onClick = onClick)
    ) {
        Box(Modifier.width(7.dp).fillMaxHeight().background(DmGreen))
        Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp).weight(1f), verticalAlignment = Alignment.CenterVertically) {
            RingAvatar(name, 60.dp, group = group)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = DmInk, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(preview, color = Color(0xFF4A5560), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (time.isNotBlank()) Text(time, color = Color(0xFF4A5560), fontSize = 14.sp)
                if (unread > 0) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.size(28.dp).background(DmGreen, CircleShape), Alignment.Center) {
                        Text("$unread", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                } else Text("\u203A", color = Color(0xFF6B7280), fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun DmInbox(vm: DmVm, groups: List<MyGroup>, onOpenGroup: (MyGroup) -> Unit) {
    val incoming = vm.threads.filter { it.status == "pending" && !it.iRequested }
    val chats = vm.threads.filter { it.status == "accepted" }
    val sent = vm.threads.filter { it.status == "pending" && it.iRequested }
    val newable = vm.members.filter { it.status == null }
    val nothing = incoming.isEmpty() && chats.isEmpty() && sent.isEmpty() && groups.isEmpty()
    var showNew by remember { mutableStateOf(false) }
    var showGroups by remember { mutableStateOf(false) }

    WhizziesBackdrop(bottomPad = 12.dp) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(top = 40.dp, bottom = 24.dp)
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                WzLogo()
                // This IS the DM page, so the envelope just refreshes here.
                WzTopActions(onGroups = { showGroups = true }, onEnvelope = {}, unread = incoming.isNotEmpty() || chats.any { it.unread > 0 })
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeechBubbleIcon()
                Spacer(Modifier.width(18.dp))
                Column {
                    Text("Messages", color = DmInk, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)
                    Text(
                        "Chat. Learn. Connect.", color = DmInk, fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic, fontSize = 18.sp
                    )
                    GoldUnderline(150.dp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Text("Chats", color = DmGreen, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp)
                    GoldUnderline(70.dp)
                }
                PlusButton(52.dp) { showNew = true }
            }
            vm.info?.let { Spacer(Modifier.height(6.dp)); Text(it, color = DmInk) }
            vm.error?.let { Spacer(Modifier.height(6.dp)); Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(6.dp))

            if (nothing) {
                Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No chats yet", color = DmInk, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text(
                        "Tap + to message someone in your group.", color = DmInk,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            if (incoming.isNotEmpty()) {
                Text("Requests", color = DmGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp))
                incoming.forEach { t ->
                    CardBox {
                        Column(Modifier.padding(14.dp)) {
                            Text("${t.name} wants to message you", color = DmInk, fontWeight = FontWeight.SemiBold)
                            Row {
                                TextButton(onClick = { vm.respond(t.id, "accept") }) { Text("Accept", color = DmGreen) }
                                TextButton(onClick = { vm.respond(t.id, "decline") }) { Text("Decline", color = DmGreen) }
                                TextButton(onClick = { vm.respond(t.id, "block") }) { Text("Block", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }

            groups.forEach { g ->
                ChatRow(groupTitle(g), "${g.members} members", "", 0, true) { onOpenGroup(g) }
            }
            chats.forEach { t ->
                ChatRow(t.name, t.lastBody.ifBlank { "Say hi!" }, clockTime(t.lastAt), t.unread, false) { vm.openThread(t) }
            }

            if (sent.isNotEmpty()) {
                Text("Sent", color = DmGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 12.dp))
                sent.forEach { t ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) {
                        Text(t.name, color = DmInk)
                        Text("Waiting for reply", style = MaterialTheme.typography.labelMedium, color = DmInk)
                    }
                }
            }
        }
    }

    if (showGroups) AlertDialog(
        onDismissRequest = { showGroups = false },
        title = { Text("Your groups") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (groups.isEmpty()) Text("You're not in a group yet.")
                groups.forEach { g ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .clickable { showGroups = false; onOpenGroup(g) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RingAvatar(groupTitle(g), 46.dp, group = true)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(groupTitle(g), fontWeight = FontWeight.Bold)
                            Text("${g.members} members" + if (g.isLeader) " \u00B7 leader" else "", fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showGroups = false }) { Text("Close") } }
    )

    if (showNew) AlertDialog(
        onDismissRequest = { showNew = false },
        title = { Text("New chat") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (newable.isEmpty()) Text("No one new to message yet.")
                newable.forEach { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(m.name, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { vm.request(m.userId); showNew = false }) { Text("Message") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showNew = false }) { Text("Close") } }
    )
}

@Composable
private fun DmThreadScreen(t: DmThread, vm: DmVm, onVideo: (() -> Unit)?) {
    var text by remember { mutableStateOf("") }
    val canType = vm.openStatus == "accepted"

    WhizziesBackdrop(bottomPad = 90.dp) {
        Column(Modifier.fillMaxSize().imePadding()) {
            WzChatHeader(
                title = t.name, subtitle = "Direct message", group = false,
                onBack = { vm.closeThread() }, onVideo = onVideo,
                menu = listOf("Block" to { vm.respond(t.id, "block") })
            )
            if (!canType) {
                Text(
                    "This chat is no longer available.",
                    style = MaterialTheme.typography.labelMedium, color = DmInk,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            WzMessageList(vm.msgs, "dm", if (canType) "Say hi!" else "", Modifier.weight(1f))
            vm.error?.let {
                Text(
                    it, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            WzInputBar(
                text = text, onText = { text = it }, enabled = canType, placeholder = "Message...",
                canSend = canType && !vm.sending && text.isNotBlank(),
                onSend = { vm.send(text) { text = "" } }
            )
        }
    }
}
