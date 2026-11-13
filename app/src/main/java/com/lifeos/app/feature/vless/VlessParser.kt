package com.lifeos.app.feature.vless

data class VlessConfig(
    val uuid: String,
    val host: String,
    val port: Int,
    val security: String,
    val sni: String,
    val type: String,
    val path: String,
    val flow: String,
    val fp: String,
    val pbk: String,
    val sid: String,
    val remark: String,
    /** Reality SpiderX (spx). */
    val spx: String = "",
    /** VLESS encryption ("none" unless the link sets a VLESS-encryption string). */
    val encryption: String = "none",
    /** Share-link hint support-x25519mlkem768=true: no Xray field exists; Chrome uTLS already offers X25519MLKEM768. */
    val supportsMlkem: Boolean = false
)

object VlessParser {
    fun parse(url: String): VlessConfig? {
        val url = url.trim()
        if (!url.startsWith("vless://")) return null
        return try {
            val withoutScheme = url.removePrefix("vless://")
            val atIdx = withoutScheme.indexOf('@')
            if (atIdx < 0) return null
            val uuid = withoutScheme.substring(0, atIdx)
            val rest = withoutScheme.substring(atIdx + 1)
            val hashIdx = rest.indexOf('#')
            val main = if (hashIdx >= 0) rest.substring(0, hashIdx) else rest
            val remark = if (hashIdx >= 0) java.net.URLDecoder.decode(rest.substring(hashIdx + 1), "UTF-8") else ""
            val queryIdx = main.indexOf('?')
            val hostPort = if (queryIdx >= 0) main.substring(0, queryIdx) else main
            val query = if (queryIdx >= 0) main.substring(queryIdx + 1) else ""
            val colonIdx = hostPort.lastIndexOf(':')
            val host = (if (colonIdx >= 0) hostPort.substring(0, colonIdx) else hostPort).trim('[', ']')
            val port = if (colonIdx >= 0) hostPort.substring(colonIdx + 1).toIntOrNull() ?: 443 else 443
            val params = query.split('&').associate { kv ->
                val eq = kv.indexOf('=')
                if (eq >= 0) kv.substring(0, eq) to java.net.URLDecoder.decode(kv.substring(eq + 1), "UTF-8")
                else kv to ""
            }
            VlessConfig(
                uuid = uuid, host = host, port = port,
                security = params["security"] ?: "",
                sni = params["sni"] ?: "",
                type = params["type"] ?: "tcp",
                path = params["path"] ?: "",
                flow = params["flow"] ?: "",
                fp = params["fp"] ?: "",
                pbk = params["pbk"] ?: "",
                sid = params["sid"] ?: "",
                remark = remark,
                spx = params["spx"] ?: "",
                encryption = params["encryption"]?.ifEmpty { null } ?: "none",
                supportsMlkem = params["support-x25519mlkem768"] == "true"
            )
        } catch (_: Exception) { null }
    }
}
