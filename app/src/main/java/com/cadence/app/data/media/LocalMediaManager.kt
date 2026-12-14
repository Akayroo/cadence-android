package com.cadence.app.data.media

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.cadence.app.core.model.MediaType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class StoredMedia(
    val relativePath: String,
    val mediaType: MediaType,
)

/** Copies SAF-picked media into app-private filesDir/media to preserve offline access. */
@Singleton
class LocalMediaManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val mediaDir: File
        get() = File(context.filesDir, MEDIA_FOLDER).apply { mkdirs() }

    suspend fun importFromUri(uri: Uri): Result<StoredMedia> = withContext(Dispatchers.IO) {
        runCatching {
            val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
            val mediaType = resolveMediaType(mimeType, uri)
            require(mediaType != MediaType.NONE) { "Unsupported media type: $mimeType" }

            val extension = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mimeType)
                ?.takeIf { it.isNotBlank() }
                ?: defaultExtension(mediaType)

            val fileName = "${UUID.randomUUID()}.$extension"
            val destination = File(mediaDir, fileName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                destination.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open input stream for $uri")

            StoredMedia(
                relativePath = "$MEDIA_FOLDER/$fileName",
                mediaType = mediaType,
            )
        }
    }

    fun resolveFile(relativePath: String?): File? {
        if (relativePath.isNullOrBlank()) return null
        val file = File(context.filesDir, relativePath)
        return file.takeIf { it.exists() }
    }

    fun deleteIfOwned(relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        if (!relativePath.startsWith("$MEDIA_FOLDER/")) return
        runCatching {
            File(context.filesDir, relativePath).delete()
        }
    }

    private fun resolveMediaType(mimeType: String, uri: Uri): MediaType = when {
        mimeType == "image/gif" -> MediaType.GIF
        mimeType.startsWith("image/") -> MediaType.IMAGE
        mimeType.startsWith("video/") -> MediaType.VIDEO
        uri.toString().endsWith(".gif", ignoreCase = true) -> MediaType.GIF
        else -> MediaType.NONE
    }

    private fun defaultExtension(mediaType: MediaType): String = when (mediaType) {
        MediaType.GIF -> "gif"
        MediaType.IMAGE -> "jpg"
        MediaType.VIDEO -> "mp4"
        MediaType.NONE -> "bin"
    }

    private companion object {
        const val MEDIA_FOLDER = "media"
    }
}
