package com.lifeos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.lifeos.app.core.navigation.LifeOsNavHost
import com.lifeos.app.core.theme.LifeOsTheme
import com.lifeos.app.feature.settings.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsVm: SettingsViewModel = hiltViewModel()
            val uiState by settingsVm.uiState.collectAsState()

            LifeOsTheme(
                darkTheme = uiState.isDarkTheme,
                dynamicColor = false,
                locale = uiState.locale,
                usePersianDigits = uiState.usePersianDigits
            ) {
                LifeOsNavHost(
                    onLanguageToggle = { settingsVm.toggleLanguage() }
                )
            }
        }
    }
}
