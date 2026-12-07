package com.example.myapplication

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class QuizVm(private val app: Application) : AndroidViewModel(app) {
    val store = Store(app)
    var ui by mutableStateOf(UiState())
        private set
    var library by mutableStateOf<List<MaterialMeta>>(emptyList())
        private set
    var selectedId by mutableStateOf<String?>(null)
        private set
    var notice by mutableStateOf<String?>(null)
        private set
    var notes by mutableStateOf<StudyNotes?>(null)
        private set
    var notesId by mutableStateOf<String?>(null)
        private set
    var qa by mutableStateOf<List<Pair<String, String>>>(emptyList())
        private set
    var asking by mutableStateOf(false)
        private set
    var aiStatus by mutableStateOf<String?>(null)
        private set

    private var quizMaterialId: String? = null

    init {
        refreshLibrary()
        // Reload the library whenever a different account signs in
        viewModelScope.launch {
            var last = Backend.userId
            while (true) {
                kotlinx.coroutines.delay(1000)
                val now = Backend.userId
                if (now != last) { last = now; refreshLibrary() }
            }
        }
    }

    private fun refreshLibrary() {
        viewModelScope.launch {
            val l = withContext(Dispatchers.IO) { Materials.list(app) }
            library = l
            if (selectedId == null || l.none { it.id == selectedId }) selectedId = l.firstOrNull()?.id
        }
    }

    private fun fail(e: Exception) {
        ui = ui.copy(busy = false, error = e.message ?: "Something went wrong")
    }

    fun select(id: String) { selectedId = id }

    /** Upload: saved on the phone; the student then chooses what to do with it. */
    fun onFile(uri: Uri) {
        ui = ui.copy(busy = true, error = null)
        notice = null
        viewModelScope.launch {
            try {
                val (id, name) = withContext(Dispatchers.IO) {
                    val ex = DocReader.read(app, uri)
                    val name = DocReader.displayName(app, uri)
                    Materials.save(app, name, ex) to name
                }
                selectedId = id
                notice = "Saved \"$name\". Now choose an action below."
                ui = ui.copy(busy = false)
                refreshLibrary()
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    private suspend fun generateFor(id: String, ex: Extracted, avoid: List<String>, opts: QuizOpts) {
        val qs = Api.generate(ex, opts.count, avoid, opts.difficulty, opts.type)
        if (qs.isEmpty()) error("Couldn't make questions from this file")
        withContext(Dispatchers.IO) {
            Materials.recordAsked(app, id, qs.map { it.q })
            Materials.addToBank(app, id, qs)
        }
        quizMaterialId = id
        ui = UiState(screen = Screen.QUIZ, questions = qs, startedAt = System.currentTimeMillis())
    }

    /** A fresh round from saved notes (avoids questions already asked). */
    fun startQuiz(id: String, opts: QuizOpts = QuizOpts()) {
        ui = ui.copy(busy = true, error = null)
        notice = null
        viewModelScope.launch {
            try {
                val (ex, asked) = withContext(Dispatchers.IO) { Materials.load(app, id) }
                generateFor(id, ex, asked, opts)
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    /** A random round from saved questions: no new AI questions are generated. */
    fun practiseSaved(id: String) {
        ui = ui.copy(busy = true, error = null)
        notice = null
        viewModelScope.launch {
            try {
                val qs = withContext(Dispatchers.IO) { Materials.loadBank(app, id) }.shuffled().take(10)
                if (qs.isEmpty()) error("No saved questions yet. Tap Generate Questions first.")
                quizMaterialId = id
                ui = UiState(screen = Screen.QUIZ, questions = qs, startedAt = System.currentTimeMillis())
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    fun openMaterial(id: String) = startQuiz(id)

    /** Daily challenge: the weakest note first (under 80%), otherwise rotate through your notes. */
    fun dailyPick(): MaterialMeta? {
        val l = library
        if (l.isEmpty()) return null
        val weak = l.filter { it.answered >= 5 }
            .minByOrNull { it.correct.toFloat() / it.answered }
            ?.takeIf { it.correct * 100 / it.answered < 80 }
        val day = (System.currentTimeMillis() / 86_400_000L).toInt()
        return weak ?: l[day % l.size]
    }

    fun dailyQuiz() {
        val pick = dailyPick()
        if (pick == null) { ui = ui.copy(error = "Upload notes first"); return }
        startQuiz(pick.id)
    }

    fun deleteMaterial(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { Materials.delete(app, id) }
            refreshLibrary()
        }
    }

    // ---------- notes, flashcards, ask ----------
    private suspend fun ensureNotes(id: String, force: Boolean): StudyNotes {
        if (force) withContext(Dispatchers.IO) { Materials.clearNotes(app, id) }
        val saved = withContext(Dispatchers.IO) { Materials.loadNotes(app, id) }
        if (saved != null) return StudyNotes.fromJson(JSONObject(saved))
        val (ex, _) = withContext(Dispatchers.IO) { Materials.load(app, id) }
        val j = Api.notesJson(ex)
        withContext(Dispatchers.IO) { Materials.saveNotes(app, id, j.toString()) }
        return StudyNotes.fromJson(j)
    }

    fun openNotes(id: String, force: Boolean = false) {
        ui = ui.copy(busy = true, error = null)
        notice = null
        viewModelScope.launch {
            try {
                val n = ensureNotes(id, force)
                notes = n; notesId = id; qa = emptyList()
                ui = UiState(screen = Screen.NOTES)
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    fun openFlashcards(id: String) {
        ui = ui.copy(busy = true, error = null)
        notice = null
        viewModelScope.launch {
            try {
                val n = ensureNotes(id, false)
                if (n.keyTerms.isEmpty()) error("No key terms found. Try Summarise Notes first.")
                notes = n; notesId = id
                ui = UiState(screen = Screen.FLASH)
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    fun closeNotes() { ui = UiState() }

    fun ask(question: String) {
        val n = notes ?: return
        if (asking || question.isBlank()) return
        asking = true
        viewModelScope.launch {
            try {
                val a = Api.ask(n.toPlainText(), question.trim())
                qa = qa + (question.trim() to a)
            } catch (e: Exception) {
                qa = qa + (question.trim() to "Couldn't answer: ${e.message}")
            } finally {
                asking = false
            }
        }
    }

    fun testAi() {
        aiStatus = "Testing..."
        viewModelScope.launch {
            aiStatus = try {
                Api.ping()
            } catch (e: Exception) {
                "Problem: ${e.message}"
            }
        }
    }

    fun setReminder(on: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            store.setReminder(on, hour, minute)
            if (on) Reminders.schedule(app, hour, minute) else Reminders.cancel(app)
        }
    }

    // ---------- answering ----------
    private fun recordAnswer(ok: Boolean) {
        viewModelScope.launch {
            store.record(ok)
            quizMaterialId?.let { withContext(Dispatchers.IO) { Materials.recordResult(app, it, ok) } }
            refreshLibrary()
        }
        logRemote(ok)
    }

    fun answerMcq(i: Int) {
        if (ui.verdict != null) return
        val q = ui.questions[ui.index]
        val ok = i == q.answerIndex
        ui = ui.copy(picked = i, verdict = Verdict(ok, q.explain), score = ui.score + if (ok) 1 else 0)
        recordAnswer(ok)
    }

    fun typed(t: String) { ui = ui.copy(typed = t) }

    fun submitShort() {
        if (ui.busy || ui.verdict != null) return
        val q = ui.questions[ui.index]
        ui = ui.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val v = Api.mark(q, ui.typed)
                ui = ui.copy(
                    busy = false,
                    verdict = v.copy(feedback = v.feedback + "\n\nModel answer: " + q.answer),
                    score = ui.score + if (v.correct) 1 else 0
                )
                recordAnswer(v.correct)
            } catch (e: Exception) {
                ui = ui.copy(busy = false, error = "Couldn't mark. Check connection and retry.")
            }
        }
    }

    fun next() {
        ui = if (ui.index + 1 >= ui.questions.size) ui.copy(screen = Screen.DONE)
        else ui.copy(index = ui.index + 1, picked = null, typed = "", verdict = null, error = null)
    }

    fun skip() { if (ui.verdict == null && !ui.busy) next() }

    private fun logRemote(ok: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            Backend.rpc("log_progress", JSONObject().put("p_answered", 1).put("p_correct", if (ok) 1 else 0))
        }
    }

    fun reset() { ui = UiState() }
}
