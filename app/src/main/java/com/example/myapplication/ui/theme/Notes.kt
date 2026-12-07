package com.example.myapplication

import org.json.JSONArray
import org.json.JSONObject

data class NotesSection(val heading: String, val points: List<String>)
data class KeyTerm(val term: String, val meaning: String)

data class StudyNotes(
    val title: String,
    val summary: String,
    val sections: List<NotesSection>,
    val keyTerms: List<KeyTerm>,
    val mnemonics: List<String>,
    val examTips: List<String>,
    val diagrams: List<Diagram> = emptyList()
) {
    /** Compact text used as context when the student asks questions. */
    fun toPlainText(): String = buildString {
        appendLine(title)
        if (summary.isNotBlank()) appendLine(summary)
        sections.forEach { s ->
            appendLine()
            appendLine(s.heading)
            s.points.forEach { appendLine("- $it") }
        }
        if (keyTerms.isNotEmpty()) {
            appendLine()
            appendLine("Key terms")
            keyTerms.forEach { appendLine("- ${it.term}: ${it.meaning}") }
        }
        mnemonics.forEach { appendLine("Mnemonic: $it") }
        examTips.forEach { appendLine("Exam tip: $it") }
    }

    companion object {
        private fun strings(a: JSONArray?): List<String> =
            (0 until (a?.length() ?: 0)).map { a!!.getString(it) }

        fun fromJson(o: JSONObject): StudyNotes {
            val sa = o.optJSONArray("sections")
            val ka = o.optJSONArray("key_terms")
            return StudyNotes(
                o.optString("title", "Study notes"),
                o.optString("summary", ""),
                (0 until (sa?.length() ?: 0)).map {
                    val s = sa!!.getJSONObject(it)
                    NotesSection(s.optString("heading"), strings(s.optJSONArray("points")))
                },
                (0 until (ka?.length() ?: 0)).map {
                    val k = ka!!.getJSONObject(it)
                    KeyTerm(k.optString("term"), k.optString("meaning"))
                },
                strings(o.optJSONArray("mnemonics")),
                strings(o.optJSONArray("exam_tips")),
                o.optJSONArray("diagrams").let { d ->
                    (0 until (d?.length() ?: 0)).mapNotNull { Diagram.fromJson(d!!.optJSONObject(it)) }
                }
            )
        }
    }
}
