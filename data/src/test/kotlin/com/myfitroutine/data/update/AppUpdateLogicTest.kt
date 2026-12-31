package com.myfitroutine.data.update

import com.myfitroutine.domain.model.AppRelease
import com.myfitroutine.domain.model.AppUpdateState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateLogicTest {

    @Test
    fun notifiesOnlyOncePerNewVersion() {
        assertFalse(AppUpdateManager.shouldNotifyForUpdate(installedVersionCode = 1, remoteVersionCode = 1, lastNotifiedVersionCode = 1))
        assertTrue(AppUpdateManager.shouldNotifyForUpdate(installedVersionCode = 1, remoteVersionCode = 2, lastNotifiedVersionCode = 1))
        assertFalse(AppUpdateManager.shouldNotifyForUpdate(installedVersionCode = 1, remoteVersionCode = 2, lastNotifiedVersionCode = 2))
        assertTrue(AppUpdateManager.shouldNotifyForUpdate(installedVersionCode = 2, remoteVersionCode = 3, lastNotifiedVersionCode = 2))
    }

    @Test
    fun unreadBadgeReflectsNewUnseenRelease() {
        val release = AppRelease("1.1.0", 2, "https://example.com/app.apk", "abc", 1024L, "New boxing audio", true)
        val unseen = AppUpdateState(currentVersionName = "1.0.0", currentVersionCode = 1, latestRelease = release, lastSeenVersionCode = 1)
        assertTrue(unseen.hasUpdateAvailable)
        assertTrue(unseen.hasUnreadNotification)

        val seen = unseen.copy(lastSeenVersionCode = 2)
        assertTrue(seen.hasUpdateAvailable)
        assertFalse(seen.hasUnreadNotification)
    }
}
