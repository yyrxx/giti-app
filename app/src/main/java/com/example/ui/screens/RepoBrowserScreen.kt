package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.LocalAppStrings
import com.example.model.GitHubRepo
import com.example.model.RepoItemType
import com.example.model.RepoTreeItem
import com.example.ui.components.ConfirmDeleteRepoDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GitiAtmosphereBackground
import com.example.utils.FormatUtils
import com.example.viewmodel.RepoBrowserUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoBrowserScreen(
    state: RepoBrowserUiState,
    onBackToRepos: () -> Unit,
    onNavigateUpFolder: () -> Boolean,
    onOpenFolder: (String) -> Unit,
    onBreadcrumbClick: (String) -> Unit,
    onSelectBranch: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenUpload: (GitHubRepo, branch: String, currentFolder: String) -> Unit,
    onOpenNewFileEditor: (GitHubRepo, branch: String, path: String) -> Unit,
    onEditFile: (RepoTreeItem) -> Unit,
    onRenameFile: (RepoTreeItem, String) -> Unit,
    onDeleteFile: (RepoTreeItem) -> Unit,
    onDeleteFolder: (RepoTreeItem) -> Unit,
    onDeleteRepo: (GitHubRepo) -> Unit
) {
    val strings = LocalAppStrings.current
    val repo = state.repo ?: return

    var showBranchDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showRepoDeleteDialog by remember { mutableStateOf(false) }
    var fileToRename by remember { mutableStateOf<RepoTreeItem?>(null) }
    var fileToDelete by remember { mutableStateOf<RepoTreeItem?>(null) }
    var folderToDelete by remember { mutableStateOf<RepoTreeItem?>(null) }

    BackHandler {
        if (!onNavigateUpFolder()) {
            onBackToRepos()
        }
    }

    GitiAtmosphereBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (!onNavigateUpFolder()) onBackToRepos()
                            },
                            modifier = Modifier.testTag("browser_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = repo.name,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${strings.branchLabel}: ${state.activeBranch}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showNewFileDialog = true },
                            enabled = !state.isMutating,
                            modifier = Modifier.testTag("browser_new_file_button")
                        ) {
                            Icon(Icons.Filled.NoteAdd, contentDescription = strings.newFileTitle)
                        }
                        IconButton(
                            onClick = onRefresh,
                            enabled = !state.isLoading && !state.isMutating,
                            modifier = Modifier.testTag("browser_refresh_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = strings.refresh)
                        }
                        IconButton(
                            onClick = { showRepoDeleteDialog = true },
                            enabled = !state.isMutating,
                            modifier = Modifier.testTag("browser_delete_repo_button")
                        ) {
                            Icon(
                                Icons.Filled.DeleteForever,
                                contentDescription = strings.deleteRepo,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { onOpenUpload(repo, state.activeBranch, state.currentPath) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("browser_upload_fab")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = strings.uploadToRepo)
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(strings.browserSearchHint) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = strings.close)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browser_search_input")
                    )
                    if (state.branches.size > 1) {
                        AssistChip(
                            onClick = { showBranchDialog = true },
                            label = { Text(state.activeBranch, maxLines = 1) },
                            modifier = Modifier.testTag("browser_branch_chip")
                        )
                    }
                }

                // Breadcrumbs
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { onBreadcrumbClick("") },
                        label = { Text(strings.rootFolderLabel) },
                        modifier = Modifier.testTag("breadcrumb_root")
                    )
                    val segments = state.currentPath.split('/').filter { it.isNotEmpty() }
                    var runningPath = ""
                    segments.forEach { seg ->
                        runningPath = if (runningPath.isEmpty()) seg else "$runningPath/$seg"
                        val target = runningPath
                        Text("/", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AssistChip(
                            onClick = { onBreadcrumbClick(target) },
                            label = { Text(seg) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                when {
                    state.isLoading || state.isMutating -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    state.errorMessage != null -> {
                        EmptyStateView(
                            icon = Icons.Filled.Warning,
                            title = state.errorMessage,
                            subtitle = repo.fullName,
                            actionLabel = strings.retry,
                            onAction = onRefresh
                        )
                    }
                    state.visibleItems.isEmpty() -> {
                        EmptyStateView(
                            icon = Icons.Filled.Folder,
                            title = strings.browserEmptyTitle,
                            subtitle = strings.browserEmptySubtitle,
                            actionLabel = strings.uploadToRepo,
                            onAction = { onOpenUpload(repo, state.activeBranch, state.currentPath) }
                        )
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.visibleItems, key = { "${it.type}_${it.path}" }) { item ->
                                RepoTreeRow(
                                    item = item,
                                    showFullPath = state.searchQuery.isNotBlank(),
                                    onClick = {
                                        if (item.type == RepoItemType.DIR) {
                                            onOpenFolder(item.path)
                                        } else {
                                            onEditFile(item)
                                        }
                                    },
                                    onEdit = { onEditFile(item) },
                                    onRename = { fileToRename = item },
                                    onDeleteFile = { fileToDelete = item },
                                    onDeleteFolder = { folderToDelete = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBranchDialog) {
        AlertDialog(
            onDismissRequest = { showBranchDialog = false },
            title = { Text(strings.switchBranchTitle) },
            text = {
                Column {
                    state.branches.forEach { branch ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showBranchDialog = false
                                    onSelectBranch(branch.name)
                                },
                            color = if (branch.name == state.activeBranch) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = branch.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = { showBranchDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showNewFileDialog) {
        var newPath by remember {
            mutableStateOf(if (state.currentPath.isEmpty()) "" else "${state.currentPath}/")
        }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text(strings.newFileTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPath,
                        onValueChange = { newPath = it },
                        label = { Text(strings.newFilePathLabel) },
                        placeholder = { Text(strings.newFilePathHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_file_path_input")
                    )
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showNewFileDialog = false }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNewFileDialog = false
                        onOpenNewFileEditor(repo, state.activeBranch, newPath)
                    },
                    enabled = newPath.trim().trim('/').isNotEmpty(),
                    modifier = Modifier.testTag("new_file_confirm_button")
                ) {
                    Text(strings.create)
                }
            }
        )
    }

    fileToRename?.let { item ->
        var newPath by remember(item.path) { mutableStateOf(item.path) }
        AlertDialog(
            onDismissRequest = { fileToRename = null },
            title = { Text(strings.renameTitle) },
            text = {
                OutlinedTextField(
                    value = newPath,
                    onValueChange = { newPath = it },
                    label = { Text(strings.renameNewPathLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_file_input")
                )
            },
            dismissButton = {
                OutlinedButton(onClick = { fileToRename = null }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        fileToRename = null
                        onRenameFile(item, newPath)
                    },
                    enabled = newPath.isNotBlank() && newPath.trim() != item.path,
                    modifier = Modifier.testTag("rename_file_confirm_button")
                ) {
                    Text(strings.rename)
                }
            }
        )
    }

    fileToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(strings.deleteFileTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.deleteFileWarning)
                    Text(item.path, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { fileToDelete = null }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        fileToDelete = null
                        onDeleteFile(item)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_file_button")
                ) {
                    Text(strings.delete)
                }
            }
        )
    }

    folderToDelete?.let { folder ->
        val fileCount = state.countFilesInsideFolder(folder.path)
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            icon = { Icon(Icons.Filled.FolderDelete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(strings.deleteFolderTitle, color = MaterialTheme.colorScheme.error) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.deleteFolderWarningPrefix)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = folder.path,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "${strings.deleteFolderCountLabel} $fileCount",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { folderToDelete = null }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        folderToDelete = null
                        onDeleteFolder(folder)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_folder_button")
                ) {
                    Text(strings.delete)
                }
            }
        )
    }

    if (showRepoDeleteDialog) {
        ConfirmDeleteRepoDialog(
            repo = repo,
            onDismiss = { showRepoDeleteDialog = false },
            onConfirmDelete = {
                showRepoDeleteDialog = false
                onDeleteRepo(repo)
            }
        )
    }
}

@Composable
private fun RepoTreeRow(
    item: RepoTreeItem,
    showFullPath: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onDeleteFile: () -> Unit,
    onDeleteFolder: () -> Unit
) {
    val strings = LocalAppStrings.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("tree_item_${item.name}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (item.type == RepoItemType.DIR) Icons.Filled.Folder else Icons.Filled.Description,
                contentDescription = null,
                tint = if (item.type == RepoItemType.DIR) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondary
                },
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showFullPath) item.path else item.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (item.type == RepoItemType.FILE) {
                    Text(
                        text = FormatUtils.formatBytes(item.sizeBytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("tree_menu_${item.name}")
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = strings.openMenu)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (item.type == RepoItemType.FILE) {
                        DropdownMenuItem(
                            text = { Text(strings.fileActionEdit) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.fileActionRename) },
                            leadingIcon = { Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.fileActionDelete, color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.DeleteForever,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteFile()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(strings.folderActionDelete, color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.FolderDelete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteFolder()
                            }
                        )
                    }
                }
            }
        }
    }
}
