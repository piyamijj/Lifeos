package com.lifeos.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.data.SecurePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class SettingsUiState(
    val locale: Locale = Locale("tr"),
    val isDarkTheme: Boolean = true,
    val usePersianDigits: Boolean = false,
    val aiBaseUrl: String = "",
    val aiModel: String = "",
    // API key is intentionally NOT stored in UI state to avoid accidental exposure
    val newsRssTr: String = "",
    val newsRssFa: String = ""
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: SecurePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private fun loadInitialState() = SettingsUiState(
        locale = prefs.appLocale,
        isDarkTheme = prefs.themeMode != "light",
        usePersianDigits = prefs.usePersianDigits,
        aiBaseUrl = prefs.aiBaseUrl,
        aiModel = prefs.aiModel,
        newsRssTr = prefs.newsRssTr,
        newsRssFa = prefs.newsRssFa
    )

    fun toggleLanguage() {
        val newLang = if (prefs.appLanguage == "tr") "fa" else "tr"
        prefs.appLanguage = newLang
        prefs.usePersianDigits = (newLang == "fa")
        _uiState.value = _uiState.value.copy(
            locale = prefs.appLocale,
            usePersianDigits = prefs.usePersianDigits
        )
    }

    fun setLanguage(lang: String) {
        prefs.appLanguage = lang
        _uiState.value = _uiState.value.copy(locale = prefs.appLocale)
    }

    fun setDarkTheme(dark: Boolean) {
        prefs.themeMode = if (dark) "dark" else "light"
        _uiState.value = _uiState.value.copy(isDarkTheme = dark)
    }

    fun setUsePersianDigits(use: Boolean) {
        prefs.usePersianDigits = use
        _uiState.value = _uiState.value.copy(usePersianDigits = use)
    }

    fun saveAiSettings(baseUrl: String, model: String, apiKey: String) {
        if (baseUrl.isNotBlank()) prefs.aiBaseUrl = baseUrl.trim()
        if (model.isNotBlank()) prefs.aiModel = model.trim()
        if (apiKey.isNotBlank()) prefs.aiApiKey = apiKey.trim()
        _uiState.value = _uiState.value.copy(
            aiBaseUrl = prefs.aiBaseUrl,
            aiModel = prefs.aiModel
        )
    }

    fun saveNewsRss(tr: String, fa: String) {
        if (tr.isNotBlank()) prefs.newsRssTr = tr.trim()
        if (fa.isNotBlank()) prefs.newsRssFa = fa.trim()
        _uiState.value = _uiState.value.copy(
            newsRssTr = prefs.newsRssTr,
            newsRssFa = prefs.newsRssFa
        )
    }

    fun getAiApiKey(): String = prefs.aiApiKey
}
