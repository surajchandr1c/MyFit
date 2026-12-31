package com.myfitroutine.feature.timer

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.data.timer.WorkoutTimerEngine
import com.myfitroutine.domain.model.WorkoutTimerPhase
import com.myfitroutine.domain.model.WorkoutTimerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class WorkoutTimerViewModel @Inject constructor(
    private val engine: WorkoutTimerEngine
) : ViewModel() {
    val state: StateFlow<WorkoutTimerState> = engine.state

    fun configureIfIdle(name: String?, sets: Int?, restSec: Int?) {
        if (!name.isNullOrBlank()) {
            engine.configure(
                exerciseName = name,
                totalSets = sets ?: 3,
                exerciseDurationSeconds = 45,
                restDurationSeconds = restSec ?: 75
            )
        }
    }

    fun toggleStartPause() {
        if (state.value.isRunning) engine.pause() else engine.startOrResume()
    }
    fun startRest(seconds: Int) = engine.startRestOnly(seconds)
    fun restart() = engine.restart()
    fun skip() = engine.skip()
    fun adjust(deltaSec: Int) = engine.adjustTime(deltaSec)
    fun setKeepAwake(awake: Boolean) = engine.setKeepScreenAwake(awake)
}

@Composable
fun WorkoutTimerScreen(
    exerciseName: String? = null,
    totalSets: Int? = null,
    restSeconds: Int? = null,
    onBack: () -> Unit,
    viewModel: WorkoutTimerViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(exerciseName, totalSets, restSeconds) {
        viewModel.configureIfIdle(exerciseName, totalSets, restSeconds)
    }

    DisposableEffect(state.keepScreenAwake, state.isRunning) {
        val window = (context as? ComponentActivity)?.window
        if (state.keepScreenAwake && state.isRunning) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    val accent by animateColorAsState(
        targetValue = if (state.phase == WorkoutTimerPhase.REST) FitOrange else FitGreen,
        label = "timer_accent"
    )

    val progress = if (state.phaseDurationMillis > 0L) {
        state.remainingMillis.toFloat() / state.phaseDurationMillis.toFloat()
    } else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("WORKOUT TIMER", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(state.exerciseName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            CircularProgressRing(
                progress = progress,
                color = accent,
                size = 264.dp,
                strokeWidth = 16.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FitPillBadge(
                        text = when (state.phase) {
                            WorkoutTimerPhase.IDLE -> "READY"
                            WorkoutTimerPhase.EXERCISE -> "EXERCISE"
                            WorkoutTimerPhase.REST -> "REST"
                            WorkoutTimerPhase.COMPLETED -> "COMPLETE"
                        },
                        color = accent
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = TimeUtils.formatMillis(state.remainingMillis),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 62.sp, fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "SET ${state.currentSet} OF ${state.totalSets}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // +/- time adjustment row (scrollable so buttons never wrap or overflow on narrow phones)
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                items(listOf(-15, -5, +5, +15, +30)) { delta ->
                    OutlinedButton(
                        onClick = { viewModel.adjust(delta) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (delta > 0) "+${delta}s" else "${delta}s",
                            color = if (delta > 0) FitGreen else FitOrange,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Primary controls
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FitPrimaryButton(
                    text = if (state.isRunning) "Pause" else "Start / Resume",
                    icon = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    containerColor = accent,
                    contentColor = Color.Black,
                    onClick = viewModel::toggleStartPause,
                    modifier = Modifier.weight(1.4f)
                )
                FitPrimaryButton(
                    text = "Skip",
                    icon = Icons.Rounded.SkipNext,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onClick = viewModel::skip,
                    modifier = Modifier.weight(0.9f)
                )
            }
            Spacer(Modifier.height(8.dp))
            FitPrimaryButton(
                text = "Restart Session",
                icon = Icons.Rounded.Refresh,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = viewModel::restart,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Quick Rest Timers (60s–90s default customizable)
        item {
            FitCard(modifier = Modifier.fillMaxWidth()) {
                Text("Quick Rest Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf(30, 60, 75, 90, 120)) { sec ->
                        FilterChip(
                            selected = state.restDurationSeconds == sec && state.phase == WorkoutTimerPhase.REST,
                            onClick = { viewModel.startRest(sec) },
                            label = { Text("${sec}s", maxLines = 1) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Keep Screen Awake", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(
                        checked = state.keepScreenAwake,
                        onCheckedChange = viewModel::setKeepAwake,
                        colors = SwitchDefaults.colors(checkedTrackColor = FitGreen)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
