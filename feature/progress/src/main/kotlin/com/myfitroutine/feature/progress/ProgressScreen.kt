package com.myfitroutine.feature.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.core.designsystem.components.CircularProgressRing
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.components.FitSectionHeader
import com.myfitroutine.core.designsystem.components.StatTile
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.domain.model.BodyWeightEntry
import com.myfitroutine.domain.model.ProgressSummary
import com.myfitroutine.domain.model.WorkoutSession
import com.myfitroutine.domain.repository.ProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ProgressUiState(
    val summary: ProgressSummary? = null,
    val sessions: List<WorkoutSession> = emptyList(),
    val bodyWeights: List<BodyWeightEntry> = emptyList()
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val progressRepository: ProgressRepository
) : ViewModel() {

    val uiState: StateFlow<ProgressUiState> = combine(
        progressRepository.observeSummary(),
        progressRepository.observeSessions(),
        progressRepository.observeBodyWeights()
    ) { summary, sessions, weights ->
        ProgressUiState(summary, sessions, weights)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProgressUiState())

    fun logWeight(weightKg: Double, note: String) {
        viewModelScope.launch { progressRepository.logBodyWeight(weightKg, note) }
    }

    fun deleteWeight(id: String) {
        viewModelScope.launch { progressRepository.deleteBodyWeight(id) }
    }
}

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = state.summary
    var showWeightDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("ANALYTICS & HISTORY", style = MaterialTheme.typography.labelSmall, color = FitGreen, fontWeight = FontWeight.Bold)
                Text("Progress Tracking", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
        }

        // Weekly goal completion ring + key totals
        item {
            val pct = if (s != null && s.weeklyGoal > 0) (s.weeklySessions.toFloat() / s.weeklyGoal).coerceIn(0f, 1f) else 0f
            FitCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CircularProgressRing(progress = pct, color = FitGreen, size = 112.dp, strokeWidth = 10.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${(pct * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("Weekly", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            "${s?.weeklySessions ?: 0} / 6 Workouts This Week",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Monthly: ${s?.monthlySessions ?: 0} sessions", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Longest Streak: ${s?.longestStreakDays ?: 0} days", style = MaterialTheme.typography.bodyMedium, color = FitOrange, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Key stat tiles
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Sessions", "${s?.totalSessions ?: 0}", Icons.Rounded.FitnessCenter, FitGreen, Modifier.weight(1f))
                StatTile("Streak", "${s?.currentStreakDays ?: 0} d", Icons.Rounded.LocalFireDepartment, FitOrange, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Total Sets", "${s?.totalSets ?: 0}", Icons.Rounded.TrendingUp, FitGreen, Modifier.weight(1f))
                StatTile("Volume", "${(s?.totalVolumeKg ?: 0.0).toInt()} kg", Icons.Rounded.EmojiEvents, FitOrange, Modifier.weight(1f))
            }
        }

        // Weekly Sets Bar Chart
        item {
            FitCard {
                Text("Weekly Sets Completed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                BarChart(
                    bars = s?.weeklyBars ?: listOf("Mon" to 0, "Tue" to 0, "Wed" to 0, "Thu" to 0, "Fri" to 0, "Sat" to 0, "Sun" to 0),
                    barColor = FitGreen
                )
            }
        }

        // Monthly Sessions Chart
        item {
            FitCard {
                Text("Monthly Sessions (Last 4 Weeks)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                BarChart(
                    bars = s?.monthlyBars ?: listOf("W-3" to 0, "W-2" to 0, "W-1" to 0, "This Wk" to 0),
                    barColor = FitOrange
                )
            }
        }

        // Compact 28-Day Workout Calendar
        item {
            FitCard {
                Text("28-Day Workout Calendar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                val today = LocalDate.now()
                val dates = (27 downTo 0).map { today.minusDays(it.toLong()) }
                val completed = s?.completedDates ?: emptySet()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dates.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { d ->
                                val iso = TimeUtils.formatDateIso(d)
                                val hit = completed.contains(iso)
                                val isToday = d == today
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hit -> FitGreen
                                                isToday -> FitOrange.copy(alpha = 0.25f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        )
                                ) {
                                    Text(
                                        text = "${d.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (hit || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (hit) Color.Black else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Body Weight Tracking
        item {
            FitSectionHeader(
                title = "Body Weight",
                actionText = "+ Log Weight",
                onActionClick = { showWeightDialog = true }
            )
            Spacer(Modifier.height(8.dp))
            if (state.bodyWeights.isEmpty()) {
                FitCard(onClick = { showWeightDialog = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonitorWeight, contentDescription = null, tint = FitOrange)
                        Spacer(Modifier.width(10.dp))
                        Text("Tap to record your first body weight entry.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.bodyWeights.take(5).forEach { entry ->
                        FitCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${entry.weightKg} kg", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FitGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.dateIso + if (entry.note.isNotBlank()) " • ${entry.note}" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { viewModel.deleteWeight(entry.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personal Records
        if (!s?.personalRecords.isNullOrEmpty()) {
            item { FitSectionHeader(title = "Personal Records") }
            items(s!!.personalRecords) { pr ->
                FitCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pr.exerciseName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pr.dateIso, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Spacer(Modifier.width(8.dp))
                        FitPillBadge(
                            text = if (pr.maxWeightKg > 0) "${pr.maxWeightKg} kg × ${pr.bestReps}" else "${pr.bestReps} reps",
                            color = FitOrange
                        )
                    }
                }
            }
        }

        // Workout History
        item { FitSectionHeader(title = "Recent Workout History") }
        if (state.sessions.isEmpty()) {
            item {
                FitCard {
                    Text(
                        "No workouts completed yet. Finish a workout on the Workout tab to populate your history, streaks, charts, and personal records.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.sessions.take(10), key = { it.id }) { sess ->
                FitCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sess.workoutTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${sess.dateIso} • ${sess.completedSets} sets • ${sess.totalVolumeKg.toInt()} kg", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        FitPillBadge(
                            text = if (sess.syncedToCloud) "SYNCED" else "LOCAL",
                            color = if (sess.syncedToCloud) FitGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showWeightDialog) {
        var weightText by remember { mutableStateOf("") }
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("Log Body Weight") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = weightText.toDoubleOrNull()
                    if (v != null && v in 20.0..350.0) {
                        viewModel.logWeight(v, noteText)
                        showWeightDialog = false
                    }
                }) { Text("Save", color = FitGreen) }
            },
            dismissButton = { TextButton(onClick = { showWeightDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun BarChart(
    bars: List<Pair<String, Int>>,
    barColor: Color
) {
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
        ) {
            val count = bars.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = slotW * 0.56f
            bars.forEachIndexed { idx, (_, value) ->
                val ratio = value.toFloat() / maxVal.toFloat()
                val barH = (size.height - 8f) * ratio
                val x = idx * slotW + (slotW - barW) / 2f
                // Track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.06f),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Active bar
                if (value > 0) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barH.coerceAtLeast(12f)),
                        size = Size(barW, barH.coerceAtLeast(12f)),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEach { (label, value) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "$value",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (value > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
