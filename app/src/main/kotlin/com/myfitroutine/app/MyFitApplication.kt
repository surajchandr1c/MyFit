package com.myfitroutine.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.myfitroutine.data.sync.CloudSyncWorker
import com.myfitroutine.data.update.AppUpdateCheckWorker
import com.myfitroutine.domain.repository.AlarmRepository
import com.myfitroutine.domain.repository.AuthRepository
import com.myfitroutine.domain.repository.UpdateRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class MyFitApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var updateRepository: UpdateRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching {
                authRepository.ensureInitialized()
                alarmRepository.rescheduleAll()
                updateRepository.checkForUpdates(notifyIfNew = true)
            }
        }
        schedulePeriodicCloudSync()
        schedulePeriodicUpdateChecks()
    }

    private fun schedulePeriodicCloudSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        runCatching {
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "myfit_cloud_sync",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    private fun schedulePeriodicUpdateChecks() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        runCatching {
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "myfit_app_update_check",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
