package com.lifeos.app.feature.browser

import androidx.lifecycle.ViewModel
import com.lifeos.app.core.data.SecurePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class BrowserViewModel @Inject constructor(
    private val prefs: SecurePreferences
) : ViewModel() {
    /** Read each time so a settings change applies without restarting the screen. */
    val childSafety: Boolean get() = prefs.childSafetyMode
}
