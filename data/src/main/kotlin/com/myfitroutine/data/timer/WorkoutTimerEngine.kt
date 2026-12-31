package com.myfitroutine.data.timer

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.myfitroutine.data.sound.SoundManager
import com.myfitroutine.domain.model.SoundCue
import com.myfitroutine.domain.model.WorkoutTimerPhase
import com.myfitroutine.domain.model.WorkoutTimerState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutTimerEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val soundManager: SoundManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var phaseEndElapsedMs: Long = 0L
    private var lastCountdownSec: Int = -1

    private val _state = MutableStateFlow(WorkoutTimerState())
    val state: StateFlow<WorkoutTimerState> = _state.asStateFlow()

    fun configure(
        exerciseName: String,
        totalSets: Int,
        exerciseDurationSeconds: Int,
        restDurationSeconds: Int,
        keepScreenAwake: Boolean = _state.value.keepScreenAwake
    ) {
        stopService()
        tickJob?.cancel()
        val exSec = exerciseDurationSeconds.coerceIn(5, 3600)
        val restSec = restDurationSeconds.coerceIn(5, 600)
        val sets = totalSets.coerceIn(1, 20)
        _state.value = WorkoutTimerState(
            phase = WorkoutTimerPhase.IDLE,
            exerciseName = exerciseName,
            currentSet = 1,
            totalSets = sets,
            exerciseDurationSeconds = exSec,
            restDurationSeconds = restSec,
            remainingMillis = exSec * 1000L,
            phaseDurationMillis = exSec * 1000L,
            isRunning = false,
            keepScreenAwake = keepScreenAwake
        )
    }

    fun startOrResume() {
        val current = _state.value
        if (current.isRunning) return
        val nextPhase = when (current.phase) {
            WorkoutTimerPhase.IDLE, WorkoutTimerPhase.COMPLETED -> {
                soundManager.playCue(SoundCue.WORKOUT_START)
                soundManager.vibrateShort()
                val dur = current.exerciseDurationSeconds * 1000L
                _state.value = current.copy(
                    phase = WorkoutTimerPhase.EXERCISE,
                    currentSet = 1,
                    remainingMillis = dur,
                    phaseDurationMillis = dur,
                    isRunning = true
                )
                WorkoutTimerPhase.EXERCISE
            }
            WorkoutTimerPhase.EXERCISE, WorkoutTimerPhase.REST -> {
                _state.update { it.copy(isRunning = true) }
                current.phase
            }
        }
        val rem = _state.value.remainingMillis
        phaseEndElapsedMs = SystemClock.elapsedRealtime() + rem
        lastCountdownSec = -1
        startService(nextPhase.name)
        startTicker()
    }

    fun startRestOnly(restSeconds: Int, label: String = "Rest") {
        val dur = restSeconds.coerceIn(5, 600) * 1000L
        tickJob?.cancel()
        _state.update {
            it.copy(
                phase = WorkoutTimerPhase.REST,
                exerciseName = label,
                restDurationSeconds = restSeconds.coerceIn(5, 600),
                remainingMillis = dur,
                phaseDurationMillis = dur,
                isRunning = true
            )
        }
        soundManager.vibrateShort()
        phaseEndElapsedMs = SystemClock.elapsedRealtime() + dur
        lastCountdownSec = -1
        startService("REST")
        startTicker()
    }

    fun pause() {
        if (!_state.value.isRunning) return
        tickJob?.cancel()
        val remaining = (phaseEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        _state.update { it.copy(isRunning = false, remainingMillis = remaining) }
        TimerForegroundService.update(context)
    }

    fun restart() {
        val c = _state.value
        tickJob?.cancel()
        stopService()
        val dur = c.exerciseDurationSeconds * 1000L
        _state.value = c.copy(
            phase = WorkoutTimerPhase.IDLE,
            currentSet = 1,
            remainingMillis = dur,
            phaseDurationMillis = dur,
            isRunning = false
        )
    }

    fun adjustTime(deltaSeconds: Int) {
        val deltaMs = deltaSeconds * 1000L
        _state.update { current ->
            val newRem = (current.remainingMillis + deltaMs).coerceAtLeast(1000L)
            val newPhaseDur = maxOf(current.phaseDurationMillis, newRem)
            if (current.isRunning) {
                phaseEndElapsedMs = SystemClock.elapsedRealtime() + newRem
            }
            current.copy(remainingMillis = newRem, phaseDurationMillis = newPhaseDur)
        }
    }

    fun skip() {
        transitionToNextPhase()
    }

    fun setKeepScreenAwake(awake: Boolean) {
        _state.update { it.copy(keepScreenAwake = awake) }
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                val now = SystemClock.elapsedRealtime()
                val rem = (phaseEndElapsedMs - now).coerceAtLeast(0L)
                val secLeft = ((rem + 999L) / 1000L).toInt()
                if (secLeft in 1..3 && secLeft != lastCountdownSec) {
                    lastCountdownSec = secLeft
                    soundManager.playCue(SoundCue.COUNTDOWN)
                }
                _state.update { it.copy(remainingMillis = rem) }
                if (rem <= 0L) {
                    transitionToNextPhase()
                    if (!_state.value.isRunning) break
                } else {
                    delay(100L)
                }
            }
        }
    }

    private fun transitionToNextPhase() {
        val c = _state.value
        lastCountdownSec = -1
        when (c.phase) {
            WorkoutTimerPhase.EXERCISE -> {
                if (c.currentSet >= c.totalSets) {
                    tickJob?.cancel()
                    soundManager.playCue(SoundCue.WORKOUT_COMPLETE)
                    soundManager.vibrateBell()
                    _state.update {
                        it.copy(
                            phase = WorkoutTimerPhase.COMPLETED,
                            remainingMillis = 0L,
                            isRunning = false
                        )
                    }
                    stopService()
                } else {
                    soundManager.playCue(SoundCue.EXERCISE_COMPLETE)
                    soundManager.vibrateDouble()
                    val restDur = c.restDurationSeconds * 1000L
                    _state.update {
                        it.copy(
                            phase = WorkoutTimerPhase.REST,
                            remainingMillis = restDur,
                            phaseDurationMillis = restDur,
                            isRunning = true
                        )
                    }
                    phaseEndElapsedMs = SystemClock.elapsedRealtime() + restDur
                    startTickerIfNeeded()
                }
            }
            WorkoutTimerPhase.REST -> {
                soundManager.playCue(SoundCue.REST_FINISHED)
                soundManager.vibrateDouble()
                val exDur = c.exerciseDurationSeconds * 1000L
                val nextSet = (c.currentSet + 1).coerceAtMost(c.totalSets)
                _state.update {
                    it.copy(
                        phase = WorkoutTimerPhase.EXERCISE,
                        currentSet = nextSet,
                        remainingMillis = exDur,
                        phaseDurationMillis = exDur,
                        isRunning = true
                    )
                }
                phaseEndElapsedMs = SystemClock.elapsedRealtime() + exDur
                startTickerIfNeeded()
            }
            else -> Unit
        }
    }

    private fun startTickerIfNeeded() {
        if (tickJob?.isActive != true) {
            startTicker()
        }
    }

    private fun startService(phase: String) {
        runCatching {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = TimerForegroundService.ACTION_WORKOUT_START
                putExtra(TimerForegroundService.EXTRA_LABEL, phase)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private fun stopService() {
        runCatching {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = TimerForegroundService.ACTION_WORKOUT_STOP
            }
            context.startService(intent)
        }
    }
}
