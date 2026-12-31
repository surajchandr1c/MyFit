package com.myfitroutine.feature.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.core.designsystem.R as DesignR
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.components.FitPrimaryButton
import com.myfitroutine.core.designsystem.components.FitSectionHeader
import com.myfitroutine.core.designsystem.components.GradientHeroCard
import com.myfitroutine.core.designsystem.components.StatTile
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitGreenContainer
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.core.designsystem.theme.FitOrangeContainer
import com.myfitroutine.domain.model.AlarmConfig
import com.myfitroutine.domain.model.ProgressSummary
import com.myfitroutine.domain.model.RoutineExercise
import com.myfitroutine.domain.model.UserProfile
import com.myfitroutine.domain.model.WorkoutDay
import com.myfitroutine.domain.repository.AlarmRepository
import com.myfitroutine.domain.repository.AuthRepository
import com.myfitroutine.domain.repository.ProgressRepository
import com.myfitroutine.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val userName: String = "Athlete",
    val todayDayOfWeek: Int = TimeUtils.todayDayIndex(),
    val todayWorkout: WorkoutDay? = null,
    val todayExercises: List<RoutineExercise> = emptyList(),
    val weekDays: List<WorkoutDay> = emptyList(),
    val nextAlarm: AlarmConfig? = null,
    val summary: ProgressSummary? = null,
    val isGuest: Boolean = true
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    authRepository: AuthRepository,
    workoutRepository: WorkoutRepository,
    progressRepository: ProgressRepository,
    alarmRepository: AlarmRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        authRepository.observeProfile(),
        workoutRepository.observeWorkoutDays(),
        workoutRepository.observeAllRoutineExercises(),
        progressRepository.observeSummary(),
        alarmRepository.observeAlarms()
    ) { profile: UserProfile?, days, allExercises, summary, alarms ->
        val todayIdx = TimeUtils.todayDayIndex()
        val todayDay = days.find { it.dayOfWeek == todayIdx }
        val todayEx = if (todayDay != null) allExercises.filter { it.workoutDayId == todayDay.id } else emptyList()
        val nextAlarm = alarms.filter { it.enabled }.minByOrNull {
            ((it.dayOfWeek - todayIdx + 7) % 7)
        }
        DashboardUiState(
            userName = profile?.displayName?.ifBlank { "Athlete" } ?: "Athlete",
            todayDayOfWeek = todayIdx,
            todayWorkout = todayDay,
            todayExercises = todayEx,
            weekDays = days,
            nextAlarm = nextAlarm,
            summary = summary,
            isGuest = profile?.isGuest ?: true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())
}

@Composable
fun DashboardScreen(
    onOpenWorkoutDay: (Int) -> Unit,
    onOpenBoxing: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenAlarms: () -> Unit,
    onOpenExercises: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenUpdates: () -> Unit = {},
    hasUnreadUpdates: Boolean = false,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = state.todayWorkout
    val doneCount = state.todayExercises.count { it.isCompletedToday }
    val totalCount = state.todayExercises.size
    val todayProgress = if (totalCount > 0) doneCount.toFloat() / totalCount else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = DesignR.drawable.myfit_logo),
                        contentDescription = "MyFit logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MYFIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitGreen,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Ready, ${state.userName.substringBefore(" ")}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .clickable { onOpenUpdates() }
                    ) {
                        Icon(
                            Icons.Rounded.Notifications,
                            contentDescription = "Updates & Notifications",
                            tint = if (hasUnreadUpdates) FitGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                        if (hasUnreadUpdates) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(FitOrange)
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .clickable { onOpenAlarms() }
                    ) {
                        Icon(
                            Icons.Rounded.Alarm,
                            contentDescription = "Alarms",
                            tint = FitOrange,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Hero Card: Today's Workout
        item {
            val isRest = today?.isRestDay == true
            val heroColors = if (isRest) {
                listOf(Color(0xFF1F1A14), Color(0xFF2B2114), Color(0xFF14181D))
            } else {
                listOf(Color(0xFF0E2A1A), Color(0xFF132219), Color(0xFF12161A))
            }
            GradientHeroCard(
                colors = heroColors,
                onClick = { onOpenWorkoutDay(state.todayDayOfWeek) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FitPillBadge(
                        text = TimeUtils.dayName(state.todayDayOfWeek).uppercase() + if (isRest) " • RECOVERY" else " • TODAY",
                        color = if (isRest) FitOrange else FitGreen,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!isRest && totalCount > 0) {
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "$doneCount/$totalCount done",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = today?.title ?: "Push A",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = today?.subtitle ?: "Chest, Shoulders & Triceps",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isRest && totalCount > 0) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { todayProgress },
                        color = FitGreen,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FitPrimaryButton(
                        text = if (isRest) "View Recovery Plan" else if (doneCount > 0) "Continue Workout" else "Start Workout",
                        icon = if (isRest) Icons.Rounded.SelfImprovement else Icons.Rounded.PlayArrow,
                        containerColor = if (isRest) FitOrange else FitGreen,
                        onClick = { onOpenWorkoutDay(state.todayDayOfWeek) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Stats
        item {
            val s = state.summary
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Streak",
                    value = "${s?.currentStreakDays ?: 0} days",
                    icon = Icons.Rounded.LocalFireDepartment,
                    accent = FitOrange,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "This Week",
                    value = "${s?.weeklySessions ?: 0}/6",
                    icon = Icons.Rounded.CheckCircle,
                    accent = FitGreen,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Total Sets",
                    value = "${s?.totalSets ?: 0}",
                    icon = Icons.Rounded.Bolt,
                    accent = FitGreen,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Volume",
                    value = "${(s?.totalVolumeKg ?: 0.0).toInt()} kg",
                    icon = Icons.Rounded.TrendingUp,
                    accent = FitOrange,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Actions Grid
        item {
            FitSectionHeader(title = "Training Tools")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard(
                    title = "Boxing Timer",
                    subtitle = "Rounds & Bell",
                    icon = Icons.Rounded.SportsMma,
                    accent = FitOrange,
                    container = FitOrangeContainer,
                    onClick = onOpenBoxing,
                    modifier = Modifier.weight(1f)
                )
                QuickActionCard(
                    title = "Workout Timer",
                    subtitle = "Exercise & Rest",
                    icon = Icons.Rounded.Timer,
                    accent = FitGreen,
                    container = FitGreenContainer,
                    onClick = onOpenTimer,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard(
                    title = "Exercise Library",
                    subtitle = "10 Muscle Groups",
                    icon = Icons.Rounded.FitnessCenter,
                    accent = FitGreen,
                    container = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = onOpenExercises,
                    modifier = Modifier.weight(1f)
                )
                QuickActionCard(
                    title = "Progress",
                    subtitle = "Charts & PRs",
                    icon = Icons.Rounded.TrendingUp,
                    accent = FitOrange,
                    container = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = onOpenProgress,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6-Day Weekly Schedule Strip
        item {
            FitSectionHeader(
                title = "Weekly Split",
                actionText = "Edit",
                onActionClick = { onOpenWorkoutDay(state.todayDayOfWeek) }
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.weekDays, key = { it.id }) { day ->
                    val isToday = day.dayOfWeek == state.todayDayOfWeek
                    FitCard(
                        containerColor = if (isToday) {
                            if (day.isRestDay) FitOrangeContainer else FitGreenContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        borderColor = if (isToday) {
                            if (day.isRestDay) FitOrange else FitGreen
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        onClick = { onOpenWorkoutDay(day.dayOfWeek) },
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.width(126.dp)
                    ) {
                        Text(
                            text = TimeUtils.dayShortName(day.dayOfWeek).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isToday) (if (day.isRestDay) FitOrange else FitGreen) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = day.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (day.isRestDay) "Recovery" else day.targetMuscles.firstOrNull() ?: "Strength",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Next Alarm Reminder Banner
        item {
            val alarm = state.nextAlarm
            FitCard(onClick = onOpenAlarms) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FitOrangeContainer)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = FitOrange)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Next Workout Alarm",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (alarm != null) {
                                    "${TimeUtils.dayShortName(alarm.dayOfWeek)} • ${TimeUtils.formatTime12h(alarm.hour, alarm.minute)} • ${alarm.workoutTitle}"
                                } else {
                                    "No alarms enabled — tap to set up"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    FitPillBadge(
                        text = if (alarm != null) "ON" else "SET",
                        color = if (alarm != null) FitGreen else FitOrange
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FitCard(
        modifier = modifier,
        containerColor = container,
        borderColor = accent.copy(alpha = 0.25f),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
