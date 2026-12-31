package com.myfitroutine.data.repository

import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.core.common.ValidationUtils
import com.myfitroutine.core.database.dao.ProgressDao
import com.myfitroutine.core.database.dao.WorkoutDao
import com.myfitroutine.core.database.entity.ExerciseLogEntity
import com.myfitroutine.core.database.entity.RoutineExerciseEntity
import com.myfitroutine.core.database.entity.WorkoutSessionEntity
import com.myfitroutine.core.database.seed.DefaultSeedData
import com.myfitroutine.data.local.SessionManager
import com.myfitroutine.data.mapper.toDomain
import com.myfitroutine.data.mapper.toEntity
import com.myfitroutine.domain.model.Exercise
import com.myfitroutine.domain.model.RoutineExercise
import com.myfitroutine.domain.model.WorkoutDay
import com.myfitroutine.domain.model.WorkoutSession
import com.myfitroutine.domain.repository.WorkoutRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutRepositoryImpl @Inject constructor(
    private val sessionManager: SessionManager,
    private val workoutDao: WorkoutDao,
    private val progressDao: ProgressDao
) : WorkoutRepository {

    override fun observeWorkoutDays(): Flow<List<WorkoutDay>> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            workoutDao.observeWorkoutDays(uid).map { list -> list.map { it.toDomain() } }
        }

    override fun observeWorkoutDay(dayOfWeek: Int): Flow<WorkoutDay?> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            workoutDao.observeWorkoutDay(uid, dayOfWeek).map { it?.toDomain() }
        }

    override fun observeExercisesForDay(workoutDayId: String): Flow<List<RoutineExercise>> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            workoutDao.observeExercisesForDay(uid, workoutDayId).map { list -> list.map { it.toDomain() } }
        }

    override fun observeAllRoutineExercises(): Flow<List<RoutineExercise>> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            workoutDao.observeAllRoutineExercises(uid).map { list -> list.map { it.toDomain() } }
        }

    override suspend fun updateWorkoutDay(day: WorkoutDay) {
        workoutDao.updateWorkoutDay(day.toEntity())
    }

    override suspend fun upsertRoutineExercise(item: RoutineExercise) {
        val uid = sessionManager.activeUserId.value
        workoutDao.upsertRoutineExercise(item.copy(userId = uid).toEntity())
    }

    override suspend fun deleteRoutineExercise(id: String) {
        workoutDao.deleteRoutineExercise(sessionManager.activeUserId.value, id)
    }

    override suspend fun toggleExerciseCompletion(id: String, completed: Boolean) {
        val uid = sessionManager.activeUserId.value
        workoutDao.setExerciseCompleted(
            userId = uid,
            id = id,
            completed = completed,
            dateIso = if (completed) TimeUtils.todayIso() else null,
            updatedAt = System.currentTimeMillis()
        )
    }

    override suspend fun addExerciseFromLibrary(
        dayOfWeek: Int,
        exercise: Exercise,
        sets: Int,
        reps: String,
        weightKg: Double,
        restSeconds: Int
    ) {
        val uid = sessionManager.activeUserId.value
        val day = workoutDao.getWorkoutDay(uid, dayOfWeek) ?: return
        val existing = workoutDao.getExercisesForDay(uid, day.id)
        val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
        workoutDao.upsertRoutineExercise(
            RoutineExerciseEntity(
                id = "${uid}_re_${UUID.randomUUID()}",
                userId = uid,
                workoutDayId = day.id,
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                muscleGroup = exercise.muscleGroup,
                sets = sets,
                reps = reps,
                weightKg = weightKg,
                restSeconds = restSeconds,
                instructions = exercise.instructions,
                imageKey = exercise.imageKey,
                orderIndex = nextOrder,
                isCompletedToday = false,
                lastCompletedDate = null,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun resetDayCompletions(workoutDayId: String) {
        workoutDao.resetDayCompletions(sessionManager.activeUserId.value, workoutDayId)
    }

    override suspend fun resetDayToDefault(dayOfWeek: Int) {
        val uid = sessionManager.activeUserId.value
        val defaultDay = DefaultSeedData.defaultWorkoutDays(uid).firstOrNull { it.dayOfWeek == dayOfWeek } ?: return
        val defaultExercises = DefaultSeedData.defaultRoutineExercises(uid).filter { it.workoutDayId == defaultDay.id }
        val existingDay = workoutDao.getWorkoutDay(uid, dayOfWeek)
        if (existingDay != null) {
            workoutDao.getExercisesForDay(uid, existingDay.id).forEach {
                workoutDao.deleteRoutineExercise(uid, it.id)
            }
        }
        workoutDao.insertWorkoutDays(listOf(defaultDay))
        if (defaultExercises.isNotEmpty()) {
            workoutDao.insertRoutineExercises(defaultExercises)
        }
    }

    override suspend fun resetRoutineToDefault() {
        val uid = sessionManager.activeUserId.value
        workoutDao.deleteAllRoutineExercisesForUser(uid)
        workoutDao.deleteAllDaysForUser(uid)
        workoutDao.insertWorkoutDays(DefaultSeedData.defaultWorkoutDays(uid))
        workoutDao.insertRoutineExercises(DefaultSeedData.defaultRoutineExercises(uid))
    }

    override suspend fun completeWorkoutSession(
        workoutDay: WorkoutDay,
        durationSeconds: Int,
        notes: String
    ): WorkoutSession {
        val uid = sessionManager.activeUserId.value
        val exercises = workoutDao.getExercisesForDay(uid, workoutDay.id)
        val completedList = exercises.filter { it.isCompletedToday }.ifEmpty { exercises }
        val todayIso = TimeUtils.todayIso()
        val now = System.currentTimeMillis()
        val sessionId = "${uid}_sess_${UUID.randomUUID()}"

        var totalVolume = 0.0
        var completedSets = 0
        val totalSets = exercises.sumOf { it.sets }
        val logs = mutableListOf<ExerciseLogEntity>()

        for (item in completedList) {
            val parsedReps = ValidationUtils.parseRepsDisplay(item.reps)
            val effectiveWeight = if (item.weightKg > 0.0) item.weightKg else 0.0
            for (s in 1..item.sets) {
                completedSets++
                totalVolume += effectiveWeight * parsedReps
                logs.add(
                    ExerciseLogEntity(
                        id = "${sessionId}_${item.id}_$s",
                        userId = uid,
                        sessionId = sessionId,
                        exerciseName = item.exerciseName,
                        muscleGroup = item.muscleGroup,
                        dateIso = todayIso,
                        setNumber = s,
                        repsCompleted = parsedReps,
                        weightKg = effectiveWeight,
                        completedAt = now
                    )
                )
            }
        }

        val sessionEntity = WorkoutSessionEntity(
            id = sessionId,
            userId = uid,
            workoutDayId = workoutDay.id,
            workoutTitle = workoutDay.title,
            dateIso = todayIso,
            durationSeconds = durationSeconds.coerceAtLeast(60),
            totalSets = totalSets.coerceAtLeast(completedSets),
            completedSets = completedSets,
            totalVolumeKg = totalVolume,
            notes = notes,
            isCompleted = true,
            syncedToCloud = false,
            completedAt = now
        )
        progressDao.insertSession(sessionEntity)
        if (logs.isNotEmpty()) {
            progressDao.insertExerciseLogs(logs)
        }
        return sessionEntity.toDomain()
    }
}
