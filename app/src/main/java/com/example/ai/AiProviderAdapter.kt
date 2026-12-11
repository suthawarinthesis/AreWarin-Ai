package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeout

private const val TAG = "AreWarinAiAdapter"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private const val MODEL_PRIMARY = "gemini-4-hydrogen"
private const val MODEL_FAST_FALLBACK = "gemini-3.5-flash-lite"
private const val MODEL_ILLUSTRATION = "gemini-nano-banana-2.1"
private const val MODEL_ILLUSTRATION_FALLBACK = "gemini-3.1-flash-lite-image"

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class AiTaskType {
    LEARNING,
    BIOLOGY,
    RESEARCH,
    VISION,
    VISUAL_DIAGRAM,
    STUDY_PLANNER,
    TEACHING_STUDIO,
    MEMORY_DISTILL,
    ILLUSTRATION
}

data class ProviderStatus(
    val providerName: String = "Firebase AI Logic (Gemini)",
    val activeModel: String = MODEL_PRIMARY,
    val stateLabelTh: String = "พร้อมใช้งาน",
    val usingFallback: Boolean = false,
    val hasIssue: Boolean = false,
    val lastMessage: String? = null
)

interface AiProviderAdapter {
    val status: StateFlow<ProviderStatus>

    suspend fun streamChat(
        taskType: AiTaskType,
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String,
        transientImage: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String

    suspend fun generateStructuredJson(
        taskType: AiTaskType,
        systemPrompt: String,
        userPrompt: String,
        schema: Schema,
        maxTokens: Int = 4096,
        fastOnly: Boolean = false
    ): String

    suspend fun generateScientificIllustration(prompt: String): Bitmap
}

class FirebaseGeminiAdapter : AiProviderAdapter {

    private val _status = MutableStateFlow(ProviderStatus())
    override val status: StateFlow<ProviderStatus> = _status.asStateFlow()

    private val illustrationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_ILLUSTRATION,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val illustrationFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_ILLUSTRATION_FALLBACK,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            _status.value = ProviderStatus(
                activeModel = MODEL_PRIMARY,
                stateLabelTh = "พร้อมใช้งาน",
                usingFallback = false,
                hasIssue = false
            )
            return result
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
            _status.value = ProviderStatus(
                activeModel = MODEL_FAST_FALLBACK,
                stateLabelTh = "สลับใช้โหมดสำรองอัตโนมัติ",
                usingFallback = true,
                hasIssue = false,
                lastMessage = "โมเดลหลักตอบช้า ระบบสลับไปโมเดลสำรองให้ทันที"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                _status.value = ProviderStatus(
                    activeModel = MODEL_PRIMARY,
                    stateLabelTh = "พบปัญหาการเชื่อมต่อ AI",
                    usingFallback = false,
                    hasIssue = true,
                    lastMessage = e.localizedMessage
                )
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; switching to fallback", e)
            _status.value = ProviderStatus(
                activeModel = MODEL_FAST_FALLBACK,
                stateLabelTh = "สลับใช้โหมดสำรองอัตโนมัติ",
                usingFallback = true,
                hasIssue = false,
                lastMessage = "ผู้ให้บริการหนาแน่น ระบบสลับไปโมเดลสำรอง"
            )
        }

        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _status.value = ProviderStatus(
                activeModel = MODEL_FAST_FALLBACK,
                stateLabelTh = "ผู้ให้บริการ AI ขัดข้องชั่วคราว",
                usingFallback = true,
                hasIssue = true,
                lastMessage = e.localizedMessage
            )
            throw e
        }
    }

    override suspend fun streamChat(
        taskType: AiTaskType,
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String,
        transientImage: Bitmap?,
        onChunk: (String) -> Unit
    ): String {
        val primary = buildTextModel(MODEL_PRIMARY, ThinkingLevel.LOW, systemPrompt)
        val fallback = buildTextModel(MODEL_FAST_FALLBACK, ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory: List<Content> = history.takeLast(12).map { (role, text) ->
            val geminiRole = if (role.equals("USER", ignoreCase = true)) "user" else "model"
            content(geminiRole) { text(text) }
        }

        val inputContent = content("user") {
            if (transientImage != null) {
                image(transientImage)
            }
            text(userMessage)
        }

        return runWithFailover(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    override suspend fun generateStructuredJson(
        taskType: AiTaskType,
        systemPrompt: String,
        userPrompt: String,
        schema: Schema,
        maxTokens: Int,
        fastOnly: Boolean
    ): String {
        val fallback = buildJsonModel(
            MODEL_FAST_FALLBACK,
            ThinkingLevel.MINIMAL,
            systemPrompt,
            schema,
            maxTokens
        )
        if (fastOnly) {
            return withTimeout(FALLBACK_TIMEOUT_MS) {
                val sb = StringBuilder()
                fallback.generateContentStream(userPrompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
        }
        val primary = buildJsonModel(
            MODEL_PRIMARY,
            ThinkingLevel.LOW,
            systemPrompt,
            schema,
            maxTokens
        )
        return runWithFailover(primary, fallback) { model ->
            val sb = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
    }

    override suspend fun generateScientificIllustration(prompt: String): Bitmap {
        suspend fun invokeImageModel(model: GenerativeModel): Bitmap {
            val response = model.generateContent(prompt)
            val parts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
            val directImage = parts.filterIsInstance<ImagePart>().firstOrNull()?.image
            if (directImage != null) return directImage
            val inlinePart = parts.filterIsInstance<InlineDataPart>()
                .firstOrNull { it.mimeType.startsWith("image/", ignoreCase = true) }
            if (inlinePart != null) {
                val decoded = BitmapFactory.decodeByteArray(inlinePart.inlineData, 0, inlinePart.inlineData.size)
                if (decoded != null) return decoded
            }
            throw IllegalStateException("โมเดลสร้างภาพไม่ได้ส่งภาพกลับมา กรุณาลองปรับคำอธิบายใหม่")
        }

        return try {
            withTimeout(IMAGE_TIMEOUT_MS) { invokeImageModel(illustrationModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary illustration model timed out; trying fast image fallback", e)
            withTimeout(IMAGE_TIMEOUT_MS) { invokeImageModel(illustrationFallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary illustration model transient failure; trying fast image fallback", e)
            withTimeout(IMAGE_TIMEOUT_MS) { invokeImageModel(illustrationFallbackModel) }
        }
    }
}
