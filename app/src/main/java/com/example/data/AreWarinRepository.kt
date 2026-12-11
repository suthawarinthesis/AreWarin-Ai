package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AnswerMode
import com.example.model.ChatMessage
import com.example.model.ChatModule
import com.example.model.Conversation
import com.example.model.DepthLevel
import com.example.model.LearningMemory
import com.example.model.LessonStep
import com.example.model.MemoryLayer
import com.example.model.ResearchCitation
import com.example.model.ScheduleCategory
import com.example.model.ScheduleItem
import com.example.model.ServiceTier
import com.example.model.SideQuestion
import com.example.model.StudyPlan
import com.example.model.StudyPlanItem
import com.example.model.TeachingLesson
import com.example.model.UserProfile
import com.example.model.VisualLink
import com.example.model.VisualMetric
import com.example.model.VisualNode
import com.example.model.VisualType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AreWarinRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("กรุณาเข้าสู่ระบบด้วยบัญชี Google ก่อนใช้งาน")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.handleStreamErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- 1. USER PROFILE & QUOTA ---

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserProfile::class.java, estimate) else null
                }
                .handleStreamErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfileExists(): Result<UserProfile> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val docRef = userDoc(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, estimate)
                if (existing != null) return Result.success(existing)
            }
            val displayName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "ผู้เรียน AreWarin").take(80)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to displayName,
                "email" to user?.email?.take(120),
                "photoUrl" to user?.photoUrl?.toString()?.take(500),
                "depthLevel" to DepthLevel.UNIVERSITY.name,
                "answerMode" to AnswerMode.STEP_BY_STEP.name,
                "focusSubjects" to listOf("Biology"),
                "memoryEnabled" to true,
                "onboardingDone" to false,
                "serviceTier" to ServiceTier.FREE.name,
                "aiCallsToday" to 0,
                "visionCallsToday" to 0,
                "visualCallsToday" to 0,
                "lastUsageDate" to todayIso(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = displayName,
                    email = user?.email,
                    photoUrl = user?.photoUrl?.toString(),
                    depthLevel = DepthLevel.UNIVERSITY.name,
                    answerMode = AnswerMode.STEP_BY_STEP.name,
                    focusSubjects = listOf("Biology"),
                    memoryEnabled = true,
                    onboardingDone = false,
                    serviceTier = ServiceTier.FREE.name,
                    lastUsageDate = todayIso()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
        firstName: String,
        lastName: String,
        nickname: String,
        depthLevel: DepthLevel,
        focusSubjects: List<String>
    ): Result<Unit> {
        val cleanFirst = firstName.trim().take(60)
        val cleanLast = lastName.trim().take(60)
        val cleanNick = nickname.trim().take(40)
        val combinedDisplay = listOf(cleanFirst, cleanLast).filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { cleanNick }
            .take(80)
        return updateUserPreferences(
            displayName = combinedDisplay,
            firstName = cleanFirst,
            lastName = cleanLast,
            nickname = cleanNick,
            depthLevel = depthLevel,
            focusSubjects = focusSubjects.take(20),
            onboardingDone = true
        )
    }

    suspend fun updateUserPreferences(
        displayName: String? = null,
        firstName: String? = null,
        lastName: String? = null,
        nickname: String? = null,
        depthLevel: DepthLevel? = null,
        answerMode: AnswerMode? = null,
        focusSubjects: List<String>? = null,
        memoryEnabled: Boolean? = null,
        onboardingDone: Boolean? = null
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            displayName?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["displayName"] = it.take(80) }
            firstName?.trim()?.let { updates["firstName"] = it.take(60) }
            lastName?.trim()?.let { updates["lastName"] = it.take(60) }
            nickname?.trim()?.let { updates["nickname"] = it.take(40) }
            depthLevel?.let { updates["depthLevel"] = it.name }
            answerMode?.let { updates["answerMode"] = it.name }
            focusSubjects?.let { updates["focusSubjects"] = it.take(20).map { s -> s.take(60) } }
            memoryEnabled?.let { updates["memoryEnabled"] = it }
            onboardingDone?.let { updates["onboardingDone"] = it }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordUsage(
        currentProfile: UserProfile?,
        aiDelta: Int = 0,
        visionDelta: Int = 0,
        visualDelta: Int = 0
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            path = docRef.path
            val today = todayIso()
            val sameDay = currentProfile?.lastUsageDate == today
            val nextAi = ((if (sameDay) currentProfile?.aiCallsToday ?: 0 else 0) + aiDelta).coerceIn(0, 10000)
            val nextVision = ((if (sameDay) currentProfile?.visionCallsToday ?: 0 else 0) + visionDelta).coerceIn(0, 10000)
            val nextVisual = ((if (sameDay) currentProfile?.visualCallsToday ?: 0 else 0) + visualDelta).coerceIn(0, 10000)
            docRef.update(
                mapOf(
                    "aiCallsToday" to nextAi,
                    "visionCallsToday" to nextVision,
                    "visualCallsToday" to nextVisual,
                    "lastUsageDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 2. CONVERSATIONS & MESSAGES ---

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations"
        emitAll(
            userDoc(uid).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Conversation::class.java, estimate) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            userDoc(uid).collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, estimate) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createConversation(
        title: String,
        module: ChatModule,
        bioDomain: String,
        depthLevel: DepthLevel,
        answerMode: AnswerMode,
        firstPreview: String
    ): Result<String> {
        var path = "users/unauthenticated/conversations"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("conversations").document()
            path = docRef.path
            val safeTitle = title.trim().ifEmpty { "การสนทนาใหม่" }.take(160)
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "module" to module.name,
                "bioDomain" to bioDomain.take(60),
                "depthLevel" to depthLevel.name,
                "answerMode" to answerMode.name,
                "lastMessagePreview" to firstPreview.trim().take(300),
                "messageCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(
        conversationId: String,
        role: String,
        text: String,
        answerMode: AnswerMode,
        depthLevel: DepthLevel,
        attachedImageAnalyzed: Boolean = false,
        visualType: VisualType = VisualType.NONE,
        visualTitle: String? = null,
        visualSubtitle: String? = null,
        visualNodes: List<VisualNode> = emptyList(),
        visualLinks: List<VisualLink> = emptyList(),
        visualMetrics: List<VisualMetric> = emptyList(),
        citations: List<ResearchCitation> = emptyList()
    ): Result<String> {
        var path = "users/unauthenticated/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path
            val safeText = text.trim().ifEmpty { "..." }.take(20000)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "role" to role,
                "text" to safeText,
                "answerMode" to answerMode.name,
                "depthLevel" to depthLevel.name,
                "attachedImageAnalyzed" to attachedImageAnalyzed,
                "visualType" to visualType.name,
                "visualTitle" to visualTitle?.take(180),
                "visualSubtitle" to visualSubtitle?.take(400),
                "visualNodes" to visualNodes.take(25).map {
                    mapOf("id" to it.id, "label" to it.label, "detail" to it.detail, "group" to it.group)
                },
                "visualLinks" to visualLinks.take(40).map {
                    mapOf("from" to it.from, "to" to it.to, "label" to it.label)
                },
                "visualMetrics" to visualMetrics.take(20).map {
                    mapOf("label" to it.label, "value" to it.value, "unit" to it.unit)
                },
                "citations" to citations.take(10).map { it.toFirestoreMap() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(payload).await()
            convRef.update(
                mapOf(
                    "lastMessagePreview" to safeText.take(300),
                    "messageCount" to FieldValue.increment(1),
                    "depthLevel" to depthLevel.name,
                    "answerMode" to answerMode.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun attachVisualToMessage(
        conversationId: String,
        messageId: String,
        visualType: VisualType,
        visualTitle: String,
        visualSubtitle: String,
        nodes: List<VisualNode>,
        links: List<VisualLink>,
        metrics: List<VisualMetric>
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val msgRef = userDoc(uid).collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
            path = msgRef.path
            msgRef.update(
                mapOf(
                    "visualType" to visualType.name,
                    "visualTitle" to visualTitle.take(180),
                    "visualSubtitle" to visualSubtitle.take(400),
                    "visualNodes" to nodes.take(25).map {
                        mapOf("id" to it.id, "label" to it.label, "detail" to it.detail, "group" to it.group)
                    },
                    "visualLinks" to links.take(40).map {
                        mapOf("from" to it.from, "to" to it.to, "label" to it.label)
                    },
                    "visualMetrics" to metrics.take(20).map {
                        mapOf("label" to it.label, "value" to it.value, "unit" to it.unit)
                    }
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun attachCitationsToMessage(
        conversationId: String,
        messageId: String,
        citations: List<ResearchCitation>
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val msgRef = userDoc(uid).collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
            path = msgRef.path
            msgRef.update(
                mapOf("citations" to citations.take(10).map { it.toFirestoreMap() })
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun ResearchCitation.toFirestoreMap(): Map<String, Any> = mapOf(
        "index" to index,
        "title" to title.take(300),
        "authors" to authors.take(200),
        "journal" to journal.take(150),
        "year" to year,
        "doi" to doi.take(120),
        "url" to url.take(400),
        "source" to source.take(40)
    )

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            path = convRef.path
            val msgs = convRef.collection("messages").get().await()
            for (doc in msgs.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 3. AI TEACHING STUDIO LESSONS ---

    fun observeLessons(): Flow<List<TeachingLesson>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/lessons"
        emitAll(
            userDoc(uid).collection("lessons")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(TeachingLesson::class.java, estimate) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createLesson(
        topic: String,
        subject: String,
        depthLevel: DepthLevel,
        steps: List<LessonStep>,
        summary: String
    ): Result<String> {
        var path = "users/unauthenticated/lessons"
        return try {
            val uid = requireUserId()
            require(steps.isNotEmpty()) { "Lesson must have at least one step" }
            val docRef = userDoc(uid).collection("lessons").document()
            path = docRef.path
            val boundedSteps = steps.take(30)
            val payload = mapOf(
                "userId" to uid,
                "topic" to topic.trim().ifEmpty { "บทเรียนใหม่" }.take(160),
                "subject" to subject.trim().ifEmpty { "ทั่วไป" }.take(80),
                "depthLevel" to depthLevel.name,
                "currentStepIndex" to 0,
                "totalSteps" to boundedSteps.size,
                "completed" to false,
                "summary" to summary.take(5000),
                "steps" to boundedSteps.map {
                    mapOf(
                        "title" to it.title,
                        "explanation" to it.explanation,
                        "analogy" to it.analogy,
                        "checkQuestion" to it.checkQuestion,
                        "completed" to it.completed
                    )
                },
                "sideQuestions" to emptyList<Map<String, Any>>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLessonProgress(
        lessonId: String,
        currentStepIndex: Int,
        completed: Boolean,
        steps: List<LessonStep>,
        sideQuestions: List<SideQuestion>,
        summary: String
    ): Result<Unit> {
        var path = "users/unauthenticated/lessons/$lessonId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("lessons").document(lessonId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "currentStepIndex" to currentStepIndex.coerceIn(0, 50),
                    "completed" to completed,
                    "summary" to summary.take(5000),
                    "steps" to steps.take(30).map {
                        mapOf(
                            "title" to it.title,
                            "explanation" to it.explanation,
                            "analogy" to it.analogy,
                            "checkQuestion" to it.checkQuestion,
                            "completed" to it.completed
                        )
                    },
                    "sideQuestions" to sideQuestions.take(50).map {
                        mapOf(
                            "stepIndex" to it.stepIndex,
                            "question" to it.question,
                            "answer" to it.answer
                        )
                    },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(lessonId: String): Result<Unit> {
        var path = "users/unauthenticated/lessons/$lessonId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("lessons").document(lessonId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 4. MY LEARNING MEMORY ---

    fun observeMemories(): Flow<List<LearningMemory>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/memories"
        emitAll(
            userDoc(uid).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(LearningMemory::class.java, estimate) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addMemory(
        layer: MemoryLayer,
        category: String,
        title: String,
        content: String,
        needsReview: Boolean,
        sourceConversationId: String = ""
    ): Result<String> {
        var path = "users/unauthenticated/memories"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("memories").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "layer" to layer.name,
                "category" to category.trim().ifEmpty { "ทั่วไป" }.take(60),
                "title" to title.trim().ifEmpty { "บันทึกการเรียนรู้" }.take(140),
                "content" to content.trim().ifEmpty { "-" }.take(2000),
                "needsReview" to needsReview,
                "sourceConversationId" to sourceConversationId.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        memoryId: String,
        layer: MemoryLayer,
        category: String,
        title: String,
        content: String,
        needsReview: Boolean
    ): Result<Unit> {
        var path = "users/unauthenticated/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("memories").document(memoryId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "layer" to layer.name,
                    "category" to category.trim().ifEmpty { "ทั่วไป" }.take(60),
                    "title" to title.trim().ifEmpty { "บันทึกการเรียนรู้" }.take(140),
                    "content" to content.trim().ifEmpty { "-" }.take(2000),
                    "needsReview" to needsReview,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/unauthenticated/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("memories").document(memoryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 5. SMART STUDY PLANNER ---

    fun observeStudyPlans(): Flow<List<StudyPlan>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/study_plans"
        emitAll(
            userDoc(uid).collection("study_plans")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(StudyPlan::class.java, estimate) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createStudyPlan(
        title: String,
        goal: String,
        subject: String,
        totalDays: Int,
        targetDate: String,
        items: List<StudyPlanItem>
    ): Result<String> {
        var path = "users/unauthenticated/study_plans"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("study_plans").document()
            path = docRef.path
            val bounded = items.take(60)
            val progress = computeProgressPercent(bounded)
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifEmpty { "แผนการเรียนใหม่" }.take(140),
                "goal" to goal.trim().ifEmpty { "เรียนรู้ตามเป้าหมาย" }.take(300),
                "subject" to subject.trim().ifEmpty { "ทั่วไป" }.take(80),
                "totalDays" to totalDays.coerceIn(1, 365),
                "targetDate" to targetDate.take(30),
                "items" to bounded.map { it.toFirestoreMap() },
                "progressPercent" to progress,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudyPlanItems(
        planId: String,
        items: List<StudyPlanItem>,
        totalDays: Int? = null
    ): Result<Unit> {
        var path = "users/unauthenticated/study_plans/$planId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("study_plans").document(planId)
            path = docRef.path
            val bounded = items.take(60)
            val updates = mutableMapOf<String, Any>(
                "items" to bounded.map { it.toFirestoreMap() },
                "progressPercent" to computeProgressPercent(bounded),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            totalDays?.let { updates["totalDays"] = it.coerceIn(1, 365) }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyPlan(planId: String): Result<Unit> {
        var path = "users/unauthenticated/study_plans/$planId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("study_plans").document(planId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun computeProgressPercent(items: List<StudyPlanItem>): Int {
        if (items.isEmpty()) return 0
        return ((items.count { it.done } * 100) / items.size).coerceIn(0, 100)
    }

    private fun StudyPlanItem.toFirestoreMap(): Map<String, Any> = mapOf(
        "itemId" to itemId,
        "dayNumber" to dayNumber,
        "title" to title,
        "subtopics" to subtopics,
        "estimatedMinutes" to estimatedMinutes,
        "priority" to priority,
        "done" to done,
        "scheduledInTimetable" to scheduledInTimetable
    )

    // --- 6. SMART TIMETABLE ---

    fun observeSchedules(): Flow<List<ScheduleItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/schedules"
        emitAll(
            userDoc(uid).collection("schedules")
                .orderBy("dateIso", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ScheduleItem::class.java, estimate) }
                .handleStreamErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addScheduleItem(
        title: String,
        category: ScheduleCategory,
        dateIso: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        notes: String,
        reminderEnabled: Boolean,
        linkedPlanId: String = "",
        linkedPlanItemId: String = ""
    ): Result<String> {
        var path = "users/unauthenticated/schedules"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("schedules").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifEmpty { "กิจกรรมใหม่" }.take(140),
                "category" to category.name,
                "dateIso" to dateIso.ifBlank { todayIso() }.take(20),
                "dayOfWeek" to dayOfWeek.coerceIn(1, 7),
                "startTime" to startTime.ifBlank { "09:00" }.take(10),
                "endTime" to endTime.ifBlank { "10:00" }.take(10),
                "notes" to notes.trim().take(500),
                "reminderEnabled" to reminderEnabled,
                "linkedPlanId" to linkedPlanId.take(128),
                "linkedPlanItemId" to linkedPlanItemId.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateScheduleItem(
        scheduleId: String,
        title: String,
        category: ScheduleCategory,
        dateIso: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        notes: String,
        reminderEnabled: Boolean,
        linkedPlanId: String,
        linkedPlanItemId: String
    ): Result<Unit> {
        var path = "users/unauthenticated/schedules/$scheduleId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("schedules").document(scheduleId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "title" to title.trim().ifEmpty { "กิจกรรม" }.take(140),
                    "category" to category.name,
                    "dateIso" to dateIso.ifBlank { todayIso() }.take(20),
                    "dayOfWeek" to dayOfWeek.coerceIn(1, 7),
                    "startTime" to startTime.ifBlank { "09:00" }.take(10),
                    "endTime" to endTime.ifBlank { "10:00" }.take(10),
                    "notes" to notes.trim().take(500),
                    "reminderEnabled" to reminderEnabled,
                    "linkedPlanId" to linkedPlanId.take(128),
                    "linkedPlanItemId" to linkedPlanItemId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteScheduleItem(scheduleId: String): Result<Unit> {
        var path = "users/unauthenticated/schedules/$scheduleId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("schedules").document(scheduleId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 7. PRIVACY: EXPORT & DELETE ALL USER DATA ---

    suspend fun exportAllUserDataJson(): Result<String> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val root = userDoc(uid)
            path = root.path
            val profile = root.get().await().data ?: emptyMap<String, Any>()
            val memories = root.collection("memories").get().await().documents.map { it.data ?: emptyMap() }
            val plans = root.collection("study_plans").get().await().documents.map { it.data ?: emptyMap() }
            val schedules = root.collection("schedules").get().await().documents.map { it.data ?: emptyMap() }
            val lessons = root.collection("lessons").get().await().documents.map { it.data ?: emptyMap() }
            val conversations = root.collection("conversations").get().await().documents.map { it.data ?: emptyMap() }

            val export = JSONObject().apply {
                put("exportedAt", todayIso())
                put("app", "AreWarin AI")
                put("profile", JSONObject(profile.mapValues { it.value.toString() }))
                put("conversationsCount", conversations.size)
                put("lessonsCount", lessons.size)
                put("memories", JSONArray(memories.map { JSONObject(it.mapValues { kv -> kv.value.toString() }) }))
                put("studyPlans", JSONArray(plans.map { JSONObject(it.mapValues { kv -> kv.value.toString() }) }))
                put("schedules", JSONArray(schedules.map { JSONObject(it.mapValues { kv -> kv.value.toString() }) }))
            }
            Result.success(export.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val root = userDoc(uid)
            path = root.path
            val convDocs = root.collection("conversations").get().await().documents
            for (conv in convDocs) {
                val msgs = conv.reference.collection("messages").get().await().documents
                for (m in msgs) m.reference.delete().await()
                conv.reference.delete().await()
            }
            for (col in listOf("lessons", "memories", "study_plans", "schedules")) {
                val docs = root.collection(col).get().await().documents
                for (d in docs) d.reference.delete().await()
            }
            root.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
