package com.lifeos.app.feature.ai.data

/** Converts our OpenAI-style message list into a Gemini generateContent request (pure, unit-tested). */
object GeminiMapper {

    fun toRequest(messages: List<AiMessage>): GeminiRequest {
        val system = messages.filter { it.role == "system" }
            .mapNotNull { (it.content as? String)?.takeIf { s -> s.isNotBlank() } }
        val contents = messages.filter { it.role != "system" }.mapNotNull { m ->
            val parts = partsOf(m.content)
            if (parts.isEmpty()) null
            else GeminiContent(role = if (m.role == "assistant") "model" else "user", parts = parts)
        }
        return GeminiRequest(
            contents = mergeConsecutive(contents),
            systemInstruction = if (system.isEmpty()) null
            else GeminiContent(parts = listOf(GeminiPart(text = system.joinToString("\n\n"))))
        )
    }

    private fun partsOf(content: Any): List<GeminiPart> = when (content) {
        is String -> if (content.isBlank()) emptyList() else listOf(GeminiPart(text = content))
        is List<*> -> content.filterIsInstance<AiContentPart>().mapNotNull { p ->
            when {
                p.type == "text" && !p.text.isNullOrBlank() -> GeminiPart(text = p.text)
                p.type == "image_url" && p.image_url != null -> parseDataUrl(p.image_url.url)?.let { GeminiPart(inlineData = it) }
                else -> null
            }
        }
        else -> emptyList()
    }

    /** "data:image/jpeg;base64,XXXX" -> inline data; other URLs are not supported by this mapper. */
    fun parseDataUrl(url: String): GeminiInlineData? {
        val m = Regex("^data:([\\w.+-]+/[\\w.+-]+);base64,(.+)$", RegexOption.DOT_MATCHES_ALL).find(url) ?: return null
        return GeminiInlineData(m.groupValues[1], m.groupValues[2])
    }

    /** Gemini expects alternating roles; merge neighbours with the same role. */
    private fun mergeConsecutive(list: List<GeminiContent>): List<GeminiContent> {
        val out = mutableListOf<GeminiContent>()
        for (c in list) {
            val last = out.lastOrNull()
            if (last != null && last.role == c.role) out[out.size - 1] = last.copy(parts = last.parts + c.parts)
            else out.add(c)
        }
        return out
    }
}
