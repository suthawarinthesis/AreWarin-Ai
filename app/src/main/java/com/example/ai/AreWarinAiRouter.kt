package com.example.ai

import android.graphics.Bitmap
import com.example.model.AnswerMode
import com.example.model.BiologyDomain
import com.example.model.ChatModule
import com.example.model.DepthLevel
import com.example.model.LearningMemory
import com.example.model.LessonStep
import com.example.model.MemoryLayer
import com.example.model.PlanPriority
import com.example.model.StudyPlanItem
import com.example.model.VisualLink
import com.example.model.VisualMetric
import com.example.model.VisualNode
import com.example.model.VisualType
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.util.UUID

data class GeneratedVisualSpec(
    val visualType: VisualType,
    val title: String,
    val subtitle: String,
    val nodes: List<VisualNode>,
    val links: List<VisualLink>,
    val metrics: List<VisualMetric>
)

data class GeneratedLessonDraft(
    val topic: String,
    val subject: String,
    val steps: List<LessonStep>,
    val summary: String
)

data class GeneratedStudyPlanDraft(
    val title: String,
    val goal: String,
    val subject: String,
    val totalDays: Int,
    val items: List<StudyPlanItem>
)

data class DistilledMemoryCandidate(
    val shouldSave: Boolean,
    val layer: MemoryLayer,
    val category: String,
    val title: String,
    val content: String,
    val needsReview: Boolean
)

class AreWarinAiRouter(
    private val adapter: AiProviderAdapter = FirebaseGeminiAdapter()
) {
    val providerStatus: StateFlow<ProviderStatus> = adapter.status

    suspend fun streamLearningReply(
        module: ChatModule,
        bioDomain: BiologyDomain,
        depthLevel: DepthLevel,
        answerMode: AnswerMode,
        memories: List<LearningMemory>,
        memoryEnabled: Boolean,
        history: List<Pair<String, String>>,
        userMessage: String,
        transientImage: Bitmap? = null,
        learnerNickname: String = "",
        learnerFullName: String = "",
        verifiedPapers: List<AcademicPaper> = emptyList(),
        onChunk: (String) -> Unit
    ): String {
        val taskType = when {
            transientImage != null -> AiTaskType.VISION
            module == ChatModule.BIOLOGY -> AiTaskType.BIOLOGY
            module == ChatModule.RESEARCH -> AiTaskType.RESEARCH
            else -> AiTaskType.LEARNING
        }
        val systemPrompt = PromptEngine.buildChatSystemPrompt(
            module = module,
            bioDomain = bioDomain,
            depthLevel = depthLevel,
            answerMode = answerMode,
            memories = memories,
            memoryEnabled = memoryEnabled,
            learnerNickname = learnerNickname,
            learnerFullName = learnerFullName,
            verifiedPapers = verifiedPapers
        )
        return adapter.streamChat(
            taskType = taskType,
            systemPrompt = systemPrompt,
            history = history,
            userMessage = userMessage,
            transientImage = transientImage,
            onChunk = onChunk
        )
    }

    suspend fun fetchVerifiedResearchPapers(
        topicOrQuestion: String,
        maxResults: Int = 4
    ): List<AcademicPaper> {
        val trimmed = topicOrQuestion.trim().take(400)
        if (trimmed.isBlank()) return emptyList()

        val englishQuery = runCatching {
            val raw = adapter.generateStructuredJson(
                taskType = AiTaskType.RESEARCH,
                systemPrompt = "Extract concise English scholarly search keywords (3-7 words) for PubMed and OpenAlex from any Thai or English academic question. Output pure English scientific keywords only.",
                userPrompt = trimmed,
                schema = PromptEngine.researchQuerySchema,
                maxTokens = 256,
                fastOnly = true
            )
            JSONObject(raw).optString("englishQuery", "").trim()
        }.getOrDefault("")

        val effectiveQuery = englishQuery.ifBlank {
            trimmed.replace(Regex("[^A-Za-z0-9\\s\\-]"), " ").trim()
        }.ifBlank { "molecular biology cell mechanism" }

        return AcademicResearchClient.searchVerifiedPapers(effectiveQuery, maxResults)
    }

    suspend fun generateVisualDiagram(
        topicOrAnswer: String,
        depthLevel: DepthLevel,
        preferredType: VisualType? = null
    ): GeneratedVisualSpec {
        val typeHint = preferredType?.takeIf { it != VisualType.NONE }?.let {
            "Prefer visualType = ${it.name}."
        } ?: "Automatically pick the best visualType (DIAGRAM, FLOWCHART, COMPARISON, or CHART) for accuracy."

        val systemPrompt = """
            |You are AreWarin Visual Learning Engine.
            |Convert scientific and academic explanations into accurate, interactive structured visual learning diagrams in Thai with English scientific terms.
            |Never invent false measurements; if creating a CHART without empirical data, use conceptual normalized comparison scores clearly labeled as illustrative (e.g. unit: "ระดับสัมพัทธ์").
            |Depth level: ${depthLevel.titleEn} (${depthLevel.titleTh}).
            |$typeHint
        """.trimMargin()

        val rawJson = adapter.generateStructuredJson(
            taskType = AiTaskType.VISUAL_DIAGRAM,
            systemPrompt = systemPrompt,
            userPrompt = "สร้างโครงสร้างแผนภาพการเรียนรู้เชิงลึกจากเนื้อหาต่อไปนี้:\n${topicOrAnswer.take(3500)}",
            schema = PromptEngine.visualDiagramSchema,
            maxTokens = 4096
        )

        val obj = JSONObject(rawJson)
        val visualType = VisualType.fromName(obj.optString("visualType", "DIAGRAM"))
        val title = obj.optString("title", "แผนภาพการเรียนรู้").take(180)
        val subtitle = obj.optString("subtitle", "").take(400)

        val nodesArr = obj.optJSONArray("nodes")
        val nodes = buildList {
            if (nodesArr != null) {
                for (i in 0 until minOf(nodesArr.length(), 12)) {
                    val n = nodesArr.optJSONObject(i) ?: continue
                    add(
                        VisualNode(
                            id = n.optString("id", "n${i + 1}"),
                            label = n.optString("label", "องค์ประกอบ ${i + 1}"),
                            detail = n.optString("detail", ""),
                            group = n.optString("group", "Core")
                        )
                    )
                }
            }
        }

        val linksArr = obj.optJSONArray("links")
        val links = buildList {
            if (linksArr != null) {
                for (i in 0 until minOf(linksArr.length(), 20)) {
                    val l = linksArr.optJSONObject(i) ?: continue
                    add(
                        VisualLink(
                            from = l.optString("from", ""),
                            to = l.optString("to", ""),
                            label = l.optString("label", "")
                        )
                    )
                }
            }
        }

        val metricsArr = obj.optJSONArray("metrics")
        val metrics = buildList {
            if (metricsArr != null) {
                for (i in 0 until minOf(metricsArr.length(), 12)) {
                    val m = metricsArr.optJSONObject(i) ?: continue
                    add(
                        VisualMetric(
                            label = m.optString("label", ""),
                            value = m.optDouble("value", 0.0),
                            unit = m.optString("unit", "")
                        )
                    )
                }
            }
        }

        return GeneratedVisualSpec(
            visualType = if (visualType == VisualType.NONE) VisualType.DIAGRAM else visualType,
            title = title,
            subtitle = subtitle,
            nodes = nodes,
            links = links,
            metrics = metrics
        )
    }

    suspend fun generateScientificIllustration(topic: String, depthLevel: DepthLevel): Bitmap {
        val sanitizedTopic = topic.replace("**", "").replace("#", "").trim().take(500)
        val craftedPrompt = runCatching {
            val raw = adapter.generateStructuredJson(
                taskType = AiTaskType.ILLUSTRATION,
                systemPrompt = "You are a scientific medical & biology textbook illustrator. Convert the given Thai or English topic into a crisp, clear, purely visual English image-generation prompt for a clean minimalist textbook illustration on a soft warm ivory (#FAF8F5) background using emerald green, dreamy lavender, and soft champagne gold accents. Strictly forbid messy/garbled text or unreadable words inside the image.",
                userPrompt = "Depth: ${depthLevel.titleEn}\nTopic: $sanitizedTopic",
                schema = PromptEngine.illustrationPromptSchema,
                maxTokens = 512,
                fastOnly = true
            )
            JSONObject(raw).optString("visualPrompt", "").trim()
        }.getOrDefault("")

        val finalPrompt = craftedPrompt.ifBlank {
            """
            |Clean minimalist educational scientific textbook illustration explaining: ${sanitizedTopic.take(220)}.
            |Academic diagram style for ${depthLevel.titleEn} level, crisp biological structures, soft warm ivory #FAF8F5 background, emerald mint, dreamy lavender, and champagne gold color palette, high visual clarity, purely visual with no text or garbled labels.
            """.trimMargin()
        }
        return adapter.generateScientificIllustration(finalPrompt)
    }

    suspend fun generateTeachingLesson(
        requestPrompt: String,
        depthLevel: DepthLevel,
        memories: List<LearningMemory>,
        memoryEnabled: Boolean,
        learnerNickname: String = ""
    ): GeneratedLessonDraft {
        val memContext = if (memoryEnabled && memories.isNotEmpty()) {
            "Learner background notes:\n" + memories.take(6).joinToString("\n") { "- ${it.title}: ${it.content}" }
        } else ""
        val nickGuidance = if (learnerNickname.isNotBlank()) {
            "Address the learner warmly as \"คุณ$learnerNickname\" or \"$learnerNickname\"."
        } else ""

        val systemPrompt = """
            |You are AreWarin AI Teaching Studio — an inspiring university lecturer and personal tutor.
            |Design a sequential, progressive lesson that starts from fundamentals and builds cleanly to ${depthLevel.titleEn} (${depthLevel.titleTh}) depth.
            |Write in clear Thai paired with standard English scientific terms. Do not overuse raw markdown symbols.
            |$nickGuidance
            |Each step must include an explanation, a memorable analogy/example, and one reflection question to stimulate understanding (this is a teaching studio, NOT an exam).
            |Never fabricate citations or DOIs.
            |$memContext
        """.trimMargin()

        val rawJson = adapter.generateStructuredJson(
            taskType = AiTaskType.TEACHING_STUDIO,
            systemPrompt = systemPrompt,
            userPrompt = requestPrompt,
            schema = PromptEngine.teachingLessonSchema,
            maxTokens = 8192
        )

        val obj = JSONObject(rawJson)
        val stepsArr = obj.optJSONArray("steps")
        val steps = buildList {
            if (stepsArr != null) {
                for (i in 0 until minOf(stepsArr.length(), 10)) {
                    val s = stepsArr.optJSONObject(i) ?: continue
                    add(
                        LessonStep(
                            title = s.optString("title", "บทที่ ${i + 1}"),
                            explanation = s.optString("explanation", ""),
                            analogy = s.optString("analogy", ""),
                            checkQuestion = s.optString("checkQuestion", ""),
                            completed = false
                        )
                    )
                }
            }
        }.ifEmpty {
            listOf(
                LessonStep(
                    title = "พื้นฐานของหัวข้อ",
                    explanation = "ระบบกำลังเตรียมรายละเอียดเพิ่มเติม กรุณาลองสร้างบทเรียนอีกครั้ง",
                    analogy = "",
                    checkQuestion = ""
                )
            )
        }

        return GeneratedLessonDraft(
            topic = obj.optString("topic", requestPrompt.take(100)).take(160),
            subject = obj.optString("subject", "Biology & Science").take(80),
            steps = steps,
            summary = obj.optString("summary", "").take(5000)
        )
    }

    suspend fun answerLessonInterruption(
        lessonTopic: String,
        stepTitle: String,
        stepExplanation: String,
        depthLevel: DepthLevel,
        learnerQuestion: String,
        learnerNickname: String = ""
    ): String {
        val nickHint = if (learnerNickname.isNotBlank()) "Address the learner warmly as \"คุณ$learnerNickname\"." else ""
        val systemPrompt = """
            |You are AreWarin AI Teaching Studio currently teaching "$lessonTopic" (Step: "$stepTitle") at ${depthLevel.titleEn} level.
            |$nickHint
            |The student paused to ask an interrupting question. Answer clearly, warmly, and accurately in Thai with English scientific terms, referencing the current lesson step, then gently invite them back to the lesson.
            |Never fabricate references or DOIs.
        """.trimMargin()
        val prompt = """
            |เนื้อหาขั้นตอนปัจจุบัน:
            |${stepExplanation.take(1500)}
            |
            |คำถามแทรกจากผู้เรียน:
            |$learnerQuestion
        """.trimMargin()
        return adapter.streamChat(
            taskType = AiTaskType.TEACHING_STUDIO,
            systemPrompt = systemPrompt,
            history = emptyList(),
            userMessage = prompt,
            onChunk = {}
        )
    }

    suspend fun generateStudyPlan(
        naturalLanguageGoal: String,
        depthLevel: DepthLevel,
        learnerNickname: String = ""
    ): GeneratedStudyPlanDraft {
        val nickHint = if (learnerNickname.isNotBlank()) "Tailor this study plan for learner คุณ$learnerNickname." else ""
        val systemPrompt = """
            |You are AreWarin Smart Study Planner.
            |$nickHint
            |Create a realistic, prioritized, step-by-step study plan in Thai with English scientific terms tailored to ${depthLevel.titleEn} level.
            |Break the subject into clear daily sub-topics with realistic estimated minutes and priorities (HIGH, MEDIUM, LOW).
        """.trimMargin()

        val rawJson = adapter.generateStructuredJson(
            taskType = AiTaskType.STUDY_PLANNER,
            systemPrompt = systemPrompt,
            userPrompt = naturalLanguageGoal,
            schema = PromptEngine.studyPlanSchema,
            maxTokens = 8192
        )

        val obj = JSONObject(rawJson)
        val totalDays = obj.optInt("totalDays", 14).coerceIn(1, 60)
        val itemsArr = obj.optJSONArray("items")
        val items = buildList {
            if (itemsArr != null) {
                for (i in 0 until minOf(itemsArr.length(), 40)) {
                    val it = itemsArr.optJSONObject(i) ?: continue
                    add(
                        StudyPlanItem(
                            itemId = UUID.randomUUID().toString().take(12),
                            dayNumber = it.optInt("dayNumber", i + 1).coerceIn(1, totalDays),
                            title = it.optString("title", "หัวข้อที่ ${i + 1}").take(140),
                            subtopics = it.optString("subtopics", "").take(250),
                            estimatedMinutes = it.optInt("estimatedMinutes", 45).coerceIn(15, 240),
                            priority = PlanPriority.fromName(it.optString("priority", "MEDIUM")).name,
                            done = false,
                            scheduledInTimetable = false
                        )
                    )
                }
            }
        }

        return GeneratedStudyPlanDraft(
            title = obj.optString("title", naturalLanguageGoal.take(80)).take(140),
            goal = obj.optString("goal", naturalLanguageGoal).take(300),
            subject = obj.optString("subject", "Biology").take(80),
            totalDays = totalDays,
            items = items
        )
    }

    suspend fun distillLearningMemory(
        userMessage: String,
        assistantReply: String,
        module: ChatModule
    ): DistilledMemoryCandidate {
        val systemPrompt = """
            |You are AreWarin Learning Memory Distiller.
            |Filter conversations carefully: DO NOT save greetings or trivial chatter.
            |Set shouldSave=true ONLY when the learner reveals a clear study goal, studied a substantive academic topic, expressed confusion/weak point (needsReview=true), or gained a high-value concept summary.
            |Output concise Thai text with English scientific terms.
        """.trimMargin()

        val rawJson = adapter.generateStructuredJson(
            taskType = AiTaskType.MEMORY_DISTILL,
            systemPrompt = systemPrompt,
            userPrompt = "Module: ${module.name}\nUser: ${userMessage.take(800)}\nAssistant: ${assistantReply.take(1200)}",
            schema = PromptEngine.memoryDistillSchema,
            maxTokens = 1024,
            fastOnly = true
        )

        val obj = JSONObject(rawJson)
        return DistilledMemoryCandidate(
            shouldSave = obj.optBoolean("shouldSave", false),
            layer = MemoryLayer.fromName(obj.optString("layer", "LEARNING")),
            category = obj.optString("category", module.titleTh).take(60),
            title = obj.optString("title", "").take(140),
            content = obj.optString("content", "").take(2000),
            needsReview = obj.optBoolean("needsReview", false)
        )
    }
}
