package com.lifeos.app.feature.vless

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import com.lifeos.app.R
import com.lifeos.app.core.data.SecurePreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * VpnService that creates a TUN and hands its fd to Xray (libXray) through the native `tun`
 * inbound. Traffic scope:
 *  - "only this app" (default): only LifeOS's own traffic (in-app browser/WebView, AI chat,
 *    RSS) goes through the tunnel;
 *  - otherwise all device traffic.
 * Xray's own outbound sockets are excluded from the VPN via protect() (libXray DialerController),
 * so no routing loop occurs.
 *
 * NOT verified by compiling/running. Requires the user's VPN consent (VpnService.prepare) before
 * start; VlessScreen requests it.
 */
@AndroidEntryPoint
class LifeOsVpnService : VpnService() {

    @Inject
    lateinit var prefs: SecurePreferences

    @Inject
    lateinit var httpClient: okhttp3.OkHttpClient

    /** Connections opened before the switch stay on the old network, so AI/RSS requests must not reuse them. */
    private fun dropOldConnections() = runCatching { httpClient.connectionPool.evictAll() }

    private var vpnInterface: ParcelFileDescriptor? = null
    private var core: ProxyCore = NoopProxyCore
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()

    private fun str(resId: Int, vararg args: Any): String =
        com.lifeos.app.core.theme.LocaleUtil.string(this, prefs.appLocale, resId, *args)

    private fun diag(stage: String) {
        getSharedPreferences(DIAG_PREFS, MODE_PRIVATE).edit().putString(DIAG_KEY, stage).commit()
    }

    companion object {
        const val DIAG_PREFS = "vless_diag"
        const val DIAG_KEY = "stage"
        const val ACTION_START = "com.lifeos.app.VLESS_START"
        const val ACTION_STOP = "com.lifeos.app.VLESS_STOP"

        private val _status = MutableStateFlow(VlessStatus.DISCONNECTED)
        val status: StateFlow<VlessStatus> = _status.asStateFlow()
        private val _lastError = MutableStateFlow<String?>(null)
        val lastError: StateFlow<String?> = _lastError.asStateFlow()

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
            else -> worker.execute {
                try {
                    startVpn()
                } catch (t: Throwable) {
                    fail(str(R.string.vless_err_unexpected, "${t.javaClass.simpleName}: ${t.message}"))
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun fail(message: String) {
        diag("failed")
        _lastError.value = message
        _status.value = VlessStatus.ERROR
        stopVpn(keepStatus = true)
        stopSelf()
    }

    private fun startVpn() {
        if (_status.value == VlessStatus.CONNECTED) return
        _lastError.value = null
        _status.value = VlessStatus.CONNECTING

        val config = VlessParser.parse(prefs.vlessUrl)
            ?: return fail(str(R.string.vless_invalid_url))

        core = LibXrayCore(applicationContext)
        if (!core.isAvailable) return fail(str(R.string.vless_err_core_missing))

        val builder = Builder()
            .setSession("LifeOS VLESS")
            .addAddress("172.19.0.1", 30)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1")
            .setMtu(1500)
        runCatching { builder.addAddress("fdfe:dcba:9876::1", 126); builder.addRoute("::", 0) }

        if (prefs.vlessTunnelOnlyApp) {
            runCatching { builder.addAllowedApplication(packageName) }
        }

        val pfd = builder.establish() ?: return fail(str(R.string.vless_err_no_permission))
        vpnInterface = pfd

        // Xray takes ownership of the fd it receives, so give it a duplicate.
        val xrayFd = try {
            ParcelFileDescriptor.dup(pfd.fileDescriptor).detachFd()
        } catch (e: Exception) {
            return fail(str(R.string.vless_err_fd, "${e.message}"))
        }

        val json = XrayConfigBuilder.build(config, tunFd = xrayFd)
        diag("xray_start") // if the process dies natively inside Xray, the next launch reports it
        val result = core.start(json) { fd -> protect(fd) }
        diag(if (result.isSuccess) "ok" else "failed")
        if (result.isFailure) {
            runCatching { ParcelFileDescriptor.adoptFd(xrayFd).close() }
            return fail(str(R.string.vless_err_start, "${result.exceptionOrNull()?.cause?.message ?: result.exceptionOrNull()?.message}"))
        }
        dropOldConnections()
        _status.value = VlessStatus.CONNECTED
    }

    private fun stopVpn(keepStatus: Boolean = false) {
        runCatching { core.stop() }
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        dropOldConnections()
        if (!keepStatus) _status.value = VlessStatus.DISCONNECTED
    }

    override fun onRevoke() {
        stopVpn()
        stopSelf()
    }

    override fun onDestroy() {
        stopVpn(keepStatus = _status.value == VlessStatus.ERROR)
        super.onDestroy()
    }
}
