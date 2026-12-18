package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCodeRepository
import com.example.ai.AiFixSuggestion
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeSnippet
import com.example.data.model.RunMode
import com.example.data.model.StarterTemplate
import com.example.data.preferences.EditorPreferencesRepository
import com.example.data.preferences.EditorSettings
import com.example.runner.ExecutionResult
import com.example.runner.JsLocalRunner
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CodeRunnerVM"

sealed interface ExecutionUiState {
    data object Idle : ExecutionUiState
    data class Running(val modeLabel: String) : ExecutionUiState
    data class Completed(val result: ExecutionResult) : ExecutionUiState
    data class Error(val message: String) : ExecutionUiState
}

sealed interface AiFixUiState {
    data object Idle : AiFixUiState
    data object Loading : AiFixUiState
    data class Ready(val suggestion: AiFixSuggestion) : AiFixUiState
    data class Error(val message: String) : AiFixUiState
}

sealed interface AiGenUiState {
    data object Idle : AiGenUiState
    data object Loading : AiGenUiState
    data class Applied(val summary: String) : AiGenUiState
    data class Error(val message: String) : AiGenUiState
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
)

class CodeRunnerViewModel(
    private val jsRunner: JsLocalRunner,
    private val aiRepository: AiCodeRepository,
    private val preferencesRepository: EditorPreferencesRepository,
) : ViewModel() {

    val editorSettings: StateFlow<EditorSettings> = preferencesRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = EditorSettings()
        )

    private val _selectedLanguage = MutableStateFlow(CodeLanguage.JAVASCRIPT)
    val selectedLanguage: StateFlow<CodeLanguage> = _selectedLanguage.asStateFlow()

    private val _codeText = MutableStateFlow(CodeLanguage.JAVASCRIPT.starterCode)
    val codeText: StateFlow<String> = _codeText.asStateFlow()

    private val _stdinText = MutableStateFlow("")
    val stdinText: StateFlow<String> = _stdinText.asStateFlow()

    private val _activeSnippetId = MutableStateFlow<String?>(null)
    val activeSnippetId: StateFlow<String?> = _activeSnippetId.asStateFlow()

    private val _activeSnippetTitle = MutableStateFlow("Scratchpad")
    val activeSnippetTitle: StateFlow<String> = _activeSnippetTitle.asStateFlow()

    private val _executionState = MutableStateFlow<ExecutionUiState>(ExecutionUiState.Idle)
    val executionState: StateFlow<ExecutionUiState> = _executionState.asStateFlow()

    private val _aiFixState = MutableStateFlow<AiFixUiState>(AiFixUiState.Idle)
    val aiFixState: StateFlow<AiFixUiState> = _aiFixState.asStateFlow()

    private val _aiGenState = MutableStateFlow<AiGenUiState>(AiGenUiState.Idle)
    val aiGenState: StateFlow<AiGenUiState> = _aiGenState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val chatHistory = mutableListOf<Content>()
    private var messageCounter = 0

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.settingsFlow.first()
            val savedLang = CodeLanguage.safeFromId(prefs.lastLanguageId)
            if (_codeText.value == CodeLanguage.JAVASCRIPT.starterCode && _activeSnippetId.value == null) {
                _selectedLanguage.value = savedLang
                _codeText.value = savedLang.starterCode
            }
        }
    }

    fun updateCode(newCode: String) {
        _codeText.value = newCode
    }

    fun updateStdin(newStdin: String) {
        _stdinText.value = newStdin
    }

    fun selectLanguage(language: CodeLanguage) {
        val currentCode = _codeText.value.trim()
        val isStarterOrBlank = currentCode.isEmpty() ||
            CodeLanguage.entries.any { it.starterCode.trim() == currentCode }
        _selectedLanguage.value = language
        if (isStarterOrBlank) {
            _codeText.value = language.starterCode
        }
        _aiFixState.value = AiFixUiState.Idle
        viewModelScope.launch {
            preferencesRepository.setLastLanguageId(language.id)
        }
    }

    fun resetToStarterCode() {
        _codeText.value = _selectedLanguage.value.starterCode
        _activeSnippetId.value = null
        _activeSnippetTitle.value = "Scratchpad"
        _executionState.value = ExecutionUiState.Idle
        _aiFixState.value = AiFixUiState.Idle
        _aiGenState.value = AiGenUiState.Idle
    }

    fun loadTemplate(template: StarterTemplate) {
        _selectedLanguage.value = template.language
        _codeText.value = template.code
        _activeSnippetId.value = null
        _activeSnippetTitle.value = template.title
        _executionState.value = ExecutionUiState.Idle
        _aiFixState.value = AiFixUiState.Idle
        _aiGenState.value = AiGenUiState.Idle
        viewModelScope.launch {
            preferencesRepository.setLastLanguageId(template.language.id)
        }
    }

    fun loadSavedSnippet(snippet: CodeSnippet) {
        val lang = snippet.resolvedLanguage()
        _selectedLanguage.value = lang
        _codeText.value = snippet.code
        _activeSnippetId.value = snippet.id
        _activeSnippetTitle.value = snippet.title.ifBlank { "Untitled" }
        _aiFixState.value = AiFixUiState.Idle
        _aiGenState.value = AiGenUiState.Idle
        val savedOut = snippet.lastOutput
        if (!savedOut.isNullOrBlank()) {
            _executionState.value = ExecutionUiState.Completed(
                ExecutionResult(
                    stdout = savedOut,
                    stderr = "",
                    returnValue = null,
                    durationMs = 0L,
                    exitCode = 0,
                    runMode = snippet.resolvedRunMode(),
                    summaryNote = "Loaded saved output"
                )
            )
        } else {
            _executionState.value = ExecutionUiState.Idle
        }
        viewModelScope.launch {
            preferencesRepository.setLastLanguageId(lang.id)
        }
    }

    fun markSavedSnippet(id: String, title: String) {
        _activeSnippetId.value = id
        _activeSnippetTitle.value = title
    }

    fun clearConsole() {
        _executionState.value = ExecutionUiState.Idle
        _aiFixState.value = AiFixUiState.Idle
    }

    fun dismissAiGenBanner() {
        _aiGenState.value = AiGenUiState.Idle
    }

    fun runCode(forceAiSandbox: Boolean = false) {
        val code = _codeText.value
        val language = _selectedLanguage.value
        val stdin = _stdinText.value

        if (code.isBlank()) {
            _executionState.value = ExecutionUiState.Error("Editor is empty. Write or generate code first.")
            return
        }

        val useLocalJs = language.supportsLocalJs && !forceAiSandbox
        viewModelScope.launch {
            _aiFixState.value = AiFixUiState.Idle
            _executionState.value = ExecutionUiState.Running(
                if (useLocalJs) "On-Device JS Engine" else "AI Sandbox Runtime"
            )
            try {
                val result = if (useLocalJs) {
                    jsRunner.execute(code, stdin)
                } else {
                    aiRepository.runWithAiSandbox(language, code, stdin)
                }
                _executionState.value = ExecutionUiState.Completed(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Code execution timed out", e)
                _executionState.value = ExecutionUiState.Error("Execution timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Code execution failed", e)
                _executionState.value = ExecutionUiState.Error(
                    e.localizedMessage ?: "Failed to execute code."
                )
            }
        }
    }

    fun requestAiFix() {
        val code = _codeText.value
        val language = _selectedLanguage.value
        if (code.isBlank()) return

        val errorContext = when (val exec = _executionState.value) {
            is ExecutionUiState.Completed -> buildString {
                if (exec.result.stderr.isNotBlank()) appendLine("stderr: ${exec.result.stderr}")
                if (exec.result.stdout.isNotBlank()) appendLine("stdout: ${exec.result.stdout}")
            }
            is ExecutionUiState.Error -> exec.message
            else -> ""
        }

        viewModelScope.launch {
            _aiFixState.value = AiFixUiState.Loading
            try {
                val suggestion = aiRepository.explainAndFixCode(language, code, errorContext)
                _aiFixState.value = AiFixUiState.Ready(suggestion)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI fix timed out", e)
                _aiFixState.value = AiFixUiState.Error("AI debugger timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI fix failed", e)
                _aiFixState.value = AiFixUiState.Error(
                    e.localizedMessage ?: "AI debugger failed."
                )
            }
        }
    }

    fun applyAiFix(fixedCode: String, runAfterApply: Boolean = false) {
        _codeText.value = fixedCode
        _aiFixState.value = AiFixUiState.Idle
        if (runAfterApply) {
            runCode()
        }
    }

    fun generateOrEditCode(instruction: String) {
        val trimmed = instruction.trim()
        if (trimmed.isEmpty()) return

        val language = _selectedLanguage.value
        val currentCode = _codeText.value

        viewModelScope.launch {
            _aiGenState.value = AiGenUiState.Loading
            try {
                val generated = aiRepository.generateOrTransformCode(trimmed, language, currentCode)
                _codeText.value = generated.generatedCode
                _aiGenState.value = AiGenUiState.Applied(generated.summary)
                _aiFixState.value = AiFixUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI code gen timed out", e)
                _aiGenState.value = AiGenUiState.Error("AI generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI code gen failed", e)
                _aiGenState.value = AiGenUiState.Error(
                    e.localizedMessage ?: "AI generation failed."
                )
            }
        }
    }

    fun sendChatMessage(promptText: String) {
        val clean = promptText.trim()
        if (clean.isEmpty() || _isChatSending.value) return

        val userMsgId = "msg_${++messageCounter}"
        val aiMsgId = "msg_${++messageCounter}"
        _chatError.value = null
        _isChatSending.value = true

        _chatMessages.value = _chatMessages.value + listOf(
            ChatMessage(id = userMsgId, isUser = true, text = clean),
            ChatMessage(id = aiMsgId, isUser = false, text = "", isStreaming = true),
        )

        val lastOutput = when (val exec = _executionState.value) {
            is ExecutionUiState.Completed -> buildString {
                if (exec.result.stdout.isNotBlank()) appendLine(exec.result.stdout)
                if (exec.result.stderr.isNotBlank()) appendLine("ERR: ${exec.result.stderr}")
            }.trim()
            is ExecutionUiState.Error -> exec.message
            else -> null
        }

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamChatReply(
                    history = chatHistory.toList(),
                    userMessage = clean,
                    language = _selectedLanguage.value,
                    currentCode = _codeText.value,
                    lastOutput = lastOutput,
                ) { partial ->
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == aiMsgId) msg.copy(text = partial, isStreaming = true) else msg
                    }
                }

                if (reply.isNotBlank()) {
                    chatHistory.add(content("user") { text(clean) })
                    chatHistory.add(content("model") { text(reply) })
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == aiMsgId) msg.copy(text = reply, isStreaming = false) else msg
                    }
                } else {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == aiMsgId }
                    _chatError.value = "AI returned an empty response."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == aiMsgId }
                _chatError.value = "AI response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == aiMsgId }
                _chatError.value = e.localizedMessage ?: "AI chat failed."
            } finally {
                _isChatSending.value = false
            }
        }
    }

    fun clearChat() {
        chatHistory.clear()
        _chatMessages.value = emptyList()
        _chatError.value = null
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkTheme(enabled) }
    }

    fun setFontSizeSp(size: Int) {
        viewModelScope.launch { preferencesRepository.setFontSizeSp(size) }
    }

    fun setShowLineNumbers(show: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowLineNumbers(show) }
    }

    fun currentOutputSummary(): Pair<String?, RunMode> {
        return when (val exec = _executionState.value) {
            is ExecutionUiState.Completed -> {
                val combined = buildString {
                    if (exec.result.stdout.isNotBlank()) append(exec.result.stdout)
                    if (exec.result.stderr.isNotBlank()) {
                        if (isNotEmpty()) append("\n")
                        append(exec.result.stderr)
                    }
                }.takeIf { it.isNotBlank() }
                combined to exec.result.runMode
            }
            else -> null to RunMode.NONE
        }
    }

    override fun onCleared() {
        super.onCleared()
        jsRunner.destroy()
    }
}
