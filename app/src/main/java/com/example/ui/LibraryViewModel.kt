package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeSnippet
import com.example.data.model.RunMode
import com.example.data.repository.SnippetRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "LibraryVM"

sealed interface SnippetsUiState {
    data object Loading : SnippetsUiState
    data class Success(val snippets: List<CodeSnippet>) : SnippetsUiState
    data class Error(val message: String) : SnippetsUiState
}

class LibraryViewModel(
    private val repository: SnippetRepository,
    private val currentUserId: String,
) : ViewModel() {

    val snippetsState: StateFlow<SnippetsUiState> = repository.observeSnippets(currentUserId)
        .map<List<CodeSnippet>, SnippetsUiState> { SnippetsUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing snippets", rootError)
            emit(SnippetsUiState.Error(rootError.localizedMessage ?: "Failed to load saved snippets."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SnippetsUiState.Loading
        )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun saveSnippet(
        existingId: String?,
        title: String,
        language: CodeLanguage,
        code: String,
        lastOutput: String?,
        lastRunMode: RunMode,
        onComplete: (Result<String>) -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (existingId.isNullOrBlank()) {
                repository.createSnippet(
                    title = title,
                    language = language,
                    code = code,
                    lastOutput = lastOutput,
                    lastRunMode = lastRunMode,
                )
            } else {
                repository.updateSnippet(
                    snippetId = existingId,
                    title = title,
                    language = language,
                    code = code,
                    lastOutput = lastOutput,
                    lastRunMode = lastRunMode,
                ).map { existingId }
            }
            _isSaving.value = false
            onComplete(result)
        }
    }

    fun toggleStar(snippet: CodeSnippet) {
        viewModelScope.launch {
            repository.toggleStar(snippet.id, !snippet.starred)
        }
    }

    fun deleteSnippet(snippetId: String, onComplete: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deleteSnippet(snippetId)
            onComplete(res)
        }
    }
}
