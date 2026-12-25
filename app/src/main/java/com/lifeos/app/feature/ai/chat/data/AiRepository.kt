package com.lifeos.app.feature.ai.chat.data

import android.content.Context
import android.content.res.Configuration
import com.lifeos.app.BuildConfig
import com.lifeos.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import com.lifeos.app.core.data.SecurePreferences
import com.lifeos.app.feature.ai.data.AiApiService
import com.lifeos.app.feature.ai.data.GeminiApiService
import com.lifeos.app.feature.ai.data.GeminiMapper
import com.lifeos.app.feature.ai.data.AiErrorKind
import com.lifeos.app.feature.ai.data.AiErrors
import com.lifeos.app.feature.ai.data.ClaudeApiService
import com.lifeos.app.feature.ai.data.ClaudeMapper
import com.lifeos.app.feature.ai.data.ChatHistory
import com.lifeos.app.feature.ai.data.PlainText
import com.lifeos.app.core.data.AiProfile
import com.lifeos.app.core.data.AiProvider
import com.lifeos.app.core.data.providerType
import com.lifeos.app.feature.ai.data.AiChatRequest
import com.lifeos.app.feature.ai.data.AiContentPart
import com.lifeos.app.feature.ai.data.AiMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

sealed class AiResult {
    data class Success(val content: String) : AiResult()
    /** [detail]: short server text shown under the explanation; may be empty. */
    data class Error(val kind: AiErrorKind, val detail: String = "", val retryAfterSec: Long? = null) : AiResult()
}

@Singleton
class AiRepository @Inject constructor(
    private val aiApiService: AiApiService,
    private val geminiApiService: GeminiApiService,
    private val claudeApiService: ClaudeApiService,
    private val chatDao: ChatDao,
    private val messageDao: MessageDao,
    private val prefs: SecurePreferences,
    @ApplicationContext private val context: Context
) {
    fun getChats() = chatDao.getAllChats()

    fun getMessages(chatId: Long) = messageDao.getMessagesForChat(chatId)

    suspend fun createChat(title: String, memoryEnabled: Boolean = true): Long =
        chatDao.insertChat(ChatEntity(title = title, memoryEnabled = memoryEnabled))

    suspend fun deleteChat(chat: ChatEntity) {
        messageDao.deleteMessagesForChat(chat.id)
        chatDao.deleteChat(chat)
    }

    suspend fun deleteAllChats() {
        chatDao.deleteAllChats()
    }

    suspend fun deleteMessage(msg: MessageEntity) = messageDao.deleteMessage(msg)

    suspend fun sendMessage(
        chatId: Long,
        userText: String,
        systemPrompt: String? = null,
        memoryEnabled: Boolean = true,
        imageDataUrl: String? = null
    ): AiResult = withContext(Dispatchers.IO) {
        // Save user message
        val userMsg = MessageEntity(chatId = chatId, role = "user", content = userText)
        messageDao.insertMessage(userMsg)

        // Build context from RAG if memory enabled
        // One snapshot of the active profile for the whole request.
        val profile = prefs.activeAiProfile
        val shortAnswers = profile.id == AiProfile.DEFAULT_ID
        val effectiveSystem = listOfNotNull(
            withChildSafety(systemPrompt),
            localizedString(R.string.ai_plain_text_prompt),
            if (shortAnswers) localizedString(R.string.ai_short_answer_prompt) else null
        )
            .filter { it.isNotBlank() }.joinToString("\n\n")
        val contextMessages = buildContext(chatId, userText, memoryEnabled, effectiveSystem)

        // Vision: the last (just saved) user message becomes text + image parts; the image itself is never stored.
        val outgoing = if (imageDataUrl != null && contextMessages.isNotEmpty()) {
            contextMessages.dropLast(1) + AiMessage(
                "user",
                listOf(AiContentPart.text(userText), AiContentPart.image(imageDataUrl))
            )
        } else contextMessages

        if (profile.apiKey.isBlank()) {
            return@withContext AiResult.Error(AiErrorKind.NO_KEY)
        }

        try {
            val limit = if (shortAnswers) ChatHistory.DEFAULT_PROFILE_CHARS else ChatHistory.OWN_PROFILE_CHARS
            val request = ChatHistory.trim(outgoing, limit)
            var reply = call(profile, request, imageDataUrl != null)
            // Short-term limits get up to 3 retries (the server's wait, else 1, 2, 4 s). A used-up quota
            // or a wait over 5 s is reported right away, with the time to wait.
            var attempt = 0
            while (reply.error == AiErrorKind.RATE_LIMIT && attempt < 3 && (reply.retryAfterSec ?: 0) <= 5) {
                delay(reply.retryAfterSec?.let { it * 1000 + 200 } ?: (1000L shl attempt))
                attempt++
                reply = call(profile, request, imageDataUrl != null)
            }

            reply.error?.let {
                return@withContext AiResult.Error(it, AiErrors.shorten(reply.detail, profile.apiKey), reply.retryAfterSec)
            }
            val answer = reply.content?.let(PlainText::of)?.takeIf { it.isNotBlank() }
                ?: return@withContext AiResult.Error(AiErrorKind.EMPTY)
            val content = if (reply.truncated) answer + "\n\n" + localizedString(R.string.ai_answer_truncated) else answer
            // Save assistant message
            messageDao.insertMessage(
                MessageEntity(chatId = chatId, role = "assistant", content = content)
            )
            AiResult.Success(content)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            AiResult.Error(AiErrors.classify(e))
        }
    }

    /** [error] is null on success. */
    private data class Reply(
        val content: String?,
        val error: AiErrorKind? = null,
        val detail: String = "",
        val retryAfterSec: Long? = null,
        val truncated: Boolean = false
    )

    private suspend fun call(p: AiProfile, messages: List<AiMessage>, hasImage: Boolean): Reply = when (p.providerType) {
        AiProvider.GEMINI -> callGemini(p, messages, hasImage)
        AiProvider.ANTHROPIC -> callClaude(p, messages, hasImage)
        else -> callOpenAi(p, messages, hasImage)
    }

    /** OpenAI-compatible POST {base}/chat/completions (also Gemini's /v1beta/openai/ endpoint). */
    private suspend fun callOpenAi(p: AiProfile, messages: List<AiMessage>, hasImage: Boolean): Reply {
        val response = aiApiService.chat(
            url = p.baseUrl.trimEnd('/') + "/chat/completions",
            auth = "Bearer ${p.apiKey}",
            request = if (p.id == AiProfile.DEFAULT_ID) {
                AiChatRequest(model = p.model, messages = messages, max_tokens = BuildConfig.AI_DEFAULT_MAX_TOKENS)
            } else AiChatRequest(model = p.model, messages = messages)
        )
        if (!response.isSuccessful) return failure(response, hasImage)
        val choice = response.body()?.choices?.firstOrNull()
        return Reply(choice?.message?.content?.takeIf { it.isNotBlank() }, truncated = choice?.finish_reason == "length")
    }

    /** Google Gemini native API: POST {base}/models/{model}:generateContent with x-goog-api-key. */
    private suspend fun callGemini(p: AiProfile, messages: List<AiMessage>, hasImage: Boolean): Reply {
        val response = geminiApiService.generate(
            url = p.baseUrl.trimEnd('/') + "/models/" + p.model.removePrefix("models/") + ":generateContent",
            apiKey = p.apiKey,
            request = GeminiMapper.toRequest(messages)
        )
        if (!response.isSuccessful) return failure(response, hasImage)
        val candidate = response.body()?.candidates?.firstOrNull()
        return Reply(
            candidate?.content?.parts?.mapNotNull { it.text }?.joinToString("")?.takeIf { it.isNotBlank() },
            truncated = candidate?.finishReason == "MAX_TOKENS"
        )
    }

    /** Anthropic Claude native API: POST {base}/messages with x-api-key and anthropic-version. */
    private suspend fun callClaude(p: AiProfile, messages: List<AiMessage>, hasImage: Boolean): Reply {
        val response = claudeApiService.messages(
            url = p.baseUrl.trimEnd('/') + "/messages",
            apiKey = p.apiKey,
            version = ClaudeApiService.VERSION,
            request = ClaudeMapper.toRequest(p.model, messages)
        )
        if (!response.isSuccessful) return failure(response, hasImage)
        val text = ClaudeMapper.textOf(response.body())
        val stop = response.body()?.stop_reason
        return if (text == null && stop == "refusal") Reply(null, AiErrorKind.REFUSED) else Reply(text, truncated = stop == "max_tokens")
    }

    private fun failure(response: retrofit2.Response<*>, hasImage: Boolean): Reply {
        val parsed = AiErrors.parse(runCatching { response.errorBody()?.string() }.getOrNull().orEmpty())
        return Reply(
            null,
            AiErrors.classify(response.code(), parsed, hasImage),
            parsed.message.ifBlank { "HTTP ${response.code()}" },
            AiErrors.retryAfterSeconds(response.headers()["retry-after"])
        )
    }

    /** User-facing explanation in the selected app language, plus the server's own short text if there is one. */
    fun errorMessage(e: AiResult.Error): String {
        val text = localizedString(
            when (e.kind) {
                AiErrorKind.NO_KEY -> R.string.ai_error_no_key
                AiErrorKind.INVALID_KEY -> R.string.ai_error_invalid_key
                AiErrorKind.NO_PERMISSION -> R.string.ai_error_no_permission
                AiErrorKind.QUOTA -> R.string.ai_error_quota
                AiErrorKind.RATE_LIMIT -> R.string.ai_error_rate_limit
                AiErrorKind.MODEL_NOT_FOUND -> R.string.ai_error_model_not_found
                AiErrorKind.IMAGE_UNSUPPORTED -> R.string.ai_error_image_unsupported
                AiErrorKind.BAD_ADDRESS -> R.string.ai_error_bad_address
                AiErrorKind.SERVER -> R.string.ai_error_server
                AiErrorKind.NETWORK -> R.string.ai_error_network
                AiErrorKind.TIMEOUT -> R.string.ai_error_timeout
                AiErrorKind.EMPTY -> R.string.ai_error_empty
                AiErrorKind.REFUSED -> R.string.ai_error_refused
                AiErrorKind.TOO_LONG -> R.string.ai_error_too_long
                AiErrorKind.OTHER -> R.string.error_generic
            }
        )
        // For limits the wait time says more than the server's English text.
        val wait = e.retryAfterSec
        if (wait != null && e.kind in listOf(AiErrorKind.RATE_LIMIT, AiErrorKind.QUOTA)) {
            return text + "\n" + if (wait < 90) localizedString(R.string.ai_error_retry_seconds, wait.toInt().coerceAtLeast(1))
            else localizedString(R.string.ai_error_retry_minutes, ((wait + 59) / 60).toInt())
        }
        return if (e.detail.isBlank()) text else text + "\n" + localizedString(R.string.ai_error_detail, e.detail)
    }

    /** String resource in the selected app language (for prompts built outside Compose). */
    fun localizedString(resId: Int, vararg args: Any): String =
        com.lifeos.app.core.theme.LocaleUtil.string(context, prefs.appLocale, resId, *args)

    /** Prepends the age-appropriate system prompt (in the selected app language) when child-safety mode is on. */
    private fun withChildSafety(systemPrompt: String?): String? {
        if (!prefs.childSafetyMode) return systemPrompt
        val cfg = Configuration(context.resources.configuration).apply { setLocale(prefs.appLocale) }
        val safety = context.createConfigurationContext(cfg).getString(R.string.child_safety_prompt)
        return if (systemPrompt.isNullOrBlank()) safety else safety + "\n\n" + systemPrompt
    }

    private suspend fun buildContext(
        chatId: Long,
        currentQuery: String,
        memoryEnabled: Boolean,
        systemPrompt: String?
    ): List<AiMessage> {
        val messages = mutableListOf<AiMessage>()

        systemPrompt?.let { messages.add(AiMessage("system", it)) }

        if (memoryEnabled) {
            // Simple RAG: get recent messages + cosine similarity for older ones
            val allMessages = messageDao.getMessagesForChatOnce(chatId)
            val recent = allMessages.takeLast(10)
            messages.addAll(recent.map { AiMessage(it.role, it.content) })
        } else {
            // Just last 6 messages for context
            val allMessages = messageDao.getMessagesForChatOnce(chatId)
            messages.addAll(allMessages.takeLast(6).map { AiMessage(it.role, it.content) })
        }

        return messages
    }

    // Simple text similarity (cosine on word bags) for RAG retrieval
    private fun cosineSimilarity(a: String, b: String): Float {
        val wordsA = a.lowercase().split(" ").toSet()
        val wordsB = b.lowercase().split(" ").toSet()
        val intersection = wordsA.intersect(wordsB).size.toFloat()
        val denom = sqrt(wordsA.size.toFloat()) * sqrt(wordsB.size.toFloat())
        return if (denom == 0f) 0f else intersection / denom
    }
}
