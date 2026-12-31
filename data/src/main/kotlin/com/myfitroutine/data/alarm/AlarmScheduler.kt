package com.myfitroutine.data.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.myfitroutine.domain.model.AlarmConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

data class AlarmScheduleResult(
    val scheduled: Boolean,
    val exactUsed: Boolean,
    val triggerAtMillis: Long,
    val note: String
)

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(config: AlarmConfig): AlarmScheduleResult {
        cancelAlarm(config.dayOfWeek)
        if (!config.enabled) {
            return AlarmScheduleResult(false, false, 0L, "Alarm disabled.")
        }

        val triggerAt = computeNextTriggerMillis(config.dayOfWeek, config.hour, config.minute)
        val pending = createAlarmPendingIntent(config)
        val exactAllowed = canScheduleExactAlarms()

        return runCatching {
            if (exactAllowed) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        config.dayOfWeek * 100,
                        packageLaunchIntent(),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerAt, showIntent),
                        pending
                    )
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                }
                AlarmScheduleResult(true, true, triggerAt, "Exact alarm scheduled.")
            } else {
                // Gracefully degrade when SCHEDULE_EXACT_ALARM is not granted by the OS / user.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                AlarmScheduleResult(
                    scheduled = true,
                    exactUsed = false,
                    triggerAtMillis = triggerAt,
                    note = "Inexact alarm scheduled (exact alarm permission is not enabled; OS battery rules may delay delivery)."
                )
            }
        }.getOrElse {
            AlarmScheduleResult(false, false, 0L, it.message ?: "Unable to schedule alarm.")
        }
    }

    fun scheduleSnooze(
        dayOfWeek: Int,
        workoutTitle: String,
        soundKey: String,
        customSoundUri: String?,
        vibrate: Boolean,
        snoozeMinutes: Int
    ) {
        val triggerAt = System.currentTimeMillis() + (snoozeMinutes.coerceIn(1, 60) * 60_000L)
        val intent = Intent(context, WorkoutAlarmReceiver::class.java).apply {
            action = WorkoutAlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(EXTRA_DAY_OF_WEEK, dayOfWeek)
            putExtra(EXTRA_WORKOUT_TITLE, workoutTitle)
            putExtra(EXTRA_SOUND_KEY, soundKey)
            putExtra(EXTRA_CUSTOM_SOUND_URI, customSoundUri)
            putExtra(EXTRA_VIBRATE, vibrate)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            900 + dayOfWeek,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancelAlarm(dayOfWeek: Int) {
        val intent = Intent(context, WorkoutAlarmReceiver::class.java).apply {
            action = WorkoutAlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_BASE + dayOfWeek,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    private fun createAlarmPendingIntent(config: AlarmConfig): PendingIntent {
        val intent = Intent(context, WorkoutAlarmReceiver::class.java).apply {
            action = WorkoutAlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(EXTRA_DAY_OF_WEEK, config.dayOfWeek)
            putExtra(EXTRA_WORKOUT_TITLE, config.workoutTitle)
            putExtra(EXTRA_SOUND_KEY, config.soundKey)
            putExtra(EXTRA_CUSTOM_SOUND_URI, config.customSoundUri)
            putExtra(EXTRA_VIBRATE, config.vibrate)
            putExtra(EXTRA_SNOOZE_MINUTES, config.snoozeMinutes)
            putExtra(EXTRA_IS_REST, config.isRestReminder)
            putExtra(EXTRA_IS_SNOOZE, false)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_BASE + config.dayOfWeek,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun packageLaunchIntent(): Intent =
        context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()

    companion object {
        private const val REQUEST_BASE = 7100
        const val EXTRA_DAY_OF_WEEK = "extra_day_of_week"
        const val EXTRA_WORKOUT_TITLE = "extra_workout_title"
        const val EXTRA_SOUND_KEY = "extra_sound_key"
        const val EXTRA_CUSTOM_SOUND_URI = "extra_custom_sound_uri"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val EXTRA_IS_REST = "extra_is_rest"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_OPEN_WORKOUT_DAY = "extra_open_workout_day"

        fun computeNextTriggerMillis(
            dayOfWeek: Int,
            hour: Int,
            minute: Int,
            now: LocalDateTime = LocalDateTime.now()
        ): Long {
            val targetDow = DayOfWeek.of(dayOfWeek.coerceIn(1, 7))
            var candidate = now
                .with(TemporalAdjusters.nextOrSame(targetDow))
                .withHour(hour.coerceIn(0, 23))
                .withMinute(minute.coerceIn(0, 59))
                .withSecond(0)
                .withNano(0)
            if (!candidate.isAfter(now)) {
                candidate = candidate.plusWeeks(1)
            }
            return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }
}
