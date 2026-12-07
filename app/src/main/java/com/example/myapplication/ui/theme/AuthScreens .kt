package com.example.myapplication

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp

@Composable
private fun Msgs(a: AuthUi) {
    a.error?.let { Spacer(Modifier.height(12.dp)); Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
    a.info?.let { Spacer(Modifier.height(12.dp)); Text(it, textAlign = TextAlign.Center) }
}

@Composable
fun AuthScreen(a: AuthUi, onSubmit: (String, String, Boolean) -> Unit) {
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var keep by remember { mutableStateOf(Backend.remember) }
    var forgot by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    fun google() {
        Backend.remember = keep
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Backend.googleUrl())))
    }
    var signUp by remember { mutableStateOf(false) }
    var welcome by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    if (welcome) {
        Onboarding(::google) { create -> signUp = create; welcome = false }
        return
    }
    androidx.activity.compose.BackHandler { welcome = true }
    val round = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxSize().background(WzWhite).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextButton(onClick = { welcome = true }, modifier = Modifier.align(Alignment.Start)) { Text("←", style = MaterialTheme.typography.headlineSmall) }
        Image(painterResource(R.drawable.wz_brand), "Whizzies", Modifier.size(width = 120.dp, height = 128.dp), contentScale = ContentScale.Fit)
        Text(if (signUp) "Create Account" else "Welcome Back!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(if (signUp) "Sign up to start learning" else "Log in to continue")
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(
            email, { email = it }, placeholder = { Text("Email address") }, leadingIcon = { Text("✉️") },
            singleLine = true, shape = round, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            pw, { pw = it }, placeholder = { Text("Password (min 6)") }, leadingIcon = { Text("🔒") },
            trailingIcon = { TextButton(onClick = { show = !show }) { Text(if (show) "Hide" else "Show") } },
            singleLine = true, shape = round, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (show) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(keep, { keep = it })
                Text("Remember me")
            }
            TextButton(onClick = { forgot = true }) { Text("Forgot password?") }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { Backend.remember = keep; onSubmit(email, pw, signUp) },
            enabled = !a.busy && email.isNotBlank() && pw.length >= 6,
            colors = ButtonDefaults.buttonColors(containerColor = WzGreen, contentColor = WzWhite),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) { Text(if (a.busy) "Please wait..." else if (signUp) "Sign Up" else "Sign In") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = ::google, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            GoogleLogo(20.dp)
            Spacer(Modifier.width(10.dp))
            Text("Continue with Google")
        }
        Spacer(Modifier.height(10.dp))
        if (forgot) ForgotPasswordDialog(email) { forgot = false }
        TextButton(onClick = { signUp = !signUp }) {
            Text(if (signUp) "Already have an account? Log In" else "Don't have an account? Sign Up")
        }
        Msgs(a)
    }
}

// Bundled so the welcome screen looks the same on every phone, whatever the system font is.
// Needs res/font/lato_regular.ttf and res/font/lato_bold.ttf
private val OnbFont = FontFamily(
    Font(R.font.lato_regular, FontWeight.Normal),
    Font(R.font.lato_bold, FontWeight.Bold)
)

private fun DrawScopeStroke(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)

@Composable
private fun EnvelopeIcon(size: Dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            drawRoundRect(Color.White, Offset(2f, 4f), Size(20f, 16f), CornerRadius(3f, 3f))
            val flap = Path().apply { moveTo(3.8f, 7.2f); lineTo(12f, 13.2f); lineTo(20.2f, 7.2f) }
            drawPath(flap, WzNavy, style = DrawScopeStroke(1.7f))
        }
    }
}

@Composable
private fun PersonIcon(size: Dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            drawCircle(WzNavy, 4.4f, Offset(12f, 7.5f))
            val body = Path().apply {
                moveTo(3.5f, 21f)
                cubicTo(3.5f, 15.5f, 7.5f, 13f, 12f, 13f)
                cubicTo(16.5f, 13f, 20.5f, 15.5f, 20.5f, 21f)
                close()
            }
            drawPath(body, WzNavy)
        }
    }
}

@Composable
private fun ChevronIcon(size: Dp) {
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        withTransform({ scale(k, k, Offset.Zero) }) {
            val p = Path().apply { moveTo(8.5f, 4.5f); lineTo(16f, 12f); lineTo(8.5f, 19.5f) }
            drawPath(p, Color.White, style = DrawScopeStroke(2.6f))
        }
    }
}

@Composable
private fun Onboarding(onGoogle: () -> Unit, onGo: (Boolean) -> Unit) {
    val wide = Modifier.fillMaxWidth().height(52.dp)
    val label = 17.sp
    Column(Modifier.fillMaxSize().background(WzBg).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        WelcomeHero()
        val pill = androidx.compose.foundation.shape.RoundedCornerShape(30.dp)
        Column(Modifier.padding(horizontal = 22.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = { onGo(true) }, modifier = wide, shape = pill,
                colors = ButtonDefaults.buttonColors(containerColor = WzNavy, contentColor = WzWhite)
            ) {
                EnvelopeIcon(24.dp)
                Spacer(Modifier.width(10.dp))
                Text("Sign Up with Email", fontFamily = OnbFont, fontWeight = FontWeight.Bold, fontSize = label)
                Spacer(Modifier.width(10.dp))
                ChevronIcon(14.dp)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onGoogle, modifier = wide, shape = pill,
                colors = ButtonDefaults.outlinedButtonColors(containerColor = WzWhite),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, WzGold)
            ) {
                GoogleLogo(22.dp)
                Spacer(Modifier.width(12.dp))
                Text("Continue with Google", color = WzNavy, fontFamily = OnbFont, fontWeight = FontWeight.Normal, fontSize = label)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(WzLine))
                Text("OR", Modifier.padding(horizontal = 14.dp), color = WzNavy, fontFamily = OnbFont, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Box(Modifier.weight(1f).height(1.dp).background(WzLine))
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { onGo(false) }, modifier = wide, shape = pill,
                colors = ButtonDefaults.outlinedButtonColors(containerColor = WzWhite),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, WzNavy)
            ) {
                PersonIcon(22.dp)
                Spacer(Modifier.width(10.dp))
                Text("Log In", color = WzNavy, fontFamily = OnbFont, fontWeight = FontWeight.Normal, fontSize = label)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Don't have an account?", color = WzNavy, fontFamily = OnbFont, fontSize = 15.sp)
                TextButton(onClick = { onGo(true) }) {
                    Text("Sign Up", color = WzNavy, fontFamily = OnbFont, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().background(WzGreen).padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painterResource(R.drawable.wz_brand), null, Modifier.size(44.dp), contentScale = ContentScale.Fit)
            Spacer(Modifier.width(14.dp))
            Box(Modifier.width(1.dp).height(34.dp).background(WzWhite.copy(alpha = 0.55f)))
            Spacer(Modifier.width(14.dp))
            Text("LEARN SMARTER. TOGETHER.", color = WzWhite, fontFamily = OnbFont, letterSpacing = 2.sp, fontSize = 13.sp)
        }
    }
}

@Composable
fun ProfileSetupScreen(a: AuthUi, onJoin: (String, String, Boolean) -> Unit, onSignOut: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var course by remember { mutableStateOf<String?>(null) }
    var uni by remember { mutableStateOf<Pair<String, String>?>(null) }
    var year by remember { mutableStateOf<Int?>(null) }
    var leader by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Join your group", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("Students in the same university, course and year are grouped together.")
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            name, { name = it }, label = { Text("Your name") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Text("University", style = MaterialTheme.typography.titleMedium)
        UNIVERSITIES.forEach { u ->
            WzCard(Modifier.fillMaxWidth().padding(vertical = 3.dp), onClick = { uni = u }, selected = uni == u) {
                Text(u.first, Modifier.padding(14.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Year of study", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..6).forEach { y -> WzChip("$y", year == y) { year = y } }
        }
        Spacer(Modifier.height(12.dp))
        Text("Course", style = MaterialTheme.typography.titleMedium)
        var courseOpen by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { courseOpen = true }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text(course?.let { prettyCourse(it) } ?: "Choose your course  ▾")
            }
            DropdownMenu(expanded = courseOpen, onDismissRequest = { courseOpen = false }) {
                COURSE_GROUPS.forEach { (category, list) ->
                    Text(category, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    list.forEach { c ->
                        DropdownMenuItem(text = { Text(c.name) }, onClick = { course = c.name; courseOpen = false })
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(leader, { leader = it })
            Text("I'm the group leader (one per group)")
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onJoin(name, "${uni!!.second} · ${course!!} · Year ${year!!}", leader) },
            enabled = !a.busy && name.trim().length >= 2 && course != null && uni != null && year != null
        ) { Text(if (a.busy) "Joining..." else "Join group") }
        TextButton(onClick = onSignOut) { Text("Sign out") }
        Msgs(a)
    }
}

@Composable
fun RetryScreen(a: AuthUi, onRetry: () -> Unit, onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("Couldn't load your account", style = MaterialTheme.typography.titleMedium)
        Msgs(a)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text("Retry") }
        TextButton(onClick = onSignOut) { Text("Sign out") }
    }
}

@Composable
fun GroupScreen(a: AuthUi, onRefresh: () -> Unit, onSignOut: () -> Unit, ev: EventsVm) {
    val g = a.group ?: return
    val ctx = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) { ev.refresh() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text(g.course, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        val who = if (g.isLeader) "You are the group leader" else "Member"
        Text("${g.members} member${if (g.members == 1) "" else "s"} · $who")
        a.info?.let { Spacer(Modifier.height(8.dp)); Text(it) }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Discussions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = { ev.refresh() }) { Text("Refresh") }
                Button(onClick = {
                    if (Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(ctx)) {
                        perm.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    showDialog = true
                }) { Text("Schedule") }
            }
        }
        if (ev.events.isEmpty()) Text("No discussions scheduled.", style = MaterialTheme.typography.labelMedium)
        ev.events.forEach { e ->
            EventRow(
                e, canDelete = e.mine || g.isLeader,
                onJoin = {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(EventApi.ROOM_BASE + e.room)))
                },
                onDelete = { ev.delete(e.id) }
            )
        }
        ev.error?.let { Spacer(Modifier.height(6.dp)); Text(it, color = MaterialTheme.colorScheme.error) }

        if (g.isLeader) {
            Spacer(Modifier.height(20.dp))
            Text("Today's daily quiz (10+ questions)", style = MaterialTheme.typography.titleMedium)
            Text("You see who finished. Marks stay private.", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            a.activity.forEach { m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) {
                    Text(m.name)
                    Text(if (m.done) "✓ Done" else "○ Not yet")
                }
            }
            OutlinedButton(onClick = onRefresh) { Text("Refresh") }
            ManageMembers()
        }
        a.error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = MaterialTheme.colorScheme.error) }
    }

    if (showDialog) {
        NewEventDialog(
            onDismiss = { showDialog = false },
            onCreate = { title, ms -> ev.create(title, ms) { showDialog = false } }
        )
    }
}

@Composable
fun EventRow(e: GroupEvent, canDelete: Boolean, onJoin: () -> Unit, onDelete: () -> Unit) {
    val whenTxt = SimpleDateFormat("EEE d MMM · HH:mm", Locale.getDefault()).format(Date(e.startsAt))
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(e.title, fontWeight = FontWeight.Bold)
            Text("$whenTxt · by ${e.by}", style = MaterialTheme.typography.labelMedium)
            Row {
                TextButton(onClick = onJoin) { Text("Join room") }
                if (canDelete) TextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
fun NewEventDialog(onDismiss: () -> Unit, onCreate: (String, Long) -> Unit) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var ms by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                add(Calendar.HOUR_OF_DAY, 1)
                set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        )
    }
    val label = SimpleDateFormat("EEE d MMM yyyy · HH:mm", Locale.getDefault()).format(Date(ms))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule a discussion") },
        text = {
            Column {
                OutlinedTextField(
                    value = title, onValueChange = { title = it.take(80) },
                    label = { Text("Topic") }, singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Text(label, fontWeight = FontWeight.Bold)
                Row {
                    TextButton(onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = ms }
                        DatePickerDialog(
                            ctx,
                            { _, y, mo, d ->
                                ms = Calendar.getInstance().apply { timeInMillis = ms; set(y, mo, d) }.timeInMillis
                            },
                            c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) { Text("Pick date") }
                    TextButton(onClick = {
                        val c = Calendar.getInstance().apply { timeInMillis = ms }
                        TimePickerDialog(
                            ctx,
                            { _, h, mi ->
                                ms = Calendar.getInstance().apply {
                                    timeInMillis = ms; set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, mi)
                                }.timeInMillis
                            },
                            c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true
                        ).show()
                    }) { Text("Pick time") }
                }
                Text("Members get a notification before it starts.", style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title.trim(), ms) },
                enabled = title.isNotBlank() && ms > System.currentTimeMillis() - 5 * 60_000
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
