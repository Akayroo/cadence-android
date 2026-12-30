package com.cadence.app.data.preferences

import com.cadence.app.ai.AiMode
import com.cadence.app.core.model.ThemeMode
import com.cadence.app.core.model.WeightUnit

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val showNutritionModule: Boolean = true,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val weightStepKg: Double = 2.5,
    val keepScreenOnDuringWorkout: Boolean = true,
    val defaultRestSeconds: Int = 90,
    val defaultSetsPerExercise: Int = 3,
    val barbellWeightKg: Double = 20.0,
    val availablePlatesKg: List<Double> = DEFAULT_AVAILABLE_PLATES_KG,
    val restTimerSoundEnabled: Boolean = true,
    val restTimerVibrationEnabled: Boolean = true,
    val autoBackupFolderUri: String? = null,
    val autoBackupAfterWorkout: Boolean = false,
    val lastBackupAtMillis: Long? = null,
    val workoutReminderEnabled: Boolean = false,
    val workoutReminderHour: Int = 18,
    val workoutReminderMinute: Int = 0,
    val autoSyncHealthConnectOnLaunch: Boolean = true,
    val aiMode: AiMode = AiMode.DISABLED,
    val aiCloudApiKey: String = "",
    val aiCloudModel: String = "gemini-2.0-flash",
    val aiLocalServerUrl: String = "http://192.168.1.10:11434",
    val aiLocalModel: String = "llama3.2",
    val githubUpdateToken: String = "",
) {
    companion object {
        val ALL_PLATE_OPTIONS_KG: List<Double> = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
        val DEFAULT_AVAILABLE_PLATES_KG: List<Double> = listOf(20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    }
}
