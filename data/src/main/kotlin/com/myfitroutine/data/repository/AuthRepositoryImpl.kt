package com.myfitroutine.data.repository

import com.myfitroutine.core.common.AppConstants
import com.myfitroutine.core.common.AppResult
import com.myfitroutine.core.common.ValidationUtils
import com.myfitroutine.core.database.dao.AlarmDao
import com.myfitroutine.core.database.dao.ExerciseDao
import com.myfitroutine.core.database.dao.ProgressDao
import com.myfitroutine.core.database.dao.UserProfileDao
import com.myfitroutine.core.database.dao.WorkoutDao
import com.myfitroutine.core.database.entity.UserProfileEntity
import com.myfitroutine.core.database.seed.DefaultSeedData
import com.myfitroutine.core.network.CloudProfileDto
import com.myfitroutine.core.network.CloudWorkoutSessionDto
import com.myfitroutine.core.network.SupabaseClient
import com.myfitroutine.data.alarm.AlarmScheduler
import com.myfitroutine.data.local.SessionManager
import com.myfitroutine.data.mapper.toDomain
import com.myfitroutine.data.mapper.toEntity
import com.myfitroutine.domain.model.UserProfile
import com.myfitroutine.domain.repository.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryImpl @Inject constructor(
    private val sessionManager: SessionManager,
    private val userProfileDao: UserProfileDao,
    private val exerciseDao: ExerciseDao,
    private val workoutDao: WorkoutDao,
    private val progressDao: ProgressDao,
    private val alarmDao: AlarmDao,
    private val alarmScheduler: AlarmScheduler,
    private val supabaseClient: SupabaseClient
) : AuthRepository {

    override val activeUserId: Flow<String> = sessionManager.activeUserId

    override val isSignedIn: Flow<Boolean> = sessionManager.isSignedIn

    override val isCloudConfigured: Boolean
        get() = supabaseClient.isConfigured

    override suspend fun currentUserId(): String = sessionManager.activeUserId.value

    override fun observeProfile(): Flow<UserProfile?> =
        sessionManager.activeUserId.flatMapLatest { uid ->
            userProfileDao.observeProfile(uid).map { it?.toDomain() }
        }

    override suspend fun ensureInitialized() {
        if (exerciseDao.countBuiltIn() == 0) {
            exerciseDao.insertAll(DefaultSeedData.builtInExercises())
        }
        val uid = sessionManager.activeUserId.value
        if (sessionManager.isSignedIn.value) {
            ensureUserSeeded(
                userId = uid,
                email = if (uid == AppConstants.GUEST_USER_ID) "guest@local.myfit" else "",
                displayName = if (uid == AppConstants.GUEST_USER_ID) "Athlete" else "Athlete",
                isGuest = uid == AppConstants.GUEST_USER_ID
            )
        }
    }

    private suspend fun ensureUserSeeded(
        userId: String,
        email: String,
        displayName: String,
        isGuest: Boolean
    ) {
        if (userProfileDao.getProfile(userId) == null) {
            userProfileDao.upsert(
                UserProfileEntity(
                    userId = userId,
                    email = email,
                    displayName = displayName,
                    isGuest = isGuest,
                    photoUri = null,
                    age = null,
                    heightCm = null,
                    weightKg = null,
                    fitnessGoal = "Muscle Building",
                    experienceLevel = "Intermediate",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        if (workoutDao.countWorkoutDays(userId) == 0) {
            workoutDao.insertWorkoutDays(DefaultSeedData.defaultWorkoutDays(userId))
            workoutDao.insertRoutineExercises(DefaultSeedData.defaultRoutineExercises(userId))
        }
        if (alarmDao.countAlarms(userId) == 0) {
            alarmDao.insertAll(DefaultSeedData.defaultAlarms(userId))
        }
    }

    override suspend fun signUp(email: String, password: String, displayName: String): AppResult<UserProfile> {
        ValidationUtils.validateAuthInput(email, password)?.let { return AppResult.Error(it) }
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }

        val userId: String
        if (supabaseClient.isConfigured) {
            when (val res = supabaseClient.signUp(cleanEmail, password, cleanName)) {
                is AppResult.Error -> return res
                is AppResult.Success -> {
                    userId = res.data.user?.id ?: return AppResult.Error("Account created. Please confirm your email to sign in.")
                    sessionManager.accessToken = res.data.accessToken
                    sessionManager.refreshToken = res.data.refreshToken
                }
            }
        } else {
            if (sessionManager.hasLocalCredential(cleanEmail)) {
                return AppResult.Error("An account with this email already exists. Switch to Sign In.")
            }
            sessionManager.saveLocalCredential(cleanEmail, password)
            userId = "local_${UUID.nameUUIDFromBytes(cleanEmail.toByteArray())}"
        }

        if (exerciseDao.countBuiltIn() == 0) {
            exerciseDao.insertAll(DefaultSeedData.builtInExercises())
        }
        ensureUserSeeded(userId, cleanEmail, cleanName, isGuest = false)
        sessionManager.setActiveSignedInUser(userId)
        val profile = userProfileDao.getProfile(userId)?.toDomain()
            ?: return AppResult.Error("Failed to initialize profile.")
        return AppResult.Success(profile)
    }

    override suspend fun signIn(email: String, password: String): AppResult<UserProfile> {
        ValidationUtils.validateAuthInput(email, password)?.let { return AppResult.Error(it) }
        val cleanEmail = email.trim().lowercase()

        val userId: String
        if (supabaseClient.isConfigured) {
            when (val res = supabaseClient.signIn(cleanEmail, password)) {
                is AppResult.Error -> return res
                is AppResult.Success -> {
                    userId = res.data.user?.id ?: return AppResult.Error("Sign-in succeeded but user ID was missing.")
                    sessionManager.accessToken = res.data.accessToken
                    sessionManager.refreshToken = res.data.refreshToken
                }
            }
        } else {
            if (!sessionManager.hasLocalCredential(cleanEmail)) {
                return AppResult.Error("No account found for this email. Tap Create Account to register.")
            }
            if (!sessionManager.verifyLocalCredential(cleanEmail, password)) {
                return AppResult.Error("Incorrect password. Please try again.")
            }
            userId = "local_${UUID.nameUUIDFromBytes(cleanEmail.toByteArray())}"
        }

        if (exerciseDao.countBuiltIn() == 0) {
            exerciseDao.insertAll(DefaultSeedData.builtInExercises())
        }
        ensureUserSeeded(userId, cleanEmail, cleanEmail.substringBefore("@"), isGuest = false)
        sessionManager.setActiveSignedInUser(userId)
        val profile = userProfileDao.getProfile(userId)?.toDomain()
            ?: return AppResult.Error("Failed to load profile.")
        return AppResult.Success(profile)
    }

    override suspend fun continueAsGuest(): AppResult<UserProfile> {
        if (exerciseDao.countBuiltIn() == 0) {
            exerciseDao.insertAll(DefaultSeedData.builtInExercises())
        }
        ensureUserSeeded(AppConstants.GUEST_USER_ID, "guest@local.myfit", "Athlete", isGuest = true)
        sessionManager.setActiveSignedInUser(AppConstants.GUEST_USER_ID)
        val profile = userProfileDao.getProfile(AppConstants.GUEST_USER_ID)?.toDomain()
            ?: return AppResult.Error("Guest initialization failed.")
        return AppResult.Success(profile)
    }

    override suspend fun sendPasswordReset(email: String): AppResult<Unit> {
        if (!ValidationUtils.isValidEmail(email)) return AppResult.Error("Enter a valid email address.")
        return if (supabaseClient.isConfigured) {
            supabaseClient.sendPasswordReset(email)
        } else {
            AppResult.Error("Password reset emails require Supabase cloud configuration.")
        }
    }

    override suspend fun signOut(): AppResult<Unit> {
        val token = sessionManager.accessToken
        if (supabaseClient.isConfigured && !token.isNullOrBlank()) {
            supabaseClient.signOut(token)
        }
        // Preserve user's saved workouts/history/alarms in Room; just lock back to login page.
        sessionManager.clearAuthTokensAndSignOut()
        return AppResult.Success(Unit)
    }

    override suspend fun updateProfile(profile: UserProfile): AppResult<Unit> {
        userProfileDao.upsert(profile.copy(updatedAt = System.currentTimeMillis()).toEntity())
        val token = sessionManager.accessToken
        if (supabaseClient.isConfigured && !token.isNullOrBlank() && !profile.isGuest) {
            supabaseClient.upsertProfile(
                token,
                CloudProfileDto(
                    id = profile.userId,
                    email = profile.email,
                    displayName = profile.displayName,
                    age = profile.age,
                    heightCm = profile.heightCm,
                    weightKg = profile.weightKg,
                    fitnessGoal = profile.fitnessGoal,
                    experienceLevel = profile.experienceLevel
                )
            )
        }
        return AppResult.Success(Unit)
    }

    override suspend fun deleteAccountAndData(): AppResult<Unit> {
        val uid = sessionManager.activeUserId.value
        val existingProfile = userProfileDao.getProfile(uid)
        val token = sessionManager.accessToken
        if (supabaseClient.isConfigured && !token.isNullOrBlank() && uid != AppConstants.GUEST_USER_ID) {
            supabaseClient.deleteAccountData(token, uid)
        }
        for (d in 1..7) alarmScheduler.cancelAlarm(d)
        progressDao.deleteAllLogsForUser(uid)
        progressDao.deleteAllSessionsForUser(uid)
        progressDao.deleteAllBodyWeightsForUser(uid)
        workoutDao.deleteAllRoutineExercisesForUser(uid)
        workoutDao.deleteAllDaysForUser(uid)
        exerciseDao.deleteAllForUser(uid)
        alarmDao.deleteAllForUser(uid)
        userProfileDao.deleteByUser(uid)
        existingProfile?.email?.let { sessionManager.removeLocalCredential(it) }

        sessionManager.clearAuthTokensAndSignOut()
        return AppResult.Success(Unit)
    }

    override suspend fun syncToCloud(): AppResult<String> {
        val uid = sessionManager.activeUserId.value
        val token = sessionManager.accessToken
        if (!supabaseClient.isConfigured) {
            return AppResult.Error("Cloud sync requires SUPABASE_URL and SUPABASE_ANON_KEY. All data is safely saved locally under your account.")
        }
        if (token.isNullOrBlank() || uid == AppConstants.GUEST_USER_ID) {
            return AppResult.Error("Sign in with an account to sync progress to the cloud.")
        }

        val profile = userProfileDao.getProfile(uid)
        if (profile != null) {
            supabaseClient.upsertProfile(
                token,
                CloudProfileDto(
                    id = profile.userId,
                    email = profile.email,
                    displayName = profile.displayName,
                    age = profile.age,
                    heightCm = profile.heightCm,
                    weightKg = profile.weightKg,
                    fitnessGoal = profile.fitnessGoal,
                    experienceLevel = profile.experienceLevel,
                    updatedAt = profile.updatedAt
                )
            )
        }

        val unsynced = progressDao.getUnsyncedSessions(uid)
        if (unsynced.isNotEmpty()) {
            val dtos = unsynced.map {
                CloudWorkoutSessionDto(
                    id = it.id,
                    userId = it.userId,
                    workoutTitle = it.workoutTitle,
                    dateIso = it.dateIso,
                    durationSeconds = it.durationSeconds,
                    totalSets = it.totalSets,
                    completedSets = it.completedSets,
                    totalVolumeKg = it.totalVolumeKg,
                    notes = it.notes,
                    completedAt = it.completedAt
                )
            }
            when (val res = supabaseClient.pushWorkoutSessions(token, dtos)) {
                is AppResult.Error -> return res
                is AppResult.Success -> progressDao.markSessionsSynced(uid, unsynced.map { it.id })
            }
        }
        return AppResult.Success("Synced ${unsynced.size} workout session(s) to cloud.")
    }
}
