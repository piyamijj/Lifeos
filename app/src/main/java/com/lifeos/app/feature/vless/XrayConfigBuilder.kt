package com.lifeos.app.feature.vless

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject

/**
 * Builds an Xray-core JSON config from a [VlessConfig]: local SOCKS inbound + one VLESS outbound.
 * Pure Kotlin so it can be unit-tested without Android. Structure follows the Xray docs;
 * it has NOT been run against a real Xray core (unverified).
 */
object XrayConfigBuilder {
    const val SOCKS_PORT = 10808

    /**
     * @param tunFd when non-null (Android VpnService TUN fd), adds Xray's native `tun` inbound and
     * passes the fd via root `env["xray.tun.fd"]` as described in the libXray README (API v3).
     */
    fun build(c: VlessConfig, socksPort: Int = SOCKS_PORT, tunFd: Int? = null): String {
        val root = JsonObject()
        root.add("log", JsonObject().apply { addProperty("loglevel", "warning") })
        if (tunFd != null) {
            root.add("env", JsonObject().apply { addProperty("xray.tun.fd", tunFd.toString()) })
        }
        root.add("dns", JsonObject().apply {
            add("servers", JsonArray().apply { add("1.1.1.1"); add("8.8.8.8") })
        })

        val sniffing = JsonObject().apply {
            addProperty("enabled", true)
            add("destOverride", JsonArray().apply { add("http"); add("tls") })
        }
        root.add("inbounds", JsonArray().apply {
            if (tunFd != null) add(JsonObject().apply {
                addProperty("tag", "tun-in")
                addProperty("protocol", "tun")
                add("settings", JsonObject().apply {
                    addProperty("name", "xray0")
                    addProperty("mtu", 1500)
                })
                add("sniffing", sniffing)
            })
            add(JsonObject().apply {
                addProperty("tag", "socks-in")
                addProperty("listen", "127.0.0.1")
                addProperty("port", socksPort)
                addProperty("protocol", "socks")
                add("settings", JsonObject().apply { addProperty("udp", true) })
                add("sniffing", sniffing)
            })
        })

        val user = JsonObject().apply {
            addProperty("id", c.uuid)
            addProperty("encryption", c.encryption.ifEmpty { "none" })
            if (c.flow.isNotEmpty()) addProperty("flow", c.flow)
        }
        val stream = JsonObject().apply {
            addProperty("network", c.type.ifEmpty { "tcp" })
            val sec = c.security.ifEmpty { "none" }
            addProperty("security", sec)
            when (sec) {
                "tls" -> add("tlsSettings", JsonObject().apply {
                    addProperty("serverName", c.sni.ifEmpty { c.host })
                    if (c.fp.isNotEmpty()) addProperty("fingerprint", c.fp)
                })
                "reality" -> add("realitySettings", JsonObject().apply {
                    addProperty("serverName", c.sni)
                    addProperty("fingerprint", c.fp.ifEmpty { "chrome" })
                    addProperty("publicKey", c.pbk)
                    addProperty("shortId", c.sid)
                    if (c.spx.isNotEmpty()) addProperty("spiderX", c.spx)
                })
            }
            if (c.type == "ws") add("wsSettings", JsonObject().apply {
                addProperty("path", c.path.ifEmpty { "/" })
            })
        }
        val outbound = JsonObject().apply {
            addProperty("tag", "proxy")
            addProperty("protocol", "vless")
            add("settings", JsonObject().apply {
                add("vnext", JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("address", c.host)
                        addProperty("port", c.port)
                        add("users", JsonArray().apply { add(user) })
                    })
                })
            })
            add("streamSettings", stream)
        }
        root.add("outbounds", JsonArray().apply {
            add(outbound)
            add(JsonObject().apply { addProperty("tag", "direct"); addProperty("protocol", "freedom") })
        })
        return GsonBuilder().disableHtmlEscaping().create().toJson(root)
    }
}
