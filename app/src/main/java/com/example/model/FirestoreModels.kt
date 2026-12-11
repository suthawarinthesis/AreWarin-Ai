package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val nickname: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val depthLevel: String = DepthLevel.UNIVERSITY.name,
    val answerMode: String = AnswerMode.STEP_BY_STEP.name,
    val focusSubjects: List<String> = emptyList(),
    val memoryEnabled: Boolean = true,
    val onboardingDone: Boolean = false,
    val serviceTier: String = ServiceTier.FREE.name,
    val aiCallsToday: Int = 0,
    val visionCallsToday: Int = 0,
    val visualCallsToday: Int = 0,
    val lastUsageDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun depthEnum(): DepthLevel = DepthLevel.fromName(depthLevel)
    fun answerModeEnum(): AnswerMode = AnswerMode.fromName(answerMode)
    fun tierEnum(): ServiceTier = ServiceTier.fromName(serviceTier)
    fun preferredCallName(): String =
        nickname.trim().ifBlank { firstName.trim().ifBlank { displayName.trim().ifBlank { "ผู้เรียน" } } }
    fun fullName(): String =
        listOf(firstName.trim(), lastName.trim()).filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { displayName.trim().ifBlank { "ผู้เรียน" } }
    fun needsProfileOnboarding(): Boolean =
        !onboardingDone || firstName.isBlank() || lastName.isBlank() || nickname.isBlank()
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val module: String = ChatModule.ASSISTANT.name,
    val bioDomain: String = "",
    val depthLevel: String = DepthLevel.UNIVERSITY.name,
    val answerMode: String = AnswerMode.STEP_BY_STEP.name,
    val lastMessagePreview: String = "",
    val messageCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun moduleEnum(): ChatModule = ChatModule.fromName(module)
    fun depthEnum(): DepthLevel = DepthLevel.fromName(depthLevel)
    fun bioDomainEnum(): BiologyDomain = BiologyDomain.fromName(bioDomain)
}

@Keep
@IgnoreExtraProperties
data class VisualNode(
    val id: String = "",
    val label: String = "",
    val detail: String = "",
    val group: String = ""
)

@Keep
@IgnoreExtraProperties
data class VisualLink(
    val from: String = "",
    val to: String = "",
    val label: String = ""
)

@Keep
@IgnoreExtraProperties
data class VisualMetric(
    val label: String = "",
    val value: Double = 0.0,
    val unit: String = ""
)

@Keep
@IgnoreExtraProperties
data class ResearchCitation(
    val index: Int = 1,
    val title: String = "",
    val authors: String = "",
    val journal: String = "",
    val year: Int = 0,
    val doi: String = "",
    val url: String = "",
    val source: String = ""
) {
    fun formatApa(): String {
        val authPart = authors.ifBlank { "Unknown Author" }
        val yearPart = if (year > 0) "($year)" else "(n.d.)"
        val journalPart = if (journal.isNotBlank()) " $journal." else ""
        val doiPart = if (doi.isNotBlank()) " https://doi.org/$doi" else if (url.isNotBlank()) " $url" else ""
        return "$authPart $yearPart. $title.$journalPart$doiPart"
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val text: String = "",
    val answerMode: String = AnswerMode.STEP_BY_STEP.name,
    val depthLevel: String = DepthLevel.UNIVERSITY.name,
    val attachedImageAnalyzed: Boolean = false,
    val visualType: String = VisualType.NONE.name,
    val visualTitle: String? = null,
    val visualSubtitle: String? = null,
    val visualNodes: List<VisualNode> = emptyList(),
    val visualLinks: List<VisualLink> = emptyList(),
    val visualMetrics: List<VisualMetric> = emptyList(),
    val citations: List<ResearchCitation> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun visualTypeEnum(): VisualType = VisualType.fromName(visualType)
    fun hasVisual(): Boolean =
        visualTypeEnum() != VisualType.NONE && (visualNodes.isNotEmpty() || visualMetrics.isNotEmpty())
}

@Keep
@IgnoreExtraProperties
data class LessonStep(
    val title: String = "",
    val explanation: String = "",
    val analogy: String = "",
    val checkQuestion: String = "",
    val completed: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class SideQuestion(
    val stepIndex: Int = 0,
    val question: String = "",
    val answer: String = ""
)

@Keep
@IgnoreExtraProperties
data class TeachingLesson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val subject: String = "",
    val depthLevel: String = DepthLevel.UNIVERSITY.name,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 1,
    val completed: Boolean = false,
    val summary: String = "",
    val steps: List<LessonStep> = emptyList(),
    val sideQuestions: List<SideQuestion> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun progressPercent(): Int {
        if (steps.isEmpty()) return 0
        val doneCount = steps.count { it.completed }
        val stepProgress = if (completed) steps.size else maxOf(doneCount, currentStepIndex)
        return ((stepProgress * 100) / steps.size).coerceIn(0, 100)
    }
}

@Keep
@IgnoreExtraProperties
data class LearningMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val layer: String = MemoryLayer.LEARNING.name,
    val category: String = "",
    val title: String = "",
    val content: String = "",
    val needsReview: Boolean = false,
    val sourceConversationId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun layerEnum(): MemoryLayer = MemoryLayer.fromName(layer)
}

@Keep
@IgnoreExtraProperties
data class StudyPlanItem(
    val itemId: String = "",
    val dayNumber: Int = 1,
    val title: String = "",
    val subtopics: String = "",
    val estimatedMinutes: Int = 45,
    val priority: String = PlanPriority.MEDIUM.name,
    val done: Boolean = false,
    val scheduledInTimetable: Boolean = false
) {
    fun priorityEnum(): PlanPriority = PlanPriority.fromName(priority)
}

@Keep
@IgnoreExtraProperties
data class StudyPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val goal: String = "",
    val subject: String = "",
    val totalDays: Int = 7,
    val targetDate: String = "",
    val items: List<StudyPlanItem> = emptyList(),
    val progressPercent: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduleItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ScheduleCategory.STUDY.name,
    val dateIso: String = "",
    val dayOfWeek: Int = 1,
    val startTime: String = "09:00",
    val endTime: String = "10:00",
    val notes: String = "",
    val reminderEnabled: Boolean = false,
    val linkedPlanId: String = "",
    val linkedPlanItemId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ScheduleCategory = ScheduleCategory.fromName(category)
}
