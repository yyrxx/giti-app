package com.example.data

import android.net.Uri
import android.util.Base64
import com.example.config.AppConfig
import com.example.model.AuthMethod
import com.example.model.GitHubBranch
import com.example.model.GitHubRepo
import com.example.model.GitHubUser
import com.example.model.RepoItemType
import com.example.model.RepoTreeItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

class GitHubRepository(
    val tokenStore: SecureTokenStore
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val token = tokenStore.getToken()
            val builder = chain.request().newBuilder()
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "GitiApp-Android/1.0")
            if (!token.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
            chain.proceed(builder.build())
        }
        .build()

    // عميل HTTP منفصل لخادم OAuth Proxy بدون إرسال توكن GitHub
    private val proxyHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val api: GitHubApiService = Retrofit.Builder()
        .baseUrl(AppConfig.GITHUB_API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubApiService::class.java)

    fun hasSavedSession(): Boolean = !tokenStore.getToken().isNullOrBlank()

    fun getCurrentAuthMethod(): AuthMethod = tokenStore.getAuthMethod()

    fun generateOAuthAuthorizeUri(): Uri {
        val randomBytes = ByteArray(24)
        SecureRandom().nextBytes(randomBytes)
        val state = Base64.encodeToString(randomBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        tokenStore.savePendingOAuthState(state)

        return Uri.parse(AppConfig.GITHUB_AUTHORIZE_URL).buildUpon()
            .appendQueryParameter("client_id", AppConfig.GITHUB_CLIENT_ID)
            .appendQueryParameter("redirect_uri", AppConfig.OAUTH_REDIRECT_URI)
            .appendQueryParameter("scope", AppConfig.OAUTH_SCOPES)
            .appendQueryParameter("state", state)
            .build()
    }

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://")) return false
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        return !uri.host.isNullOrBlank()
    }

    fun verifyAndConsumeOAuthState(receivedState: String?): Boolean {
        val expected = tokenStore.consumePendingOAuthState()
        return !expected.isNullOrBlank() && expected == receivedState
    }

    fun normalizeProxyTokenUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.endsWith("/token")) return trimmed
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return trimmed
        val path = uri.path.orEmpty()
        return if (path.isBlank() || path == "/") "$trimmed/token" else trimmed
    }

    suspend fun exchangeOAuthCodeViaProxy(
        proxyUrl: String,
        code: String
    ): String = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeProxyTokenUrl(proxyUrl)
        if (!isValidHttpsUrl(normalizedUrl)) {
            throw IllegalArgumentException("Proxy URL must start with https://")
        }
        val reqAdapter = moshi.adapter(OAuthProxyRequest::class.java)
        val resAdapter = moshi.adapter(OAuthProxyResponse::class.java)
        val jsonBody = reqAdapter.toJson(
            OAuthProxyRequest(
                code = code,
                redirectUri = AppConfig.OAUTH_REDIRECT_URI,
                clientId = AppConfig.GITHUB_CLIENT_ID
            )
        )
        val request = Request.Builder()
            .url(normalizedUrl)
            .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")
            .build()

        proxyHttpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty().trim()
            if (!response.isSuccessful) {
                val errParsed = runCatching { resAdapter.fromJson(raw) }.getOrNull()
                val detail = errParsed?.errorDescription ?: errParsed?.error ?: raw.take(120)
                throw IOException("OAuth Proxy HTTP ${response.code}${if (detail.isNotBlank()) ": $detail" else ""}")
            }
            val parsed = runCatching { resAdapter.fromJson(raw) }.getOrNull()
            val tokenFromJson = parsed?.accessToken?.takeIf { it.isNotBlank() }
            if (tokenFromJson != null) return@withContext tokenFromJson

            // احتياط في حال أعاد الخادم صيغة form-urlencoded
            if (raw.contains("access_token=")) {
                val fakeUri = Uri.parse("https://local/?$raw")
                val formToken = fakeUri.getQueryParameter("access_token")?.takeIf { it.isNotBlank() }
                if (formToken != null) return@withContext formToken
            }

            throw IOException(parsed?.errorDescription ?: parsed?.error ?: "Missing access_token")
        }
    }

    suspend fun fetchCurrentUser(): GitHubUser = withContext(Dispatchers.IO) {
        val dto = api.getCurrentUser()
        GitHubUser(
            id = dto.id,
            login = dto.login,
            name = dto.name,
            avatarUrl = dto.avatarUrl,
            email = dto.email,
            publicRepos = dto.publicRepos,
            totalPrivateRepos = dto.totalPrivateRepos,
            authMethod = tokenStore.getAuthMethod()
        )
    }

    suspend fun verifyAndSavePat(token: String): GitHubUser = withContext(Dispatchers.IO) {
        val previousToken = tokenStore.getToken()
        val previousMethod = tokenStore.getAuthMethod()
        tokenStore.saveSession(token.trim(), AuthMethod.PAT)
        try {
            fetchCurrentUser()
        } catch (e: Exception) {
            if (!previousToken.isNullOrBlank()) {
                tokenStore.saveSession(previousToken, previousMethod)
            } else {
                tokenStore.clearSession()
            }
            throw e
        }
    }

    suspend fun verifyAndSaveOAuthToken(token: String): GitHubUser = withContext(Dispatchers.IO) {
        tokenStore.saveSession(token.trim(), AuthMethod.OAUTH)
        try {
            fetchCurrentUser()
        } catch (e: Exception) {
            tokenStore.clearSession()
            throw e
        }
    }

    fun signOut() {
        tokenStore.clearSession()
    }

    suspend fun fetchRepositories(): List<GitHubRepo> = withContext(Dispatchers.IO) {
        val all = mutableListOf<GitHubRepo>()
        var page = 1
        while (page <= 5) {
            val batch = api.getUserRepos(page = page)
            all.addAll(
                batch.map { dto ->
                    GitHubRepo(
                        id = dto.id,
                        name = dto.name,
                        fullName = dto.fullName,
                        ownerLogin = dto.owner.login,
                        description = dto.description,
                        isPrivate = dto.isPrivate,
                        defaultBranch = dto.defaultBranch.ifBlank { "main" },
                        language = dto.language,
                        stargazersCount = dto.stargazersCount,
                        sizeKb = dto.size,
                        updatedAt = dto.updatedAt
                    )
                }
            )
            if (batch.size < 100) break
            page++
        }
        all
    }

    suspend fun createRepository(
        name: String,
        description: String?,
        isPrivate: Boolean,
        autoInit: Boolean
    ): GitHubRepo = withContext(Dispatchers.IO) {
        val dto = api.createRepo(
            CreateRepoRequest(
                name = name.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                isPrivate = isPrivate,
                autoInit = autoInit
            )
        )
        GitHubRepo(
            id = dto.id,
            name = dto.name,
            fullName = dto.fullName,
            ownerLogin = dto.owner.login,
            description = dto.description,
            isPrivate = dto.isPrivate,
            defaultBranch = dto.defaultBranch.ifBlank { "main" },
            language = dto.language,
            stargazersCount = dto.stargazersCount,
            sizeKb = dto.size,
            updatedAt = dto.updatedAt
        )
    }

    suspend fun deleteRepository(owner: String, repo: String) = withContext(Dispatchers.IO) {
        val response = api.deleteRepo(owner, repo)
        if (!response.isSuccessful) {
            throw HttpException(response)
        }
    }

    suspend fun fetchBranches(owner: String, repo: String): List<GitHubBranch> =
        withContext(Dispatchers.IO) {
            runCatching {
                api.getBranches(owner, repo).map { GitHubBranch(it.name, it.commit.sha) }
            }.getOrDefault(emptyList())
        }

    suspend fun fetchFullTree(
        owner: String,
        repo: String,
        branch: String
    ): List<RepoTreeItem> = withContext(Dispatchers.IO) {
        val ref = try {
            api.getBranchRef(owner, repo, encodePathSegments(branch))
        } catch (e: HttpException) {
            // مستودع فارغ (409 أو 404)
            if (e.code() == 409 || e.code() == 404) return@withContext emptyList()
            throw e
        }
        val commit = api.getCommit(owner, repo, ref.refObject.sha)
        val treeResponse = api.getTree(owner, repo, commit.tree.sha, recursive = 1)
        treeResponse.tree.mapNotNull { entry ->
            val sha = entry.sha ?: return@mapNotNull null
            val type = when (entry.type) {
                "tree" -> RepoItemType.DIR
                "blob" -> RepoItemType.FILE
                else -> return@mapNotNull null
            }
            RepoTreeItem(
                path = entry.path,
                name = entry.path.substringAfterLast('/'),
                type = type,
                sizeBytes = entry.size ?: 0L,
                sha = sha
            )
        }
    }

    suspend fun fetchTextFile(
        owner: String,
        repo: String,
        branch: String,
        path: String
    ): Pair<String, RepoContentDto> = withContext(Dispatchers.IO) {
        val dto = api.getFileContent(owner, repo, encodePathSegments(path), branch)
        if (dto.size > AppConfig.MAX_EDITOR_FILE_BYTES) {
            throw BinaryOrLargeFileException(isTooLarge = true)
        }
        val rawBase64 = dto.content?.replace("\n", "")?.replace("\r", "")
            ?: throw BinaryOrLargeFileException(isTooLarge = dto.size > AppConfig.MAX_EDITOR_FILE_BYTES)
        val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
        if (bytes.size > AppConfig.MAX_EDITOR_FILE_BYTES) {
            throw BinaryOrLargeFileException(isTooLarge = true)
        }
        if (looksBinary(bytes)) {
            throw BinaryOrLargeFileException(isTooLarge = false)
        }
        Pair(String(bytes, Charsets.UTF_8), dto)
    }

    suspend fun saveTextFile(
        owner: String,
        repo: String,
        branch: String,
        path: String,
        content: String,
        commitMessage: String,
        existingSha: String?
    ): String? = withContext(Dispatchers.IO) {
        val base64Content = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val res = api.putFileContent(
            owner = owner,
            repo = repo,
            path = encodePathSegments(path),
            request = PutContentRequest(
                message = commitMessage.ifBlank { "Update $path via Giti App" },
                content = base64Content,
                branch = branch,
                sha = existingSha
            )
        )
        res.commit?.sha
    }

    suspend fun deleteFile(
        owner: String,
        repo: String,
        branch: String,
        path: String,
        sha: String,
        commitMessage: String
    ) = withContext(Dispatchers.IO) {
        api.deleteFileContent(
            owner = owner,
            repo = repo,
            path = encodePathSegments(path),
            request = DeleteContentRequest(
                message = commitMessage.ifBlank { "Delete $path via Giti App" },
                sha = sha,
                branch = branch
            )
        )
    }

    /**
     * حذف مجلد بالكامل بشكل شجري ومتكرر في Commit واحد باستخدام Git Data API
     * (إرسال جميع ملفات المجلد بقيمة sha = null داخل شجرة مبنية على base_tree).
     */
    suspend fun deleteFolderRecursively(
        owner: String,
        repo: String,
        branch: String,
        folderPath: String,
        allTreeItems: List<RepoTreeItem>,
        commitMessage: String
    ): Int = withContext(Dispatchers.IO) {
        val prefix = folderPath.trimEnd('/') + "/"
        val filesToDelete = allTreeItems.filter {
            it.type == RepoItemType.FILE && it.path.startsWith(prefix)
        }
        if (filesToDelete.isEmpty()) return@withContext 0

        val ref = api.getBranchRef(owner, repo, encodePathSegments(branch))
        val headCommit = api.getCommit(owner, repo, ref.refObject.sha)

        val entries = filesToDelete.map { file ->
            CreateTreeEntryRequest(
                path = file.path,
                mode = "100644",
                type = "blob",
                sha = null
            )
        }

        val newTree = api.createTree(
            owner = owner,
            repo = repo,
            request = CreateTreeRequest(
                baseTree = headCommit.tree.sha,
                tree = entries
            )
        )
        val newCommit = api.createCommit(
            owner = owner,
            repo = repo,
            request = CreateCommitRequest(
                message = commitMessage.ifBlank { "Delete folder $folderPath via Giti App" },
                tree = newTree.sha,
                parents = listOf(headCommit.sha)
            )
        )
        api.updateBranchRef(
            owner = owner,
            repo = repo,
            branch = encodePathSegments(branch),
            request = UpdateRefRequest(sha = newCommit.sha, force = false)
        )
        filesToDelete.size
    }

    /**
     * إعادة تسمية أو نقل ملف في Commit واحد ذرّي عبر Git Data API.
     */
    suspend fun renameFile(
        owner: String,
        repo: String,
        branch: String,
        oldPath: String,
        newPath: String,
        fileSha: String,
        commitMessage: String
    ) = withContext(Dispatchers.IO) {
        val cleanOld = oldPath.trim().trimStart('/')
        val cleanNew = newPath.trim().trimStart('/')
        if (cleanNew.isBlank() || cleanNew == cleanOld) return@withContext

        val ref = api.getBranchRef(owner, repo, encodePathSegments(branch))
        val headCommit = api.getCommit(owner, repo, ref.refObject.sha)

        val newTree = api.createTree(
            owner = owner,
            repo = repo,
            request = CreateTreeRequest(
                baseTree = headCommit.tree.sha,
                tree = listOf(
                    CreateTreeEntryRequest(path = cleanNew, mode = "100644", type = "blob", sha = fileSha),
                    CreateTreeEntryRequest(path = cleanOld, mode = "100644", type = "blob", sha = null)
                )
            )
        )
        val newCommit = api.createCommit(
            owner = owner,
            repo = repo,
            request = CreateCommitRequest(
                message = commitMessage.ifBlank { "Rename $cleanOld to $cleanNew via Giti App" },
                tree = newTree.sha,
                parents = listOf(headCommit.sha)
            )
        )
        api.updateBranchRef(
            owner = owner,
            repo = repo,
            branch = encodePathSegments(branch),
            request = UpdateRefRequest(sha = newCommit.sha, force = false)
        )
    }

    private fun looksBinary(bytes: ByteArray): Boolean {
        val sampleSize = minOf(bytes.size, 8192)
        var nonPrintable = 0
        for (i in 0 until sampleSize) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return true
            if (b < 0x09 || (b in 0x0E..0x1F)) nonPrintable++
        }
        return sampleSize > 0 && (nonPrintable.toDouble() / sampleSize) > 0.15
    }

    companion object {
        fun encodePathSegments(path: String): String {
            return path.trim('/')
                .split('/')
                .filter { it.isNotEmpty() }
                .joinToString("/") { segment ->
                    URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
                }
        }
    }
}
