package com.lifeos.app.feature.vless

import android.content.Context
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/**
 * [ProxyCore] backed by XTLS/libXray (API version 3).
 *
 * libXray is called through reflection so the app still compiles when app/libs/libXray.aar
 * is absent (local builds); CI downloads the AAR with scripts/fetch-libxray.sh.
 *
 * Signatures used (taken from libXray v26.11.9 libXray-sources.jar and its README):
 *  - static String libXray.LibXray.invoke(String requestJSON)
 *  - static void libXray.LibXray.registerDialerController(libXray.DialerController)
 *  - static void libXray.LibXray.setDNS(libXray.DialerController, String server) / resetDNS()
 *  - interface libXray.DialerController { boolean protectFd(long) }
 *  - request: {"apiVersion":3,"method":"runXray","payload":{"xrayJson":"<json string>"}}
 *  - response: {"success":bool,"data":...,"error":"..."}
 * NOT verified by compiling/running (no JDK/device in the authoring environment).
 */
class LibXrayCore(private val context: Context) : ProxyCore {

    private val libClass: Class<*>? = runCatching { Class.forName("libXray.LibXray") }.getOrNull()
    private var controller: Any? = null // strong ref: Go holds only a handle

    override val isAvailable: Boolean get() = libClass != null

    override fun start(xrayJson: String, protect: (Int) -> Boolean): Result<Unit> = runCatching {
        val lib = libClass ?: error("libXray AAR is not bundled in this build")
        runCatching {
            Class.forName("go.Seq").getMethod("setContext", Context::class.java)
                .invoke(null, context.applicationContext)
        }
        val dialerIface = Class.forName("libXray.DialerController")
        val handler = InvocationHandler { proxy, method, args ->
            when (method.name) {
                "protectFd" -> protect((args[0] as Long).toInt())
                "hashCode" -> System.identityHashCode(proxy)
                "equals" -> proxy === args?.getOrNull(0)
                "toString" -> "LifeOsDialerController"
                else -> null
            }
        }
        val ctrl = Proxy.newProxyInstance(dialerIface.classLoader, arrayOf(dialerIface), handler)
        controller = ctrl
        lib.getMethod("registerDialerController", dialerIface).invoke(null, ctrl)
        // Make Go's resolver use a VPN-aware DNS server with protected sockets.
        lib.getMethod("setDNS", dialerIface, String::class.java).invoke(null, ctrl, DNS_SERVER)

        val request = JsonObject().apply {
            addProperty("apiVersion", API_VERSION)
            addProperty("method", "runXray")
            add("payload", JsonObject().apply { addProperty("xrayJson", xrayJson) })
        }
        checkResponse(invoke(lib, request))
    }

    override fun stop() {
        val lib = libClass ?: return
        runCatching {
            val request = JsonObject().apply {
                addProperty("apiVersion", API_VERSION)
                addProperty("method", "stopXray")
            }
            invoke(lib, request)
        }
        runCatching { lib.getMethod("resetDNS").invoke(null) }
        controller = null
    }

    private fun invoke(lib: Class<*>, request: JsonObject): String =
        lib.getMethod("invoke", String::class.java).invoke(null, request.toString()) as String

    private fun checkResponse(response: String) {
        val o = JsonParser.parseString(response).asJsonObject
        if (!(o.get("success")?.asBoolean ?: false)) {
            error(o.get("error")?.takeIf { !it.isJsonNull }?.asString ?: "libXray: unknown error")
        }
    }

    companion object {
        const val API_VERSION = 3
        const val DNS_SERVER = "1.1.1.1:53"
    }
}
