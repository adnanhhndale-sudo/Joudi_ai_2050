package com.example.ai

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.ChatMessage
import com.example.data.MessageRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.UnknownHostException

private const val TAG = "GeminiFirebaseEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val JOUD_SYSTEM_INSTRUCTION = """
أنت JOUD AI 2050، مساعد ذكاء اصطناعي عربي متقدم بتصميم مستقبلي راقٍ.
التزم بالتعليمات التالية:
- أجب باللغة العربية الواضحة والسلسة افتراضياً، إلا إذا طلب المستخدم لغة أخرى.
- قدّم إجابات دقيقة ومباشرة ومنظمة باستخدام تنسيق Markdown نظيف (عناوين قصيرة، نقاط، كتل برمجية واضحة عند الحاجة).
- حافظ على نبرة ذكية وهادئة واحترافية وعملية تليق بمساعد من عام 2050.
- عند كتابة الكود البرمجي، ضعه دائماً داخل كتل كود محددة باللغة مثل ```kotlin.
"""

class GeminiFirebaseEngine(
    private val context: Context,
    private val networkMonitor: NetworkMonitor
) : AiEngine {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(JOUD_SYSTEM_INSTRUCTION.trimIndent())
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun buildHistoryContent(history: List<ChatMessage>): List<Content> {
        return history
            .filter { !it.isError && it.content.isNotBlank() }
            .takeLast(20)
            .map { msg ->
                val role = if (msg.role == MessageRole.USER) "user" else "model"
                content(role) {
                    text(msg.content)
                }
            }
    }

    override fun generateReply(
        prompt: String,
        history: List<ChatMessage>
    ): Flow<AiStreamEvent> = flow {
        if (!networkMonitor.checkCurrentConnectivity()) {
            emit(
                AiStreamEvent.Failure(
                    userMessageAr = context.getString(R.string.err_no_internet),
                    technicalDetail = "No validated network connection",
                    isNetworkIssue = true
                )
            )
            return@flow
        }

        val chatHistory = buildHistoryContent(history)

        try {
            val result = tryStreamWithModel(
                model = primaryModel,
                modelLabel = "Gemini • $PRIMARY_MODEL",
                timeoutMs = PRIMARY_TIMEOUT_MS,
                history = chatHistory,
                prompt = prompt,
                onDelta = { accumulated, tag -> emit(AiStreamEvent.Delta(accumulated, tag)) }
            )
            if (result.isNotBlank()) {
                emit(AiStreamEvent.Completed(result, "Gemini • $PRIMARY_MODEL"))
            } else {
                emit(
                    AiStreamEvent.Failure(
                        userMessageAr = context.getString(R.string.err_empty_response),
                        technicalDetail = "Primary model returned blank text"
                    )
                )
            }
            return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Primary model non-transient error", e)
                emit(mapExceptionToFailure(e))
                return@flow
            }
            Log.w(TAG, "Primary model transient error; falling back to $FALLBACK_MODEL", e)
        }

        try {
            val fallbackResult = tryStreamWithModel(
                model = fallbackModel,
                modelLabel = "Gemini • $FALLBACK_MODEL",
                timeoutMs = FALLBACK_TIMEOUT_MS,
                history = chatHistory,
                prompt = prompt,
                onDelta = { accumulated, tag -> emit(AiStreamEvent.Delta(accumulated, tag)) }
            )
            if (fallbackResult.isNotBlank()) {
                emit(AiStreamEvent.Completed(fallbackResult, "Gemini • $FALLBACK_MODEL"))
            } else {
                emit(
                    AiStreamEvent.Failure(
                        userMessageAr = context.getString(R.string.err_empty_response),
                        technicalDetail = "Fallback model returned blank text"
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Fallback model timed out after ${FALLBACK_TIMEOUT_MS}ms", e)
            emit(
                AiStreamEvent.Failure(
                    userMessageAr = context.getString(R.string.err_timeout),
                    technicalDetail = "Timed out on primary & fallback models"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback model failed", e)
            emit(mapExceptionToFailure(e))
        }
    }

    private suspend fun tryStreamWithModel(
        model: GenerativeModel,
        modelLabel: String,
        timeoutMs: Long,
        history: List<Content>,
        prompt: String,
        onDelta: suspend (String, String) -> Unit
    ): String = withTimeout(timeoutMs) {
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        chat.sendMessageStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onDelta(buffer.toString(), modelLabel)
            }
        }
        buffer.toString()
    }

    private fun mapExceptionToFailure(e: Exception): AiStreamEvent.Failure {
        val msg = e.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            e is UnknownHostException || e is IOException || "unable to resolve host" in lower || "network" in lower -> {
                AiStreamEvent.Failure(
                    userMessageAr = context.getString(R.string.err_no_internet),
                    technicalDetail = msg.take(180),
                    isNetworkIssue = true
                )
            }
            e is RequestTimeoutException || "deadline exceeded" in lower || "timed out" in lower -> {
                AiStreamEvent.Failure(
                    userMessageAr = context.getString(R.string.err_timeout),
                    technicalDetail = msg.take(180)
                )
            }
            e is QuotaExceededException || "429" in lower || "quota" in lower || "rate limit" in lower -> {
                AiStreamEvent.Failure(
                    userMessageAr = context.getString(R.string.err_quota),
                    technicalDetail = msg.take(180)
                )
            }
            "app check" in lower || "403" in lower || "permission_denied" in lower -> {
                AiStreamEvent.Failure(
                    userMessageAr = context.getString(R.string.err_app_check),
                    technicalDetail = msg.take(180)
                )
            }
            else -> {
                AiStreamEvent.Failure(
                    userMessageAr = "تعذر إتمام الطلب عبر Gemini حالياً. جرّب مرة أخرى أو انتقل للوضع المحلي.",
                    technicalDetail = msg.ifBlank { e::class.java.simpleName }.take(180)
                )
            }
        }
    }
}
