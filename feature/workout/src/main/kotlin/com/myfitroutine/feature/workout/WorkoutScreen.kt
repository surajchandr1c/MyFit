package com.myfitroutine.feature.workout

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.components.FitPrimaryButton
import com.myfitroutine.core.designsystem.components.muscleDrawableRes
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitGreenContainer
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.core.designsystem.theme.FitOrangeContainer
import com.myfitroutine.core.designsystem.theme.FitRed
import com.myfitroutine.domain.model.Exercise
import com.myfitroutine.domain.model.RoutineExercise
import com.myfitroutine.domain.model.WorkoutDay
import com.myfitroutine.domain.repository.ExerciseRepository
import com.myfitroutine.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkoutUiState(
    val selectedDayOfWeek: Int = TimeUtils.todayDayIndex(),
    val days: List<WorkoutDay> = emptyList(),
    val selectedDay: WorkoutDay? = null,
    val exercises: List<RoutineExercise> = emptyList(),
    val libraryExercises: List<Exercise> = emptyList(),
    val lastMessage: String? = null
)

@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val selectedDay = MutableStateFlow(TimeUtils.todayDayIndex())
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<WorkoutUiState> = combine(
        selectedDay,
        workoutRepository.observeWorkoutDays(),
        workoutRepository.observeAllRoutineExercises(),
        exerciseRepository.observeExercises(),
        message
    ) { dow, days, allItems, library, msg ->
        val day = days.find { it.dayOfWeek == dow }
        val items = if (day != null) allItems.filter { it.workoutDayId == day.id } else emptyList()
        WorkoutUiState(
            selectedDayOfWeek = dow,
            days = days,
            selectedDay = day,
            exercises = items,
            libraryExercises = library,
            lastMessage = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkoutUiState())

    fun selectDay(dayOfWeek: Int) {
        selectedDay.value = dayOfWeek.coerceIn(1, 7)
    }

    fun toggleComplete(item: RoutineExercise, completed: Boolean) {
        viewModelScope.launch {
            workoutRepository.toggleExerciseCompletion(item.id, completed)
        }
    }

    fun saveExercise(item: RoutineExercise) {
        viewModelScope.launch {
            workoutRepository.upsertRoutineExercise(item)
            message.value = "Updated ${item.exerciseName}"
        }
    }

    fun deleteExercise(id: String) {
        viewModelScope.launch {
            workoutRepository.deleteRoutineExercise(id)
            message.value = "Exercise removed from day"
        }
    }

    fun addFromLibrary(exercise: Exercise) {
        viewModelScope.launch {
            workoutRepository.addExerciseFromLibrary(selectedDay.value, exercise)
            message.value = "Added ${exercise.name}"
        }
    }

    fun completeSession() {
        val day = uiState.value.selectedDay ?: return
        viewModelScope.launch {
            val session = workoutRepository.completeWorkoutSession(day, durationSeconds = 2700)
            message.value = "Workout saved! ${session.completedSets} sets • ${session.totalVolumeKg.toInt()} kg"
        }
    }

    fun resetDay() {
        val day = uiState.value.selectedDay ?: return
        viewModelScope.launch {
            workoutRepository.resetDayCompletions(day.id)
            message.value = "Checkboxes reset for ${day.title}"
        }
    }

    fun resetAllToDefault() {
        viewModelScope.launch {
            workoutRepository.resetRoutineToDefault()
            message.value = "Restored default 6-day routine"
        }
    }

    fun clearMessage() {
        message.value = null
    }
}

@Composable
fun WorkoutScreen(
    initialDayOfWeek: Int? = null,
    onLaunchTimerForExercise: (name: String, sets: Int, restSeconds: Int) -> Unit,
    onOpenExerciseLibrary: () -> Unit,
    viewModel: WorkoutViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editingItem by remember { mutableStateOf<RoutineExercise?>(null) }
    var inspectingItem by remember { mutableStateOf<RoutineExercise?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialDayOfWeek) {
        if (initialDayOfWeek != null && initialDayOfWeek in 1..7) {
            viewModel.selectDay(initialDayOfWeek)
        }
    }

    LaunchedEffect(state.lastMessage) {
        state.lastMessage?.let {
            snackbarHost.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val day = state.selectedDay
    val doneCount = state.exercises.count { it.isCompletedToday }
    val totalCount = state.exercises.size
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount else 0f

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "MYFIT WORKOUT",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "6-Day Workout Split",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row {
                        IconButton(onClick = { viewModel.resetDay() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset today's checkboxes", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add exercise", tint = FitGreen)
                        }
                    }
                }
            }

            // Day selector strip Mon..Sun
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.days, key = { it.id }) { d ->
                        val isSelected = d.dayOfWeek == state.selectedDayOfWeek
                        val isToday = d.dayOfWeek == TimeUtils.todayDayIndex()
                        val accent = if (d.isRestDay) FitOrange else FitGreen
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) accent else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .border(
                                    width = if (isToday && !isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accent else if (isToday) accent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { viewModel.selectDay(d.dayOfWeek) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = TimeUtils.dayShortName(d.dayOfWeek).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = d.title.replace(" Day", ""),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Day overview card
            if (day != null) {
                item {
                    FitCard(
                        containerColor = if (day.isRestDay) FitOrangeContainer else FitGreenContainer,
                        borderColor = (if (day.isRestDay) FitOrange else FitGreen).copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${TimeUtils.dayName(day.dayOfWeek)} – ${day.title}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = day.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!day.isRestDay) {
                                FitPillBadge(
                                    text = "$doneCount / $totalCount",
                                    color = FitGreen
                                )
                            }
                        }
                        if (!day.isRestDay && totalCount > 0) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = FitGreen,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            // Rest Day content OR Exercise list
            if (day?.isRestDay == true) {
                item {
                    FitCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = FitOrange,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Active Recovery Day",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Your muscles grow when you rest. Recommended today:\n• 20–30 min light walk\n• Full-body mobility & stretching\n• 8 hours quality sleep & hydration",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            FitPrimaryButton(
                                text = "Add Optional Recovery Exercise",
                                containerColor = FitOrange,
                                onClick = { showAddDialog = true }
                            )
                        }
                    }
                }
            } else {
                items(state.exercises, key = { it.id }) { item ->
                    RoutineExerciseCard(
                        item = item,
                        onToggleComplete = { checked -> viewModel.toggleComplete(item, checked) },
                        onInspect = { inspectingItem = item },
                        onEdit = { editingItem = item },
                        onStartTimer = {
                            onLaunchTimerForExercise(item.exerciseName, item.sets, item.restSeconds)
                        }
                    )
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FitPrimaryButton(
                            text = "Add Exercise",
                            icon = Icons.Rounded.Add,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            onClick = { showAddDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        FitPrimaryButton(
                            text = "Finish Workout",
                            icon = Icons.Rounded.CheckCircle,
                            containerColor = FitGreen,
                            onClick = { viewModel.completeSession() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onOpenExerciseLibrary) {
                            Text("Browse Full Library", color = FitOrange)
                        }
                        TextButton(onClick = {
                            viewModel.resetAllToDefault()
                            scope.launch { snackbarHost.showSnackbar("Default routine restored") }
                        }) {
                            Text("Restore Default Split", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHost,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }

    // Edit Exercise Dialog
    editingItem?.let { current ->
        EditRoutineExerciseDialog(
            item = current,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                viewModel.saveExercise(updated)
                editingItem = null
            },
            onDelete = {
                viewModel.deleteExercise(current.id)
                editingItem = null
            }
        )
    }

    // Instructions Detail Dialog
    inspectingItem?.let { current ->
        AlertDialog(
            onDismissRequest = { inspectingItem = null },
            title = { Text(current.exerciseName, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            painter = painterResource(id = muscleDrawableRes(current.muscleGroup)),
                            contentDescription = current.muscleGroup,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column {
                            FitPillBadge(current.muscleGroup, color = FitOrange)
                            Spacer(Modifier.height(4.dp))
                            Text("${current.sets} × ${current.reps} • ${if (current.weightKg > 0) "${current.weightKg} kg" else "Bodyweight"}", style = MaterialTheme.typography.titleSmall)
                            Text("Rest: ${current.restSeconds}s", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("Instructions", style = MaterialTheme.typography.labelLarge, color = FitGreen)
                    Text(current.instructions, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val item = current
                    inspectingItem = null
                    onLaunchTimerForExercise(item.exerciseName, item.sets, item.restSeconds)
                }) { Text("Start Timer", color = FitGreen) }
            },
            dismissButton = {
                TextButton(onClick = { inspectingItem = null }) { Text("Close") }
            }
        )
    }

    // Quick Add Exercise Picker Dialog
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Exercise to ${day?.title ?: "Day"}") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.libraryExercises, key = { it.id }) { ex ->
                        FitCard(
                            onClick = {
                                viewModel.addFromLibrary(ex)
                                showAddDialog = false
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${ex.muscleGroup} • ${ex.equipment}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = FitGreen)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun RoutineExerciseCard(
    item: RoutineExercise,
    onToggleComplete: (Boolean) -> Unit,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onStartTimer: () -> Unit
) {
    FitCard(
        borderColor = if (item.isCompletedToday) FitGreen.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        onClick = onInspect,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = muscleDrawableRes(item.muscleGroup)),
                contentDescription = item.muscleGroup,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (item.isCompletedToday) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (item.isCompletedToday) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${item.sets} × ${item.reps} • ${if (item.weightKg > 0) "${item.weightKg} kg" else "Bodyweight"} • ${item.restSeconds}s rest",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FitGreen
                )
                Text(
                    text = item.muscleGroup,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Checkbox(
                    checked = item.isCompletedToday,
                    onCheckedChange = onToggleComplete,
                    colors = CheckboxDefaults.colors(checkedColor = FitGreen)
                )
                Row {
                    IconButton(onClick = onStartTimer, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = FitOrange, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditRoutineExerciseDialog(
    item: RoutineExercise,
    onDismiss: () -> Unit,
    onSave: (RoutineExercise) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(item.exerciseName) }
    var sets by remember { mutableStateOf(item.sets.toString()) }
    var reps by remember { mutableStateOf(item.reps) }
    var weight by remember { mutableStateOf(item.weightKg.toString()) }
    var rest by remember { mutableStateOf(item.restSeconds.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sets, onValueChange = { sets = it },
                        label = { Text("Sets") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = reps, onValueChange = { reps = it },
                        label = { Text("Reps") },
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight, onValueChange = { weight = it },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = rest, onValueChange = { rest = it },
                        label = { Text("Rest (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = FitRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Remove from Day", color = FitRed)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    item.copy(
                        exerciseName = name.trim().ifEmpty { item.exerciseName },
                        sets = sets.toIntOrNull()?.coerceIn(1, 20) ?: item.sets,
                        reps = reps.trim().ifEmpty { item.reps },
                        weightKg = weight.toDoubleOrNull()?.coerceAtLeast(0.0) ?: item.weightKg,
                        restSeconds = rest.toIntOrNull()?.coerceIn(10, 600) ?: item.restSeconds
                    )
                )
            }) { Text("Save", color = FitGreen) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
