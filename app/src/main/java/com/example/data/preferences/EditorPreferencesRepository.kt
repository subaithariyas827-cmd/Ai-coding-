package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CodeLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.editorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "codepulse_editor_prefs"
)

data class EditorSettings(
    val darkTheme: Boolean = true,
    val fontSizeSp: Int = 14,
    val showLineNumbers: Boolean = true,
    val autoAiFixPrompt: Boolean = true,
    val lastLanguageId: String = CodeLanguage.JAVASCRIPT.id,
)

class EditorPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val FONT_SIZE_SP = intPreferencesKey("font_size_sp")
        val SHOW_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
        val AUTO_AI_FIX_PROMPT = booleanPreferencesKey("auto_ai_fix_prompt")
        val LAST_LANGUAGE_ID = stringPreferencesKey("last_language_id")
    }

    val settingsFlow: Flow<EditorSettings> = context.editorDataStore.data.map { prefs ->
        EditorSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 14).coerceIn(11, 22),
            showLineNumbers = prefs[Keys.SHOW_LINE_NUMBERS] ?: true,
            autoAiFixPrompt = prefs[Keys.AUTO_AI_FIX_PROMPT] ?: true,
            lastLanguageId = prefs[Keys.LAST_LANGUAGE_ID] ?: CodeLanguage.JAVASCRIPT.id,
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.editorDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setFontSizeSp(size: Int) {
        context.editorDataStore.edit { it[Keys.FONT_SIZE_SP] = size.coerceIn(11, 22) }
    }

    suspend fun setShowLineNumbers(show: Boolean) {
        context.editorDataStore.edit { it[Keys.SHOW_LINE_NUMBERS] = show }
    }

    suspend fun setAutoAiFixPrompt(enabled: Boolean) {
        context.editorDataStore.edit { it[Keys.AUTO_AI_FIX_PROMPT] = enabled }
    }

    suspend fun setLastLanguageId(languageId: String) {
        context.editorDataStore.edit { it[Keys.LAST_LANGUAGE_ID] = languageId }
    }
}
