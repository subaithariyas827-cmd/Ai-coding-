package com.example.ai

import android.util.Log
import com.example.data.model.CodeLanguage
import com.example.data.model.RunMode
import com.example.runner.ExecutionResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCodeRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiFixSuggestion(
    val diagnosis: String,
    val explanation: String,
    val fixedCode: String,
)

data class AiCodeGenResult(
    val summary: String,
    val generatedCode: String,
)

class AiCodeRepository {

    private val sandboxSchema = Schema.obj(
        properties = mapOf(
            "stdout" to Schema.string(description = "Exact standard output produced by running the code"),
            "stderr" to Schema.string(description = "Exact compile or runtime error output, empty string if none"),
            "exitCode" to Schema.integer(description = "0 if execution succeeded, non-zero if compile or runtime error"),
            "summary" to Schema.string(description = "Concise 1-sentence note on behavior, complexity, or edge cases"),
            "suggestedFixCode" to Schema.string(
                description = "If exitCode != 0, corrected full code; otherwise empty string",
                nullable = true
            ),
        ),
        optionalProperties = listOf("suggestedFixCode")
    )

    private val fixSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string(description = "Short 1-line root cause of the error or issue"),
            "explanation" to Schema.string(description = "Clear concise explanation of why it happened and how the fix resolves it"),
            "fixedCode" to Schema.string(description = "Complete corrected source code ready to run"),
        )
    )

    private val codeGenSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Short description of what the generated/updated code does"),
            "generatedCode" to Schema.string(description = "Complete runnable source code in the requested language without markdown fences"),
        )
    )

    private fun sandboxConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sandboxSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun fixConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = fixSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun codeGenConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = codeGenSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primarySandboxModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = sandboxConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are a precise code execution engine and compiler simulator. " +
                        "Evaluate the provided source code accurately step-by-step using the given stdin. " +
                        "Return exact stdout, exact stderr if syntax/type/runtime errors occur, exitCode (0 on success), " +
                        "a concise 1-sentence summary, and suggestedFixCode when exitCode != 0."
                )
            }
        )
    }

    private val fallbackSandboxModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = sandboxConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are a precise code execution engine and compiler simulator. " +
                        "Evaluate the provided source code accurately step-by-step using the given stdin. " +
                        "Return exact stdout, exact stderr if syntax/type/runtime errors occur, exitCode (0 on success), " +
                        "a concise 1-sentence summary, and suggestedFixCode when exitCode != 0."
                )
            }
        )
    }

    private val primaryFixModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = fixConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are an expert debugging assistant. Diagnose the bug or compile error concisely " +
                        "and return the complete fixed code in the exact same programming language."
                )
            }
        )
    }

    private val fallbackFixModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = fixConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are an expert debugging assistant. Diagnose the bug or compile error concisely " +
                        "and return the complete fixed code in the exact same programming language."
                )
            }
        )
    }

    private val primaryCodeGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = codeGenConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are a senior software engineer. Write clean, idiomatic, runnable code in the requested " +
                        "language. Return only raw source code in generatedCode (never wrap in markdown code fences)."
                )
            }
        )
    }

    private val fallbackCodeGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = codeGenConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are a senior software engineer. Write clean, idiomatic, runnable code in the requested " +
                        "language. Return only raw source code in generatedCode (never wrap in markdown code fences)."
                )
            }
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are CodePulse AI, a concise and practical coding assistant inside a mobile code runner. " +
                        "Give direct, accurate explanations, debugging help, and runnable code snippets."
                )
            }
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are CodePulse AI, a concise and practical coding assistant inside a mobile code runner. " +
                        "Give direct, accurate explanations, debugging help, and runnable code snippets."
                )
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun runWithAiSandbox(
        language: CodeLanguage,
        code: String,
        stdin: String,
    ): ExecutionResult {
        val startMs = System.currentTimeMillis()
        val prompt = buildString {
            appendLine("Language: ${language.displayName}")
            if (stdin.isNotBlank()) {
                appendLine("Standard Input (stdin):")
                appendLine(stdin)
            } else {
                appendLine("Standard Input (stdin): <empty>")
            }
            appendLine("Source Code:")
            appendLine(code)
        }

        val jsonString = runWithFallback(primarySandboxModel, fallbackSandboxModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI runtime returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val stdout = json.optString("stdout", "")
        val stderr = json.optString("stderr", "")
        val exitCode = json.optInt("exitCode", 0)
        val summary = json.optString("summary", "")
        val fixCode = if (json.isNull("suggestedFixCode")) {
            null
        } else {
            json.optString("suggestedFixCode", "").takeIf { it.isNotBlank() }
        }
        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

        return ExecutionResult(
            stdout = stdout,
            stderr = stderr,
            returnValue = null,
            durationMs = elapsed,
            exitCode = exitCode,
            runMode = RunMode.AI_SANDBOX,
            summaryNote = summary.ifBlank { "Evaluated with AI Sandbox Runtime" },
            quickFixCode = fixCode,
        )
    }

    suspend fun explainAndFixCode(
        language: CodeLanguage,
        code: String,
        errorOutput: String,
    ): AiFixSuggestion {
        val prompt = buildString {
            appendLine("Language: ${language.displayName}")
            appendLine("Code:")
            appendLine(code)
            appendLine()
            appendLine("Observed Output / Error:")
            appendLine(errorOutput.ifBlank { "Review for bugs, edge cases, or improvements." })
        }

        val jsonString = runWithFallback(primaryFixModel, fallbackFixModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI debugger returned an empty response.")
        }

        val json = JSONObject(jsonString)
        return AiFixSuggestion(
            diagnosis = json.optString("diagnosis", "Issue identified"),
            explanation = json.optString("explanation", ""),
            fixedCode = json.optString("fixedCode", code),
        )
    }

    suspend fun generateOrTransformCode(
        instruction: String,
        language: CodeLanguage,
        currentCode: String,
    ): AiCodeGenResult {
        val prompt = buildString {
            appendLine("Target Language: ${language.displayName}")
            appendLine("User Request: $instruction")
            if (currentCode.isNotBlank()) {
                appendLine()
                appendLine("Existing Code in Editor (modify/improve if relevant, or replace if creating new):")
                appendLine(currentCode)
            }
        }

        val jsonString = runWithFallback(primaryCodeGenModel, fallbackCodeGenModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI generator returned an empty response.")
        }

        val json = JSONObject(jsonString)
        return AiCodeGenResult(
            summary = json.optString("summary", "Code generated"),
            generatedCode = json.optString("generatedCode", currentCode),
        )
    }

    suspend fun streamChatReply(
        history: List<Content>,
        userMessage: String,
        language: CodeLanguage,
        currentCode: String,
        lastOutput: String?,
        onChunk: (String) -> Unit,
    ): String {
        val contextualMessage = buildString {
            appendLine("[Context: ${language.displayName}]")
            appendLine("Current code:")
            appendLine(currentCode.take(6000))
            if (!lastOutput.isNullOrBlank()) {
                appendLine("Last console output:")
                appendLine(lastOutput.take(2000))
            }
            appendLine()
            append("User question: $userMessage")
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
