package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.config.LocalAppStrings
import com.example.config.stringsFor
import com.example.data.SafeZipAndFileProcessor
import com.example.model.AppLanguage
import com.example.ui.components.GitiAtmosphereBackground
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.RepoBrowserScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.theme.GitiAppTheme
import com.example.utils.FormatUtils
import com.example.viewmodel.GitiAppViewModel
import com.example.viewmodel.RepoBrowserViewModel
import com.example.viewmodel.UploadAndEditorViewModel

private sealed interface AppScreen {
    data object Home : AppScreen
    data object RepoBrowser : AppScreen
    data object Upload : AppScreen
    data object Editor : AppScreen
    data object Settings : AppScreen
    data object About : AppScreen
}

class MainActivity : ComponentActivity() {

    private val mainViewModel: GitiAppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (mainViewModel.handleIncomingOAuthIntent(intent)) {
            intent?.data = null
        }

        setContent {
            val mainState by mainViewModel.uiState.collectAsStateWithLifecycle()
            val fileProcessor = remember { SafeZipAndFileProcessor(applicationContext) }
            val browserViewModel = remember { RepoBrowserViewModel(mainViewModel.gitHubRepository) }
            val uploadEditorViewModel = remember {
                UploadAndEditorViewModel(mainViewModel.gitHubRepository, fileProcessor)
            }

            GitiAppTheme(
                themeMode = mainState.settings.themeMode,
                language = mainState.settings.language
            ) {
                GitiAppRoot(
                    mainViewModel = mainViewModel,
                    browserViewModel = browserViewModel,
                    uploadEditorViewModel = uploadEditorViewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (mainViewModel.handleIncomingOAuthIntent(intent)) {
            intent.data = null
        }
    }
}

@Composable
private fun GitiAppRoot(
    mainViewModel: GitiAppViewModel,
    browserViewModel: RepoBrowserViewModel,
    uploadEditorViewModel: UploadAndEditorViewModel
) {
    val mainState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val browserState by browserViewModel.uiState.collectAsStateWithLifecycle()
    val uploadState by uploadEditorViewModel.uploadState.collectAsStateWithLifecycle()
    val editorState by uploadEditorViewModel.editorState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }
    var previousBeforeOverlay by remember { mutableStateOf<AppScreen>(AppScreen.Home) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mainState.snackbarMessage) {
        val msg = mainState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearSnackbar()
    }

    LaunchedEffect(mainState.isAuthenticated) {
        if (!mainState.isAuthenticated) {
            currentScreen = AppScreen.Home
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (mainState.snackbarIsError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (mainState.snackbarIsError) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    ) { _ ->
        when {
            mainState.isInitializing -> {
                GitiAtmosphereBackground {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            !mainState.isAuthenticated -> {
                LoginScreen(
                    isBusy = mainState.isAuthBusy,
                    authMessage = mainState.authMessage,
                    authIsError = mainState.authIsError,
                    onToggleLanguage = {
                        val next = if (mainState.settings.language == AppLanguage.AR) {
                            AppLanguage.EN
                        } else {
                            AppLanguage.AR
                        }
                        mainViewModel.setLanguage(next)
                    },
                    onStartOAuth = {
                        mainViewModel.startOAuthWebFlow { uri ->
                            FormatUtils.openExternalUrl(context, uri.toString())
                        }
                    },
                    onSignInWithPat = { token ->
                        mainViewModel.signInWithPat(token)
                    },
                    onClearMessage = { mainViewModel.clearAuthMessage() }
                )
            }

            else -> {
                val user = mainState.user!!
                when (currentScreen) {
                    AppScreen.Home -> {
                        HomeScreen(
                            user = user,
                            repos = mainState.filteredRepos,
                            isLoading = mainState.isReposLoading,
                            isActionBusy = mainState.isRepoActionBusy,
                            searchQuery = mainState.repoSearchQuery,
                            activeFilter = mainState.repoFilter,
                            onSearchChange = { mainViewModel.updateRepoSearch(it) },
                            onFilterChange = { mainViewModel.updateRepoFilter(it) },
                            onRefresh = { mainViewModel.loadRepositories() },
                            onOpenRepo = { repo ->
                                browserViewModel.openRepository(repo, strings)
                                currentScreen = AppScreen.RepoBrowser
                            },
                            onQuickUpload = { repo ->
                                previousBeforeOverlay = AppScreen.Home
                                uploadEditorViewModel.initUploadTarget(
                                    repo = repo,
                                    branch = repo.defaultBranch,
                                    currentFolder = "",
                                    defaultCommitMsg = strings.uploadDefaultCommitMessage
                                )
                                currentScreen = AppScreen.Upload
                            },
                            onCreateRepo = { name, desc, isPrivate, autoInit ->
                                mainViewModel.createRepository(name, desc, isPrivate, autoInit) { created ->
                                    browserViewModel.openRepository(created, stringsFor(mainState.settings.language))
                                    currentScreen = AppScreen.RepoBrowser
                                }
                            },
                            onDeleteRepo = { repo ->
                                mainViewModel.deleteRepository(repo)
                            },
                            onOpenSettings = { currentScreen = AppScreen.Settings },
                            onOpenAbout = { currentScreen = AppScreen.About },
                            onSignOut = { mainViewModel.signOut() },
                            onShowMessage = { msg, err -> mainViewModel.showMessage(msg, err) }
                        )
                    }

                    AppScreen.RepoBrowser -> {
                        RepoBrowserScreen(
                            state = browserState,
                            onBackToRepos = { currentScreen = AppScreen.Home },
                            onNavigateUpFolder = { browserViewModel.navigateUpFolder() },
                            onOpenFolder = { path -> browserViewModel.navigateIntoFolder(path) },
                            onBreadcrumbClick = { path -> browserViewModel.navigateToBreadcrumb(path) },
                            onSelectBranch = { branch -> browserViewModel.selectBranch(branch, strings) },
                            onSearchChange = { browserViewModel.updateSearch(it) },
                            onRefresh = { browserViewModel.refresh(strings) },
                            onOpenUpload = { repo, branch, folder ->
                                previousBeforeOverlay = AppScreen.RepoBrowser
                                uploadEditorViewModel.initUploadTarget(
                                    repo = repo,
                                    branch = branch,
                                    currentFolder = folder,
                                    defaultCommitMsg = strings.uploadDefaultCommitMessage
                                )
                                currentScreen = AppScreen.Upload
                            },
                            onOpenNewFileEditor = { repo, branch, path ->
                                uploadEditorViewModel.openNewFile(repo, branch, path)
                                currentScreen = AppScreen.Editor
                            },
                            onEditFile = { item ->
                                val repo = browserState.repo ?: return@RepoBrowserScreen
                                uploadEditorViewModel.openExistingFile(
                                    repo = repo,
                                    branch = browserState.activeBranch,
                                    path = item.path,
                                    strings = strings
                                )
                                currentScreen = AppScreen.Editor
                            },
                            onRenameFile = { item, newPath ->
                                browserViewModel.renameFile(item, newPath, strings) { msg, err ->
                                    mainViewModel.showMessage(msg, err)
                                }
                            },
                            onDeleteFile = { item ->
                                browserViewModel.deleteFile(item, strings) { msg, err ->
                                    mainViewModel.showMessage(msg, err)
                                }
                            },
                            onDeleteFolder = { folder ->
                                browserViewModel.deleteFolderRecursively(folder, strings) { msg, err ->
                                    mainViewModel.showMessage(msg, err)
                                }
                            },
                            onDeleteRepo = { repo ->
                                mainViewModel.deleteRepository(repo) {
                                    currentScreen = AppScreen.Home
                                }
                            }
                        )
                    }

                    AppScreen.Upload -> {
                        UploadScreen(
                            state = uploadState,
                            onPickZip = { uri -> uploadEditorViewModel.prepareZip(uri, strings) },
                            onPickFolder = { uri -> uploadEditorViewModel.prepareFolder(uri, strings) },
                            onPickFiles = { uris -> uploadEditorViewModel.prepareFiles(uris, strings) },
                            onCommitMessageChange = { uploadEditorViewModel.updateCommitMessage(it) },
                            onStartUpload = {
                                uploadEditorViewModel.startLockedUpload(strings) {
                                    val repo = uploadState.repo
                                    if (repo != null) {
                                        browserViewModel.refresh(strings)
                                    }
                                    mainViewModel.loadRepositories()
                                }
                            },
                            onResetUpload = { uploadEditorViewModel.resetUploadAfterCompletion() },
                            onExitToRepo = {
                                val repo = uploadState.repo
                                uploadEditorViewModel.resetUploadAfterCompletion()
                                if (previousBeforeOverlay == AppScreen.RepoBrowser && repo != null) {
                                    browserViewModel.refresh(strings)
                                    currentScreen = AppScreen.RepoBrowser
                                } else {
                                    currentScreen = AppScreen.Home
                                }
                            },
                            onBlockedBackToast = {
                                mainViewModel.showMessage(strings.uploadLockExitBlocked, true)
                            }
                        )
                    }

                    AppScreen.Editor -> {
                        EditorScreen(
                            state = editorState,
                            onContentChange = { uploadEditorViewModel.updateEditorContent(it) },
                            onSaveCommit = { msg ->
                                uploadEditorViewModel.saveEditorDocument(msg, strings) { resultMsg, isErr ->
                                    mainViewModel.showMessage(resultMsg, isErr)
                                    if (!isErr) {
                                        browserViewModel.refresh(strings)
                                    }
                                }
                            },
                            onBack = { currentScreen = AppScreen.RepoBrowser }
                        )
                    }

                    AppScreen.Settings -> {
                        SettingsScreen(
                            settings = mainState.settings,
                            user = mainState.user,
                            isBusy = mainState.isAuthBusy,
                            onBack = { currentScreen = AppScreen.Home },
                            onSelectTheme = { mainViewModel.setThemeMode(it) },
                            onSelectLanguage = { mainViewModel.setLanguage(it) },
                            onSaveProxyUrl = { mainViewModel.saveOAuthProxyUrl(it) },
                            onUpdatePat = { mainViewModel.signInWithPat(it, fromSettings = true) },
                            onSignOut = { mainViewModel.signOut() }
                        )
                    }

                    AppScreen.About -> {
                        AboutScreen(
                            onBack = { currentScreen = AppScreen.Home },
                            onShowMessage = { msg, err -> mainViewModel.showMessage(msg, err) }
                        )
                    }
                }
            }
        }
    }
}
