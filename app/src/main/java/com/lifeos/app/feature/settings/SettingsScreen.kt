package com.lifeos.app.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.lifeos.app.core.data.AiProfile
import com.lifeos.app.core.data.AiProfiles
import com.lifeos.app.core.data.AiProvider
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.lifeos.app.BuildConfig
import com.lifeos.app.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    var aiBaseUrl by remember(state.aiBaseUrl) { mutableStateOf(state.aiBaseUrl) }
    var aiModel by remember(state.aiModel) { mutableStateOf(state.aiModel) }
    var aiProvider by remember(state.activeAiId, state.aiProvider) { mutableStateOf(state.aiProvider) }
    val defaultProfileName = stringResource(R.string.ai_default_profile_name)
    var aiName by remember(state.activeAiId, state.aiProfileName) {
        mutableStateOf(if (state.activeAiId == AiProfile.DEFAULT_ID) defaultProfileName else state.aiProfileName)
    }
    var apiKey by remember(state.activeAiId) { mutableStateOf("") }
    var apiKeyVisible by remember { mutableStateOf(false) }
    var newsRssTr by remember(state.newsRssTr) { mutableStateOf(state.newsRssTr) }
    var newsRssFa by remember(state.newsRssFa) { mutableStateOf(state.newsRssFa) }
    var showPrivacy by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ── Language ──────────────────────────────────────────────────────
            item {
                SectionHeader(stringResource(R.string.settings_language_section))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.locale.language == "tr",
                        onClick = { viewModel.setLanguage("tr") },
                        label = { Text(stringResource(R.string.settings_language_turkish)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = state.locale.language == "fa",
                        onClick = { viewModel.setLanguage("fa") },
                        label = { Text(stringResource(R.string.settings_language_persian)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_persian_digits), Modifier.weight(1f))
                    Switch(
                        checked = state.usePersianDigits,
                        onCheckedChange = { viewModel.setUsePersianDigits(it) }
                    )
                }
            }

            // ── Theme ─────────────────────────────────────────────────────────
            item {
                SectionHeader(stringResource(R.string.settings_theme_section))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_theme_dark), Modifier.weight(1f))
                    Switch(
                        checked = state.isDarkTheme,
                        onCheckedChange = { viewModel.setDarkTheme(it) }
                    )
                }
            }

            // ── Child safety ─────────────────────────────────────────────────
            item {
                SectionHeader(stringResource(R.string.settings_child_safety_title))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_child_safety_desc), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = state.childSafety, onCheckedChange = { viewModel.setChildSafety(it) })
                }
            }

            // ── AI Settings (profiles) ───────────────────────────────────────
            item {
                SectionHeader(stringResource(R.string.settings_ai_section))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.aiProfiles, key = { it.id }) { p ->
                        FilterChip(
                            selected = p.id == state.activeAiId,
                            onClick = { viewModel.selectAiProfile(p.id) },
                            label = { Text(if (p.id == AiProfile.DEFAULT_ID) stringResource(R.string.ai_default_profile_name) else p.name) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = aiName,
                    onValueChange = { aiName = it },
                    label = { Text(stringResource(R.string.settings_ai_profile_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.settings_ai_provider), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = aiProvider == AiProvider.OPENAI,
                        onClick = { aiProvider = AiProvider.OPENAI },
                        label = { Text(stringResource(R.string.settings_ai_provider_openai)) }
                    )
                    FilterChip(
                        selected = aiProvider == AiProvider.GEMINI,
                        onClick = { aiProvider = AiProvider.GEMINI },
                        label = { Text(stringResource(R.string.settings_ai_provider_gemini)) }
                    )
                    FilterChip(
                        selected = aiProvider == AiProvider.ANTHROPIC,
                        onClick = { aiProvider = AiProvider.ANTHROPIC },
                        label = { Text(stringResource(R.string.settings_ai_provider_claude)) }
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = {
                            aiProvider = AiProvider.ANTHROPIC
                            aiBaseUrl = AiProvider.ANTHROPIC_BASE_URL
                            aiModel = AiProvider.ANTHROPIC_DEFAULT_MODEL
                        },
                        label = { Text(stringResource(R.string.settings_ai_preset_claude)) }
                    )
                    AssistChip(
                        onClick = {
                            aiProvider = AiProvider.GEMINI
                            aiBaseUrl = AiProvider.GEMINI_NATIVE_BASE_URL
                            aiModel = AiProvider.GEMINI_DEFAULT_MODEL
                        },
                        label = { Text(stringResource(R.string.settings_ai_preset_gemini)) }
                    )
                    AssistChip(
                        onClick = {
                            aiProvider = AiProvider.OPENAI
                            aiBaseUrl = AiProvider.GEMINI_OPENAI_BASE_URL
                            aiModel = AiProvider.GEMINI_DEFAULT_MODEL
                        },
                        label = { Text(stringResource(R.string.settings_ai_preset_gemini_openai)) }
                    )
                }
                Text(stringResource(R.string.settings_ai_provider_hint), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = aiBaseUrl,
                    onValueChange = { aiBaseUrl = it },
                    label = { Text(stringResource(R.string.settings_ai_base_url)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = aiModel,
                    onValueChange = { aiModel = it },
                    label = { Text(stringResource(R.string.settings_ai_model)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(stringResource(R.string.settings_ai_key)) },
                    placeholder = {
                        Text(
                            stringResource(
                                if (state.aiHasKey && AiProfiles.sameHost(state.aiBaseUrl, aiBaseUrl)) R.string.settings_ai_key_saved else R.string.settings_ai_key_hint
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { apiKeyVisible = !apiKeyVisible }) {
                            Icon(
                                if (apiKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.saveAiProfile(aiName, aiBaseUrl, aiModel, apiKey, aiProvider); apiKey = "" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.settings_ai_save))
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { viewModel.saveAiProfileAsNew(aiName, aiBaseUrl, aiModel, apiKey, aiProvider); apiKey = "" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.settings_ai_save_new))
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.resetAiToDefault(); apiKey = "" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.settings_ai_reset_default))
                    }
                    if (state.activeAiId != AiProfile.DEFAULT_ID) {
                        OutlinedButton(
                            onClick = { viewModel.deleteAiProfile(state.activeAiId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_ai_delete))
                        }
                    }
                }
            }

            // ── News RSS ─────────────────────────────────────────────────────
            item {
                SectionHeader(stringResource(R.string.settings_news_section))
                OutlinedTextField(
                    value = newsRssTr,
                    onValueChange = { newsRssTr = it },
                    label = { Text(stringResource(R.string.settings_news_rss_tr)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newsRssFa,
                    onValueChange = { newsRssFa = it },
                    label = { Text(stringResource(R.string.settings_news_rss_fa)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.saveNewsRss(newsRssTr, newsRssFa) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.save))
                }
            }

            // ── Privacy ──────────────────────────────────────────────────────
            item {
                SectionHeader(stringResource(R.string.settings_about))
                OutlinedButton(
                    onClick = { showPrivacy = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.settings_privacy))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(stringResource(R.string.ai_privacy_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.privacy_device_only_title), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.privacy_device_only_body))
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.ai_privacy_body))
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacy = false }) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Spacer(Modifier.height(16.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(Modifier.height(8.dp))
    Divider()
    Spacer(Modifier.height(8.dp))
}
