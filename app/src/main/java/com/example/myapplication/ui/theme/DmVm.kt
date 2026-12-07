package com.example.myapplication

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Direct messages: request -> accept -> chat. Polls while the Inbox tab is open. */
class DmVm : ViewModel() {
    var threads by mutableStateOf<List<DmThread>>(emptyList())
        private set
    var members by mutableStateOf<List<DmMember>>(emptyList())
        private set
    var current by mutableStateOf<DmThread?>(null)
        private set
    var msgs by mutableStateOf<List<ChatMsg>>(emptyList())
        private set
    var openStatus by mutableStateOf("accepted")
        private set
    var info by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var sending by mutableStateOf(false)
        private set

    private var lastId = 0L
    private var job: Job? = null
    private val mutex = Mutex()

    fun start() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            while (isActive) {
                tick()
                delay(if (current == null) 6000 else 3000)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private suspend fun tick() = mutex.withLock {
        try {
            val t = current
            if (t == null) loadInbox() else loadThread(t)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // offline or transient: retry next tick
        }
    }

    private suspend fun loadInbox() {
        val (th, mem) = withContext(Dispatchers.IO) {
            val a = JSONArray(Backend.rpc("dm_inbox"))
            val m = JSONArray(Backend.rpc("group_members"))
            val ths = (0 until a.length()).map {
                val o = a.getJSONObject(it)
                DmThread(
                    o.getLong("thread_id"), o.getString("other_id"), o.getString("name"),
                    o.getString("status"), o.getBoolean("i_requested"),
                    o.str("last_body"), o.str("last_at"), o.optInt("unread", 0)
                )
            }
            val mems = (0 until m.length()).map {
                val o = m.getJSONObject(it)
                DmMember(
                    o.getString("user_id"), o.getString("name"),
                    if (o.isNull("status")) null else o.getString("status")
                )
            }
            ths to mems
        }
        threads = th
        members = mem
    }

    private suspend fun loadThread(t: DmThread) {
        val j = withContext(Dispatchers.IO) {
            JSONObject(Backend.rpc("dm_get", JSONObject().put("p_thread", t.id).put("p_after", lastId)))
        }
        if (current?.id != t.id) return   // user switched thread meanwhile
        openStatus = if (j.isNull("status")) "gone" else j.getString("status")
        val a = j.getJSONArray("messages")
        if (a.length() > 0) {
            val fresh = (0 until a.length()).map {
                val o = a.getJSONObject(it)
                ChatMsg(o.getLong("id"), o.getString("name"), o.getBoolean("mine"), o.getString("body"), o.str("created_at"))
            }
            msgs = (msgs + fresh).distinctBy { it.id }.takeLast(200)
            lastId = fresh.last().id
        }
    }

    private fun refreshNow() { viewModelScope.launch { tick() } }

    fun request(userId: String) {
        info = null; error = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { Backend.rpc("dm_request", JSONObject().put("p_to", userId)) }
                info = "Request sent. They need to accept before you can chat."
                tick()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't send request"
            }
        }
    }

    fun respond(threadId: Long, action: String) {
        info = null; error = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Backend.rpc("dm_respond", JSONObject().put("p_thread", threadId).put("p_action", action))
                }
                tick()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't update"
            }
        }
    }

    fun openThread(t: DmThread) {
        current = t; msgs = emptyList(); lastId = 0L; openStatus = t.status
        error = null; info = null
        refreshNow()
    }

    fun closeThread() {
        current = null; msgs = emptyList(); lastId = 0L; error = null
        refreshNow()
    }

    fun send(text: String, onOk: () -> Unit) {
        val t = current ?: return
        if (sending || text.isBlank()) return
        sending = true; error = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Backend.rpc("dm_send", JSONObject().put("p_thread", t.id).put("p_body", text.trim()))
                }
                onOk()
                tick()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't send"
            } finally {
                sending = false
            }
        }
    }

    fun reset() {
        stop()
        threads = emptyList(); members = emptyList(); current = null; msgs = emptyList()
        lastId = 0L; info = null; error = null; openStatus = "accepted"
    }
}
