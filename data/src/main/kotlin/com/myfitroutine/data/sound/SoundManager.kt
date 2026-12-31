package com.myfitroutine.data.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RawRes
import com.myfitroutine.core.designsystem.R as DesignR
import com.myfitroutine.domain.model.SoundCue
import com.myfitroutine.domain.model.SoundSettings
import com.myfitroutine.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SoundManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var bgPlayer: MediaPlayer? = null
    private var alarmPlayer: MediaPlayer? = null
    private var cachedSettings = SoundSettings()

    init {
        scope.launch {
            settingsRepository.settings.collect { appSettings ->
                cachedSettings = appSettings.soundSettings
                updateBackgroundMusicState(appSettings.soundSettings)
            }
        }
    }

    @RawRes
    fun rawResForKey(key: String): Int = when (key) {
        SoundCue.WORKOUT_START.key -> DesignR.raw.workout_start
        SoundCue.COUNTDOWN.key -> DesignR.raw.countdown_beep
        SoundCue.REST_FINISHED.key -> DesignR.raw.rest_finished
        SoundCue.EXERCISE_COMPLETE.key -> DesignR.raw.exercise_complete
        SoundCue.WORKOUT_COMPLETE.key -> DesignR.raw.workout_complete
        SoundCue.ALARM_CLASSIC.key -> DesignR.raw.alarm_classic
        SoundCue.ALARM_PULSE.key -> DesignR.raw.alarm_pulse
        SoundCue.ALARM_BELL.key -> DesignR.raw.alarm_bell
        SoundCue.BOXING_START.key -> DesignR.raw.boxing_bell
        SoundCue.BOXING_WARNING.key -> DesignR.raw.boxing_warning
        SoundCue.BOXING_END.key -> DesignR.raw.boxing_round_end
        SoundCue.BACKGROUND_BEAT.key -> DesignR.raw.bg_beat
        else -> DesignR.raw.countdown_beep
    }

    fun playCue(cue: SoundCue, overrideVolume: Float? = null, forcePlay: Boolean = false) {
        scope.launch {
            val s = runCatching { settingsRepository.settings.first().soundSettings }.getOrDefault(cachedSettings)
            if (!forcePlay && (!s.soundEnabled || s.disabledCues.contains(cue.key))) return@launch
            val vol = (overrideVolume ?: s.masterVolume).coerceIn(0f, 1f)
            val customUri = s.customCueUris[cue.key]
            playInternal(
                key = cue.key,
                customUri = customUri,
                volume = vol,
                isAlarm = cue == SoundCue.ALARM_CLASSIC || cue == SoundCue.ALARM_PULSE || cue == SoundCue.ALARM_BELL,
                loop = false
            )
        }
    }

    fun startAlarmLoop(soundKey: String, customUri: String?, vibrate: Boolean) {
        stopAlarmLoop()
        val vol = cachedSettings.masterVolume.coerceIn(0.4f, 1f)
        alarmPlayer = createPlayer(soundKey, customUri, isAlarm = true, loop = true, volume = vol)
        runCatching { alarmPlayer?.start() }
        if (vibrate && cachedSettings.vibrationEnabled) {
            vibratePattern(longArrayOf(0, 450, 250, 450, 250, 600), repeat = 0)
        }
    }

    fun stopAlarmLoop() {
        runCatching {
            alarmPlayer?.stop()
            alarmPlayer?.release()
        }
        alarmPlayer = null
        cancelVibration()
    }

    fun setBackgroundBeatPlaying(playing: Boolean) {
        if (!playing || !cachedSettings.soundEnabled) {
            runCatching { bgPlayer?.pause() }
            return
        }
        if (bgPlayer == null) {
            bgPlayer = createPlayer(
                key = SoundCue.BACKGROUND_BEAT.key,
                customUri = cachedSettings.customCueUris[SoundCue.BACKGROUND_BEAT.key],
                isAlarm = false,
                loop = true,
                volume = (cachedSettings.masterVolume * 0.45f).coerceIn(0.05f, 0.8f)
            )
        } else {
            val v = (cachedSettings.masterVolume * 0.45f).coerceIn(0.05f, 0.8f)
            bgPlayer?.setVolume(v, v)
        }
        runCatching {
            if (bgPlayer?.isPlaying != true) bgPlayer?.start()
        }
    }

    private fun updateBackgroundMusicState(settings: SoundSettings) {
        if (!settings.backgroundMusicEnabled || !settings.soundEnabled) {
            runCatching {
                bgPlayer?.stop()
                bgPlayer?.release()
            }
            bgPlayer = null
        } else {
            val v = (settings.masterVolume * 0.45f).coerceIn(0.05f, 0.8f)
            bgPlayer?.setVolume(v, v)
        }
    }

    fun vibrateShort(durationMs: Long = 120L, force: Boolean = false) {
        if (!force && !cachedSettings.vibrationEnabled) return
        val vibrator = getVibrator() ?: return
        runCatching {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun vibrateDouble() {
        if (!cachedSettings.vibrationEnabled) return
        vibratePattern(longArrayOf(0, 120, 80, 160), repeat = -1)
    }

    fun vibrateBell() {
        if (!cachedSettings.vibrationEnabled) return
        vibratePattern(longArrayOf(0, 300, 90, 260), repeat = -1)
    }

    private fun vibratePattern(pattern: LongArray, repeat: Int) {
        val vibrator = getVibrator() ?: return
        runCatching {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, repeat))
        }
    }

    private fun cancelVibration() {
        runCatching { getVibrator()?.cancel() }
    }

    private fun getVibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun playInternal(key: String, customUri: String?, volume: Float, isAlarm: Boolean, loop: Boolean) {
        requestTransientAudioFocus(isAlarm)
        val player = createPlayer(key, customUri, isAlarm, loop, volume) ?: return
        player.setOnCompletionListener { mp ->
            runCatching { mp.release() }
        }
        player.setOnErrorListener { mp, _, _ ->
            runCatching { mp.release() }
            true
        }
        runCatching { player.start() }
    }

    private fun createPlayer(
        key: String,
        customUri: String?,
        isAlarm: Boolean,
        loop: Boolean,
        volume: Float
    ): MediaPlayer? {
        val usage = if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
        val contentType = if (isAlarm) AudioAttributes.CONTENT_TYPE_SONIFICATION else AudioAttributes.CONTENT_TYPE_MUSIC
        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(contentType)
            .build()

        val customAttempt = if (!customUri.isNullOrBlank()) {
            runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(context, Uri.parse(customUri))
                    isLooping = loop
                    setVolume(volume, volume)
                    prepare()
                }
            }.getOrNull()
        } else null

        if (customAttempt != null) return customAttempt

        val rawRes = rawResForKey(key)
        return runCatching {
            val afd = context.resources.openRawResourceFd(rawRes) ?: return null
            MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = loop
                setVolume(volume, volume)
                prepare()
            }
        }.getOrNull()
    }

    private fun requestTransientAudioFocus(isAlarm: Boolean) {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            audioManager.requestAudioFocus(req)
        }
    }
}
