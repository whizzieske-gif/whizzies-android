package com.example.myapplication

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Saves uploaded notes on the phone so daily quizzes can be made from them later. Blocking: use on IO. */
object Materials {
    private const val MAX_FILES = 20
    private const val MAX_ASKED = 40
    private const val MAX_BANK = 200

    private fun dir(ctx: Context) = File(ctx.filesDir, "materials").apply { mkdirs() }

    fun save(ctx: Context, name: String, ex: Extracted): String {
        val id = System.currentTimeMillis().toString()
        val (type, data) = when (ex) {
            is Extracted.Text -> "text" to ex.text
            is Extracted.Pdf -> "pdf" to ex.base64
        }
        val meta = JSONObject().put("name", name).put("savedAt", id.toLong())
            .put("type", type).put("asked", JSONArray()).put("owner", Backend.userId)
        File(dir(ctx), "$id.dat").writeText(data)
        File(dir(ctx), "$id.meta").writeText(meta.toString())
        list(ctx).drop(MAX_FILES).forEach { delete(ctx, it.id) }   // keep the newest 20
        return id
    }

    /**
     * Only the signed-in account's notes. Notes saved before accounts were tracked have no owner:
     * the first account to open the app after the update takes them.
     */
    @Synchronized
    fun list(ctx: Context): List<MaterialMeta> {
        val me = Backend.userId
        if (me.isBlank()) return emptyList()
        return dir(ctx).listFiles { f -> f.extension == "meta" }.orEmpty().mapNotNull { f ->
            runCatching {
                val o = JSONObject(f.readText())
                val owner = o.optString("owner")
                if (owner.isBlank()) {
                    o.put("owner", me)
                    f.writeText(o.toString())
                } else if (owner != me) {
                    return@runCatching null
                }
                MaterialMeta(
                    f.nameWithoutExtension, o.getString("name"), o.getLong("savedAt"),
                    o.optInt("answered", 0), o.optInt("correct", 0)
                )
            }.getOrNull()
        }.sortedByDescending { it.savedAt }
    }

    /** The notes plus the questions already asked from them. */
    fun load(ctx: Context, id: String): Pair<Extracted, List<String>> {
        val meta = JSONObject(File(dir(ctx), "$id.meta").readText())
        val data = File(dir(ctx), "$id.dat").readText()
        val ex = if (meta.getString("type") == "pdf") {
            Extracted.Text(DocReader.pdfText(ctx, Base64.decode(data, Base64.NO_WRAP)))
        } else {
            Extracted.Text(data)
        }
        val a = meta.optJSONArray("asked")
        val asked = (0 until (a?.length() ?: 0)).map { a!!.getString(it) }
        return ex to asked
    }

    @Synchronized
    fun recordAsked(ctx: Context, id: String, questions: List<String>) {
        val f = File(dir(ctx), "$id.meta")
        val meta = JSONObject(f.readText())
        val a = meta.optJSONArray("asked")
        val old = (0 until (a?.length() ?: 0)).map { a!!.getString(it) }
        meta.put("asked", JSONArray((old + questions).takeLast(MAX_ASKED)))
        f.writeText(meta.toString())
    }

    /** Per-note accuracy, used for progress and the weakness detector. */
    @Synchronized
    fun recordResult(ctx: Context, id: String, correct: Boolean) {
        val f = File(dir(ctx), "$id.meta")
        if (!f.exists()) return
        val meta = JSONObject(f.readText())
        meta.put("answered", meta.optInt("answered", 0) + 1)
        if (correct) meta.put("correct", meta.optInt("correct", 0) + 1)
        f.writeText(meta.toString())
    }

    /** Question bank: generated questions kept on the phone so practice costs no AI calls. */
    @Synchronized
    fun addToBank(ctx: Context, id: String, questions: List<Question>) {
        val all = (loadBank(ctx, id) + questions).associateBy { it.q }.values.toList().takeLast(MAX_BANK)
        val a = JSONArray()
        all.forEach {
            a.put(
                JSONObject().put("type", it.type).put("q", it.q).put("options", JSONArray(it.options))
                    .put("answerIndex", it.answerIndex).put("answer", it.answer).put("explain", it.explain)
            )
        }
        File(dir(ctx), "$id.bank").writeText(a.toString())
    }

    fun loadBank(ctx: Context, id: String): List<Question> {
        val f = File(dir(ctx), "$id.bank")
        if (!f.exists()) return emptyList()
        return runCatching {
            val a = JSONArray(f.readText())
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                val opts = o.getJSONArray("options")
                Question(
                    o.getString("type"), o.getString("q"), (0 until opts.length()).map { i -> opts.getString(i) },
                    o.getInt("answerIndex"), o.getString("answer"), o.optString("explain")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun clearNotes(ctx: Context, id: String) {
        File(dir(ctx), "$id.notes").delete()
    }

    fun saveNotes(ctx: Context, id: String, json: String) {
        File(dir(ctx), "$id.notes").writeText(json)
    }

    fun loadNotes(ctx: Context, id: String): String? =
        File(dir(ctx), "$id.notes").takeIf { it.exists() }?.readText()

    fun delete(ctx: Context, id: String) {
        File(dir(ctx), "$id.notes").delete()
        File(dir(ctx), "$id.bank").delete()
        File(dir(ctx), "$id.meta").delete()
        File(dir(ctx), "$id.dat").delete()
    }
}
