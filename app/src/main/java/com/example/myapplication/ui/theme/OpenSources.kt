package com.example.myapplication

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Open educational sources the AI and the Study Centre draw on, and the courses and books
 * hand-picked from them for the units in Units.kt.
 *
 * To add a site: add an [OpenSource] below and list it in [OpenSources.ALL].
 * To change what a unit gets: edit TOPICS. A unit gets the picks of every topic whose
 * keyword starts a word in the unit's title (first match first, up to [OpenSources.MAX_PICKS]).
 * Units with no pick fall back to a search of the main sources.
 */
data class OpenSource(
    val id: String, val name: String, val home: String, val domain: String,
    val licence: String, val bestFor: String, private val search: String? = null
) {
    /** A link that searches this site for [query]; null when the site has no search link. */
    fun searchUrl(query: String): String? = search?.let { it + URLEncoder.encode(query, "UTF-8") }
}

/** One course, textbook or reference. [search] marks a search link rather than a hand-picked item. */
data class OpenResource(val title: String, val url: String, val source: OpenSource, val search: Boolean = false)

object OpenSources {
    const val MAX_PICKS = 4

    val NPTEL = OpenSource(
        "nptel", "NPTEL", "https://nptel.ac.in/", "nptel.ac.in", "CC BY-SA",
        "Full video courses from the IITs and IISc: engineering, computing, maths, management",
        "https://nptel.ac.in/courses?q="
    )
    val OCW = OpenSource(
        "ocw", "MIT OpenCourseWare", "https://ocw.mit.edu/", "ocw.mit.edu", "CC BY-NC-SA",
        "Lecture notes, problem sets and exams from MIT courses",
        "https://ocw.mit.edu/search/?q="
    )
    val OPENSTAX = OpenSource(
        "openstax", "OpenStax", "https://openstax.org/", "openstax.org", "CC BY",
        "Peer-reviewed textbooks: sciences, nursing, business, social sciences"
    )
    val LIBRETEXTS = OpenSource(
        "libretexts", "LibreTexts", "https://libretexts.org/", "libretexts.org", "CC, varies by book",
        "Open textbook shelves for every subject"
    )
    val YALE = OpenSource(
        "yale", "Open Yale Courses", "https://oyc.yale.edu/", "oyc.yale.edu", "CC BY-NC-SA",
        "Recorded Yale lecture courses: economics, politics, sociology"
    )
    val NCBI = OpenSource(
        "ncbi", "NCBI Bookshelf", "https://www.ncbi.nlm.nih.gov/books/", "ncbi.nlm.nih.gov", "Free to read",
        "Medical textbooks and StatPearls clinical reviews",
        "https://www.ncbi.nlm.nih.gov/books/?term="
    )
    val OPENRN = OpenSource(
        "openrn", "Open RN", "https://wtcs.pressbooks.pub/", "wtcs.pressbooks.pub", "CC BY",
        "Open nursing textbooks"
    )
    val WHO = OpenSource(
        "who", "WHO", "https://www.who.int/publications", "who.int", "CC BY-NC-SA IGO",
        "Clinical and laboratory guidelines used in Kenyan practice"
    )
    val CDC = OpenSource(
        "cdc", "CDC", "https://www.cdc.gov/dpdx/", "cdc.gov", "Public domain",
        "Parasite life cycles and laboratory identification"
    )
    val KENYALAW = OpenSource(
        "kenyalaw", "Kenya Law", "https://new.kenyalaw.org/", "kenyalaw.org", "Free public legal information",
        "The Constitution, Acts of Parliament and case law of Kenya"
    )

    /** Every source, in the order they are shown and offered to the AI. */
    val ALL = listOf(NPTEL, OCW, OPENSTAX, LIBRETEXTS, YALE, NCBI, OPENRN, WHO, CDC, KENYALAW)

    private class Topic(val keys: List<String>, val picks: List<OpenResource>)

    private fun topic(keys: String, vararg picks: OpenResource) = Topic(keys.split("|"), picks.toList())
    private fun r(source: OpenSource, title: String, url: String) = OpenResource(title, url, source)

    // Hand-picked on 8 Dec 2026. MIT OCW, OpenStax, Open Yale, WHO and Open RN links were each opened and
    // checked. NPTEL links search the NPTEL catalogue for the exact course title (courses are re-run under new ids).
    private val TOPICS: List<Topic> = listOf(
        // ---- Mathematics and statistics ----
        topic(
            "calculus",
            r(OCW, "Single Variable Calculus", "https://ocw.mit.edu/courses/18-01sc-single-variable-calculus-fall-2010/"),
            r(OCW, "Multivariable Calculus", "https://ocw.mit.edu/courses/18-02sc-multivariable-calculus-fall-2010/"),
            r(OPENSTAX, "Calculus Volume 1", "https://openstax.org/details/books/calculus-volume-1")
        ),
        topic(
            "engineering mathematics|applied mathematics|mathematics for economists|mathematical economics|business mathematics",
            r(NPTEL, "Engineering Mathematics - I (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Engineering+Mathematics+-+I"),
            r(NPTEL, "Advanced Engineering Mathematics (IIT Roorkee)", "https://nptel.ac.in/courses?q=Advanced+Engineering+Mathematics"),
            r(OCW, "Computational Science and Engineering I", "https://ocw.mit.edu/courses/18-085-computational-science-and-engineering-i-fall-2008/")
        ),
        topic(
            "linear algebra|vector spaces",
            r(OCW, "Linear Algebra", "https://ocw.mit.edu/courses/18-06sc-linear-algebra-fall-2011/"),
            r(NPTEL, "Linear Algebra (IISc Bangalore)", "https://nptel.ac.in/courses?q=Linear+Algebra")
        ),
        topic(
            "differential equations",
            r(OCW, "Differential Equations", "https://ocw.mit.edu/courses/18-03sc-differential-equations-fall-2011/"),
            r(OCW, "Introduction to Partial Differential Equations", "https://ocw.mit.edu/courses/18-152-introduction-to-partial-differential-equations-fall-2011/"),
            r(NPTEL, "Differential equations for engineers (IIT Madras)", "https://nptel.ac.in/courses?q=Differential+equations+for+engineers")
        ),
        topic(
            "numerical|scientific computing|computational methods|computational modelling|engineering computation",
            r(NPTEL, "Numerical methods (IIT Roorkee)", "https://nptel.ac.in/courses?q=Numerical+methods"),
            r(OCW, "Introduction to Numerical Analysis", "https://ocw.mit.edu/courses/18-330-introduction-to-numerical-analysis-spring-2012/"),
            r(OCW, "Numerical Computation for Mechanical Engineers", "https://ocw.mit.edu/courses/2-086-numerical-computation-for-mechanical-engineers-fall-2014/")
        ),
        topic(
            "real analysis",
            r(OCW, "Real Analysis", "https://ocw.mit.edu/courses/18-100a-real-analysis-fall-2020/"),
            r(NPTEL, "Introductory Course in Real Analysis (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Introductory+Course+in+Real+Analysis")
        ),
        topic(
            "complex analysis",
            r(OCW, "Complex Variables with Applications", "https://ocw.mit.edu/courses/18-04-complex-variables-with-applications-spring-2018/"),
            r(NPTEL, "Complex Analysis (IIT Kanpur)", "https://nptel.ac.in/courses?q=Complex+Analysis")
        ),
        topic(
            "abstract algebra",
            r(OCW, "Modern Algebra", "https://ocw.mit.edu/courses/18-703-modern-algebra-spring-2013/"),
            r(OCW, "Theory of Numbers", "https://ocw.mit.edu/courses/18-781-theory-of-numbers-spring-2012/"),
            r(NPTEL, "Introduction to Abstract and Linear Algebra (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Introduction+to+Abstract+and+Linear+Algebra"),
            r(NPTEL, "A Basic Course in Number Theory (IIT Bombay)", "https://nptel.ac.in/courses?q=A+Basic+Course+in+Number+Theory")
        ),
        topic(
            "topology",
            r(OCW, "Introduction to Topology", "https://ocw.mit.edu/courses/18-901-introduction-to-topology-fall-2004/"),
            r(NPTEL, "Point Set Topology (IIT Bombay)", "https://nptel.ac.in/courses?q=Point+Set+Topology")
        ),
        topic(
            "discrete",
            r(OCW, "Mathematics for Computer Science", "https://ocw.mit.edu/courses/6-042j-mathematics-for-computer-science-fall-2010/"),
            r(NPTEL, "Discrete Mathematics (IIT Ropar)", "https://nptel.ac.in/courses?q=Discrete+Mathematics")
        ),
        topic(
            "probability",
            r(OCW, "Introduction to Probability and Statistics", "https://ocw.mit.edu/courses/18-05-introduction-to-probability-and-statistics-spring-2022/"),
            r(OCW, "Probabilistic Systems Analysis and Applied Probability", "https://ocw.mit.edu/courses/6-041sc-probabilistic-systems-analysis-and-applied-probability-fall-2013/"),
            r(OCW, "Probability and Random Variables", "https://ocw.mit.edu/courses/18-440-probability-and-random-variables-spring-2014/")
        ),
        topic(
            "statistical inference|mathematical statistics|non-parametric|bayesian",
            r(OCW, "Statistics for Applications", "https://ocw.mit.edu/courses/18-650-statistics-for-applications-fall-2016/"),
            r(OCW, "Mathematical Statistics", "https://ocw.mit.edu/courses/18-655-mathematical-statistics-spring-2016/"),
            r(NPTEL, "Statistical Inference (IIT Delhi)", "https://nptel.ac.in/courses?q=Statistical+Inference")
        ),
        topic(
            "descriptive statistics|statistics, probability|calculus and statistics|probability and statistics|social statistics|methods and statistics|biostatistics|mathematics, statistics",
            r(OPENSTAX, "Introductory Statistics 2e", "https://openstax.org/details/books/introductory-statistics-2e"),
            r(OCW, "Statistical Thinking and Data Analysis", "https://ocw.mit.edu/courses/15-075j-statistical-thinking-and-data-analysis-fall-2011/"),
            r(LIBRETEXTS, "Statistics LibreTexts bookshelves", "https://stats.libretexts.org/")
        ),
        topic(
            "business statistics|quantitative methods|quantitative analysis",
            r(OPENSTAX, "Introductory Business Statistics 2e", "https://openstax.org/details/books/introductory-business-statistics-2e"),
            r(OCW, "Data, Models, and Decisions", "https://ocw.mit.edu/courses/15-060-data-models-and-decisions-fall-2014/")
        ),
        topic(
            "stochastic",
            r(OCW, "Introduction to Stochastic Processes", "https://ocw.mit.edu/courses/18-445-introduction-to-stochastic-processes-spring-2015/"),
            r(NPTEL, "Introduction to Probability Theory and Stochastic Processes (IIT Delhi)", "https://nptel.ac.in/courses?q=Introduction+to+Probability+Theory+and+Stochastic+Processes")
        ),
        topic(
            "operations research|optimisation|decision analysis|decision theory",
            r(OCW, "Optimization Methods in Management Science", "https://ocw.mit.edu/courses/15-053-optimization-methods-in-management-science-spring-2013/"),
            r(NPTEL, "Operations Research - IITR (IIT Roorkee)", "https://nptel.ac.in/courses?q=Operations+Research+-+IITR")
        ),
        topic(
            "statistical computing|data analytics|data analysis|business intelligence",
            r(OCW, "The Analytics Edge", "https://ocw.mit.edu/courses/15-071-the-analytics-edge-spring-2017/"),
            r(OCW, "Introduction to Computational Thinking and Data Science", "https://ocw.mit.edu/courses/6-0002-introduction-to-computational-thinking-and-data-science-fall-2016/"),
            r(OPENSTAX, "Principles of Data Science", "https://openstax.org/details/books/principles-data-science")
        ),
        topic(
            "financial mathematics|actuarial mathematics|risk modelling|risk theory|financial economics",
            r(OCW, "Topics in Mathematics with Applications in Finance", "https://ocw.mit.edu/courses/18-s096-topics-in-mathematics-with-applications-in-finance-fall-2013/"),
            r(OCW, "Analytics of Finance", "https://ocw.mit.edu/courses/15-450-analytics-of-finance-fall-2010/")
        ),
        // ---- Physics and engineering ----
        topic(
            "physics",
            r(OCW, "Classical Mechanics", "https://ocw.mit.edu/courses/8-01sc-classical-mechanics-fall-2016/"),
            r(OCW, "Physics II: Electricity and Magnetism", "https://ocw.mit.edu/courses/8-02-physics-ii-electricity-and-magnetism-spring-2007/"),
            r(OPENSTAX, "University Physics Volume 1", "https://openstax.org/details/books/university-physics-volume-1")
        ),
        topic(
            "engineering mechanics|statics",
            r(NPTEL, "Engineering Mechanics (IIT Madras)", "https://nptel.ac.in/courses?q=Engineering+Mechanics"),
            r(OCW, "Engineering Mechanics I", "https://ocw.mit.edu/courses/1-050-engineering-mechanics-i-fall-2007/"),
            r(OCW, "Engineering Dynamics", "https://ocw.mit.edu/courses/2-003sc-engineering-dynamics-fall-2011/")
        ),
        topic(
            "engineering drawing",
            r(NPTEL, "Engineering Drawing (IIT Guwahati)", "https://nptel.ac.in/courses?q=Engineering+Drawing"),
            r(OCW, "Mechanical Engineering Tools", "https://ocw.mit.edu/courses/2-670-mechanical-engineering-tools-january-iap-2004/")
        ),
        topic(
            "surveying",
            r(NPTEL, "Higher Surveying (IIT Guwahati)", "https://nptel.ac.in/courses?q=Higher+Surveying"),
            r(NPTEL, "Digital Land Surveying And Mapping (DLS&M) (IIT Roorkee)", "https://nptel.ac.in/courses?q=Digital+Land+Surveying+And+Mapping+%28DLS%26M%29")
        ),
        topic(
            "engineering geology|soil mechanics",
            r(NPTEL, "Soil Mechanics/Geotechnical Engineering I (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Soil+Mechanics%2FGeotechnical+Engineering+I"),
            r(NPTEL, "Engineering Geology (IIT-ISM Dhanbad)", "https://nptel.ac.in/courses?q=Engineering+Geology"),
            r(OCW, "Introduction to Geology", "https://ocw.mit.edu/courses/12-001-introduction-to-geology-fall-2013/")
        ),
        topic(
            "strength of materials",
            r(NPTEL, "Strength Of Materials (IIT Madras and IIT Guwahati)", "https://nptel.ac.in/courses?q=Strength+Of+Materials"),
            r(OCW, "Mechanics & Materials I", "https://ocw.mit.edu/courses/2-001-mechanics-materials-i-fall-2006/")
        ),
        topic(
            "structural analysis|structural mechanics",
            r(NPTEL, "Advanced Structural Analysis (IIT Bhubaneswar)", "https://nptel.ac.in/courses?q=Advanced+Structural+Analysis"),
            r(OCW, "Engineering Mechanics II", "https://ocw.mit.edu/courses/1-060-engineering-mechanics-ii-spring-2006/")
        ),
        topic(
            "structural design",
            r(NPTEL, "Design of Reinforced Concrete Structures (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Design+of+Reinforced+Concrete+Structures"),
            r(NPTEL, "Design of Steel Structures (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Design+of+Steel+Structures"),
            r(OCW, "Mechanics and Design of Concrete Structures", "https://ocw.mit.edu/courses/1-054-mechanics-and-design-of-concrete-structures-spring-2004/"),
            r(OCW, "Structural Engineering Design", "https://ocw.mit.edu/courses/1-051-structural-engineering-design-fall-2003/")
        ),
        topic(
            "fluid mechanics",
            r(NPTEL, "Fluid Mechanics (IIT Guwahati)", "https://nptel.ac.in/courses?q=Fluid+Mechanics"),
            r(OCW, "Fluid Dynamics", "https://ocw.mit.edu/courses/2-06-fluid-dynamics-spring-2013/"),
            r(OCW, "Advanced Fluid Mechanics", "https://ocw.mit.edu/courses/2-25-advanced-fluid-mechanics-fall-2013/")
        ),
        topic(
            "hydrology|water resources",
            r(NPTEL, "Watershed Hydrology (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Watershed+Hydrology"),
            r(NPTEL, "Rural Water Resources Management (IIT Bombay)", "https://nptel.ac.in/courses?q=Rural+Water+Resources+Management"),
            r(OCW, "Groundwater Hydrology", "https://ocw.mit.edu/courses/1-72-groundwater-hydrology-fall-2005/")
        ),
        topic(
            "transportation|highway",
            r(NPTEL, "Geometric Design of Highways (IIT Roorkee)", "https://nptel.ac.in/courses?q=Geometric+Design+of+Highways"),
            r(NPTEL, "Sustainable Transportation systems (IIT Roorkee)", "https://nptel.ac.in/courses?q=Sustainable+Transportation+systems"),
            r(OCW, "Transportation Systems Analysis: Demand and Economics", "https://ocw.mit.edu/courses/1-201j-transportation-systems-analysis-demand-and-economics-fall-2008/")
        ),
        topic(
            "geotechnical|foundation engineering",
            r(NPTEL, "Foundation Engineering (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Foundation+Engineering"),
            r(OCW, "Advanced Soil Mechanics", "https://ocw.mit.edu/courses/1-361-advanced-soil-mechanics-fall-2004/")
        ),
        topic(
            "environmental and public health engineering",
            r(NPTEL, "Basic Environmental Engineering and Pollution Abatement (IIT Roorkee)", "https://nptel.ac.in/courses?q=Basic+Environmental+Engineering+and+Pollution+Abatement"),
            r(OCW, "Water and Wastewater Treatment Engineering", "https://ocw.mit.edu/courses/1-85-water-and-wastewater-treatment-engineering-spring-2006/"),
            r(OCW, "Transport Processes in the Environment", "https://ocw.mit.edu/courses/1-061-transport-processes-in-the-environment-fall-2008/")
        ),
        topic(
            "construction materials",
            r(NPTEL, "Principles of Construction Management (IIT Kanpur)", "https://nptel.ac.in/courses?q=Principles+of+Construction+Management"),
            r(NPTEL, "Construction Methods And Equipment Management (IIT Guwahati)", "https://nptel.ac.in/courses?q=Construction+Methods+And+Equipment+Management")
        ),
        topic(
            "project planning|project management",
            r(NPTEL, "Project Management (IIT Kanpur)", "https://nptel.ac.in/courses?q=Project+Management"),
            r(OCW, "Project Management", "https://ocw.mit.edu/courses/1-040-project-management-spring-2009/"),
            r(OCW, "Project Evaluation", "https://ocw.mit.edu/courses/1-011-project-evaluation-spring-2011/")
        ),
        topic(
            "electrical circuit|network analysis",
            r(OCW, "Circuits and Electronics", "https://ocw.mit.edu/courses/6-002-circuits-and-electronics-spring-2007/"),
            r(NPTEL, "Network Analysis (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Network+Analysis")
        ),
        topic(
            "electromagnetic",
            r(NPTEL, "Electromagnetic Theory (IIT Kanpur)", "https://nptel.ac.in/courses?q=Electromagnetic+Theory"),
            r(OCW, "Electromagnetics and Applications", "https://ocw.mit.edu/courses/6-013-electromagnetics-and-applications-spring-2009/")
        ),
        topic(
            "analogue and digital electronics",
            r(NPTEL, "Analog Electronic Circuits - IITKGP (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Analog+Electronic+Circuits+-+IITKGP"),
            r(NPTEL, "Digital Circuits (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Digital+Circuits"),
            r(OCW, "Introductory Digital Systems Laboratory", "https://ocw.mit.edu/courses/6-111-introductory-digital-systems-laboratory-spring-2006/")
        ),
        topic(
            "electrical machines|power generation",
            r(NPTEL, "Electrical Machines - I (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Electrical+Machines+-+I"),
            r(NPTEL, "Power System Analysis (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Power+System+Analysis"),
            r(NPTEL, "Power System Protection (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Power+System+Protection"),
            r(OCW, "Introduction to Electric Power Systems", "https://ocw.mit.edu/courses/6-061-introduction-to-electric-power-systems-spring-2011/"),
            r(OCW, "Electric Machines", "https://ocw.mit.edu/courses/6-685-electric-machines-fall-2013/")
        ),
        topic(
            "control systems|measurement and control",
            r(NPTEL, "Control systems (IIT Madras)", "https://nptel.ac.in/courses?q=Control+systems"),
            r(OCW, "Analysis and Design of Feedback Control Systems", "https://ocw.mit.edu/courses/2-14-analysis-and-design-of-feedback-control-systems-spring-2014/"),
            r(OCW, "Feedback Systems", "https://ocw.mit.edu/courses/6-302-feedback-systems-spring-2007/")
        ),
        topic(
            "instrumentation, measurement|systems and instrumentation",
            r(NPTEL, "Industrial Instrumentation (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Industrial+Instrumentation")
        ),
        topic(
            "signals and systems",
            r(OCW, "Signals and Systems", "https://ocw.mit.edu/courses/6-003-signals-and-systems-fall-2011/"),
            r(NPTEL, "Signals and Systems (IISER Bhopal)", "https://nptel.ac.in/courses?q=Signals+and+Systems")
        ),
        topic(
            "communication systems",
            r(OCW, "Principles of Digital Communications I", "https://ocw.mit.edu/courses/6-450-principles-of-digital-communications-i-fall-2006/"),
            r(NPTEL, "Simulation Of Communication Systems Using Matlab (IIT Guwahati)", "https://nptel.ac.in/courses?q=Simulation+Of+Communication+Systems+Using+Matlab")
        ),
        topic(
            "microprocessors",
            r(NPTEL, "Microprocessors and Microcontrollers (IISc Bangalore)", "https://nptel.ac.in/courses?q=Microprocessors+and+Microcontrollers"),
            r(NPTEL, "Embedded Systems (IIT Delhi)", "https://nptel.ac.in/courses?q=Embedded+Systems"),
            r(OCW, "Computation Structures", "https://ocw.mit.edu/courses/6-004-computation-structures-spring-2017/")
        ),
        topic(
            "renewable energy",
            r(NPTEL, "Renewable Energy Sources: Fundamentals and Technologies (IIT Roorkee)", "https://nptel.ac.in/courses?q=Renewable+Energy+Sources%3A+Fundamentals+and+Technologies"),
            r(OCW, "Power Electronics", "https://ocw.mit.edu/courses/6-334-power-electronics-spring-2007/"),
            r(OCW, "Fundamentals of Photovoltaics", "https://ocw.mit.edu/courses/2-627-fundamentals-of-photovoltaics-fall-2013/")
        ),
        topic(
            "thermodynamics",
            r(NPTEL, "Engineering Thermodynamics (IIT Madras)", "https://nptel.ac.in/courses?q=Engineering+Thermodynamics"),
            r(NPTEL, "Fundamentals of Heat Transfer (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Fundamentals+of+Heat+Transfer"),
            r(OCW, "Intermediate Heat and Mass Transfer", "https://ocw.mit.edu/courses/2-51-intermediate-heat-and-mass-transfer-fall-2008/"),
            r(OCW, "Thermodynamics & Kinetics", "https://ocw.mit.edu/courses/5-60-thermodynamics-kinetics-spring-2008/")
        ),
        topic(
            "materials science",
            r(OCW, "Fundamentals of Materials Science", "https://ocw.mit.edu/courses/3-012-fundamentals-of-materials-science-fall-2005/"),
            r(OCW, "Introduction to Solid State Chemistry", "https://ocw.mit.edu/courses/3-091sc-introduction-to-solid-state-chemistry-fall-2010/")
        ),
        topic(
            "manufacturing|production, maintenance",
            r(NPTEL, "Fundamentals Of Manufacturing Processes (IIT Roorkee)", "https://nptel.ac.in/courses?q=Fundamentals+Of+Manufacturing+Processes"),
            r(NPTEL, "Manufacturing Processes - Casting and Joining (IIT Kanpur)", "https://nptel.ac.in/courses?q=Manufacturing+Processes+-+Casting+and+Joining"),
            r(OCW, "Design and Manufacturing I", "https://ocw.mit.edu/courses/2-007-design-and-manufacturing-i-spring-2009/")
        ),
        topic(
            "kinematics|machine design",
            r(NPTEL, "Kinematics of Machines (IIT Kanpur)", "https://nptel.ac.in/courses?q=Kinematics+of+Machines"),
            r(OCW, "Elements of Mechanical Design", "https://ocw.mit.edu/courses/2-72-elements-of-mechanical-design-spring-2009/")
        ),
        topic(
            "refrigeration",
            r(NPTEL, "Refrigeration And Air-conditioning (IIT Roorkee)", "https://nptel.ac.in/courses?q=Refrigeration+And+Air-conditioning")
        ),
        // ---- Computing ----
        topic(
            "introduction to computer systems|computer hardware|computer organisation",
            r(NPTEL, "Computer Architecture and Organization (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Computer+Architecture+and+Organization"),
            r(OCW, "Computation Structures", "https://ocw.mit.edu/courses/6-004-computation-structures-spring-2017/")
        ),
        topic(
            "programming fundamentals|programming, algorithms|computer programming|foundations of information technology|introduction to computers",
            r(OCW, "Introduction to Computer Science and Programming in Python", "https://ocw.mit.edu/courses/6-0001-introduction-to-computer-science-and-programming-in-python-fall-2016/"),
            r(NPTEL, "Introduction to Programming in C (IIT Kanpur)", "https://nptel.ac.in/courses?q=Introduction+to+Programming+in+C"),
            r(NPTEL, "The Joy of Computing using Python (IIT Ropar)", "https://nptel.ac.in/courses?q=The+Joy+of+Computing+using+Python"),
            r(OPENSTAX, "Introduction to Python Programming", "https://openstax.org/details/books/introduction-python-programming")
        ),
        topic(
            "object-oriented",
            r(NPTEL, "Programming In Java (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Programming+In+Java"),
            r(OCW, "Software Construction", "https://ocw.mit.edu/courses/6-005-software-construction-spring-2016/")
        ),
        topic(
            "data structures|algorithms and data structures",
            r(OCW, "Introduction to Algorithms", "https://ocw.mit.edu/courses/6-006-introduction-to-algorithms-spring-2020/"),
            r(NPTEL, "Programming, Data Structures And Algorithms Using Python (Chennai Mathematical Institute)", "https://nptel.ac.in/courses?q=Programming%2C+Data+Structures+And+Algorithms+Using+Python"),
            r(NPTEL, "Data Structures and Algorithms Design (IIT Kanpur)", "https://nptel.ac.in/courses?q=Data+Structures+and+Algorithms+Design")
        ),
        topic(
            "database",
            r(OCW, "Database Systems", "https://ocw.mit.edu/courses/6-830-database-systems-fall-2010/")
        ),
        topic(
            "operating systems",
            r(NPTEL, "Introduction To Operating Systems (IIT Madras)", "https://nptel.ac.in/courses?q=Introduction+To+Operating+Systems"),
            r(OCW, "Operating System Engineering", "https://ocw.mit.edu/courses/6-828-operating-system-engineering-fall-2012/")
        ),
        topic(
            "computer networks|operating systems and networks",
            r(NPTEL, "Computer Networks (IIT Indore)", "https://nptel.ac.in/courses?q=Computer+Networks"),
            r(OCW, "Computer Networks", "https://ocw.mit.edu/courses/6-829-computer-networks-fall-2002/")
        ),
        topic(
            "software engineering|requirements engineering|systems analysis|software quality|software costing",
            r(NPTEL, "Software Engineering (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Software+Engineering"),
            r(NPTEL, "Software Project Management (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Software+Project+Management"),
            r(OCW, "Computer System Engineering", "https://ocw.mit.edu/courses/6-033-computer-system-engineering-spring-2018/")
        ),
        topic(
            "software construction",
            r(NPTEL, "Software Testing (IIIT Bangalore)", "https://nptel.ac.in/courses?q=Software+Testing"),
            r(OCW, "Software Construction", "https://ocw.mit.edu/courses/6-005-software-construction-spring-2016/")
        ),
        topic(
            "automata",
            r(OCW, "Theory of Computation", "https://ocw.mit.edu/courses/18-404j-theory-of-computation-fall-2020/"),
            r(NPTEL, "Theory of Computation (IIT Kanpur)", "https://nptel.ac.in/courses?q=Theory+of+Computation")
        ),
        topic(
            "web ",
            r(OCW, "Software Studio", "https://ocw.mit.edu/courses/6-170-software-studio-spring-2013/")
        ),
        topic(
            "artificial intelligence",
            r(NPTEL, "An Introduction to Artificial Intelligence (IIT Delhi)", "https://nptel.ac.in/courses?q=An+Introduction+to+Artificial+Intelligence"),
            r(NPTEL, "Introduction to Machine Learning (IIT Madras)", "https://nptel.ac.in/courses?q=Introduction+to+Machine+Learning"),
            r(OCW, "Artificial Intelligence", "https://ocw.mit.edu/courses/6-034-artificial-intelligence-fall-2010/"),
            r(OCW, "Introduction to Machine Learning", "https://ocw.mit.edu/courses/6-036-introduction-to-machine-learning-fall-2020/")
        ),
        topic(
            "human-computer",
            r(NPTEL, "Human Computer Interaction (In English) (IIIT Delhi)", "https://nptel.ac.in/courses?q=Human+Computer+Interaction+%28In+English%29"),
            r(OCW, "User Interface Design and Implementation", "https://ocw.mit.edu/courses/6-831-user-interface-design-and-implementation-spring-2011/")
        ),
        topic(
            "computer graphics",
            r(NPTEL, "Computer Graphics (IIT Guwahati)", "https://nptel.ac.in/courses?q=Computer+Graphics"),
            r(NPTEL, "Distributed Systems (IIT Patna)", "https://nptel.ac.in/courses?q=Distributed+Systems"),
            r(OCW, "Computer Graphics", "https://ocw.mit.edu/courses/6-837-computer-graphics-fall-2012/"),
            r(OCW, "Computer Systems Security", "https://ocw.mit.edu/courses/6-858-computer-systems-security-fall-2014/")
        ),
        topic(
            "cybersecurity|software security",
            r(NPTEL, "Cyber Security and Privacy (IIT Madras)", "https://nptel.ac.in/courses?q=Cyber+Security+and+Privacy"),
            r(OCW, "Computer Systems Security", "https://ocw.mit.edu/courses/6-858-computer-systems-security-fall-2014/")
        ),
        topic(
            "it infrastructure|mobile, cloud",
            r(NPTEL, "Cloud Computing (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Cloud+Computing"),
            r(NPTEL, "Distributed Systems (IIT Patna)", "https://nptel.ac.in/courses?q=Distributed+Systems"),
            r(OCW, "Distributed Computer Systems Engineering", "https://ocw.mit.edu/courses/6-824-distributed-computer-systems-engineering-spring-2006/")
        ),
        topic(
            "information systems",
            r(OPENSTAX, "Foundations of Information Systems", "https://openstax.org/details/books/foundations-information-systems"),
            r(OCW, "Information Technology I", "https://ocw.mit.edu/courses/15-564-information-technology-i-spring-2003/")
        ),
        // ---- Economics and business ----
        topic(
            "principles of microeconomics|microeconomics and macroeconomics",
            r(OCW, "Principles of Microeconomics", "https://ocw.mit.edu/courses/14-01-principles-of-microeconomics-fall-2023/"),
            r(OCW, "Principles of Macroeconomics", "https://ocw.mit.edu/courses/14-02-principles-of-macroeconomics-spring-2023/"),
            r(NPTEL, "An Introduction to Microeconomics (IIT Kanpur)", "https://nptel.ac.in/courses?q=An+Introduction+to+Microeconomics"),
            r(OPENSTAX, "Principles of Economics 3e", "https://openstax.org/details/books/principles-economics-3e")
        ),
        topic(
            "intermediate and advanced microeconomic",
            r(OCW, "Intermediate Microeconomic Theory", "https://ocw.mit.edu/courses/14-04-intermediate-microeconomic-theory-fall-2020/"),
            r(YALE, "Game Theory", "https://oyc.yale.edu/economics/econ-159"),
            r(OPENSTAX, "Principles of Microeconomics 3e", "https://openstax.org/details/books/principles-microeconomics-3e")
        ),
        topic(
            "intermediate and advanced macroeconomic|money, banking",
            r(OCW, "Principles of Macroeconomics", "https://ocw.mit.edu/courses/14-02-principles-of-macroeconomics-spring-2023/"),
            r(OCW, "Advanced Macroeconomics II", "https://ocw.mit.edu/courses/14-462-advanced-macroeconomics-ii-spring-2004/"),
            r(OPENSTAX, "Principles of Macroeconomics 3e", "https://openstax.org/details/books/principles-macroeconomics-3e")
        ),
        topic(
            "econometrics",
            r(OCW, "Econometrics", "https://ocw.mit.edu/courses/14-32-econometrics-spring-2007/"),
            r(NPTEL, "Applied Econometrics (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Applied+Econometrics"),
            r(OCW, "Data Analysis for Social Scientists", "https://ocw.mit.edu/courses/14-310x-data-analysis-for-social-scientists-spring-2023/")
        ),
        topic(
            "public economics",
            r(OCW, "Public Economics II", "https://ocw.mit.edu/courses/14-472-public-economics-ii-spring-2004/")
        ),
        topic(
            "international trade",
            r(OCW, "International Trade", "https://ocw.mit.edu/courses/14-54-international-trade-fall-2016/")
        ),
        topic(
            "development economics",
            r(OCW, "The Challenge of World Poverty", "https://ocw.mit.edu/courses/14-73-the-challenge-of-world-poverty-spring-2011/"),
            r(OCW, "Development Economics", "https://ocw.mit.edu/courses/14-771-development-economics-fall-2021/"),
            r(OCW, "Foundations of Development Policy", "https://ocw.mit.edu/courses/14-74-foundations-of-development-policy-spring-2009/")
        ),
        topic(
            "labour, agricultural",
            r(OCW, "Labor Economics and Public Policy", "https://ocw.mit.edu/courses/14-64-labor-economics-and-public-policy-fall-2009/")
        ),
        topic(
            "managerial economics|economics, accounting",
            r(OCW, "Economic Analysis for Business Decisions", "https://ocw.mit.edu/courses/15-010-economic-analysis-for-business-decisions-fall-2004/"),
            r(NPTEL, "Managerial Economics (IIT Bombay)", "https://nptel.ac.in/courses?q=Managerial+Economics"),
            r(OPENSTAX, "Principles of Economics 3e", "https://openstax.org/details/books/principles-economics-3e")
        ),
        topic(
            "financial accounting|managerial accounting",
            r(OPENSTAX, "Principles of Accounting, Volume 1: Financial Accounting", "https://openstax.org/details/books/principles-financial-accounting"),
            r(OPENSTAX, "Principles of Accounting, Volume 2: Managerial Accounting", "https://openstax.org/details/books/principles-managerial-accounting"),
            r(NPTEL, "Financial Accounting (IIT Bombay)", "https://nptel.ac.in/courses?q=Financial+Accounting"),
            r(OCW, "Introduction to Financial and Managerial Accounting", "https://ocw.mit.edu/courses/15-501-introduction-to-financial-and-managerial-accounting-spring-2004/")
        ),
        topic(
            "business finance|managerial finance",
            r(OCW, "Finance Theory I", "https://ocw.mit.edu/courses/15-401-finance-theory-i-fall-2008/"),
            r(OPENSTAX, "Principles of Finance 2e", "https://openstax.org/details/books/principles-finance-2e"),
            r(OCW, "Investments", "https://ocw.mit.edu/courses/15-433-investments-spring-2003/")
        ),
        topic(
            "principles of management|organisational behaviour",
            r(OPENSTAX, "Principles of Management", "https://openstax.org/details/books/principles-management"),
            r(OPENSTAX, "Organizational Behavior", "https://openstax.org/details/books/organizational-behavior"),
            r(NPTEL, "Principles of Management (IIT Roorkee)", "https://nptel.ac.in/courses?q=Principles+of+Management"),
            r(OCW, "Organizational Processes", "https://ocw.mit.edu/courses/15-311-organizational-processes-fall-2003/")
        ),
        topic(
            "marketing",
            r(OPENSTAX, "Principles of Marketing", "https://openstax.org/details/books/principles-marketing"),
            r(NPTEL, "Marketing Management - I (IIT Kanpur)", "https://nptel.ac.in/courses?q=Marketing+Management+-+I"),
            r(OCW, "Marketing Management", "https://ocw.mit.edu/courses/15-810-marketing-management-fall-2010/")
        ),
        topic(
            "human resource",
            r(NPTEL, "Principles Of Human Resource Management (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Principles+Of+Human+Resource+Management"),
            r(OCW, "Strategic HR Management", "https://ocw.mit.edu/courses/15-660-strategic-hr-management-spring-2003/"),
            r(OCW, "People and Organizations", "https://ocw.mit.edu/courses/15-668-people-and-organizations-fall-2010/")
        ),
        topic(
            "operations and supply chain",
            r(NPTEL, "Operations and supply chain management (IIT Madras)", "https://nptel.ac.in/courses?q=Operations+and+supply+chain+management"),
            r(OCW, "Introduction to Operations Management", "https://ocw.mit.edu/courses/15-760b-introduction-to-operations-management-spring-2004/")
        ),
        topic(
            "entrepreneurship",
            r(OPENSTAX, "Entrepreneurship", "https://openstax.org/details/books/entrepreneurship"),
            r(NPTEL, "Entrepreneurship (IIT Madras)", "https://nptel.ac.in/courses?q=Entrepreneurship"),
            r(OCW, "New Enterprises", "https://ocw.mit.edu/courses/15-390-new-enterprises-spring-2013/")
        ),
        topic(
            "strategic management",
            r(NPTEL, "Strategic Management (IIT Roorkee)", "https://nptel.ac.in/courses?q=Strategic+Management"),
            r(OCW, "Strategic Management I", "https://ocw.mit.edu/courses/15-902-strategic-management-i-fall-2006/")
        ),
        topic(
            "commercial/business law|corporate governance|taxation, auditing",
            r(OPENSTAX, "Business Law I Essentials 2e", "https://openstax.org/details/books/business-law-i-essentials-2e"),
            r(OPENSTAX, "Business Ethics", "https://openstax.org/details/books/business-ethics"),
            r(KENYALAW, "Kenya Law: Constitution, Acts and case law", "https://new.kenyalaw.org/")
        ),
        topic(
            "business communication",
            r(OCW, "Management Communication for Undergraduates", "https://ocw.mit.edu/courses/15-279-management-communication-for-undergraduates-fall-2012/"),
            r(OPENSTAX, "Foundations of Information Systems", "https://openstax.org/details/books/foundations-information-systems")
        ),
        topic(
            "management information systems",
            r(NPTEL, "Management Information System (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Management+Information+System"),
            r(OPENSTAX, "Foundations of Information Systems", "https://openstax.org/details/books/foundations-information-systems"),
            r(OCW, "Information Technology I", "https://ocw.mit.edu/courses/15-564-information-technology-i-spring-2003/")
        ),
        // ---- Law ----
        topic(
            "legal |constitutional law|criminal law|law of |administrative law|civil procedure|land, property|family law|commercial law|public international law|environmental law|labour law|jurisprudence|media law|pharmacy law|kenyan government",
            r(KENYALAW, "Kenya Law: Constitution, Acts and case law", "https://new.kenyalaw.org/")
        ),
        topic(
            "electives such as banking",
            r(KENYALAW, "Kenya Law: Constitution, Acts and case law", "https://new.kenyalaw.org/"),
            r(OCW, "Patents, Copyrights, and the Law of Intellectual Property", "https://ocw.mit.edu/courses/15-628j-patents-copyrights-and-the-law-of-intellectual-property-spring-2013/"),
            r(NPTEL, "Intellectual Property Rights and Competition Law (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Intellectual+Property+Rights+and+Competition+Law")
        ),
        // ---- Education, media and social sciences ----
        topic(
            "foundations of education|comparative education|curriculum studies|general teaching methods",
            r(OCW, "Introduction to Education: Looking Forward and Looking Back on Education", "https://ocw.mit.edu/courses/11-124-introduction-to-education-looking-forward-and-looking-back-on-education-fall-2011/"),
            r(LIBRETEXTS, "Social Sciences LibreTexts: education bookshelves", "https://socialsci.libretexts.org/")
        ),
        topic(
            "educational psychology|guidance and counselling|behavioural and social sciences",
            r(OPENSTAX, "Psychology 2e", "https://openstax.org/details/books/psychology-2e"),
            r(OPENSTAX, "Lifespan Development", "https://openstax.org/details/books/lifespan-development"),
            r(NPTEL, "Psychology of Learning (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Psychology+of+Learning"),
            r(OCW, "Introduction to Psychology", "https://ocw.mit.edu/courses/9-00sc-introduction-to-psychology-fall-2011/")
        ),
        topic(
            "introduction to communication|communication theories|digital journalism",
            r(OCW, "Introduction to Media Studies", "https://ocw.mit.edu/courses/cms-100-introduction-to-media-studies-fall-2014/"),
            r(NPTEL, "Sociology of Media and Communication (IIT Guwahati)", "https://nptel.ac.in/courses?q=Sociology+of+Media+and+Communication"),
            r(LIBRETEXTS, "Social Sciences LibreTexts: communication bookshelves", "https://socialsci.libretexts.org/")
        ),
        topic(
            "news writing|communication skills",
            r(OPENSTAX, "Writing Guide with Handbook", "https://openstax.org/details/books/writing-guide"),
            r(OCW, "Writing and Reading the Essay", "https://ocw.mit.edu/courses/21w-735-writing-and-reading-the-essay-fall-2005/")
        ),
        topic(
            "sociological|social institutions|social stratification",
            r(OPENSTAX, "Introduction to Sociology 3e", "https://openstax.org/details/books/introduction-sociology-3e"),
            r(YALE, "Foundations of Modern Social Theory", "https://oyc.yale.edu/sociology/socy-151")
        ),
        topic(
            "anthropology",
            r(OPENSTAX, "Introduction to Anthropology", "https://openstax.org/details/books/introduction-anthropology"),
            r(OCW, "Introduction to Anthropology", "https://ocw.mit.edu/courses/21a-00-introduction-to-anthropology-spring-2013/")
        ),
        topic(
            "population studies|demography",
            r(YALE, "Global Problems of Population Growth", "https://oyc.yale.edu/molecular-cellular-and-developmental-biology/mcdb-150")
        ),
        topic(
            "political theory|comparative politics|political economy",
            r(YALE, "Introduction to Political Philosophy", "https://oyc.yale.edu/political-science/plsc-114"),
            r(OPENSTAX, "Introduction to Political Science", "https://openstax.org/details/books/introduction-political-science"),
            r(YALE, "Capitalism: Success, Crisis, and Reform", "https://oyc.yale.edu/political-science/plsc-270")
        ),
        topic(
            "international relations|human rights, conflict",
            r(OCW, "Causes and Prevention of War", "https://ocw.mit.edu/courses/17-42-causes-and-prevention-of-war-spring-2018/"),
            r(OPENSTAX, "Introduction to Political Science", "https://openstax.org/details/books/introduction-political-science")
        ),
        topic(
            "public policy|community development",
            r(OCW, "Making Public Policy", "https://ocw.mit.edu/courses/11-002j-making-public-policy-fall-2014/"),
            r(NPTEL, "Fundamentals of Public Policy and Analysis (IIT Roorkee)", "https://nptel.ac.in/courses?q=Fundamentals+of+Public+Policy+and+Analysis"),
            r(OPENSTAX, "Introduction to Political Science", "https://openstax.org/details/books/introduction-political-science")
        ),
        topic(
            "research method|business research|research, practical",
            r(NPTEL, "Research Methodology (IIT Madras)", "https://nptel.ac.in/courses?q=Research+Methodology"),
            r(OCW, "Data Analysis for Social Scientists", "https://ocw.mit.edu/courses/14-310x-data-analysis-for-social-scientists-spring-2023/"),
            r(OPENSTAX, "Introductory Statistics 2e", "https://openstax.org/details/books/introductory-statistics-2e")
        ),
        // ---- Health sciences ----
        topic(
            "anatomy|medical physiology",
            r(OPENSTAX, "Anatomy and Physiology 2e", "https://openstax.org/details/books/anatomy-and-physiology-2e"),
            r(NPTEL, "Human Physiology (IIT (BHU) Varanasi)", "https://nptel.ac.in/courses?q=Human+Physiology"),
            r(OCW, "Quantitative Physiology: Organ Transport Systems", "https://ocw.mit.edu/courses/hst-542j-quantitative-physiology-organ-transport-systems-spring-2004/"),
            r(LIBRETEXTS, "Medicine LibreTexts: anatomy and physiology", "https://med.libretexts.org/")
        ),
        topic(
            "biochemistry|medical biochemistry|medical terminology",
            r(OCW, "General Biochemistry", "https://ocw.mit.edu/courses/7-05-general-biochemistry-spring-2020/"),
            r(OCW, "Biological Chemistry I", "https://ocw.mit.edu/courses/5-07sc-biological-chemistry-i-fall-2013/"),
            r(OPENSTAX, "Biology 2e", "https://openstax.org/details/books/biology-2e")
        ),
        topic(
            "pathology|histopathology",
            r(OCW, "Principle and Practice of Human Pathology", "https://ocw.mit.edu/courses/hst-035-principle-and-practice-of-human-pathology-spring-2003/"),
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
        ),
        topic(
            "microbiology|medical mycology|virology",
            r(OPENSTAX, "Microbiology", "https://openstax.org/details/books/microbiology"),
            r(NCBI, "Medical Microbiology (Baron), 4th ed.", "https://www.ncbi.nlm.nih.gov/books/NBK7627/")
        ),
        topic(
            "immunology",
            r(OCW, "Cellular and Molecular Immunology", "https://ocw.mit.edu/courses/hst-176-cellular-and-molecular-immunology-fall-2005/"),
            r(NPTEL, "Immunology (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Immunology"),
            r(OPENSTAX, "Microbiology (immunity chapters)", "https://openstax.org/details/books/microbiology")
        ),
        topic(
            "parasitology",
            r(CDC, "CDC DPDx: parasites A-Z with life cycles", "https://www.cdc.gov/dpdx/az.html"),
            r(NCBI, "Medical Microbiology (Baron), 4th ed.", "https://www.ncbi.nlm.nih.gov/books/NBK7627/")
        ),
        topic(
            "haematology|clinical chemistry|laboratory instrumentation|laboratory safety|quality assurance",
            r(WHO, "WHO Manual of basic techniques for a health laboratory", "https://www.who.int/publications/i/item/9241545305"),
            r(NCBI, "Clinical Methods: history, physical and laboratory examinations", "https://www.ncbi.nlm.nih.gov/books/NBK201/"),
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
        ),
        topic(
            "pharmacology",
            r(OCW, "Principles of Pharmacology", "https://ocw.mit.edu/courses/hst-151-principles-of-pharmacology-spring-2005/"),
            r(OPENSTAX, "Pharmacology for Nurses", "https://openstax.org/details/books/pharmacology"),
            r(NPTEL, "General Pharmacology (IIT (BHU) Varanasi)", "https://nptel.ac.in/courses?q=General+Pharmacology"),
            r(OPENRN, "Nursing Pharmacology (Open RN)", "https://wtcs.pressbooks.pub/pharmacology/")
        ),
        topic(
            "pharmaceutical and physical chemistry|organic and inorganic|medicinal chemistry|pharmaceutical analysis",
            r(OPENSTAX, "Organic Chemistry", "https://openstax.org/details/books/organic-chemistry"),
            r(OPENSTAX, "Chemistry 2e", "https://openstax.org/details/books/chemistry-2e"),
            r(NPTEL, "Medicinal Chemistry (IISER Pune)", "https://nptel.ac.in/courses?q=Medicinal+Chemistry"),
            r(OCW, "Organic Chemistry I", "https://ocw.mit.edu/courses/5-12-organic-chemistry-i-spring-2005/"),
            r(LIBRETEXTS, "Chemistry LibreTexts bookshelves", "https://chem.libretexts.org/")
        ),
        topic(
            "clinical medicine|internal medicine|general medicine|clinical skills",
            r(NCBI, "Clinical Methods: history, physical and laboratory examinations", "https://www.ncbi.nlm.nih.gov/books/NBK201/"),
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/"),
            r(OCW, "Gastroenterology", "https://ocw.mit.edu/courses/hst-121-gastroenterology-fall-2005/")
        ),
        topic(
            "paediatrics|child health",
            r(WHO, "WHO Pocket book of hospital care for children", "https://www.who.int/publications/i/item/978-92-4-154837-3"),
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
        ),
        topic(
            "obstetrics|reproductive health|maternal",
            r(OPENSTAX, "Maternal-Newborn Nursing", "https://openstax.org/details/books/maternal-newborn-nursing"),
            r(OCW, "Human Reproductive Biology", "https://ocw.mit.edu/courses/hst-071-human-reproductive-biology-fall-2005/"),
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
        ),
        topic(
            "community health|epidemiology|environmental health|occupational health",
            r(OPENSTAX, "Population Health for Nurses", "https://openstax.org/details/books/population-health"),
            r(OPENRN, "Nursing Mental Health and Community Concepts (Open RN)", "https://wtcs.pressbooks.pub/nursingmhcc/"),
            r(YALE, "Global Problems of Population Growth", "https://oyc.yale.edu/molecular-cellular-and-developmental-biology/mcdb-150")
        ),
        topic(
            "mental health",
            r(OPENSTAX, "Psychiatric-Mental Health Nursing", "https://openstax.org/details/books/psychiatric-mental-health"),
            r(OPENRN, "Nursing Mental Health and Community Concepts (Open RN)", "https://wtcs.pressbooks.pub/nursingmhcc/")
        ),
        topic(
            "nutrition",
            r(OPENSTAX, "Nutrition for Nurses", "https://openstax.org/details/books/nutrition"),
            r(NPTEL, "Basics of Food and Nutrition (Multi-Institute)", "https://nptel.ac.in/courses?q=Basics+of+Food+and+Nutrition")
        ),
        topic(
            "fundamentals of nursing",
            r(OPENSTAX, "Fundamentals of Nursing", "https://openstax.org/details/books/fundamentals-nursing"),
            r(OPENSTAX, "Clinical Nursing Skills", "https://openstax.org/details/books/clinical-nursing-skills"),
            r(OPENRN, "Nursing Fundamentals 2e (Open RN)", "https://wtcs.pressbooks.pub/nursingfundamentals/"),
            r(OPENRN, "Nursing Skills 2e (Open RN)", "https://wtcs.pressbooks.pub/nursingskills/")
        ),
        topic(
            "medical-surgical|emergency and critical care|gerontological",
            r(OPENSTAX, "Medical-Surgical Nursing", "https://openstax.org/details/books/medical-surgical-nursing"),
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
        ),
        topic(
            "leadership, management|nursing research",
            r(OPENRN, "Nursing Management and Professional Concepts 2e (Open RN)", "https://wtcs.pressbooks.pub/nursingmpc/"),
            r(OPENSTAX, "Principles of Management", "https://openstax.org/details/books/principles-management")
        ),
        topic(
            "orthopaedics",
            r(OCW, "Musculoskeletal Pathophysiology", "https://ocw.mit.edu/courses/hst-021-musculoskeletal-pathophysiology-january-iap-2006/"),
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
        ),
        topic(
            "surgery|emergency medicine|radiology|ophthalmology|otorhinolaryngology|anaesthesiology|dermatology|medical jurisprudence|oral |periodont|orthodontics|prosthodontics|restorative dentistry|paediatric dentistry|oro-facial|dental |basic life support|pharmacovigilance|clinical pharmacy|dispensing|pharmaceutics|pharmacognosy",
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
        ),
        topic(
            "regression",
            r(NPTEL, "Regression Analysis (IISER Pune)", "https://nptel.ac.in/courses?q=Regression+Analysis"),
            r(NPTEL, "Linear Regression Analysis (IIT Kanpur)", "https://nptel.ac.in/courses?q=Linear+Regression+Analysis"),
            r(OCW, "Statistics for Applications", "https://ocw.mit.edu/courses/18-650-statistics-for-applications-fall-2016/")
        ),
        topic(
            "sampling theory",
            r(NPTEL, "Essentials of Data Science With R Software-2: Sampling Theory and Linear Regression Analysis (IIT Kanpur)", "https://nptel.ac.in/courses?q=Essentials+of+Data+Science+With+R+Software-2%3A+Sampling+Theory+and+Linear+Regression+Analysis"),
            r(OPENSTAX, "Introductory Statistics 2e", "https://openstax.org/details/books/introductory-statistics-2e")
        ),
        topic(
            "design and analysis of experiments",
            r(NPTEL, "Design and Analysis of Experiments (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Design+and+Analysis+of+Experiments")
        ),
        topic(
            "time-series",
            r(NPTEL, "Application of Forecasting, Regression and Time Series Models (IIT Kanpur)", "https://nptel.ac.in/courses?q=Application+of+Forecasting%2C+Regression+and+Time+Series+Models"),
            r(NPTEL, "Applied Time-Series Analysis (IIT Madras)", "https://nptel.ac.in/courses?q=Applied+Time-Series+Analysis")
        ),
        topic(
            "multivariate",
            r(NPTEL, "Applied Multivariate Analysis (IIT Kanpur)", "https://nptel.ac.in/courses?q=Applied+Multivariate+Analysis")
        ),
        topic(
            "introduction to actuarial|life contingencies|life and general insurance|pension mathematics|loss models",
            r(NPTEL, "Probability Theory with Actuarial Applications (IIT Madras)", "https://nptel.ac.in/courses?q=Probability+Theory+with+Actuarial+Applications"),
            r(OCW, "Topics in Mathematics with Applications in Finance", "https://ocw.mit.edu/courses/18-s096-topics-in-mathematics-with-applications-in-finance-fall-2013/"),
            r(OCW, "Finance Theory I", "https://ocw.mit.edu/courses/15-401-finance-theory-i-fall-2008/")
        ),
        topic(
            "biostatistics",
            r(NPTEL, "Introduction to Biostatistics (IIT Bombay)", "https://nptel.ac.in/courses?q=Introduction+to+Biostatistics")
        ),
        topic(
            "pharmaceutical supply chain",
            r(NPTEL, "Logistics & Supply Chain Management (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Logistics+%26+Supply+Chain+Management"),
            r(OCW, "Introduction to Operations Management", "https://ocw.mit.edu/courses/15-760b-introduction-to-operations-management-spring-2004/")
        ),
        topic(
            "health systems",
            r(OPENSTAX, "Population Health for Nurses", "https://openstax.org/details/books/population-health"),
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/")
        ),
        topic(
            "medical ethics|dental ethics",
            r(NCBI, "StatPearls: peer-reviewed clinical topic reviews", "https://www.ncbi.nlm.nih.gov/books/NBK430685/"),
            r(KENYALAW, "Kenya Law: Constitution, Acts and case law", "https://new.kenyalaw.org/")
        ),
        topic(
            "electrical installation",
            r(NPTEL, "Industrial Safety Engineering (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Industrial+Safety+Engineering"),
            r(NPTEL, "Ethics in Engineering Practice (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Ethics+in+Engineering+Practice")
        ),
        topic(
            "educational administration",
            r(NPTEL, "Educational Leadership (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Educational+Leadership"),
            r(OPENSTAX, "Principles of Management", "https://openstax.org/details/books/principles-management")
        ),
        topic(
            "educational technology",
            r(NPTEL, "Educational Technology and ICT (Visva Bharati University)", "https://nptel.ac.in/courses?q=Educational+Technology+and+ICT")
        ),
        topic(
            "educational research",
            r(NPTEL, "Methodology of Educational Research (Visva Bharati University)", "https://nptel.ac.in/courses?q=Methodology+of+Educational+Research")
        ),
        topic(
            "inclusive",
            r(NPTEL, "Inclusive Education (Visva Bharati University)", "https://nptel.ac.in/courses?q=Inclusive+Education")
        ),
        topic(
            "educational assessment",
            r(NPTEL, "Outcome based pedagogic principles for effective teaching (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Outcome+based+pedagogic+principles+for+effective+teaching"),
            r(OCW, "Introduction to Education: Looking Forward and Looking Back on Education", "https://ocw.mit.edu/courses/11-124-introduction-to-education-looking-forward-and-looking-back-on-education-fall-2011/")
        ),
        topic(
            "photography",
            r(NPTEL, "Visual Communication Design for Digital Media (IIT Kanpur)", "https://nptel.ac.in/courses?q=Visual+Communication+Design+for+Digital+Media"),
            r(NPTEL, "Visual Communication (IIT Bombay)", "https://nptel.ac.in/courses?q=Visual+Communication")
        ),
        topic(
            "radio, television",
            r(NPTEL, "Introduction to Film Studies (IIT Madras)", "https://nptel.ac.in/courses?q=Introduction+to+Film+Studies"),
            r(NPTEL, "Film Appreciation (IIT Madras)", "https://nptel.ac.in/courses?q=Film+Appreciation")
        ),
        topic(
            "public relations|development, health and risk",
            r(NPTEL, "Strategic Communication for Sustainable Development (IIT Kharagpur)", "https://nptel.ac.in/courses?q=Strategic+Communication+for+Sustainable+Development"),
            r(OPENSTAX, "Principles of Marketing", "https://openstax.org/details/books/principles-marketing")
        ),
        topic(
            "information sourcing|print and multimedia",
            r(OCW, "Introduction to Media Studies", "https://ocw.mit.edu/courses/cms-100-introduction-to-media-studies-fall-2014/"),
            r(OPENSTAX, "Writing Guide with Handbook", "https://openstax.org/details/books/writing-guide")
        )
    )

    /** Units that are placements or projects rather than taught content: no sources are offered. */
    private val PRACTICAL = listOf(
        "attachment",
        "placement",
        "clinical rotations",
        "teaching practice",
        "fieldwork",
        "two teaching subjects",
        "specialisation electives",
        "concentration electives",
        "applied research project",
        "research project and specialised",
        "research/project work"
    )

    private fun matches(unit: String, key: String): Boolean {
        var i = unit.indexOf(key)
        while (i >= 0) {
            if (i == 0 || !unit[i - 1].isLetterOrDigit()) return true
            i = unit.indexOf(key, i + 1)
        }
        return false
    }

    /** The hand-picked resources for one unit title (full or shortened), best first. */
    fun picksFor(unit: String, max: Int = MAX_PICKS): List<OpenResource> {
        val u = unit.lowercase().removeSuffix("…")
        return TOPICS.filter { t -> t.keys.any { matches(u, it) } }.flatMap { it.picks }.distinct().take(max)
    }

    /** Hand-picked resources, or search links on the main sources when nothing was picked. */
    fun forUnit(unit: String, health: Boolean = false): List<OpenResource> {
        val picks = picksFor(unit)
        if (picks.isNotEmpty()) return picks
        if (PRACTICAL.any { unit.lowercase().contains(it) }) return emptyList()
        val q = shortUnit(unit).removeSuffix("…")
        val sites = if (health) listOf(NCBI, OCW) else listOf(NPTEL, OCW)
        return sites.mapNotNull { s -> s.searchUrl(q)?.let { OpenResource("Search ${s.name} for \"$q\"", it, s, search = true) } }
    }

    /** Every taught unit of a course with its resources, in curriculum order. */
    fun forCourse(slug: String): List<Pair<String, List<OpenResource>>> {
        val health = COURSE_THEMES.firstOrNull { it.slug == slug }?.category == "Health Sciences"
        return fullUnitsFor(slug).map { it to forUnit(it, health) }.filter { it.second.isNotEmpty() }
    }
}

/**
 * The course the signed-in student is studying and the units they picked. Set from the UI;
 * read when an AI request is built, so the AI knows which open sources to use.
 */
object StudyContext {
    private const val MAX_LINKS = 12

    @Volatile private var course: CourseTheme = DefaultCourse
    @Volatile private var units: List<String> = emptyList()

    val courseName: String get() = course.name

    fun set(course: CourseTheme, units: List<String>) {
        this.course = course
        this.units = units
    }

    fun setUnits(units: List<String>) { this.units = units }

    /** Picks for the student's chosen units first, then the rest of the course. */
    private fun links(): List<OpenResource> {
        if (course.slug == DefaultCourse.slug) return emptyList()
        val mine = units.flatMap { OpenSources.picksFor(it) }
        val rest = OpenSources.forCourse(course.slug).flatMap { it.second }.filter { !it.search }
        return (mine + rest).distinct().take(MAX_LINKS)
    }

    /** Sent to the server with each AI request: the allowed sites and the picked links. */
    fun requestJson(): JSONObject? {
        val picked = links()
        if (picked.isEmpty()) return null
        val domains = JSONArray()
        OpenSources.ALL.forEach { domains.put(it.domain) }
        val items = JSONArray()
        picked.forEach { items.put(JSONObject().put("title", it.title).put("url", it.url).put("source", it.source.name)) }
        return JSONObject().put("domains", domains).put("links", items)
    }

    /** A note added to the Ask AI context so answers stay with, and point to, the open sources. */
    fun brief(): String {
        val picked = links()
        if (picked.isEmpty()) return ""
        return buildString {
            append("\n\n---\nOPEN SOURCES for this student (${course.name}). ")
            append("If the notes above do not fully answer the question, answer from the standard ")
            append("treatment in these open courses and textbooks, and end by naming the one to read next:\n")
            picked.forEach { append("- ${it.title} (${it.source.name}): ${it.url}\n") }
        }
    }
}
