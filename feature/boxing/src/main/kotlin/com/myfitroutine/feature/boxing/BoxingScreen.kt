package com.myfitroutine.feature.boxing

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.core.designsystem.components.CircularProgressRing
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.components.FitPrimaryButton
import com.myfitroutine.core.designsystem.theme.FitAmber
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.core.designsystem.theme.FitRed
import com.myfitroutine.data.sound.SoundManager
import com.myfitroutine.data.timer.BoxingTimerEngine
import com.myfitroutine.domain.model.BoxingConfig
import com.myfitroutine.domain.model.BoxingPhase
import com.myfitroutine.domain.model.BoxingTimerState
import com.myfitroutine.domain.model.SoundCue
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class BoxingViewModel @Inject constructor(
    private val engine: BoxingTimerEngine,
    private val soundManager: SoundManager
) : ViewModel() {

    val state: StateFlow<BoxingTimerState> = engine.state

    fun selectPreset(config: BoxingConfig) = engine.applyConfig(config)
    fun toggleStartPause() {
        if (state.value.isRunning) engine.pause() else engine.startOrResume()
    }
    fun restart() = engine.restart()
    fun skipRound() = engine.skipRound()
    fun skipRest() = engine.skipRest()
    fun testBell() = soundManager.playCue(SoundCue.BOXING_START, forcePlay = true)
}

@Composable
fun BoxingScreen(
    viewModel: BoxingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCustomDialog by remember { mutableStateOf(false) }

    // Keep screen awake while boxing round timer is actively running
    DisposableEffect(state.isRunning) {
        val window = (context as? ComponentActivity)?.window
        if (state.isRunning) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    val phaseAccent by animateColorAsState(
        targetValue = when (state.phase) {
            BoxingPhase.ROUND -> FitGreen
            BoxingPhase.REST -> FitOrange
            BoxingPhase.PREP -> FitAmber
            BoxingPhase.COMPLETED -> FitGreen
            BoxingPhase.IDLE -> FitOrange
        },
        animationSpec = tween(350),
        label = "boxing_accent"
    )

    val phaseBgTint by animateColorAsState(
        targetValue = when (state.phase) {
            BoxingPhase.ROUND -> Color(0xFF0A1B11)
            BoxingPhase.REST -> Color(0xFF211208)
            BoxingPhase.PREP -> Color(0xFF1F1808)
            BoxingPhase.COMPLETED -> Color(0xFF0E2115)
            BoxingPhase.IDLE -> MaterialTheme.colorScheme.background
        },
        animationSpec = tween(350),
        label = "boxing_bg"
    )

    val statusText = when (state.phase) {
        BoxingPhase.IDLE -> "READY"
        BoxingPhase.PREP -> "GET READY"
        BoxingPhase.ROUND -> "ROUND ${state.currentRound}"
        BoxingPhase.REST -> "REST"
        BoxingPhase.COMPLETED -> "COMPLETE"
    }

    val progress = if (state.phaseDurationMillis > 0L) {
        state.remainingMillis.toFloat() / state.phaseDurationMillis.toFloat()
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(phaseBgTint),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("COMBAT TRAINING", style = MaterialTheme.typography.labelSmall, color = phaseAccent, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("Boxing Round Timer", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row {
                    IconButton(onClick = { viewModel.testBell() }) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = "Test bell", tint = FitOrange)
                    }
                    IconButton(onClick = { showCustomDialog = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Configure custom rounds", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Preset selector
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    BoxingConfig.BEGINNER,
                    BoxingConfig.STANDARD,
                    BoxingConfig.ADVANCED
                )
                items(presets) { preset ->
                    FilterChip(
                        selected = state.config.presetName == preset.presetName,
                        onClick = { viewModel.selectPreset(preset) },
                        label = { Text(preset.presetName, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = phaseAccent,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = state.config.presetName == "Custom",
                        onClick = { showCustomDialog = true },
                        label = { Text("Custom", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FitOrange,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
            }
        }

        // Massive Countdown Ring
        item {
            Spacer(Modifier.height(6.dp))
            CircularProgressRing(
                progress = progress,
                color = phaseAccent,
                trackColor = Color.White.copy(alpha = 0.08f),
                size = 286.dp,
                strokeWidth = 18.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FitPillBadge(
                        text = statusText,
                        color = phaseAccent,
                        backgroundColor = phaseAccent.copy(alpha = 0.18f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = TimeUtils.formatMillis(state.remainingMillis),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 68.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-2).sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "ROUND ${state.currentRound} OF ${state.config.rounds}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Warning indicator
        item {
            val secLeft = ((state.remainingMillis + 999L) / 1000L).toInt()
            if (state.phase == BoxingPhase.ROUND && state.isRunning && secLeft in 1..state.config.warningSeconds) {
                FitPillBadge(
                    text = "FINAL ${secLeft}s • FINISH STRONG!",
                    color = FitRed,
                    backgroundColor = FitRed.copy(alpha = 0.2f)
                )
            }
        }

        // Primary Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FitPrimaryButton(
                    text = if (state.isRunning) "PAUSE" else if (state.phase == BoxingPhase.IDLE || state.phase == BoxingPhase.COMPLETED) "START" else "RESUME",
                    icon = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    containerColor = phaseAccent,
                    contentColor = Color.Black,
                    onClick = viewModel::toggleStartPause,
                    modifier = Modifier.weight(1.4f)
                )
                FitPrimaryButton(
                    text = "RESET",
                    icon = Icons.Rounded.Refresh,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = viewModel::restart,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Skip buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FitPrimaryButton(
                    text = "Skip Round",
                    icon = Icons.Rounded.SkipNext,
                    enabled = state.phase == BoxingPhase.ROUND || state.phase == BoxingPhase.PREP,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = viewModel::skipRound,
                    modifier = Modifier.weight(1f)
                )
                FitPrimaryButton(
                    text = "Skip Rest",
                    icon = Icons.Rounded.SkipNext,
                    enabled = state.phase == BoxingPhase.REST,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = viewModel::skipRest,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Session Configuration Summary Card
        item {
            val c = state.config
            FitCard(modifier = Modifier.fillMaxWidth(), onClick = { showCustomDialog = true }) {
                Text("Current Configuration (${c.presetName})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ConfigStat("Rounds", "${c.rounds}", Modifier.weight(1f))
                    ConfigStat("Round", TimeUtils.formatSeconds(c.roundSeconds), Modifier.weight(1f))
                    ConfigStat("Rest", TimeUtils.formatSeconds(c.restSeconds), Modifier.weight(1f))
                    ConfigStat("Prep", "${c.prepSeconds}s", Modifier.weight(1f))
                    ConfigStat("Warn", "${c.warningSeconds}s", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Auto-start: ${if (c.autoStartNext) "On" else "Off"} • Bell Sound: ${if (c.soundEnabled) "On" else "Off"} • Vibrate: ${if (c.vibrateEnabled) "On" else "Off"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Runs accurately in background with screen off via foreground service.",
                    style = MaterialTheme.typography.labelSmall,
                    color = FitGreen
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showCustomDialog) {
        CustomBoxingDialog(
            initial = state.config,
            onDismiss = { showCustomDialog = false },
            onApply = { cfg ->
                viewModel.selectPreset(cfg)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun ConfigStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FitGreen, maxLines = 1, softWrap = false)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CustomBoxingDialog(
    initial: BoxingConfig,
    onDismiss: () -> Unit,
    onApply: (BoxingConfig) -> Unit
) {
    var rounds by remember { mutableStateOf(initial.rounds.toString()) }
    var roundSec by remember { mutableStateOf(initial.roundSeconds.toString()) }
    var restSec by remember { mutableStateOf(initial.restSeconds.toString()) }
    var prepSec by remember { mutableStateOf(initial.prepSeconds.toString()) }
    var warnSec by remember { mutableStateOf(initial.warningSeconds.toString()) }
    var autoStart by remember { mutableStateOf(initial.autoStartNext) }
    var sound by remember { mutableStateOf(initial.soundEnabled) }
    var vibrate by remember { mutableStateOf(initial.vibrateEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Boxing Timer") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rounds, onValueChange = { rounds = it }, label = { Text("Rounds") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = prepSec, onValueChange = { prepSec = it }, label = { Text("Prep (s)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roundSec, onValueChange = { roundSec = it }, label = { Text("Round (s)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = restSec, onValueChange = { restSec = it }, label = { Text("Rest (s)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = warnSec, onValueChange = { warnSec = it }, label = { Text("Final Warning (s)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                ToggleRow("Auto-start next round", autoStart) { autoStart = it }
                ToggleRow("Bell & warning sounds", sound) { sound = it }
                ToggleRow("Vibration alerts", vibrate) { vibrate = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onApply(
                    BoxingConfig(
                        presetName = "Custom",
                        rounds = rounds.toIntOrNull()?.coerceIn(1, 30) ?: 3,
                        roundSeconds = roundSec.toIntOrNull()?.coerceIn(10, 1200) ?: 180,
                        restSeconds = restSec.toIntOrNull()?.coerceIn(5, 600) ?: 60,
                        prepSeconds = prepSec.toIntOrNull()?.coerceIn(0, 60) ?: 10,
                        warningSeconds = warnSec.toIntOrNull()?.coerceIn(0, 60) ?: 10,
                        autoStartNext = autoStart,
                        soundEnabled = sound,
                        vibrateEnabled = vibrate
                    )
                )
            }) { Text("Apply", color = FitGreen) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = FitGreen)
        )
    }
}
