package com.cadence.app.data.preferences

import com.cadence.app.core.model.ThemeMode
import com.cadence.app.core.model.WeightUnit

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val weightStepKg: Double = 2.5,
    val keepScreenOnDuringWorkout: Boolean = true,
)
