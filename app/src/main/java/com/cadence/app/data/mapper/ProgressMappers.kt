package com.cadence.app.data.mapper

import com.cadence.app.data.local.entity.BodyMetricEntity
import com.cadence.app.data.local.entity.PersonalRecordEntity
import com.cadence.app.domain.model.BodyMetric
import com.cadence.app.domain.model.PersonalRecord

fun PersonalRecordEntity.toDomain(): PersonalRecord = PersonalRecord(
    id = id,
    exerciseId = exerciseId,
    recordType = recordType,
    value = value,
    date = date,
    setLogId = setLogId,
    workoutSessionId = workoutSessionId,
)

fun PersonalRecord.toEntity(): PersonalRecordEntity = PersonalRecordEntity(
    id = id,
    exerciseId = exerciseId,
    recordType = recordType,
    value = value,
    date = date,
    setLogId = setLogId,
    workoutSessionId = workoutSessionId,
)

fun BodyMetricEntity.toDomain(): BodyMetric = BodyMetric(
    id = id,
    date = date,
    weightKg = weightKg,
    waistCm = waistCm,
    armCm = armCm,
    chestCm = chestCm,
    thighCm = thighCm,
    calfCm = calfCm,
    notes = notes,
    updatedAt = updatedAt,
)

fun BodyMetric.toEntity(): BodyMetricEntity = BodyMetricEntity(
    id = id,
    date = date,
    weightKg = weightKg,
    waistCm = waistCm,
    armCm = armCm,
    chestCm = chestCm,
    thighCm = thighCm,
    calfCm = calfCm,
    notes = notes,
    updatedAt = updatedAt,
)
