package com.lifeos.app

import com.google.gson.JsonParser
import com.lifeos.app.core.data.AiProfile
import com.lifeos.app.core.data.AiProvider
import com.lifeos.app.core.data.SecurePreferences
import com.lifeos.app.core.theme.LocaleUtil
import com.lifeos.app.feature.ai.chat.data.AiRepository
import com.lifeos.app.feature.ai.chat.data.AiResult
import com.lifeos.app.feature.ai.chat.data.MessageDao
import com.lifeos.app.feature.ai.chat.data.MessageEntity
import com.lifeos.app.feature.ai.data.AiApiService
import com.lifeos.app.feature.ai.data.AiErrorKind
import com.lifeos.app.feature.ai.data.ClaudeApiService
import com.lifeos.app.feature.ai.data.GeminiApiService
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Whole request path (repository -> Retrofit -> HTTP) against a local fake server; no real provider is called. */
class AiRepositoryTest {
    private val server = MockWebServer()
    private val saved = mutableListOf<MessageEntity>()
    private val prefs = mockk<SecurePreferences>()
    private lateinit var repo: AiRepository

    @Before fun setUp() {
        server.start()
        val dao = mockk<MessageDao>()
        coEvery { dao.insertMessage(any()) } answers { saved.add(firstArg()); 1L }
        coEvery { dao.getMessagesForChatOnce(any()) } answers { saved.toList() }
        every { prefs.childSafetyMode } returns false
        every { prefs.appLocale } returns java.util.Locale("tr")
        mockkObject(LocaleUtil)
        every { LocaleUtil.string(any(), any(), any(), *anyVararg()) } returns "düz metin"
        val r = Retrofit.Builder().baseUrl("https://placeholder.invalid/").addConverterFactory(GsonConverterFactory.create()).build()
        repo = AiRepository(
            r.create(AiApiService::class.java), r.create(GeminiApiService::class.java), r.create(ClaudeApiService::class.java),
            mockk(), dao, prefs, mockk()
        )
    }

    @After fun tearDown() {
        server.shutdown()
        unmockkAll()
    }

    private fun use(provider: String, key: String = "KEY") {
        every { prefs.activeAiProfile } returns AiProfile("p", "P", server.url("/v1/").toString(), "model-1", key, provider)
    }

    private fun send(image: String? = null) = runBlocking { repo.sendMessage(1, "soru", "sistem", false, image) }

    private fun reply(code: Int, body: String) = server.enqueue(MockResponse().setResponseCode(code).setBody(body))

    @Test fun claudeWithPhoto() {
        use(AiProvider.ANTHROPIC)
        reply(200, """{"content":[{"type":"text","text":"42"}],"stop_reason":"end_turn"}""")
        assertEquals(AiResult.Success("42"), send("data:image/jpeg;base64,QUJD"))
        val r = server.takeRequest()
        assertEquals("/v1/messages", r.path)
        assertEquals("KEY", r.getHeader("x-api-key"))
        assertEquals("2026-10-21", r.getHeader("anthropic-version"))
        assertNull(r.getHeader("Authorization"))
        val o = JsonParser.parseString(r.body.readUtf8()).asJsonObject
        assertEquals("sistem\n\ndüz metin", o["system"].asString)
        assertEquals("model-1", o["model"].asString)
        assertEquals("image", o.getAsJsonArray("messages")[0].asJsonObject.getAsJsonArray("content")[0].asJsonObject["type"].asString)
        assertEquals(listOf("user", "assistant"), saved.map { it.role })
    }

    @Test fun openAiAndGeminiStillWork() {
        use(AiProvider.OPENAI)
        reply(200, """{"choices":[{"message":{"role":"assistant","content":"a"}}]}""")
        assertEquals(AiResult.Success("a"), send())
        server.takeRequest().let {
            assertEquals("/v1/chat/completions", it.path)
            assertEquals("Bearer KEY", it.getHeader("Authorization"))
        }
        use(AiProvider.GEMINI)
        reply(200, """{"candidates":[{"content":{"parts":[{"text":"b"}]}}]}""")
        assertEquals(AiResult.Success("b"), send())
        assertEquals("/v1/models/model-1:generateContent", server.takeRequest().path)
    }

    @Test fun defaultProfileStaysWithinFreeLimits() {
        every { prefs.activeAiProfile } returns AiProfile(AiProfile.DEFAULT_ID, "D", server.url("/v1").toString(), "m", "KEY")
        saved.add(MessageEntity(chatId = 1, role = "user", content = "x".repeat(9000)))
        reply(200, """{"choices":[{"message":{"content":"yarım"},"finish_reason":"length"}]}""")
        assertEquals(AiResult.Success("yarım\n\ndüz metin"), send()) // every mocked string is "düz metin"
        val o = JsonParser.parseString(server.takeRequest().body.readUtf8()).asJsonObject
        assertEquals(com.lifeos.app.BuildConfig.AI_DEFAULT_MAX_TOKENS, o["max_tokens"].asInt)
        assertEquals(listOf("system", "user"), o.getAsJsonArray("messages").map { it.asJsonObject["role"].asString })
    }

    @Test fun rateLimitRetriesWithoutDuplicatingTheQuestion() {
        use(AiProvider.ANTHROPIC)
        reply(429, """{"error":{"type":"rate_limit_error","message":"slow down"}}""")
        reply(200, """{"content":[{"type":"text","text":"ok"}]}""")
        assertEquals(AiResult.Success("ok"), send())
        assertEquals(listOf("user", "assistant"), saved.map { it.role })
    }

    @Test fun usedUpQuotaIsNotRetried() {
        use(AiProvider.OPENAI)
        reply(429, """{"error":{"message":"free-models-per-day"}}""")
        assertEquals(AiErrorKind.QUOTA, (send() as AiResult.Error).kind)
        assertEquals(1, server.requestCount)
    }

    @Test fun longWaitIsReportedNotRetried() {
        use(AiProvider.OPENAI)
        server.enqueue(MockResponse().setResponseCode(429).setHeader("retry-after", "42").setBody("""{"error":{"message":"tokens per minute"}}"""))
        assertEquals(AiResult.Error(AiErrorKind.RATE_LIMIT, "tokens per minute", 42), send())
        assertEquals(1, server.requestCount)
    }

    @Test fun failuresKeepTheirReason() {
        use(AiProvider.OPENAI, key = "")
        assertEquals(AiErrorKind.NO_KEY, (send() as AiResult.Error).kind)
        use(AiProvider.ANTHROPIC)
        reply(401, """{"error":{"type":"authentication_error","message":"invalid x-api-key"}}""")
        assertEquals(AiResult.Error(AiErrorKind.INVALID_KEY, "invalid x-api-key"), send())
        reply(200, """{"content":[],"stop_reason":"refusal"}""")
        assertEquals(AiErrorKind.REFUSED, (send() as AiResult.Error).kind)
        reply(200, "<html>not an API</html>")
        assertEquals(AiErrorKind.BAD_ADDRESS, (send() as AiResult.Error).kind)
        server.shutdown()
        assertEquals(AiErrorKind.NETWORK, (send() as AiResult.Error).kind)
    }
}
