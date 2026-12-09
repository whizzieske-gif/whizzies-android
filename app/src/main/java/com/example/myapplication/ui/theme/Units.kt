package com.example.myapplication

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** How many units can show on the banner. */
const val MAX_UNITS = 4

/** Units offered for each course (by slug). Edit freely; students can also type their own. */
/** From the Whizzies Kenya Curriculum Course-Unit Guide (degree health courses reuse the matching diploma list; MBChB and Dental are from the KMPDC curricula). */
private val UNITS: Map<String, List<String>> = mapOf(
    "dental_surgery" to listOf(
        "Human Anatomy", "Medical Biochemistry", "Medical Physiology", "Oral Biology", "General Human Pathology", "Pharmacology and Therapeutics",
        "General Medicine", "General Surgery and Anaesthesia", "Periodontology and Periodontics", "Oral Medicine", "Oral Pathology",
        "Oral and Maxillofacial Surgery", "Oral-Maxillofacial Radiology", "Oro-Facial Pain and Anxiety Management", "Paediatric Dentistry",
        "Orthodontics", "Dental Biomaterials", "Restorative Dentistry (Conservative and Endodontics)", "Prosthodontics",
        "Dental Public Health", "Research Methods", "Dental Ethics and Medico-Legal Issues", "Basic Life Support and Emergencies"
    ),
    "mbchb" to listOf(
        "Human Anatomy", "Medical Biochemistry and Molecular Biology", "Medical Physiology", "Behavioural and Social Sciences",
        "Nutrition and Dietetics", "Communication Skills", "Introduction to Computers",
        "Immunology, Microbiology and Parasitology", "General and Systemic Pathology", "Haematology and Blood Transfusion", "Clinical Chemistry",
        "Biostatistics and Demography", "Epidemiology", "Environmental Health", "Occupational Health and Safety",
        "Leadership, Management and Governance", "Research Methodology", "Community Health",
        "Pharmacology and Therapeutics", "Child Health and Paediatrics", "Internal Medicine", "Reproductive Health", "Surgery",
        "Mental Health", "Orthopaedics and Traumatology", "Radiology and Imaging", "Ophthalmology", "Otorhinolaryngology (ENT)",
        "Anaesthesiology and Critical Care", "Dermatology and Venereology", "Medical Jurisprudence and Toxicology",
        "Oral Health", "Medical Ethics and Professional Conduct"
    ),
    "civil_engineering" to listOf(
        "Engineering mathematics and applied calculus",
        "Engineering mechanics: statics and dynamics",
        "Engineering drawing, CAD and technical communication",
        "Surveying and geomatics",
        "Engineering geology and soil mechanics",
        "Strength of materials and structural analysis",
        "Structural design: concrete, steel and timber",
        "Fluid mechanics and hydraulics",
        "Hydrology and water resources engineering",
        "Transportation and highway engineering",
        "Geotechnical and foundation engineering",
        "Environmental and public health engineering",
        "Construction materials, methods and management",
        "Project planning, contracts, professional practice and engineering ethics",
        "Laboratory work, field surveying, industrial attachment and design project"
    ),
    "electrical_engineering" to listOf(
        "Engineering mathematics, calculus, differential equations and numerical methods",
        "Physics and applied science for engineers",
        "Electrical circuit theory and network analysis",
        "Electromagnetic fields and waves",
        "Analogue and digital electronics",
        "Electrical machines and power systems",
        "Power generation, transmission, distribution and protection",
        "Control systems and instrumentation",
        "Signals and systems",
        "Communication systems and telecommunications",
        "Microprocessors, microcontrollers and embedded systems",
        "Computer programming, data structures and engineering computation",
        "Renewable energy and power electronics",
        "Electrical installation, safety, standards and engineering practice",
        "Laboratory practicals, industrial attachment and design project"
    ),
    "mechanical_engineering" to listOf(
        "Engineering mathematics, calculus and differential equations",
        "Physics, chemistry and engineering science",
        "Engineering drawing, CAD and solid modelling",
        "Statics, dynamics and engineering mechanics",
        "Strength of materials and structural mechanics",
        "Thermodynamics and heat transfer",
        "Fluid mechanics and fluid machinery",
        "Materials science and engineering",
        "Manufacturing and workshop technology",
        "Kinematics of machines and mechanical power transmission",
        "Machine design and mechanical design",
        "Instrumentation, measurement and control",
        "Refrigeration, air conditioning and building services",
        "Production, maintenance and industrial engineering",
        "Computational modelling, project management, attachment and final design project"
    ),
    "computer_science" to listOf(
        "Introduction to computer systems and computer architecture",
        "Programming fundamentals and programming laboratories",
        "Object-oriented programming",
        "Discrete mathematics, linear algebra, calculus and statistics",
        "Data structures and algorithms",
        "Database systems and data management",
        "Operating systems",
        "Computer networks and data communications",
        "Software engineering",
        "Systems analysis and design",
        "Automata theory and computation",
        "Web and services programming",
        "Artificial intelligence and machine learning",
        "Human-computer interaction",
        "Computer graphics, distributed systems and information security",
        "Research/project work and industrial attachment"
    ),
    "information_technology" to listOf(
        "Foundations of information technology and computer applications",
        "Programming, algorithms and data structures",
        "Computer hardware, architecture and operating systems",
        "Database management systems",
        "Data communications and computer networks",
        "Systems analysis, design and implementation",
        "Web technologies and application development",
        "Information systems and management information systems",
        "Cybersecurity, information assurance and digital forensics",
        "IT infrastructure, cloud and systems administration",
        "Human-computer interaction and user support",
        "Data analytics and business intelligence",
        "IT project management, governance and professional ethics",
        "Research, practical projects and industrial attachment"
    ),
    "software_engineering" to listOf(
        "Programming fundamentals and structured programming",
        "Object-oriented programming and software frameworks",
        "Discrete structures, calculus, probability and statistics",
        "Data structures and algorithm analysis",
        "Database systems and web application development",
        "Computer organisation, operating systems and networks",
        "Software engineering principles and processes",
        "Requirements engineering and software specification",
        "Systems analysis, architecture and design",
        "Software construction, testing and verification",
        "Software quality assurance and configuration management",
        "Software security, reliability and business continuity",
        "Mobile, cloud and distributed application development",
        "Software costing, estimation and project management",
        "Human-computer interaction, team development, internship and capstone project"
    ),
    "economics" to listOf(
        "Principles of microeconomics and macroeconomics",
        "Intermediate and advanced microeconomic theory",
        "Intermediate and advanced macroeconomic theory",
        "Mathematics for economists",
        "Statistics, probability and econometrics",
        "Mathematical economics and optimisation",
        "Public economics and public finance",
        "Money, banking and monetary economics",
        "International trade and international economics",
        "Development economics and the Kenyan economy",
        "Labour, agricultural, environmental and industrial economics",
        "Financial economics and economic policy",
        "Research methods, data analysis and research paper"
    ),
    "business_administration" to listOf(
        "Business communication and information systems",
        "Principles of management and organisational behaviour",
        "Financial accounting and management accounting",
        "Business mathematics, statistics and quantitative methods",
        "Microeconomics and macroeconomics",
        "Commercial/business law and business ethics",
        "Principles of marketing and marketing management",
        "Human resource management",
        "Business finance and financial management",
        "Operations and supply chain management",
        "Entrepreneurship and small-business management",
        "Strategic management and business policy",
        "Taxation, auditing and corporate governance (depending on specialisation)",
        "Research methods, industrial attachment or business project"
    ),
    "mba" to listOf(
        "Managerial economics",
        "Managerial accounting and financial reporting",
        "Business statistics and quantitative analysis",
        "Managerial finance and investment decisions",
        "Marketing management and strategy",
        "Organisational behaviour, leadership and ethics",
        "Strategic management and competitive analysis",
        "Operations and supply chain management",
        "Human resource and talent management",
        "Business research methods",
        "Entrepreneurship and new venture creation",
        "Management information systems and digital transformation",
        "Corporate governance, business law and sustainability",
        "Concentration electives such as finance, marketing, HR, project management or international business",
        "Applied research project, consultancy project or dissertation (institution-dependent)"
    ),
    "actuarial_science" to listOf(
        "Introduction to actuarial science and insurance principles",
        "Calculus, linear algebra and differential equations",
        "Probability theory and mathematical statistics",
        "Statistical inference, regression and time-series analysis",
        "Financial mathematics and interest theory",
        "Actuarial mathematics and risk modelling",
        "Life contingencies and survival models",
        "Life and general insurance mathematics",
        "Loss models, credibility theory and risk theory",
        "Pension mathematics and employee benefits",
        "Stochastic processes and simulation",
        "Economics, accounting, finance and investment",
        "Operations research and decision analysis",
        "Statistical computing, programming and data analysis",
        "Actuarial research project and industrial attachment"
    ),
    "statistics" to listOf(
        "Descriptive statistics and exploratory data analysis",
        "Probability theory and distributions",
        "Statistical inference and estimation",
        "Sampling theory and survey design",
        "Regression analysis and generalised linear models",
        "Design and analysis of experiments",
        "Time-series analysis and forecasting",
        "Multivariate statistical methods",
        "Non-parametric statistics",
        "Bayesian statistics and decision theory",
        "Stochastic processes",
        "Statistical computing and programming",
        "Operations research and optimisation",
        "Demography, official statistics or applied statistical electives",
        "Research methods, project and practical data analysis"
    ),
    "mathematics" to listOf(
        "Basic and advanced calculus",
        "Linear algebra and vector spaces",
        "Real analysis",
        "Complex analysis",
        "Ordinary and partial differential equations",
        "Abstract algebra and number theory",
        "Discrete mathematics and combinatorics",
        "Probability and mathematical statistics",
        "Numerical analysis and scientific computing",
        "Topology and geometry (where offered)",
        "Mathematical modelling and optimisation",
        "Operations research",
        "Applied mathematics and computational methods",
        "Research project and specialised electives"
    ),
    "law" to listOf(
        "Legal systems, methods and foundations of law",
        "Constitutional law and fundamental rights",
        "Criminal law and criminal procedure",
        "Law of contract and law of torts",
        "Legal research, writing and reasoning",
        "Administrative law",
        "Law of evidence",
        "Civil procedure and dispute resolution",
        "Land, property and equity",
        "Family law and law of succession",
        "Commercial law, company law and business associations",
        "Public international law and regional integration",
        "Environmental law and natural resources law",
        "Labour law, tax law and professional ethics",
        "Jurisprudence, advocacy, clinical legal education and externship",
        "Electives such as banking, intellectual property, human rights, health or international law"
    ),
    "education_arts" to listOf(
        "Foundations of education: history, philosophy and sociology",
        "Educational psychology and child/adolescent development",
        "Curriculum studies, design and development",
        "General teaching methods and subject-specific pedagogy",
        "Educational assessment, tests and measurement",
        "Educational research methods and statistics",
        "Educational technology, ICT and instructional media",
        "Educational administration, planning and leadership",
        "Guidance and counselling",
        "Inclusive and special needs education",
        "Comparative education, policy and contemporary issues",
        "Environmental education and education for sustainable development",
        "Teaching practice and school-based assessment",
        "Two teaching subjects, e.g. English, Kiswahili, history, geography, mathematics, economics or religious studies"
    ),
    "journalism" to listOf(
        "Introduction to communication, mass communication and media studies",
        "Communication theories, culture and society",
        "News writing, reporting and editorial practice",
        "Information sourcing, verification and data journalism",
        "Media law, ethics and regulation in Kenya",
        "Photography, visual communication and graphic design",
        "Radio, television, film and audio-visual production",
        "Digital journalism, online publishing and social media",
        "Print and multimedia production",
        "Public relations, advertising and strategic communication",
        "Development, health and risk communication",
        "Communication research methods and statistics",
        "Media management, entrepreneurship and project management",
        "Specialisation electives: print/broadcast/digital media, public relations or development communication",
        "Industrial attachment and final project"
    ),
    "sociology_politics" to listOf(
        "Sociological theory and foundations of sociology",
        "Social institutions, culture and socialisation",
        "Social stratification, inequality, gender and social change",
        "Research methods, social statistics and data analysis",
        "Anthropology and comparative sociology",
        "Population studies, demography and migration",
        "Community development, social policy and social problems",
        "Political theory and ideologies",
        "Comparative politics and political systems",
        "Kenyan government, constitution and public administration",
        "International relations, diplomacy and foreign policy",
        "Public policy, governance, democracy and elections",
        "Human rights, conflict, peace and security studies",
        "Political economy and African politics",
        "Fieldwork, internship and research project"
    ),
    "clinical_medicine" to listOf(
        "Human anatomy and physiology",
        "Medical biochemistry and basic biomedical sciences",
        "Pathology and medical microbiology",
        "Pharmacology and therapeutics",
        "Clinical medicine and physical examination",
        "Internal medicine: cardiovascular, respiratory, gastrointestinal, renal, endocrine and other systems",
        "Surgery and peri-operative care",
        "Paediatrics and child health",
        "Obstetrics and gynaecology",
        "Reproductive health and family planning",
        "Community health, epidemiology and public health",
        "Emergency medicine and first aid",
        "Clinical skills, patient assessment and clinical decision-making",
        "Medical ethics, law, communication and professional practice",
        "Clinical rotations, field placement and practical assessment"
    ),
    "nursing" to listOf(
        "Anatomy and physiology",
        "Fundamentals of nursing and nursing skills",
        "Medical-surgical nursing",
        "Pharmacology and medication administration",
        "Microbiology, infection prevention and control",
        "Nutrition and dietetics",
        "Community health nursing and primary healthcare",
        "Maternal, newborn and reproductive health nursing",
        "Child health and paediatric nursing",
        "Mental health and psychiatric nursing",
        "Gerontological nursing and palliative care",
        "Emergency and critical care nursing",
        "Nursing research, evidence-based practice and informatics",
        "Leadership, management, ethics and professional practice",
        "Clinical placements, simulation and nursing care plans"
    ),
    "medical_laboratory" to listOf(
        "Human anatomy and physiology",
        "Medical terminology, chemistry and biochemistry",
        "Laboratory instrumentation and laboratory management",
        "Laboratory safety, sterilisation and disinfection",
        "Medical microbiology and bacteriology",
        "Clinical chemistry",
        "Haematology and blood transfusion science",
        "Histopathology and cytopathology",
        "Medical parasitology and entomology",
        "Virology and immunology",
        "Medical mycology and other diagnostic microbiology areas",
        "Mathematics, statistics and laboratory data interpretation",
        "Quality assurance, quality control and standard operating procedures",
        "Research methods, project work and professional ethics",
        "Laboratory practicals and supervised clinical placement"
    ),
    "pharmacy" to listOf(
        "Human anatomy and physiology",
        "Biochemistry and medical microbiology",
        "Pharmaceutical and physical chemistry",
        "Organic and inorganic pharmaceutical chemistry",
        "Pharmaceutics and dosage-form design",
        "Pharmaceutical analysis and quality control",
        "Pharmacology and therapeutics",
        "Pharmacognosy and natural products",
        "Medicinal chemistry",
        "Clinical pharmacy and pharmaceutical care",
        "Dispensing practice and patient counselling",
        "Pharmacy law, ethics and professional practice in Kenya",
        "Pharmaceutical supply chain, procurement and commodity management",
        "Pharmacovigilance, rational medicine use and medication safety",
        "Health systems, research and supervised professional practice"
    ),
    "nursing_bscn" to listOf(
        "Anatomy and physiology",
        "Fundamentals of nursing and nursing skills",
        "Medical-surgical nursing",
        "Pharmacology and medication administration",
        "Microbiology, infection prevention and control",
        "Nutrition and dietetics",
        "Community health nursing and primary healthcare",
        "Maternal, newborn and reproductive health nursing",
        "Child health and paediatric nursing",
        "Mental health and psychiatric nursing",
        "Gerontological nursing and palliative care",
        "Emergency and critical care nursing",
        "Nursing research, evidence-based practice and informatics",
        "Leadership, management, ethics and professional practice",
        "Clinical placements, simulation and nursing care plans"
    ),
    "pharmacy_bpharm" to listOf(
        "Human anatomy and physiology",
        "Biochemistry and medical microbiology",
        "Pharmaceutical and physical chemistry",
        "Organic and inorganic pharmaceutical chemistry",
        "Pharmaceutics and dosage-form design",
        "Pharmaceutical analysis and quality control",
        "Pharmacology and therapeutics",
        "Pharmacognosy and natural products",
        "Medicinal chemistry",
        "Clinical pharmacy and pharmaceutical care",
        "Dispensing practice and patient counselling",
        "Pharmacy law, ethics and professional practice in Kenya",
        "Pharmaceutical supply chain, procurement and commodity management",
        "Pharmacovigilance, rational medicine use and medication safety",
        "Health systems, research and supervised professional practice"
    ),
    "medical_laboratory_bsc" to listOf(
        "Human anatomy and physiology",
        "Medical terminology, chemistry and biochemistry",
        "Laboratory instrumentation and laboratory management",
        "Laboratory safety, sterilisation and disinfection",
        "Medical microbiology and bacteriology",
        "Clinical chemistry",
        "Haematology and blood transfusion science",
        "Histopathology and cytopathology",
        "Medical parasitology and entomology",
        "Virology and immunology",
        "Medical mycology and other diagnostic microbiology areas",
        "Mathematics, statistics and laboratory data interpretation",
        "Quality assurance, quality control and standard operating procedures",
        "Research methods, project work and professional ethics",
        "Laboratory practicals and supervised clinical placement"
    )
)

/** Units to offer for a course. [year] is kept for later; the KMPDC curricula do not fix units to years. */
fun unitsFor(slug: String, year: Int?): List<String> =
    UNITS[slug].orEmpty()
        .map { shortUnit(it) }.distinct()

/** The full unit titles for a course, as written in the curriculum guide (used to match open sources). */
fun fullUnitsFor(slug: String): List<String> = UNITS[slug].orEmpty()

/** "Strength of materials and structural analysis" becomes "Strength of materials" so it fits on the banner. */
fun shortUnit(s: String): String {
    var t = s
    for (cut in listOf(" and ", ", ", ": ", " (", " / ", "/")) t = t.substringBefore(cut)
    t = t.trim()
    return if (t.length > 24) t.take(22).trimEnd() + "…" else t
}

/** "Year 3" becomes 3. */
fun yearOf(label: String): Int? = label.filter { it.isDigit() }.toIntOrNull()

/** The units a student picked for a group; stored on this phone, per account and group. */
object UnitPrefs {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("wz_units", Context.MODE_PRIVATE)
    private fun key(group: String) = Backend.userId + "|" + group

    fun save(ctx: Context, group: String, units: List<String>) {
        prefs(ctx).edit().putString(key(group), units.joinToString("\n")).apply()
    }

    fun get(ctx: Context, group: String): List<String> =
        prefs(ctx).getString(key(group), null)?.split("\n")?.filter { it.isNotBlank() }.orEmpty()
}

/** Tap units to show them on the banner (up to [MAX_UNITS]); type your own below. */
@Composable
fun UnitsPicker(options: List<String>, selected: List<String>, accent: Color, onChange: (List<String>) -> Unit) {
    var custom by remember { mutableStateOf("") }
    val all = (options + selected).distinct()

    fun toggle(u: String) {
        if (u in selected) onChange(selected - u)
        else if (selected.size < MAX_UNITS) onChange(selected + u)
    }

    Text("${selected.size} of $MAX_UNITS chosen", style = MaterialTheme.typography.labelMedium)
    Spacer(Modifier.height(6.dp))
    all.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.spacedBy(8.dp)) {
            row.forEach { u ->
                val on = u in selected
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(if (on) accent else accent.copy(alpha = 0.10f))
                        .clickable { toggle(u) }.padding(horizontal = 10.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(u, color = if (on) Color.White else Color(0xFF173447), fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            custom, { custom = it.take(24) }, label = { Text("Add your own unit") }, singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        TextButton(
            onClick = { val u = custom.trim(); if (u.isNotEmpty()) { custom = ""; toggle(u) } },
            enabled = custom.isNotBlank() && selected.size < MAX_UNITS
        ) { Text("Add") }
    }
}

/** Edit units after joining. */
@Composable
fun EditUnitsDialog(slug: String, year: Int?, accent: Color, current: List<String>, onSave: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var picked by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your units") },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                Text("These show on your group banner.", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
                UnitsPicker(unitsFor(slug, year), picked, accent) { picked = it }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(picked) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
