package com.lifeos.app.feature.vless

/** Abstraction over the native proxy core (libXray / sing-box). */
interface ProxyCore {
    /** True only when a real core is bundled and usable. */
    val isAvailable: Boolean
    fun start(xrayJson: String): Result<Unit>
    fun stop()
}

/** Default until the libXray AAR is added: reports unavailable, never pretends to run. */
object NoopProxyCore : ProxyCore {
    override val isAvailable = false
    override fun start(xrayJson: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("libXray core is not bundled"))
    override fun stop() = Unit
}
