package com.lifeos.app.core.theme

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/** Helpers that make string resources follow the in-app language instead of the system locale. */
object LocaleUtil {

    /** Resources configured for [locale] (including layout direction). */
    fun localizedResources(base: Context, locale: Locale): Resources {
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(locale)
        cfg.setLayoutDirection(locale)
        return base.createConfigurationContext(cfg).resources
    }

    /** Non-Compose lookup (ViewModels, services). */
    fun string(base: Context, locale: Locale, resId: Int, vararg args: Any): String =
        localizedResources(base, locale).getString(resId, *args)

    /**
     * A ContextWrapper (so Activity unwrapping still works) whose resources use [locale].
     * Provided as LocalContext so every stringResource() follows the app language.
     */
    class LocalizedContext(base: Context, private val res: Resources) : ContextWrapper(base) {
        override fun getResources(): Resources = res
    }
}
