package com.lifeos.app.feature.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.core.data.SecurePreferences
import com.lifeos.app.feature.news.data.NewsEntity
import com.lifeos.app.feature.news.data.RssRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NewsUiState(
    val items: List<NewsEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isOffline: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class NewsViewModel @Inject constructor(
    private val rssRepository: RssRepository,
    private val prefs: SecurePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewsUiState(isLoading = true))
    val uiState: StateFlow<NewsUiState> = _uiState

    init {
        refresh()
    }

    fun refresh() {
        val lang = prefs.appLanguage
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            rssRepository.refreshNews(lang)
        }
        viewModelScope.launch {
            rssRepository.getNewsFeed(lang).collect { items ->
                _uiState.value = NewsUiState(
                    items = items,
                    isLoading = false,
                    isOffline = items.isNotEmpty() && _uiState.value.isOffline
                )
            }
        }
    }
}
