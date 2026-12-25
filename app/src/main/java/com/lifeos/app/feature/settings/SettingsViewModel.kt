package com.lifeos.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.R
import com.lifeos.app.core.data.AiProfile
import com.lifeos.app.core.data.AiProvider
import com.lifeos.app.core.data.providerType
import com.lifeos.app.core.data.AiProfiles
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
    val aiProfileName: String = "",
    val aiProvider: String = AiProvider.OPENAI,
    val aiProfiles: List<AiProfile> = emptyList(),
    val activeAiId: String = AiProfile.DEFAULT_ID,
    val aiHasKey: Boolean = false,
    val childSafety: Boolean = true,
    // API key is intentionally NOT stored in UI state to avoid accidental exposure
    val newsRssTr: String = "",
    val newsRssFa: String = ""
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: SecurePreferences,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private fun loadInitialState() = SettingsUiState(
        locale = prefs.appLocale,
        isDarkTheme = prefs.themeMode != "light",
        usePersianDigits = prefs.usePersianDigits,
        aiBaseUrl = prefs.aiBaseUrl,
        aiModel = prefs.aiModel,
        aiProfileName = prefs.activeAiProfile.name,
        aiProvider = prefs.aiProvider,
        aiProfiles = listOf(prefs.defaultAiProfile) + prefs.aiProfiles,
        activeAiId = prefs.activeAiProfile.id,
        aiHasKey = prefs.activeAiProfile.apiKey.isNotBlank(),
        childSafety = prefs.childSafetyMode,
        newsRssTr = prefs.newsRssTr,
        newsRssFa = prefs.newsRssFa
    )

    fun setChildSafety(on: Boolean) {
        prefs.childSafetyMode = on
        _uiState.value = _uiState.value.copy(childSafety = on)
    }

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

    private fun refreshAi() {
        val active = prefs.activeAiProfile
        _uiState.value = _uiState.value.copy(
            aiBaseUrl = active.baseUrl,
            aiModel = active.model,
            aiProfileName = active.name,
            aiProvider = active.providerType,
            aiProfiles = listOf(prefs.defaultAiProfile) + prefs.aiProfiles,
            activeAiId = active.id,
            aiHasKey = active.apiKey.isNotBlank()
        )
    }

    /**
     * Saves the edited fields. Editing a custom profile updates it (blank key keeps the old key);
     * editing the built-in default creates a new custom profile so the default stays intact.
     */
    fun saveAiProfile(name: String, baseUrl: String, model: String, apiKey: String, provider: String) {
        val activeId = prefs.activeAiProfile.id
        val id = if (activeId == AiProfile.DEFAULT_ID) newProfileId() else activeId
        val base = prefs.activeAiProfile
        val profile = AiProfile(
            id = id,
            name = name.trim().let { n ->
                if (n.isBlank() || (activeId == AiProfile.DEFAULT_ID && n == str(R.string.ai_default_profile_name))) str(R.string.ai_profile_custom_name) else n
            },
            baseUrl = baseUrl.trim().ifBlank { base.baseUrl },
            model = model.trim().ifBlank { base.model },
            // Blank keeps the current key, but only while the address stays on the same host.
            apiKey = AiProfiles.keepKey(apiKey, base, baseUrl.trim().ifBlank { base.baseUrl }),
            provider = AiProvider.normalize(provider)
        )
        prefs.aiProfiles = AiProfiles.upsert(prefs.aiProfiles, profile)
        prefs.activeAiProfileId = id
        refreshAi()
    }

    /** Always stores as a new profile and activates it. */
    fun saveAiProfileAsNew(name: String, baseUrl: String, model: String, apiKey: String, provider: String) {
        val base = prefs.activeAiProfile
        val profile = AiProfile(
            id = newProfileId(),
            name = name.trim().ifBlank { str(R.string.ai_profile_numbered_name, prefs.aiProfiles.size + 1) },
            baseUrl = baseUrl.trim().ifBlank { base.baseUrl },
            model = model.trim().ifBlank { base.model },
            apiKey = AiProfiles.keepKey(apiKey, base, baseUrl.trim().ifBlank { base.baseUrl }),
            provider = AiProvider.normalize(provider)
        )
        prefs.aiProfiles = AiProfiles.upsert(prefs.aiProfiles, profile)
        prefs.activeAiProfileId = profile.id
        refreshAi()
    }

    fun selectAiProfile(id: String) {
        prefs.activeAiProfileId = id
        refreshAi()
    }

    fun deleteAiProfile(id: String) {
        if (id == AiProfile.DEFAULT_ID) return
        prefs.aiProfiles = AiProfiles.remove(prefs.aiProfiles, id)
        if (prefs.activeAiProfileId == id) prefs.activeAiProfileId = AiProfile.DEFAULT_ID
        refreshAi()
    }

    /** "Varsayılana dön": switch back to the built-in default (custom profiles are kept). */
    fun resetAiToDefault() {
        prefs.activeAiProfileId = AiProfile.DEFAULT_ID
        refreshAi()
    }

    private fun str(resId: Int, vararg args: Any): String =
        com.lifeos.app.core.theme.LocaleUtil.string(context, prefs.appLocale, resId, *args)

    private fun newProfileId() = "p" + java.util.UUID.randomUUID().toString().take(8)

    fun saveNewsRss(tr: String, fa: String) {
        if (tr.isNotBlank()) prefs.newsRssTr = tr.trim()
        if (fa.isNotBlank()) prefs.newsRssFa = fa.trim()
        _uiState.value = _uiState.value.copy(
            newsRssTr = prefs.newsRssTr,
            newsRssFa = prefs.newsRssFa
        )
    }

}
