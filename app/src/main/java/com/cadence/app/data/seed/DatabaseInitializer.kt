package com.cadence.app.data.seed

import android.content.Context
import com.cadence.app.data.local.dao.AppMetadataDao
import com.cadence.app.data.local.dao.EquipmentDao
import com.cadence.app.data.local.entity.AppMetadataEntity
import com.cadence.app.data.mapper.toEntity
import com.cadence.app.data.serialization.ExerciseJsonSerializer
import com.cadence.app.domain.repository.ExerciseRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Seeds default equipment and ~60 built-in French exercises idempotently on first launch. */
@Singleton
class DatabaseInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appMetadataDao: AppMetadataDao,
    private val equipmentDao: EquipmentDao,
    private val exerciseRepository: ExerciseRepository,
) {

    private val mutex = Mutex()
    private val serializer = ExerciseJsonSerializer()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val currentSeed = appMetadataDao.getByKey(KEY_SEED_VERSION)?.value?.toIntOrNull() ?: 0
            if (currentSeed >= CURRENT_SEED_VERSION) return@withContext

            val rawJson = context.assets.open(DEFAULT_EXERCISES_ASSET)
                .bufferedReader()
                .use { it.readText() }

            val decoded = serializer.decode(rawJson).getOrThrow()

            val existingEquipmentIds = equipmentDao.getAllIds().toHashSet()
            val missingEquipment = decoded.equipment
                .filter { it.id !in existingEquipmentIds }
                .map { it.toEntity() }
            if (missingEquipment.isNotEmpty()) {
                equipmentDao.upsertAll(missingEquipment)
            }

            exerciseRepository.importExercises(
                exercises = decoded.exercises,
                overwriteExisting = false,
            )

            appMetadataDao.upsert(
                AppMetadataEntity(
                    key = KEY_SEED_VERSION,
                    value = CURRENT_SEED_VERSION.toString(),
                    updatedAt = Instant.now(),
                ),
            )
        }
    }

    private companion object {
        const val DEFAULT_EXERCISES_ASSET = "default_exercises.json"
        const val KEY_SEED_VERSION = "seed_exercises_version"
        const val CURRENT_SEED_VERSION = 1
    }
}
