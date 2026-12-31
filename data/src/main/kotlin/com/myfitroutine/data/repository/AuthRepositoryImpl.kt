package com.myfitroutine.data.repository

import androidx.room.withTransaction
import com.myfitroutine.core.common.AppConstants
import com.myfitroutine.core.common.AppResult
import com.myfitroutine.core.common.LibraryCategoryIndex
import com.myfitroutine.core.common.ValidationUtils
import com.myfitroutine.core.database.MyFitDatabase
import com.myfitroutine.core.database.dao.AlarmDao
import com.myfitroutine.core.database.dao.ExerciseDao
import com.myfitroutine.core.database.dao.ProgressDao
import com.myfitroutine.core.database.dao.UserProfileDao
import com.myfitroutine.core.database.dao.WorkoutDao
import com.myfitroutine.core.database.entity.UserProfileEntity
import com.myfitroutine.core.database.seed.BackSyncPlanner
import com.myfitroutine.core.database.seed.ChestSyncPlanner
import com.myfitroutine.core.database.seed.DefaultSeedData
import com.myfitroutine.core.database.seed.ShoulderSyncPlanner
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
    private val database: MyFitDatabase,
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
        syncBuiltInExercisesIdempotent()
        val uid = sessionManager.activeUserId.value
        if (sessionManager.isSignedIn.value) {
            ensureUserSeeded(
                userId = uid,
                email = if (uid == AppConstants.GUEST_USER_ID) "guest@local.myfit" else "",
                displayName = "Athlete",
                isGuest = uid == AppConstants.GUEST_USER_ID
            )
        }
    }

    /**
     * Transactional, idempotent built-in exercise sync with strict Chest duplicate prevention.
     * - Consolidates any duplicate non-custom Chest rows after migrating routine_exercises references.
     * - Inserts only missing canonical exercises (preserves existing rows & custom exercises).
     * - Leaves all other muscle groups completely unchanged when already seeded.
     */
    private suspend fun syncBuiltInExercisesIdempotent() {
        database.withTransaction {
            val allBuiltIn = DefaultSeedData.builtInExercises()
            if (exerciseDao.countBuiltIn() == 0) {
                exerciseDao.insertAll(allBuiltIn)
                return@withTransaction
            }

            // Ensure only genuinely missing other-group built-ins are added (never overwrite or duplicate)
            val allExistingBefore = exerciseDao.getAllExercises()
            val existingIds = allExistingBefore.map { it.id }.toSet()
            val existingOtherKeys = allExistingBefore
                .filter { !it.isCustom }
                .map { "${it.muscleGroup.lowercase()}_${LibraryCategoryIndex.normalizeSimple(it.name)}" }
                .toSet()
            val missingOther = allBuiltIn.filter {
                it.muscleGroup != "Chest" &&
                    it.muscleGroup != "Back" &&
                    it.muscleGroup != "Shoulders" &&
                    it.id !in existingIds &&
                    "${it.muscleGroup.lowercase()}_${LibraryCategoryIndex.normalizeSimple(it.name)}" !in existingOtherKeys
            }
            if (missingOther.isNotEmpty()) {
                exerciseDao.insertAll(missingOther)
            }

            // Strict Chest duplicate consolidation + missing-only insertion
            val canonicalChest = allBuiltIn.filter { it.muscleGroup == "Chest" }
            val existingChest = exerciseDao.getAllChestExercises()
            val chestPlan = ChestSyncPlanner.computeChestSyncPlan(existingChest, canonicalChest)

            chestPlan.duplicateMappings.forEach { (dupId, canonicalId) ->
                workoutDao.replaceExerciseIdReferences(duplicateId = dupId, canonicalId = canonicalId)
            }
            chestPlan.idsToDelete.forEach { dupId ->
                exerciseDao.deleteBuiltInById(dupId)
            }
            if (chestPlan.toInsert.isNotEmpty()) {
                exerciseDao.insertAll(chestPlan.toInsert)
            }

            // Strict cross-category Back duplicate consolidation + missing-only insertion
            // (reuses ex_rdl from Legs and ex_rear_delt_fly from Shoulders without duplicating)
            val canonicalBack = allBuiltIn.filter { it.muscleGroup == "Back" }
            val allExisting = exerciseDao.getAllExercises()
            val backPlan = BackSyncPlanner.computeBackSyncPlan(allExisting, canonicalBack)

            backPlan.duplicateMappings.forEach { (dupId, canonicalId) ->
                workoutDao.replaceExerciseIdReferences(duplicateId = dupId, canonicalId = canonicalId)
            }
            backPlan.idsToDelete.forEach { dupId ->
                exerciseDao.deleteBuiltInById(dupId)
            }
            if (backPlan.toInsert.isNotEmpty()) {
                exerciseDao.insertAll(backPlan.toInsert)
            }

            // Strict cross-category Shoulder duplicate consolidation + missing-only insertion
            // (reuses 6 canonical records from Back without duplicating DB rows)
            val canonicalShoulders = allBuiltIn.filter { it.muscleGroup == "Shoulders" }
            val allAfterBack = exerciseDao.getAllExercises()
            val shoulderPlan = ShoulderSyncPlanner.computeShoulderSyncPlan(allAfterBack, canonicalShoulders)

            shoulderPlan.duplicateMappings.forEach { (dupId, canonicalId) ->
                workoutDao.replaceExerciseIdReferences(duplicateId = dupId, canonicalId = canonicalId)
            }
            shoulderPlan.idsToDelete.forEach { dupId ->
                exerciseDao.deleteBuiltInById(dupId)
            }
            if (shoulderPlan.toInsert.isNotEmpty()) {
                exerciseDao.insertAll(shoulderPlan.toInsert)
            }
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

    private fun isRateLimitOrConfirmationIssue(error: AppResult.Error): Boolean {
        val msg = error.message.lowercase()
        return error.statusCode == 429 ||
            "rate limit" in msg ||
            "over_email_send_rate_limit" in msg ||
            "email not confirmed" in msg ||
            "unable to resolve host" in msg ||
            "failed to connect" in msg ||
            "timeout" in msg
    }

    private fun localUserIdFor(email: String): String =
        "local_${UUID.nameUUIDFromBytes(email.trim().lowercase().toByteArray())}"

    override suspend fun signUp(email: String, password: String, displayName: String, age: Int?): AppResult<UserProfile> {
        ValidationUtils.validateAuthInput(email, password)?.let { return AppResult.Error(it) }
        if (age != null && age !in 10..120) {
            return AppResult.Error("Enter a valid age between 10 and 120.")
        }
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }

        var userId: String? = null
        var cloudUsed = false

        if (supabaseClient.isConfigured) {
            when (val res = supabaseClient.signUp(cleanEmail, password, cleanName)) {
                is AppResult.Success -> {
                    val remoteId = res.data.user?.id
                    val remoteToken = res.data.accessToken
                    if (!remoteId.isNullOrBlank() && !remoteToken.isNullOrBlank()) {
                        // Immediate cloud session (Confirm email disabled or auto-confirmed)
                        userId = remoteId
                        sessionManager.accessToken = remoteToken
                        sessionManager.refreshToken = res.data.refreshToken
                        cloudUsed = true
                    } else if (!remoteId.isNullOrBlank()) {
                        // Cloud account created awaiting confirmation email — let user start immediately locally!
                        userId = remoteId
                    }
                }
                is AppResult.Error -> {
                    if (!isRateLimitOrConfirmationIssue(res)) {
                        // If email already exists in cloud, try helpful message
                        if (res.message.contains("already registered", ignoreCase = true) ||
                            res.message.contains("already exists", ignoreCase = true)
                        ) {
                            return AppResult.Error("An account with this email already exists. Switch to Sign In.")
                        }
                        return res
                    }
                    // On 429 email rate limit or network outage, gracefully fall through to local bcrypt account
                }
            }
        }

        if (userId == null) {
            if (sessionManager.hasLocalCredential(cleanEmail)) {
                return AppResult.Error("An account with this email already exists. Switch to Sign In.")
            }
            userId = localUserIdFor(cleanEmail)
        }

        // Always store a local bcrypt cost-12 hash so offline/rate-limited login never locks the user out.
        if (!sessionManager.hasLocalCredential(cleanEmail)) {
            sessionManager.saveLocalCredential(cleanEmail, password)
        }

        syncBuiltInExercisesIdempotent()
        ensureUserSeeded(userId, cleanEmail, cleanName, isGuest = !cloudUsed && !supabaseClient.isConfigured)
        val seeded = userProfileDao.getProfile(userId)
            ?: return AppResult.Error("Failed to initialize profile.")
        val profile = if (age != null) {
            val updated = seeded.toDomain().copy(age = age, updatedAt = System.currentTimeMillis())
            userProfileDao.upsert(updated.toEntity())
            val token = sessionManager.accessToken
            if (cloudUsed && supabaseClient.isConfigured && !token.isNullOrBlank()) {
                supabaseClient.upsertProfile(
                    token,
                    CloudProfileDto(
                        id = updated.userId,
                        email = updated.email,
                        displayName = updated.displayName,
                        age = updated.age,
                        heightCm = updated.heightCm,
                        weightKg = updated.weightKg,
                        fitnessGoal = updated.fitnessGoal,
                        experienceLevel = updated.experienceLevel,
                        updatedAt = updated.updatedAt
                    )
                )
            }
            updated
        } else {
            seeded.toDomain()
        }
        sessionManager.setActiveSignedInUser(userId)
        return AppResult.Success(profile)
    }

    override suspend fun signIn(email: String, password: String): AppResult<UserProfile> {
        ValidationUtils.validateAuthInput(email, password)?.let { return AppResult.Error(it) }
        val cleanEmail = email.trim().lowercase()

        var userId: String? = null
        var cloudError: AppResult.Error? = null

        if (supabaseClient.isConfigured) {
            when (val res = supabaseClient.signIn(cleanEmail, password)) {
                is AppResult.Success -> {
                    val remoteId = res.data.user?.id
                    if (!remoteId.isNullOrBlank()) {
                        userId = remoteId
                        sessionManager.accessToken = res.data.accessToken
                        sessionManager.refreshToken = res.data.refreshToken
                        // Refresh local bcrypt hash cache for seamless offline login later
                        sessionManager.saveLocalCredential(cleanEmail, password)
                    } else {
                        cloudError = AppResult.Error("Sign-in succeeded but user ID was missing.")
                    }
                }
                is AppResult.Error -> {
                    cloudError = res
                }
            }
        }

        if (userId == null) {
            if (sessionManager.hasLocalCredential(cleanEmail)) {
                if (!sessionManager.verifyLocalCredential(cleanEmail, password)) {
                    return AppResult.Error("Incorrect password. Please try again.")
                }
                userId = localUserIdFor(cleanEmail)
            } else {
                val err = cloudError
                if (err != null) {
                    val msg = if (isRateLimitOrConfirmationIssue(err)) {
                        "Cloud email rate limit hit. Please tap Create Account to start right away offline."
                    } else {
                        err.message
                    }
                    return AppResult.Error(msg, statusCode = err.statusCode)
                }
                return AppResult.Error("No account found for this email. Tap Create Account to register.")
            }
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
            return AppResult.Error("Sign in with a verified cloud account to sync progress online.")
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
