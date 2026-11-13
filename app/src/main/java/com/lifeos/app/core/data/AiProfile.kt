package com.lifeos.app.core.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** One AI endpoint configuration (OpenAI-compatible). Stored only in EncryptedSharedPreferences. */
data class AiProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    /** "openai" (OpenAI-compatible /chat/completions) or "gemini" (Google generateContent). Null in old saved JSON = openai. */
    val provider: String? = AiProvider.OPENAI
) {
    companion object {
        const val DEFAULT_ID = "default"
    }
}

/** Pure helpers (unit-testable): JSON codec and profile list operations. */
object AiProfiles {
    private val gson = Gson()
    private val type = object : TypeToken<List<AiProfile>>() {}.type

    fun toJson(list: List<AiProfile>): String = gson.toJson(list)

    fun fromJson(json: String?): List<AiProfile> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val parsed: List<AiProfile>? = gson.fromJson(json, type)
            parsed.orEmpty().filter { it.id.isNotBlank() && it.id != AiProfile.DEFAULT_ID }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Active profile: the saved custom one with [activeId], otherwise [default]. */
    fun resolve(activeId: String, custom: List<AiProfile>, default: AiProfile): AiProfile =
        custom.firstOrNull { it.id == activeId } ?: default

    /** Insert or replace by id. A blank [AiProfile.apiKey] on update keeps the old key. */
    fun upsert(list: List<AiProfile>, p: AiProfile): List<AiProfile> {
        val old = list.firstOrNull { it.id == p.id }
        val merged = if (old != null && p.apiKey.isBlank()) p.copy(apiKey = old.apiKey) else p
        return if (old == null) list + merged else list.map { if (it.id == p.id) merged else it }
    }

    fun remove(list: List<AiProfile>, id: String): List<AiProfile> = list.filterNot { it.id == id }
}

/** Provider kinds a profile can use. */
object AiProvider {
    const val OPENAI = "openai"
    const val GEMINI = "gemini"

    const val GEMINI_NATIVE_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    const val GEMINI_OPENAI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai/"
    const val GEMINI_DEFAULT_MODEL = "gemini-flash-latest"

    fun normalize(p: String?): String = if (p == GEMINI) GEMINI else OPENAI
}

val AiProfile.providerType: String get() = AiProvider.normalize(provider)
