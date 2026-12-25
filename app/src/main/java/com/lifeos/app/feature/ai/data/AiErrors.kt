package com.lifeos.app.feature.ai.data

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Why an AI request failed; each kind has its own user-facing text. */
enum class AiErrorKind {
    NO_KEY, INVALID_KEY, NO_PERMISSION, QUOTA, RATE_LIMIT, MODEL_NOT_FOUND, IMAGE_UNSUPPORTED,
    BAD_ADDRESS, SERVER, NETWORK, TIMEOUT, EMPTY, REFUSED, TOO_LONG, OTHER
}

/** Maps provider errors (OpenAI-compatible, Gemini, Claude) to [AiErrorKind] (pure, unit-tested). */
object AiErrors {

    data class Parsed(val message: String, val codes: String)

    /** Error text and machine codes from a non-2xx body; tolerates non-JSON bodies. */
    fun parse(raw: String): Parsed {
        val root = runCatching { JsonParser.parseString(raw) }.getOrNull()
        val obj = when {
            root == null -> null
            root.isJsonArray && root.asJsonArray.size() > 0 -> root.asJsonArray[0]
            else -> root
        }?.takeIf { it.isJsonObject }?.asJsonObject ?: return Parsed("", "")
        val err = obj.get("error")
        if (err != null && err.isJsonPrimitive) return Parsed(err.asString, "")
        val e: JsonObject = if (err != null && err.isJsonObject) err.asJsonObject else obj
        fun str(k: String) = e.get(k)?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        val detail = e.get("details")?.takeIf { it.isJsonObject }?.asJsonObject
            ?.get("error_code")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        return Parsed(str("message"), listOf(str("code"), str("type"), str("status"), detail).joinToString(" "))
    }

    fun classify(http: Int, error: Parsed, hasImage: Boolean): AiErrorKind {
        // Links are ignored: Groq puts a ".../settings/billing" address in every limit error.
        val all = (error.codes + " " + error.message).lowercase().replace(Regex("https?://\\S+"), "")
        fun has(pattern: String) = Regex(pattern).containsMatchIn(all)
        return when {
            has("invalid_api_key|invalid x-api-key|api key not valid|api_key_invalid|invalid or inactive api key") -> AiErrorKind.INVALID_KEY
            http == 401 -> AiErrorKind.INVALID_KEY
            http == 413 || has("context_length_exceeded|prompt is too long|request too large") -> AiErrorKind.TOO_LONG
            http == 402 || has("insufficient_quota|billing|credit balance|spend[_ ]?(limit|cap)|per.?day|daily|\\b(rpd|tpd)\\b") -> AiErrorKind.QUOTA
            http == 429 -> AiErrorKind.RATE_LIMIT
            has("model_not_found|model_decommissioned|model name is not supported|no endpoints found") ||
                (http == 404 && has("model")) ||
                (http == 400 && has("model.{0,60}(not exist|not found|not a valid|invalid|no longer)|(invalid|unknown) model")) -> AiErrorKind.MODEL_NOT_FOUND
            http == 403 -> AiErrorKind.NO_PERMISSION
            hasImage && http in listOf(400, 415, 422) && has("image|vision|multimodal|inline") -> AiErrorKind.IMAGE_UNSUPPORTED
            http == 404 || http == 405 -> AiErrorKind.BAD_ADDRESS
            http >= 500 -> AiErrorKind.SERVER
            else -> AiErrorKind.OTHER
        }
    }

    fun classify(e: Throwable): AiErrorKind = when (e) {
        is java.net.SocketTimeoutException, is java.io.InterruptedIOException -> AiErrorKind.TIMEOUT
        is com.google.gson.stream.MalformedJsonException, is java.io.EOFException,
        is com.google.gson.JsonParseException -> AiErrorKind.BAD_ADDRESS // e.g. an HTML page instead of the API
        is IllegalArgumentException -> AiErrorKind.BAD_ADDRESS // malformed base URL
        is java.io.IOException -> AiErrorKind.NETWORK
        else -> AiErrorKind.OTHER
    }

    /** Whole seconds from a Retry-After header, null when absent or not a number. */
    fun retryAfterSeconds(header: String?): Long? = header?.trim()?.toDoubleOrNull()?.takeIf { it >= 0 }?.let { kotlin.math.ceil(it).toLong() }

    /** One short line for the user; the key is masked in case a server echoes it. */
    fun shorten(message: String, apiKey: String): String {
        val safe = if (apiKey.isBlank()) message else message.replace(apiKey, "•••")
        return safe.replace(Regex("\\borg_\\w+"), "•••").replace(Regex("\\s+"), " ").trim().take(200)
    }
}
