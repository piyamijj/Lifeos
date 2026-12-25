package com.lifeos.app.core.data

import android.content.SharedPreferences
import com.lifeos.app.BuildConfig
import java.util.Locale

/**
 * Thread-safe wrapper around EncryptedSharedPreferences.
 * All secrets (AI key, VLESS URL) stored here — never in plain prefs or code.
 */
class SecurePreferences(private val prefs: SharedPreferences) {

    // ─── AI Settings ─────────────────────────────────────────────────────────

    /** Built-in default, read from BuildConfig (CI secrets AI_DEFAULT_* / local.properties) and never saved, so an update replaces it. */
    val defaultAiProfile: AiProfile = AiProfile(
        id = AiProfile.DEFAULT_ID,
        name = "Varsayılan",
        baseUrl = BuildConfig.AI_DEFAULT_BASE_URL,
        model = BuildConfig.AI_DEFAULT_MODEL,
        apiKey = BuildConfig.AI_DEFAULT_API_KEY,
        provider = AiProvider.normalize(BuildConfig.AI_DEFAULT_PROVIDER)
    )

    /** User-saved profiles (encrypted). Migrates the legacy single-key setting once. */
    var aiProfiles: List<AiProfile>
        get() {
            val json = prefs.getString(KEY_AI_PROFILES, null)
            if (json == null) {
                val legacyKey = prefs.getString(KEY_AI_API_KEY, "").orEmpty()
                if (legacyKey.isNotBlank()) {
                    val migrated = listOf(
                        AiProfile(
                            id = "legacy",
                            name = "Eski ayar",
                            baseUrl = prefs.getString(KEY_AI_BASE_URL, null) ?: defaultAiProfile.baseUrl,
                            model = prefs.getString(KEY_AI_MODEL, null) ?: defaultAiProfile.model,
                            apiKey = legacyKey
                        )
                    )
                    prefs.edit().putString(KEY_AI_PROFILES, AiProfiles.toJson(migrated))
                        .putString(KEY_AI_ACTIVE, "legacy").apply()
                    return migrated
                }
            }
            return AiProfiles.fromJson(json)
        }
        set(value) = prefs.edit().putString(KEY_AI_PROFILES, AiProfiles.toJson(value)).apply()

    var activeAiProfileId: String
        get() = prefs.getString(KEY_AI_ACTIVE, AiProfile.DEFAULT_ID) ?: AiProfile.DEFAULT_ID
        set(value) = prefs.edit().putString(KEY_AI_ACTIVE, value).apply()

    val activeAiProfile: AiProfile
        get() = AiProfiles.resolve(activeAiProfileId, aiProfiles, defaultAiProfile)

    val aiBaseUrl: String get() = activeAiProfile.baseUrl
    val aiModel: String get() = activeAiProfile.model
    val aiApiKey: String get() = activeAiProfile.apiKey
    val aiProvider: String get() = activeAiProfile.providerType

    // ─── VLESS ───────────────────────────────────────────────────────────────

    /** Build-time default (CI secret VLESS_DEFAULT_URL / local.properties); empty when unset. */
    val vlessDefaultUrl: String get() = BuildConfig.VLESS_DEFAULT_URL

    /** The user's own pasted link (encrypted); empty means "use the default". */
    var vlessUserUrl: String
        get() = prefs.getString(KEY_VLESS_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_VLESS_URL, value).apply()

    init {
        // After an update: a saved copy of an earlier default gives way to the new default; a real own link stays.
        val d = VlessDefaults.reconcile(
            userUrl = vlessUserUrl,
            newDefault = vlessDefaultUrl,
            lastDefaultHash = prefs.getString(KEY_VLESS_LAST_DEFAULT, "").orEmpty(),
            retiredHashes = BuildConfig.VLESS_RETIRED_SHA256
        )
        if (d.userUrl != vlessUserUrl) vlessUserUrl = d.userUrl
        if (d.defaultHash != prefs.getString(KEY_VLESS_LAST_DEFAULT, "").orEmpty()) {
            prefs.edit().putString(KEY_VLESS_LAST_DEFAULT, d.defaultHash).apply()
        }
    }

    /** Effective link: the user's own one, else the built-in default. */
    var vlessUrl: String
        get() = vlessUserUrl.ifBlank { vlessDefaultUrl }
        set(value) { vlessUserUrl = value }

    val isUsingDefaultVless: Boolean
        get() = vlessUserUrl.isBlank() && vlessDefaultUrl.isNotBlank()

    /** Child-safety mode (default ON): age-appropriate AI system prompt + basic browser URL filter. */
    var childSafetyMode: Boolean
        get() = prefs.getBoolean(KEY_CHILD_SAFETY, true)
        set(value) = prefs.edit().putBoolean(KEY_CHILD_SAFETY, value).apply()

    var vlessTunnelOnlyApp: Boolean
        get() = prefs.getBoolean(KEY_VLESS_TUNNEL_ONLY, true)
        set(value) = prefs.edit().putBoolean(KEY_VLESS_TUNNEL_ONLY, value).apply()

    // ─── Language ────────────────────────────────────────────────────────────

    var appLanguage: String
        get() = prefs.getString(KEY_LANGUAGE, "tr") ?: "tr"
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    val appLocale: Locale
        get() = when (appLanguage) {
            "fa" -> Locale("fa")
            else -> Locale("tr")
        }

    var usePersianDigits: Boolean
        get() = prefs.getBoolean(KEY_PERSIAN_DIGITS, false)
        set(value) = prefs.edit().putBoolean(KEY_PERSIAN_DIGITS, value).apply()

    // ─── Theme ───────────────────────────────────────────────────────────────

    var themeMode: String
        get() = prefs.getString(KEY_THEME, "system") ?: "system"
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    // ─── News RSS ─────────────────────────────────────────────────────────────

    var newsRssTr: String
        get() = prefs.getString(KEY_NEWS_RSS_TR, "https://www.hurriyet.com.tr/rss/gundem") ?: "https://www.hurriyet.com.tr/rss/gundem"
        set(value) = prefs.edit().putString(KEY_NEWS_RSS_TR, value).apply()

    var newsRssFa: String
        get() = prefs.getString(KEY_NEWS_RSS_FA, "https://www.radiofarda.com/api/zrxmgynbei") ?: "https://www.radiofarda.com/api/zrxmgynbei"
        set(value) = prefs.edit().putString(KEY_NEWS_RSS_FA, value).apply()

    companion object {
        private const val KEY_AI_BASE_URL = "ai_base_url"
        private const val KEY_AI_MODEL = "ai_model"
        private const val KEY_AI_API_KEY = "ai_api_key"
        private const val KEY_AI_PROFILES = "ai_profiles_json"
        private const val KEY_AI_ACTIVE = "ai_active_profile"
        private const val KEY_VLESS_URL = "vless_url"
        private const val KEY_VLESS_LAST_DEFAULT = "vless_last_default_sha256"
        private const val KEY_CHILD_SAFETY = "child_safety_mode"
        private const val KEY_VLESS_TUNNEL_ONLY = "vless_tunnel_only"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_PERSIAN_DIGITS = "persian_digits"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_NEWS_RSS_TR = "news_rss_tr"
        private const val KEY_NEWS_RSS_FA = "news_rss_fa"
    }
}
