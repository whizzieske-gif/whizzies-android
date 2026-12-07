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
import org.json.JSONObject

/** Group chat. Polls every 4s while the Chat tab is open. */
class ChatVm : ViewModel() {
    var msgs by mutableStateOf<List<ChatMsg>>(emptyList())
        private set
    var locked by mutableStateOf(false)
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
                poll()
                delay(4000)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private suspend fun poll() = mutex.withLock {
        try {
            val j = withContext(Dispatchers.IO) {
                JSONObject(Backend.rpc("get_chat", JSONObject().put("p_after", lastId)))
            }
            locked = j.optBoolean("locked", false)
            val a = j.getJSONArray("messages")
            if (a.length() > 0) {
                val fresh = (0 until a.length()).map {
                    val o = a.getJSONObject(it)
                    ChatMsg(o.getLong("id"), o.getString("name"), o.getBoolean("mine"), o.getString("body"), o.str("created_at"))
                }
                msgs = (msgs + fresh).distinctBy { it.id }.takeLast(200)
                lastId = fresh.last().id
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // offline or transient: try again on next tick
        }
    }

    fun send(text: String, onOk: () -> Unit) {
        if (sending || text.isBlank()) return
        sending = true
        error = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Backend.rpc("send_message", JSONObject().put("p_body", text.trim()))
                }
                onOk()
                poll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Couldn't send"
            } finally {
                sending = false
            }
        }
    }

    fun lockChat(v: Boolean) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Backend.rpc("set_chat_locked", JSONObject().put("p_locked", v))
                }
                poll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message
            }
        }
    }

    fun reset() {
        stop()
        msgs = emptyList()
        lastId = 0L
        locked = false
        error = null
    }
}
