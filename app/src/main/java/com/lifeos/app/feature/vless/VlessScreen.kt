package com.lifeos.app.feature.vless

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import android.content.Context
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─── ViewModel ───────────────────────────────────────────────────────────────

enum class VlessStatus { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

data class VlessUiState(
    val urlInput: String = "",
    val config: VlessConfig? = null,
    val status: VlessStatus = VlessStatus.DISCONNECTED,
    val tunnelOnlyApp: Boolean = true,
    val showUrl: Boolean = false,
    val testResult: String = "",
    val usingDefault: Boolean = false,
    val hasDefault: Boolean = false
)

@HiltViewModel
class VlessViewModel @Inject constructor(
    private val prefs: SecurePreferences,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(VlessUiState(
        urlInput = "",
        tunnelOnlyApp = prefs.vlessTunnelOnlyApp
    ))
    val uiState: StateFlow<VlessUiState> = _uiState.asStateFlow()

    init {
        _uiState.value = _uiState.value.copy(hasDefault = prefs.vlessDefaultUrl.isNotBlank(), usingDefault = prefs.isUsingDefaultVless)
        val savedUrl = prefs.vlessUrl
        if (savedUrl.isNotBlank()) {
            val config = VlessParser.parse(savedUrl)
            _uiState.value = _uiState.value.copy(urlInput = str(if (prefs.isUsingDefaultVless) R.string.vless_default_placeholder else R.string.vless_saved_placeholder), config = config)
        }
        val diagPrefs = context.getSharedPreferences(LifeOsVpnService.DIAG_PREFS, Context.MODE_PRIVATE)
        if (diagPrefs.getString(LifeOsVpnService.DIAG_KEY, null) == "xray_start") {
            diagPrefs.edit().putString(LifeOsVpnService.DIAG_KEY, "crashed").commit()
            _uiState.value = _uiState.value.copy(
                status = VlessStatus.ERROR,
                testResult = str(R.string.vless_prev_crash)
            )
        }
        // Mirror the real VpnService state.
        viewModelScope.launch {
            LifeOsVpnService.status.collect { s ->
                _uiState.value = _uiState.value.copy(status = s)
            }
        }
        viewModelScope.launch {
            LifeOsVpnService.lastError.collect { e ->
                if (e != null) _uiState.value = _uiState.value.copy(testResult = e)
            }
        }
    }

    fun onUrlInput(url: String) {
        // If the user types/pastes over the placeholder, keep only the pasted link.
        val clean = if (url.startsWith("•••") && url.contains("vless://")) url.substring(url.indexOf("vless://")) else url
        _uiState.value = _uiState.value.copy(urlInput = clean)
    }

    /** Validates and saves the URL. Returns true if the VPN service may be started. */
    fun prepareConnect(): Boolean {
        val typed = _uiState.value.urlInput.trim()
        val usingPlaceholder = typed.startsWith("•••") || typed.isEmpty()
        val raw = if (usingPlaceholder) prefs.vlessUrl else typed
        val config = VlessParser.parse(raw)
        if (config == null) {
            _uiState.value = _uiState.value.copy(
                status = VlessStatus.ERROR, testResult = str(R.string.vless_invalid_url)
            )
            return false
        }
        // Pasting the built-in link again means "use the default", so later default changes still apply.
        if (!usingPlaceholder) prefs.vlessUserUrl = if (raw == prefs.vlessDefaultUrl.trim()) "" else raw
        _uiState.value = _uiState.value.copy(config = config, testResult = "", usingDefault = prefs.isUsingDefaultVless)
        return true
    }

    /** Drops the user's own link and goes back to the built-in default (if any). */
    fun resetToDefault() {
        prefs.vlessUserUrl = ""
        val d = prefs.vlessDefaultUrl
        _uiState.value = _uiState.value.copy(
            urlInput = if (d.isNotBlank()) str(R.string.vless_default_placeholder) else "",
            config = VlessParser.parse(d),
            usingDefault = d.isNotBlank(),
            testResult = ""
        )
    }

    private fun str(resId: Int, vararg args: Any): String =
        com.lifeos.app.core.theme.LocaleUtil.string(context, prefs.appLocale, resId, *args)

    fun connect() = LifeOsVpnService.start(context)

    fun disconnect() = LifeOsVpnService.stop(context)

    /** Real TCP reachability check of the VLESS server (not a proxy/handshake test). */
    fun testConnection() {
        val config = _uiState.value.config
        if (config == null) {
            _uiState.value = _uiState.value.copy(testResult = str(R.string.vless_err_not_configured))
            return
        }
        _uiState.value = _uiState.value.copy(testResult = str(R.string.vless_test_running))
        viewModelScope.launch {
            val ms = withContext(Dispatchers.IO) {
                runCatching {
                    val start = System.nanoTime()
                    java.net.Socket().use { it.connect(java.net.InetSocketAddress(config.host, config.port), 5000) }
                    (System.nanoTime() - start) / 1_000_000
                }.getOrNull()
            }
            _uiState.value = _uiState.value.copy(
                testResult = if (ms != null) str(R.string.vless_test_ok, config.host, config.port, ms)
                else str(R.string.vless_test_fail, config.host, config.port)
            )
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
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val vpnPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) viewModel.connect()
    }
    val onConnectClick = {
        if (viewModel.prepareConnect()) {
            val intent = VpnService.prepare(context)
            if (intent == null) viewModel.connect() else vpnPermission.launch(intent)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.vless_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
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
                TextButton(onClick = { clipboard.getText()?.text?.let { viewModel.onUrlInput(it.trim()) } }) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.vless_paste_clipboard))
                }
                if (state.hasDefault && !state.usingDefault) {
                    TextButton(onClick = { viewModel.resetToDefault() }) { Text(stringResource(R.string.vless_reset_default)) }
                }
                if (state.usingDefault) {
                    Text(stringResource(R.string.vless_using_default_note), style = MaterialTheme.typography.bodySmall)
                }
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
                            ConfigRow("TLS", cfg.security.ifEmpty { "none" })
                            ConfigRow("SNI", cfg.sni)
                            ConfigRow("Network", cfg.type)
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
                                onClick = { onConnectClick() },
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
