package com.lifeos.app.core.data

import android.content.SharedPreferences
import java.util.Locale

/**
 * Thread-safe wrapper around EncryptedSharedPreferences.
 * All secrets (AI key, VLESS URL) stored here — never in plain prefs or code.
 */
class SecurePreferences(private val prefs: SharedPreferences) {

    // ─── AI Settings ─────────────────────────────────────────────────────────

    var aiBaseUrl: String
        get() = prefs.getString(KEY_AI_BASE_URL, "https://top-tools-ai.com/api/v1") ?: "https://top-tools-ai.com/api/v1"
        set(value) = prefs.edit().putString(KEY_AI_BASE_URL, value).apply()

    var aiModel: String
        get() = prefs.getString(KEY_AI_MODEL, "Top-Tools-Ai-Basic") ?: "Top-Tools-Ai-Basic"
        set(value) = prefs.edit().putString(KEY_AI_MODEL, value).apply()

    var aiApiKey: String
        get() = prefs.getString(KEY_AI_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_AI_API_KEY, value).apply()

    // ─── VLESS ───────────────────────────────────────────────────────────────

    var vlessUrl: String
        get() = prefs.getString(KEY_VLESS_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_VLESS_URL, value).apply()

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
        private const val KEY_VLESS_URL = "vless_url"
        private const val KEY_VLESS_TUNNEL_ONLY = "vless_tunnel_only"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_PERSIAN_DIGITS = "persian_digits"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_NEWS_RSS_TR = "news_rss_tr"
        private const val KEY_NEWS_RSS_FA = "news_rss_fa"
    }
}
