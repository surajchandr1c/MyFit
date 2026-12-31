package com.myfitroutine.data.update

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.myfitroutine.core.common.AppResult
import com.myfitroutine.domain.repository.UpdateRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class AppUpdateCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val updateRepository: UpdateRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return when (updateRepository.checkForUpdates(notifyIfNew = true)) {
            is AppResult.Success -> Result.success()
            is AppResult.Error -> Result.success() // Never spam retries when offline or table missing
        }
    }
}
