package com.myfitroutine.data.timer

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.myfitroutine.data.sound.SoundManager
import com.myfitroutine.domain.model.BoxingConfig
import com.myfitroutine.domain.model.BoxingPhase
import com.myfitroutine.domain.model.BoxingTimerState
import com.myfitroutine.domain.model.SoundCue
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
class BoxingTimerEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val soundManager: SoundManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var phaseEndElapsedMs: Long = 0L
    private var lastCountdownSec: Int = -1

    private val _state = MutableStateFlow(BoxingTimerState())
    val state: StateFlow<BoxingTimerState> = _state.asStateFlow()

    fun applyConfig(config: BoxingConfig) {
        tickJob?.cancel()
        stopService()
        val initialDur = if (config.prepSeconds > 0) config.prepSeconds * 1000L else config.roundSeconds * 1000L
        _state.value = BoxingTimerState(
            phase = BoxingPhase.IDLE,
            config = config,
            currentRound = 1,
            remainingMillis = initialDur,
            phaseDurationMillis = initialDur,
            isRunning = false,
            warningTriggered = false
        )
    }

    fun startOrResume() {
        val c = _state.value
        if (c.isRunning) return
        val cfg = c.config

        if (c.phase == BoxingPhase.IDLE || c.phase == BoxingPhase.COMPLETED) {
            val startPhase = if (cfg.prepSeconds > 0) BoxingPhase.PREP else BoxingPhase.ROUND
            val dur = if (startPhase == BoxingPhase.PREP) cfg.prepSeconds * 1000L else cfg.roundSeconds * 1000L
            _state.value = c.copy(
                phase = startPhase,
                currentRound = 1,
                remainingMillis = dur,
                phaseDurationMillis = dur,
                isRunning = true,
                warningTriggered = false
            )
            if (startPhase == BoxingPhase.ROUND) {
                playIfAllowed(cfg, SoundCue.BOXING_START)
                vibrateBellIfAllowed(cfg)
            } else {
                playIfAllowed(cfg, SoundCue.COUNTDOWN)
            }
        } else {
            _state.update { it.copy(isRunning = true) }
        }

        phaseEndElapsedMs = SystemClock.elapsedRealtime() + _state.value.remainingMillis
        lastCountdownSec = -1
        startService()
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
        applyConfig(_state.value.config)
    }

    fun skipRound() {
        val c = _state.value
        if (c.phase == BoxingPhase.IDLE || c.phase == BoxingPhase.COMPLETED) return
        if (c.phase == BoxingPhase.PREP) {
            enterPhase(BoxingPhase.ROUND, c.currentRound)
        } else if (c.phase == BoxingPhase.ROUND) {
            if (c.currentRound >= c.config.rounds) {
                finishSession()
            } else {
                enterPhase(BoxingPhase.REST, c.currentRound)
            }
        }
    }

    fun skipRest() {
        val c = _state.value
        if (c.phase != BoxingPhase.REST) return
        enterPhase(BoxingPhase.ROUND, (c.currentRound + 1).coerceAtMost(c.config.rounds))
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                val now = SystemClock.elapsedRealtime()
                val rem = (phaseEndElapsedMs - now).coerceAtLeast(0L)
                val secLeft = ((rem + 999L) / 1000L).toInt()
                val c = _state.value
                val cfg = c.config

                // Final warning (10s clapper during ROUND)
                if (c.phase == BoxingPhase.ROUND &&
                    cfg.warningSeconds > 0 &&
                    !c.warningTriggered &&
                    secLeft <= cfg.warningSeconds &&
                    secLeft > 0
                ) {
                    _state.update { it.copy(warningTriggered = true) }
                    playIfAllowed(cfg, SoundCue.BOXING_WARNING)
                    if (cfg.vibrateEnabled) soundManager.vibrateDouble()
                }

                // 3-2-1 prep countdown
                if (c.phase == BoxingPhase.PREP && secLeft in 1..3 && secLeft != lastCountdownSec) {
                    lastCountdownSec = secLeft
                    playIfAllowed(cfg, SoundCue.COUNTDOWN)
                }

                _state.update { it.copy(remainingMillis = rem) }

                if (rem <= 0L) {
                    advancePhase()
                    if (!_state.value.isRunning) break
                } else {
                    delay(80L)
                }
            }
        }
    }

    private fun advancePhase() {
        val c = _state.value
        val cfg = c.config
        when (c.phase) {
            BoxingPhase.PREP -> {
                enterPhase(BoxingPhase.ROUND, 1)
            }
            BoxingPhase.ROUND -> {
                playIfAllowed(cfg, SoundCue.BOXING_END)
                vibrateBellIfAllowed(cfg)
                if (c.currentRound >= cfg.rounds) {
                    finishSession()
                } else if (cfg.restSeconds > 0) {
                    enterPhase(BoxingPhase.REST, c.currentRound, autoPause = !cfg.autoStartNext)
                } else {
                    enterPhase(BoxingPhase.ROUND, c.currentRound + 1, autoPause = !cfg.autoStartNext)
                }
            }
            BoxingPhase.REST -> {
                enterPhase(BoxingPhase.ROUND, c.currentRound + 1, autoPause = !cfg.autoStartNext)
            }
            else -> Unit
        }
    }

    private fun enterPhase(phase: BoxingPhase, roundNumber: Int, autoPause: Boolean = false) {
        val cfg = _state.value.config
        val dur = when (phase) {
            BoxingPhase.PREP -> cfg.prepSeconds * 1000L
            BoxingPhase.ROUND -> cfg.roundSeconds * 1000L
            BoxingPhase.REST -> cfg.restSeconds * 1000L
            else -> 0L
        }
        lastCountdownSec = -1
        if (phase == BoxingPhase.ROUND) {
            playIfAllowed(cfg, SoundCue.BOXING_START)
            vibrateBellIfAllowed(cfg)
        }
        _state.update {
            it.copy(
                phase = phase,
                currentRound = roundNumber,
                remainingMillis = dur,
                phaseDurationMillis = dur,
                isRunning = !autoPause,
                warningTriggered = false
            )
        }
        if (!autoPause) {
            phaseEndElapsedMs = SystemClock.elapsedRealtime() + dur
            if (tickJob?.isActive != true) startTicker()
        } else {
            tickJob?.cancel()
            TimerForegroundService.update(context)
        }
    }

    private fun finishSession() {
        tickJob?.cancel()
        _state.update {
            it.copy(
                phase = BoxingPhase.COMPLETED,
                remainingMillis = 0L,
                isRunning = false,
                warningTriggered = false
            )
        }
        stopService()
    }

    private fun playIfAllowed(cfg: BoxingConfig, cue: SoundCue) {
        if (cfg.soundEnabled) soundManager.playCue(cue)
    }

    private fun vibrateBellIfAllowed(cfg: BoxingConfig) {
        if (cfg.vibrateEnabled) soundManager.vibrateBell()
    }

    private fun startService() {
        runCatching {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = TimerForegroundService.ACTION_BOXING_START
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
                action = TimerForegroundService.ACTION_BOXING_STOP
            }
            context.startService(intent)
        }
    }
}
