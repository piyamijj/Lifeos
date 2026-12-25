package com.lifeos.app.core.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** One AI endpoint configuration. Stored only in EncryptedSharedPreferences. */
data class AiProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    /** "openai" (OpenAI-compatible /chat/completions), "gemini" (Google generateContent) or "anthropic" (Claude Messages API). Null in old saved JSON = openai. */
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

    /** Insert or replace by id. A blank [AiProfile.apiKey] on update keeps the old key (same host only). */
    fun upsert(list: List<AiProfile>, p: AiProfile): List<AiProfile> {
        val old = list.firstOrNull { it.id == p.id }
        val merged = if (old != null && p.apiKey.isBlank()) p.copy(apiKey = keepKey("", old, p.baseUrl)) else p
        return if (old == null) list + merged else list.map { if (it.id == p.id) merged else it }
    }

    /**
     * Key to store when the key field was left blank: [old]'s key is kept only while the address stays
     * on the same host, so a saved key is never sent to a different company.
     */
    fun keepKey(typed: String, old: AiProfile, newBaseUrl: String): String =
        typed.trim().ifBlank { if (sameHost(old.baseUrl, newBaseUrl)) old.apiKey else "" }

    fun sameHost(a: String, b: String): Boolean {
        val h = host(a)
        return h.isNotEmpty() && h == host(b)
    }

    private fun host(url: String): String =
        url.trim().substringAfter("://").substringBefore('/').lowercase(java.util.Locale.ROOT)

    fun remove(list: List<AiProfile>, id: String): List<AiProfile> = list.filterNot { it.id == id }
}

/** Provider kinds a profile can use. */
object AiProvider {
    const val OPENAI = "openai"
    const val GEMINI = "gemini"
    const val ANTHROPIC = "anthropic"

    const val GEMINI_NATIVE_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    const val GEMINI_OPENAI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai/"
    const val GEMINI_DEFAULT_MODEL = "gemini-flash-latest"

    const val ANTHROPIC_BASE_URL = "https://api.anthropic.com/v1"
    /** Preset only; the model field stays editable. Checked against the official models page on 2026-12-25. */
    const val ANTHROPIC_DEFAULT_MODEL = "claude-haiku-5-5"

    fun normalize(p: String?): String = when (p) {
        GEMINI, ANTHROPIC -> p
        else -> OPENAI
    }
}

val AiProfile.providerType: String get() = AiProvider.normalize(provider)
