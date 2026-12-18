package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiFixSuggestion
import com.example.data.model.CodeLanguage
import com.example.data.model.RunMode
import com.example.data.preferences.EditorSettings
import com.example.runner.ExecutionResult
import com.example.ui.AiFixUiState
import com.example.ui.AiGenUiState
import com.example.ui.ExecutionUiState
import com.example.ui.components.AiChatScreen
import com.example.ui.components.SavedSnippetsScreen
import com.example.ui.components.WorkspaceScreen
import com.example.ui.theme.CodePulseTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `workspace screen renders cleanly in compact phone layout without scroll constraint errors`() {
        composeTestRule.setContent {
            CodePulseTheme(darkTheme = true) {
                Box(modifier = Modifier.size(width = 390.dp, height = 740.dp)) {
                    WorkspaceScreen(
                        selectedLanguage = CodeLanguage.JAVASCRIPT,
                        activeSnippetTitle = "Scratchpad",
                        codeText = CodeLanguage.JAVASCRIPT.starterCode,
                        stdinText = "",
                        editorSettings = EditorSettings(),
                        executionState = ExecutionUiState.Completed(
                            ExecutionResult(
                                stdout = "Fibonacci(10): 0, 1, 1, 2, 3",
                                stderr = "",
                                returnValue = null,
                                durationMs = 12L,
                                exitCode = 0,
                                runMode = RunMode.DEVICE_JS,
                                summaryNote = "Executed locally"
                            )
                        ),
                        aiFixState = AiFixUiState.Ready(
                            AiFixSuggestion(
                                diagnosis = "Sample fix",
                                explanation = "Looks clean",
                                fixedCode = "console.log('fixed')"
                            )
                        ),
                        aiGenState = AiGenUiState.Idle,
                        onCodeChange = {},
                        onStdinChange = {},
                        onOpenLanguagePicker = {},
                        onOpenSaveDialog = {},
                        onOpenSettings = {},
                        onResetStarter = {},
                        onRunCode = {},
                        onRequestAiFix = {},
                        onApplyAiFix = { _, _ -> },
                        onGenerateWithAi = {},
                        onDismissAiGenBanner = {},
                        onClearConsole = {},
                        onShowMessage = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("run_code_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("code_editor_input").assertIsDisplayed()
    }

    @Test
    fun `ai chat and library screens render cleanly without layout crashes`() {
        composeTestRule.setContent {
            CodePulseTheme(darkTheme = true) {
                Box(modifier = Modifier.size(width = 390.dp, height = 740.dp)) {
                    AiChatScreen(
                        selectedLanguage = CodeLanguage.PYTHON,
                        messages = emptyList(),
                        isSending = false,
                        chatError = null,
                        onSendMessage = {},
                        onApplyCodeToEditor = {},
                        onClearChat = {},
                        onShowMessage = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_prompt_input").assertIsDisplayed()
    }

    @Test
    fun `saved snippets screen renders starter templates cleanly`() {
        composeTestRule.setContent {
            CodePulseTheme(darkTheme = true) {
                Box(modifier = Modifier.size(width = 390.dp, height = 740.dp)) {
                    SavedSnippetsScreen(
                        currentUser = null,
                        libraryViewModel = null,
                        onLoadTemplate = {},
                        onLoadSnippet = {},
                        onAuthSuccess = {},
                        onShowMessage = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    }
}
