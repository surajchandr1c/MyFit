package com.myfitroutine.data.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myfitroutine.core.common.AppResult
import com.myfitroutine.core.network.AppReleaseDto
import com.myfitroutine.core.network.SupabaseClient
import com.myfitroutine.domain.model.AppRelease
import com.myfitroutine.domain.model.AppUpdateState
import com.myfitroutine.domain.model.AppVersionInfo
import com.myfitroutine.domain.repository.UpdateRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.updateDataStore: DataStore<Preferences> by preferencesDataStore(name = "myfit_updates")

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val supabaseClient: SupabaseClient,
    private val versionInfo: AppVersionInfo,
    private val json: Json
) : UpdateRepository {

    private val lastNotifiedKey = intPreferencesKey("last_notified_version_code")
    private val lastSeenKey = intPreferencesKey("last_seen_version_code")
    private val cachedReleasesKey = stringPreferencesKey("cached_releases_json")

    private val _state = MutableStateFlow(
        AppUpdateState(
            currentVersionName = versionInfo.versionName,
            currentVersionCode = versionInfo.versionCode
        )
    )
    override val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    override suspend fun checkForUpdates(notifyIfNew: Boolean): AppResult<AppRelease?> {
        // Hydrate cached state first for instant offline UI
        hydrateFromCache()

        _state.update { it.copy(isChecking = true, lastError = null) }

        val res = supabaseClient.fetchRecentReleases(limit = 10)
        return when (res) {
            is AppResult.Error -> {
                _state.update { it.copy(isChecking = false, lastError = res.message) }
                AppResult.Error(res.message, res.cause, res.statusCode)
            }
            is AppResult.Success -> {
                val releases = res.data.map { it.toDomain() }
                val latest = releases.firstOrNull { it.isLatest } ?: releases.firstOrNull()

                // Persist release history for offline viewing
                context.updateDataStore.edit { prefs ->
                    prefs[cachedReleasesKey] = json.encodeToString(releases)
                }

                val prefs = context.updateDataStore.data.first()
                val lastNotified = prefs[lastNotifiedKey] ?: versionInfo.versionCode
                val lastSeen = prefs[lastSeenKey] ?: versionInfo.versionCode

                _state.update {
                    it.copy(
                        latestRelease = latest,
                        releaseHistory = releases,
                        isChecking = false,
                        lastError = null,
                        lastSeenVersionCode = lastSeen
                    )
                }

                if (notifyIfNew && latest != null &&
                    shouldNotifyForUpdate(versionInfo.versionCode, latest.versionCode, lastNotified)
                ) {
                    postUpdateNotification(latest)
                    context.updateDataStore.edit { p ->
                        p[lastNotifiedKey] = latest.versionCode
                    }
                }

                AppResult.Success(latest)
            }
        }
    }

    override suspend fun markUpdatesSeen() {
        val targetCode = _state.value.latestRelease?.versionCode ?: versionInfo.versionCode
        context.updateDataStore.edit { prefs ->
            prefs[lastSeenKey] = maxOf(prefs[lastSeenKey] ?: versionInfo.versionCode, targetCode)
        }
        _state.update {
            it.copy(lastSeenVersionCode = maxOf(it.lastSeenVersionCode, targetCode))
        }
    }

    private suspend fun hydrateFromCache() {
        val prefs = context.updateDataStore.data.first()
        val cachedRaw = prefs[cachedReleasesKey]
        val lastSeen = prefs[lastSeenKey] ?: versionInfo.versionCode
        val cached = if (!cachedRaw.isNullOrBlank()) {
            runCatching { json.decodeFromString<List<AppRelease>>(cachedRaw) }.getOrDefault(emptyList())
        } else emptyList()
        val latest = cached.firstOrNull { it.isLatest } ?: cached.firstOrNull()
        _state.update {
            it.copy(
                latestRelease = it.latestRelease ?: latest,
                releaseHistory = it.releaseHistory.ifEmpty { cached },
                lastSeenVersionCode = lastSeen
            )
        }
    }

    private fun postUpdateNotification(release: AppRelease) {
        ensureChannel()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openAppIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val openAppPending = openAppIntent?.let {
            PendingIntent.getActivity(
                context,
                8101,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val downloadIntent = Intent(Intent.ACTION_VIEW, Uri.parse(release.downloadUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val downloadPending = PendingIntent.getActivity(
            context,
            8102,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summary = release.releaseNotes
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            ?: "New features and bug fixes are ready to install."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("MyFit Update v${release.versionName} Available")
            .setContentText(summary)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(release.releaseNotes.ifBlank { summary })
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPending)
            .addAction(0, "Update Now", downloadPending)
            .addAction(0, "What's New", openAppPending)
            .build()

        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "App Updates & New Features",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies you when new MyFit features, bug fixes, or APK updates are released."
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun AppReleaseDto.toDomain() = AppRelease(
        versionName = versionName,
        versionCode = versionCode,
        downloadUrl = downloadUrl,
        sha256Checksum = sha256Checksum,
        fileSizeBytes = fileSizeBytes,
        releaseNotes = releaseNotes,
        isLatest = isLatest,
        publishedAt = publishedAt
    )

    companion object {
        const val CHANNEL_ID = "myfit_updates_channel"
        const val NOTIFICATION_ID = 8201
        const val EXTRA_OPEN_UPDATES = "extra_open_updates"

        fun shouldNotifyForUpdate(
            installedVersionCode: Int,
            remoteVersionCode: Int,
            lastNotifiedVersionCode: Int
        ): Boolean = remoteVersionCode > installedVersionCode && remoteVersionCode > lastNotifiedVersionCode
    }
}
