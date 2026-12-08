package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Backend.init(applicationContext)   // sets up the saved sign-in session storage
        if (savedInstanceState == null) OAuth.read(intent)

        // TEMPORARY crash catcher: saves the crash, then shows it on the next launch so you can screenshot it.
        val crashFile = java.io.File(filesDir, "last_crash.txt")
        val previousCrash = if (crashFile.exists()) crashFile.readText() else null
        val oldHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try { crashFile.writeText(android.util.Log.getStackTraceString(error)) } catch (_: Throwable) { }
            oldHandler?.uncaughtException(thread, error)
        }

        setContent {
            var crash by remember { mutableStateOf(previousCrash) }
            val c = crash
            if (c != null) {
                CrashScreen(c) { crashFile.delete(); crash = null }
            } else {
                WhizziesTheme {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        WhizziesApp()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        OAuth.read(intent)
    }
}

/** Receives whizzies://auth?code=... after Google sign-in. */
object OAuth {
    var code by mutableStateOf<String?>(null)
    fun read(i: android.content.Intent?) {
        val d = i?.data ?: return
        if (d.scheme == "whizzies" && d.host == "auth") code = d.getQueryParameter("code")
    }
}

val MIME_TYPES = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "text/plain"
)

@Composable
fun WhizziesApp(
    auth: AuthVm = viewModel(),
    vm: QuizVm = viewModel(),
    chat: ChatVm = viewModel(),
    dm: DmVm = viewModel(),
    events: EventsVm = viewModel(),
    match: MatchVm = viewModel(),
    account: AccountVm = viewModel()
) {
    val ctx = LocalContext.current
    val a = auth.ui

    LaunchedEffect(OAuth.code) {
        OAuth.code?.let {
            OAuth.code = null
            auth.google(it)
        }
    }

    // Wipe the previous user's screens when signed out; run discussion reminders while signed in
    LaunchedEffect(a.loggedIn) {
        if (!a.loggedIn) {
            chat.reset(); dm.reset(); events.reset(); match.reset(); account.reset(); vm.reset()
            EventReminders.cancel(ctx)
        } else {
            EventReminders.schedule(ctx)
            if (Features.PAYMENTS) account.refresh()
        }
    }

    when {
        a.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        !a.loggedIn -> AuthScreen(a, auth::submitAuth)
        a.group == null && a.needsProfile -> {
            BackHandler { auth.loadGroup() }
            ProfileSetupScreen(a, auth::join, auth::signOut)
        }
        a.group == null -> RetryScreen(a, auth::loadGroup, auth::signOut)
        else -> WhizziesTheme(themeFor(a.group?.course)) {
            // Tell the AI which course (and chosen units) to pick open sources for
            val course = a.group?.course.orEmpty()
            LaunchedEffect(course) { StudyContext.set(themeFor(course), UnitPrefs.get(ctx, course)) }
            MainTabs(a, auth, vm, chat, dm, events, match, account)
        }
    }
}

@Composable
private fun MainTabs(
    a: AuthUi, auth: AuthVm, vm: QuizVm, chat: ChatVm, dm: DmVm,
    events: EventsVm, match: MatchVm, account: AccountVm
) {
    var showPlans by remember { mutableStateOf(false) }
    var communitySub by remember { mutableStateOf(0) }
    val ui = vm.ui
    val stats by vm.store.stats.collectAsState(initial = Stats())
    val reminder by vm.store.reminder.collectAsState(initial = ReminderPref())
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.onFile(uri)
    }

    LaunchedEffect(a.tab) { if (a.tab == 0) events.refresh() }

    // Presence heartbeat while the tabs are showing
    LaunchedEffect(Unit) {
        while (true) {
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    Backend.rpc("touch_presence")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            kotlinx.coroutines.delay(60_000)
        }
    }

    // Quiz, results, notes and flashcards take over the whole screen (like the concept board)
    if (ui.screen != Screen.HOME) {
        when (ui.screen) {
            Screen.QUIZ -> QuizScreen(ui, vm::answerMcq, vm::typed, vm::submitShort, vm::next, vm::skip, vm::reset)
            Screen.DONE -> DoneScreen(ui, stats, vm::reset)
            Screen.NOTES -> NotesScreen(vm)
            Screen.FLASH -> FlashcardsScreen(vm)
            Screen.HOME -> {}
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            WzBottomBar(selected = a.tab, liveBadge = match.isLive) { i ->
                showPlans = false
                auth.setTab(i)
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (ui.busy) {
                LinearProgressIndicator(
                    Modifier.fillMaxWidth(),
                    color = WzPrimary,
                    trackColor = WzPale
                )
                Text(
                    "Working with AI... this can take about 20 seconds",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            ui.error?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            Box(Modifier.weight(1f)) {
                if (showPlans) {
                    PlansScreen(account) { showPlans = false }
                } else {
                    when (a.tab) {
                        0 -> HomeTab(
                            name = a.group?.name.orEmpty(),
                            stats = stats,
                            library = vm.library,
                            events = events.events,
                            onDaily = vm::dailyQuiz,
                            onOpen = { vm.startQuiz(it) },
                            onGo = { tab, sub ->
                                communitySub = sub
                                auth.setTab(tab)
                            }
                        )
                        1 -> StudyCentre(vm) { picker.launch(MIME_TYPES) }
                        2 -> MatchScreen(
                            match,
                            vm.library,
                            if (Features.PAYMENTS) account.info.plan else "full"
                        ) { showPlans = true }
                        3 -> CommunityTab(
                            communitySub, { communitySub = it }, a, auth, chat, dm, events,
                            quizTitle = vm.dailyPick()?.name,
                            onQuiz = vm::dailyQuiz,
                            onStudy = { auth.setTab(1) }
                        )
                        else -> ProfileTab(
                            a, vm, stats, reminder,
                            planLabel = if (!Features.PAYMENTS) "" else
                                "${account.info.plan.replaceFirstChar { it.uppercase() }} plan · Wallet KSh ${account.info.balance}",
                            onPlans = { showPlans = true },
                            onSignOut = auth::signOut,
                            onChangeGroup = auth::changeGroup
                        )
                    }
                }
            }
        }
    }
}

/** TEMPORARY: shows the last crash. Remove CrashScreen and the crash catcher in onCreate once the bug is fixed. */
@Composable
private fun CrashScreen(trace: String, onDismiss: () -> Unit) {
    val key = trace.lines()
        .filter { it.contains("Exception") || it.contains("Error") || it.contains("Caused by") || it.contains("com.example") }
        .take(30)
        .joinToString("\n")
    Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color.White) {
        Column(Modifier.statusBarsPadding().padding(16.dp)) {
            Text("The app crashed last time. Screenshot this screen and send it.", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onDismiss, modifier = Modifier.padding(vertical = 8.dp)) { Text("Dismiss and retry") }
            Text(
                key.ifBlank { trace.take(2500) },
                fontSize = 10.sp,
                color = androidx.compose.ui.graphics.Color.Black,
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
            )
        }
    }
}
