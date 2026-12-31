package com.myfitroutine.data.mapper

import com.myfitroutine.core.database.entity.AlarmConfigEntity
import com.myfitroutine.core.database.entity.BodyWeightEntity
import com.myfitroutine.core.database.entity.ExerciseEntity
import com.myfitroutine.core.database.entity.ExerciseLogEntity
import com.myfitroutine.core.database.entity.RoutineExerciseEntity
import com.myfitroutine.core.database.entity.UserProfileEntity
import com.myfitroutine.core.database.entity.WorkoutDayEntity
import com.myfitroutine.core.database.entity.WorkoutSessionEntity
import com.myfitroutine.domain.model.AlarmConfig
import com.myfitroutine.domain.model.BodyWeightEntry
import com.myfitroutine.domain.model.Exercise
import com.myfitroutine.domain.model.ExerciseLog
import com.myfitroutine.domain.model.RoutineExercise
import com.myfitroutine.domain.model.UserProfile
import com.myfitroutine.domain.model.WorkoutDay
import com.myfitroutine.domain.model.WorkoutSession

fun UserProfileEntity.toDomain() = UserProfile(
    userId = userId,
    email = email,
    displayName = displayName,
    isGuest = isGuest,
    photoUri = photoUri,
    age = age,
    gender = gender,
    heightCm = heightCm,
    weightKg = weightKg,
    fitnessGoal = fitnessGoal,
    experienceLevel = experienceLevel,
    updatedAt = updatedAt
)

fun UserProfile.toEntity() = UserProfileEntity(
    userId = userId,
    email = email,
    displayName = displayName,
    isGuest = isGuest,
    photoUri = photoUri,
    age = age,
    gender = gender,
    heightCm = heightCm,
    weightKg = weightKg,
    fitnessGoal = fitnessGoal,
    experienceLevel = experienceLevel,
    updatedAt = if (updatedAt == 0L) System.currentTimeMillis() else updatedAt
)

fun ExerciseEntity.toDomain() = Exercise(
    id = id,
    name = name,
    muscleGroup = muscleGroup,
    difficulty = difficulty,
    equipment = equipment,
    instructions = instructions,
    commonMistakes = commonMistakes,
    recommendedSetsReps = recommendedSetsReps,
    imageKey = imageKey,
    isCustom = isCustom
)

fun Exercise.toEntity(ownerUserId: String) = ExerciseEntity(
    id = id,
    ownerUserId = ownerUserId,
    name = name,
    muscleGroup = muscleGroup,
    difficulty = difficulty,
    equipment = equipment,
    instructions = instructions,
    commonMistakes = commonMistakes,
    recommendedSetsReps = recommendedSetsReps,
    imageKey = imageKey,
    isCustom = true,
    updatedAt = System.currentTimeMillis()
)

fun WorkoutDayEntity.toDomain() = WorkoutDay(
    id = id,
    userId = userId,
    dayOfWeek = dayOfWeek,
    title = title,
    subtitle = subtitle,
    targetMuscles = targetMusclesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    isRestDay = isRestDay
)

fun WorkoutDay.toEntity() = WorkoutDayEntity(
    id = id,
    userId = userId,
    dayOfWeek = dayOfWeek,
    title = title,
    subtitle = subtitle,
    targetMusclesCsv = targetMuscles.joinToString(","),
    isRestDay = isRestDay,
    updatedAt = System.currentTimeMillis()
)

fun RoutineExerciseEntity.toDomain() = RoutineExercise(
    id = id,
    userId = userId,
    workoutDayId = workoutDayId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    muscleGroup = muscleGroup,
    sets = sets,
    reps = reps,
    weightKg = weightKg,
    restSeconds = restSeconds,
    instructions = instructions,
    imageKey = imageKey,
    orderIndex = orderIndex,
    isCompletedToday = isCompletedToday,
    lastCompletedDate = lastCompletedDate
)

fun RoutineExercise.toEntity() = RoutineExerciseEntity(
    id = id,
    userId = userId,
    workoutDayId = workoutDayId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    muscleGroup = muscleGroup,
    sets = sets,
    reps = reps,
    weightKg = weightKg,
    restSeconds = restSeconds,
    instructions = instructions,
    imageKey = imageKey,
    orderIndex = orderIndex,
    isCompletedToday = isCompletedToday,
    lastCompletedDate = lastCompletedDate,
    updatedAt = System.currentTimeMillis()
)

fun WorkoutSessionEntity.toDomain() = WorkoutSession(
    id = id,
    userId = userId,
    workoutDayId = workoutDayId,
    workoutTitle = workoutTitle,
    dateIso = dateIso,
    durationSeconds = durationSeconds,
    totalSets = totalSets,
    completedSets = completedSets,
    totalVolumeKg = totalVolumeKg,
    notes = notes,
    isCompleted = isCompleted,
    syncedToCloud = syncedToCloud,
    completedAt = completedAt
)

fun ExerciseLogEntity.toDomain() = ExerciseLog(
    id = id,
    sessionId = sessionId,
    exerciseName = exerciseName,
    muscleGroup = muscleGroup,
    dateIso = dateIso,
    setNumber = setNumber,
    repsCompleted = repsCompleted,
    weightKg = weightKg,
    completedAt = completedAt
)

fun BodyWeightEntity.toDomain() = BodyWeightEntry(
    id = id,
    dateIso = dateIso,
    weightKg = weightKg,
    note = note,
    recordedAt = recordedAt
)

fun AlarmConfigEntity.toDomain() = AlarmConfig(
    id = id,
    userId = userId,
    dayOfWeek = dayOfWeek,
    workoutTitle = workoutTitle,
    hour = hour,
    minute = minute,
    enabled = enabled,
    isRestReminder = isRestReminder,
    soundKey = soundKey,
    customSoundUri = customSoundUri,
    vibrate = vibrate,
    snoozeMinutes = snoozeMinutes
)

fun AlarmConfig.toEntity() = AlarmConfigEntity(
    id = id,
    userId = userId,
    dayOfWeek = dayOfWeek,
    workoutTitle = workoutTitle,
    hour = hour,
    minute = minute,
    enabled = enabled,
    isRestReminder = isRestReminder,
    soundKey = soundKey,
    customSoundUri = customSoundUri,
    vibrate = vibrate,
    snoozeMinutes = snoozeMinutes,
    updatedAt = System.currentTimeMillis()
)
