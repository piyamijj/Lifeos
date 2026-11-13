package com.lifeos.app.core.safety

import java.net.URI
import java.util.Locale

/**
 * Basic child-safety helpers (pure Kotlin, unit-tested).
 *
 * The URL filter is a simple host-based block list for adult/gambling sites. It is NOT a complete
 * content filter: new or unlisted sites, in-page content and search results are not inspected.
 */
object ChildSafety {

    /** Host label tokens that are blocked when they appear as a whole label part ("sex.example.com"). */
    private val blockedTokens = setOf(
        "sex", "sexy", "porn", "porno", "xxx", "nsfw", "hentai", "erotic", "erotik", "escort",
        "casino", "bet", "betting", "bahis", "gambling", "poker", "milf", "camgirl", "camgirls"
    )

    /** Distinctive names blocked as substrings of the host. */
    private val blockedSubstrings = listOf(
        "porn", "xvideos", "xnxx", "xhamster", "redtube", "youporn", "onlyfans", "brazzers",
        "chaturbate", "stripchat", "bongacams", "xxx", "sexe", "pornhub"
    )

    private val blockedTlds = setOf("xxx", "porn", "sex", "adult", "sexy")

    /** Adds https:// when the user typed a bare host. */
    fun normalizeUrl(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return t
        return if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(t)) t else "https://$t"
    }

    /** Returns false for blocked hosts. Unparseable URLs are treated as not allowed. */
    fun isUrlAllowed(raw: String): Boolean {
        val host = try {
            URI(normalizeUrl(raw)).host?.lowercase(Locale.ROOT)
        } catch (e: Exception) {
            null
        } ?: return false
        val labels = host.split('.')
        if (labels.last() in blockedTlds) return false
        val tokens = host.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        if (tokens.any { it in blockedTokens }) return false
        return blockedSubstrings.none { host.contains(it) }
    }
}
