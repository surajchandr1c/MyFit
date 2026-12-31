package com.myfitroutine.core.network

import com.myfitroutine.core.common.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseClient @Inject constructor(
    private val httpClient: OkHttpClient,
    private val json: Json
) {
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && anonKey.isNotBlank()

    private fun requireConfigured(): AppResult.Error? {
        if (!isConfigured) {
            return AppResult.Error("Cloud sync is not configured yet. Continuing in offline mode.")
        }
        return null
    }

    suspend fun signUp(email: String, password: String, displayName: String): AppResult<AuthResponse> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            val payload = buildJsonObject {
                put("email", email.trim())
                put("password", password)
                put("data", buildJsonObject { put("display_name", displayName.trim()) })
            }.toString()
            executeAuthRequest("$baseUrl/auth/v1/signup", payload)
        }

    suspend fun signIn(email: String, password: String): AppResult<AuthResponse> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            val payload = buildJsonObject {
                put("email", email.trim())
                put("password", password)
            }.toString()
            executeAuthRequest("$baseUrl/auth/v1/token?grant_type=password", payload)
        }

    suspend fun sendPasswordReset(email: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            val payload = buildJsonObject { put("email", email.trim()) }.toString()
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/recover")
                    .addHeader("apikey", anonKey)
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (res.isSuccessful) AppResult.Success(Unit)
                    else AppResult.Error("Password reset failed (${res.code}).")
                }
            }.getOrElse { AppResult.Error(it.message ?: "Network error", it) }
        }

    suspend fun signOut(accessToken: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/logout")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use {
                    AppResult.Success(Unit)
                }
            }.getOrElse { AppResult.Error(it.message ?: "Logout network error", it) }
        }

    suspend fun upsertProfile(accessToken: String, dto: CloudProfileDto): AppResult<Unit> =
        postUpsert(accessToken, "profiles", json.encodeToString(dto))

    suspend fun pushWorkoutSessions(accessToken: String, sessions: List<CloudWorkoutSessionDto>): AppResult<Unit> {
        if (sessions.isEmpty()) return AppResult.Success(Unit)
        return postUpsert(accessToken, "workout_sessions", json.encodeToString(sessions))
    }

    suspend fun pushBodyWeight(accessToken: String, dto: CloudBodyWeightDto): AppResult<Unit> =
        postUpsert(accessToken, "body_weights", json.encodeToString(dto))

    suspend fun fetchLatestRelease(): AppResult<AppReleaseDto?> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/app_releases?is_latest=eq.true&limit=1")
                    .addHeader("apikey", anonKey)
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use AppResult.Error("Failed to fetch release (${res.code}).", statusCode = res.code)
                    val body = res.body?.string().orEmpty()
                    val list = json.decodeFromString<List<AppReleaseDto>>(body)
                    AppResult.Success(list.firstOrNull())
                }
            }.getOrElse { AppResult.Error(it.message ?: "Network error", it) }
        }

    suspend fun fetchRecentReleases(limit: Int = 10): AppResult<List<AppReleaseDto>> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            runCatching {
                val safeLimit = limit.coerceIn(1, 25)
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/app_releases?order=version_code.desc&limit=$safeLimit")
                    .addHeader("apikey", anonKey)
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use AppResult.Error("Failed to fetch releases (${res.code}).", statusCode = res.code)
                    val body = res.body?.string().orEmpty()
                    val list = json.decodeFromString<List<AppReleaseDto>>(body)
                    AppResult.Success(list)
                }
            }.getOrElse { AppResult.Error(it.message ?: "Network error", it) }
        }

    /**
     * Fetches admin broadcast notifications ('all') and targeted messages visible to the signed-in user
     * via Supabase Row Level Security.
     */
    suspend fun fetchNotifications(accessToken: String? = null, limit: Int = 20): AppResult<List<AppNotificationDto>> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            runCatching {
                val safeLimit = limit.coerceIn(1, 50)
                val builder = Request.Builder()
                    .url("$baseUrl/rest/v1/app_notifications?select=id,title,message,category,target_type,created_at&order=created_at.desc&limit=$safeLimit")
                    .addHeader("apikey", anonKey)
                if (!accessToken.isNullOrBlank()) {
                    builder.addHeader("Authorization", "Bearer $accessToken")
                }
                httpClient.newCall(builder.get().build()).execute().use { res ->
                    if (!res.isSuccessful) return@use AppResult.Error("Failed to fetch notifications (${res.code}).", statusCode = res.code)
                    val body = res.body?.string().orEmpty()
                    val list = json.decodeFromString<List<AppNotificationDto>>(body)
                    AppResult.Success(list)
                }
            }.getOrElse { AppResult.Error(it.message ?: "Network error", it) }
        }

    suspend fun deleteAccountData(accessToken: String, userId: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            runCatching {
                val tables = listOf("exercise_logs", "workout_sessions", "body_weights", "routine_exercises", "workout_days", "alarm_configs", "profiles")
                for (table in tables) {
                    val key = if (table == "profiles") "id" else "user_id"
                    val req = Request.Builder()
                        .url("$baseUrl/rest/v1/$table?$key=eq.$userId")
                        .addHeader("apikey", anonKey)
                        .addHeader("Authorization", "Bearer $accessToken")
                        .delete()
                        .build()
                    httpClient.newCall(req).execute().close()
                }
                AppResult.Success(Unit)
            }.getOrElse { AppResult.Error(it.message ?: "Account deletion failed", it) }
        }

    private suspend fun postUpsert(accessToken: String, table: String, bodyJson: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            requireConfigured()?.let { return@withContext it }
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/$table")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(bodyJson.toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (res.isSuccessful) AppResult.Success(Unit)
                    else AppResult.Error("Sync error on $table (${res.code}).")
                }
            }.getOrElse { AppResult.Error(it.message ?: "Network error", it) }
        }

    private fun executeAuthRequest(url: String, bodyJson: String): AppResult<AuthResponse> =
        runCatching {
            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", anonKey)
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val parsed = runCatching { json.decodeFromString<AuthResponse>(raw) }.getOrNull()
                if (res.isSuccessful && parsed != null) {
                    AppResult.Success(parsed)
                } else {
                    val err = parsed?.errorDescription ?: parsed?.msg ?: "Authentication failed (${res.code})."
                    AppResult.Error(err, statusCode = res.code)
                }
            }
        }.getOrElse { AppResult.Error(it.message ?: "Network error", it) }
}
