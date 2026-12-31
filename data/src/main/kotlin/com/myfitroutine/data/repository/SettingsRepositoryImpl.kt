package com.myfitroutine.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myfitroutine.core.common.AppConstants
import com.myfitroutine.domain.model.AppSettings
import com.myfitroutine.domain.model.SoundSettings
import com.myfitroutine.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "myfit_settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) : SettingsRepository {

    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val restSecondsKey = intPreferencesKey("default_rest_seconds")
    private val keepAwakeKey = booleanPreferencesKey("keep_screen_awake")
    private val cloudSyncKey = booleanPreferencesKey("cloud_sync_enabled")
    private val soundSettingsKey = stringPreferencesKey("sound_settings_json")

    override val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val soundRaw = prefs[soundSettingsKey]
        val sound = if (!soundRaw.isNullOrBlank()) {
            runCatching { json.decodeFromString<SoundSettings>(soundRaw) }.getOrDefault(SoundSettings())
        } else {
            SoundSettings()
        }
        AppSettings(
            darkMode = prefs[darkModeKey] ?: true,
            defaultRestSeconds = (prefs[restSecondsKey] ?: AppConstants.DEFAULT_REST_SECONDS)
                .coerceIn(AppConstants.MIN_REST_SECONDS, AppConstants.MAX_REST_SECONDS),
            keepScreenAwake = prefs[keepAwakeKey] ?: true,
            cloudSyncEnabled = prefs[cloudSyncKey] ?: false,
            soundSettings = sound
        )
    }

    override suspend fun updateDarkMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[darkModeKey] = enabled }
    }

    override suspend fun updateDefaultRestSeconds(seconds: Int) {
        context.settingsDataStore.edit {
            it[restSecondsKey] = seconds.coerceIn(AppConstants.MIN_REST_SECONDS, AppConstants.MAX_REST_SECONDS)
        }
    }

    override suspend fun updateKeepScreenAwake(enabled: Boolean) {
        context.settingsDataStore.edit { it[keepAwakeKey] = enabled }
    }

    override suspend fun updateCloudSyncEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[cloudSyncKey] = enabled }
    }

    override suspend fun updateSoundSettings(soundSettings: SoundSettings) {
        context.settingsDataStore.edit {
            it[soundSettingsKey] = json.encodeToString(soundSettings)
        }
    }
}
