package com.example.myapplication

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.util.TimeZone

private val Context.ds by preferencesDataStore("whizzies")

/**
 * Streak and accuracy are kept per account. Numbers saved before accounts were tracked belong to the
 * first account that opens the app after the update (it keeps the old keys); every other account
 * gets its own keys with the user id in front.
 */
class Store(context: Context) {
    private val ds = context.applicationContext.ds
    private val kOwner = stringPreferencesKey("legacy_owner")
    private val kRemOn = intPreferencesKey("rem_on")
    private val kRemH = intPreferencesKey("rem_h")
    private val kRemM = intPreferencesKey("rem_m")

    /** The signed-in user id, re-checked every second so switching accounts updates the screen. */
    private val user: Flow<String> = flow {
        while (true) { emit(Backend.userId); delay(1000) }
    }.distinctUntilChanged()

    private fun pre(owner: String?, u: String) = if (owner == u) "" else "${u}_"
    private fun key(pre: String, name: String) = intPreferencesKey(pre + name)

    private fun read(p: Preferences, pre: String): Stats {
        val t = today()
        val last = p[key(pre, "last_qual_day")] ?: -10
        return Stats(
            streak = if (last >= t - 1) p[key(pre, "day_streak")] ?: 0 else 0,
            best = p[key(pre, "best_day_streak")] ?: 0,
            answered = p[key(pre, "answered")] ?: 0,
            correct = p[key(pre, "correct")] ?: 0,
            todayCount = if ((p[key(pre, "day")] ?: -1) == t) p[key(pre, "today")] ?: 0 else 0
        )
    }

    /**
     * Streak rule: a day counts when you answer 10 questions. Miss a whole day and it resets.
     * The number shown drops to 0 as soon as a day has been missed.
     */
    val stats: Flow<Stats> = combine(ds.data, user) { p, u ->
        if (u.isEmpty()) return@combine Stats()
        var owner = p[kOwner]
        if (owner == null) {
            ds.edit { if (it[kOwner] == null) it[kOwner] = u }
            owner = ds.data.first()[kOwner]
        }
        read(p, pre(owner, u))
    }

    val reminder: Flow<ReminderPref> = ds.data.map { p ->
        ReminderPref(p[kRemOn] == 1, p[kRemH] ?: 18, p[kRemM] ?: 0)
    }

    suspend fun setReminder(on: Boolean, hour: Int, minute: Int) {
        ds.edit { p ->
            p[kRemOn] = if (on) 1 else 0
            p[kRemH] = hour
            p[kRemM] = minute
        }
    }

    /** Questions answered today (phone's local day), for the signed-in account. */
    suspend fun todayCount(): Int {
        val u = Backend.userId
        if (u.isEmpty()) return 0
        val p = ds.data.first()
        return read(p, pre(p[kOwner] ?: u, u)).todayCount
    }

    suspend fun record(correct: Boolean) {
        val u = Backend.userId
        if (u.isEmpty()) return
        ds.edit { p ->
            if (p[kOwner] == null) p[kOwner] = u
            val x = pre(p[kOwner], u)
            fun get(n: String) = p[key(x, n)]
            fun set(n: String, v: Int) { p[key(x, n)] = v }
            set("answered", (get("answered") ?: 0) + 1)
            if (correct) set("correct", (get("correct") ?: 0) + 1)
            val t = today()
            if ((get("day") ?: -1) != t) { set("day", t); set("today", 0) }
            val n = (get("today") ?: 0) + 1
            set("today", n)
            val last = get("last_qual_day") ?: -10
            if (n >= QUALIFY && last != t) {                    // today just qualified
                val s = if (last == t - 1) (get("day_streak") ?: 0) + 1 else 1
                set("day_streak", s)
                set("best_day_streak", maxOf(get("best_day_streak") ?: 0, s))
                set("last_qual_day", t)
            }
        }
    }

    companion object {
        const val QUALIFY = 10

        fun today(): Int {
            val now = System.currentTimeMillis()
            return ((now + TimeZone.getDefault().getOffset(now)) / 86_400_000L).toInt()
        }
    }
}
