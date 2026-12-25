package com.lifeos.app.feature.ai.teacher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.lifeos.app.R
import com.lifeos.app.core.data.SecurePreferences
import com.lifeos.app.feature.ai.chat.data.AiRepository
import com.lifeos.app.feature.ai.teacher.data.TeacherProgressDao
import com.lifeos.app.feature.ai.teacher.data.TeacherProgressEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

// ─── ViewModel ───────────────────────────────────────────────────────────────

data class TeacherUiState(
    val targetLang: String = "en",
    val nativeLang: String = "tr",
    val selectedLesson: String = "vocab",
    val response: String = "",
    val isLoading: Boolean = false,
    val streakDays: Int = 0,
    val error: String? = null
)

@HiltViewModel
class TeacherViewModel @Inject constructor(
    private val aiRepo: AiRepository,
    private val progressDao: TeacherProgressDao,
    private val prefs: SecurePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeacherUiState())
    val uiState: StateFlow<TeacherUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val latest = progressDao.getLatest()
            _uiState.value = _uiState.value.copy(
                streakDays = latest?.streakDays ?: 0,
                targetLang = latest?.targetLang ?: "en",
                nativeLang = latest?.nativeLang ?: prefs.appLanguage
            )
        }
    }

    fun requestLesson(lesson: String) {
        _uiState.value = _uiState.value.copy(selectedLesson = lesson, isLoading = true, error = null)
        val prompt = buildLessonPrompt(lesson)
        viewModelScope.launch {
            val chatId = aiRepo.createChat("Teacher-${LocalDate.now()}")
            val result = aiRepo.sendMessage(
                chatId = chatId,
                userText = prompt,
                systemPrompt = aiRepo.localizedString(
                    com.lifeos.app.R.string.teacher_system_prompt, langName(_uiState.value.targetLang), langName(_uiState.value.nativeLang)
                ),
                memoryEnabled = false
            )
            when (result) {
                is com.lifeos.app.feature.ai.chat.data.AiResult.Success -> {
                    _uiState.value = _uiState.value.copy(response = result.content, isLoading = false)
                    recordProgress()
                }
                is com.lifeos.app.feature.ai.chat.data.AiResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = aiRepo.errorMessage(result))
                }
            }
        }
    }

    private fun langName(code: String): String = when (code) {
        "tr" -> "Türkçe"
        "fa" -> "فارسی"
        "en" -> "English"
        else -> code
    }

    private fun buildLessonPrompt(lesson: String): String {
        val target = langName(_uiState.value.targetLang)
        val id = when (lesson) {
            "vocab" -> com.lifeos.app.R.string.teacher_prompt_vocab
            "phrases" -> com.lifeos.app.R.string.teacher_prompt_phrases
            "grammar" -> com.lifeos.app.R.string.teacher_prompt_grammar
            "quiz" -> com.lifeos.app.R.string.teacher_prompt_quiz
            else -> return aiRepo.localizedString(com.lifeos.app.R.string.teacher_prompt_hello)
        }
        return aiRepo.localizedString(id, target)
    }

    private suspend fun recordProgress() {
        val today = LocalDate.now().toString()
        val latest = progressDao.getLatest()
        val streak = if (latest != null &&
            latest.date == LocalDate.now().minusDays(1).toString()
        ) latest.streakDays + 1 else 1

        progressDao.upsert(
            TeacherProgressEntity(
                date = today,
                targetLang = _uiState.value.targetLang,
                nativeLang = _uiState.value.nativeLang,
                lessonsCompleted = (latest?.lessonsCompleted ?: 0) + 1,
                streakDays = streak
            )
        )
        _uiState.value = _uiState.value.copy(streakDays = streak)
    }

    fun setTargetLang(lang: String) { _uiState.value = _uiState.value.copy(targetLang = lang) }
    fun setNativeLang(lang: String) { _uiState.value = _uiState.value.copy(nativeLang = lang) }
}

// ─── Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherScreen(
    navController: NavController,
    viewModel: TeacherViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.teacher_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Streak badge
                if (state.streakDays > 0) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("🔥", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.teacher_streak, state.streakDays),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            item {
                // Language selectors
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val langs = listOf("en" to "English", "tr" to "Türkçe", "fa" to "فارسی")
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.teacher_target_lang), style = MaterialTheme.typography.labelSmall)
                        langs.forEach { (code, name) ->
                            FilterChip(
                                selected = state.targetLang == code,
                                onClick = { viewModel.setTargetLang(code) },
                                label = { Text(name) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.teacher_native_lang), style = MaterialTheme.typography.labelSmall)
                        langs.forEach { (code, name) ->
                            FilterChip(
                                selected = state.nativeLang == code,
                                onClick = { viewModel.setNativeLang(code) },
                                label = { Text(name) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                // Lesson type buttons
                val lessons = listOf(
                    "vocab" to R.string.teacher_lesson_vocab,
                    "phrases" to R.string.teacher_lesson_phrases,
                    "grammar" to R.string.teacher_lesson_grammar,
                    "quiz" to R.string.teacher_quiz
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lessons.forEach { (type, labelRes) ->
                        FilterChip(
                            selected = state.selectedLesson == type,
                            onClick = { viewModel.requestLesson(type) },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                // Response area
                if (state.isLoading) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (state.error != null) {
                    Text(state.error ?: "", color = MaterialTheme.colorScheme.error)
                } else if (state.response.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = state.response,
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
