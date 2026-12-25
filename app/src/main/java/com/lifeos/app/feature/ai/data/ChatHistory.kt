package com.lifeos.app.feature.ai.data

/** Keeps the newest messages within a character budget (pure, unit-tested). */
object ChatHistory {
    /** The shared default key has a small per-minute token limit; own keys get more room. */
    const val DEFAULT_PROFILE_CHARS = 4_000
    const val OWN_PROFILE_CHARS = 24_000

    /** System messages and the last (current) message always stay; older ones are dropped oldest first. */
    fun trim(messages: List<AiMessage>, maxChars: Int): List<AiMessage> {
        val turns = messages.filter { it.role != "system" }
        if (turns.isEmpty()) return messages
        val kept = ArrayDeque(listOf(turns.last()))
        var used = size(turns.last())
        for (m in turns.dropLast(1).asReversed()) {
            used += size(m)
            if (used > maxChars) break
            kept.addFirst(m)
        }
        return messages.filter { it.role == "system" } + kept
    }

    private fun size(m: AiMessage): Int = (m.content as? String)?.length ?: 0
}
