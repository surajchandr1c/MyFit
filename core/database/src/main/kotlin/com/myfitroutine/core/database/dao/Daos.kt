package com.myfitroutine.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.myfitroutine.core.database.entity.AlarmConfigEntity
import com.myfitroutine.core.database.entity.BodyWeightEntity
import com.myfitroutine.core.database.entity.ExerciseEntity
import com.myfitroutine.core.database.entity.ExerciseLogEntity
import com.myfitroutine.core.database.entity.RoutineExerciseEntity
import com.myfitroutine.core.database.entity.UserProfileEntity
import com.myfitroutine.core.database.entity.WorkoutDayEntity
import com.myfitroutine.core.database.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfile(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles WHERE userId = :userId")
    suspend fun deleteByUser(userId: String)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE ownerUserId IS NULL OR ownerUserId = :userId ORDER BY muscleGroup ASC, name ASC")
    fun observeAllForUser(userId: String): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM exercises WHERE ownerUserId IS NULL")
    suspend fun countBuiltIn(): Int

    @Query("SELECT * FROM exercises WHERE ownerUserId IS NULL")
    suspend fun getAllBuiltIn(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises")
    suspend fun getAllExercises(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE muscleGroup = 'Chest'")
    suspend fun getAllChestExercises(): List<ExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(exercise: ExerciseEntity)

    @Query("DELETE FROM exercises WHERE id = :id AND ownerUserId IS NULL")
    suspend fun deleteBuiltInById(id: String)

    @Query("DELETE FROM exercises WHERE id = :id AND ownerUserId = :userId AND isCustom = 1")
    suspend fun deleteCustom(userId: String, id: String)

    @Query("DELETE FROM exercises WHERE ownerUserId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_days WHERE userId = :userId ORDER BY dayOfWeek ASC")
    fun observeWorkoutDays(userId: String): Flow<List<WorkoutDayEntity>>

    @Query("SELECT * FROM workout_days WHERE userId = :userId AND dayOfWeek = :dayOfWeek LIMIT 1")
    fun observeWorkoutDay(userId: String, dayOfWeek: Int): Flow<WorkoutDayEntity?>

    @Query("SELECT * FROM workout_days WHERE userId = :userId AND dayOfWeek = :dayOfWeek LIMIT 1")
    suspend fun getWorkoutDay(userId: String, dayOfWeek: Int): WorkoutDayEntity?

    @Query("SELECT COUNT(*) FROM workout_days WHERE userId = :userId")
    suspend fun countWorkoutDays(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutDays(days: List<WorkoutDayEntity>)

    @Update
    suspend fun updateWorkoutDay(day: WorkoutDayEntity)

    @Query("SELECT * FROM routine_exercises WHERE userId = :userId AND workoutDayId = :workoutDayId ORDER BY orderIndex ASC")
    fun observeExercisesForDay(userId: String, workoutDayId: String): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM routine_exercises WHERE userId = :userId ORDER BY workoutDayId ASC, orderIndex ASC")
    fun observeAllRoutineExercises(userId: String): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM routine_exercises WHERE userId = :userId AND workoutDayId = :workoutDayId ORDER BY orderIndex ASC")
    suspend fun getExercisesForDay(userId: String, workoutDayId: String): List<RoutineExerciseEntity>

    @Query("SELECT * FROM routine_exercises WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getRoutineExercise(userId: String, id: String): RoutineExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineExercises(items: List<RoutineExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineExercise(item: RoutineExerciseEntity)

    @Query("DELETE FROM routine_exercises WHERE userId = :userId AND id = :id")
    suspend fun deleteRoutineExercise(userId: String, id: String)

    @Query("UPDATE routine_exercises SET isCompletedToday = 0 WHERE userId = :userId AND workoutDayId = :dayId")
    suspend fun resetDayCompletions(userId: String, dayId: String)

    @Query("UPDATE routine_exercises SET isCompletedToday = :completed, lastCompletedDate = :dateIso, updatedAt = :updatedAt WHERE userId = :userId AND id = :id")
    suspend fun setExerciseCompleted(userId: String, id: String, completed: Boolean, dateIso: String?, updatedAt: Long)

    @Query("UPDATE routine_exercises SET exerciseId = :canonicalId WHERE exerciseId = :duplicateId")
    suspend fun replaceExerciseIdReferences(duplicateId: String, canonicalId: String)

    @Query("DELETE FROM workout_days WHERE userId = :userId")
    suspend fun deleteAllDaysForUser(userId: String)

    @Query("DELETE FROM routine_exercises WHERE userId = :userId")
    suspend fun deleteAllRoutineExercisesForUser(userId: String)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM workout_sessions WHERE userId = :userId ORDER BY completedAt DESC")
    fun observeSessions(userId: String): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getUnsyncedSessions(userId: String): List<WorkoutSessionEntity>

    @Query("UPDATE workout_sessions SET syncedToCloud = 1 WHERE userId = :userId AND id IN (:ids)")
    suspend fun markSessionsSynced(userId: String, ids: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<WorkoutSessionEntity>)

    @Query("SELECT * FROM exercise_logs WHERE userId = :userId ORDER BY completedAt DESC")
    fun observeExerciseLogs(userId: String): Flow<List<ExerciseLogEntity>>

    @Query("SELECT * FROM exercise_logs WHERE userId = :userId AND exerciseName = :exerciseName ORDER BY completedAt DESC")
    fun observeHistoryForExercise(userId: String, exerciseName: String): Flow<List<ExerciseLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseLogs(logs: List<ExerciseLogEntity>)

    @Query("SELECT * FROM body_weights WHERE userId = :userId ORDER BY dateIso DESC, recordedAt DESC")
    fun observeBodyWeights(userId: String): Flow<List<BodyWeightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBodyWeight(entry: BodyWeightEntity)

    @Query("DELETE FROM body_weights WHERE userId = :userId AND id = :id")
    suspend fun deleteBodyWeight(userId: String, id: String)

    @Query("DELETE FROM workout_sessions WHERE userId = :userId")
    suspend fun deleteAllSessionsForUser(userId: String)

    @Query("DELETE FROM exercise_logs WHERE userId = :userId")
    suspend fun deleteAllLogsForUser(userId: String)

    @Query("DELETE FROM body_weights WHERE userId = :userId")
    suspend fun deleteAllBodyWeightsForUser(userId: String)
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarm_configs WHERE userId = :userId ORDER BY dayOfWeek ASC")
    fun observeAlarms(userId: String): Flow<List<AlarmConfigEntity>>

    @Query("SELECT * FROM alarm_configs WHERE userId = :userId ORDER BY dayOfWeek ASC")
    suspend fun getAlarms(userId: String): List<AlarmConfigEntity>

    @Query("SELECT * FROM alarm_configs WHERE userId = :userId AND dayOfWeek = :dayOfWeek LIMIT 1")
    suspend fun getAlarmForDay(userId: String, dayOfWeek: Int): AlarmConfigEntity?

    @Query("SELECT COUNT(*) FROM alarm_configs WHERE userId = :userId")
    suspend fun countAlarms(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(alarms: List<AlarmConfigEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmConfigEntity)

    @Query("DELETE FROM alarm_configs WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}
