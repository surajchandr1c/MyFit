package com.myfitroutine.data.repository

import com.myfitroutine.core.database.dao.AlarmDao
import com.myfitroutine.core.database.dao.ExerciseDao
import com.myfitroutine.core.database.dao.ProgressDao
import com.myfitroutine.core.database.entity.BodyWeightEntity
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.data.alarm.AlarmScheduler
import com.myfitroutine.data.local.SessionManager
import com.myfitroutine.data.mapper.toDomain
import com.myfitroutine.data.mapper.toEntity
import com.myfitroutine.domain.model.AlarmConfig
import com.myfitroutine.domain.model.BodyWeightEntry
import com.myfitroutine.domain.model.Exercise
import com.myfitroutine.domain.model.ExerciseLog
import com.myfitroutine.domain.model.ProgressSummary
import com.myfitroutine.domain.model.WorkoutSession
import com.myfitroutine.domain.repository.AlarmRepository
import com.myfitroutine.domain.repository.ExerciseRepository
import com.myfitroutine.domain.repository.ProgressRepository
import com.myfitroutine.domain.usecase.ComputeProgressSummaryUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseRepositoryImpl @Inject constructor(
    private val sessionManager: SessionManager,
    private val exerciseDao: ExerciseDao
) : ExerciseRepository {

    override fun observeExercises(): Flow<List<Exercise>> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            exerciseDao.observeAllForUser(uid).map { list -> list.map { it.toDomain() } }
        }

    override suspend fun createOrUpdateCustomExercise(exercise: Exercise) {
        val uid = sessionManager.activeUserId.value
        val finalId = exercise.id.ifBlank { "${uid}_cx_${UUID.randomUUID()}" }
        exerciseDao.upsert(exercise.copy(id = finalId, isCustom = true).toEntity(ownerUserId = uid))
    }

    override suspend fun deleteCustomExercise(id: String) {
        exerciseDao.deleteCustom(sessionManager.activeUserId.value, id)
    }
}

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class ProgressRepositoryImpl @Inject constructor(
    private val sessionManager: SessionManager,
    private val progressDao: ProgressDao,
    private val computeSummary: ComputeProgressSummaryUseCase
) : ProgressRepository {

    override fun observeSessions(): Flow<List<WorkoutSession>> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            progressDao.observeSessions(uid).map { list -> list.map { it.toDomain() } }
        }

    override fun observeExerciseLogs(): Flow<List<ExerciseLog>> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            progressDao.observeExerciseLogs(uid).map { list -> list.map { it.toDomain() } }
        }

    override fun observeBodyWeights(): Flow<List<BodyWeightEntry>> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            progressDao.observeBodyWeights(uid).map { list -> list.map { it.toDomain() } }
        }

    override fun observeSummary(): Flow<ProgressSummary> =
        combine(observeSessions(), observeExerciseLogs()) { sessions, logs ->
            computeSummary(sessions, logs)
        }

    override suspend fun logBodyWeight(weightKg: Double, note: String) {
        val uid = sessionManager.activeUserId.value
        progressDao.insertBodyWeight(
            BodyWeightEntity(
                id = "${uid}_bw_${UUID.randomUUID()}",
                userId = uid,
                dateIso = TimeUtils.todayIso(),
                weightKg = weightKg,
                note = note.trim(),
                syncedToCloud = false,
                recordedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteBodyWeight(id: String) {
        progressDao.deleteBodyWeight(sessionManager.activeUserId.value, id)
    }
}

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class AlarmRepositoryImpl @Inject constructor(
    private val sessionManager: SessionManager,
    private val alarmDao: AlarmDao,
    private val alarmScheduler: AlarmScheduler
) : AlarmRepository {

    override fun observeAlarms(): Flow<List<AlarmConfig>> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            alarmDao.observeAlarms(uid).map { list -> list.map { it.toDomain() } }
        }

    override suspend fun saveAlarm(alarm: AlarmConfig) {
        val uid = sessionManager.activeUserId.value
        val updated = alarm.copy(userId = uid)
        alarmDao.upsert(updated.toEntity())
        alarmScheduler.scheduleAlarm(updated)
    }

    override suspend fun toggleAlarm(dayOfWeek: Int, enabled: Boolean) {
        val uid = sessionManager.activeUserId.value
        val current = alarmDao.getAlarmForDay(uid, dayOfWeek)?.toDomain() ?: return
        val updated = current.copy(enabled = enabled)
        alarmDao.upsert(updated.toEntity())
        alarmScheduler.scheduleAlarm(updated)
    }

    override suspend fun rescheduleAll() {
        val uid = sessionManager.activeUserId.value
        val alarms = alarmDao.getAlarms(uid).map { it.toDomain() }
        for (alarm in alarms) {
            alarmScheduler.scheduleAlarm(alarm)
        }
    }
}
