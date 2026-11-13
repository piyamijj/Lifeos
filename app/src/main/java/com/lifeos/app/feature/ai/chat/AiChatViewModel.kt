package com.lifeos.app.feature.ai.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lifeos.app.feature.ai.chat.data.AiRepository
import com.lifeos.app.feature.ai.chat.data.AiResult
import com.lifeos.app.feature.ai.chat.data.ChatEntity
import com.lifeos.app.feature.ai.chat.data.MessageEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AiChatUiState(
    val chats: List<ChatEntity> = emptyList(),
    val currentChatId: Long? = null,
    val messages: List<MessageEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val memoryEnabled: Boolean = true
)

sealed class AiChatEvent {
    data class Error(val msg: String) : AiChatEvent()
    object Cleared : AiChatEvent()
}

@HiltViewModel
class AiChatViewModel @Inject constructor(
    private val repo: AiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiChatUiState())
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AiChatEvent>()
    val events: SharedFlow<AiChatEvent> = _events.asSharedFlow()

    private var messagesJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            repo.getChats().collect { chats ->
                _uiState.value = _uiState.value.copy(chats = chats)
            }
        }
    }

    fun selectChat(chat: ChatEntity) {
        _uiState.value = _uiState.value.copy(currentChatId = chat.id, memoryEnabled = chat.memoryEnabled)
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            repo.getMessages(chat.id).collect { msgs ->
                _uiState.value = _uiState.value.copy(messages = msgs)
            }
        }
    }

    fun newChat(title: String = "Sohbet") {
        viewModelScope.launch {
            val id = repo.createChat(title, memoryEnabled = _uiState.value.memoryEnabled)
            val entity = ChatEntity(id = id, title = title, memoryEnabled = _uiState.value.memoryEnabled)
            selectChat(entity)
        }
    }

    fun sendMessage(text: String, systemPrompt: String? = null) {
        val chatId = _uiState.value.currentChatId ?: run {
            viewModelScope.launch {
                val id = repo.createChat("Sohbet")
                _uiState.value = _uiState.value.copy(currentChatId = id)
                sendMessage(text, systemPrompt)
            }
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val result = repo.sendMessage(
                chatId = chatId,
                userText = text,
                systemPrompt = systemPrompt,
                memoryEnabled = _uiState.value.memoryEnabled
            )
            _uiState.value = _uiState.value.copy(isLoading = false)
            if (result is AiResult.Error) {
                val errorKey = when {
                    result.message == "NO_KEY" -> "NO_KEY"
                    result.isRateLimit -> "RATE_LIMIT"
                    else -> result.message
                }
                _uiState.value = _uiState.value.copy(error = errorKey)
                _events.emit(AiChatEvent.Error(errorKey))
            }
        }
    }

    fun deleteMessage(msg: MessageEntity) {
        viewModelScope.launch { repo.deleteMessage(msg) }
    }

    fun deleteChat(chat: ChatEntity) {
        viewModelScope.launch {
            repo.deleteChat(chat)
            if (_uiState.value.currentChatId == chat.id) {
                _uiState.value = _uiState.value.copy(currentChatId = null, messages = emptyList())
            }
        }
    }

    fun clearAllChats() {
        viewModelScope.launch {
            repo.deleteAllChats()
            _uiState.value = _uiState.value.copy(currentChatId = null, messages = emptyList())
            _events.emit(AiChatEvent.Cleared)
        }
    }

    fun toggleMemory() {
        _uiState.value = _uiState.value.copy(memoryEnabled = !_uiState.value.memoryEnabled)
    }
}
