package com.cadence.app.ui.navigation

import kotlinx.serialization.Serializable

sealed interface CadenceDestination {
    @Serializable
    data object HomeRoute : CadenceDestination

    @Serializable
    data object TrainingRoute : CadenceDestination

    @Serializable
    data object ProgressRoute : CadenceDestination

    @Serializable
    data object SettingsRoute : CadenceDestination
}
