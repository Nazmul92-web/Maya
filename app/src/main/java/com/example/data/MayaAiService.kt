package com.example.data

import android.util.Log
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
import kotlinx.coroutines.withTimeout

private const val TAG = "MayaAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_TURNS = 24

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

class MayaAiService {

    private var cachedPrompt: String? = null
    private var cachedPrimary: GenerativeModel? = null
    private var cachedFallback: GenerativeModel? = null

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            temperature = 0.85f
        },
        systemInstruction = content { text(systemPrompt) },
    )

    private fun modelsFor(systemPrompt: String): Pair<GenerativeModel, GenerativeModel> {
        val currentPrimary = cachedPrimary
        val currentFallback = cachedFallback
        if (cachedPrompt == systemPrompt && currentPrimary != null && currentFallback != null) {
            return currentPrimary to currentFallback
        }
        val primary = createModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)
        cachedPrompt = systemPrompt
        cachedPrimary = primary
        cachedFallback = fallback
        return primary to fallback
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildHistory(messages: List<ChatMessage>): List<Content> {
        val recent = messages
            .filter { (it.role == "user" || it.role == "model") && it.text.isNotBlank() }
            .takeLast(MAX_HISTORY_TURNS)

        // Gemini expects history to start with a user turn and strictly alternate roles
        val grouped = mutableListOf<Pair<String, StringBuilder>>()
        for (msg in recent) {
            if (grouped.isEmpty() && msg.role != "user") continue
            val last = grouped.lastOrNull()
            if (last != null && last.first == msg.role) {
                last.second.append("\n").append(msg.text.trim())
            } else {
                grouped.add(msg.role to StringBuilder(msg.text.trim()))
            }
        }
        // Drop trailing user turn because sendMessageStream sends the current user message
        if (grouped.lastOrNull()?.first == "user") {
            grouped.removeAt(grouped.lastIndex)
        }
        return grouped.map { (role, sb) -> content(role) { text(sb.toString()) } }
    }

    suspend fun streamReply(
        systemPrompt: String,
        priorMessages: List<ChatMessage>,
        userMessage: String,
        onChunk: (accumulated: String) -> Unit,
    ): String {
        val (primary, fallback) = modelsFor(systemPrompt)
        val history = buildHistory(priorMessages)

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }
}
