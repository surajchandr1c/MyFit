package com.myfitroutine.domain.repository

import com.myfitroutine.core.common.AppResult
import com.myfitroutine.domain.model.AlarmConfig
import com.myfitroutine.domain.model.AppSettings
import com.myfitroutine.domain.model.BodyWeightEntry
import com.myfitroutine.domain.model.Exercise
import com.myfitroutine.domain.model.ExerciseLog
import com.myfitroutine.domain.model.ProgressSummary
import com.myfitroutine.domain.model.RoutineExercise
import com.myfitroutine.domain.model.SoundSettings
import com.myfitroutine.domain.model.UserProfile
import com.myfitroutine.domain.model.WorkoutDay
import com.myfitroutine.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val activeUserId: Flow<String>
    val isSignedIn: Flow<Boolean>
    val isCloudConfigured: Boolean
    suspend fun currentUserId(): String
    fun observeProfile(): Flow<UserProfile?>
    suspend fun ensureInitialized()
    suspend fun signUp(email: String, password: String, displayName: String, age: Int? = null): AppResult<UserProfile>
    suspend fun signIn(email: String, password: String): AppResult<UserProfile>
    suspend fun continueAsGuest(): AppResult<UserProfile>
    suspend fun sendPasswordReset(email: String): AppResult<Unit>
    suspend fun signOut(): AppResult<Unit>
    suspend fun updateProfile(profile: UserProfile): AppResult<Unit>
    suspend fun deleteAccountAndData(): AppResult<Unit>
    suspend fun syncToCloud(): AppResult<String>
}

interface WorkoutRepository {
    fun observeWorkoutDays(): Flow<List<WorkoutDay>>
    fun observeWorkoutDay(dayOfWeek: Int): Flow<WorkoutDay?>
    fun observeExercisesForDay(workoutDayId: String): Flow<List<RoutineExercise>>
    fun observeAllRoutineExercises(): Flow<List<RoutineExercise>>
    suspend fun updateWorkoutDay(day: WorkoutDay)
    suspend fun upsertRoutineExercise(item: RoutineExercise)
    suspend fun deleteRoutineExercise(id: String)
    suspend fun toggleExerciseCompletion(id: String, completed: Boolean)
    suspend fun addExerciseFromLibrary(dayOfWeek: Int, exercise: Exercise, sets: Int = 3, reps: String = "10", weightKg: Double = 0.0, restSeconds: Int = 75)
    suspend fun resetDayCompletions(workoutDayId: String)
    suspend fun resetDayToDefault(dayOfWeek: Int)
    suspend fun resetRoutineToDefault()
    suspend fun completeWorkoutSession(workoutDay: WorkoutDay, durationSeconds: Int, notes: String = ""): WorkoutSession
}

interface ExerciseRepository {
    fun observeExercises(): Flow<List<Exercise>>
    suspend fun createOrUpdateCustomExercise(exercise: Exercise)
    suspend fun deleteCustomExercise(id: String)
}

interface ProgressRepository {
    fun observeSessions(): Flow<List<WorkoutSession>>
    fun observeExerciseLogs(): Flow<List<ExerciseLog>>
    fun observeBodyWeights(): Flow<List<BodyWeightEntry>>
    fun observeSummary(): Flow<ProgressSummary>
    suspend fun logBodyWeight(weightKg: Double, note: String = "")
    suspend fun deleteBodyWeight(id: String)
}

interface AlarmRepository {
    fun observeAlarms(): Flow<List<AlarmConfig>>
    suspend fun saveAlarm(alarm: AlarmConfig)
    suspend fun toggleAlarm(dayOfWeek: Int, enabled: Boolean)
    suspend fun rescheduleAll()
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun updateDarkMode(enabled: Boolean)
    suspend fun updateDefaultRestSeconds(seconds: Int)
    suspend fun updateKeepScreenAwake(enabled: Boolean)
    suspend fun updateCloudSyncEnabled(enabled: Boolean)
    suspend fun updateSoundSettings(soundSettings: SoundSettings)
}

interface UpdateRepository {
    val state: Flow<com.myfitroutine.domain.model.AppUpdateState>
    suspend fun checkForUpdates(notifyIfNew: Boolean = true): AppResult<com.myfitroutine.domain.model.AppRelease?>
    suspend fun markUpdatesSeen()
}
