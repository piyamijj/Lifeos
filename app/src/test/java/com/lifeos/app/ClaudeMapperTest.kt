package com.lifeos.app

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.lifeos.app.core.data.AiProfile
import com.lifeos.app.core.data.AiProfiles
import com.lifeos.app.core.data.AiProvider
import com.lifeos.app.core.data.providerType
import com.lifeos.app.feature.ai.data.AiContentPart
import com.lifeos.app.feature.ai.data.AiMessage
import com.lifeos.app.feature.ai.data.ClaudeMapper
import com.lifeos.app.feature.ai.data.ClaudeResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ClaudeMapperTest {
    @Test fun jsonHasSystemMaxTokensAndImageBlock() {
        val req = ClaudeMapper.toRequest("m", listOf(
            AiMessage("system", "be nice"), AiMessage("user", "hi"), AiMessage("assistant", "hello"),
            AiMessage("user", listOf(AiContentPart.text("solve"), AiContentPart.image("data:image/jpeg;base64,QUJD")))
        ))
        val o = JsonParser.parseString(Gson().toJson(req)).asJsonObject
        assertEquals("be nice", o["system"].asString)
        assertEquals(8000, o["max_tokens"].asInt)
        val msgs = o.getAsJsonArray("messages")
        assertEquals(listOf("user", "assistant", "user"), msgs.map { it.asJsonObject["role"].asString })
        val last = msgs[2].asJsonObject.getAsJsonArray("content")
        assertEquals("""{"type":"image","source":{"type":"base64","media_type":"image/jpeg","data":"QUJD"}}""", last[0].toString())
        assertEquals("""{"type":"text","text":"solve"}""", last[1].toString())
    }

    @Test fun startsWithUserAndMergesNeighbours() {
        val req = ClaudeMapper.toRequest("m", listOf(AiMessage("assistant", "x"), AiMessage("user", "a"), AiMessage("user", "b")))
        assertEquals(1, req.messages.size)
        assertEquals(2, req.messages[0].content.size)
        assertNull(req.system)
        assertFalse(Gson().toJson(req).contains("system"))
    }

    @Test fun thinkingBlocksAreSkipped() {
        val r = Gson().fromJson("""{"content":[{"type":"thinking","thinking":"hmm","signature":"s"},{"type":"text","text":"4"}],"stop_reason":"end_turn"}""", ClaudeResponse::class.java)
        assertEquals("4", ClaudeMapper.textOf(r))
        assertNull(ClaudeMapper.textOf(ClaudeResponse(emptyList(), "refusal")))
    }

    @Test fun profileRoundTripAndUnknownProviderFallsBack() {
        val c = AiProfile("c", "Claude", AiProvider.ANTHROPIC_BASE_URL, AiProvider.ANTHROPIC_DEFAULT_MODEL, "k", AiProvider.ANTHROPIC)
        assertEquals(AiProvider.ANTHROPIC, AiProfiles.fromJson(AiProfiles.toJson(listOf(c))).single().providerType)
        assertEquals(AiProvider.OPENAI, AiProvider.normalize("something"))
    }

    @Test fun savedKeyDoesNotMoveToAnotherHost() {
        val p = AiProfile("a", "A", "https://a.com/v1", "m", "key-a")
        assertEquals("key-a", AiProfiles.keepKey("", p, "https://A.com/v2"))
        assertEquals("", AiProfiles.keepKey("", p, AiProvider.ANTHROPIC_BASE_URL))
        assertEquals("new", AiProfiles.keepKey(" new ", p, AiProvider.ANTHROPIC_BASE_URL))
        assertEquals("", AiProfiles.upsert(listOf(p), p.copy(baseUrl = "https://b.com", apiKey = "")).single().apiKey)
    }
}
