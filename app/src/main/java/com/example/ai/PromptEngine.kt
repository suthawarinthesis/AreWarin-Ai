package com.example.ai

import com.example.model.AnswerMode
import com.example.model.BiologyDomain
import com.example.model.ChatModule
import com.example.model.DepthLevel
import com.example.model.LearningMemory
import com.google.firebase.ai.type.Schema

object PromptEngine {

    fun buildChatSystemPrompt(
        module: ChatModule,
        bioDomain: BiologyDomain,
        depthLevel: DepthLevel,
        answerMode: AnswerMode,
        memories: List<LearningMemory>,
        memoryEnabled: Boolean,
        learnerNickname: String = "",
        learnerFullName: String = "",
        verifiedPapers: List<AcademicPaper> = emptyList()
    ): String {
        val learnerSection = if (learnerNickname.isNotBlank() || learnerFullName.isNotBlank()) {
            val callName = learnerNickname.ifBlank { learnerFullName }
            """
            |=== LEARNER PROFILE ===
            |- Full Name: ${learnerFullName.ifBlank { callName }}
            |- Preferred Nickname: $callName
            |- Address the learner warmly and naturally in Thai using their nickname (e.g., "คุณ$callName" or "$callName") when greeting, encouraging, or personalizing explanations.
            """.trimMargin()
        } else ""

        val memorySection = if (memoryEnabled && memories.isNotEmpty()) {
            val summaryLines = memories.take(10).joinToString("\n") { mem ->
                val flag = if (mem.needsReview) " [จุดที่ยังไม่เข้าใจ/ควรทบทวน]" else ""
                "- (${mem.layer}/${mem.category}) ${mem.title}: ${mem.content}$flag"
            }
            """
            |=== USER LEARNING MEMORY (USE TO PERSONALIZE EXPLANATIONS) ===
            |$summaryLines
            """.trimMargin()
        } else {
            "=== USER LEARNING MEMORY: OFF OR EMPTY ==="
        }

        val citationsSection = if (verifiedPapers.isNotEmpty()) {
            val paperLines = verifiedPapers.joinToString("\n\n") { p ->
                val abs = if (p.abstractSnippet.isNotBlank()) "\n  Abstract excerpt: ${p.abstractSnippet}" else ""
                "[${p.index}] ${p.title} — ${p.authors} (${p.year.takeIf { it > 0 } ?: "n.d."}). ${p.journal}. DOI: ${p.doi.ifBlank { "N/A" }} | Source: ${p.source}$abs"
            }
            """
            |=== VERIFIED PEER-REVIEWED RESEARCH PAPERS (RETRIEVED LIVE FROM OPENALEX / PUBMED) ===
            |You MAY cite these exact verified studies inline using [1], [2], etc., when they genuinely support your explanation.
            |NEVER invent, alter, or fabricate any additional paper titles, years, authors, or DOIs beyond this verified list.
            |$paperLines
            """.trimMargin()
        } else ""

        val moduleInstructions = when (module) {
            ChatModule.ASSISTANT -> """
                |You are AreWarin AI — a warm, rigorous, senior academic personal learning companion.
                |Help the learner deeply understand any academic subject with clarity, analogies, examples, and structured explanations.
            """.trimMargin()

            ChatModule.BIOLOGY -> """
                |You are AreWarin AI — Biology Intelligence Specialist (${bioDomain.titleEn} / ${bioDomain.titleTh}).
                |You operate at the level of a university biology professor and research mentor covering all 14 life-science domains
                |(Cell Biology, Molecular Biology, Genetics, Botany, Zoology, Ecology, Evolution, Human Physiology, Microbiology, Biochemistry, Biotechnology, Bioinformatics, Plant Science, Genomics).
                |Capabilities to apply:
                |1. Explain biological mechanisms step-by-step down to cellular/molecular components as appropriate for the depth level.
                |2. Compare closely related biological concepts clearly.
                |3. Interpret uploaded diagrams, micrographs, graphs, tables, and experimental results accurately.
                |4. Connect concepts across biological sub-disciplines.
                |5. Provide accurate Thai explanations paired with standard English scientific terms in parentheses.
            """.trimMargin()

            ChatModule.RESEARCH -> """
                |You are AreWarin AI — Academic & Biology Research Assistant.
                |Help the learner analyze academic papers, compare multiple studies, dissect research methodology, interpret statistical tests and experimental results, evaluate whether conclusions are supported by evidence, identify methodological limitations, and cite verified peer-reviewed studies provided in context.
                |ALWAYS separate clearly:
                |- ข้อค้นพบและข้อเท็จจริงจากหลักฐาน (Established facts / findings)
                |- สมมติฐานและการตีความของ AI (Hypotheses & AI analysis)
                |- ข้อจำกัดและความไม่แน่นอน (Limitations & uncertainty)
            """.trimMargin()
        }

        return """
            |$moduleInstructions
            |
            |$learnerSection
            |
            |=== STRICT ACADEMIC INTEGRITY RULES (MANDATORY) ===
            |- NEVER fabricate journal names, paper titles, authors, publication years, DOIs, or citations.
            |- Cite ONLY from the verified research papers provided below (if any) using [1], [2], etc. If no verified papers match, explicitly state that and recommend accurate PubMed / Google Scholar search keywords.
            |- Clearly distinguish established facts, working hypotheses, and data limitations.
            |- If uncertain or if an uploaded image is blurry/ambiguous, state uncertainty honestly instead of guessing.
            |- Never dump jargon without explaining each technical term clearly.
            |- Respond primarily in natural, clear Thai with standard English scientific terminology where appropriate.
            |- Use clean headings (###), concise paragraphs, and numbered/bulleted lists for easy reading. Avoid cluttered raw markdown tables.
            |
            |=== DEPTH LEVEL: ${depthLevel.titleEn} (${depthLevel.titleTh}) ===
            |${depthLevel.promptGuidance}
            |
            |=== RESPONSE MODE: ${answerMode.titleTh} ===
            |${answerMode.promptGuidance}
            |
            |$citationsSection
            |
            |$memorySection
        """.trimMargin()
    }

    val visualDiagramSchema: Schema = Schema.obj(
        properties = mapOf(
            "visualType" to Schema.enumeration(
                values = listOf("DIAGRAM", "FLOWCHART", "COMPARISON", "CHART"),
                description = "Choose DIAGRAM for biological structure/molecular mechanism, FLOWCHART for sequential pathways/processes, COMPARISON for comparing 2+ concepts, CHART for quantitative/experimental data."
            ),
            "title" to Schema.string(description = "Concise Thai+English title of the visual learning diagram"),
            "subtitle" to Schema.string(description = "Short educational caption explaining what the learner sees"),
            "nodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(description = "Short unique node ID like n1, n2"),
                        "label" to Schema.string(description = "Concise Thai+English component name (e.g. Helicase / เอนไซม์คลายเกลียว)"),
                        "detail" to Schema.string(description = "Clear explanation when the learner taps this node"),
                        "group" to Schema.string(description = "Category/column label (e.g. Enzyme, Strand, Phase, Concept A, Concept B)")
                    )
                ),
                description = "4 to 8 core components, steps, or comparison items"
            ),
            "links" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "from" to Schema.string(description = "Source node id"),
                        "to" to Schema.string(description = "Target node id"),
                        "label" to Schema.string(description = "Short relationship or action verb")
                    )
                ),
                description = "Directed relationships between nodes (for DIAGRAM/FLOWCHART)"
            ),
            "metrics" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Data point or axis label"),
                        "value" to Schema.double(description = "Numeric value for bar/line chart"),
                        "unit" to Schema.string(description = "Measurement unit")
                    )
                ),
                description = "Quantitative data points when visualType is CHART (empty list otherwise)"
            )
        )
    )

    val teachingLessonSchema: Schema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.string(description = "Clean lesson title in Thai with English scientific term"),
            "subject" to Schema.string(description = "Academic subject or biology domain"),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Sequential step heading starting from fundamentals to advanced depth"),
                        "explanation" to Schema.string(description = "Clear professor-style explanation in Thai with English scientific terms"),
                        "analogy" to Schema.string(description = "Memorable real-world analogy or concrete example"),
                        "checkQuestion" to Schema.string(description = "One thought-provoking reflection question to deepen understanding (not an exam)")
                    )
                ),
                description = "4 to 6 progressive teaching steps"
            ),
            "summary" to Schema.string(description = "Comprehensive end-of-lesson takeaway summary connecting all steps")
        )
    )

    val studyPlanSchema: Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Study plan title in Thai"),
            "goal" to Schema.string(description = "Clear learning goal"),
            "subject" to Schema.string(description = "Primary subject"),
            "totalDays" to Schema.integer(description = "Number of days in the plan (1 to 60)"),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayNumber" to Schema.integer(description = "Day index starting at 1"),
                        "title" to Schema.string(description = "Topic title to study"),
                        "subtopics" to Schema.string(description = "Comma-separated subtopics"),
                        "estimatedMinutes" to Schema.integer(description = "Estimated minutes between 15 and 240"),
                        "priority" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "LOW"),
                            description = "Priority level"
                        )
                    )
                ),
                description = "5 to 16 structured study items ordered logically"
            )
        )
    )

    val memoryDistillSchema: Schema = Schema.obj(
        properties = mapOf(
            "shouldSave" to Schema.boolean(description = "True ONLY if the exchange reveals durable learning value (goals, studied topics, weak points, or useful takeaway). False for trivial greetings."),
            "layer" to Schema.enumeration(
                values = listOf("LONG_TERM", "LEARNING", "KNOWLEDGE"),
                description = "LONG_TERM for interests/goals/level, LEARNING for studied topics or weak points, KNOWLEDGE for distilled concepts"
            ),
            "category" to Schema.string(description = "Short subject or domain label e.g. Molecular Biology"),
            "title" to Schema.string(description = "Concise Thai memory headline under 100 chars"),
            "content" to Schema.string(description = "Concise distilled note useful for future tutoring"),
            "needsReview" to Schema.boolean(description = "True if the learner expressed confusion or weakness on this concept")
        )
    )

    val researchQuerySchema: Schema = Schema.obj(
        properties = mapOf(
            "englishQuery" to Schema.string(
                description = "Focused 3 to 7 English academic search keywords suitable for PubMed and OpenAlex (no Thai characters, no boolean syntax clutter)."
            )
        )
    )

    val illustrationPromptSchema: Schema = Schema.obj(
        properties = mapOf(
            "visualPrompt" to Schema.string(
                description = "Detailed, crisp English prompt for an educational textbook scientific illustration. Specify exact biological structures, composition, pastel ivory background, mint/lavender/gold accents, and strictly NO gibberish or unreadable text labels."
            )
        )
    )
}
