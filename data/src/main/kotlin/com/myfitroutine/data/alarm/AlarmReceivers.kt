package com.myfitroutine.data.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.myfitroutine.domain.repository.AlarmRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WorkoutAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmRepository: AlarmRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER_ALARM) return

        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            putExtras(intent.extras ?: return@apply)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }

        // Reschedule next week's recurring alarm if this was not a snooze trigger
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
        if (!isSnooze) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { alarmRepository.rescheduleAll() }
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.myfitroutine.alarm.TRIGGER"
    }
}

@AndroidEntryPoint
class AlarmActionReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val stopIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_STOP
        }
        runCatching { context.startService(stopIntent) }

        if (intent.action == ACTION_SNOOZE) {
            alarmScheduler.scheduleSnooze(
                dayOfWeek = intent.getIntExtra(AlarmScheduler.EXTRA_DAY_OF_WEEK, 1),
                workoutTitle = intent.getStringExtra(AlarmScheduler.EXTRA_WORKOUT_TITLE) ?: "Workout",
                soundKey = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_KEY) ?: "alarm_classic",
                customSoundUri = intent.getStringExtra(AlarmScheduler.EXTRA_CUSTOM_SOUND_URI),
                vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true),
                snoozeMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
            )
        }
    }

    companion object {
        const val ACTION_SNOOZE = "com.myfitroutine.alarm.SNOOZE"
        const val ACTION_DISMISS = "com.myfitroutine.alarm.DISMISS"
    }
}

@AndroidEntryPoint
class BootAndTimeReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmRepository: AlarmRepository

    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (intent.action !in validActions) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { alarmRepository.rescheduleAll() }
            pending.finish()
        }
    }
}
