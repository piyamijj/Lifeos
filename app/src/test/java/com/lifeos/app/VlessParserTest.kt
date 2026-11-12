package com.lifeos.app

import com.lifeos.app.feature.vless.VlessParser
import org.junit.Assert.*
import org.junit.Test

class VlessParserTest {

    private val validUrl = "vless://550e8400-e29b-41d4-a716-446655440000@example.com:443?security=tls&sni=example.com&type=ws&path=%2Fvless&flow=xtls-rprx-vision#MyProxy"

    @Test
    fun `parses valid vless url`() {
        val config = VlessParser.parse(validUrl)
        assertNotNull(config)
        assertEquals("550e8400-e29b-41d4-a716-446655440000", config!!.uuid)
        assertEquals("example.com", config.host)
        assertEquals(443, config.port)
        assertEquals("tls", config.tls)
        assertEquals("example.com", config.sni)
        assertEquals("ws", config.network)
        assertEquals("/vless", config.path)
        assertEquals("xtls-rprx-vision", config.flow)
    }

    @Test
    fun `returns null for invalid url`() {
        assertNull(VlessParser.parse("https://not-vless.com"))
        assertNull(VlessParser.parse(""))
        assertNull(VlessParser.parse("vless://"))
    }

    @Test
    fun `parses url without query params`() {
        val simple = "vless://uuid123@host.example.com:8443"
        val config = VlessParser.parse(simple)
        assertNotNull(config)
        assertEquals("host.example.com", config!!.host)
        assertEquals(8443, config.port)
    }

    @Test
    fun `parses tcp with reality`() {
        val realityUrl = "vless://uuid@host.com:443?security=reality&sni=myhost.com&pbk=pubkey&sid=shortid&fp=chrome&flow=xtls-rprx-vision&type=tcp"
        val config = VlessParser.parse(realityUrl)
        assertNotNull(config)
        assertEquals("reality", config!!.tls)
        assertEquals("pubkey", config.pbk)
        assertEquals("shortid", config.sid)
        assertEquals("chrome", config.fp)
    }
}
