package com.lifeos.app.feature.browser

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.lifeos.app.R

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    navController: NavController,
    viewModel: BrowserViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val lastRequested = remember { arrayOf("") }
    val blockedTitle = stringResource(R.string.browser_blocked_title)
    val blockedBody = stringResource(R.string.browser_blocked_body)
    // Loads [target], or a small notice page when child-safety mode blocks it.
    fun safeLoad(view: WebView, target: String) {
        val u = com.lifeos.app.core.safety.ChildSafety.normalizeUrl(target)
        if (viewModel.childSafety && !com.lifeos.app.core.safety.ChildSafety.isUrlAllowed(u)) {
            val html = "<html><body style=\"font-family:sans-serif;text-align:center;padding:40px\"><h2>" +
                android.text.TextUtils.htmlEncode(blockedTitle) + "</h2><p>" +
                android.text.TextUtils.htmlEncode(blockedBody) + "</p></body></html>"
            view.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        } else {
            view.loadUrl(u)
        }
    }
    var url by remember { mutableStateOf("https://www.google.com") }
    var inputUrl by remember { mutableStateOf("https://www.google.com") }
    var progress by remember { mutableFloatStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = inputUrl,
                        onValueChange = { inputUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("https://…") },
                        trailingIcon = {
                            IconButton(onClick = { url = inputUrl }) {
                                Icon(Icons.Default.Search, contentDescription = null)
                            }
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = { webView?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.retry))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // VLESS proxy note
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.VpnKey, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.browser_vless_note),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                                val target = request.url.toString()
                                if (viewModel.childSafety && !com.lifeos.app.core.safety.ChildSafety.isUrlAllowed(target)) {
                                    safeLoad(view, target)
                                    return true
                                }
                                return false
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress / 100f
                                isLoading = newProgress < 100
                            }
                        }
                        lastRequested[0] = url
                        safeLoad(this, url)
                        webView = this
                    }
                },
                update = { view ->
                    if (url != lastRequested[0]) {
                        lastRequested[0] = url
                        safeLoad(view, url)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
