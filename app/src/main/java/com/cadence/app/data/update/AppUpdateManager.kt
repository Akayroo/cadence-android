package com.cadence.app.data.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.cadence.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name")
    val tagName: String = "",
    val name: String = "",
    val body: String = "",
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val url: String = "",
    @SerialName("browser_download_url")
    val browserDownloadUrl: String = "",
    val size: Long = 0L,
)

data class AppUpdateInfo(
    val tagName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val assetName: String,
    val assetApiUrl: String,
    val browserDownloadUrl: String,
    val sizeBytes: Long,
    val isUpdateAvailable: Boolean,
)

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(githubToken: String = ""): Result<AppUpdateInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Cadence-Android/${BuildConfig.VERSION_NAME}")
                    if (githubToken.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer ${githubToken.trim()}")
                    }
                }
                try {
                    val code = conn.responseCode
                    if (code in 200..299) {
                        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        return@runCatching parseRelease(body, BuildConfig.VERSION_NAME).getOrThrow()
                    }
                    // Fallback to public web redirect on API rate-limit (403/429) or stale token (401/403)
                    if (code in listOf(401, 403, 429)) {
                        return@runCatching checkViaPublicWebRedirect()
                    }
                    if (code == 404) {
                        return@runCatching checkViaPublicWebRedirect()
                    }
                    error("Erreur GitHub HTTP $code.")
                } finally {
                    conn.disconnect()
                }
            }
        }

    private fun checkViaPublicWebRedirect(): AppUpdateInfo {
        val url = URL("https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 10_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "Cadence-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            val location = conn.getHeaderField("Location").orEmpty()
            val tag = location.substringAfterLast("/tag/", missingDelimiterValue = "").trim()
            if (tag.isBlank()) {
                val fallbackUrl = conn.url?.toString().orEmpty()
                val redirectedTag = fallbackUrl.substringAfterLast("/tag/", missingDelimiterValue = "").trim()
                if (redirectedTag.isNotBlank()) {
                    return buildFallbackUpdateInfo(redirectedTag)
                }
                error("Impossible de vérifier la release GitHub (HTTP $code).")
            }
            return buildFallbackUpdateInfo(tag)
        } finally {
            conn.disconnect()
        }
    }

    private fun buildFallbackUpdateInfo(tag: String): AppUpdateInfo {
        val hasUpdate = VersionComparator.isNewerVersion(tag, BuildConfig.VERSION_NAME)
        return AppUpdateInfo(
            tagName = tag,
            releaseTitle = "Cadence $tag",
            releaseNotes = "",
            assetName = "app-debug.apk",
            assetApiUrl = "",
            browserDownloadUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$tag/app-debug.apk",
            sizeBytes = 0L,
            isUpdateAvailable = hasUpdate,
        )
    }

    internal fun parseRelease(rawJson: String, currentVersionName: String): Result<AppUpdateInfo> =
        runCatching {
            val dto = json.decodeFromString<GitHubReleaseDto>(rawJson)
            require(dto.tagName.isNotBlank()) { "Tag de release manquant." }
            val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: error("Aucun fichier APK trouvé dans la release ${dto.tagName}.")
            val hasUpdate = VersionComparator.isNewerVersion(dto.tagName, currentVersionName)
            AppUpdateInfo(
                tagName = dto.tagName,
                releaseTitle = dto.name.ifBlank { dto.tagName },
                releaseNotes = dto.body,
                assetName = apkAsset.name,
                assetApiUrl = apkAsset.url,
                browserDownloadUrl = apkAsset.browserDownloadUrl,
                sizeBytes = apkAsset.size,
                isUpdateAvailable = hasUpdate,
            )
        }

    suspend fun downloadAndLaunchInstall(
        update: AppUpdateInfo,
        githubToken: String = "",
        onProgressPercent: (Int) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "cadence-update.apk")

            val useApiAsset = githubToken.isNotBlank() && update.assetApiUrl.isNotBlank()
            val downloadedOk = tryDownloadApk(
                targetUrl = if (useApiAsset) update.assetApiUrl else update.browserDownloadUrl,
                apkFile = apkFile,
                githubToken = if (useApiAsset) githubToken else "",
                expectedSize = update.sizeBytes,
                onProgressPercent = onProgressPercent,
            )
            if (!downloadedOk && useApiAsset && update.browserDownloadUrl.isNotBlank()) {
                val fallbackOk = tryDownloadApk(
                    targetUrl = update.browserDownloadUrl,
                    apkFile = apkFile,
                    githubToken = "",
                    expectedSize = update.sizeBytes,
                    onProgressPercent = onProgressPercent,
                )
                if (!fallbackOk) {
                    error("Échec du téléchargement de la mise à jour.")
                }
            } else if (!downloadedOk) {
                error("Échec du téléchargement de la mise à jour.")
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(installIntent)
            }
            apkFile
        }
    }

    private fun tryDownloadApk(
        targetUrl: String,
        apkFile: File,
        githubToken: String,
        expectedSize: Long,
        onProgressPercent: (Int) -> Unit,
    ): Boolean {
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Cadence-Android/${BuildConfig.VERSION_NAME}")
            if (githubToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${githubToken.trim()}")
                setRequestProperty("Accept", "application/octet-stream")
            }
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) return false
            val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: expectedSize
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)
            conn.inputStream.use { input ->
                apkFile.outputStream().use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            onProgressPercent(pct)
                        }
                    }
                }
            }
            true
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val REPO_OWNER = "Akayroo"
        const val REPO_NAME = "cadence-android"
    }
}
