package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.LocalAppStrings
import com.example.model.UploadStage
import com.example.ui.components.GitiAtmosphereBackground
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSemanticColors
import com.example.utils.FormatUtils
import com.example.viewmodel.UploadUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadScreen(
    state: UploadUiState,
    onPickZip: (Uri) -> Unit,
    onPickFolder: (Uri) -> Unit,
    onPickFiles: (List<Uri>) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onStartUpload: () -> Unit,
    onResetUpload: () -> Unit,
    onExitToRepo: () -> Unit,
    onBlockedBackToast: () -> Unit
) {
    val strings = LocalAppStrings.current
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    val isLocked = state.progress.isLocked
    val stage = state.progress.stage

    // قفل صارم لزر الرجوع أثناء تجهيز الأرشيف أو أثناء الرفع
    BackHandler(enabled = true) {
        if (isLocked) {
            onBlockedBackToast()
        } else {
            onExitToRepo()
        }
    }

    // إبقاء الشاشة مضاءة أثناء الرفع المقفول
    DisposableEffect(isLocked) {
        val window = (context as? Activity)?.window
        if (isLocked) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickZip(uri)
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onPickFolder(uri)
    }

    val filesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onPickFiles(uris)
    }

    GitiAtmosphereBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        // إخفاء زر الرجوع تماماً أثناء الرفع المقفول
                        if (!isLocked) {
                            IconButton(
                                onClick = onExitToRepo,
                                modifier = Modifier.testTag("upload_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("upload_lock_icon"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = semantic.warning,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = strings.uploadTitle,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1
                            )
                            Text(
                                text = "${state.repo?.name.orEmpty()} (${state.branch})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when {
                    // حالة التقدم / القفل الصارم أثناء التنفيذ
                    isLocked || stage == UploadStage.PREPARING_BRANCH ||
                        stage == UploadStage.UPLOADING_BLOBS || stage == UploadStage.CREATING_TREE ||
                        stage == UploadStage.CREATING_COMMIT || stage == UploadStage.UPDATING_REF ||
                        stage == UploadStage.CLEANING_UP -> {
                        UploadLockedProgressCard(state = state)
                    }

                    // حالة النجاح النهائية (مفتوح القفل)
                    stage == UploadStage.SUCCESS -> {
                        UploadResultCard(
                            isSuccess = true,
                            state = state,
                            onPrimary = onExitToRepo,
                            onSecondary = onResetUpload
                        )
                    }

                    // حالة الفشل النهائية (مفتوح القفل)
                    stage == UploadStage.ERROR -> {
                        UploadResultCard(
                            isSuccess = false,
                            state = state,
                            onPrimary = onResetUpload,
                            onSecondary = onExitToRepo
                        )
                    }

                    // حالة الاختيار والمعاينة قبل بدء الرفع
                    else -> {
                        Text(
                            text = strings.uploadSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // ملاحظة معلوماتية فقط حول إزالة المجلد الجذري التلقائية (بدون أي Toggle)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.uploadAutoRootInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        UploadSourceOptionCard(
                            icon = Icons.Filled.FolderZip,
                            title = strings.uploadModeZip,
                            subtitle = strings.uploadModeZipDesc,
                            accent = MaterialTheme.colorScheme.primary,
                            testTag = "pick_zip_button",
                            onClick = {
                                zipPicker.launch(
                                    arrayOf(
                                        "application/zip",
                                        "application/x-zip-compressed",
                                        "application/octet-stream"
                                    )
                                )
                            }
                        )

                        UploadSourceOptionCard(
                            icon = Icons.Filled.FolderOpen,
                            title = strings.uploadModeFolder,
                            subtitle = strings.uploadModeFolderDesc,
                            accent = MaterialTheme.colorScheme.secondary,
                            testTag = "pick_folder_button",
                            onClick = { folderPicker.launch(null) }
                        )

                        UploadSourceOptionCard(
                            icon = Icons.Filled.AttachFile,
                            title = strings.uploadModeFiles,
                            subtitle = strings.uploadModeFilesDesc,
                            accent = MaterialTheme.colorScheme.tertiary,
                            testTag = "pick_files_button",
                            onClick = { filesPicker.launch(arrayOf("*/*")) }
                        )

                        if (!state.prepareError.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = state.prepareError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        val plan = state.preparedPlan
                        if (plan != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "${strings.uploadPreviewTitle}: ${plan.sourceLabel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(strings.uploadFilesCountLabel, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = plan.files.size.toString(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(strings.uploadTotalSizeLabel, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = FormatUtils.formatBytes(plan.totalBytes),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (plan.ignoredCount > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(strings.uploadIgnoredCountLabel, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = plan.ignoredCount.toString(),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = semantic.warning
                                            )
                                        }
                                    }
                                    if (!plan.strippedRootFolder.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = semantic.success.copy(alpha = 0.14f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Info,
                                                    contentDescription = null,
                                                    tint = semantic.success,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "${strings.uploadRootStrippedNote} ${plan.strippedRootFolder}/",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = semantic.success,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = state.commitMessage,
                                        onValueChange = onCommitMessageChange,
                                        label = { Text(strings.uploadCommitMessageLabel) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("upload_commit_message_input")
                                    )

                                    Button(
                                        onClick = onStartUpload,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("start_fast_upload_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudUpload,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.uploadStartButton)
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = strings.uploadSelectFirst,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun UploadSourceOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UploadLockedProgressCard(state: UploadUiState) {
    val strings = LocalAppStrings.current
    val semantic = LocalSemanticColors.current
    val progress = state.progress
    val percent = (progress.progressFraction * 100f).toInt().coerceIn(0, 100)

    val stageLabel = when (progress.stage) {
        UploadStage.VALIDATING_ZIP -> strings.uploadStageValidatingZip
        UploadStage.NORMALIZING -> strings.uploadStageNormalizing
        UploadStage.PREPARING_BRANCH -> strings.uploadStagePreparingBranch
        UploadStage.UPLOADING_BLOBS -> strings.uploadStageUploadingBlobs
        UploadStage.CREATING_TREE -> strings.uploadStageCreatingTree
        UploadStage.CREATING_COMMIT -> strings.uploadStageCreatingCommit
        UploadStage.UPDATING_REF -> strings.uploadStageUpdatingRef
        UploadStage.CLEANING_UP -> strings.uploadStageCleaningUp
        else -> strings.loading
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upload_locked_banner"),
        shape = RoundedCornerShape(14.dp),
        color = semantic.warning.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, semantic.warning.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = semantic.warning
            )
            Text(
                text = strings.uploadLockBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(56.dp),
                strokeWidth = 4.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stageLabel,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            LinearProgressIndicator(
                progress = { progress.progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            if (progress.totalFiles > 0) {
                Text(
                    text = "${strings.uploadProgressCountLabel}: ${progress.uploadedFiles} / ${progress.totalFiles}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (progress.currentFileName.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.uploadCurrentFileLabel} ${progress.currentFileName}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadResultCard(
    isSuccess: Boolean,
    state: UploadUiState,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit
) {
    val strings = LocalAppStrings.current
    val semantic = LocalSemanticColors.current
    val accent = if (isSuccess) semantic.success else MaterialTheme.colorScheme.error
    val progress = state.progress

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isSuccess) "upload_success_card" else "upload_error_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = if (isSuccess) strings.uploadStageSuccess else strings.uploadStageError,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isSuccess) strings.uploadSuccessSummary else progress.errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (isSuccess) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${strings.uploadFilesCountLabel}: ${progress.totalFiles}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (progress.ignoredCount > 0) {
                            Text(
                                text = "${strings.uploadIgnoredCountLabel}: ${progress.ignoredCount}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (!progress.strippedRootFolder.isNullOrBlank()) {
                            Text(
                                text = "${strings.uploadRootStrippedNote} ${progress.strippedRootFolder}/",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.success
                            )
                        }
                        if (!progress.commitSha.isNullOrBlank()) {
                            Text(
                                text = "${strings.uploadCommitShaLabel} ${progress.commitSha.take(10)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("upload_result_primary_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isSuccess) strings.uploadReturnToRepo else strings.retry)
            }
            OutlinedButton(
                onClick = onSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("upload_result_secondary_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isSuccess) strings.uploadAnother else strings.uploadReturnToRepo)
            }
        }
    }
}
