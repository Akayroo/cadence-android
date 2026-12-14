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
                    if (code == 404) {
                        error("Dépôt/Release introuvable (si le dépôt est privé, renseignez un token GitHub).")
                    }
                    if (code !in 200..299) {
                        error("Erreur GitHub HTTP $code.")
                    }
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseRelease(body, BuildConfig.VERSION_NAME).getOrThrow()
                } finally {
                    conn.disconnect()
                }
            }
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
            val targetUrl = if (useApiAsset) update.assetApiUrl else update.browserDownloadUrl
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Cadence-Android/${BuildConfig.VERSION_NAME}")
                if (useApiAsset) {
                    setRequestProperty("Authorization", "Bearer ${githubToken.trim()}")
                    setRequestProperty("Accept", "application/octet-stream")
                }
            }

            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Échec du téléchargement HTTP $code.")
                }
                val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: update.sizeBytes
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
            } finally {
                conn.disconnect()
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

    companion object {
        const val REPO_OWNER = "Akayroo"
        const val REPO_NAME = "cadence-android"
    }
}
