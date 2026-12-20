package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.config.AppConfig
import com.example.config.LocalAppStrings
import com.example.model.GitHubRepo
import com.example.model.GitHubUser
import com.example.model.RepoFilter
import com.example.ui.components.AppLogoMark
import com.example.ui.components.ConfirmDeleteRepoDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GitiAtmosphereBackground
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSemanticColors
import com.example.utils.FormatUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    user: GitHubUser,
    repos: List<GitHubRepo>,
    isLoading: Boolean,
    isActionBusy: Boolean,
    searchQuery: String,
    activeFilter: RepoFilter,
    onSearchChange: (String) -> Unit,
    onFilterChange: (RepoFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpenRepo: (GitHubRepo) -> Unit,
    onQuickUpload: (GitHubRepo) -> Unit,
    onCreateRepo: (name: String, desc: String, isPrivate: Boolean, autoInit: Boolean) -> Unit,
    onDeleteRepo: (GitHubRepo) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var repoToDelete by remember { mutableStateOf<GitHubRepo?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 310.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        AppLogoMark(size = 50.dp, cornerRadius = 14.dp)
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.copyrightLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!user.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = user.avatarUrl,
                                    contentDescription = user.login,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.size(44.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = user.login.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.name?.takeIf { it.isNotBlank() } ?: user.login,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${user.login}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    NavigationDrawerItem(
                        label = { Text(strings.drawerRepos) },
                        selected = true,
                        icon = { Icon(Icons.Filled.FolderCopy, contentDescription = null) },
                        onClick = { scope.launch { drawerState.close() } },
                        modifier = Modifier.testTag("drawer_repos_item")
                    )

                    NavigationDrawerItem(
                        label = { Text(strings.drawerSettings) },
                        selected = false,
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("drawer_settings_item")
                    )

                    NavigationDrawerItem(
                        label = { Text(strings.drawerAbout) },
                        selected = false,
                        icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenAbout()
                        },
                        modifier = Modifier.testTag("drawer_about_item")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = strings.drawerContactTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (!FormatUtils.openEmail(
                                        context,
                                        AppConfig.CONTACT_EMAIL,
                                        AppConfig.APP_NAME
                                    )
                                ) {
                                    onShowMessage(strings.aboutOpenFailed, true)
                                }
                            },
                            modifier = Modifier.testTag("drawer_email_button")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.gmail),
                                contentDescription = strings.aboutEmailLabel,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (!FormatUtils.openExternalUrl(
                                        context,
                                        AppConfig.WHATSAPP_URL
                                    )
                                ) {
                                    onShowMessage(strings.aboutOpenFailed, true)
                                }
                            },
                            modifier = Modifier.testTag("drawer_whatsapp_button")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.whatsapp),
                                contentDescription = strings.aboutWhatsAppLabel,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (!FormatUtils.openExternalUrl(
                                        context,
                                        AppConfig.TELEGRAM_URL
                                    )
                                ) {
                                    onShowMessage(strings.aboutOpenFailed, true)
                                }
                            },
                            modifier = Modifier.testTag("drawer_telegram_button")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.telegram),
                                contentDescription = strings.aboutTelegramLabel,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))
                    NavigationDrawerItem(
                        label = {
                            Text(
                                strings.drawerSignOut,
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        selected = false,
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            scope.launch { drawerState.close() }
                            showSignOutDialog = true
                        },
                        modifier = Modifier.testTag("drawer_sign_out_item")
                    )
                }
            }
        }
    ) {
        GitiAtmosphereBackground {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(
                                    Icons.Filled.Menu,
                                    contentDescription = strings.openMenu
                                )
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AppLogoMark(size = 32.dp, cornerRadius = 9.dp)
                                Column {
                                    Text(
                                        text = strings.reposTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${repos.size} ${strings.repoCountSuffix}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onRefresh,
                                enabled = !isLoading,
                                modifier = Modifier.testTag("refresh_repos_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Refresh,
                                        contentDescription = strings.refresh
                                    )
                                }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { showCreateDialog = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("create_repo_fab")
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = strings.createRepoTitle
                        )
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(strings.reposSearchHint) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = strings.close
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("repo_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeFilter == RepoFilter.ALL,
                            onClick = { onFilterChange(RepoFilter.ALL) },
                            label = { Text(strings.filterAll) },
                            modifier = Modifier.testTag("filter_all_chip")
                        )

                        FilterChip(
                            selected = activeFilter == RepoFilter.PUBLIC,
                            onClick = { onFilterChange(RepoFilter.PUBLIC) },
                            label = { Text(strings.filterPublic) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("filter_public_chip")
                        )

                        FilterChip(
                            selected = activeFilter == RepoFilter.PRIVATE,
                            onClick = { onFilterChange(RepoFilter.PRIVATE) },
                            label = { Text(strings.filterPrivate) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("filter_private_chip")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when {
                        isLoading && repos.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        repos.isEmpty() && searchQuery.isNotBlank() -> {
                            EmptyStateView(
                                icon = Icons.Filled.Search,
                                title = strings.noSearchResults,
                                subtitle = strings.reposSearchHint
                            )
                        }

                        repos.isEmpty() -> {
                            EmptyStateView(
                                icon = Icons.Filled.FolderCopy,
                                title = strings.noReposTitle,
                                subtitle = strings.noReposSubtitle,
                                actionLabel = strings.createRepoTitle,
                                onAction = { showCreateDialog = true }
                            )
                        }

                        else -> {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    bottom = 96.dp,
                                    top = 4.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(repos, key = { it.id }) { repo ->
                                    RepositoryCard(
                                        repo = repo,
                                        enabled = !isActionBusy,
                                        onOpen = { onOpenRepo(repo) },
                                        onQuickUpload = { onQuickUpload(repo) },
                                        onDelete = { repoToDelete = repo }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateRepoDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, isPrivate, autoInit ->
                showCreateDialog = false
                onCreateRepo(name, desc, isPrivate, autoInit)
            }
        )
    }

    repoToDelete?.let { repo ->
        ConfirmDeleteRepoDialog(
            repo = repo,
            onDismiss = { repoToDelete = null },
            onConfirmDelete = {
                repoToDelete = null
                onDeleteRepo(repo)
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(strings.signOutConfirmTitle) },
            text = { Text(strings.signOutConfirmBody) },
            dismissButton = {
                OutlinedButton(
                    onClick = { showSignOutDialog = false }
                ) {
                    Text(strings.cancel)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text(strings.drawerSignOut)
                }
            }
        )
    }
}

@Composable
private fun RepositoryCard(
    repo: GitHubRepo,
    enabled: Boolean,
    onOpen: () -> Unit,
    onQuickUpload: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val semantic = LocalSemanticColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onOpen)
            .testTag("repo_card_${repo.name}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = repo.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    text = if (repo.isPrivate) {
                        strings.privateBadge
                    } else {
                        strings.publicBadge
                    },
                    color = if (repo.isPrivate) {
                        semantic.warning
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    containerColor = if (repo.isPrivate) {
                        semantic.warning.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    },
                    icon = if (repo.isPrivate) {
                        Icons.Filled.Lock
                    } else {
                        Icons.Filled.Public
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = repo.description?.takeIf { it.isNotBlank() }
                    ?: strings.emptyDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!repo.language.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = repo.language,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = semantic.warning,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = repo.stargazersCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "${strings.updatedLabel} ${FormatUtils.formatShortDate(repo.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onQuickUpload,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("repo_upload_btn_${repo.name}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        strings.uploadToRepo,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                IconButton(
                    onClick = onDelete,
                    enabled = enabled,
                    modifier = Modifier.testTag("repo_delete_btn_${repo.name}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = strings.deleteRepo,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateRepoDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, isPrivate: Boolean, autoInit: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var autoInit by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createRepoTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.createRepoNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_repo_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.createRepoDescLabel) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_repo_desc_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        strings.createRepoPrivateLabel,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it },
                        modifier = Modifier.testTag("create_repo_private_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        strings.createRepoInitReadme,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = autoInit,
                        onCheckedChange = { autoInit = it },
                        modifier = Modifier.testTag("create_repo_readme_switch")
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(name, description, isPrivate, autoInit)
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("create_repo_submit_button")
            ) {
                Text(strings.create)
            }
        }
    )
}
