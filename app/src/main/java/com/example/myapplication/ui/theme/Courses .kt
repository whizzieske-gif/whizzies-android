package com.example.myapplication

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** One course and its colours, from the Whizzies Course Colour Theme Guide. */
data class CourseTheme(
    val name: String, val category: String, val slug: String,
    val primary: Color, val accent: Color, val light: Color,
    val tagline: String, val chips: List<String>, val motif: String
)

private fun c(hex: Long) = Color(0xFF000000 or hex)

val DefaultCourse = CourseTheme(
    "", "", "default", WzPrimary, WzGold, WzBg,
    "Learn smarter. Together.", listOf("Notes", "Quizzes", "Groups"), "🎓"
)

val COURSE_THEMES = listOf(
    // Health Sciences (MBChB, other degrees and KMTC diplomas)
    CourseTheme("MBChB (Medicine)", "Health Sciences", "mbchb", c(0x123F9C), c(0xFFD23F), c(0xE7F0F8),
        "Learn. Practice. Excel together.", listOf("Anatomy", "Physiology", "Pathology", "Pharmacology"), "🫀"),
    CourseTheme("Dental Surgery (BDS)", "Health Sciences", "dental_surgery", c(0x1F6F8B), c(0xE0B64F), c(0xE6F2F6),
        "Healthy smiles start here.", listOf("Oral Anatomy", "Periodontics", "Orthodontics", "Oral Surgery"), "🦷"),
    CourseTheme("Nursing (BScN)", "Health Sciences", "nursing_bscn", c(0x278B83), c(0xF0C5A5), c(0xE8F4F1),
        "Compassion in action.", listOf("Patient Care", "Community Health", "Midwifery", "Public Health"), "💉"),
    CourseTheme("Pharmacy (BPharm)", "Health Sciences", "pharmacy_bpharm", c(0x65458B), c(0xD5B4DB), c(0xF1EAF5),
        "Medicines made safe.", listOf("Pharmacology", "Clinical Pharmacy", "Drug Safety", "Therapeutics"), "💊"),
    CourseTheme("Medical Laboratory Sciences (BSc)", "Health Sciences", "medical_laboratory_bsc", c(0x315C8B), c(0x77B7C5), c(0xE7F1F5),
        "Precision behind every diagnosis.", listOf("Microbiology", "Hematology", "Biochemistry", "Blood Bank"), "🔬"),
    CourseTheme("Clinical Medicine and Surgery (Diploma)", "Health Sciences", "clinical_medicine", c(0x176B58), c(0xE0B64F), c(0xE7F2EC),
        "Care with competence.", listOf("Clinical Skills", "Pathology", "Surgery"), "🩺"),
    CourseTheme("Nursing (Diploma)", "Health Sciences", "nursing", c(0x278B83), c(0xF0C5A5), c(0xE8F4F1),
        "Compassion in action.", listOf("Patient Care", "Midwifery", "Ethics"), "💉"),
    CourseTheme("Medical Laboratory Sciences (Diploma)", "Health Sciences", "medical_laboratory", c(0x315C8B), c(0x77B7C5), c(0xE7F1F5),
        "Precision behind every diagnosis.", listOf("Haematology", "Microbiology", "Chemistry"), "🔬"),
    CourseTheme("Pharmacy (Diploma)", "Health Sciences", "pharmacy", c(0x65458B), c(0xD5B4DB), c(0xF1EAF5),
        "Medicines made safe.", listOf("Pharmacology", "Dispensing", "Pharmaceutics"), "💊"),
    // Engineering
    CourseTheme("Civil Engineering (BSc)", "Engineering", "civil_engineering", c(0x245B4A), c(0xD6A84B), c(0xE9F0E9),
        "Build the world around us.", listOf("Structures", "Surveying", "Concrete"), "🏗️"),
    CourseTheme("Electrical and Electronic Engineering (BSc)", "Engineering", "electrical_engineering", c(0x174C78), c(0xE0B84F), c(0xE7F0F8),
        "Power. Signals. Innovation.", listOf("Circuits", "Power", "Signals"), "⚡"),
    CourseTheme("Mechanical Engineering (BSc)", "Engineering", "mechanical_engineering", c(0x984D2D), c(0xD6A84B), c(0xF4E9DF),
        "Design. Move. Make.", listOf("Thermodynamics", "Fluids", "CAD"), "⚙️"),
    // Computing
    CourseTheme("Computer Science (BSc)", "Computing", "computer_science", c(0x173C68), c(0x25A7A0), c(0xE5F1F2),
        "Code. Learn. Build together.", listOf("Python", "DSA", "Web Dev"), "💻"),
    CourseTheme("Information Technology (BSc)", "Computing", "information_technology", c(0x286B56), c(0x83B9A0), c(0xE8F2EC),
        "Connect. Secure. Deliver.", listOf("Networks", "Cloud", "Security"), "🌐"),
    CourseTheme("Software Engineering (BSc)", "Computing", "software_engineering", c(0x4B318A), c(0xE0B44D), c(0xEEEAF8),
        "Design. Ship. Improve.", listOf("Git", "Testing", "APIs"), "👨‍💻"),
    // Business and Economics
    CourseTheme("Economics (BA/BSc)", "Business and Economics", "economics", c(0x27665C), c(0xC7A65A), c(0xEAF1EB),
        "Understand markets. Shape growth.", listOf("Macro", "Micro", "Econometrics"), "📈"),
    CourseTheme("Business Administration (BCom)", "Business and Economics", "business_administration", c(0x173E35), c(0xD6AD54), c(0xF1EBDD),
        "Lead with vision.", listOf("Marketing", "Finance", "Strategy"), "💼"),
    CourseTheme("Master of Business Administration (MBA)", "Business and Economics", "mba", c(0x202C46), c(0xC6A45C), c(0xEAE9E2),
        "Lead. Decide. Transform.", listOf("Strategy", "Leadership", "Finance"), "🎯"),
    CourseTheme("Actuarial Science (BSc)", "Business and Economics", "actuarial_science", c(0x176B72), c(0xD6B34E), c(0xE7F1EF),
        "Measure risk. Shape the future.", listOf("Probability", "Annuities", "Risk"), "🧮"),
    // Sciences and Statistics
    CourseTheme("Statistics (BSc)", "Sciences and Statistics", "statistics", c(0x315C8B), c(0x8CB8D9), c(0xE8F0F7),
        "Find the signal in the data.", listOf("Inference", "R", "Regression"), "📊"),
    CourseTheme("Mathematics (BSc)", "Sciences and Statistics", "mathematics", c(0x59428B), c(0xD5B8E7), c(0xF0EAF6),
        "Think in proofs.", listOf("Calculus", "Algebra", "Analysis"), "📐"),
    // Arts, Law and Education
    CourseTheme("Law (LLB)", "Arts, Law and Education", "law", c(0x762E38), c(0xD0A65A), c(0xF3E9E5),
        "Justice through knowledge.", listOf("Torts", "Contracts", "Constitution"), "⚖️"),
    CourseTheme("Education, Arts (BEd)", "Arts, Law and Education", "education_arts", c(0x36745C), c(0xE5B95E), c(0xEAF2E9),
        "Teach. Inspire. Grow.", listOf("Pedagogy", "Curriculum", "Psychology"), "📚"),
    CourseTheme("Journalism and Mass Communication (BA)", "Arts, Law and Education", "journalism", c(0xB45B36), c(0xE6B75B), c(0xF7EDE4),
        "Tell stories that matter.", listOf("Reporting", "Media Law", "Broadcast"), "🎙️"),
    CourseTheme("Sociology / Political Science (BA)", "Arts, Law and Education", "sociology_politics", c(0x405B75), c(0xA7B6C6), c(0xEAF0F3),
        "Understand society.", listOf("Theory", "Policy", "Research"), "🏛️")
)

val COURSES: List<String> = COURSE_THEMES.map { it.name }
val COURSE_GROUPS: List<Pair<String, List<CourseTheme>>> = COURSE_THEMES.groupBy { it.category }.toList()

val LocalCourse = staticCompositionLocalOf { DefaultCourse }

/** A group is stored as "UoN · Computer Science (BSc) · Year 3". */
fun themeFor(group: String?): CourseTheme {
    val parts = group.orEmpty().split(" · ")
    return COURSE_THEMES.firstOrNull { t -> parts.any { it == t.name } } ?: DefaultCourse
}

/** "Computer Science (BSc)" becomes "BSc. Computer Science". */
fun prettyCourse(name: String): String {
    if (name.startsWith("MBChB")) return "MBChB"
    if (name.endsWith("(BDS)") || name.endsWith("(BScN)") || name.endsWith("(BPharm)")) return name
    val m = Regex("^(.*) \\((.*)\\)$").find(name) ?: return name
    val (base, deg) = m.destructured
    return if (deg == "Diploma") "Diploma in $base" else "$deg. $base"
}

fun baseCourse(name: String): String = name.substringBefore(" (")

/** "UoN · Computer Science (BSc) · Year 3" becomes "UoN • BSc. Computer Science • Year 3". */
fun prettyGroup(group: String): String {
    val p = group.split(" · ")
    return if (p.size >= 3) "${p[0]} • ${prettyCourse(p[1])} • ${p[2]}" else group.replace(" · ", " • ")
}
