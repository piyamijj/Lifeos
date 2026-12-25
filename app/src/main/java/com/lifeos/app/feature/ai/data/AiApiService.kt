package com.lifeos.app.feature.ai.data

import retrofit2.Response
import retrofit2.http.*

// ─── Request Models ──────────────────────────────────────────────────────────

/** Request message. [content] is a String, or a List<AiContentPart> for text+image (OpenAI vision format). */
data class AiMessage(
    val role: String,
    val content: Any
)

data class AiContentPart(
    val type: String,
    val text: String? = null,
    val image_url: AiImageUrl? = null
) {
    companion object {
        fun text(t: String) = AiContentPart("text", text = t)
        fun image(dataUrl: String) = AiContentPart("image_url", image_url = AiImageUrl(dataUrl))
    }
}

data class AiImageUrl(val url: String)

/** Response message (content is always a string). */
data class AiResponseMessage(
    val role: String?,
    val content: String?
)

data class AiChatRequest(
    val model: String,
    val messages: List<AiMessage>,
    val stream: Boolean = false,
    val max_tokens: Int = 2000
)

// ─── Response Models ─────────────────────────────────────────────────────────

data class AiChatResponse(
    val id: String?,
    val choices: List<AiChoice>?,
    val error: AiError?
)

data class AiChoice(
    val message: AiResponseMessage?,
    val delta: AiDelta?,
    val finish_reason: String?
)

data class AiDelta(
    val content: String?
)

data class AiError(
    val message: String?,
    val type: String?,
    val code: String?
)

// ─── Retrofit Service ────────────────────────────────────────────────────────

interface AiApiService {
    @POST
    suspend fun chat(
        @Url url: String,
        @Header("Authorization") auth: String,
        @Body request: AiChatRequest
    ): Response<AiChatResponse>
}

// ─── Google Gemini (native generateContent) ──────────────────────────────────

data class GeminiInlineData(val mimeType: String, val data: String)

data class GeminiPart(val text: String? = null, val inlineData: GeminiInlineData? = null)

data class GeminiContent(val role: String? = null, val parts: List<GeminiPart>)

data class GeminiGenConfig(val maxOutputTokens: Int = 2000)

data class GeminiRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null,
    val generationConfig: GeminiGenConfig = GeminiGenConfig()
)

data class GeminiCandidate(val content: GeminiContent?, val finishReason: String?)

data class GeminiResponse(val candidates: List<GeminiCandidate>?)

interface GeminiApiService {
    @POST
    suspend fun generate(
        @Url url: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest
    ): Response<GeminiResponse>
}

// ─── Anthropic Claude (native Messages API) ──────────────────────────────────

data class ClaudeImageSource(val type: String = "base64", val media_type: String, val data: String)

data class ClaudeBlock(val type: String, val text: String? = null, val source: ClaudeImageSource? = null)

data class ClaudeMessage(val role: String, val content: List<ClaudeBlock>)

/** [max_tokens] also covers the model's thinking, which is always on for current models, so it is not small. */
data class ClaudeRequest(
    val model: String,
    val messages: List<ClaudeMessage>,
    val system: String? = null,
    val max_tokens: Int = 8000
)

data class ClaudeResponse(val content: List<ClaudeBlock>?, val stop_reason: String?)

interface ClaudeApiService {
    @POST
    suspend fun messages(
        @Url url: String,
        @Header("x-api-key") apiKey: String,
        @Header("anthropic-version") version: String,
        @Body request: ClaudeRequest
    ): Response<ClaudeResponse>

    companion object {
        const val VERSION = "2026-10-21"
    }
}
