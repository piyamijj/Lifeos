package com.lifeos.app

import com.lifeos.app.core.data.AiProfile
import com.lifeos.app.core.data.AiProfiles
import com.lifeos.app.core.data.AiProvider
import com.lifeos.app.core.data.providerType
import com.lifeos.app.feature.ai.data.AiContentPart
import com.lifeos.app.feature.ai.data.AiMessage
import com.lifeos.app.feature.ai.data.GeminiMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiMapperTest {
    @Test fun mapsSystemUserAssistantAndImage() {
        val req = GeminiMapper.toRequest(
            listOf(
                AiMessage("system", "be nice"),
                AiMessage("user", "hi"),
                AiMessage("assistant", "hello"),
                AiMessage("user", listOf(AiContentPart.text("solve"), AiContentPart.image("data:image/jpeg;base64,QUJD")))
            )
        )
        assertEquals("be nice", req.systemInstruction!!.parts[0].text)
        assertEquals(listOf("user", "model", "user"), req.contents.map { it.role })
        val last = req.contents.last().parts
        assertEquals("solve", last[0].text)
        assertEquals("image/jpeg", last[1].inlineData!!.mimeType)
        assertEquals("QUJD", last[1].inlineData!!.data)
    }

    @Test fun mergesConsecutiveSameRole() {
        val req = GeminiMapper.toRequest(listOf(AiMessage("user", "a"), AiMessage("user", "b")))
        assertEquals(1, req.contents.size)
        assertEquals(2, req.contents[0].parts.size)
        assertNull(req.systemInstruction)
    }

    @Test fun parsesDataUrlOnly() {
        assertNotNull(GeminiMapper.parseDataUrl("data:image/png;base64,AAAA"))
        assertNull(GeminiMapper.parseDataUrl("https://example.com/a.png"))
    }

    @Test fun oldProfileJsonWithoutProviderIsOpenAi() {
        val old = """[{"id":"a","name":"A","baseUrl":"https://a/v1","model":"m","apiKey":"k"}]"""
        val p = AiProfiles.fromJson(old).single()
        assertEquals(AiProvider.OPENAI, p.providerType)
    }

    @Test fun providerRoundTrip() {
        val g = AiProfile("g", "Gemini", AiProvider.GEMINI_NATIVE_BASE_URL, AiProvider.GEMINI_DEFAULT_MODEL, "k", AiProvider.GEMINI)
        assertEquals(AiProvider.GEMINI, AiProfiles.fromJson(AiProfiles.toJson(listOf(g))).single().providerType)
    }
}
