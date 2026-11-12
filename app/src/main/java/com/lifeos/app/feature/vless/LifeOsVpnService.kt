package com.lifeos.app.feature.vless

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import com.lifeos.app.core.data.SecurePreferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * LifeOS VLESS VpnService skeleton.
 *
 * This service establishes a local TUN interface and routes the app's
 * (or all) traffic through the configured VLESS endpoint.
 *
 * Integration notes (manual step required):
 * 1. Add the Xray-core or sing-box Android AAR to app/libs/
 * 2. Add `implementation(files("libs/libXray.aar"))` to app/build.gradle.kts
 * 3. Implement startProxy() using the core library's API to:
 *    a. Generate a JSON config from VlessConfig
 *    b. Start the core
 *    c. Bind the local SOCKS5/HTTP proxy to the TUN interface
 *
 * The service skeleton, permission declaration, and notification channel
 * are fully wired — only the native core call is stubbed.
 */
@AndroidEntryPoint
class LifeOsVpnService : VpnService() {

    @Inject
    lateinit var prefs: SecurePreferences

    private var vpnInterface: ParcelFileDescriptor? = null

    companion object {
        const val ACTION_START = "com.lifeos.app.VLESS_START"
        const val CORE_AVAILABLE = false
        const val ACTION_STOP = "com.lifeos.app.VLESS_STOP"

        fun start(context: android.content.Context) {
            context.startService(Intent(context, LifeOsVpnService::class.java).apply {
                action = ACTION_START
            })
        }

        fun stop(context: android.content.Context) {
            context.startService(Intent(context, LifeOsVpnService::class.java).apply {
                action = ACTION_STOP
            })
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn()
                stopSelf()
            }
            else -> startVpn()
        }
        return START_STICKY
    }

    private fun startVpn() {
        val vlessUrl = prefs.vlessUrl
        val config = VlessParser.parse(vlessUrl) ?: return

        // No proxy core bundled yet: a default-route TUN would blackhole all traffic.
        if (!CORE_AVAILABLE) { stopSelf(); return }

        // Build the TUN interface
        val builder = Builder()
            .setSession("LifeOS VLESS")
            .addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1")
            .setMtu(1500)

        if (prefs.vlessTunnelOnlyApp) {
            // Only tunnel this app's traffic
            builder.addAllowedApplication(packageName)
        }

        vpnInterface = builder.establish()

        // TODO: Start Xray/sing-box core with config
        // val xrayConfig = generateXrayConfig(config)
        // LibXray.startXray(xrayConfig)
    }

    private fun stopVpn() {
        vpnInterface?.close()
        vpnInterface = null
        // LibXray.stopXray()
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }
}
