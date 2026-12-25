package com.lifeos.app

import com.google.gson.JsonParser
import com.lifeos.app.feature.vless.VlessParser
import com.lifeos.app.feature.vless.XrayConfigBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses FAKE uuid / keys / host only (documentation range IP). */
class VlessRealityTest {
    private val url = "vless://00000000-1111-2222-3333-444444444444@203.0.113.7:443" +
        "?type=tcp&encryption=none&security=reality&support-x25519mlkem768=true" +
        "&pbk=FAKEPUBLICKEYfakepublickeyFAKEPUBLICKEY0000000&fp=chrome&sni=www.example.com" +
        "&sid=abcd1234&spx=%2Ffakepath123&flow=xtls-rprx-vision#VLESS-Reality-Vision"

    @Test fun parsesAllRealityFields() {
        val c = VlessParser.parse(url)!!
        assertEquals("00000000-1111-2222-3333-444444444444", c.uuid)
        assertEquals("203.0.113.7", c.host)
        assertEquals(443, c.port)
        assertEquals("reality", c.security)
        assertEquals("tcp", c.type)
        assertEquals("chrome", c.fp)
        assertEquals("www.example.com", c.sni)
        assertEquals("abcd1234", c.sid)
        assertEquals("/fakepath123", c.spx)
        assertEquals("xtls-rprx-vision", c.flow)
        assertEquals("none", c.encryption)
        assertEquals("FAKEPUBLICKEYfakepublickeyFAKEPUBLICKEY0000000", c.pbk)
        assertTrue(c.supportsMlkem)
        assertEquals("VLESS-Reality-Vision", c.remark)
    }

    @Test fun trimsWhitespaceFromPaste() {
        assertNotNull(VlessParser.parse("  \n$url \n"))
    }

    @Test fun xrayConfigHasRealitySettings() {
        val o = JsonParser.parseString(XrayConfigBuilder.build(VlessParser.parse(url)!!, tunFd = 7)).asJsonObject
        val out = o.getAsJsonArray("outbounds")[0].asJsonObject
        val user = out.getAsJsonObject("settings").getAsJsonArray("vnext")[0].asJsonObject
            .getAsJsonArray("users")[0].asJsonObject
        assertEquals("xtls-rprx-vision", user["flow"].asString)
        assertEquals("none", user["encryption"].asString)
        val ss = out.getAsJsonObject("streamSettings")
        assertEquals("tcp", ss["network"].asString)
        assertEquals("reality", ss["security"].asString)
        val r = ss.getAsJsonObject("realitySettings")
        assertEquals("www.example.com", r["serverName"].asString)
        assertEquals("chrome", r["fingerprint"].asString)
        assertEquals("abcd1234", r["shortId"].asString)
        assertEquals("/fakepath123", r["spiderX"].asString)
        assertEquals("FAKEPUBLICKEYfakepublickeyFAKEPUBLICKEY0000000", r["publicKey"].asString)
    }

    /** Field order and empty headerType as exported by common panels. */
    @Test fun emptyHeaderTypeAndMissingSpxAreHandled() {
        val link = "vless://00000000-1111-2222-3333-444444444444@203.0.113.7:443?security=reality&encryption=none" +
            "&pbk=FAKEPUB&headerType=&fp=chrome&type=tcp&flow=xtls-rprx-vision&sni=www.example.com&sid=abcd1234#x"
        val c = VlessParser.parse(link)!!
        assertEquals("tcp", c.type)
        assertEquals("xtls-rprx-vision", c.flow)
        assertEquals("www.example.com", c.sni)
        val ss = JsonParser.parseString(XrayConfigBuilder.build(c)).asJsonObject
            .getAsJsonArray("outbounds")[0].asJsonObject.getAsJsonObject("streamSettings")
        assertTrue(!ss.has("tcpSettings"))
        assertTrue(!ss.getAsJsonObject("realitySettings").has("spiderX"))
        assertEquals("abcd1234", ss.getAsJsonObject("realitySettings")["shortId"].asString)
    }
}
