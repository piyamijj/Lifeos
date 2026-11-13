package com.lifeos.app.feature.vless

/** Abstraction over the native proxy core (libXray). */
interface ProxyCore {
    /** True only when the libXray AAR is bundled in this build. */
    val isAvailable: Boolean

    /**
     * Starts Xray with [xrayJson]. [protect] must exclude a socket fd from the VPN
     * (VpnService.protect) so Xray's own outbound connections do not loop into the TUN.
     */
    fun start(xrayJson: String, protect: (Int) -> Boolean): Result<Unit>

    fun stop()
}

/** Used when the libXray AAR is not bundled: reports unavailable, never pretends to run. */
object NoopProxyCore : ProxyCore {
    override val isAvailable = false
    override fun start(xrayJson: String, protect: (Int) -> Boolean): Result<Unit> =
        Result.failure(UnsupportedOperationException("libXray AAR is not bundled in this build"))
    override fun stop() = Unit
}
