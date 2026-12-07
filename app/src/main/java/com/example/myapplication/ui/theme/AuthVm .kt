package com.example.myapplication

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class AuthVm(app: Application) : AndroidViewModel(app) {
    var ui by mutableStateOf(AuthUi())
        private set

    init {
        Backend.init(app)
        if (Backend.signedIn) loadGroup() else ui = ui.copy(loading = false)
    }

    fun submitAuth(email: String, pw: String, signUp: Boolean) {
        ui = ui.copy(busy = true, error = null, info = null)
        viewModelScope.launch {
            try {
                val inNow = withContext(Dispatchers.IO) {
                    if (signUp) Backend.signUp(email.trim(), pw)
                    else { Backend.signIn(email.trim(), pw); true }
                }
                if (inNow) loadGroupNow()
                else ui = ui.copy(busy = false, info = "Check your email to confirm, then sign in.")
            } catch (e: Exception) {
                ui = ui.copy(busy = false, error = e.message ?: "Failed")
            }
        }
    }

    fun google(code: String) {
        ui = ui.copy(busy = true, error = null, info = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { Backend.finishGoogle(code) }
                loadGroupNow()
            } catch (e: Exception) {
                ui = ui.copy(loading = false, busy = false, error = e.message ?: "Google sign-in failed")
            }
        }
    }

    fun loadGroup() { viewModelScope.launch { loadGroupNow() } }

    private suspend fun loadGroupNow() {
        ui = ui.copy(error = null)
        try {
            val g = withContext(Dispatchers.IO) {
                val t = Backend.rpc("my_group").trim()
                if (t.isEmpty() || t == "null") null
                else JSONObject(t).let { MyGroup(it.getString("course"), it.getBoolean("is_leader"), it.getInt("members"), it.optString("name", "")) }
            }
            val note = if (g != null) null else withContext(Dispatchers.IO) {
                runCatching {
                    val n = GroupNotices.fetch()
                    if (n.isNotEmpty()) GroupNotices.markRead()
                    n.joinToString("\n") { it.body }.ifBlank { null }
                }.getOrNull()
            }
            ui = ui.copy(loading = false, busy = false, loggedIn = true, group = g, needsProfile = g == null, info = note ?: ui.info)
            if (g?.isLeader == true) refreshActivity()
        } catch (e: Exception) {
            ui = ui.copy(loading = false, busy = false, loggedIn = Backend.signedIn, error = e.message)
        }
    }

    fun join(name: String, course: String, leader: Boolean) {
        ui = ui.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val res = withContext(Dispatchers.IO) {
                    JSONObject(
                        Backend.rpc(
                            "join_group",
                            JSONObject().put("p_name", name).put("p_course", course).put("p_leader", leader)
                        )
                    )
                }
                if (res.optBoolean("pending")) {
                    ui = ui.copy(busy = false, info = "Request sent. The group leader must approve before you can rejoin.")
                    return@launch
                }
                loadGroupNow()
                if (res.optBoolean("leader_taken"))
                    ui = ui.copy(info = "This group already has a leader. You joined as a member.")
            } catch (e: Exception) {
                ui = ui.copy(busy = false, error = e.message ?: "Couldn't join")
            }
        }
    }

    fun refreshActivity() {
        viewModelScope.launch {
            try {
                val list = withContext(Dispatchers.IO) {
                    val a = JSONArray(Backend.rpc("group_activity"))
                    (0 until a.length()).map {
                        val o = a.getJSONObject(it)
                        Member(o.getString("name"), o.getBoolean("done_today"))
                    }
                }
                ui = ui.copy(activity = list)
            } catch (e: Exception) {
                ui = ui.copy(error = e.message)
            }
        }
    }

    /** Opens the group picker again. Back returns without changing. */
    fun changeGroup() { ui = ui.copy(group = null, needsProfile = true, error = null, info = null) }

    fun setTab(i: Int) { ui = ui.copy(tab = i) }

    fun signOut() {
        Backend.signOut()
        ui = AuthUi(loading = false)
    }
}
