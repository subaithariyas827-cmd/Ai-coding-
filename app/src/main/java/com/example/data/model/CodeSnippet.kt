package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RunMode(val id: String, val label: String) {
    DEVICE_JS("device_js", "On-Device JS Engine"),
    AI_SANDBOX("ai_sandbox", "AI Sandbox Runtime"),
    NONE("none", "Not run yet");

    companion object {
        fun safeFromId(raw: String?): RunMode =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class CodeSnippet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val language: String = CodeLanguage.JAVASCRIPT.id,
    val code: String = "",
    val lastOutput: String? = null,
    val lastRunMode: String? = null,
    val starred: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedLanguage(): CodeLanguage = CodeLanguage.safeFromId(language)
    fun resolvedRunMode(): RunMode = RunMode.safeFromId(lastRunMode)
}
