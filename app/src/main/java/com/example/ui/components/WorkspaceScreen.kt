package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CodeLanguage
import com.example.data.model.RunMode
import com.example.data.preferences.EditorSettings
import com.example.ui.AiFixUiState
import com.example.ui.AiGenUiState
import com.example.ui.ExecutionUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSyntaxColors

@Composable
fun WorkspaceScreen(
    selectedLanguage: CodeLanguage,
    activeSnippetTitle: String,
    codeText: String,
    stdinText: String,
    editorSettings: EditorSettings,
    executionState: ExecutionUiState,
    aiFixState: AiFixUiState,
    aiGenState: AiGenUiState,
    onCodeChange: (String) -> Unit,
    onStdinChange: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    onOpenSettings: () -> Unit,
    onResetStarter: () -> Unit,
    onRunCode: (forceAiSandbox: Boolean) -> Unit,
    onRequestAiFix: () -> Unit,
    onApplyAiFix: (String, Boolean) -> Unit,
    onGenerateWithAi: (String) -> Unit,
    onDismissAiGenBanner: () -> Unit,
    onClearConsole: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var aiPrompt by remember { mutableStateOf("") }
    var showStdin by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$activeSnippetTitle • ${selectedLanguage.runtimeBadge}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenLanguagePicker)
                    .testTag("language_selector_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = selectedLanguage.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose language",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onOpenSaveDialog,
                modifier = Modifier.testTag("save_snippet_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = "Save snippet",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("editor_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Editor settings",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // AI Quick Prompt Bar
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = aiPrompt,
                        onValueChange = { aiPrompt = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { inner ->
                            if (aiPrompt.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.ai_prompt_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input")
                    )
                    IconButton(
                        onClick = {
                            val prompt = aiPrompt
                            aiPrompt = ""
                            onGenerateWithAi(prompt)
                        },
                        enabled = aiPrompt.isNotBlank() && aiGenState !is AiGenUiState.Loading,
                        modifier = Modifier.testTag("ai_generate_button")
                    ) {
                        if (aiGenState is AiGenUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Generate code with AI",
                                tint = if (aiPrompt.isNotBlank()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                // Quick AI action chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    val quickActions = listOf(
                        "Optimize & simplify" to "Optimize this code to be cleaner and faster",
                        "Add comments" to "Add clear concise comments explaining this code",
                        "Add edge-case tests" to "Add sample test calls covering edge cases",
                        "Handle errors" to "Add safe input validation and error handling"
                    )
                    quickActions.forEach { (label, instruction) ->
                        AssistChip(
                            onClick = { onGenerateWithAi(instruction) },
                            enabled = aiGenState !is AiGenUiState.Loading,
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            modifier = Modifier.testTag("ai_quick_chip_${label.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }

        // AI Generation Banner
        AnimatedVisibility(visible = aiGenState is AiGenUiState.Applied || aiGenState is AiGenUiState.Error) {
            when (aiGenState) {
                is AiGenUiState.Applied -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = aiGenState.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissAiGenBanner) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                is AiGenUiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = aiGenState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissAiGenBanner) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        // Responsive Split: Side-by-side on tablets/landscape (>=840dp), vertical stack on phones
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWide = maxWidth >= 840.dp
            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                    ) {
                        EditorPanel(
                            language = selectedLanguage,
                            codeText = codeText,
                            stdinText = stdinText,
                            showStdin = showStdin,
                            editorSettings = editorSettings,
                            onCodeChange = onCodeChange,
                            onStdinChange = onStdinChange,
                            onToggleStdin = { showStdin = !showStdin },
                            onCopyCode = {
                                clipboard.setText(AnnotatedString(codeText))
                                onShowMessage("Code copied to clipboard")
                            },
                            onResetStarter = onResetStarter,
                            modifier = Modifier.weight(1f)
                        )
                        RunActionBar(
                            language = selectedLanguage,
                            executionState = executionState,
                            aiFixState = aiFixState,
                            onRunCode = onRunCode,
                            onRequestAiFix = onRequestAiFix
                        )
                    }

                    ConsoleAndAiPanel(
                        executionState = executionState,
                        aiFixState = aiFixState,
                        fontSizeSp = editorSettings.fontSizeSp,
                        onApplyAiFix = onApplyAiFix,
                        onClearConsole = onClearConsole,
                        onCopyOutput = { out ->
                            clipboard.setText(AnnotatedString(out))
                            onShowMessage("Output copied")
                        },
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                    )
                }
            } else {
                val availableHeight = maxHeight
                val compactKeyboardOpen = availableHeight < 320.dp
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    EditorPanel(
                        language = selectedLanguage,
                        codeText = codeText,
                        stdinText = stdinText,
                        showStdin = showStdin,
                        editorSettings = editorSettings,
                        onCodeChange = onCodeChange,
                        onStdinChange = onStdinChange,
                        onToggleStdin = { showStdin = !showStdin },
                        onCopyCode = {
                            clipboard.setText(AnnotatedString(codeText))
                            onShowMessage("Code copied to clipboard")
                        },
                        onResetStarter = onResetStarter,
                        modifier = if (compactKeyboardOpen) {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .weight(0.56f)
                        }
                    )
                    RunActionBar(
                        language = selectedLanguage,
                        executionState = executionState,
                        aiFixState = aiFixState,
                        onRunCode = onRunCode,
                        onRequestAiFix = onRequestAiFix
                    )
                    if (availableHeight >= 220.dp) {
                        ConsoleAndAiPanel(
                            executionState = executionState,
                            aiFixState = aiFixState,
                            fontSizeSp = editorSettings.fontSizeSp,
                            onApplyAiFix = onApplyAiFix,
                            onClearConsole = onClearConsole,
                            onCopyOutput = { out ->
                                clipboard.setText(AnnotatedString(out))
                                onShowMessage("Output copied")
                            },
                            modifier = if (compactKeyboardOpen) {
                                Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .weight(0.44f)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorPanel(
    language: CodeLanguage,
    codeText: String,
    stdinText: String,
    showStdin: Boolean,
    editorSettings: EditorSettings,
    onCodeChange: (String) -> Unit,
    onStdinChange: (String) -> Unit,
    onToggleStdin: () -> Unit,
    onCopyCode: () -> Unit,
    onResetStarter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val syntaxColors = LocalSyntaxColors.current
    val lines = remember(codeText) { codeText.split('\n').size.coerceAtLeast(1) }
    val scrollState = rememberScrollState()
    val visualTransformation = remember(syntaxColors) { CodeSyntaxVisualTransformation(syntaxColors) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = syntaxColors.editorBackground,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Editor Top Chrome
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(syntaxColors.gutterBackground)
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
            ) {
                Text(
                    text = "main.${language.extension}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$lines lines",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))

                TextButton(
                    onClick = onToggleStdin,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.testTag("toggle_stdin_button")
                ) {
                    Text(
                        text = if (showStdin) "Hide stdin" else "stdin",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                IconButton(
                    onClick = onCopyCode,
                    modifier = Modifier.testTag("copy_code_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy code",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onResetStarter,
                    modifier = Modifier.testTag("reset_code_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset starter code",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Editor Text Area with synchronized line numbers
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(vertical = 10.dp)
            ) {
                if (editorSettings.showLineNumbers) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .width(42.dp)
                            .padding(end = 8.dp)
                    ) {
                        for (lineNum in 1..lines) {
                            Text(
                                text = lineNum.toString(),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = editorSettings.fontSizeSp.sp,
                                    lineHeight = (editorSettings.fontSizeSp + 6).sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    if (codeText.isEmpty()) {
                        Text(
                            text = "// Write ${language.displayName} code or use the AI prompt above…",
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = editorSettings.fontSizeSp.sp,
                                lineHeight = (editorSettings.fontSizeSp + 6).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        )
                    }
                    BasicTextField(
                        value = codeText,
                        onValueChange = onCodeChange,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = editorSettings.fontSizeSp.sp,
                            lineHeight = (editorSettings.fontSizeSp + 6).sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        visualTransformation = visualTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("code_editor_input")
                    )
                }
            }

            AnimatedVisibility(visible = showStdin) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedTextField(
                        value = stdinText,
                        onValueChange = onStdinChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.stdin_hint),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                            .testTag("stdin_input")
                    )
                }
            }
        }
    }
}

@Composable
private fun RunActionBar(
    language: CodeLanguage,
    executionState: ExecutionUiState,
    aiFixState: AiFixUiState,
    onRunCode: (forceAiSandbox: Boolean) -> Unit,
    onRequestAiFix: () -> Unit,
) {
    val isRunning = executionState is ExecutionUiState.Running
    val isFixing = aiFixState is AiFixUiState.Loading
    val hasError = (executionState is ExecutionUiState.Completed && !executionState.result.isSuccess) ||
        executionState is ExecutionUiState.Error

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Button(
            onClick = { onRunCode(false) },
            enabled = !isRunning,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("run_code_button")
        ) {
            if (isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onSecondary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Running…")
            } else {
                Icon(
                    imageVector = if (language.supportsLocalJs) Icons.Rounded.Bolt else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (language.supportsLocalJs) {
                        stringResource(R.string.run_local_js)
                    } else {
                        stringResource(R.string.run_ai_sandbox)
                    },
                    maxLines = 1
                )
            }
        }

        if (language.supportsLocalJs) {
            OutlinedButton(
                onClick = { onRunCode(true) },
                enabled = !isRunning,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier.testTag("run_ai_sandbox_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("AI Trace", maxLines = 1)
            }
        }

        FilledTonalButton(
            onClick = onRequestAiFix,
            enabled = !isFixing,
            colors = if (hasError) {
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            } else {
                ButtonDefaults.filledTonalButtonColors()
            },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier.testTag("ai_fix_button")
        ) {
            if (isFixing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.ai_fix), maxLines = 1)
        }
    }
}

@Composable
private fun ConsoleAndAiPanel(
    executionState: ExecutionUiState,
    aiFixState: AiFixUiState,
    fontSizeSp: Int,
    onApplyAiFix: (String, Boolean) -> Unit,
    onClearConsole: () -> Unit,
    onCopyOutput: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val syntaxColors = LocalSyntaxColors.current
    val consoleScroll = rememberScrollState()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = syntaxColors.consoleBackground,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Terminal Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Console",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))

                when (executionState) {
                    is ExecutionUiState.Completed -> {
                        val res = executionState.result
                        val pillColor = if (res.isSuccess) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                        val pillTextColor = if (res.isSuccess) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                        Box(
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(pillColor)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Exit ${res.exitCode} • ${res.durationMs}ms • ${
                                    if (res.runMode == RunMode.DEVICE_JS) "JS" else "AI"
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = pillTextColor
                            )
                        }
                    }
                    is ExecutionUiState.Running -> {
                        Text(
                            text = executionState.modeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    else -> Unit
                }

                Spacer(Modifier.weight(1f))

                if (executionState is ExecutionUiState.Completed) {
                    val combined = buildString {
                        if (executionState.result.stdout.isNotBlank()) append(executionState.result.stdout)
                        if (executionState.result.stderr.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append(executionState.result.stderr)
                        }
                    }
                    if (combined.isNotEmpty()) {
                        IconButton(onClick = { onCopyOutput(combined) }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy console output",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onClearConsole,
                    modifier = Modifier.testTag("clear_console_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ClearAll,
                        contentDescription = "Clear console",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (executionState is ExecutionUiState.Running || aiFixState is AiFixUiState.Loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // Console Body + AI Fix Card
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp)
                    .verticalScroll(consoleScroll)
            ) {
                when (executionState) {
                    is ExecutionUiState.Idle -> {
                        Text(
                            text = "Tap Run to execute code. JavaScript runs locally on-device; Python, Kotlin, C++, Java, SQL & Bash run in Gemini AI Sandbox.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    is ExecutionUiState.Running -> {
                        Text(
                            text = "Executing in ${executionState.modeLabel}…",
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = (fontSizeSp - 1).coerceAtLeast(11).sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    is ExecutionUiState.Error -> {
                        SelectionContainer {
                            Text(
                                text = executionState.message,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = (fontSizeSp - 1).coerceAtLeast(11).sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                            )
                        }
                    }
                    is ExecutionUiState.Completed -> {
                        val res = executionState.result
                        SelectionContainer {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (res.stdout.isNotBlank()) {
                                    Text(
                                        text = res.stdout,
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (fontSizeSp - 1).coerceAtLeast(11).sp,
                                            lineHeight = (fontSizeSp + 4).sp,
                                            color = MaterialTheme.colorScheme.onBackground
                                        ),
                                        modifier = Modifier.testTag("console_stdout_text")
                                    )
                                }
                                if (!res.returnValue.isNullOrBlank()) {
                                    Text(
                                        text = "=> ${res.returnValue}",
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (fontSizeSp - 1).coerceAtLeast(11).sp,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                }
                                if (res.stderr.isNotBlank()) {
                                    Text(
                                        text = res.stderr,
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = (fontSizeSp - 1).coerceAtLeast(11).sp,
                                            lineHeight = (fontSizeSp + 4).sp,
                                            color = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier.testTag("console_stderr_text")
                                    )
                                }
                                if (res.stdout.isBlank() && res.stderr.isBlank() && res.returnValue.isNullOrBlank()) {
                                    Text(
                                        text = "(Program finished with no output)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (!res.summaryNote.isNullOrBlank()) {
                            Text(
                                text = res.summaryNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!res.quickFixCode.isNullOrBlank() && aiFixState !is AiFixUiState.Ready) {
                            OutlinedButton(
                                onClick = { onApplyAiFix(res.quickFixCode, true) },
                                modifier = Modifier.testTag("apply_quick_fix_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Apply AI Fix & Re-Run")
                            }
                        }
                    }
                }

                // Inline AI Fix Diagnosis Card
                when (aiFixState) {
                    is AiFixUiState.Ready -> {
                        val fix = aiFixState.suggestion
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = fix.diagnosis,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = fix.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onApplyAiFix(fix.fixedCode, true) },
                                        modifier = Modifier.testTag("apply_ai_fix_button")
                                    ) {
                                        Text("Apply Fix & Run")
                                    }
                                    OutlinedButton(
                                        onClick = { onApplyAiFix(fix.fixedCode, false) }
                                    ) {
                                        Text("Apply Only")
                                    }
                                }
                            }
                        }
                    }
                    is AiFixUiState.Error -> {
                        Text(
                            text = "AI Debugger: ${aiFixState.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}
