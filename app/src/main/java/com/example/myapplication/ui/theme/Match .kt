package com.example.myapplication

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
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

data class MatchRef(val id: Long, val code: String)
data class MatchPlayer(
    val name: String, val score: Int, val me: Boolean, val answered: Int,
    val answeredNow: Boolean = false, val lastCorrect: Boolean? = null, val lastPoints: Int? = null
)
data class MatchQ(val idx: Int, val q: String, val options: List<String>, val answer: Int?)
data class MatchState(
    val title: String, val code: String, val status: String, val phase: String, val cur: Int, val isHost: Boolean,
    val serverMs: Long, val phaseMs: Long?, val qSeconds: Int, val revealSeconds: Int, val n: Int,
    val curAnswer: Int?, val players: List<MatchPlayer>
)
data class MatchUi(
    val id: Long? = null,
    val state: MatchState? = null,
    val questions: List<MatchQ> = emptyList(),
    val busy: Boolean = false,
    val error: String? = null,
    val reconnecting: Boolean = false,
    val myChoice: Map<Int, Int> = emptyMap(),
    val myResult: Map<Int, Pair<Boolean, Int>> = emptyMap(),
    val offsetMs: Long = 0L
)

/** Live match: lobby -> synced questions -> leaderboard. Everything is checked on the server. */
class MatchVm(private val app: Application) : AndroidViewModel(app) {
    var ui by mutableStateOf(MatchUi())
        private set

    private var job: Job? = null
    private val mutex = Mutex()

    private fun fail(e: Exception) {
        ui = ui.copy(busy = false, error = e.message ?: "Something went wrong")
    }

    /** One AI call makes the questions for everyone. The notes themselves are never shared. */
    fun host(m: MaterialMeta) {
        ui = ui.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val (ex, _) = withContext(Dispatchers.IO) { Materials.load(app, m.id) }
                val ref = Api.createMatch(ex, m.name)
                enter(ref.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    fun join(code: String) {
        val c = code.trim().uppercase()
        if (c.length < 4) { ui = ui.copy(error = "Enter the match code"); return }
        ui = ui.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val id = withContext(Dispatchers.IO) {
                    Backend.rpc("join_match", JSONObject().put("p_code", c)).trim().toLong()
                }
                enter(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    private fun enter(id: Long) {
        ui = MatchUi(id = id)
        startPolling()
    }

    /** Host only: [seconds] is the time for each question. */
    fun start(seconds: Int = 20) {
        val id = ui.id ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { Backend.rpc("start_match", JSONObject().put("p_id", id).put("p_seconds", seconds)) }
                poll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ui = ui.copy(error = e.message)
            }
        }
    }

    fun answer(idx: Int, choice: Int) {
        val id = ui.id ?: return
        if (ui.myChoice.containsKey(idx)) return
        ui = ui.copy(myChoice = ui.myChoice + (idx to choice), error = null)
        viewModelScope.launch {
            try {
                val j = withContext(Dispatchers.IO) {
                    JSONObject(
                        Backend.rpc(
                            "submit_answer",
                            JSONObject().put("p_id", id).put("p_idx", idx).put("p_choice", choice)
                        )
                    )
                }
                ui = ui.copy(myResult = ui.myResult + (idx to Pair(j.getBoolean("correct"), j.getInt("points"))))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ui = ui.copy(error = e.message)
            }
        }
    }

    fun leave() {
        stopPolling()
        ui = MatchUi()
    }

    fun reset() = leave()

    /** True for the host and every player from joining until the match finishes. */
    val isLive: Boolean
        get() = ui.id != null && ui.error == null && (ui.state?.status.let { it == null || it == "lobby" || it == "running" })

    /** Screen visible again: keep the match going. */
    fun resume() { if (ui.id != null) startPolling() }
    fun pause() = stopPolling()

    private fun startPolling() {
        job?.cancel()
        job = viewModelScope.launch {
            while (isActive) {
                poll()
                delay(1000)
            }
        }
    }

    private fun stopPolling() {
        job?.cancel()
        job = null
    }

    private suspend fun poll() = mutex.withLock {
        val id = ui.id ?: return@withLock
        try {
            val j = withContext(Dispatchers.IO) {
                JSONObject(Backend.rpc("match_state", JSONObject().put("p_id", id)))
            }
            val st = parseState(j)
            ui = ui.copy(state = st, offsetMs = st.serverMs - System.currentTimeMillis(), reconnecting = false)
            val needQ = st.status != "lobby" &&
                (ui.questions.isEmpty() || (st.status == "finished" && ui.questions.any { it.answer == null }))
            if (needQ) {
                val a = withContext(Dispatchers.IO) {
                    JSONArray(Backend.rpc("match_questions", JSONObject().put("p_id", id)))
                }
                ui = ui.copy(questions = parseQs(a))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ui = if (ui.state == null) ui.copy(error = e.message) else ui.copy(reconnecting = true)
        }
    }

    private fun parseState(j: JSONObject): MatchState {
        val pa = j.getJSONArray("players")
        val players = (0 until pa.length()).map {
            val o = pa.getJSONObject(it)
            MatchPlayer(
                o.getString("name"), o.getInt("score"), o.getBoolean("me"), o.getInt("answered"),
                o.optBoolean("answered_now", false),
                if (o.isNull("last_correct")) null else o.getBoolean("last_correct"),
                if (o.isNull("last_points")) null else o.getInt("last_points")
            )
        }
        return MatchState(
            j.getString("title"), j.getString("code"), j.getString("status"), j.getString("phase"), j.getInt("cur"),
            j.getBoolean("is_host"), j.getLong("server_ms"),
            if (j.isNull("phase_ms")) null else j.getLong("phase_ms"),
            j.getInt("q_seconds"), j.getInt("reveal_seconds"), j.getInt("n"),
            if (j.isNull("cur_answer")) null else j.getInt("cur_answer"), players
        )
    }

    private fun parseQs(a: JSONArray): List<MatchQ> = (0 until a.length()).map {
        val o = a.getJSONObject(it)
        val oa = o.getJSONArray("options")
        MatchQ(
            o.getInt("idx"), o.getString("q"),
            (0 until oa.length()).map { i -> oa.getString(i) },
            if (o.has("answer") && !o.isNull("answer")) o.getInt("answer") else null
        )
    }
}
