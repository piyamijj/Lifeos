package com.lifeos.app.feature.ai.solver

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.lifeos.app.R
import com.lifeos.app.core.data.SecurePreferences
import com.lifeos.app.feature.ai.chat.data.AiRepository
import com.lifeos.app.feature.ai.chat.data.AiResult
import com.lifeos.app.feature.ai.solver.data.SolverHistoryDao
import com.lifeos.app.feature.ai.solver.data.SolverHistoryEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─── ViewModel ───────────────────────────────────────────────────────────────

data class SolverUiState(
    val question: String = "",
    val imageUri: Uri? = null,
    val answer: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SolverViewModel @Inject constructor(
    private val aiRepo: AiRepository,
    private val historyDao: SolverHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(SolverUiState())
    val uiState: StateFlow<SolverUiState> = _uiState.asStateFlow()

    val history = historyDao.getAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun solve() {
        val q = _uiState.value.question.trim()
        if (q.isBlank()) return

        _uiState.value = _uiState.value.copy(isLoading = true, error = null, answer = "")
        viewModelScope.launch {
            val chatId = aiRepo.createChat("Solver")
            val prompt = buildPrompt(q)
            val result = aiRepo.sendMessage(
                chatId = chatId,
                userText = prompt,
                systemPrompt = aiRepo.localizedString(com.lifeos.app.R.string.solver_system_prompt),
                memoryEnabled = false
            )
            when (result) {
                is AiResult.Success -> {
                    _uiState.value = _uiState.value.copy(answer = result.content, isLoading = false)
                    historyDao.insert(
                        SolverHistoryEntity(
                            question = q,
                            answer = result.content,
                            imageUri = _uiState.value.imageUri?.toString()
                        )
                    )
                }
                is AiResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    private fun buildPrompt(q: String) = aiRepo.localizedString(com.lifeos.app.R.string.solver_user_prompt, q)

    fun setQuestion(q: String) { _uiState.value = _uiState.value.copy(question = q) }
    fun setImageUri(uri: Uri?) { _uiState.value = _uiState.value.copy(imageUri = uri) }
    fun deleteHistory(item: SolverHistoryEntity) {
        viewModelScope.launch { historyDao.delete(item) }
    }
}

// ─── Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolverScreen(
    navController: NavController,
    viewModel: SolverViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val history by viewModel.history.collectAsState()
    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> viewModel.setImageUri(uri) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.solver_title)) },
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
                OutlinedTextField(
                    value = state.question,
                    onValueChange = { viewModel.setQuestion(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.solver_type_question)) },
                    minLines = 3,
                    maxLines = 6
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Image, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.solver_pick_image))
                    }
                    Button(
                        onClick = { viewModel.solve() },
                        modifier = Modifier.weight(1f),
                        enabled = state.question.isNotBlank() && !state.isLoading
                    ) {
                        Text(stringResource(R.string.solver_solve))
                    }
                }
            }

            state.imageUri?.let { uri ->
                item {
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                }
            }

            item {
                if (state.isLoading) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (state.error != null) {
                    Text(state.error ?: "", color = MaterialTheme.colorScheme.error)
                } else if (state.answer.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(state.answer, modifier = Modifier.padding(16.dp))
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Text(stringResource(R.string.solver_history), style = MaterialTheme.typography.titleMedium)
                }
                items(history, key = { it.id }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(item.question, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(item.answer, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                            TextButton(
                                onClick = { viewModel.deleteHistory(item) },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(stringResource(R.string.delete))
                            }
                        }
                    }
                }
            }
        }
    }
}
