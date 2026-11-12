package com.lifeos.app.feature.ai.data

import retrofit2.Response
import retrofit2.http.*

// ─── Request Models ──────────────────────────────────────────────────────────

data class AiMessage(
    val role: String,
    val content: String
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
    val message: AiMessage?,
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
