package com.lifeos.app.core.data

import java.security.MessageDigest

/** Decides what happens to the saved VLESS link when the built-in default changes (pure, unit-tested). */
object VlessDefaults {
    data class Result(val userUrl: String, val defaultHash: String)

    /**
     * The built-in default itself is never saved. A saved link is dropped only when it equals the current
     * default, the default of the previously installed version, or a retired default; any other link is kept.
     */
    fun reconcile(userUrl: String, newDefault: String, lastDefaultHash: String, retiredHashes: String): Result {
        // A build without a default link keeps everything, including the remembered hash.
        if (newDefault.isBlank()) return Result(userUrl, lastDefaultHash)
        val current = sha256(newDefault)
        val defaults = (retiredHashes.split(',') + lastDefaultHash + current)
            .map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val isDefault = userUrl.isNotBlank() && sha256(userUrl) in defaults
        return Result(if (isDefault) "" else userUrl, current)
    }

    fun sha256(link: String): String =
        MessageDigest.getInstance("SHA-256").digest(link.trim().toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
