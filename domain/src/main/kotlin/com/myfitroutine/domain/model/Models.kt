package com.myfitroutine.domain.model

import kotlinx.serialization.Serializable

data class UserProfile(
    val userId: String,
    val email: String,
    val displayName: String,
    val isGuest: Boolean,
    val photoUri: String? = null,
    val age: Int? = null,
    val gender: String? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val fitnessGoal: String = "Muscle Building",
    val experienceLevel: String = "Intermediate",
    val updatedAt: Long = 0L
)

data class Exercise(
    val id: String,
    val name: String,
    val muscleGroup: String,
    val difficulty: String,
    val equipment: String,
    val instructions: String,
    val commonMistakes: String,
    val recommendedSetsReps: String,
    val imageKey: String,
    val isCustom: Boolean
) {
    companion object {
        val ALL_CATEGORIES = listOf(
            "Chest",
            "Back",
            "Shoulders",
            "Biceps",
            "Triceps",
            "Legs",
            "Glutes",
            "Calves",
            "Abs and Core",
            "Cardio"
        )
    }
}

data class WorkoutDay(
    val id: String,
    val userId: String,
    val dayOfWeek: Int,
    val title: String,
    val subtitle: String,
    val targetMuscles: List<String>,
    val isRestDay: Boolean
)

data class RoutineExercise(
    val id: String,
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
    val lastCompletedDate: String?
)

data class WorkoutSession(
    val id: String,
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

data class ExerciseLog(
    val id: String,
    val sessionId: String,
    val exerciseName: String,
    val muscleGroup: String,
    val dateIso: String,
    val setNumber: Int,
    val repsCompleted: Int,
    val weightKg: Double,
    val completedAt: Long
)

data class PersonalRecord(
    val exerciseName: String,
    val maxWeightKg: Double,
    val bestReps: Int,
    val dateIso: String
)

data class BodyWeightEntry(
    val id: String,
    val dateIso: String,
    val weightKg: Double,
    val note: String,
    val recordedAt: Long
)

data class ProgressSummary(
    val totalSessions: Int,
    val weeklySessions: Int,
    val weeklyGoal: Int,
    val monthlySessions: Int,
    val totalSets: Int,
    val totalVolumeKg: Double,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val weeklyBars: List<Pair<String, Int>>, // day short label -> sets completed
    val monthlyBars: List<Pair<String, Int>>, // week label -> sessions completed
    val completedDates: Set<String>,
    val personalRecords: List<PersonalRecord>
)

data class AlarmConfig(
    val id: String,
    val userId: String,
    val dayOfWeek: Int,
    val workoutTitle: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val isRestReminder: Boolean,
    val soundKey: String,
    val customSoundUri: String?,
    val vibrate: Boolean,
    val snoozeMinutes: Int
)

enum class SoundCue(val key: String, val label: String) {
    WORKOUT_START("workout_start", "Workout Start"),
    COUNTDOWN("countdown_beep", "Countdown Beep"),
    REST_FINISHED("rest_finished", "Rest Finished"),
    EXERCISE_COMPLETE("exercise_complete", "Exercise Completed"),
    WORKOUT_COMPLETE("workout_complete", "Workout Completed"),
    ALARM_CLASSIC("alarm_classic", "Alarm Classic"),
    ALARM_PULSE("alarm_pulse", "Alarm Pulse"),
    ALARM_BELL("alarm_bell", "Alarm Gym Bell"),
    BOXING_START("boxing_bell", "Boxing Start Bell"),
    BOXING_WARNING("boxing_warning", "Boxing 10s Warning"),
    BOXING_END("boxing_round_end", "Boxing End Bell"),
    BACKGROUND_BEAT("bg_beat", "Background Workout Beat")
}

@Serializable
data class SoundSettings(
    val masterVolume: Float = 0.85f,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val backgroundMusicEnabled: Boolean = false,
    val disabledCues: Set<String> = emptySet(),
    val customCueUris: Map<String, String> = emptyMap()
)

data class AppSettings(
    val darkMode: Boolean = true,
    val defaultRestSeconds: Int = 75,
    val keepScreenAwake: Boolean = true,
    val cloudSyncEnabled: Boolean = false,
    val soundSettings: SoundSettings = SoundSettings()
)

@Serializable
data class BoxingConfig(
    val presetName: String = "Standard",
    val rounds: Int = 3,
    val roundSeconds: Int = 180,
    val restSeconds: Int = 60,
    val prepSeconds: Int = 10,
    val warningSeconds: Int = 10,
    val autoStartNext: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true
) {
    companion object {
        val BEGINNER = BoxingConfig("Beginner", rounds = 3, roundSeconds = 120, restSeconds = 60, prepSeconds = 10, warningSeconds = 10)
        val STANDARD = BoxingConfig("Standard", rounds = 3, roundSeconds = 180, restSeconds = 60, prepSeconds = 10, warningSeconds = 10)
        val ADVANCED = BoxingConfig("Advanced", rounds = 5, roundSeconds = 180, restSeconds = 60, prepSeconds = 10, warningSeconds = 10)
    }
}

enum class BoxingPhase { IDLE, PREP, ROUND, REST, COMPLETED }

data class BoxingTimerState(
    val phase: BoxingPhase = BoxingPhase.IDLE,
    val config: BoxingConfig = BoxingConfig.STANDARD,
    val currentRound: Int = 1,
    val remainingMillis: Long = 10_000L,
    val phaseDurationMillis: Long = 10_000L,
    val isRunning: Boolean = false,
    val warningTriggered: Boolean = false
)

enum class WorkoutTimerPhase { IDLE, EXERCISE, REST, COMPLETED }

data class WorkoutTimerState(
    val phase: WorkoutTimerPhase = WorkoutTimerPhase.IDLE,
    val exerciseName: String = "Ready",
    val currentSet: Int = 1,
    val totalSets: Int = 3,
    val exerciseDurationSeconds: Int = 45,
    val restDurationSeconds: Int = 75,
    val remainingMillis: Long = 45_000L,
    val phaseDurationMillis: Long = 45_000L,
    val isRunning: Boolean = false,
    val keepScreenAwake: Boolean = true
)

@Serializable
data class AppRelease(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val sha256Checksum: String,
    val fileSizeBytes: Long,
    val releaseNotes: String,
    val isLatest: Boolean,
    val publishedAt: String? = null
)

@Serializable
data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val category: String = "announcement",
    val targetType: String = "all",
    val createdAt: String? = null
)

data class AppVersionInfo(
    val versionName: String,
    val versionCode: Int
)

data class AppUpdateState(
    val currentVersionName: String = "1.0.0",
    val currentVersionCode: Int = 1,
    val latestRelease: AppRelease? = null,
    val releaseHistory: List<AppRelease> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val seenNotificationIds: Set<String> = emptySet(),
    val isChecking: Boolean = false,
    val lastError: String? = null,
    val lastSeenVersionCode: Int = 1
) {
    val hasUpdateAvailable: Boolean
        get() = latestRelease != null && latestRelease.versionCode > currentVersionCode

    val hasUnreadAdminMessage: Boolean
        get() = notifications.any { it.id !in seenNotificationIds }

    val hasUnreadNotification: Boolean
        get() = (latestRelease != null &&
            latestRelease.versionCode > currentVersionCode &&
            latestRelease.versionCode > lastSeenVersionCode) || hasUnreadAdminMessage
}
