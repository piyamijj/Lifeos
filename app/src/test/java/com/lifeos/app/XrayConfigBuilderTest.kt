package com.lifeos.app

import com.google.gson.JsonParser
import com.lifeos.app.feature.vless.VlessParser
import com.lifeos.app.feature.vless.XrayConfigBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XrayConfigBuilderTest {
    private fun json(url: String) =
        JsonParser.parseString(XrayConfigBuilder.build(VlessParser.parse(url)!!)).asJsonObject

    @Test fun tlsWsConfig() {
        val o = json("vless://u-1@example.com:443?security=tls&sni=s.com&type=ws&path=%2Fv#x")
        val out = o.getAsJsonArray("outbounds")[0].asJsonObject
        assertEquals("vless", out["protocol"].asString)
        val ss = out.getAsJsonObject("streamSettings")
        assertEquals("ws", ss["network"].asString)
        assertEquals("s.com", ss.getAsJsonObject("tlsSettings")["serverName"].asString)
        assertEquals("/v", ss.getAsJsonObject("wsSettings")["path"].asString)
        val vnext = out.getAsJsonObject("settings").getAsJsonArray("vnext")[0].asJsonObject
        assertEquals("example.com", vnext["address"].asString)
        assertEquals(443, vnext["port"].asInt)
    }

    @Test fun realityConfig() {
        val o = json("vless://u-1@h.com:443?security=reality&sni=a.com&pbk=PUB&sid=ab&fp=chrome&flow=xtls-rprx-vision")
        val ss = o.getAsJsonArray("outbounds")[0].asJsonObject.getAsJsonObject("streamSettings")
        assertEquals("PUB", ss.getAsJsonObject("realitySettings")["publicKey"].asString)
        assertTrue(o.getAsJsonArray("inbounds")[0].asJsonObject["port"].asInt == XrayConfigBuilder.SOCKS_PORT)
    }
}

class XrayConfigBuilderTunTest {
    @Test fun tunInboundAndEnvWhenFdGiven() {
        val c = VlessParser.parse("vless://u-1@h.com:443?security=tls&sni=h.com")!!
        val o = JsonParser.parseString(XrayConfigBuilder.build(c, tunFd = 42)).asJsonObject
        assertEquals("42", o.getAsJsonObject("env")["xray.tun.fd"].asString)
        assertEquals("tun", o.getAsJsonArray("inbounds")[0].asJsonObject["protocol"].asString)
    }

    @Test fun noTunWithoutFd() {
        val c = VlessParser.parse("vless://u-1@h.com:443")!!
        val o = JsonParser.parseString(XrayConfigBuilder.build(c)).asJsonObject
        assertTrue(!o.has("env"))
    }
}
