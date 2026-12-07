package com.example.myapplication

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GroupEvent(
    val id: Long, val title: String, val startsAt: Long,
    val room: String, val by: String, val mine: Boolean
)

object EventApi {
    // Free public video rooms. Change this one line to use another Jitsi server.
    const val ROOM_BASE = "https://meet.jit.si/"

    /** Blocking: call on IO. */
    fun fetch(): List<GroupEvent> {
        val a = JSONArray(Backend.rpc("list_events"))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            GroupEvent(
                o.getLong("id"), o.getString("title"), o.getLong("starts_ms"),
                o.getString("room"), o.getString("by"), o.getBoolean("mine")
            )
        }
    }
}

class EventsVm : ViewModel() {
    var events by mutableStateOf<List<GroupEvent>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun refresh() {
        viewModelScope.launch {
            try {
                events = withContext(Dispatchers.IO) { EventApi.fetch() }
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message
            }
        }
    }

    fun create(title: String, startMs: Long, onOk: () -> Unit) {
        error = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Backend.rpc("create_event", JSONObject().put("p_title", title).put("p_starts_ms", startMs))
                }
                onOk()
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't create"
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { Backend.rpc("delete_event", JSONObject().put("p_id", id)) }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't delete"
            }
        }
    }

    fun reset() {
        events = emptyList()
        error = null
    }
}

/** Checks every ~15 min for discussions starting within 30 min and notifies once per event. */
class EventWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        Backend.init(ctx)
        if (!Backend.signedIn) return Result.success()
        return try {
            val events = withContext(Dispatchers.IO) { EventApi.fetch() }
            val prefs = ctx.getSharedPreferences("events", Context.MODE_PRIVATE)
            val seen = prefs.getStringSet("notified", emptySet())!!.toMutableSet()
            val now = System.currentTimeMillis()
            for (e in events) {
                val minsLeft = (e.startsAt - now) / 60_000
                if (minsLeft in -10..30 && Reminders.canNotify(ctx) && seen.add(e.id.toString())) {
                    val whenTxt = if (minsLeft > 0) "starts in $minsLeft min" else "is starting now"
                    Reminders.notify(
                        ctx, "Discussion: ${e.title}", "Your group discussion $whenTxt. Tap to open Whizzies.",
                        id = 2000 + (e.id % 1000).toInt(), channel = "events", channelName = "Group discussions"
                    )
                }
            }
            prefs.edit().putStringSet("notified", seen.toList().takeLast(100).toSet()).apply()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

object EventReminders {
    private const val WORK = "event_reminders"

    fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<EventWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
    }
}
