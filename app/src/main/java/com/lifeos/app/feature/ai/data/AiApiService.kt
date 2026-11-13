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
