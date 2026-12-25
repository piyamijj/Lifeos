package com.lifeos.app.feature.ai.data

/** Converts our OpenAI-style message list into a Claude Messages API request (pure, unit-tested). */
object ClaudeMapper {

    fun toRequest(model: String, messages: List<AiMessage>): ClaudeRequest {
        val system = messages.filter { it.role == "system" }
            .mapNotNull { (it.content as? String)?.takeIf { s -> s.isNotBlank() } }
        val turns = messages.filter { it.role != "system" }.mapNotNull { m ->
            val blocks = blocksOf(m.content)
            if (blocks.isEmpty()) null
            else ClaudeMessage(if (m.role == "assistant") "assistant" else "user", blocks)
        }.dropWhile { it.role == "assistant" } // a trimmed history can start with an answer
        return ClaudeRequest(
            model = model,
            messages = mergeConsecutive(turns),
            system = system.joinToString("\n\n").ifEmpty { null }
        )
    }

    /** Images go before the text, as the Claude vision docs recommend. */
    private fun blocksOf(content: Any): List<ClaudeBlock> = when (content) {
        is String -> if (content.isBlank()) emptyList() else listOf(ClaudeBlock("text", text = content))
        is List<*> -> content.filterIsInstance<AiContentPart>().mapNotNull { p ->
            when {
                p.type == "text" && !p.text.isNullOrBlank() -> ClaudeBlock("text", text = p.text)
                p.type == "image_url" && p.image_url != null -> GeminiMapper.parseDataUrl(p.image_url.url)
                    ?.let { ClaudeBlock("image", source = ClaudeImageSource(media_type = it.mimeType, data = it.data)) }
                else -> null
            }
        }.sortedBy { if (it.type == "image") 0 else 1 }
        else -> emptyList()
    }

    private fun mergeConsecutive(list: List<ClaudeMessage>): List<ClaudeMessage> {
        val out = mutableListOf<ClaudeMessage>()
        for (m in list) {
            val last = out.lastOrNull()
            if (last != null && last.role == m.role) out[out.size - 1] = last.copy(content = last.content + m.content)
            else out.add(m)
        }
        return out
    }

    /** Visible answer; thinking blocks have no "text" type and are skipped. */
    fun textOf(response: ClaudeResponse?): String? =
        response?.content?.filter { it.type == "text" }?.mapNotNull { it.text }?.joinToString("")?.takeIf { it.isNotBlank() }
}
