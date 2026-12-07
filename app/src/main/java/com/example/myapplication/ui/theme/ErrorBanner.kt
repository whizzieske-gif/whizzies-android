package com.example.myapplication

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/**
 * One place for every error in the app.
 *
 *   AppErrors.show("Something broke")            // plain message
 *   AppErrors.show(exception)                    // turns it into a friendly message
 *   scope.launch(AppErrors.handler) { ... }      // any uncaught error in that job is shown
 *
 * The banner itself is drawn by [AppErrorHost], which hides itself after 7 seconds.
 * Safe to call from any thread.
 */
object AppErrors {
    const val SHOW_MILLIS = 7_000L

    data class Item(val id: Long, val message: String)

    private val ids = AtomicLong(0)
    private val _current = MutableStateFlow<Item?>(null)
    val current: StateFlow<Item?> = _current.asStateFlow()

    fun show(message: String?) {
        val text = message?.trim().orEmpty().ifBlank { "Something went wrong" }
        _current.value = Item(ids.incrementAndGet(), text)
    }

    fun show(t: Throwable, fallback: String = "Something went wrong") {
        if (t is CancellationException) return
        show(friendly(t, fallback))
    }

    /** Hides the banner. With an id, only hides that exact error (so a newer one is not cut short). */
    fun dismiss(id: Long? = null) {
        val c = _current.value ?: return
        if (id == null || c.id == id) _current.value = null
    }

    /** Pass to launch(...) so uncaught errors in that coroutine are shown instead of crashing. */
    val handler = CoroutineExceptionHandler { _, t -> show(t) }

    fun friendly(t: Throwable, fallback: String = "Something went wrong"): String = when (t) {
        is java.net.UnknownHostException,
        is java.net.ConnectException -> "No internet connection. Check your network and try again."
        is java.net.SocketTimeoutException -> "The request timed out. Please try again."
        else -> t.message?.takeIf { it.isNotBlank() } ?: fallback
    }
}

/**
 * Put this once at the top of a screen's root Box, as the LAST child, so it draws over everything:
 *
 *   Box(Modifier.fillMaxSize()) {
 *       ...your screen...
 *       AppErrorHost()
 *   }
 */
@Composable
fun AppErrorHost(modifier: Modifier = Modifier) {
    val item by AppErrors.current.collectAsState()

    // Keep the last message so the text does not vanish while the banner slides away.
    var last by remember { mutableStateOf<AppErrors.Item?>(null) }
    SideEffect { if (item != null) last = item }
    val shown = item ?: last

    // Restarts for every new error, so each one gets the full 7 seconds.
    LaunchedEffect(item?.id) {
        val id = item?.id ?: return@LaunchedEffect
        delay(AppErrors.SHOW_MILLIS)
        AppErrors.dismiss(id)
    }

    Box(modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
        AnimatedVisibility(
            visible = item != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            Surface(
                color = Color(0xFFB3261E),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth().clickable { AppErrors.dismiss() }
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(26.dp).background(Color.White, CircleShape), Alignment.Center) {
                        Text("!", color = Color(0xFFB3261E), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        shown?.message.orEmpty(),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("✕", color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp)
                }
            }
        }
    }
}
