package com.example.myapplication

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object Api {
    /**
     * Every AI request carries the student's course and the open sources picked for it
     * (see OpenSources.kt), so the server can ground the model in them.
     */
    private fun call(body: JSONObject): JSONObject {
        StudyContext.requestJson()?.let { body.put("course", StudyContext.courseName).put("sources", it) }
        return JSONObject(Backend.post("/functions/v1/quick-handler", body))
    }

    suspend fun generate(
        ex: Extracted, count: Int = 10, avoid: List<String> = emptyList(),
        difficulty: String = "medium", type: String = "mixed"
    ): List<Question> = withContext(Dispatchers.IO) {
        val body = JSONObject().put("mode", "generate").put("count", count)
            .put("avoid", JSONArray(avoid)).put("difficulty", difficulty).put("qtype", type)
        when (ex) {
            is Extracted.Text -> body.put("text", ex.text.take(120_000))
            is Extracted.Pdf -> body.put("pdfBase64", ex.base64)
        }
        val arr = call(body).getJSONArray("questions")
        (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                if (o.optString("type") == "mcq") {
                    val oa = o.getJSONArray("options")
                    val opts = (0 until oa.length()).map { oa.getString(it) }
                    val idx = o.getInt("answer")
                    Question("mcq", o.getString("q"), opts, idx, opts[idx], o.optString("explain"))
                } else {
                    Question("short", o.getString("q"), emptyList(), -1, o.getString("answer"), o.optString("explain"))
                }
            }.getOrNull()
        }
    }

    /** Host a live match: the server writes the questions once and stores the answer key. */
    suspend fun createMatch(ex: Extracted, title: String): MatchRef = withContext(Dispatchers.IO) {
        val body = JSONObject().put("mode", "match").put("title", title)
        when (ex) {
            is Extracted.Text -> body.put("text", ex.text.take(120_000))
            is Extracted.Pdf -> body.put("pdfBase64", ex.base64)
        }
        val j = call(body)
        MatchRef(j.getLong("id"), j.getString("code"))
    }

    /** Study notes written by AI from the uploaded material. */
    suspend fun notesJson(ex: Extracted): JSONObject = withContext(Dispatchers.IO) {
        val body = JSONObject().put("mode", "notes")
        when (ex) {
            is Extracted.Text -> body.put("text", ex.text.take(120_000))
            is Extracted.Pdf -> body.put("pdfBase64", ex.base64)
        }
        call(body).getJSONObject("notes")
    }

    suspend fun ask(context: String, question: String): String = withContext(Dispatchers.IO) {
        // The source list rides inside the context too, so the AI can point to it today.
        val brief = StudyContext.brief()
        val ctx = context.take(30_000 - brief.length) + brief
        call(JSONObject().put("mode", "ask").put("context", ctx).put("question", question))
            .getString("answer")
    }

    /** A long explanation of one question, with a diagram. */
    suspend fun explain(q: Question): Pair<String, Diagram?> = withContext(Dispatchers.IO) {
        val j = call(
            JSONObject().put("mode", "explain").put("question", q.q)
                .put("options", JSONArray(q.options)).put("answer", q.answer)
        )
        j.getString("explanation") to Diagram.fromJson(j.optJSONObject("diagram"))
    }

    /** Checks the whole chain: login -> server -> AI key -> model. */
    suspend fun ping(): String = withContext(Dispatchers.IO) {
        val j = call(JSONObject().put("mode", "ping"))
        "✓ AI is connected (${j.optString("provider")}: ${j.optString("model")})"
    }

    suspend fun mark(q: Question, studentAnswer: String): Verdict = withContext(Dispatchers.IO) {
        val body = JSONObject().put("mode", "mark")
            .put("question", q.q).put("modelAnswer", q.answer).put("studentAnswer", studentAnswer)
        val j = call(body)
        Verdict(j.optBoolean("correct"), j.optString("feedback"))
    }
}
