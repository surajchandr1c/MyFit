package com.myfitroutine.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_profiles",
    indices = [Index(value = ["email"])]
)
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val email: String,
    val displayName: String,
    val isGuest: Boolean,
    val photoUri: String?,
    val age: Int?,
    val gender: String? = null,
    val heightCm: Double?,
    val weightKg: Double?,
    val fitnessGoal: String,
    val experienceLevel: String,
    val updatedAt: Long
)

@Entity(
    tableName = "exercises",
    indices = [Index(value = ["ownerUserId"]), Index(value = ["muscleGroup"])]
)
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String?, // null = built-in shared library exercise
    val name: String,
    val muscleGroup: String,
    val difficulty: String,
    val equipment: String,
    val instructions: String,
    val commonMistakes: String,
    val recommendedSetsReps: String,
    val imageKey: String,
    val isCustom: Boolean,
    val updatedAt: Long
)

@Entity(
    tableName = "workout_days",
    indices = [Index(value = ["userId", "dayOfWeek"], unique = true)]
)
data class WorkoutDayEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dayOfWeek: Int, // 1=Mon .. 7=Sun
    val title: String,
    val subtitle: String,
    val targetMusclesCsv: String,
    val isRestDay: Boolean,
    val updatedAt: Long
)

@Entity(
    tableName = "routine_exercises",
    indices = [Index(value = ["userId", "workoutDayId"])]
)
data class RoutineExerciseEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val workoutDayId: String,
    val exerciseId: String,
    val exerciseName: String,
    val muscleGroup: String,
    val sets: Int,
    val reps: String,
    val weightKg: Double,
    val restSeconds: Int,
    val instructions: String,
    val imageKey: String,
    val orderIndex: Int,
    val isCompletedToday: Boolean,
    val lastCompletedDate: String?,
    val updatedAt: Long
)

@Entity(
    tableName = "workout_sessions",
    indices = [Index(value = ["userId", "dateIso"])]
)
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val workoutDayId: String,
    val workoutTitle: String,
    val dateIso: String,
    val durationSeconds: Int,
    val totalSets: Int,
    val completedSets: Int,
    val totalVolumeKg: Double,
    val notes: String,
    val isCompleted: Boolean,
    val syncedToCloud: Boolean,
    val completedAt: Long
)

@Entity(
    tableName = "exercise_logs",
    indices = [Index(value = ["userId", "sessionId"]), Index(value = ["userId", "exerciseName"])]
)
data class ExerciseLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val sessionId: String,
    val exerciseName: String,
    val muscleGroup: String,
    val dateIso: String,
    val setNumber: Int,
    val repsCompleted: Int,
    val weightKg: Double,
    val completedAt: Long
)

@Entity(
    tableName = "body_weights",
    indices = [Index(value = ["userId", "dateIso"])]
)
data class BodyWeightEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dateIso: String,
    val weightKg: Double,
    val note: String,
    val syncedToCloud: Boolean,
    val recordedAt: Long
)

@Entity(
    tableName = "alarm_configs",
    indices = [Index(value = ["userId", "dayOfWeek"], unique = true)]
)
data class AlarmConfigEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val dayOfWeek: Int, // 1=Mon .. 7=Sun
    val workoutTitle: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val isRestReminder: Boolean,
    val soundKey: String,
    val customSoundUri: String?,
    val vibrate: Boolean,
    val snoozeMinutes: Int,
    val updatedAt: Long
)
