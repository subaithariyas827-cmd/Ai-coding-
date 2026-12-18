package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiCodeRepository
import com.example.auth.GoogleSignInButton
import com.example.auth.attemptAutoSignIn
import com.example.data.preferences.EditorPreferencesRepository
import com.example.data.repository.SnippetRepository
import com.example.firebase.configureAppCheck
import com.example.runner.JsLocalRunner
import com.example.ui.CodeRunnerViewModel
import com.example.ui.LibraryViewModel
import com.example.ui.components.AiChatScreen
import com.example.ui.components.EditorSettingsSheet
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.SaveSnippetDialog
import com.example.ui.components.SavedSnippetsScreen
import com.example.ui.components.WorkspaceScreen
import com.example.ui.theme.CodePulseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
    RUNNER("runner"),
    AI_CHAT("ai_chat"),
    LIBRARY("library"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            CodePulseApp()
        }
    }
}

@Composable
fun CodePulseApp() {
    val runnerViewModel: CodeRunnerViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                CodeRunnerViewModel(
                    jsRunner = JsLocalRunner(app.applicationContext),
                    aiRepository = AiCodeRepository(),
                    preferencesRepository = EditorPreferencesRepository(app.applicationContext),
                )
            }
        }
    )

    val editorSettings by runnerViewModel.editorSettings.collectAsStateWithLifecycle()
    val selectedLanguage by runnerViewModel.selectedLanguage.collectAsStateWithLifecycle()
    val codeText by runnerViewModel.codeText.collectAsStateWithLifecycle()
    val stdinText by runnerViewModel.stdinText.collectAsStateWithLifecycle()
    val activeSnippetId by runnerViewModel.activeSnippetId.collectAsStateWithLifecycle()
    val activeSnippetTitle by runnerViewModel.activeSnippetTitle.collectAsStateWithLifecycle()
    val executionState by runnerViewModel.executionState.collectAsStateWithLifecycle()
    val aiFixState by runnerViewModel.aiFixState.collectAsStateWithLifecycle()
    val aiGenState by runnerViewModel.aiGenState.collectAsStateWithLifecycle()
    val chatMessages by runnerViewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatSending by runnerViewModel.isChatSending.collectAsStateWithLifecycle()
    val chatError by runnerViewModel.chatError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val credentialManager = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope,
        )
    }

    val activeUid = currentUser?.uid
    val libraryViewModel: LibraryViewModel? = if (activeUid != null) {
        key(activeUid) {
            viewModel(
                key = activeUid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        LibraryViewModel(
                            repository = SnippetRepository(db),
                            currentUserId = activeUid,
                        )
                    }
                }
            )
        }
    } else {
        null
    }

    var currentTab by remember { mutableStateOf(AppTab.RUNNER) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSignInToSaveDialog by remember { mutableStateOf(false) }

    if (currentTab != AppTab.RUNNER) {
        BackHandler { currentTab = AppTab.RUNNER }
    }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    CodePulseTheme(darkTheme = editorSettings.darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentTab == AppTab.RUNNER,
                                onClick = { currentTab = AppTab.RUNNER },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == AppTab.RUNNER) Icons.Rounded.Code else Icons.Outlined.Code,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_runner)) },
                                modifier = Modifier.testTag("nav_tab_runner")
                            )
                            NavigationBarItem(
                                selected = currentTab == AppTab.AI_CHAT,
                                onClick = { currentTab = AppTab.AI_CHAT },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == AppTab.AI_CHAT) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_ai_chat)) },
                                modifier = Modifier.testTag("nav_tab_ai_chat")
                            )
                            NavigationBarItem(
                                selected = currentTab == AppTab.LIBRARY,
                                onClick = { currentTab = AppTab.LIBRARY },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == AppTab.LIBRARY) Icons.Rounded.Folder else Icons.Outlined.Folder,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_library)) },
                                modifier = Modifier.testTag("nav_tab_library")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            NavigationRailItem(
                                selected = currentTab == AppTab.RUNNER,
                                onClick = { currentTab = AppTab.RUNNER },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == AppTab.RUNNER) Icons.Rounded.Code else Icons.Outlined.Code,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_runner)) },
                                modifier = Modifier.testTag("rail_tab_runner")
                            )
                            NavigationRailItem(
                                selected = currentTab == AppTab.AI_CHAT,
                                onClick = { currentTab = AppTab.AI_CHAT },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == AppTab.AI_CHAT) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_ai_chat)) },
                                modifier = Modifier.testTag("rail_tab_ai_chat")
                            )
                            NavigationRailItem(
                                selected = currentTab == AppTab.LIBRARY,
                                onClick = { currentTab = AppTab.LIBRARY },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == AppTab.LIBRARY) Icons.Rounded.Folder else Icons.Outlined.Folder,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_library)) },
                                modifier = Modifier.testTag("rail_tab_library")
                            )
                        }
                    }

                    when (currentTab) {
                        AppTab.RUNNER -> WorkspaceScreen(
                            selectedLanguage = selectedLanguage,
                            activeSnippetTitle = activeSnippetTitle,
                            codeText = codeText,
                            stdinText = stdinText,
                            editorSettings = editorSettings,
                            executionState = executionState,
                            aiFixState = aiFixState,
                            aiGenState = aiGenState,
                            onCodeChange = runnerViewModel::updateCode,
                            onStdinChange = runnerViewModel::updateStdin,
                            onOpenLanguagePicker = { showLanguageSheet = true },
                            onOpenSaveDialog = {
                                if (currentUser != null) {
                                    showSaveDialog = true
                                } else {
                                    showSignInToSaveDialog = true
                                }
                            },
                            onOpenSettings = { showSettingsSheet = true },
                            onResetStarter = runnerViewModel::resetToStarterCode,
                            onRunCode = runnerViewModel::runCode,
                            onRequestAiFix = runnerViewModel::requestAiFix,
                            onApplyAiFix = runnerViewModel::applyAiFix,
                            onGenerateWithAi = runnerViewModel::generateOrEditCode,
                            onDismissAiGenBanner = runnerViewModel::dismissAiGenBanner,
                            onClearConsole = runnerViewModel::clearConsole,
                            onShowMessage = ::showMessage,
                            modifier = Modifier.weight(1f)
                        )

                        AppTab.AI_CHAT -> AiChatScreen(
                            selectedLanguage = selectedLanguage,
                            messages = chatMessages,
                            isSending = isChatSending,
                            chatError = chatError,
                            onSendMessage = runnerViewModel::sendChatMessage,
                            onApplyCodeToEditor = { newCode ->
                                runnerViewModel.updateCode(newCode)
                                currentTab = AppTab.RUNNER
                                showMessage("Loaded AI code into editor")
                            },
                            onClearChat = runnerViewModel::clearChat,
                            onShowMessage = ::showMessage,
                            modifier = Modifier.weight(1f)
                        )

                        AppTab.LIBRARY -> SavedSnippetsScreen(
                            currentUser = currentUser,
                            libraryViewModel = libraryViewModel,
                            onLoadTemplate = { tpl ->
                                runnerViewModel.loadTemplate(tpl)
                                currentTab = AppTab.RUNNER
                            },
                            onLoadSnippet = { snippet ->
                                runnerViewModel.loadSavedSnippet(snippet)
                                currentTab = AppTab.RUNNER
                            },
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                            onShowMessage = ::showMessage,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (showLanguageSheet) {
            LanguagePickerSheet(
                selectedLanguage = selectedLanguage,
                onSelect = runnerViewModel::selectLanguage,
                onDismiss = { showLanguageSheet = false }
            )
        }

        if (showSettingsSheet) {
            EditorSettingsSheet(
                settings = editorSettings,
                onDarkThemeChange = runnerViewModel::setDarkTheme,
                onFontSizeChange = runnerViewModel::setFontSizeSp,
                onLineNumbersChange = runnerViewModel::setShowLineNumbers,
                onDismiss = { showSettingsSheet = false }
            )
        }

        if (showSaveDialog && libraryViewModel != null) {
            val isSaving by libraryViewModel.isSaving.collectAsStateWithLifecycle()
            SaveSnippetDialog(
                initialTitle = activeSnippetTitle,
                isUpdating = activeSnippetId != null,
                isSaving = isSaving,
                onConfirm = { title ->
                    val (out, mode) = runnerViewModel.currentOutputSummary()
                    libraryViewModel.saveSnippet(
                        existingId = activeSnippetId,
                        title = title,
                        language = selectedLanguage,
                        code = codeText,
                        lastOutput = out,
                        lastRunMode = mode,
                    ) { res ->
                        res.onSuccess { savedId ->
                            runnerViewModel.markSavedSnippet(savedId, title)
                            showSaveDialog = false
                            showMessage("Saved \"$title\" to cloud")
                        }.onFailure { err ->
                            showMessage(err.localizedMessage ?: "Failed to save snippet")
                        }
                    }
                },
                onDismiss = { showSaveDialog = false }
            )
        }

        if (showSignInToSaveDialog) {
            AlertDialog(
                onDismissRequest = { showSignInToSaveDialog = false },
                title = { Text("Sign in to Save Snippets") },
                text = {
                    Text("Sign in with Google to save your code snippets and outputs to your personal cloud library.")
                },
                confirmButton = {
                    GoogleSignInButton(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                            showSignInToSaveDialog = false
                            showSaveDialog = true
                        },
                        onAuthError = { msg -> showMessage(msg) }
                    )
                },
                dismissButton = {
                    TextButton(onClick = { showSignInToSaveDialog = false }) {
                        Text("Not now")
                    }
                }
            )
        }
    }
}
