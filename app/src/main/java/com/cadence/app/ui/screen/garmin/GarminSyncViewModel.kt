package com.cadence.app.ui.screen.garmin

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.data.garmin.FitActivityParser
import com.cadence.app.data.garmin.GpxActivityParser
import com.cadence.app.data.garmin.HealthConnectAvailability
import com.cadence.app.data.garmin.HealthConnectManager
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.model.GarminSyncSummary
import com.cadence.app.domain.model.ImportedActivity
import com.cadence.app.domain.model.WorkoutSession
import com.cadence.app.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingSessionMatch(
    val activity: ImportedActivity,
    val candidateSession: WorkoutSession,
)

data class GarminSyncUiState(
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val hasHealthConnectPermissions: Boolean = false,
    val autoSyncOnLaunch: Boolean = true,
    val isSyncing: Boolean = false,
    val pendingMatch: PendingSessionMatch? = null,
)

sealed interface GarminSyncEvent {
    data class ActivityImported(val title: String) : GarminSyncEvent
    data object DuplicateSkipped : GarminSyncEvent
    data class ImportError(val reason: String) : GarminSyncEvent
    data class HealthConnectSynced(val summary: GarminSyncSummary) : GarminSyncEvent
}

@HiltViewModel
class GarminSyncViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fitActivityParser: FitActivityParser,
    private val gpxActivityParser: GpxActivityParser,
    private val healthConnectManager: HealthConnectManager,
    private val workoutRepository: WorkoutRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GarminSyncUiState())
    val uiState: StateFlow<GarminSyncUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<GarminSyncEvent>()
    val events: SharedFlow<GarminSyncEvent> = _events.asSharedFlow()

    val requiredPermissions: Set<String>
        get() = healthConnectManager.requiredPermissions

    init {
        refreshHealthConnectStatus()
        viewModelScope.launch {
            preferencesRepository.userPreferences.collect { prefs ->
                _uiState.update { it.copy(autoSyncOnLaunch = prefs.autoSyncHealthConnectOnLaunch) }
            }
        }
    }

    fun setAutoSyncOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoSyncHealthConnectOnLaunch(enabled)
        }
    }

    fun refreshHealthConnectStatus() {
        viewModelScope.launch {
            val availability = healthConnectManager.checkAvailability()
            val hasPerms = if (availability == HealthConnectAvailability.AVAILABLE) {
                healthConnectManager.hasAllPermissions()
            } else {
                false
            }
            _uiState.update {
                it.copy(
                    healthConnectAvailability = availability,
                    hasHealthConnectPermissions = hasPerms,
                )
            }
        }
    }

    fun importFileFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val parsedResult = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = resolveFileName(uri).lowercase()
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        when {
                            fileName.endsWith(".fit") -> fitActivityParser.parse(stream).getOrThrow()
                            fileName.endsWith(".gpx") -> gpxActivityParser.parse(stream).getOrThrow()
                            else -> {
                                // Try FIT first, then GPX
                                val bytes = stream.readBytes()
                                fitActivityParser.parse(bytes.inputStream()).getOrElse {
                                    gpxActivityParser.parse(bytes.inputStream()).getOrThrow()
                                }
                            }
                        }
                    } ?: error("Impossible d’ouvrir le fichier")
                }
            }

            _uiState.update { it.copy(isSyncing = false) }
            parsedResult.fold(
                onSuccess = { activity ->
                    if (workoutRepository.isActivityAlreadyImported(activity.externalSource, activity.externalId)) {
                        _events.emit(GarminSyncEvent.DuplicateSkipped)
                        return@fold
                    }
                    val candidate = workoutRepository.findMatchingSessionCandidate(activity)
                    if (candidate != null) {
                        _uiState.update {
                            it.copy(pendingMatch = PendingSessionMatch(activity, candidate))
                        }
                    } else {
                        workoutRepository.importGarminActivity(activity, attachToSessionId = null)
                        _events.emit(GarminSyncEvent.ActivityImported(activity.title))
                    }
                },
                onFailure = { err ->
                    _events.emit(GarminSyncEvent.ImportError(err.message ?: "Format invalide"))
                },
            )
        }
    }

    fun confirmMatch(attachToCandidate: Boolean) {
        val pending = _uiState.value.pendingMatch ?: return
        _uiState.update { it.copy(pendingMatch = null) }
        viewModelScope.launch {
            val targetSessionId = if (attachToCandidate) pending.candidateSession.id else null
            workoutRepository.importGarminActivity(pending.activity, attachToSessionId = targetSessionId)
            _events.emit(GarminSyncEvent.ActivityImported(pending.activity.title))
        }
    }

    fun dismissMatch() {
        _uiState.update { it.copy(pendingMatch = null) }
    }

    fun syncHealthConnect() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val result = healthConnectManager.syncLastDays(14L)
            _uiState.update { it.copy(isSyncing = false) }
            result.fold(
                onSuccess = { summary -> _events.emit(GarminSyncEvent.HealthConnectSynced(summary)) },
                onFailure = { err ->
                    _events.emit(GarminSyncEvent.ImportError(err.message ?: "Erreur Health Connect"))
                },
            )
        }
    }

    private fun resolveFileName(uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx).orEmpty()
            }
        }
        return uri.lastPathSegment.orEmpty()
    }
}
