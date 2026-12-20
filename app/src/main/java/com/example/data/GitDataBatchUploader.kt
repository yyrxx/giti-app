package com.example.data

import android.util.Base64
import com.example.config.AppConfig
import com.example.model.PreparedUploadPlan
import com.example.model.UploadLocalFile
import com.example.model.UploadProgressState
import com.example.model.UploadStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.util.concurrent.atomic.AtomicInteger

/**
 * محرك الرفع السريع عبر Git Data API:
 * يرفع جميع الملفات كـ Blobs بالتوازي (Concurrency Pool محدود بـ 6 اتصالات)،
 * ثم يبني شجرة Git موحدة ويعتمد Commit واحد ذرّي.
 */
class GitDataBatchUploader(
    private val repository: GitHubRepository,
    private val fileProcessor: SafeZipAndFileProcessor
) {

    suspend fun uploadPlan(
        owner: String,
        repo: String,
        branch: String,
        commitMessage: String,
        plan: PreparedUploadPlan,
        onProgress: (UploadProgressState) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val api = repository.api
        val total = plan.files.size
        val safeBranch = GitHubRepository.encodePathSegments(branch)

        try {
            onProgress(
                UploadProgressState(
                    stage = UploadStage.PREPARING_BRANCH,
                    isLocked = true,
                    uploadedFiles = 0,
                    totalFiles = total,
                    progressFraction = 0.05f,
                    ignoredCount = plan.ignoredCount,
                    strippedRootFolder = plan.strippedRootFolder
                )
            )

            // التأكد من وجود فرع و Commit أساسي (معالجة المستودع الفارغ تلقائياً)
            val existingHead = try {
                val ref = api.getBranchRef(owner, repo, safeBranch)
                val commit = api.getCommit(owner, repo, ref.refObject.sha)
                HeadInfo(commitSha = commit.sha, treeSha = commit.tree.sha, filesAlreadySeeded = null)
            } catch (e: HttpException) {
                if (e.code() == 409 || e.code() == 404) {
                    val firstFile = plan.files.first()
                    val firstBytes = fileProcessor.readBytesForUpload(firstFile)
                    val firstBase64 = Base64.encodeToString(firstBytes, Base64.NO_WRAP)
                    api.putFileContent(
                        owner = owner,
                        repo = repo,
                        path = GitHubRepository.encodePathSegments(firstFile.normalizedPath),
                        request = PutContentRequest(
                            message = commitMessage.ifBlank { "Initial commit via Giti App" },
                            content = firstBase64,
                            branch = branch,
                            sha = null
                        )
                    )
                    val seededRef = api.getBranchRef(owner, repo, safeBranch)
                    val seededCommit = api.getCommit(owner, repo, seededRef.refObject.sha)
                    HeadInfo(
                        commitSha = seededCommit.sha,
                        treeSha = seededCommit.tree.sha,
                        filesAlreadySeeded = firstFile.normalizedPath
                    )
                } else {
                    throw e
                }
            }

            val filesToUpload: List<UploadLocalFile> = if (existingHead.filesAlreadySeeded != null) {
                plan.files.filter { it.normalizedPath != existingHead.filesAlreadySeeded }
            } else {
                plan.files
            }

            if (filesToUpload.isEmpty()) {
                val elapsed = System.currentTimeMillis() - startTime
                onProgress(
                    UploadProgressState(
                        stage = UploadStage.SUCCESS,
                        isLocked = false,
                        uploadedFiles = total,
                        totalFiles = total,
                        progressFraction = 1f,
                        ignoredCount = plan.ignoredCount,
                        strippedRootFolder = plan.strippedRootFolder,
                        commitSha = existingHead.commitSha,
                        elapsedMs = elapsed
                    )
                )
                return@withContext existingHead.commitSha
            }

            val completedCounter = AtomicInteger(if (existingHead.filesAlreadySeeded != null) 1 else 0)
            val semaphore = Semaphore(AppConfig.UPLOAD_CONCURRENCY_LIMIT)

            val treeEntries = coroutineScope {
                filesToUpload.map { item ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val bytes = fileProcessor.readBytesForUpload(item)
                            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            val blob = api.createBlob(
                                owner = owner,
                                repo = repo,
                                request = CreateBlobRequest(content = b64, encoding = "base64")
                            )
                            val done = completedCounter.incrementAndGet()
                            val fraction = 0.08f + (done.toFloat() / total.coerceAtLeast(1)) * 0.72f
                            onProgress(
                                UploadProgressState(
                                    stage = UploadStage.UPLOADING_BLOBS,
                                    isLocked = true,
                                    uploadedFiles = done,
                                    totalFiles = total,
                                    currentFileName = item.normalizedPath,
                                    progressFraction = fraction.coerceIn(0f, 0.80f),
                                    ignoredCount = plan.ignoredCount,
                                    strippedRootFolder = plan.strippedRootFolder
                                )
                            )
                            CreateTreeEntryRequest(
                                path = item.normalizedPath,
                                mode = "100644",
                                type = "blob",
                                sha = blob.sha
                            )
                        }
                    }
                }.awaitAll()
            }

            onProgress(
                UploadProgressState(
                    stage = UploadStage.CREATING_TREE,
                    isLocked = true,
                    uploadedFiles = total,
                    totalFiles = total,
                    progressFraction = 0.85f,
                    ignoredCount = plan.ignoredCount,
                    strippedRootFolder = plan.strippedRootFolder
                )
            )

            // بناء الشجرة بدفعات آمنة في حال كان المشروع ضخماً جداً
            var currentBaseTreeSha = existingHead.treeSha
            val chunks = treeEntries.chunked(400)
            for (chunk in chunks) {
                val createdTree = api.createTree(
                    owner = owner,
                    repo = repo,
                    request = CreateTreeRequest(
                        baseTree = currentBaseTreeSha,
                        tree = chunk
                    )
                )
                currentBaseTreeSha = createdTree.sha
            }

            onProgress(
                UploadProgressState(
                    stage = UploadStage.CREATING_COMMIT,
                    isLocked = true,
                    uploadedFiles = total,
                    totalFiles = total,
                    progressFraction = 0.92f,
                    ignoredCount = plan.ignoredCount,
                    strippedRootFolder = plan.strippedRootFolder
                )
            )

            val newCommit = api.createCommit(
                owner = owner,
                repo = repo,
                request = CreateCommitRequest(
                    message = commitMessage.ifBlank { "Upload project files via Giti App" },
                    tree = currentBaseTreeSha,
                    parents = listOf(existingHead.commitSha)
                )
            )

            onProgress(
                UploadProgressState(
                    stage = UploadStage.UPDATING_REF,
                    isLocked = true,
                    uploadedFiles = total,
                    totalFiles = total,
                    progressFraction = 0.97f,
                    ignoredCount = plan.ignoredCount,
                    strippedRootFolder = plan.strippedRootFolder
                )
            )

            api.updateBranchRef(
                owner = owner,
                repo = repo,
                branch = safeBranch,
                request = UpdateRefRequest(sha = newCommit.sha, force = false)
            )

            onProgress(
                UploadProgressState(
                    stage = UploadStage.CLEANING_UP,
                    isLocked = true,
                    uploadedFiles = total,
                    totalFiles = total,
                    progressFraction = 0.99f,
                    ignoredCount = plan.ignoredCount,
                    strippedRootFolder = plan.strippedRootFolder
                )
            )

            fileProcessor.cleanupTempDir(plan.tempDirToClean)

            val elapsed = System.currentTimeMillis() - startTime
            onProgress(
                UploadProgressState(
                    stage = UploadStage.SUCCESS,
                    isLocked = false,
                    uploadedFiles = total,
                    totalFiles = total,
                    progressFraction = 1f,
                    ignoredCount = plan.ignoredCount,
                    strippedRootFolder = plan.strippedRootFolder,
                    commitSha = newCommit.sha,
                    elapsedMs = elapsed
                )
            )
            newCommit.sha
        } finally {
            fileProcessor.cleanupTempDir(plan.tempDirToClean)
        }
    }

    private data class HeadInfo(
        val commitSha: String,
        val treeSha: String,
        val filesAlreadySeeded: String?
    )
}
