package com.lifeos.app.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

// ─── Color Palette ───────────────────────────────────────────────────────────

val CyberBlue = Color(0xFF00D4FF)
val CyberPurple = Color(0xFF7B2FBE)
val CyberGreen = Color(0xFF00FF88)
val CyberOrange = Color(0xFFFF6B35)
val DarkBackground = Color(0xFF0A0E1A)
val DarkSurface = Color(0xFF111827)
val DarkCard = Color(0xFF1A2233)

private val DarkColorScheme = darkColorScheme(
    primary = CyberBlue,
    onPrimary = Color(0xFF001F2A),
    primaryContainer = Color(0xFF003544),
    onPrimaryContainer = CyberBlue,
    secondary = CyberPurple,
    onSecondary = Color.White,
    tertiary = CyberGreen,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkCard,
    onBackground = Color(0xFFE0E6F0),
    onSurface = Color(0xFFE0E6F0),
    error = Color(0xFFFF4C6E),
    outline = Color(0xFF2A3A50),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0062A3),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0E8FF),
    onPrimaryContainer = Color(0xFF001E32),
    secondary = Color(0xFF5A3E8B),
    onSecondary = Color.White,
    tertiary = Color(0xFF006C42),
    background = Color(0xFFF5F7FA),
    surface = Color.White,
    surfaceVariant = Color(0xFFEDF1F8),
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFFBDC8D6),
)

// ─── Fonts ───────────────────────────────────────────────────────────────────

// Vazirmatn bundled in res/font/vazirmatn_*.ttf
// Falls back to system sans-serif if files not present in this build
val VazirmatnFontFamily = FontFamily.Default  // Will be replaced with actual font files

val LocalUsePersianDigits = staticCompositionLocalOf { false }
val LocalAppLocale = staticCompositionLocalOf { Locale.getDefault() }

// ─── Theme ───────────────────────────────────────────────────────────────────

@Composable
fun LifeOsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    locale: Locale = Locale.getDefault(),
    usePersianDigits: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    // Make stringResource() and layout direction follow the in-app language (tr/fa), not the system locale.
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, locale) {
        LocaleUtil.LocalizedContext(baseContext, LocaleUtil.localizedResources(baseContext, locale))
    }
    val localizedConfig = remember(baseContext, locale) {
        Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }

    CompositionLocalProvider(
        LocalUsePersianDigits provides usePersianDigits,
        LocalAppLocale provides locale,
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalLayoutDirection provides locale.layoutDirection(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LifeOsTypography,
            content = content
        )
    }
}

fun Locale.layoutDirection(): LayoutDirection =
    if (language == "fa" || language == "ar" || language == "he" || language == "ur") {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }
