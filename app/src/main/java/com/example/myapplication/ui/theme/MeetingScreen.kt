package com.example.myapplication

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** JaaS (8x8 hosted Jitsi). The App ID is public; the private key lives only on the server. */
object MeetingConfig {
    const val DOMAIN = "8x8.vc"
    const val APP_ID = "vpaas-magic-cookie-REPLACE_WITH_YOUR_APP_ID"
}

/** Asks the Supabase function for a signed JaaS token for this user and room. */
private suspend fun fetchJaasToken(room: String, name: String, host: Boolean): String =
    withContext(Dispatchers.IO) {
        val body = JSONObject().put("room", room).put("name", name).put("host", host)
        JSONObject(Backend.post("/functions/v1/jaas-token", body)).getString("jwt")
    }

/** What to open: [room] is the Jitsi room; [code] is shown to hosts (null for scheduled discussions). */
data class MeetingSpec(val room: String, val title: String, val code: String?, val host: Boolean)

private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

/** A fresh 6 character meeting code the host shares. */
fun newMeetingCode(): String {
    val r = java.security.SecureRandom()
    return (1..6).map { CODE_CHARS[r.nextInt(CODE_CHARS.length)] }.joinToString("")
}

fun meetingRoomForCode(code: String) = "Whizzies-" + code.trim().uppercase()

// ---------- look ----------
private val MtBg = Brush.verticalGradient(listOf(Color(0xFF04021A), Color(0xFF0A0530), Color(0xFF12073F)))
private val MtPanel = Color.White.copy(alpha = 0.06f)
private val MtLine = Color(0xFF6D4BE0).copy(alpha = 0.55f)
private val MtLilac = Color(0xFFB9A6FF)
private val MtViolet = Color(0xFF6A2BE8)
private val MtAvatars = listOf(Color(0xFF5B2BE0), Color(0xFF14B8A6), Color(0xFFF2780C), Color(0xFF1E7BFF), Color(0xFFA23CF0), Color(0xFFE5484D))

private fun d(s: String): Path = PathParser().parsePathString(s).toPath()

/** Small line icons, drawn in code (24 x 24 grid) so they stay sharp. */
@Composable
private fun MtIcon(kind: String, color: Color, size: Dp, stroke: Float = 1.9f) {
    val paths = remember(kind) {
        when (kind) {
            "mic" -> listOf("M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3z", "M5 11a7 7 0 0 0 14 0", "M12 18v3")
            "mic-off" -> listOf("M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3z", "M5 11a7 7 0 0 0 14 0", "M12 18v3", "M4 4l16 16")
            "video" -> listOf("M3 8a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M15 10.5l6-3.5v10l-6-3.5")
            "video-off" -> listOf("M3 8a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M15 10.5l6-3.5v10l-6-3.5", "M4 4l16 16")
            "share" -> listOf("M5 12v6a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6", "M12 15V4", "M8 8l4-4 4 4")
            "chat" -> listOf("M5 4h14a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9l-4 4v-4H5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z")
            "people" -> listOf("M3 20v-1.5A5 5 0 0 1 8 14h2a5 5 0 0 1 5 4.5V20", "M17 14a4 4 0 0 1 4 4v2", "M9 4.8a3.2 3.2 0 1 0 0 6.4a3.2 3.2 0 0 0 0-6.4z", "M17 6.6a2.4 2.4 0 1 0 0 4.8a2.4 2.4 0 0 0 0-4.8z")
            "exit" -> listOf("M10 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h4", "M16 8l4 4-4 4", "M20 12H9")
            "chevron" -> listOf("M6 9l6 6 6-6")
            "close" -> listOf("M6 6l12 12", "M18 6L6 18")
            "cap" -> listOf("M12 4L2 9l10 5 10-5z", "M6 11.5V16c0 1.4 2.7 3 6 3s6-1.6 6-3v-4.5", "M22 9v6")
            else -> emptyList()
        }.map { d(it) }
    }
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            val st = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            paths.forEach { drawPath(it, color, style = st) }
            if (kind == "dots") {
                listOf(5f, 12f, 19f).forEach { drawCircle(color, 1.9f, Offset(it, 12f)) }
            }
        }
    }
}

@Composable
private fun MtDots(color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        listOf(5f, 12f, 19f).forEach { drawCircle(color, 1.9f * k, Offset(it * k, 12f * k)) }
    }
}

/** The laptop with a camera and a people badge, drawn in code. */
@Composable
private fun MtIllustration(modifier: Modifier = Modifier) {
    Box(modifier.size(300.dp, 190.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawCircle(Brush.radialGradient(listOf(Color(0x663B1FD0), Color.Transparent), Offset(w * 0.5f, h * 0.5f), h * 0.62f), h * 0.62f, Offset(w * 0.5f, h * 0.5f))
            drawCircle(MtLilac.copy(alpha = 0.22f), h * 0.46f, Offset(w * 0.5f, h * 0.5f), style = Stroke(1.5.dp.toPx()))
            // laptop screen
            val sx = w * 0.27f; val sy = h * 0.14f; val sw = w * 0.46f; val sh = h * 0.50f
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF5B3BE0), Color(0xFF2E1B8F)), sy, sy + sh), Offset(sx, sy), Size(sw, sh), CornerRadius(12.dp.toPx()))
            drawRoundRect(MtLilac.copy(alpha = 0.85f), Offset(sx, sy), Size(sw, sh), CornerRadius(12.dp.toPx()), style = Stroke(3.dp.toPx()))
            drawRoundRect(Color(0xFF1C0F63), Offset(sx + 8.dp.toPx(), sy + 8.dp.toPx()), Size(sw - 16.dp.toPx(), sh - 16.dp.toPx()), CornerRadius(6.dp.toPx()))
            // laptop base
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF7B5CFF), Color(0xFFB9A6FF), Color(0xFF7B5CFF))), Offset(w * 0.20f, h * 0.65f), Size(w * 0.60f, h * 0.07f), CornerRadius(8.dp.toPx()))
            // camera glyph
            val cx = w * 0.40f; val cy = h * 0.30f; val cw = w * 0.13f; val ch = h * 0.20f
            drawRoundRect(Color(0xFFEDE7FF), Offset(cx, cy), Size(cw, ch), CornerRadius(5.dp.toPx()))
            drawPath(Path().apply {
                moveTo(cx + cw + 2.dp.toPx(), cy + ch * 0.38f); lineTo(cx + cw + w * 0.05f, cy + ch * 0.12f)
                lineTo(cx + cw + w * 0.05f, cy + ch * 0.88f); lineTo(cx + cw + 2.dp.toPx(), cy + ch * 0.62f); close()
            }, Color(0xFFEDE7FF))
            // sparkle ticks
            val tick = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color(0xFF8E6BFF), Offset(w * 0.66f, h * 0.05f), Offset(w * 0.69f, h * 0.15f), 4.dp.toPx(), StrokeCap.Round)
            drawLine(Color(0xFF8E6BFF), Offset(w * 0.73f, h * 0.17f), Offset(w * 0.80f, h * 0.12f), 4.dp.toPx(), StrokeCap.Round)
            // badge
            drawCircle(Brush.linearGradient(listOf(Color(0xFF8B4BFF), Color(0xFF4B1FC8))), h * 0.16f, Offset(w * 0.70f, h * 0.68f))
            drawCircle(MtLilac.copy(alpha = 0.6f), h * 0.16f, Offset(w * 0.70f, h * 0.68f), style = Stroke(2.dp.toPx()))
        }
        Box(Modifier.offset(x = (300 * 0.70f - 16).dp, y = (190 * 0.68f - 16).dp)) { MtIcon("people", Color.White, 32.dp, 1.6f) }
    }
}

@Composable
private fun MtPanelBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(MtPanel).border(1.2.dp, MtLine, shape).padding(14.dp), content = content)
}

@Composable
private fun MtAvatar(name: String, size: Dp, index: Int) {
    Box(
        Modifier.size(size).clip(CircleShape).background(MtAvatars[index % MtAvatars.size]),
        Alignment.Center
    ) { Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.42f).sp) }
}

@Composable
private fun MtHeader(title: String, code: String?, leaveLabel: String, onLeave: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        val pill = RoundedCornerShape(30.dp)
        Row(
            Modifier.weight(1f).clip(pill).background(MtPanel).border(1.2.dp, MtLine, pill).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MtIcon("people", MtLilac, 26.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(if (code != null) "Group meeting · $code" else "Group meeting", color = MtLilac, fontSize = 12.sp, maxLines = 1, softWrap = false)
                Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MtIcon("chevron", MtLilac, 20.dp)
        }
        Spacer(Modifier.width(10.dp))
        Row(
            Modifier.clip(RoundedCornerShape(26.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFE5174B), Color(0xFFFF3B5C))))
                .clickable(onClick = onLeave).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MtIcon("exit", Color.White, 20.dp, 2.2f)
            Spacer(Modifier.width(6.dp))
            Text(leaveLabel, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun MtControl(label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: @Composable () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(54.dp).clip(CircleShape)
                .background(if (active) Brush.linearGradient(listOf(Color(0xFF8B4BFF), Color(0xFF5B2BE0))) else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.06f))))
                .border(1.2.dp, MtLine, CircleShape),
            Alignment.Center
        ) { icon() }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 14.sp, maxLines = 2)
    }
}

private fun shareCode(ctx: android.content.Context, code: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "Join my Whizzies group meeting. Code: $code\nOpen Whizzies > Community > Group > Group meeting > Join with code.")
    }
    ctx.startActivity(Intent.createChooser(send, "Share meeting code"))
}

private class MeetBridge(
    val joined: () -> Unit, val people: (List<String>) -> Unit, val audio: (Boolean) -> Unit,
    val video: (Boolean) -> Unit, val closed: () -> Unit
) {
    private val h = Handler(Looper.getMainLooper())
    @JavascriptInterface fun onJoined() { h.post { joined() } }
    @JavascriptInterface fun onPeople(json: String) {
        val a = JSONArray(json)
        val l = (0 until a.length()).map { a.getString(it) }
        h.post { people(l) }
    }
    @JavascriptInterface fun onAudio(muted: Boolean) { h.post { audio(muted) } }
    @JavascriptInterface fun onVideo(muted: Boolean) { h.post { video(muted) } }
    @JavascriptInterface fun onClosed() { h.post { closed() } }
}

private fun meetPage(room: String, name: String, videoMuted: Boolean, jwt: String): String {
    fun js(s: String) = org.json.JSONObject.quote(s)
    return """
<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body,#m{margin:0;height:100%;background:#04021a}</style></head><body><div id="m"></div>
<script src="https://${MeetingConfig.DOMAIN}/${MeetingConfig.APP_ID}/external_api.js"></script>
<script>
var myId=null;
var api=new JitsiMeetExternalAPI(${js(MeetingConfig.DOMAIN)},{
  roomName:${js(MeetingConfig.APP_ID + "/" + room)}, jwt:${js(jwt)}, parentNode:document.getElementById('m'), width:'100%', height:'100%',
  configOverwrite:{prejoinPageEnabled:false,startWithAudioMuted:true,startWithVideoMuted:$videoMuted,disableDeepLinking:true,
    toolbarButtons:[],disableInviteFunctions:true,hideConferenceSubject:true,hideConferenceTimer:true,disableThirdPartyRequests:true},
  interfaceConfigOverwrite:{MOBILE_APP_PROMO:false,TOOLBAR_BUTTONS:[],SHOW_JITSI_WATERMARK:false,SHOW_WATERMARK_FOR_GUESTS:false,
    DEFAULT_BACKGROUND:'#04021a',SETTINGS_SECTIONS:[]},
  userInfo:{displayName:${js(name)}}
});
function names(){try{var p=api.getParticipantsInfo();
  Android.onPeople(JSON.stringify(p.filter(function(x){return x.participantId!==myId}).map(function(x){return x.displayName||'Guest'})));}catch(e){}}
api.addListener('videoConferenceJoined',function(e){myId=e.id;Android.onJoined();names();});
['participantJoined','participantLeft','displayNameChange'].forEach(function(ev){api.addListener(ev,function(){setTimeout(names,300)})});
api.addListener('audioMuteStatusChanged',function(e){Android.onAudio(e.muted)});
api.addListener('videoMuteStatusChanged',function(e){Android.onVideo(e.muted)});
api.addListener('readyToClose',function(){Android.onClosed()});
function cmd(c){api.executeCommand(c)}
</script></body></html>
""".trimIndent()
}

/** Full-screen group meeting. Hosts first see their code, then start the meeting. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MeetingDialog(spec: MeetingSpec, name: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var started by remember { mutableStateOf(!spec.host) }
    var micOk by remember { mutableStateOf(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var camOk by remember { mutableStateOf(ctx.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        micOk = r[Manifest.permission.RECORD_AUDIO] == true || micOk
        camOk = r[Manifest.permission.CAMERA] == true || camOk
    }
    LaunchedEffect(started) {
        if (started && !micOk) ask.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA))
    }
    BackHandler(onBack = onClose)

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Box(Modifier.fillMaxSize().background(MtBg)) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Brush.radialGradient(listOf(Color(0x664A1FD0), Color.Transparent), Offset(0f, 0f), size.width * 0.8f), size.width * 0.8f, Offset(0f, 0f))
                drawCircle(Brush.radialGradient(listOf(Color(0x553B1FD0), Color.Transparent), Offset(size.width, size.height), size.width * 0.7f), size.width * 0.7f, Offset(size.width, size.height))
            }
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                if (!started) MeetingStart(spec, onStart = { started = true }, onClose = onClose)
                else if (!micOk) {
                    MtHeader(spec.title, spec.code, "Leave", onClose)
                    Column(Modifier.fillMaxSize().padding(28.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                        MtIcon("mic", Color.White, 56.dp)
                        Spacer(Modifier.height(12.dp))
                        Text("Allow the microphone to join", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
                        Text("The camera is optional.", color = MtLilac, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { ask.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)) }) { Text("Allow") }
                    }
                } else MeetingLive(spec, name.ifBlank { "Student" }, camOk, onClose)
            }
            AppErrorHost()   // errors show over the meeting too (this is a separate window)
        }
    }
}

/** Host sees the code before the meeting starts. */
@Composable
private fun MeetingStart(spec: MeetingSpec, onStart: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val code = spec.code.orEmpty()
    MtHeader(spec.title, null, "Cancel", onClose)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(10.dp))
        MtIllustration()
        Text("Your meeting code", color = MtLilac, fontSize = 16.sp)
        Text(code, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 52.sp, letterSpacing = 8.sp)
        Text("Share this code with the people you want in your meeting.", color = MtLilac, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
        Spacer(Modifier.height(18.dp))
        MtPanelBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MtIcon("cap", MtLilac, 34.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(spec.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    Text("Join, discuss and learn together", color = MtLilac, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(28.dp)).background(MtPanel).border(1.4.dp, MtLine, RoundedCornerShape(28.dp))
                    .clickable { shareCode(ctx, code) },
                Arrangement.Center, Alignment.CenterVertically
            ) { MtIcon("share", Color.White, 20.dp); Spacer(Modifier.width(8.dp)); Text("Share code", color = Color.White, fontWeight = FontWeight.Bold) }
            Box(
                Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(28.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF8B4BFF), Color(0xFF5B2BE0)))).clickable(onClick = onStart),
                Alignment.Center
            ) { Text("Start meeting", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ColumnScope.MeetingLive(spec: MeetingSpec, name: String, camOk: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var web by remember { mutableStateOf<WebView?>(null) }
    var joined by remember { mutableStateOf(false) }
    var others by remember { mutableStateOf<List<String>>(emptyList()) }
    var muted by remember { mutableStateOf(true) }
    var camOff by remember { mutableStateOf(!camOk) }
    var showPeople by remember { mutableStateOf(true) }
    var moreOpen by remember { mutableStateOf(false) }
    var jwt by remember { mutableStateOf<String?>(null) }
    var jwtError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(spec.room) {
        if (MeetingConfig.APP_ID.contains("REPLACE")) {
            jwtError = "Meetings aren't set up yet (set MeetingConfig.APP_ID)."
            return@LaunchedEffect
        }
        runCatching { fetchJaasToken(spec.room, name, spec.host) }
            .onSuccess { jwt = it }
            .onFailure {
                jwtError = if (it.message?.contains("function was not found", ignoreCase = true) == true)
                    "Meetings aren't available right now. Please try again later."
                else AppErrors.friendly(it, "Couldn't start the meeting")
                AppErrors.show(it, "Couldn't start the meeting")
            }
    }
    DisposableEffect(Unit) { onDispose { web?.let { it.loadUrl("about:blank"); it.destroy() } } }
    fun cmd(c: String) { web?.evaluateJavascript("cmd('$c')", null) }
    val count = others.size + 1
    val alone = others.isEmpty()

    MtHeader(spec.title, spec.code, "Leave", onClose)
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        // ---- Stage: the video, with the welcome picture on top while you are alone ----
        Box(
            Modifier.fillMaxWidth().height(if (alone) 330.dp else 300.dp).clip(RoundedCornerShape(24.dp))
        ) {
            val token = jwt
            if (token != null) AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { c ->
                    WebView(c).apply {
                        web = this
                        setBackgroundColor(android.graphics.Color.parseColor("#04021A"))
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.userAgentString = settings.userAgentString.replace("; wv", "")
                        addJavascriptInterface(
                            MeetBridge(
                                joined = { joined = true }, people = { others = it },
                                audio = { muted = it }, video = { camOff = it }, closed = onClose
                            ), "Android"
                        )
                        webChromeClient = object : WebChromeClient() {
                            override fun onPermissionRequest(request: PermissionRequest) {
                                if (request.origin.host == MeetingConfig.DOMAIN) request.grant(request.resources) else request.deny()
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                                if (req.url.host == MeetingConfig.DOMAIN) return false
                                runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, req.url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                return true
                            }
                        }
                        loadDataWithBaseURL("https://${MeetingConfig.DOMAIN}/", meetPage(spec.room, name, !camOk, token), "text/html", "utf-8", null)
                    }
                }
            )
            if (alone) Column(
                Modifier.fillMaxSize().background(Color(0xFF080428)),
                Arrangement.Center, Alignment.CenterHorizontally
            ) {
                MtIllustration()
                Text("Group Meeting", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
                Text(
                    jwtError ?: if (joined) "You’re in the meeting!" else "Connecting...", color = MtLilac, fontSize = 17.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Box(Modifier.padding(top = 4.dp).width(110.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Brush.horizontalGradient(listOf(Color.Transparent, MtViolet, Color.Transparent))))
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- Meeting info ----
        MtPanelBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MtIcon("cap", MtLilac, 34.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(spec.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Join, discuss and learn together", color = MtLilac, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.padding(horizontal = 10.dp).width(1.dp).height(40.dp).background(MtLine))
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.08f)).border(1.dp, MtLine, RoundedCornerShape(20.dp))
                        .clickable { showPeople = !showPeople }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MtIcon("people", MtLilac, 20.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("$count", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- Controls ----
        MtPanelBox {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                MtControl(if (muted) "Unmute" else "Mute", active = false, onClick = { cmd("toggleAudio") }, modifier = Modifier.weight(1f)) {
                    MtIcon(if (muted) "mic-off" else "mic", Color.White, 26.dp)
                }
                MtControl(if (camOff) "Turn On\nCamera" else "Turn Off\nCamera", active = false, onClick = {
                    if (camOk) cmd("toggleVideo") else Toast.makeText(ctx, "Allow the camera in Settings to use video", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.weight(1f)) { MtIcon(if (camOff) "video-off" else "video", Color.White, 26.dp) }
                MtControl("Share\nScreen", active = true, onClick = {
                    Toast.makeText(ctx, "Screen sharing is not available on phones yet", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.weight(1f)) { MtIcon("share", Color.White, 26.dp) }
                MtControl("Chat", active = false, onClick = { cmd("toggleChat") }, modifier = Modifier.weight(1f)) { MtIcon("chat", Color.White, 26.dp) }
                Box(Modifier.weight(1f)) {
                    MtControl("More", active = true, onClick = { moreOpen = true }, modifier = Modifier.fillMaxWidth()) { MtDots(Color.White, 28.dp) }
                    DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                        DropdownMenuItem(text = { Text("Raise hand") }, onClick = { moreOpen = false; cmd("toggleRaiseHand") })
                        DropdownMenuItem(text = { Text("Tile view") }, onClick = { moreOpen = false; cmd("toggleTileView") })
                        spec.code?.let { c -> DropdownMenuItem(text = { Text("Share code $c") }, onClick = { moreOpen = false; shareCode(ctx, c) }) }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---- Participants ----
        if (showPeople) MtPanelBox {
            Box(Modifier.align(Alignment.CenterHorizontally).width(46.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(MtLilac.copy(alpha = 0.55f)))
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MtIcon("people", MtLilac, 28.dp)
                Spacer(Modifier.width(10.dp))
                Text("Participants ($count)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, modifier = Modifier.weight(1f))
                Box(Modifier.clip(CircleShape).clickable { showPeople = false }.padding(6.dp)) { MtIcon("close", Color.White, 22.dp, 2.2f) }
            }
            Spacer(Modifier.height(12.dp))
            val all = listOf("You") + others
            val shown = all.take(5)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                shown.forEachIndexed { i, n ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(56.dp)) {
                            MtAvatar(if (i == 0) name else n, 56.dp, i)
                            if (i == 0) Box(Modifier.align(Alignment.BottomEnd).size(16.dp).background(Color(0xFF22C55E), CircleShape).border(2.dp, Color(0xFF0A0530), CircleShape))
                        }
                        Text(n, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                if (all.size > 5) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(56.dp).clip(CircleShape).border(1.4.dp, MtLine, CircleShape), Alignment.Center) {
                        Text("+${all.size - 5}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    }
                    Text("More", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
                repeat(maxOf(0, 6 - shown.size - if (all.size > 5) 1 else 0)) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}
