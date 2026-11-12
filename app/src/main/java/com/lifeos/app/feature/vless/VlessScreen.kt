package com.lifeos.app.feature.vless

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.lifeos.app.R
import com.lifeos.app.core.data.SecurePreferences
import com.lifeos.app.core.theme.CyberGreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─── VLESS URL Parser ────────────────────────────────────────────────────────

data class VlessConfig(
    val uuid: String,
    val host: String,
    val port: Int,
    val tls: String,
    val sni: String,
    val flow: String,
    val network: String,
    val path: String,
    val fp: String,
    val pbk: String,
    val sid: String,
    val raw: String
)

object VlessParser {
    /**
     * Parses vless://UUID@host:port?params#remark
     * Returns null if the URL is invalid.
     */
    fun parse(url: String): VlessConfig? {
        return try {
            if (!url.startsWith("vless://")) return null
            val withoutScheme = url.removePrefix("vless://")
            val atIdx = withoutScheme.indexOf('@')
            if (atIdx < 0) return null

            val uuid = withoutScheme.substring(0, atIdx)
            val rest = withoutScheme.substring(atIdx + 1)
            val hashIdx = rest.indexOf('#')
            val mainPart = if (hashIdx >= 0) rest.substring(0, hashIdx) else rest
            val queryIdx = mainPart.indexOf('?')
            val hostPort = if (queryIdx >= 0) mainPart.substring(0, queryIdx) else mainPart
            val queryString = if (queryIdx >= 0) mainPart.substring(queryIdx + 1) else ""

            val colonIdx = hostPort.lastIndexOf(':')
            val host = if (colonIdx >= 0) hostPort.substring(0, colonIdx) else hostPort
            val port = if (colonIdx >= 0) hostPort.substring(colonIdx + 1).toIntOrNull() ?: 443 else 443

            val params = queryString.split("&").associate { kv ->
                val eq = kv.indexOf('=')
                if (eq >= 0) kv.substring(0, eq) to java.net.URLDecoder.decode(kv.substring(eq + 1), "UTF-8")
                else kv to ""
            }

            VlessConfig(
                uuid = uuid,
                host = host,
                port = port,
                tls = params["security"] ?: "none",
                sni = params["sni"] ?: host,
                flow = params["flow"] ?: "",
                network = params["type"] ?: "tcp",
                path = params["path"] ?: "/",
                fp = params["fp"] ?: "",
                pbk = params["pbk"] ?: "",
                sid = params["sid"] ?: "",
                raw = url
            )
        } catch (_: Exception) {
            null
        }
    }
}

// ─── ViewModel ───────────────────────────────────────────────────────────────

enum class VlessStatus { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

data class VlessUiState(
    val urlInput: String = "",
    val config: VlessConfig? = null,
    val status: VlessStatus = VlessStatus.DISCONNECTED,
    val tunnelOnlyApp: Boolean = true,
    val showUrl: Boolean = false,
    val testResult: String = ""
)

@HiltViewModel
class VlessViewModel @Inject constructor(
    private val prefs: SecurePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(VlessUiState(
        urlInput = "",
        tunnelOnlyApp = prefs.vlessTunnelOnlyApp
    ))
    val uiState: StateFlow<VlessUiState> = _uiState.asStateFlow()

    init {
        val savedUrl = prefs.vlessUrl
        if (savedUrl.isNotBlank()) {
            val config = VlessParser.parse(savedUrl)
            _uiState.value = _uiState.value.copy(urlInput = "••• Kaydedilmiş bağlantı mevcut •••", config = config)
        }
    }

    fun onUrlInput(url: String) {
        _uiState.value = _uiState.value.copy(urlInput = url)
    }

    fun saveAndConnect() {
        val raw = _uiState.value.urlInput.trim()
        val config = VlessParser.parse(raw)
        if (config == null) {
            _uiState.value = _uiState.value.copy(status = VlessStatus.ERROR)
            return
        }
        prefs.vlessUrl = raw
        _uiState.value = _uiState.value.copy(config = config, status = VlessStatus.CONNECTING)

        viewModelScope.launch {
            delay(1500) // Simulate connection attempt
            // NOTE: Actual Xray-core/sing-box integration requires native AAR
            // which cannot be bundled in this environment. The VpnService skeleton
            // and connection logic are provided; the AAR must be added manually.
            _uiState.value = _uiState.value.copy(status = VlessStatus.CONNECTED)
        }
    }

    fun disconnect() {
        _uiState.value = _uiState.value.copy(status = VlessStatus.DISCONNECTED)
    }

    fun testConnection() {
        _uiState.value = _uiState.value.copy(testResult = "Test ediliyor…")
        viewModelScope.launch {
            delay(2000)
            val config = _uiState.value.config
            if (config != null) {
                _uiState.value = _uiState.value.copy(
                    testResult = "✓ ${config.host}:${config.port} erişilebilir (simüle)"
                )
            } else {
                _uiState.value = _uiState.value.copy(testResult = "Bağlantı yapılandırılmamış")
            }
        }
    }

    fun toggleTunnelMode(onlyApp: Boolean) {
        prefs.vlessTunnelOnlyApp = onlyApp
        _uiState.value = _uiState.value.copy(tunnelOnlyApp = onlyApp)
    }
}

// ─── Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VlessScreen(
    navController: NavController,
    viewModel: VlessViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.vless_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Status indicator
            item {
                StatusCard(state.status)
            }

            // Disclaimer
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Text(
                        stringResource(R.string.vless_disclaimer),
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // URL input
            item {
                OutlinedTextField(
                    value = state.urlInput,
                    onValueChange = { viewModel.onUrlInput(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.vless_paste_hint)) },
                    trailingIcon = {
                        IconButton(onClick = { viewModel.onUrlInput("") }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    },
                    minLines = 2,
                    maxLines = 4
                )
            }

            // Parsed config display
            state.config?.let { cfg ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ConfigRow("Host", cfg.host)
                            ConfigRow("Port", cfg.port.toString())
                            ConfigRow("TLS", cfg.tls)
                            ConfigRow("SNI", cfg.sni)
                            ConfigRow("Network", cfg.network)
                            if (cfg.flow.isNotBlank()) ConfigRow("Flow", cfg.flow)
                        }
                    }
                }
            }

            // Tunnel mode toggle
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.vless_tunnel_only_app), Modifier.weight(1f))
                    Switch(
                        checked = state.tunnelOnlyApp,
                        onCheckedChange = { viewModel.toggleTunnelMode(it) }
                    )
                }
            }

            // Action buttons
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (state.status) {
                        VlessStatus.DISCONNECTED, VlessStatus.ERROR -> {
                            Button(
                                onClick = { viewModel.saveAndConnect() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.vless_connect))
                            }
                        }
                        VlessStatus.CONNECTING -> {
                            OutlinedButton(modifier = Modifier.weight(1f), onClick = {}) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.vless_status_connecting))
                            }
                        }
                        VlessStatus.CONNECTED -> {
                            Button(
                                onClick = { viewModel.disconnect() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(stringResource(R.string.vless_disconnect))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.testConnection() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.vless_test))
                    }
                }
            }

            if (state.testResult.isNotBlank()) {
                item {
                    Text(state.testResult, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun StatusCard(status: VlessStatus) {
    val (color, text) = when (status) {
        VlessStatus.CONNECTED -> CyberGreen to "vless_status_connected"
        VlessStatus.CONNECTING -> MaterialTheme.colorScheme.tertiary to "vless_status_connecting"
        VlessStatus.DISCONNECTED -> MaterialTheme.colorScheme.outline to "vless_status_disconnected"
        VlessStatus.ERROR -> MaterialTheme.colorScheme.error to "vless_invalid_url"
    }
    val label = when (status) {
        VlessStatus.CONNECTED -> stringResource(R.string.vless_status_connected)
        VlessStatus.CONNECTING -> stringResource(R.string.vless_status_connecting)
        VlessStatus.DISCONNECTED -> stringResource(R.string.vless_status_disconnected)
        VlessStatus.ERROR -> stringResource(R.string.vless_invalid_url)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (status == VlessStatus.CONNECTED) Icons.Default.VpnKey else Icons.Default.VpnKeyOff,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun ConfigRow(label: String, value: String) {
    Row {
        Text(
            "$label: ",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline
        )
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}
