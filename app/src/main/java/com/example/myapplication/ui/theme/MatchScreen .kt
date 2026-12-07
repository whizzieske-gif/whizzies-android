package com.example.myapplication

import androidx.compose.foundation.Image
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Good = Color(0xFFB7E4C7)
private val Bad = Color(0xFFF5B7B1)

@Composable
fun MatchScreen(vm: MatchVm, library: List<MaterialMeta>, plan: String, onUpgrade: () -> Unit) {
    DisposableEffect(Unit) {
        vm.resume()
        onDispose { vm.pause() }
    }
    val u = vm.ui
    val st = u.state
    Box(Modifier.fillMaxSize()) {
        when {
            u.id == null -> MatchEntry(vm, u, library, plan, onUpgrade)
            st == null -> MatchLoading(vm, u)
            st.status == "lobby" -> MatchLobby(vm, u, st)
            st.status == "running" -> MatchPlay(vm, u, st)
            else -> MatchResults(vm, u, st)
        }
        if (vm.isLive) LiveBadge(Modifier.align(Alignment.TopEnd).padding(12.dp))
    }
}

/** Red "Live" pill: shown for the host and every player while a match is open. */
@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "live")
    val a by pulse.animateFloat(
        1f, 0.3f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(800), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "dot"
    )
    Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFF2A1A6E), modifier = modifier) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(Color(0xFFFF2D55).copy(alpha = a), androidx.compose.foundation.shape.CircleShape))
            Spacer(Modifier.width(8.dp))
            Text("Live", color = WzWhite, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MatchLoading(vm: MatchVm, u: MatchUi) {
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        if (u.error == null) {
            CircularProgressIndicator()
        } else {
            Text(u.error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { vm.leave() }) { Text("Back") }
        }
    }
}

private fun sizeLabel(ctx: android.content.Context, id: String): String {
    val b = java.io.File(ctx.filesDir, "materials/$id.dat").length()
    return if (b >= 1048576) "%.1f MB".format(b / 1048576.0) else "${maxOf(1, (b + 512) / 1024)} KB"
}

@Composable
private fun MatchEntry(vm: MatchVm, u: MatchUi, library: List<MaterialMeta>, plan: String, onUpgrade: () -> Unit) {
    var code by remember { mutableStateOf("") }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val purple = Color(0xFF4B2BB5)
    val deep = Color(0xFF3A1F9E)
    val softPurple = Color(0xFFE2DBFF)
    val card = RoundedCornerShape(26.dp)
    val canHost = plan != "free"
    Column(Modifier.fillMaxSize().background(Color(0xFFF4F1FF)).verticalScroll(rememberScrollState())) {
        Image(
            painterResource(R.drawable.wz_match_top), "Live Match: race your friends on the same questions",
            Modifier.fillMaxWidth().aspectRatio(719f / 335f), contentScale = ContentScale.FillWidth
        )
        // ---- Join with a code ----
        Box(Modifier.fillMaxWidth().padding(horizontal = 11.dp)) {
            Surface(shape = card, color = WzWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth().padding(top = 15.dp)) {
                Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 30.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(26.dp), color = Color(0xFFEFEBFB), modifier = Modifier.weight(1f).height(52.dp)) {
                        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(painterResource(R.drawable.wz_m_scan), null, Modifier.size(26.dp))
                            Spacer(Modifier.width(10.dp))
                            androidx.compose.foundation.text.BasicTextField(
                                value = code,
                                onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(color = Color(0xFF2A1A6E), fontSize = 17.sp, fontWeight = FontWeight.Bold),
                                decorationBox = { inner ->
                                    if (code.isEmpty()) Text("Enter match code...", color = Color(0xFF9A93C0), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    inner()
                                }
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    val on = !u.busy && code.length >= 4
                    Box(
                        Modifier.width(96.dp).height(52.dp).clip(RoundedCornerShape(26.dp))
                            .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                                if (on) listOf(Color(0xFFFFD43B), Color(0xFFFFB300)) else listOf(Color(0xFFE8DDB0), Color(0xFFD9CA8C))))
                            .clickable(enabled = on) { vm.join(code) },
                        contentAlignment = Alignment.Center
                    ) { Text("Join  \u203A", color = Color(0xFF2A1A6E), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) }
                }
            }
            Image(
                painterResource(R.drawable.wz_m_join_tab), null,
                Modifier.padding(start = 18.dp).height(30.dp), contentScale = ContentScale.FillHeight
            )
        }
        Spacer(Modifier.height(10.dp))
        // ---- Host a match ----
        Surface(
            shape = card, modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp),
            color = Color.Transparent
        ) {
            Box(Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFDCD3FF), Color(0xFFEAE5FF))))) {
                Row(Modifier.padding(start = 8.dp, end = 12.dp, top = 18.dp, bottom = 14.dp)) {
                    Column(Modifier.weight(1f)) {
                        Image(painterResource(R.drawable.wz_m_host_tab), null, Modifier.height(33.dp), contentScale = ContentScale.FillHeight)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Pick your notes. 10 multiple-choice questions are made once for everyone. Players see only the questions, never your notes.",
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontWeight = FontWeight.Medium,
                            fontSize = 14.sp, lineHeight = 21.sp, color = Color(0xFF2A1A6E),
                            modifier = Modifier.padding(start = 6.dp, end = 4.dp)
                        )
                        if (!canHost) {
                            Text("Hosting needs a Basic or Full plan. Joining is free.", fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
                            TextButton(onClick = onUpgrade) { Text("See plans") }
                        }
                    }
                    Column(Modifier.width(118.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(painterResource(R.drawable.wz_m_book), null, Modifier.width(112.dp), contentScale = ContentScale.FillWidth)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.width(92.dp).height(32.dp).clip(RoundedCornerShape(16.dp)).background(deep)
                                .clickable(enabled = !u.busy && canHost && library.isNotEmpty()) { library.firstOrNull()?.let(vm::host) },
                            Arrangement.Center, Alignment.CenterVertically
                        ) { Text("\u25B6  Host", color = WzWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // ---- Your notes ----
        Column(Modifier.padding(horizontal = 9.dp)) {
            if (library.isEmpty()) Text("Upload notes in the Study tab first.", Modifier.padding(8.dp))
            Surface(shape = RoundedCornerShape(22.dp), color = WzWhite, shadowElevation = 3.dp) {
                Column {
                    library.forEachIndexed { i, mt ->
                        val ext = mt.name.substringAfterLast('.', "").lowercase()
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            when (ext) {
                                "pdf" -> Image(painterResource(R.drawable.wz_m_pdf), null, Modifier.size(50.dp))
                                "ppt", "pptx" -> Image(painterResource(R.drawable.wz_m_ppt), null, Modifier.size(50.dp))
                                else -> Surface(shape = RoundedCornerShape(12.dp), color = purple, modifier = Modifier.size(46.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Text(ext.uppercase().take(4).ifBlank { "DOC" }, color = WzWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(mt.name, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 2, color = Color(0xFF1F1A4D))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(painterResource(R.drawable.wz_m_clip), null, Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(sizeLabel(ctx, mt.id), color = Color(0xFF8D88AE), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            Row(
                                Modifier.width(76.dp).height(40.dp).clip(RoundedCornerShape(20.dp)).background(softPurple)
                                    .clickable(enabled = !u.busy && canHost) { vm.host(mt) },
                                Arrangement.Center, Alignment.CenterVertically
                            ) {
                                Image(painterResource(R.drawable.wz_m_rocket), null, Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Host", color = purple, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            }
                        }
                        if (i < library.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0EDFA)))
                    }
                }
            }
            if (u.busy) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Please wait... (making questions can take ~20 seconds)")
                }
            }
            u.error?.let { Spacer(Modifier.height(12.dp)); Text(it, color = MaterialTheme.colorScheme.error) }
        }
        Spacer(Modifier.height(12.dp))
        Image(
            painterResource(R.drawable.wz_match_bottom), "Play, compete, win",
            Modifier.fillMaxWidth().aspectRatio(719f / 260f), contentScale = ContentScale.FillWidth
        )
    }
}

private val MatchNight = Color(0xFF08203B)

@Composable
private fun TrophyHeader(title: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Image(
        painterResource(R.drawable.wz_trophy), null,
        Modifier.fillMaxWidth(0.75f).aspectRatio(287f / 153f).clip(RoundedCornerShape(20.dp)),
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun Ranking(st: MatchState) {
    st.players.forEachIndexed { i, p ->
        WzCard(Modifier.fillMaxWidth().padding(vertical = 3.dp), container = if (p.me) Color(0xFFFFF3CC) else WzWhite) {
            Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween) {
                Text(
                    listOf("🥇", "🥈", "🥉").getOrElse(i) { "${i + 1}." } + "  " + p.name + if (p.me) " (you)" else "",
                    fontWeight = FontWeight.Bold
                )
                Text("${p.score} pts")
            }
        }
    }
}

private val MatchBg = androidx.compose.ui.graphics.Brush.verticalGradient(
    listOf(Color(0xFF2A0B78), Color(0xFF4513AE), Color(0xFF2B0C74))
)
private val PanelDark = Color(0xFF1B0B52)
private val PanelLine = Color(0xFF7C3AED)
private val Lilac = Color(0xFFD6B8FF)
private val Gold = Color(0xFFFFC53D)
private val AvatarColors = listOf(
    Color(0xFFA23CF0), Color(0xFF1E7BFF), Color(0xFF23B24A), Color(0xFF6D28D9), Color(0xFF14B8C4), Color(0xFFF2780C)
)
private val OptionColors = listOf(
    listOf(Color(0xFF2F8BFF), Color(0xFF0B52E0)),
    listOf(Color(0xFF55E04A), Color(0xFF1FA21B)),
    listOf(Color(0xFFFFA62B), Color(0xFFFF5A0B)),
    listOf(Color(0xFFC04BFF), Color(0xFF7B1FE3))
)

private fun avatarColor(name: String) = AvatarColors[(name.hashCode() and 0x7fffffff) % AvatarColors.size]

/** A round avatar with the player's first letter. */
@Composable
private fun PlayerDot(name: String, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(size).clip(androidx.compose.foundation.shape.CircleShape).background(avatarColor(name))
            .border(2.dp, Color.White.copy(alpha = 0.35f), androidx.compose.foundation.shape.CircleShape),
        Alignment.Center
    ) {
        Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.42f).sp)
    }
}

/** The open book and feather, drawn in code so it stays sharp at any size. */
@Composable
private fun BookLogo(modifier: Modifier) {
    val paths = remember {
        listOf(
            "M2 5.5c3.2-1.2 6.2-.9 10 1.3v13c-3.8-2.2-6.8-2.5-10-1.3z",
            "M22 5.5c-1.6-.6-3.1-.8-4.6-.7M12 6.8v13c3.8-2.2 6.8-2.5 10-1.3V9",
            "M15.5 10c0-3 2.2-6 6-7-.2 3.4-2.2 6.4-5 7.6z"
        ).map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() }
    }
    androidx.compose.foundation.Canvas(modifier) {
        val k = size.width / 24f
        withTransform({ scale(k, k, androidx.compose.ui.geometry.Offset.Zero) }) {
            paths.forEach {
                drawPath(it, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(
                    1.5f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round
                ))
            }
        }
    }
}

@Composable
private fun MatchHeader(players: Int) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BookLogo(Modifier.size(38.dp))
        Spacer(Modifier.width(8.dp))
        Text("Whizzies", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, maxLines = 1, softWrap = false)
        Spacer(Modifier.weight(1f))
        val pill = RoundedCornerShape(22.dp)
        Row(
            Modifier.clip(pill).background(PanelDark).border(1.5.dp, Color(0xFF6D3BD6), pill).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(10.dp).background(Color(0xFF22C55E), androidx.compose.foundation.shape.CircleShape))
            Spacer(Modifier.width(7.dp))
            Text("Live Match • $players Players", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun Podium(players: List<MatchPlayer>) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(PanelDark).border(1.5.dp, PanelLine, shape).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("🏆", fontSize = 34.sp)
        players.take(3).forEachIndexed { i, p ->
            if (i > 0) Box(Modifier.width(1.dp).height(64.dp).background(PanelLine.copy(alpha = 0.6f)))
            Column(Modifier.weight(1f).padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(listOf("1st", "2nd", "3rd")[i], color = Color.White, fontSize = 14.sp)
                Spacer(Modifier.height(2.dp))
                PlayerDot(p.name, 36.dp)
                Spacer(Modifier.height(2.dp))
                Text(p.name, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text("${p.score} pts", color = Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
            }
        }
        if (players.size < 3) repeat(3 - players.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun TimerRing(left: Int, frac: Float, caption: String?) {
    Box(Modifier.size(88.dp), Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = 9.dp.toPx()
            val inset = w / 2f
            val arcSize = androidx.compose.ui.geometry.Size(size.width - w, size.height - w)
            drawCircle(Color(0xFF14083F), radius = size.width / 2f)
            drawArc(Color(0xFF3B1E8A), 0f, 360f, false, androidx.compose.ui.geometry.Offset(inset, inset), arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(w))
            drawArc(
                androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Color(0xFFB04CFF), Color(0xFF2E8BFF), Color(0xFFB04CFF))),
                -90f, 360f * frac, false, androidx.compose.ui.geometry.Offset(inset, inset), arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$left", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 28.sp)
            Text(caption ?: "s", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 12.sp)
        }
    }
}

@Composable
private fun OptionButton(
    i: Int, text: String, alpha: Float, mark: String?, outlined: Boolean, enabled: Boolean,
    modifier: Modifier, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier.height(76.dp).graphicsLayerAlpha(alpha).clip(shape)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(OptionColors[i % 4]))
            .border(if (outlined) 3.dp else 1.5.dp, if (outlined) Color.White else Color.White.copy(alpha = 0.35f), shape)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).background(Color.White.copy(alpha = 0.18f), androidx.compose.foundation.shape.CircleShape)
                .border(2.dp, Color.White.copy(alpha = 0.7f), androidx.compose.foundation.shape.CircleShape),
            Alignment.Center
        ) { Text("ABCD"[i % 4].toString(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp) }
        Spacer(Modifier.width(10.dp))
        Text(
            text, color = Color.White, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f),
            fontSize = if (text.length > 22) 13.sp else if (text.length > 12) 16.sp else 21.sp,
            lineHeight = if (text.length > 22) 16.sp else 22.sp, maxLines = 3,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        if (mark != null) Text(mark, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
    }
}

private fun Modifier.graphicsLayerAlpha(a: Float): Modifier = this.graphicsLayer { alpha = a }

@Composable
private fun MatchPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(PanelDark).border(1.5.dp, PanelLine, shape).padding(14.dp), content = content)
}

@Composable
private fun MatchLobby(vm: MatchVm, u: MatchUi, st: MatchState) {
    val ctx = LocalContext.current
    var secs by remember { mutableStateOf(20) }
    Column(
        Modifier.fillMaxSize().background(MatchBg).verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MatchHeader(st.players.size)
        Spacer(Modifier.height(20.dp))
        Text("Room ID", color = Lilac, fontSize = 14.sp)
        Text(st.code, color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, letterSpacing = 6.sp)
        TextButton(onClick = {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Join my Whizzies live match! Code: ${st.code}")
            }
            ctx.startActivity(Intent.createChooser(send, "Share code"))
        }) { Text("Share code", color = Gold, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(8.dp))
        MatchPanel {
            Text("Players (${st.players.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            st.players.forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlayerDot(p.name, 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(p.name + if (p.me) " (you)" else "", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (st.isHost) {
            MatchPanel {
                Text("Time for each question", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                listOf(listOf(10, 15, 20), listOf(30, 45, 60)).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.spacedBy(8.dp)) {
                        row.forEach { v ->
                            val on = secs == v
                            Box(
                                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp))
                                    .background(if (on) Gold else Color.White.copy(alpha = 0.12f))
                                    .clickable { secs = v },
                                Alignment.Center
                            ) { Text("${v}s", color = if (on) Color(0xFF2A1A6E) else Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
                        }
                    }
                }
                Text("A question ends when everyone has answered or the time is up.", color = Lilac, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { vm.start(secs) },
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF2A1A6E)),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("Start Match", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) }
        } else {
            Text("Waiting for the host to start...", color = Color.White, fontSize = 16.sp)
            Text("The host sets the time for each question.", color = Lilac, fontSize = 12.sp)
        }
        TextButton(onClick = { vm.leave() }) { Text("Leave", color = Color.White) }
        if (u.reconnecting) Text("Reconnecting...", color = Lilac, fontSize = 12.sp)
        u.error?.let { Text(it, color = WzBad) }
    }
}

@Composable
private fun MatchPlay(vm: MatchVm, u: MatchUi, st: MatchState) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(200) }
    }
    val phaseMs = st.phaseMs ?: return
    val elapsed = now + u.offsetMs - phaseMs
    val cur = st.cur
    val reveal = st.phase == "reveal"

    Column(Modifier.fillMaxSize().background(MatchBg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp)) {
        MatchHeader(st.players.size)
        Spacer(Modifier.height(14.dp))
        if (!reveal && elapsed < 0) {
            Spacer(Modifier.height(90.dp))
            Text("Get ready...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 26.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text("${(-elapsed / 1000) + 1}", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 96.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            return@Column
        }
        Podium(st.players)
        Spacer(Modifier.height(22.dp))

        val totalMs = (if (reveal) st.revealSeconds else st.qSeconds) * 1000L
        val left = ((totalMs - elapsed + 999) / 1000).toInt().coerceIn(0, (totalMs / 1000).toInt())
        val frac = (1f - elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
        val q = u.questions.firstOrNull { it.idx == cur }
        val picked = u.myChoice[cur]
        val result = u.myResult[cur]

        // ---- Question card ----
        Box(Modifier.fillMaxWidth()) {
            val shape = RoundedCornerShape(28.dp)
            Box(
                Modifier.fillMaxWidth().padding(top = 18.dp, end = 10.dp).clip(shape).background(PanelDark).border(1.5.dp, PanelLine, shape)
                    .padding(start = 18.dp, end = 92.dp, top = 36.dp, bottom = 26.dp).heightIn(min = 96.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(q?.q ?: "Loading question...", color = Color.White, fontWeight = FontWeight.ExtraBold,
                    fontSize = if ((q?.q?.length ?: 0) > 90) 17.sp else 22.sp, lineHeight = if ((q?.q?.length ?: 0) > 90) 22.sp else 29.sp)
            }
            Box(
                Modifier.align(Alignment.TopCenter).clip(RoundedCornerShape(22.dp))
                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFF6D2BE0), Color(0xFF8B3DF0))))
                    .border(1.5.dp, PanelLine, RoundedCornerShape(22.dp)).padding(horizontal = 30.dp, vertical = 8.dp)
            ) { Text("Question ${cur + 1} / ${st.n}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) }
            Box(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = 26.dp)) {
                TimerRing(left, frac, if (reveal) "next" else null)
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- Answers ----
        val opts = q?.options.orEmpty()
        opts.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { c, text ->
                    val i = row * 2 + c
                    val correct = reveal && st.curAnswer == i
                    val mine = picked == i
                    val dim = when {
                        reveal -> if (correct || mine) 1f else 0.4f
                        picked != null && !mine -> 0.5f
                        else -> 1f
                    }
                    val mark = when {
                        reveal && correct -> "✓"
                        reveal && mine -> "✗"
                        else -> null
                    }
                    OptionButton(i, text, dim, mark, outlined = correct || (mine && !reveal), enabled = !reveal && picked == null,
                        modifier = Modifier.weight(1f)) { vm.answer(cur, i) }
                }
            }
        }
        if (!reveal && picked != null) {
            Text(
                if (result == null) "Answer sent..." else if (result.first) "Locked in. Waiting for the others..." else "Locked in. Waiting for the others...",
                color = Lilac, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(14.dp))

        if (reveal) {
            // ---- Round results ----
            MatchPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Round ${cur + 1} results", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    Text(if (cur + 1 >= st.n) "Final results next" else "Next in ${left}s", color = Lilac, fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
                val shown = st.players.take(8).let { top -> top + st.players.filter { it.me && it !in top } }
                shown.forEach { p ->
                    val rank = st.players.indexOf(p) + 1
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (p.me) Color.White.copy(alpha = 0.12f) else Color.Transparent).padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$rank", color = Gold, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(22.dp))
                        PlayerDot(p.name, 32.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(p.name + if (p.me) " (you)" else "", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            when (p.lastCorrect) { true -> "✓"; false -> "✗"; null -> "–" },
                            color = when (p.lastCorrect) { true -> Color(0xFF4ADE80); false -> Color(0xFFF87171); null -> Lilac },
                            fontWeight = FontWeight.ExtraBold, fontSize = 18.sp
                        )
                        Text("+${p.lastPoints ?: 0}", color = Lilac, fontSize = 13.sp, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                        Text("${p.score}", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                    }
                }
            }
        } else {
            // ---- Players' progress ----
            MatchPanel {
                val answered = st.players.count { it.answeredNow || (it.me && picked != null) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("👥  Players’ Progress", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text("$answered / ${st.players.size} answered", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp)) {
                    st.players.forEach { p ->
                        val done = p.answeredNow || (p.me && picked != null)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
                            Box(Modifier.size(54.dp)) {
                                PlayerDot(p.name, 50.dp)
                                Box(
                                    Modifier.align(Alignment.BottomEnd).size(22.dp)
                                        .background(if (done) Color(0xFF22C55E) else PanelDark, androidx.compose.foundation.shape.CircleShape)
                                        .border(2.dp, if (done) Color(0xFF22C55E) else Lilac, androidx.compose.foundation.shape.CircleShape),
                                    Alignment.Center
                                ) { if (done) Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
                            }
                            Text(p.name, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val tip = RoundedCornerShape(26.dp)
            Row(
                Modifier.fillMaxWidth().clip(tip).background(PanelDark).border(1.5.dp, PanelLine, tip).padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚡", fontSize = 26.sp, color = Color(0xFFB57BFF))
                Spacer(Modifier.width(14.dp))
                Text("Answer fast! Get more points!", color = Color(0xFFB57BFF), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
        u.error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = WzBad) }
        if (u.reconnecting) Text("Reconnecting...", color = Lilac, fontSize = 12.sp)
    }
}

@Composable
private fun MatchResults(vm: MatchVm, u: MatchUi, st: MatchState) {
    var review by remember { mutableStateOf(false) }
    val gold = ButtonDefaults.buttonColors(containerColor = WzGold, contentColor = WzNavy)
    val mine = st.players.indexOfFirst { it.me }
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            Modifier.fillMaxSize().background(MatchBg).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TrophyHeader("Match finished")
            Text(st.title, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(12.dp))
            Ranking(st)
            if (mine in 0..2) {
                Text(
                    "You're in the top 3!", textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).background(WzSky).padding(10.dp)
                )
            }
            if (u.questions.isNotEmpty() && u.questions.all { it.answer != null }) {
                Button(onClick = { review = !review }, colors = gold, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    Text(if (review) "Hide Results" else "View Results")
                }
                if (review) u.questions.forEach { q ->
                    val chosen = u.myChoice[q.idx]
                    WzCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${q.idx + 1}. ${q.q}", fontWeight = FontWeight.Bold)
                            Text("Answer: ${q.options.getOrNull(q.answer ?: -1) ?: "-"}")
                            Text("You: " + (chosen?.let { q.options.getOrNull(it) } ?: "no answer"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            TextButton(onClick = { vm.leave() }) { Text("Back", color = Color.White) }
        }
    }
}
