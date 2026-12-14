package com.cadence.app.domain.model

import com.cadence.app.core.model.SessionType
import java.time.Instant
import java.time.LocalDate

data class ImportedActivity(
    val externalSource: String,
    val externalId: String,
    val title: String,
    val sessionType: SessionType,
    val date: LocalDate,
    val startedAt: Instant,
    val endedAt: Instant,
    val durationSeconds: Int,
    val distanceMeters: Double? = null,
    val elevationGainMeters: Double? = null,
    val avgHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
)

data class GarminSyncSummary(
    val importedActivities: Int = 0,
    val skippedDuplicates: Int = 0,
    val updatedCheckIns: Int = 0,
    val importedWeights: Int = 0,
)
