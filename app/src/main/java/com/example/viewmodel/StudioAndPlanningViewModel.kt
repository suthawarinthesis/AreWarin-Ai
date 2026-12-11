package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AreWarinAiRouter
import com.example.data.AreWarinRepository
import com.example.model.DepthLevel
import com.example.model.LearningMemory
import com.example.model.ScheduleCategory
import com.example.model.ScheduleItem
import com.example.model.SideQuestion
import com.example.model.StudyPlan
import com.example.model.StudyPlanItem
import com.example.model.TeachingLesson
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val STUDIO_TAG = "StudioPlanningVM"

class StudioAndPlanningViewModel(
    private val repository: AreWarinRepository,
    private val aiRouter: AreWarinAiRouter
) : ViewModel() {

    val lessonsState: StateFlow<DataLoadState<List<TeachingLesson>>> = repository.observeLessons()
        .map<List<TeachingLesson>, DataLoadState<List<TeachingLesson>>> { DataLoadState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(DataLoadState.Error((fsErr ?: error).localizedMessage ?: "โหลดบทเรียนไม่สำเร็จ"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataLoadState.Loading)

    val studyPlansState: StateFlow<DataLoadState<List<StudyPlan>>> = repository.observeStudyPlans()
        .map<List<StudyPlan>, DataLoadState<List<StudyPlan>>> { DataLoadState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(DataLoadState.Error((fsErr ?: error).localizedMessage ?: "โหลดแผนการเรียนไม่สำเร็จ"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataLoadState.Loading)

    val schedulesState: StateFlow<DataLoadState<List<ScheduleItem>>> = repository.observeSchedules()
        .map<List<ScheduleItem>, DataLoadState<List<ScheduleItem>>> { DataLoadState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(DataLoadState.Error((fsErr ?: error).localizedMessage ?: "โหลดตารางเวลาไม่สำเร็จ"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataLoadState.Loading)

    private val _activeLessonId = MutableStateFlow<String?>(null)
    val activeLessonId: StateFlow<String?> = _activeLessonId.asStateFlow()

    private val _isCreatingLesson = MutableStateFlow(false)
    val isCreatingLesson: StateFlow<Boolean> = _isCreatingLesson.asStateFlow()

    private val _isAnsweringSideQuestion = MutableStateFlow(false)
    val isAnsweringSideQuestion: StateFlow<Boolean> = _isAnsweringSideQuestion.asStateFlow()

    private val _isGeneratingPlan = MutableStateFlow(false)
    val isGeneratingPlan: StateFlow<Boolean> = _isGeneratingPlan.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    // --- AI TEACHING STUDIO ---

    fun openLesson(lessonId: String?) {
        _activeLessonId.value = lessonId
    }

    fun createTeachingLesson(
        topicPrompt: String,
        depthLevel: DepthLevel,
        memories: List<LearningMemory>,
        memoryEnabled: Boolean,
        profile: UserProfile?
    ) {
        val clean = topicPrompt.trim()
        if (clean.isEmpty() || _isCreatingLesson.value) return
        viewModelScope.launch {
            _isCreatingLesson.value = true
            _errorMessage.value = null
            try {
                val draft = aiRouter.generateTeachingLesson(
                    requestPrompt = clean,
                    depthLevel = depthLevel,
                    memories = memories,
                    memoryEnabled = memoryEnabled,
                    learnerNickname = profile?.preferredCallName().orEmpty()
                )
                val createdId = repository.createLesson(
                    topic = draft.topic,
                    subject = draft.subject,
                    depthLevel = depthLevel,
                    steps = draft.steps,
                    summary = draft.summary
                ).getOrThrow()
                repository.recordUsage(profile, aiDelta = 1)
                _activeLessonId.value = createdId
                _statusMessage.value = "สร้างห้องเรียน \"${draft.topic}\" เรียบร้อยแล้ว"
            } catch (e: TimeoutCancellationException) {
                _errorMessage.value = "สร้างบทเรียนใช้เวลานานเกินกำหนด กรุณาลองอีกครั้ง"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDIO_TAG, "Create lesson failed", e)
                _errorMessage.value = e.localizedMessage ?: "ไม่สามารถสร้างบทเรียนได้"
            } finally {
                _isCreatingLesson.value = false
            }
        }
    }

    fun navigateLessonStep(lesson: TeachingLesson, targetIndex: Int) {
        if (lesson.steps.isEmpty()) return
        val clamped = targetIndex.coerceIn(0, lesson.steps.lastIndex)
        val updatedSteps = lesson.steps.mapIndexed { idx, step ->
            if (idx < clamped) step.copy(completed = true) else step
        }
        val reachedEnd = clamped == lesson.steps.lastIndex && lesson.completed
        viewModelScope.launch {
            repository.updateLessonProgress(
                lessonId = lesson.id,
                currentStepIndex = clamped,
                completed = reachedEnd,
                steps = updatedSteps,
                sideQuestions = lesson.sideQuestions,
                summary = lesson.summary
            ).onFailure {
                _errorMessage.value = it.localizedMessage ?: "บันทึกความคืบหน้าบทเรียนไม่สำเร็จ"
            }
        }
    }

    fun markLessonCompleted(lesson: TeachingLesson) {
        val doneSteps = lesson.steps.map { it.copy(completed = true) }
        viewModelScope.launch {
            repository.updateLessonProgress(
                lessonId = lesson.id,
                currentStepIndex = (lesson.steps.lastIndex).coerceAtLeast(0),
                completed = true,
                steps = doneSteps,
                sideQuestions = lesson.sideQuestions,
                summary = lesson.summary
            ).onSuccess {
                _statusMessage.value = "เรียนจบครบทุกขั้นตอนและบันทึกสรุปแล้ว!"
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "บันทึกสถานะเรียนจบไม่สำเร็จ"
            }
        }
    }

    fun askLessonSideQuestion(
        lesson: TeachingLesson,
        question: String,
        profile: UserProfile?
    ) {
        val clean = question.trim()
        if (clean.isEmpty() || _isAnsweringSideQuestion.value) return
        val currentStep = lesson.steps.getOrNull(lesson.currentStepIndex) ?: return
        viewModelScope.launch {
            _isAnsweringSideQuestion.value = true
            _errorMessage.value = null
            try {
                val answer = aiRouter.answerLessonInterruption(
                    lessonTopic = lesson.topic,
                    stepTitle = currentStep.title,
                    stepExplanation = currentStep.explanation,
                    depthLevel = DepthLevel.fromName(lesson.depthLevel),
                    learnerQuestion = clean,
                    learnerNickname = profile?.preferredCallName().orEmpty()
                )
                val updatedQuestions = lesson.sideQuestions + SideQuestion(
                    stepIndex = lesson.currentStepIndex,
                    question = clean,
                    answer = answer
                )
                repository.updateLessonProgress(
                    lessonId = lesson.id,
                    currentStepIndex = lesson.currentStepIndex,
                    completed = lesson.completed,
                    steps = lesson.steps,
                    sideQuestions = updatedQuestions,
                    summary = lesson.summary
                ).getOrThrow()
                repository.recordUsage(profile, aiDelta = 1)
            } catch (e: TimeoutCancellationException) {
                _errorMessage.value = "ตอบคำถามแทรกช้าเกินกำหนด กรุณาลองใหม่"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDIO_TAG, "Side question failed", e)
                _errorMessage.value = e.localizedMessage ?: "ไม่สามารถตอบคำถามแทรกได้"
            } finally {
                _isAnsweringSideQuestion.value = false
            }
        }
    }

    fun deleteLesson(lessonId: String) {
        viewModelScope.launch {
            if (_activeLessonId.value == lessonId) _activeLessonId.value = null
            repository.deleteLesson(lessonId).onFailure {
                _errorMessage.value = it.localizedMessage ?: "ลบบทเรียนไม่สำเร็จ"
            }
        }
    }

    // --- SMART STUDY PLANNER ---

    fun generateStudyPlanWithAi(
        naturalLanguageGoal: String,
        depthLevel: DepthLevel,
        profile: UserProfile?
    ) {
        val clean = naturalLanguageGoal.trim()
        if (clean.isEmpty() || _isGeneratingPlan.value) return
        viewModelScope.launch {
            _isGeneratingPlan.value = true
            _errorMessage.value = null
            try {
                val draft = aiRouter.generateStudyPlan(
                    naturalLanguageGoal = clean,
                    depthLevel = depthLevel,
                    learnerNickname = profile?.preferredCallName().orEmpty()
                )
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, draft.totalDays) }
                val targetIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                repository.createStudyPlan(
                    title = draft.title,
                    goal = draft.goal,
                    subject = draft.subject,
                    totalDays = draft.totalDays,
                    targetDate = targetIso,
                    items = draft.items
                ).getOrThrow()
                repository.recordUsage(profile, aiDelta = 1)
                _statusMessage.value = "สร้างแผน \"${draft.title}\" (${draft.items.size} หัวข้อ) แล้ว"
            } catch (e: TimeoutCancellationException) {
                _errorMessage.value = "การสร้างแผนการเรียนใช้เวลานานเกินกำหนด กรุณาลองอีกครั้ง"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(STUDIO_TAG, "Generate study plan failed", e)
                _errorMessage.value = e.localizedMessage ?: "ไม่สามารถสร้างแผนการเรียนได้"
            } finally {
                _isGeneratingPlan.value = false
            }
        }
    }

    fun toggleStudyPlanItem(plan: StudyPlan, itemId: String) {
        val updated = plan.items.map { item ->
            if (item.itemId == itemId) item.copy(done = !item.done) else item
        }
        viewModelScope.launch {
            repository.updateStudyPlanItems(plan.id, updated).onFailure {
                _errorMessage.value = it.localizedMessage ?: "อัปเดตสถานะหัวข้อไม่สำเร็จ"
            }
        }
    }

    /**
     * Auto-Rebalance unfinished items across remaining days starting from Day 1 today
     * when the learner falls behind schedule.
     */
    fun autoRebalancePlan(plan: StudyPlan) {
        val doneItems = plan.items.filter { it.done }
        val remaining = plan.items.filter { !it.done }
        if (remaining.isEmpty()) {
            _statusMessage.value = "ทุกหัวข้อในแผนนี้เสร็จสมบูรณ์แล้ว!"
            return
        }
        val remainingDays = maxOf(1, (plan.totalDays - doneItems.size.coerceAtMost(plan.totalDays - 1)))
        val rebalanced = remaining.mapIndexed { idx, item ->
            val newDay = ((idx * remainingDays) / remaining.size) + 1
            item.copy(dayNumber = newDay.coerceIn(1, plan.totalDays))
        }
        val combined = doneItems + rebalanced
        viewModelScope.launch {
            repository.updateStudyPlanItems(plan.id, combined)
                .onSuccess {
                    _statusMessage.value = "ปรับกระจายหัวข้อที่ค้าง ${remaining.size} รายการใหม่เรียบร้อยแล้ว"
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "ปรับแผนอัตโนมัติไม่สำเร็จ"
                }
        }
    }

    /**
     * Links Study Planner (WHAT to study) directly to Smart Timetable (WHEN to study).
     */
    fun schedulePlanItemToTimetable(
        plan: StudyPlan,
        item: StudyPlanItem,
        startTime: String = "19:00"
    ) {
        viewModelScope.launch {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, (item.dayNumber - 1).coerceAtLeast(0))
            }
            val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
            val calDow = cal.get(Calendar.DAY_OF_WEEK)
            val isoDow = if (calDow == Calendar.SUNDAY) 7 else calDow - 1
            val endTime = computeEndTime(startTime, item.estimatedMinutes)

            val res = repository.addScheduleItem(
                title = "${plan.subject}: ${item.title}".take(140),
                category = ScheduleCategory.STUDY,
                dateIso = dateIso,
                dayOfWeek = isoDow,
                startTime = startTime,
                endTime = endTime,
                notes = "จากแผน ${plan.title} • ${item.subtopics}".take(500),
                reminderEnabled = true,
                linkedPlanId = plan.id,
                linkedPlanItemId = item.itemId
            )
            res.onSuccess {
                val updatedItems = plan.items.map {
                    if (it.itemId == item.itemId) it.copy(scheduledInTimetable = true) else it
                }
                repository.updateStudyPlanItems(plan.id, updatedItems)
                _statusMessage.value = "จัด \"${item.title}\" ลงตารางเวลาวันที่ $dateIso ($startTime-$endTime) แล้ว"
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "ส่งเข้าตารางเวลาไม่สำเร็จ"
            }
        }
    }

    fun deleteStudyPlan(planId: String) {
        viewModelScope.launch {
            repository.deleteStudyPlan(planId).onFailure {
                _errorMessage.value = it.localizedMessage ?: "ลบแผนการเรียนไม่สำเร็จ"
            }
        }
    }

    // --- SMART TIMETABLE CRUD ---

    fun addOrUpdateSchedule(
        editingId: String?,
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
    ) {
        viewModelScope.launch {
            val result = if (editingId.isNullOrBlank()) {
                repository.addScheduleItem(
                    title, category, dateIso, dayOfWeek, startTime, endTime,
                    notes, reminderEnabled, linkedPlanId, linkedPlanItemId
                ).map { Unit }
            } else {
                repository.updateScheduleItem(
                    editingId, title, category, dateIso, dayOfWeek, startTime, endTime,
                    notes, reminderEnabled, linkedPlanId, linkedPlanItemId
                )
            }
            result.onSuccess {
                _statusMessage.value = if (editingId == null) "เพิ่มตารางเวลาแล้ว" else "แก้ไขตารางเวลาแล้ว"
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "บันทึกตารางเวลาไม่สำเร็จ"
            }
        }
    }

    fun toggleScheduleReminder(item: ScheduleItem) {
        addOrUpdateSchedule(
            editingId = item.id,
            title = item.title,
            category = item.categoryEnum(),
            dateIso = item.dateIso,
            dayOfWeek = item.dayOfWeek,
            startTime = item.startTime,
            endTime = item.endTime,
            notes = item.notes,
            reminderEnabled = !item.reminderEnabled,
            linkedPlanId = item.linkedPlanId,
            linkedPlanItemId = item.linkedPlanItemId
        )
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            repository.deleteScheduleItem(scheduleId).onFailure {
                _errorMessage.value = it.localizedMessage ?: "ลบตารางเวลาไม่สำเร็จ"
            }
        }
    }

    private fun computeEndTime(startTime: String, durationMinutes: Int): String {
        val parts = startTime.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 19
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val total = (h * 60 + m + durationMinutes) % (24 * 60)
        return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
    }

    companion object {
        fun factory(
            repository: AreWarinRepository,
            aiRouter: AreWarinAiRouter
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { StudioAndPlanningViewModel(repository, aiRouter) }
        }
    }
}
