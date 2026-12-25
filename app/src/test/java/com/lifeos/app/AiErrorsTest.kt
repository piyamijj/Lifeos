package com.lifeos.app

import com.lifeos.app.feature.ai.data.AiErrorKind
import com.lifeos.app.feature.ai.data.AiErrorKind.*
import com.lifeos.app.feature.ai.data.AiErrors
import org.junit.Assert.assertEquals
import org.junit.Test

class AiErrorsTest {
    private fun check(expected: AiErrorKind, http: Int, body: String, image: Boolean = false) =
        assertEquals(body, expected, AiErrors.classify(http, AiErrors.parse(body), image))

    @Test fun realTopToolsInvalidKeyBody() =
        check(INVALID_KEY, 401, """{"error":{"message":"Invalid or inactive API key","type":"invalid_request_error","code":"invalid_api_key"}}""")

    @Test fun realClaudeInvalidKeyBody() =
        check(INVALID_KEY, 401, """{"type":"error","error":{"type":"authentication_error","message":"invalid x-api-key"},"request_id":"r"}""")

    @Test fun geminiInvalidKeyIs400() =
        check(INVALID_KEY, 400, """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT","details":[{"reason":"API_KEY_INVALID"}]}}""")

    @Test fun modelErrors() {
        check(MODEL_NOT_FOUND, 400, """{"error":{"message":"gone","code":"model_not_found"}}""")
        check(MODEL_NOT_FOUND, 404, """{"type":"error","error":{"type":"not_found_error","message":"model: claude-x"}}""")
        check(MODEL_NOT_FOUND, 404, """{"error":{"message":"No endpoints found for a/b:free.","code":404}}""")
    }

    @Test fun quotaVersusShortRateLimit() {
        check(QUOTA, 429, """{"error":{"message":"Rate limit reached for model on requests per day (RPD): Limit 100","code":"rate_limit_exceeded"}}""")
        check(QUOTA, 429, """{"error":{"message":"Rate limit exceeded: free-models-per-day","code":429}}""")
        check(QUOTA, 400, """{"type":"error","error":{"type":"invalid_request_error","message":"Your credit balance is too low"}}""")
        check(QUOTA, 402, "")
        check(RATE_LIMIT, 429, """{"error":{"message":"Rate limit reached on requests per minute (RPM): Limit 10","code":"rate_limit_exceeded"}}""")
        check(RATE_LIMIT, 429, "not json")
    }

    @Test fun otherKinds() {
        check(NO_PERMISSION, 403, """{"error":{"message":"Access denied"}}""")
        check(IMAGE_UNSUPPORTED, 400, """{"error":{"message":"this model does not support image input"}}""", image = true)
        check(OTHER, 400, """{"error":{"message":"bad image field"}}""")
        check(BAD_ADDRESS, 404, "<html>")
        check(SERVER, 529, """{"error":{"type":"overloaded_error","message":"Overloaded"}}""")
        check(OTHER, 400, """{"error":"plain text"}""")
    }

    @Test fun realGroqBodies() {
        val link = "Need more tokens? Upgrade to Dev Tier today at https://console.groq.com/settings/billing"
        check(TOO_LONG, 413, """{"error":{"message":"Request too large for model `m` on input tokens per minute (ITPM): Limit 7000, Requested 14012. $link","type":"tokens","code":"rate_limit_exceeded"}}""")
        check(RATE_LIMIT, 429, """{"error":{"message":"Rate limit reached on tokens per minute (TPM): Limit 8000. $link","type":"tokens","code":"rate_limit_exceeded"}}""")
        check(QUOTA, 429, """{"error":{"message":"Rate limit reached on requests per day (RPD): Limit 100. $link","type":"requests","code":"rate_limit_exceeded"}}""")
    }

    @Test fun retryAfterHeader() {
        assertEquals(864L, AiErrors.retryAfterSeconds("864"))
        assertEquals(3L, AiErrors.retryAfterSeconds("2.6"))
        assertEquals(null, AiErrors.retryAfterSeconds("Fri, 25 Dec 2026 10:00:00 GMT"))
    }

    @Test fun exceptions() {
        assertEquals(TIMEOUT, AiErrors.classify(java.net.SocketTimeoutException()))
        assertEquals(NETWORK, AiErrors.classify(java.net.UnknownHostException("h")))
        assertEquals(BAD_ADDRESS, AiErrors.classify(IllegalArgumentException("bad url")))
    }

    @Test fun keyIsMasked() = assertEquals("bad ••• here", AiErrors.shorten("bad SECRET\n here", "SECRET"))
}
