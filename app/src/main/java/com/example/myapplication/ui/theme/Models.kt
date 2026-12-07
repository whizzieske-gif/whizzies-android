package com.example.myapplication

data class Question(
    val type: String,            // "mcq" or "short"
    val q: String,
    val options: List<String>,
    val answerIndex: Int,
    val answer: String,
    val explain: String
)

data class Verdict(val correct: Boolean, val feedback: String)

data class Stats(
    val streak: Int = 0, val best: Int = 0, val answered: Int = 0,
    val correct: Int = 0, val todayCount: Int = 0
) {
    val accuracy: Int? get() = if (answered == 0) null else correct * 100 / answered
}

data class QuizOpts(val count: Int = 10, val difficulty: String = "medium", val type: String = "mixed")

enum class Screen { HOME, QUIZ, DONE, NOTES, FLASH }

data class UiState(
    val screen: Screen = Screen.HOME,
    val busy: Boolean = false,
    val error: String? = null,
    val questions: List<Question> = emptyList(),
    val index: Int = 0,
    val picked: Int? = null,
    val typed: String = "",
    val verdict: Verdict? = null,
    val score: Int = 0,
    val startedAt: Long = 0L
)

sealed class Extracted {
    data class Text(val text: String) : Extracted()
    data class Pdf(val base64: String) : Extracted()
}

/** Full name to short label. */
val UNIVERSITIES = listOf(
    "University of Nairobi" to "UoN", "Kenyatta University" to "KU", "Moi University" to "Moi",
    "JKUAT" to "JKUAT", "Egerton University" to "Egerton", "Maseno University" to "Maseno",
    "Kenya Medical Training College" to "KMTC", "Other university" to "Other"
)

data class MyGroup(val course: String, val isLeader: Boolean, val members: Int, val name: String = "")
data class Member(val name: String, val done: Boolean)

data class AuthUi(
    val loading: Boolean = true,
    val loggedIn: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val needsProfile: Boolean = false,
    val group: MyGroup? = null,
    val activity: List<Member> = emptyList(),
    val tab: Int = 0
)

/** createdAt is the raw timestamp string from the backend ("" when not provided). */
data class ChatMsg(
    val id: Long, val name: String, val mine: Boolean, val body: String,
    val createdAt: String = ""
)

/** lastBody, lastAt and unread are optional inbox extras ("" / 0 when the backend doesn't send them). */
data class DmThread(
    val id: Long, val otherId: String, val name: String, val status: String, val iRequested: Boolean,
    val lastBody: String = "", val lastAt: String = "", val unread: Int = 0
)
data class DmMember(val userId: String, val name: String, val status: String?)

data class MaterialMeta(
    val id: String, val name: String, val savedAt: Long,
    val answered: Int = 0, val correct: Int = 0
)
data class ReminderPref(val on: Boolean = false, val hour: Int = 18, val minute: Int = 0)
