package com.myfitroutine.data.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.data.sound.SoundManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AlarmRingingService : Service() {

    @Inject lateinit var soundManager: SoundManager

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            soundManager.stopAlarmLoop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val dayOfWeek = intent?.getIntExtra(AlarmScheduler.EXTRA_DAY_OF_WEEK, TimeUtils.todayDayIndex()) ?: TimeUtils.todayDayIndex()
        val workoutTitle = intent?.getStringExtra(AlarmScheduler.EXTRA_WORKOUT_TITLE) ?: "Today's Workout"
        val soundKey = intent?.getStringExtra(AlarmScheduler.EXTRA_SOUND_KEY) ?: "alarm_classic"
        val customUri = intent?.getStringExtra(AlarmScheduler.EXTRA_CUSTOM_SOUND_URI)
        val vibrate = intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true) ?: true
        val snoozeMinutes = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10) ?: 10
        val isRest = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_REST, false) ?: false

        val openWorkoutIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_OPEN_WORKOUT_DAY, dayOfWeek)
        } ?: Intent()
        val openPending = PendingIntent.getActivity(
            this,
            510 + dayOfWeek,
            openWorkoutIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmActionReceiver::class.java).apply {
            action = AlarmActionReceiver.ACTION_SNOOZE
            putExtra(AlarmScheduler.EXTRA_DAY_OF_WEEK, dayOfWeek)
            putExtra(AlarmScheduler.EXTRA_WORKOUT_TITLE, workoutTitle)
            putExtra(AlarmScheduler.EXTRA_SOUND_KEY, soundKey)
            putExtra(AlarmScheduler.EXTRA_CUSTOM_SOUND_URI, customUri)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val snoozePending = PendingIntent.getBroadcast(
            this,
            520 + dayOfWeek,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmActionReceiver::class.java).apply {
            action = AlarmActionReceiver.ACTION_DISMISS
        }
        val dismissPending = PendingIntent.getBroadcast(
            this,
            530 + dayOfWeek,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val heading = if (isRest) "Rest Day Reminder" else "Time to Train: $workoutTitle"
        val body = if (isRest) {
            "Recovery builds muscle. Stretch, hydrate, and recharge today."
        } else {
            "${TimeUtils.dayName(dayOfWeek)} • Tap to open today's workout routine."
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(heading)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(openPending, true)
            .setContentIntent(openPending)
            .addAction(0, "Open Workout", openPending)
            .addAction(0, "Snooze ${snoozeMinutes}m", snoozePending)
            .addAction(0, "Dismiss", dismissPending)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        soundManager.startAlarmLoop(soundKey, customUri, vibrate)
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Workout Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily workout and rest-day alarm notifications."
                enableVibration(true)
                setSound(null, null) // Sound managed directly by SoundManager for custom audio URIs
            }
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        soundManager.stopAlarmLoop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "myfit_workout_alarm_channel"
        const val NOTIFICATION_ID = 7201
        const val ACTION_STOP = "com.myfitroutine.alarm.STOP"
    }
}
