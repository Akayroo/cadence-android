package com.cadence.app.ui.screen.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.R
import com.cadence.app.data.backup.AutoBackupManager
import com.cadence.app.data.preferences.UserPreferences
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.data.serialization.BackupImportMode
import com.cadence.app.data.serialization.BackupPreviewSummary
import com.cadence.app.domain.usecase.BackupImportExportUseCase
import com.cadence.app.domain.usecase.BackupStats
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingBackupImport(
    val rawJson: String,
    val summary: BackupPreviewSummary,
)

data class BackupUiState(
    val preferences: UserPreferences = UserPreferences(),
    val stats: BackupStats = BackupStats(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val pendingImport: PendingBackupImport? = null,
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val backupUseCase: BackupImportExportUseCase,
    private val autoBackupManager: AutoBackupManager,
) : ViewModel() {

    private val statsState = MutableStateFlow(BackupStats())
    private val busyState = MutableStateFlow(false)
    private val messageState = MutableStateFlow<String?>(null)
    private val pendingImportState = MutableStateFlow<PendingBackupImport?>(null)

    val uiState: StateFlow<BackupUiState> = combine(
        preferencesRepository.userPreferences,
        statsState,
        busyState,
        messageState,
        pendingImportState,
    ) { prefs, stats, isBusy, message, pending ->
        BackupUiState(
            preferences = prefs,
            stats = stats,
            isBusy = isBusy,
            statusMessage = message,
            pendingImport = pending,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupUiState(),
    )

    init {
        refreshStats()
    }

    fun refreshStats() {
        viewModelScope.launch {
            statsState.value = backupUseCase.getStats()
        }
    }

    fun clearStatusMessage() {
        messageState.value = null
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            busyState.value = true
            val result = backupUseCase.exportFullBackupJson().mapCatching { content ->
                writeTextToUri(uri, content)
                preferencesRepository.setLastBackupAtMillis(System.currentTimeMillis())
                "JSON"
            }
            busyState.value = false
            messageState.value = result.fold(
                onSuccess = { label -> context.getString(R.string.backup_status_export_ok, label) },
                onFailure = { err ->
                    context.getString(R.string.backup_status_error, err.message ?: "Export")
                },
            )
        }
    }

    fun exportWorkoutSetsCsvToUri(uri: Uri) {
        viewModelScope.launch {
            busyState.value = true
            val result = backupUseCase.exportWorkoutSetsCsv().mapCatching { content ->
                writeTextToUri(uri, content)
                "workout_sets.csv"
            }
            busyState.value = false
            messageState.value = result.fold(
                onSuccess = { label -> context.getString(R.string.backup_status_export_ok, label) },
                onFailure = { err ->
                    context.getString(R.string.backup_status_error, err.message ?: "CSV")
                },
            )
        }
    }

    fun exportBodyMetricsCsvToUri(uri: Uri) {
        viewModelScope.launch {
            busyState.value = true
            val result = backupUseCase.exportBodyMetricsCsv().mapCatching { content ->
                writeTextToUri(uri, content)
                "body_metrics.csv"
            }
            busyState.value = false
            messageState.value = result.fold(
                onSuccess = { label -> context.getString(R.string.backup_status_export_ok, label) },
                onFailure = { err ->
                    context.getString(R.string.backup_status_error, err.message ?: "CSV")
                },
            )
        }
    }

    fun exportFoodsCsvToUri(uri: Uri) {
        viewModelScope.launch {
            busyState.value = true
            val result = backupUseCase.exportFoodsCsv().mapCatching { content ->
                writeTextToUri(uri, content)
                "foods.csv"
            }
            busyState.value = false
            messageState.value = result.fold(
                onSuccess = { label -> context.getString(R.string.backup_status_export_ok, label) },
                onFailure = { err ->
                    context.getString(R.string.backup_status_error, err.message ?: "CSV")
                },
            )
        }
    }

    fun exportNutritionDailyCsvToUri(uri: Uri) {
        viewModelScope.launch {
            busyState.value = true
            val result = backupUseCase.exportNutritionDailyCsv().mapCatching { content ->
                writeTextToUri(uri, content)
                "nutrition_daily.csv"
            }
            busyState.value = false
            messageState.value = result.fold(
                onSuccess = { label -> context.getString(R.string.backup_status_export_ok, label) },
                onFailure = { err ->
                    context.getString(R.string.backup_status_error, err.message ?: "CSV")
                },
            )
        }
    }

    fun onSafFolderSelected(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            preferencesRepository.setAutoBackupFolderUri(treeUri.toString())
        }
    }

    fun setAutoBackupAfterWorkout(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupAfterWorkout(enabled)
        }
    }

    fun quickBackupToFolder() {
        viewModelScope.launch {
            busyState.value = true
            val result = autoBackupManager.triggerQuickBackupToConfiguredFolder()
            busyState.value = false
            messageState.value = result.fold(
                onSuccess = { name -> context.getString(R.string.backup_status_export_ok, name) },
                onFailure = { err ->
                    context.getString(R.string.backup_status_error, err.message ?: "SAF")
                },
            )
        }
    }

    fun inspectImportUri(uri: Uri) {
        viewModelScope.launch {
            busyState.value = true
            val rawJsonResult = runCatching { readTextFromUri(uri) }
            val previewResult = rawJsonResult.mapCatching { raw ->
                val summary = backupUseCase.previewBackup(raw).getOrThrow()
                PendingBackupImport(rawJson = raw, summary = summary)
            }
            busyState.value = false
            previewResult.fold(
                onSuccess = { pending ->
                    pendingImportState.value = pending
                },
                onFailure = { err ->
                    messageState.value = context.getString(
                        R.string.backup_status_error,
                        err.message ?: "Lecture JSON",
                    )
                },
            )
        }
    }

    fun confirmImport(mode: BackupImportMode) {
        val pending = pendingImportState.value ?: return
        pendingImportState.value = null
        viewModelScope.launch {
            busyState.value = true
            val result = backupUseCase.importBackup(
                rawJson = pending.rawJson,
                mode = mode,
                safetyBackupWriter = { safetyJson ->
                    autoBackupManager.writeSafetyBackupInternal(safetyJson)
                },
            )
            statsState.value = backupUseCase.getStats()
            busyState.value = false
            messageState.value = result.fold(
                onSuccess = { report ->
                    val modeLabel = when (report.mode) {
                        BackupImportMode.MERGE_BY_UUID ->
                            context.getString(R.string.backup_import_merge_button)
                        BackupImportMode.REPLACE_ALL ->
                            context.getString(R.string.backup_import_replace_button)
                    }
                    context.getString(
                        R.string.backup_status_import_ok,
                        modeLabel,
                        report.workoutSessionsImported,
                        report.routinesImported,
                        report.exercisesImported,
                    )
                },
                onFailure = { err ->
                    context.getString(R.string.backup_status_error, err.message ?: "Import")
                },
            )
        }
    }

    fun dismissImportPreview() {
        pendingImportState.value = null
    }

    private suspend fun writeTextToUri(uri: Uri, content: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Impossible d’écrire dans le fichier sélectionné.")
    }

    private suspend fun readTextFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: error("Impossible de lire le fichier sélectionné.")
    }
}
