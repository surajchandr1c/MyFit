package com.myfitroutine.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    val user: SupabaseUser? = null,
    val msg: String? = null,
    @SerialName("error_description") val errorDescription: String? = null
)

@Serializable
data class SupabaseUser(
    val id: String,
    val email: String? = null
)

@Serializable
data class CloudProfileDto(
    val id: String,
    val email: String,
    @SerialName("display_name") val displayName: String,
    val age: Int? = null,
    @SerialName("height_cm") val heightCm: Double? = null,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("fitness_goal") val fitnessGoal: String = "Muscle Building",
    @SerialName("experience_level") val experienceLevel: String = "Intermediate",
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class CloudWorkoutSessionDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("workout_title") val workoutTitle: String,
    @SerialName("date_iso") val dateIso: String,
    @SerialName("duration_seconds") val durationSeconds: Int,
    @SerialName("total_sets") val totalSets: Int,
    @SerialName("completed_sets") val completedSets: Int,
    @SerialName("total_volume_kg") val totalVolumeKg: Double,
    val notes: String = "",
    @SerialName("completed_at") val completedAt: Long
)

@Serializable
data class CloudBodyWeightDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("date_iso") val dateIso: String,
    @SerialName("weight_kg") val weightKg: Double,
    val note: String = "",
    @SerialName("recorded_at") val recordedAt: Long
)

@Serializable
data class AppReleaseDto(
    val id: String? = null,
    @SerialName("version_name") val versionName: String,
    @SerialName("version_code") val versionCode: Int,
    @SerialName("download_url") val downloadUrl: String,
    @SerialName("sha256_checksum") val sha256Checksum: String,
    @SerialName("file_size_bytes") val fileSizeBytes: Long,
    @SerialName("release_notes") val releaseNotes: String = "",
    @SerialName("is_latest") val isLatest: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null
)

@Serializable
data class AppNotificationDto(
    val id: String,
    val title: String,
    val message: String,
    val category: String = "announcement",
    @SerialName("target_type") val targetType: String = "all",
    @SerialName("created_at") val createdAt: String? = null
)
