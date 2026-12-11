package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AcademicPaper
import com.example.ai.AreWarinAiRouter
import com.example.ai.ProviderStatus
import com.example.data.AreWarinRepository
import com.example.model.AnswerMode
import com.example.model.BiologyDomain
import com.example.model.ChatMessage
import com.example.model.ChatModule
import com.example.model.Conversation
import com.example.model.DepthLevel
import com.example.model.LearningMemory
import com.example.model.MemoryLayer
import com.example.model.UserProfile
import com.example.model.VisualType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "CoreLearningVM"

sealed interface DataLoadState<out T> {
    data object Loading : DataLoadState<Nothing>
    data class Success<T>(val data: T) : DataLoadState<T>
    data class Error(val message: String) : DataLoadState<Nothing>
}

sealed interface IllustrationUiState {
    data object Idle : IllustrationUiState
    data class Loading(val topic: String) : IllustrationUiState
    data class Success(val topic: String, val bitmap: Bitmap) : IllustrationUiState
    data class Error(val topic: String, val message: String) : IllustrationUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class CoreLearningViewModel(
    private val repository: AreWarinRepository,
    private val aiRouter: AreWarinAiRouter
) : ViewModel() {

    val providerStatus: StateFlow<ProviderStatus> = aiRouter.providerStatus

    val profileState: StateFlow<DataLoadState<UserProfile?>> = repository.observeUserProfile()
        .map<UserProfile?, DataLoadState<UserProfile?>> { DataLoadState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(DataLoadState.Error((fsErr ?: error).localizedMessage ?: "ไม่สามารถโหลดโปรไฟล์ได้"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataLoadState.Loading)

    val conversationsState: StateFlow<DataLoadState<List<Conversation>>> = repository.observeConversations()
        .map<List<Conversation>, DataLoadState<List<Conversation>>> { DataLoadState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(DataLoadState.Error((fsErr ?: error).localizedMessage ?: "ไม่สามารถโหลดประวัติสนทนาได้"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataLoadState.Loading)

    val memoriesState: StateFlow<DataLoadState<List<LearningMemory>>> = repository.observeMemories()
        .map<List<LearningMemory>, DataLoadState<List<LearningMemory>>> { DataLoadState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(DataLoadState.Error((fsErr ?: error).localizedMessage ?: "ไม่สามารถโหลดความจำการเรียนรู้ได้"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataLoadState.Loading)

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(convId).catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                _bannerError.value = (fsErr ?: error).localizedMessage ?: "โหลดข้อความไม่สำเร็จ"
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedModule = MutableStateFlow(ChatModule.ASSISTANT)
    val selectedModule: StateFlow<ChatModule> = _selectedModule.asStateFlow()

    private val _selectedBioDomain = MutableStateFlow(BiologyDomain.CELL_BIOLOGY)
    val selectedBioDomain: StateFlow<BiologyDomain> = _selectedBioDomain.asStateFlow()

    private val _selectedDepth = MutableStateFlow(DepthLevel.UNIVERSITY)
    val selectedDepth: StateFlow<DepthLevel> = _selectedDepth.asStateFlow()

    private val _selectedAnswerMode = MutableStateFlow(AnswerMode.STEP_BY_STEP)
    val selectedAnswerMode: StateFlow<AnswerMode> = _selectedAnswerMode.asStateFlow()

    private val _citeResearchEnabled = MutableStateFlow(false)
    val citeResearchEnabled: StateFlow<Boolean> = _citeResearchEnabled.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _streamingStatusText = MutableStateFlow<String?>(null)
    val streamingStatusText: StateFlow<String?> = _streamingStatusText.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _generatingVisualForMsgId = MutableStateFlow<String?>(null)
    val generatingVisualForMsgId: StateFlow<String?> = _generatingVisualForMsgId.asStateFlow()

    private val _fetchingCitationsForMsgId = MutableStateFlow<String?>(null)
    val fetchingCitationsForMsgId: StateFlow<String?> = _fetchingCitationsForMsgId.asStateFlow()

    // Inline scientific illustrations cached per message ID in-session (plus tap-to-zoom dialog)
    private val _inlineIllustrations = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val inlineIllustrations: StateFlow<Map<String, Bitmap>> = _inlineIllustrations.asStateFlow()

    private val _generatingIllustrationForMsgId = MutableStateFlow<String?>(null)
    val generatingIllustrationForMsgId: StateFlow<String?> = _generatingIllustrationForMsgId.asStateFlow()

    private val _illustrationErrorsByMsgId = MutableStateFlow<Map<String, String>>(emptyMap())
    val illustrationErrorsByMsgId: StateFlow<Map<String, String>> = _illustrationErrorsByMsgId.asStateFlow()

    // Session-only transient URI preview for user-attached images (never saved to Firestore)
    private val _sessionAttachedImages = MutableStateFlow<Map<String, Uri>>(emptyMap())
    val sessionAttachedImages: StateFlow<Map<String, Uri>> = _sessionAttachedImages.asStateFlow()

    private val _illustrationState = MutableStateFlow<IllustrationUiState>(IllustrationUiState.Idle)
    val illustrationState: StateFlow<IllustrationUiState> = _illustrationState.asStateFlow()

    private val _bannerError = MutableStateFlow<String?>(null)
    val bannerError: StateFlow<String?> = _bannerError.asStateFlow()

    private val _bannerInfo = MutableStateFlow<String?>(null)
    val bannerInfo: StateFlow<String?> = _bannerInfo.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    init {
        viewModelScope.launch {
            val ensured = repository.ensureUserProfileExists()
            ensured.getOrNull()?.let { profile ->
                _selectedDepth.value = profile.depthEnum()
                _selectedAnswerMode.value = profile.answerModeEnum()
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun currentProfileOrNull(): UserProfile? =
        (profileState.value as? DataLoadState.Success)?.data

    fun currentMemoriesList(): List<LearningMemory> =
        (memoriesState.value as? DataLoadState.Success)?.data ?: emptyList()

    fun clearBanners() {
        _bannerError.value = null
        _bannerInfo.value = null
    }

    fun selectModule(module: ChatModule) {
        _selectedModule.value = module
        if (module == ChatModule.RESEARCH) {
            _citeResearchEnabled.value = true
        }
    }

    fun toggleCiteResearch(enabled: Boolean) {
        _citeResearchEnabled.value = enabled
    }

    fun selectBioDomain(domain: BiologyDomain) {
        _selectedBioDomain.value = domain
    }

    fun selectDepth(depth: DepthLevel) {
        _selectedDepth.value = depth
    }

    fun selectAnswerMode(mode: AnswerMode) {
        _selectedAnswerMode.value = mode
    }

    fun openConversation(conversation: Conversation) {
        _activeConversationId.value = conversation.id
        _selectedModule.value = conversation.moduleEnum()
        if (conversation.bioDomain.isNotBlank()) {
            _selectedBioDomain.value = conversation.bioDomainEnum()
        }
        _selectedDepth.value = conversation.depthEnum()
        _selectedAnswerMode.value = AnswerMode.fromName(conversation.answerMode)
        if (conversation.moduleEnum() == ChatModule.RESEARCH) {
            _citeResearchEnabled.value = true
        }
    }

    fun startNewConversation(module: ChatModule = _selectedModule.value) {
        _selectedModule.value = module
        if (module == ChatModule.RESEARCH) {
            _citeResearchEnabled.value = true
        }
        _activeConversationId.value = null
        _streamingReply.value = null
    }

    fun completeOnboarding(
        firstName: String,
        lastName: String,
        nickname: String,
        depth: DepthLevel,
        subjects: List<String>
    ) {
        viewModelScope.launch {
            _selectedDepth.value = depth
            val res = repository.completeOnboarding(
                firstName = firstName,
                lastName = lastName,
                nickname = nickname,
                depthLevel = depth,
                focusSubjects = subjects
            )
            res.onFailure {
                _bannerError.value = it.localizedMessage ?: "บันทึกข้อมูลเริ่มต้นไม่สำเร็จ"
            }
        }
    }

    fun updatePreferences(
        displayName: String? = null,
        firstName: String? = null,
        lastName: String? = null,
        nickname: String? = null,
        depth: DepthLevel? = null,
        answerMode: AnswerMode? = null,
        memoryEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            depth?.let { _selectedDepth.value = it }
            answerMode?.let { _selectedAnswerMode.value = it }
            val computedDisplay = if (firstName != null || lastName != null) {
                listOf(firstName.orEmpty().trim(), lastName.orEmpty().trim())
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { displayName }
            } else displayName

            val res = repository.updateUserPreferences(
                displayName = computedDisplay,
                firstName = firstName,
                lastName = lastName,
                nickname = nickname,
                depthLevel = depth,
                answerMode = answerMode,
                memoryEnabled = memoryEnabled
            )
            res.onSuccess {
                _bannerInfo.value = "บันทึกการตั้งค่าเรียบร้อยแล้ว"
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "อัปเดตการตั้งค่าไม่สำเร็จ"
            }
        }
    }

    fun sendChatMessage(
        context: Context,
        rawText: String,
        transientImageUri: Uri? = null,
        forceModule: ChatModule? = null
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() && transientImageUri == null) return
        if (_isSending.value) return

        val module = forceModule ?: _selectedModule.value
        _selectedModule.value = module
        val bioDomain = _selectedBioDomain.value
        val depth = _selectedDepth.value
        val mode = _selectedAnswerMode.value
        val profile = currentProfileOrNull()
        val memoryOn = profile?.memoryEnabled ?: true
        val memories = currentMemoriesList()
        val nickname = profile?.preferredCallName().orEmpty()
        val fullName = profile?.fullName().orEmpty()

        val shouldFetchPapers = _citeResearchEnabled.value ||
            module == ChatModule.RESEARCH ||
            mentionsResearchCitationIntent(trimmed)
        val shouldAutoIllustrate = mentionsImageRequestIntent(trimmed) && transientImageUri == null

        viewModelScope.launch {
            _isSending.value = true
            _bannerError.value = null
            _streamingReply.value = ""
            _streamingStatusText.value = if (shouldFetchPapers) {
                "กำลังค้นหางานวิจัยอ้างอิงจริงจาก OpenAlex & PubMed..."
            } else {
                "AreWarin AI กำลังเรียบเรียงคำตอบ..."
            }

            var transientBitmap: Bitmap? = null
            try {
                if (transientImageUri != null) {
                    transientBitmap = decodeTransientBitmap(context, transientImageUri)
                }
                val userPrompt = trimmed.ifEmpty {
                    "ช่วยวิเคราะห์ภาพโจทย์หรือแผนภาพนี้อย่างละเอียดตามระดับความลึกที่เลือก"
                }

                // 1. Ensure conversation exists
                val convId = _activeConversationId.value ?: run {
                    val created = repository.createConversation(
                        title = userPrompt.take(70),
                        module = module,
                        bioDomain = if (module == ChatModule.BIOLOGY) bioDomain.name else "",
                        depthLevel = depth,
                        answerMode = mode,
                        firstPreview = userPrompt
                    )
                    created.getOrElse { throw it }.also { _activeConversationId.value = it }
                }

                // Snapshot existing history before adding new message
                val historyPairs = activeMessages.value.map { it.role to it.text }

                // 2. Save user message (image is NEVER persisted to Firestore, only boolean flag + in-RAM session thumbnail)
                val userMsgId = repository.addChatMessage(
                    conversationId = convId,
                    role = "USER",
                    text = userPrompt,
                    answerMode = mode,
                    depthLevel = depth,
                    attachedImageAnalyzed = transientBitmap != null
                ).getOrThrow()

                if (transientImageUri != null) {
                    _sessionAttachedImages.value = _sessionAttachedImages.value + (userMsgId to transientImageUri)
                }

                // 3. Optionally fetch live verified peer-reviewed papers from OpenAlex & PubMed
                val verifiedPapers: List<AcademicPaper> = if (shouldFetchPapers) {
                    runCatching { aiRouter.fetchVerifiedResearchPapers(userPrompt, maxResults = 4) }
                        .onFailure { Log.w(TAG, "Research lookup skipped: ${it.message}") }
                        .getOrDefault(emptyList())
                } else emptyList()

                _streamingStatusText.value = if (verifiedPapers.isNotEmpty()) {
                    "พบงานวิจัยจริง ${verifiedPapers.size} ฉบับ กำลังเรียบเรียงคำตอบพร้อมอ้างอิง..."
                } else {
                    "AreWarin AI กำลังเรียบเรียงคำตอบ..."
                }

                // 4. Stream AI response via Router (gemini-4-hydrogen -> gemini-3.5-flash-lite failover)
                val fullReply = aiRouter.streamLearningReply(
                    module = module,
                    bioDomain = bioDomain,
                    depthLevel = depth,
                    answerMode = mode,
                    memories = memories,
                    memoryEnabled = memoryOn,
                    history = historyPairs,
                    userMessage = userPrompt,
                    transientImage = transientBitmap,
                    learnerNickname = nickname,
                    learnerFullName = fullName,
                    verifiedPapers = verifiedPapers,
                    onChunk = { partial -> _streamingReply.value = partial }
                )

                if (fullReply.isBlank()) {
                    _bannerError.value = "AI ไม่ได้ส่งข้อความตอบกลับ กรุณาลองใหม่อีกครั้ง"
                    return@launch
                }

                // 5. Persist AI response along with verified citations
                val assistantMsgId = repository.addChatMessage(
                    conversationId = convId,
                    role = "ASSISTANT",
                    text = fullReply,
                    answerMode = mode,
                    depthLevel = depth,
                    citations = verifiedPapers.map { it.toCitation() }
                ).getOrThrow()

                // 6. Update usage counter
                repository.recordUsage(
                    currentProfile = profile,
                    aiDelta = 1,
                    visionDelta = if (transientBitmap != null) 1 else 0
                )

                // 7. If user explicitly asked to draw/show an illustration, generate it inline automatically
                if (shouldAutoIllustrate) {
                    launch {
                        generateInlineIllustrationForMessage(
                            messageId = assistantMsgId,
                            topicPrompt = userPrompt
                        )
                    }
                }

                // 8. Distill durable learning memory in background if enabled
                if (memoryOn) {
                    launch {
                        runMemoryDistiller(userPrompt, fullReply, module, convId)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat generation timed out", e)
                _bannerError.value = "AI ใช้เวลานานเกินกำหนด กรุณาลองส่งคำถามใหม่อีกครั้ง"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _bannerError.value = e.localizedMessage ?: "เกิดข้อผิดพลาดในการเชื่อมต่อ AI"
            } finally {
                transientBitmap?.recycle()
                _streamingReply.value = null
                _streamingStatusText.value = null
                _isSending.value = false
            }
        }
    }

    private fun mentionsResearchCitationIntent(text: String): Boolean {
        val lower = text.lowercase()
        val triggers = listOf(
            "งานวิจัย", "อ้างอิง", "วารสาร", "เปเปอร์", "paper", "citation",
            "reference", "doi", "pubmed", "journal", "study", "วิจัย"
        )
        return triggers.any { it in lower }
    }

    private fun mentionsImageRequestIntent(text: String): Boolean {
        val lower = text.lowercase()
        val triggers = listOf(
            "วาดภาพ", "สร้างภาพ", "ขอภาพ", "ขอรูป", "แสดงภาพ", "ภาพประกอบ",
            "วาดรูป", "generate image", "draw ", "illustrat"
        )
        return triggers.any { it in lower }
    }

    private suspend fun runMemoryDistiller(
        userMessage: String,
        assistantReply: String,
        module: ChatModule,
        conversationId: String
    ) {
        try {
            val candidate = aiRouter.distillLearningMemory(userMessage, assistantReply, module)
            if (candidate.shouldSave && candidate.title.isNotBlank() && candidate.content.isNotBlank()) {
                repository.addMemory(
                    layer = candidate.layer,
                    category = candidate.category,
                    title = candidate.title,
                    content = candidate.content,
                    needsReview = candidate.needsReview,
                    sourceConversationId = conversationId
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Background memory distillation skipped: ${e.message}")
        }
    }

    fun fetchCitationsForMessage(message: ChatMessage) {
        val convId = _activeConversationId.value ?: return
        if (_fetchingCitationsForMsgId.value != null) return

        viewModelScope.launch {
            _fetchingCitationsForMsgId.value = message.id
            _bannerError.value = null
            try {
                val papers = aiRouter.fetchVerifiedResearchPapers(message.text.take(360), maxResults = 4)
                if (papers.isEmpty()) {
                    _bannerInfo.value = "ไม่พบงานวิจัยที่ตรงกับหัวข้อนี้อย่างชัดเจนในฐานข้อมูล OpenAlex/PubMed"
                } else {
                    repository.attachCitationsToMessage(
                        conversationId = convId,
                        messageId = message.id,
                        citations = papers.map { it.toCitation() }
                    ).getOrThrow()
                    _bannerInfo.value = "ดึงงานวิจัยอ้างอิงจริง ${papers.size} ฉบับเรียบร้อยแล้ว"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Fetch citations failed", e)
                _bannerError.value = e.localizedMessage ?: "ไม่สามารถค้นหางานวิจัยได้ในขณะนี้"
            } finally {
                _fetchingCitationsForMsgId.value = null
            }
        }
    }

    fun generateVisualForMessage(
        message: ChatMessage,
        preferredType: VisualType? = null
    ) {
        val convId = _activeConversationId.value ?: return
        if (_generatingVisualForMsgId.value != null) return

        viewModelScope.launch {
            _generatingVisualForMsgId.value = message.id
            _bannerError.value = null
            try {
                val spec = aiRouter.generateVisualDiagram(
                    topicOrAnswer = message.text,
                    depthLevel = DepthLevel.fromName(message.depthLevel),
                    preferredType = preferredType
                )
                repository.attachVisualToMessage(
                    conversationId = convId,
                    messageId = message.id,
                    visualType = spec.visualType,
                    visualTitle = spec.title,
                    visualSubtitle = spec.subtitle,
                    nodes = spec.nodes,
                    links = spec.links,
                    metrics = spec.metrics
                ).getOrThrow()
                repository.recordUsage(currentProfileOrNull(), visualDelta = 1)
            } catch (e: TimeoutCancellationException) {
                _bannerError.value = "การสร้างแผนภาพใช้เวลานานเกินกำหนด กรุณาลองอีกครั้ง"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Visual diagram generation failed", e)
                _bannerError.value = e.localizedMessage ?: "สร้างแผนภาพไม่สำเร็จ"
            } finally {
                _generatingVisualForMsgId.value = null
            }
        }
    }

    fun generateInlineIllustrationForMessage(
        messageId: String,
        topicPrompt: String
    ) {
        val cleanTopic = topicPrompt.replace("**", "").replace("#", "").trim().take(300)
        if (cleanTopic.isEmpty()) return
        if (_generatingIllustrationForMsgId.value == messageId) return

        viewModelScope.launch {
            _generatingIllustrationForMsgId.value = messageId
            _illustrationErrorsByMsgId.value = _illustrationErrorsByMsgId.value - messageId
            try {
                val bitmap = aiRouter.generateScientificIllustration(cleanTopic, _selectedDepth.value)
                _inlineIllustrations.value = _inlineIllustrations.value + (messageId to bitmap)
                repository.recordUsage(currentProfileOrNull(), visualDelta = 1)
            } catch (e: TimeoutCancellationException) {
                _illustrationErrorsByMsgId.value = _illustrationErrorsByMsgId.value + (
                    messageId to "การสร้างภาพประกอบ AI ใช้เวลาเกินกำหนด กรุณาลองแตะสร้างใหม่อีกครั้ง"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Inline scientific illustration failed", e)
                _illustrationErrorsByMsgId.value = _illustrationErrorsByMsgId.value + (
                    messageId to (e.localizedMessage
                        ?: "ไม่สามารถสร้างภาพประกอบ AI ได้ในขณะนี้ (อาจต้องตรวจสอบแผน Firebase Blaze หรือโควตา)")
                )
            } finally {
                if (_generatingIllustrationForMsgId.value == messageId) {
                    _generatingIllustrationForMsgId.value = null
                }
            }
        }
    }

    fun openIllustrationPreview(topic: String, bitmap: Bitmap) {
        _illustrationState.value = IllustrationUiState.Success(topic, bitmap)
    }

    fun generateAiIllustration(topic: String) {
        val cleanTopic = topic.replace("**", "").replace("#", "").trim().take(240)
        if (cleanTopic.isEmpty()) return
        viewModelScope.launch {
            _illustrationState.value = IllustrationUiState.Loading(cleanTopic)
            try {
                val bitmap = aiRouter.generateScientificIllustration(cleanTopic, _selectedDepth.value)
                _illustrationState.value = IllustrationUiState.Success(cleanTopic, bitmap)
                repository.recordUsage(currentProfileOrNull(), visualDelta = 1)
            } catch (e: TimeoutCancellationException) {
                _illustrationState.value = IllustrationUiState.Error(
                    cleanTopic,
                    "การสร้างภาพประกอบ AI ใช้เวลาเกิน 60 วินาที กรุณาลองใหม่อีกครั้ง"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scientific illustration failed", e)
                _illustrationState.value = IllustrationUiState.Error(
                    cleanTopic,
                    e.localizedMessage ?: "ไม่สามารถสร้างภาพประกอบ AI ได้ในขณะนี้ (อาจต้องเปิดใช้แผน Firebase Blaze หรือโควตาเต็ม)"
                )
            }
        }
    }

    fun dismissIllustration() {
        _illustrationState.value = IllustrationUiState.Idle
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                _activeConversationId.value = null
            }
            repository.deleteConversation(conversationId).onFailure {
                _bannerError.value = it.localizedMessage ?: "ลบบทสนทนาไม่สำเร็จ"
            }
        }
    }

    // --- Memory CRUD ---

    fun addManualMemory(
        layer: MemoryLayer,
        category: String,
        title: String,
        content: String,
        needsReview: Boolean
    ) {
        viewModelScope.launch {
            repository.addMemory(layer, category, title, content, needsReview)
                .onSuccess { _bannerInfo.value = "เพิ่มความจำการเรียนรู้แล้ว" }
                .onFailure { _bannerError.value = it.localizedMessage ?: "เพิ่มความจำไม่สำเร็จ" }
        }
    }

    fun updateMemory(
        memoryId: String,
        layer: MemoryLayer,
        category: String,
        title: String,
        content: String,
        needsReview: Boolean
    ) {
        viewModelScope.launch {
            repository.updateMemory(memoryId, layer, category, title, content, needsReview)
                .onSuccess { _bannerInfo.value = "อัปเดตความจำแล้ว" }
                .onFailure { _bannerError.value = it.localizedMessage ?: "แก้ไขความจำไม่สำเร็จ" }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
                .onFailure { _bannerError.value = it.localizedMessage ?: "ลบความจำไม่สำเร็จ" }
        }
    }

    // --- Privacy Export / Delete ---

    fun exportUserData() {
        viewModelScope.launch {
            repository.exportAllUserDataJson()
                .onSuccess { _exportedJson.value = it }
                .onFailure { _bannerError.value = it.localizedMessage ?: "ส่งออกข้อมูลไม่สำเร็จ" }
        }
    }

    fun clearExportPreview() {
        _exportedJson.value = null
    }

    fun deleteAllMyData(onCompleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllUserData()
                .onSuccess {
                    _activeConversationId.value = null
                    _bannerInfo.value = "ลบข้อมูลบัญชีทั้งหมดเรียบร้อยแล้ว"
                    onCompleted()
                }
                .onFailure {
                    _bannerError.value = it.localizedMessage ?: "ลบข้อมูลไม่สำเร็จ"
                }
        }
    }

    private suspend fun decodeTransientBitmap(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (maxDim / sampleSize > 1280) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode transient image", e)
                null
            }
        }

    companion object {
        fun factory(
            repository: AreWarinRepository,
            aiRouter: AreWarinAiRouter
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CoreLearningViewModel(repository, aiRouter) }
        }
    }
}
