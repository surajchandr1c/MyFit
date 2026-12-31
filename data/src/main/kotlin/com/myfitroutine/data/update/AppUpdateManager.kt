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
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myfitroutine.core.common.AppResult
import com.myfitroutine.core.network.AppNotificationDto
import com.myfitroutine.core.network.AppReleaseDto
import com.myfitroutine.core.network.SupabaseClient
import com.myfitroutine.data.local.SessionManager
import com.myfitroutine.domain.model.AppNotification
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
    private val sessionManager: SessionManager,
    private val versionInfo: AppVersionInfo,
    private val json: Json
) : UpdateRepository {

    private val lastNotifiedKey = intPreferencesKey("last_notified_version_code")
    private val lastSeenKey = intPreferencesKey("last_seen_version_code")
    private val cachedReleasesKey = stringPreferencesKey("cached_releases_json")
    private val cachedNotifsKey = stringPreferencesKey("cached_notifications_json")
    private val notifiedMsgIdsKey = stringSetPreferencesKey("notified_message_ids")
    private val seenMsgIdsKey = stringSetPreferencesKey("seen_message_ids")

    private val _state = MutableStateFlow(
        AppUpdateState(
            currentVersionName = versionInfo.versionName,
            currentVersionCode = versionInfo.versionCode
        )
    )
    override val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    override suspend fun checkForUpdates(notifyIfNew: Boolean): AppResult<AppRelease?> {
        hydrateFromCache()
        _state.update { it.copy(isChecking = true, lastError = null) }

        val res = supabaseClient.fetchRecentReleases(limit = 10)
        // Fetch admin broadcast & targeted messages in parallel flow (non-fatal if table empty/unreachable)
        val notifRes = supabaseClient.fetchNotifications(
            accessToken = sessionManager.accessToken,
            limit = 20
        )
        if (notifRes is AppResult.Success) {
            val incoming = notifRes.data.map { it.toDomain() }
            val prefs = context.updateDataStore.data.first()
            val notifiedIds = prefs[notifiedMsgIdsKey] ?: emptySet()
            val seenIds = prefs[seenMsgIdsKey] ?: emptySet()

            context.updateDataStore.edit { p ->
                p[cachedNotifsKey] = json.encodeToString(incoming)
            }

            _state.update {
                it.copy(
                    notifications = incoming,
                    seenNotificationIds = seenIds
                )
            }

            if (notifyIfNew) {
                val brandNew = incoming.filter { it.id !in notifiedIds }
                if (brandNew.isNotEmpty()) {
                    // Post notification for up to the 3 newest unread admin announcements
                    brandNew.take(3).forEachIndexed { idx, msg ->
                        postAdminMessageNotification(msg, NOTIFICATION_MSG_BASE_ID + idx)
                    }
                    context.updateDataStore.edit { p ->
                        p[notifiedMsgIdsKey] = notifiedIds + brandNew.map { it.id }
                    }
                }
            }
        }

        return when (res) {
            is AppResult.Error -> {
                _state.update { it.copy(isChecking = false, lastError = res.message) }
                AppResult.Error(res.message, res.cause, res.statusCode)
            }
            is AppResult.Success -> {
                val releases = res.data.map { it.toDomain() }
                val latest = releases.firstOrNull { it.isLatest } ?: releases.firstOrNull()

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
        val current = _state.value
        val targetCode = current.latestRelease?.versionCode ?: versionInfo.versionCode
        val allMsgIds = current.notifications.map { it.id }.toSet()
        context.updateDataStore.edit { prefs ->
            prefs[lastSeenKey] = maxOf(prefs[lastSeenKey] ?: versionInfo.versionCode, targetCode)
            if (allMsgIds.isNotEmpty()) {
                prefs[seenMsgIdsKey] = (prefs[seenMsgIdsKey] ?: emptySet()) + allMsgIds
            }
        }
        _state.update {
            it.copy(
                lastSeenVersionCode = maxOf(it.lastSeenVersionCode, targetCode),
                seenNotificationIds = it.seenNotificationIds + allMsgIds
            )
        }
    }

    private suspend fun hydrateFromCache() {
        val prefs = context.updateDataStore.data.first()
        val cachedRaw = prefs[cachedReleasesKey]
        val cachedNotifsRaw = prefs[cachedNotifsKey]
        val lastSeen = prefs[lastSeenKey] ?: versionInfo.versionCode
        val seenIds = prefs[seenMsgIdsKey] ?: emptySet()

        val cached = if (!cachedRaw.isNullOrBlank()) {
            runCatching { json.decodeFromString<List<AppRelease>>(cachedRaw) }.getOrDefault(emptyList())
        } else emptyList()
        val cachedNotifs = if (!cachedNotifsRaw.isNullOrBlank()) {
            runCatching { json.decodeFromString<List<AppNotification>>(cachedNotifsRaw) }.getOrDefault(emptyList())
        } else emptyList()

        val latest = cached.firstOrNull { it.isLatest } ?: cached.firstOrNull()
        _state.update {
            it.copy(
                latestRelease = it.latestRelease ?: latest,
                releaseHistory = it.releaseHistory.ifEmpty { cached },
                notifications = it.notifications.ifEmpty { cachedNotifs },
                seenNotificationIds = seenIds,
                lastSeenVersionCode = lastSeen
            )
        }
    }

    private fun postAdminMessageNotification(msg: AppNotification, notifId: Int) {
        ensureChannel()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openAppIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val openAppPending = openAppIntent?.let {
            PendingIntent.getActivity(
                context,
                notifId,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(msg.title)
            .setContentText(msg.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(msg.message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPending)
            .build()

        runCatching { nm.notify(notifId, notification) }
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
                "App Updates & Announcements",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies you about new MyFit features, bug fixes, APK updates, and admin announcements."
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

    private fun AppNotificationDto.toDomain() = AppNotification(
        id = id,
        title = title,
        message = message,
        category = category,
        targetType = targetType,
        createdAt = createdAt
    )

    companion object {
        const val CHANNEL_ID = "myfit_updates_channel"
        const val NOTIFICATION_ID = 8201
        const val NOTIFICATION_MSG_BASE_ID = 8210
        const val EXTRA_OPEN_UPDATES = "extra_open_updates"

        fun shouldNotifyForUpdate(
            installedVersionCode: Int,
            remoteVersionCode: Int,
            lastNotifiedVersionCode: Int
        ): Boolean = remoteVersionCode > installedVersionCode && remoteVersionCode > lastNotifiedVersionCode
    }
}
