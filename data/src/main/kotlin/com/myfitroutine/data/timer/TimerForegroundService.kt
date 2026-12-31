package com.myfitroutine.data.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.domain.model.BoxingPhase
import com.myfitroutine.domain.model.WorkoutTimerPhase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TimerForegroundService : Service() {

    @Inject lateinit var boxingTimerEngine: BoxingTimerEngine
    @Inject lateinit var workoutTimerEngine: WorkoutTimerEngine

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var updateJob: Job? = null
    private var boxingActive = false
    private var workoutActive = false

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_BOXING_START -> boxingActive = true
            ACTION_BOXING_STOP -> boxingActive = false
            ACTION_WORKOUT_START -> workoutActive = true
            ACTION_WORKOUT_STOP -> workoutActive = false
            ACTION_TOGGLE_PAUSE -> {
                if (boxingActive && boxingTimerEngine.state.value.phase != BoxingPhase.IDLE &&
                    boxingTimerEngine.state.value.phase != BoxingPhase.COMPLETED
                ) {
                    if (boxingTimerEngine.state.value.isRunning) boxingTimerEngine.pause()
                    else boxingTimerEngine.startOrResume()
                } else if (workoutActive && workoutTimerEngine.state.value.phase != WorkoutTimerPhase.IDLE &&
                    workoutTimerEngine.state.value.phase != WorkoutTimerPhase.COMPLETED
                ) {
                    if (workoutTimerEngine.state.value.isRunning) workoutTimerEngine.pause()
                    else workoutTimerEngine.startOrResume()
                }
            }
            ACTION_STOP_ALL -> {
                if (boxingActive) boxingTimerEngine.restart()
                if (workoutActive) workoutTimerEngine.restart()
                boxingActive = false
                workoutActive = false
            }
            ACTION_REFRESH -> Unit
        }

        if (!boxingActive && !workoutActive) {
            updateJob?.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startUpdater()
        return START_STICKY
    }

    private fun startUpdater() {
        if (updateJob?.isActive == true) return
        updateJob = scope.launch {
            while (boxingActive || workoutActive) {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, buildNotification())
                delay(400L)
            }
        }
    }

    private fun buildNotification(): Notification {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val b = boxingTimerEngine.state.value
        val w = workoutTimerEngine.state.value
        val showingBoxing = boxingActive && b.phase != BoxingPhase.IDLE && b.phase != BoxingPhase.COMPLETED

        if (showingBoxing) {
            launchIntent?.putExtra(EXTRA_OPEN_ROUTE, ROUTE_BOXING)
        } else if (workoutActive) {
            launchIntent?.putExtra(EXTRA_OPEN_ROUTE, ROUTE_TIMER)
        }

        val openPending = if (launchIntent != null) {
            PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else null

        val toggleIntent = Intent(this, TimerForegroundService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val togglePending = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TimerForegroundService::class.java).apply {
            action = ACTION_STOP_ALL
        }
        val stopPending = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title: String
        val text: String
        val isRunning: Boolean
        val progressMax = 1000
        val progressValue: Int

        if (showingBoxing) {
            val phaseLabel = when (b.phase) {
                BoxingPhase.PREP -> "Get Ready"
                BoxingPhase.ROUND -> "Round ${b.currentRound}/${b.config.rounds}"
                BoxingPhase.REST -> "Rest (After R${b.currentRound})"
                BoxingPhase.COMPLETED -> "Complete"
                BoxingPhase.IDLE -> "Boxing"
            }
            val timeStr = TimeUtils.formatMillis(b.remainingMillis)
            val status = if (b.isRunning) "" else " • Paused"
            title = "Boxing $phaseLabel • $timeStr$status"
            text = if (workoutActive && w.phase != WorkoutTimerPhase.IDLE && w.phase != WorkoutTimerPhase.COMPLETED) {
                "Workout timer also active: ${TimeUtils.formatMillis(w.remainingMillis)}"
            } else {
                "Tap to return to Boxing Timer"
            }
            isRunning = b.isRunning
            progressValue = if (b.phaseDurationMillis > 0) {
                ((b.remainingMillis.toFloat() / b.phaseDurationMillis.toFloat()) * progressMax).toInt().coerceIn(0, progressMax)
            } else 0
        } else if (workoutActive && w.phase != WorkoutTimerPhase.IDLE && w.phase != WorkoutTimerPhase.COMPLETED) {
            val phaseLabel = if (w.phase == WorkoutTimerPhase.REST) "Rest" else w.exerciseName
            val timeStr = TimeUtils.formatMillis(w.remainingMillis)
            val status = if (w.isRunning) "" else " • Paused"
            title = "$phaseLabel • $timeStr$status"
            text = "Set ${w.currentSet}/${w.totalSets} • Tap to return to Workout Timer"
            isRunning = w.isRunning
            progressValue = if (w.phaseDurationMillis > 0) {
                ((w.remainingMillis.toFloat() / w.phaseDurationMillis.toFloat()) * progressMax).toInt().coerceIn(0, progressMax)
            } else 0
        } else {
            title = "MyFit Timer"
            text = "Active"
            isRunning = false
            progressValue = 0
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(progressMax, progressValue, false)
            .setContentIntent(openPending)
            .addAction(0, if (isRunning) "Pause" else "Resume", togglePending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Active Workout & Boxing Timers",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live countdown timers in the notification shade and lock screen."
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "myfit_timer_channel"
        const val NOTIFICATION_ID = 4201
        const val ACTION_BOXING_START = "com.myfitroutine.timer.BOXING_START"
        const val ACTION_BOXING_STOP = "com.myfitroutine.timer.BOXING_STOP"
        const val ACTION_WORKOUT_START = "com.myfitroutine.timer.WORKOUT_START"
        const val ACTION_WORKOUT_STOP = "com.myfitroutine.timer.WORKOUT_STOP"
        const val ACTION_TOGGLE_PAUSE = "com.myfitroutine.timer.TOGGLE_PAUSE"
        const val ACTION_STOP_ALL = "com.myfitroutine.timer.STOP_ALL"
        const val ACTION_REFRESH = "com.myfitroutine.timer.REFRESH"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
        const val ROUTE_BOXING = "boxing"
        const val ROUTE_TIMER = "timer"

        fun update(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, TimerForegroundService::class.java).apply {
                        action = ACTION_REFRESH
                    }
                )
            }
        }
    }
}
