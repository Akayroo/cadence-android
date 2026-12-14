package com.cadence.app.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.usecase.BackupImportExportUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Singleton
class AutoBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val backupUseCase: BackupImportExportUseCase,
) {

    suspend fun writeSafetyBackupInternal(jsonContent: String): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val stamp = FILE_TIMESTAMP_FORMAT.format(Instant.now().atZone(ZoneId.systemDefault()))
        val file = File(dir, "safety_backup_$stamp.json")
        file.writeText(jsonContent, Charsets.UTF_8)

        // Keep at most 5 safety backups to bound internal storage usage.
        dir.listFiles { f -> f.isFile && f.name.startsWith("safety_backup_") }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(5)
            ?.forEach { it.delete() }

        file
    }

    suspend fun writeBackupToSafFolder(
        treeUriString: String,
        fileName: String,
        content: String,
        mimeType: String = "application/json",
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val treeUri = Uri.parse(treeUriString)
            val parentDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocumentId)
            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                mimeType,
                fileName,
            ) ?: error("Impossible de créer le fichier dans le dossier SAF.")

            context.contentResolver.openOutputStream(createdUri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            } ?: error("Impossible d'ouvrir le flux d'écriture SAF.")

            preferencesRepository.setLastBackupAtMillis(System.currentTimeMillis())
            fileName
        }
    }

    suspend fun triggerQuickBackupToConfiguredFolder(): Result<String> {
        val prefs = preferencesRepository.userPreferences.first()
        val folderUri = prefs.autoBackupFolderUri
            ?: return Result.failure(IllegalStateException("Aucun dossier de sauvegarde configuré."))
        val json = backupUseCase.exportFullBackupJson().getOrElse { return Result.failure(it) }
        val stamp = FILE_TIMESTAMP_FORMAT.format(Instant.now().atZone(ZoneId.systemDefault()))
        return writeBackupToSafFolder(
            treeUriString = folderUri,
            fileName = "cadence_backup_$stamp.json",
            content = json,
        )
    }

    suspend fun triggerAutoBackupIfEnabled() {
        val prefs = preferencesRepository.userPreferences.first()
        if (!prefs.autoBackupAfterWorkout || prefs.autoBackupFolderUri == null) return
        val json = backupUseCase.exportFullBackupJson().getOrNull() ?: return
        val stamp = FILE_TIMESTAMP_FORMAT.format(Instant.now().atZone(ZoneId.systemDefault()))
        writeBackupToSafFolder(
            treeUriString = prefs.autoBackupFolderUri,
            fileName = "cadence_auto_backup_$stamp.json",
            content = json,
        )
    }

    private companion object {
        val FILE_TIMESTAMP_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
    }
}
