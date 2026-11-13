package com.lifeos.app.feature.ai.chat.data

import android.content.Context
import android.content.res.Configuration
import com.lifeos.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import com.lifeos.app.core.data.SecurePreferences
import com.lifeos.app.feature.ai.data.AiApiService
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
    data class Error(val message: String, val isRateLimit: Boolean = false) : AiResult()
}

@Singleton
class AiRepository @Inject constructor(
    private val aiApiService: AiApiService,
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
        imageDataUrl: String? = null,
        retryCount: Int = 0
    ): AiResult = withContext(Dispatchers.IO) {
        // Save user message
        val userMsg = MessageEntity(chatId = chatId, role = "user", content = userText)
        messageDao.insertMessage(userMsg)

        // Build context from RAG if memory enabled
        val effectiveSystem = withChildSafety(systemPrompt)
        val contextMessages = buildContext(chatId, userText, memoryEnabled, effectiveSystem)

        // Vision: the last (just saved) user message becomes text + image parts; the image itself is never stored.
        val outgoing = if (imageDataUrl != null && contextMessages.isNotEmpty()) {
            contextMessages.dropLast(1) + AiMessage(
                "user",
                listOf(AiContentPart.text(userText), AiContentPart.image(imageDataUrl))
            )
        } else contextMessages

        val baseUrl = prefs.aiBaseUrl.trimEnd('/') + "/chat/completions"
        val apiKey = prefs.aiApiKey
        val model = prefs.aiModel

        if (apiKey.isBlank()) {
            return@withContext AiResult.Error("NO_KEY")
        }

        try {
            val response = aiApiService.chat(
                url = baseUrl,
                auth = "Bearer $apiKey",
                request = AiChatRequest(model = model, messages = outgoing)
            )

            val errMsg = if (response.isSuccessful) "" else errorText(response) // body can be read only once
            when {
                response.code() == 429 -> {
                    // Exponential backoff retry
                    if (retryCount < 3) {
                        delay((1000L * (1 shl retryCount)))
                        return@withContext sendMessage(chatId, userText, systemPrompt, memoryEnabled, imageDataUrl, retryCount + 1)
                    }
                    AiResult.Error("RATE_LIMIT", isRateLimit = true)
                }
                response.isSuccessful -> {
                    val content = response.body()?.choices?.firstOrNull()?.message?.content
                        ?: return@withContext AiResult.Error("EMPTY_RESPONSE")
                    // Save assistant message
                    messageDao.insertMessage(
                        MessageEntity(chatId = chatId, role = "assistant", content = content)
                    )
                    AiResult.Success(content)
                }
                imageDataUrl != null && response.code() in listOf(400, 415, 422) &&
                    Regex("image|vision|multimodal|content", RegexOption.IGNORE_CASE).containsMatchIn(errMsg) ->
                    AiResult.Error("IMAGE_UNSUPPORTED")
                else -> AiResult.Error(errMsg.ifBlank { "HTTP ${response.code()}" })
            }
        } catch (e: Exception) {
            AiResult.Error(e.message ?: "NETWORK_ERROR")
        }
    }

    /** Server error message from a non-2xx response body ({"error":{"message":...}}), or "". */
    private fun errorText(response: retrofit2.Response<*>): String = try {
        val raw = response.errorBody()?.string().orEmpty()
        com.google.gson.Gson().fromJson(raw, com.lifeos.app.feature.ai.data.AiChatResponse::class.java)?.error?.message ?: raw.take(200)
    } catch (e: Exception) {
        ""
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
