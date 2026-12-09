package com.example.myapplication

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class Rm(
    val id: String, val name: String, val leader: Boolean, val online: Boolean,
    val avatar: String?, val me: Boolean, val done: Boolean?
)

private val photoCache = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()

/** A member's photo (public bucket) or their initial. */
@Composable
fun MemberAvatar(path: String?, name: String, size: androidx.compose.ui.unit.Dp) {
    var bmp by remember(path) { mutableStateOf(path?.let { photoCache[it] }) }
    LaunchedEffect(path) {
        if (path != null && bmp == null) {
            try {
                bmp = withContext(Dispatchers.IO) {
                    Backend.publicBytes("avatars", path)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                }?.also { photoCache[path] = it }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = Color.White, modifier = Modifier.size(size)) {
        val b = bmp
        if (b != null) Image(b.asImageBitmap(), name, contentScale = ContentScale.Crop)
        else Box(contentAlignment = Alignment.Center) {
            Text(name.trim().take(1).uppercase().ifBlank { "W" }, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HeroChip(text: String, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.14f), modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
    ) { Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
}

/** Course banner. To use your own picture, add res/drawable-nodpi/hero_<course>.png (name = the course's slug). */
@Composable
fun CourseHero(t: CourseTheme, line1: String, year: String, members: Int, leader: Boolean, units: List<String> = emptyList()) {
    val ch = units.ifEmpty { t.chips }
    val ctx = LocalContext.current
    val art = remember(t.slug) { ctx.resources.getIdentifier("hero_${t.slug}", "drawable", ctx.packageName) }
    val dark = lerp(t.primary, Color.Black, 0.45f)
    Box(Modifier.fillMaxWidth().height(250.dp).background(Brush.linearGradient(listOf(dark, t.primary)))) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            drawCircle(t.accent.copy(alpha = 0.16f), radius = h * 0.75f, center = Offset(w * 0.98f, h * 0.15f))
            drawPath(Path().apply {
                moveTo(0f, h * 0.80f); cubicTo(w * 0.3f, h * 0.62f, w * 0.6f, h * 1.0f, w, h * 0.72f)
                lineTo(w, h); lineTo(0f, h); close()
            }, Color.White.copy(alpha = 0.08f))
            drawPath(Path().apply {
                moveTo(0f, h * 0.90f); cubicTo(w * 0.35f, h * 0.75f, w * 0.65f, h * 1.05f, w, h * 0.86f)
                lineTo(w, h); lineTo(0f, h); close()
            }, t.accent.copy(alpha = 0.18f))
        }
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.62f).padding(start = 20.dp, end = 4.dp)) {
            Text(line1, color = Color.White, fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold)
            if (year.isNotBlank()) Text(year, color = t.accent, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "👥 $members member${if (members == 1) "" else "s"}" + if (leader) " • You are the group leader 👑" else "",
                color = Color.White, fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(t.tagline, color = Color.White, fontSize = 16.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium)
            Box(Modifier.padding(top = 4.dp).width(70.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(t.accent))
        }
        if (art != 0) {
            Image(painterResource(art), null, Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.42f), contentScale = ContentScale.Fit)
        } else {
            Box(Modifier.align(Alignment.CenterEnd).width(170.dp).fillMaxHeight()) {
                ch.getOrNull(0)?.let { HeroChip(it, Modifier.align(Alignment.TopStart).offset(0.dp, 34.dp).rotate(-8f)) }
                ch.getOrNull(1)?.let { HeroChip(it, Modifier.align(Alignment.TopEnd).offset((-6).dp, 18.dp).rotate(6f)) }
                ch.getOrNull(2)?.let { HeroChip(it, Modifier.align(Alignment.CenterEnd).offset((-6).dp, 14.dp).rotate(-4f)) }
                Box(
                    Modifier.align(Alignment.Center).offset((-8).dp, 30.dp).size(100.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(2.dp, t.accent.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text(t.motif, fontSize = 52.sp) }
            }
        }
    }
}

@Composable
fun GroupHome(
    a: AuthUi, ev: EventsVm, quizTitle: String?, onQuiz: () -> Unit, onStudy: () -> Unit, onMessage: (String) -> Unit,
    onKicked: () -> Unit = {}
) {
    val g = a.group ?: return
    val t = LocalCourse.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }
    var showManage by remember { mutableStateOf(false) }
    var meeting by remember { mutableStateOf<MeetingSpec?>(null) }
    var joinCode by remember { mutableStateOf<String?>(null) }   // non-null while the "join with code" box is open
    var roster by remember { mutableStateOf<List<Rm>>(emptyList()) }
    var rosterError by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var removing by remember { mutableStateOf<Rm?>(null) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(g.course) { ev.refresh() }

    LaunchedEffect(g.course, reload) {
        while (true) {
            try {
                roster = withContext(Dispatchers.IO) {
                    val arr = JSONArray(Backend.rpc("group_roster"))
                    (0 until arr.length()).map {
                        val o = arr.getJSONObject(it)
                        Rm(
                            o.getString("user_id"), o.optString("name", "Student"), o.getBoolean("is_leader"), o.getBoolean("online"),
                            if (o.isNull("avatar")) null else o.getString("avatar"), o.getBoolean("me"),
                            if (o.isNull("done")) null else o.getBoolean("done")
                        )
                    }
                }
                rosterError = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                rosterError = e.message
            }
            delay(60_000)
        }
    }

    val parts = g.course.split(" · ")
    val line1 = if (parts.size >= 3) "${parts[0]} • ${prettyCourse(parts[1])}" else g.course
    val year = if (parts.size >= 3) parts[2] else ""
    val course = if (parts.size >= 3) baseCourse(parts[1]) else ""
    val card = RoundedCornerShape(24.dp)
    var units by remember(g.course) { mutableStateOf(UnitPrefs.get(ctx, g.course)) }
    var editUnits by remember { mutableStateOf(false) }
    val meetTitle = if (parts.size >= 3) "${prettyCourse(parts[1])} · ${parts[2]}" else g.course

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        val spec = BANNER_SPECS[t.slug]
        if (spec != null) Box(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp)) {
            SpecHero(spec, parts[0], year, g.members, g.isLeader, units)
        } else CourseHero(t, line1, year, g.members, g.isLeader, units)
        if (parts.size >= 3) Text(
            "✏️  Edit my units", color = t.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            modifier = Modifier.align(Alignment.End).padding(end = 16.dp, top = 6.dp).clickable { editUnits = true }
        )
        Column(Modifier.padding(horizontal = 12.dp)) {
            Spacer(Modifier.height(12.dp))
            // ---- Group meeting (video) ----
            Column(
                Modifier.fillMaxWidth().clip(card)
                    .background(Brush.horizontalGradient(listOf(lerp(t.primary, Color.Black, 0.35f), t.primary)))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🎥", fontSize = 36.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Group meeting", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        Text("Host a video call and share the code, or join one with a code.", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val code = newMeetingCode()
                            meeting = MeetingSpec(meetingRoomForCode(code), meetTitle, code, true)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = t.primary), shape = RoundedCornerShape(22.dp)
                    ) { Text("Host", fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = { joinCode = "" },
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(22.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text("Join with code", fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false) }
                }
            }
            Spacer(Modifier.height(12.dp))
            // ---- Discussions ----
            Surface(shape = card, color = Color.White, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Column {
                        Text("💬  Discussions", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Box(Modifier.padding(top = 4.dp).width(120.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(t.primary))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { ev.refresh() }) { Text("🔄 Refresh", color = t.primary, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(ctx)) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
                                showDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = t.primary), shape = RoundedCornerShape(22.dp)
                        ) { Text("📅 Schedule", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (ev.events.isEmpty()) Text("No discussions scheduled.", fontStyle = FontStyle.Italic)
                    ev.events.forEach { e ->
                        EventRow(
                            e, canDelete = e.mine || g.isLeader,
                            onJoin = { meeting = MeetingSpec(e.room, e.title, null, false) },
                            onDelete = { ev.delete(e.id) }
                        )
                    }
                    ev.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
            Spacer(Modifier.height(12.dp))
            // ---- Today's quiz ----
            Row(
                Modifier.fillMaxWidth().clip(card)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFFF4D9), Color(0xFFFFE8B0))))
                    .border(1.dp, WzGold.copy(alpha = 0.6f), card).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🏆", fontSize = 44.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = WzGold) {
                        Text("Today's Quiz", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF173447), modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(quizTitle?.substringBeforeLast('.') ?: "Upload your notes to unlock it", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("Test your knowledge. 10 questions", fontSize = 12.sp)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = if (quizTitle != null) onQuiz else onStudy,
                    colors = ButtonDefaults.buttonColors(containerColor = t.primary), shape = RoundedCornerShape(22.dp)
                ) { Text(if (quizTitle != null) "Start Quiz  ›" else "Open Study", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(16.dp))
            // ---- Members ----
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("👥  Members", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(20.dp), color = t.primary.copy(alpha = 0.12f)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(Color(0xFF22B14C), CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text("${roster.count { it.online }} Online", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            roster.forEach { m ->
                var menu by remember { mutableStateOf(false) }
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        MemberAvatar(m.avatar, m.name, 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m.name + (if (m.leader) "  👑" else "") + (if (m.me) "  (you)" else ""), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                (if (m.leader) "Group Leader • $course" else "$course Student") + if (m.done == true) "  ✓ quiz done" else "",
                                fontSize = 12.sp, color = Color(0xFF5B6B7A), maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(shape = RoundedCornerShape(16.dp), color = if (m.online) Color(0xFFD8F3DC) else Color(0xFFEDEBF3)) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (m.online) { Box(Modifier.size(8.dp).background(Color(0xFF22B14C), CircleShape)); Spacer(Modifier.width(5.dp)) }
                                Text(if (m.online) "Online" else "Offline", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (!m.me) Box {
                            Text("⋮", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { menu = true }.padding(horizontal = 10.dp, vertical = 4.dp))
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Message") }, onClick = { menu = false; onMessage(m.id) })
                                if (g.isLeader) DropdownMenuItem(
                                    text = { Text("Remove from group", color = MaterialTheme.colorScheme.error) },
                                    onClick = { menu = false; removing = m }
                                )
                            }
                        }
                    }
                }
            }
            rosterError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (g.isLeader) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.primary.copy(alpha = 0.14f))
                        .clickable { showManage = !showManage }.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("👥  Manage Members", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = t.primary, modifier = Modifier.weight(1f))
                    Text(if (showManage) "⌄" else "›", fontSize = 22.sp, color = t.primary)
                }
                if (showManage) ManageMembers()
            }
            a.info?.let { Text(it, Modifier.padding(top = 8.dp)) }
            a.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            Spacer(Modifier.height(16.dp))
            // ---- Footer banner ----
            if (spec != null) SpecFooter(spec) else Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.horizontalGradient(listOf(lerp(t.primary, Color.Black, 0.35f), t.primary)))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("💡", fontSize = 44.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Together we achieve", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("more!", color = t.accent, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                }
                Text("📚", fontSize = 44.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    GroupNoticeHost(onKicked = onKicked)
    meeting?.let { m -> MeetingDialog(m, g.name, onClose = { meeting = null }) }
    joinCode?.let { c ->
        AlertDialog(
            onDismissRequest = { joinCode = null },
            title = { Text("Join a meeting") },
            text = {
                OutlinedTextField(
                    value = c, onValueChange = { joinCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                    label = { Text("Meeting code") }, singleLine = true
                )
            },
            confirmButton = {
                TextButton(enabled = c.length == 6, onClick = {
                    meeting = MeetingSpec(meetingRoomForCode(c), meetTitle, c, false)
                    joinCode = null
                }) { Text("Join") }
            },
            dismissButton = { TextButton(onClick = { joinCode = null }) { Text("Cancel") } }
        )
    }
    if (editUnits) {
        val slug = t.slug
        EditUnitsDialog(slug, yearOf(year), t.primary, units, onSave = {
            UnitPrefs.save(ctx, g.course, it); StudyContext.setUnits(it); units = it; editUnits = false
        }, onDismiss = { editUnits = false })
    }
    if (showDialog) {
        NewEventDialog(onDismiss = { showDialog = false }, onCreate = { title, ms -> ev.create(title, ms) { showDialog = false } })
    }
    removing?.let { m ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove ${m.name}?") },
            text = { Text("They will be notified and need your approval to rejoin.") },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { Backend.rpc("kick_member", JSONObject().put("p_user", m.id)) }
                            reload++
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            rosterError = e.message
                        }
                    }
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } }
        )
    }
}
