package com.lifeos.app

import com.lifeos.app.feature.vless.VlessParser
import org.junit.Assert.*
import org.junit.Test

class VlessParserTest {

    @Test
    fun `parse valid vless url`() {
        val url = "vless://550e8400-e29b-41d4-a716-446655440000@example.com:443" +
            "?security=tls&sni=example.com&type=ws&path=%2Fvless#MyProxy"
        val config = VlessParser.parse(url)
        assertNotNull(config)
        assertEquals("550e8400-e29b-41d4-a716-446655440000", config!!.uuid)
        assertEquals("example.com", config.host)
        assertEquals(443, config.port)
        assertEquals("tls", config.security)
        assertEquals("example.com", config.sni)
        assertEquals("ws", config.type)
        assertEquals("/vless", config.path)
        assertEquals("MyProxy", config.remark)
    }

    @Test
    fun `parse invalid url returns null`() {
        assertNull(VlessParser.parse("https://not-vless.com"))
        assertNull(VlessParser.parse("vless://no-at-sign"))
        assertNull(VlessParser.parse(""))
    }

    @Test
    fun `parse url with default port`() {
        val url = "vless://uuid@host.com:8443?security=none#Test"
        val config = VlessParser.parse(url)
        assertNotNull(config)
        assertEquals(8443, config!!.port)
    }
}
