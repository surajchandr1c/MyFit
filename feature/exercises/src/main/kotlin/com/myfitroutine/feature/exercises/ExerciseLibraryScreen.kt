package com.myfitroutine.feature.exercises

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.myfitroutine.core.common.BackExerciseMatcher
import com.myfitroutine.core.common.ChestExerciseMatcher
import com.myfitroutine.core.common.LibraryCategoryIndex
import com.myfitroutine.core.common.ShoulderExerciseMatcher
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.components.muscleDrawableRes
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.core.designsystem.theme.FitRed
import com.myfitroutine.domain.model.Exercise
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

data class ExerciseLibraryUiState(
    val query: String = "",
    val selectedCategory: String = "All",
    val exercises: List<Exercise> = emptyList(),
    val message: String? = null
)

@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow("All")
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(
        query,
        category,
        exerciseRepository.observeExercises(),
        message
    ) { q, cat, all, msg ->
        // Deduplicate Chest, Back & Shoulders canonically while preserving user custom exercises
        val deduped = all.groupBy { ex ->
            when {
                ex.muscleGroup.equals("Chest", ignoreCase = true) && !ex.isCustom ->
                    "chest_${ChestExerciseMatcher.canonicalKey(ex.name)}"
                cat.equals("Shoulders", ignoreCase = true) &&
                    ShoulderExerciseMatcher.isAssociatedWithShoulders(ex.id, ex.muscleGroup) && !ex.isCustom ->
                    "sh_${ShoulderExerciseMatcher.canonicalKey(ex.name)}"
                BackExerciseMatcher.isAssociatedWithBack(ex.id, ex.muscleGroup) && !ex.isCustom ->
                    "back_${BackExerciseMatcher.canonicalKey(ex.name)}"
                ex.muscleGroup.equals("Shoulders", ignoreCase = true) && !ex.isCustom ->
                    "sh_${ShoulderExerciseMatcher.canonicalKey(ex.name)}"
                else -> "id_${ex.id}"
            }
        }.values.map { group ->
            group.firstOrNull { !it.isCustom } ?: group.first()
        }

        val filtered = deduped.filter { ex ->
            val catMatch = LibraryCategoryIndex.isAssociatedWithCategory(ex.id, ex.muscleGroup, cat)
            val queryMatch = when {
                ex.muscleGroup.equals("Chest", ignoreCase = true) ->
                    ChestExerciseMatcher.matchesChestQuery(ex.id, ex.name, ex.equipment, q)
                cat.equals("Shoulders", ignoreCase = true) || ex.muscleGroup.equals("Shoulders", ignoreCase = true) ->
                    ShoulderExerciseMatcher.matchesShoulderQuery(ex.id, ex.name, ex.equipment, q)
                cat.equals("Back", ignoreCase = true) || ex.muscleGroup.equals("Back", ignoreCase = true) ->
                    BackExerciseMatcher.matchesBackQuery(ex.id, ex.name, ex.equipment, q)
                else -> q.isBlank() || ex.name.contains(q, ignoreCase = true) || ex.equipment.contains(q, ignoreCase = true)
            }
            catMatch && queryMatch
        }
        ExerciseLibraryUiState(q, cat, filtered, msg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExerciseLibraryUiState())

    fun setQuery(v: String) { query.value = v }
    fun setCategory(v: String) { category.value = v }

    fun saveCustomExercise(ex: Exercise) {
        viewModelScope.launch {
            exerciseRepository.createOrUpdateCustomExercise(ex)
            message.value = "Saved ${ex.name}"
        }
    }

    fun deleteCustomExercise(id: String) {
        viewModelScope.launch {
            exerciseRepository.deleteCustomExercise(id)
            message.value = "Deleted custom exercise"
        }
    }

    fun addToDay(dayOfWeek: Int, ex: Exercise) {
        viewModelScope.launch {
            workoutRepository.addExerciseFromLibrary(dayOfWeek, ex)
            message.value = "Added ${ex.name} to ${TimeUtils.dayName(dayOfWeek)}"
        }
    }

    fun clearMessage() { message.value = null }
}

@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    viewModel: ExerciseLibraryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    var selectedDetail by remember { mutableStateOf<Exercise?>(null) }
    var editingCustom by remember { mutableStateOf<Exercise?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHost.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val categories = listOf("All") + Exercise.ALL_CATEGORIES

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Exercise Library",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text("Search exercises or equipment...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = state.selectedCategory == cat,
                        onClick = { viewModel.setCategory(cat) },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FitGreen,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = if (state.selectedCategory == "All") {
                    "${state.exercises.size} unique exercises"
                } else {
                    "${state.exercises.size} ${state.selectedCategory} exercises"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.exercises, key = { it.id }) { ex ->
                    val regionBadge = when {
                        ex.muscleGroup.equals("Chest", ignoreCase = true) ->
                            ChestExerciseMatcher.targetRegionFor(ex.id, ex.name)?.replace(" & Overall Chest", "")?.replace(" Chest", "")
                        state.selectedCategory.equals("Shoulders", ignoreCase = true) || ex.muscleGroup.equals("Shoulders", ignoreCase = true) ->
                            ShoulderExerciseMatcher.targetRegionFor(ex.id, ex.name)
                        state.selectedCategory.equals("Back", ignoreCase = true) || ex.muscleGroup.equals("Back", ignoreCase = true) ->
                            BackExerciseMatcher.targetRegionFor(ex.id, ex.name)
                        else -> null
                    }
                    FitCard(onClick = { selectedDetail = ex }, contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = muscleDrawableRes(ex.muscleGroup)),
                                contentDescription = ex.muscleGroup,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (ex.isCustom) FitPillBadge("CUSTOM", color = FitOrange)
                                }
                                Text(
                                    "${ex.muscleGroup} • ${ex.difficulty} • ${ex.equipment}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Rec: ${ex.recommendedSetsReps}", style = MaterialTheme.typography.labelSmall, color = FitGreen, maxLines = 1)
                                    if (regionBadge != null) {
                                        Text(
                                            text = regionBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FitOrange,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                            }
                            if (ex.isCustom) {
                                IconButton(onClick = { editingCustom = ex }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit custom", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = FitGreen,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create custom exercise")
        }

        SnackbarHost(
            hostState = snackbarHost,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }

    selectedDetail?.let { ex ->
        var targetDay by remember { mutableIntStateOf(TimeUtils.todayDayIndex().coerceAtMost(6)) }
        AlertDialog(
            onDismissRequest = { selectedDetail = null },
            title = { Text(ex.name, fontWeight = FontWeight.Bold) },
            text = {
                val detailRegion = when {
                    ex.muscleGroup.equals("Chest", ignoreCase = true) ->
                        ChestExerciseMatcher.targetRegionFor(ex.id, ex.name)
                    state.selectedCategory.equals("Shoulders", ignoreCase = true) || ex.muscleGroup.equals("Shoulders", ignoreCase = true) ->
                        ShoulderExerciseMatcher.targetRegionFor(ex.id, ex.name)
                    state.selectedCategory.equals("Back", ignoreCase = true) || ex.muscleGroup.equals("Back", ignoreCase = true) ->
                        BackExerciseMatcher.targetRegionFor(ex.id, ex.name)
                    else -> null
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = muscleDrawableRes(ex.muscleGroup)),
                            contentDescription = ex.muscleGroup,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            FitPillBadge(
                                if (detailRegion != null) "$detailRegion • ${ex.difficulty}" else "${ex.muscleGroup} • ${ex.difficulty}",
                                color = FitOrange
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("Equipment: ${ex.equipment}", style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Sets/Reps: ${ex.recommendedSetsReps}", style = MaterialTheme.typography.labelMedium, color = FitGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text("Instructions", style = MaterialTheme.typography.labelLarge, color = FitGreen)
                    Text(ex.instructions, style = MaterialTheme.typography.bodyMedium)
                    Text("Common Mistakes", style = MaterialTheme.typography.labelLarge, color = FitOrange)
                    Text(ex.commonMistakes, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Add to Workout Day:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((1..6).toList()) { d ->
                            FilterChip(
                                selected = targetDay == d,
                                onClick = { targetDay = d },
                                label = { Text(TimeUtils.dayShortName(d)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addToDay(targetDay, ex)
                    selectedDetail = null
                }) { Text("Add to ${TimeUtils.dayShortName(targetDay)}", color = FitGreen) }
            },
            dismissButton = {
                TextButton(onClick = { selectedDetail = null }) { Text("Close") }
            }
        )
    }

    if (showCreateDialog || editingCustom != null) {
        CustomExerciseDialog(
            initial = editingCustom,
            onDismiss = {
                showCreateDialog = false
                editingCustom = null
            },
            onSave = { ex ->
                viewModel.saveCustomExercise(ex)
                showCreateDialog = false
                editingCustom = null
            },
            onDelete = editingCustom?.let { ex ->
                {
                    viewModel.deleteCustomExercise(ex.id)
                    editingCustom = null
                }
            }
        )
    }
}

@Composable
private fun CustomExerciseDialog(
    initial: Exercise?,
    onDismiss: () -> Unit,
    onSave: (Exercise) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var muscle by remember { mutableStateOf(initial?.muscleGroup ?: "Chest") }
    var equipment by remember { mutableStateOf(initial?.equipment ?: "Dumbbells") }
    var instructions by remember { mutableStateOf(initial?.instructions ?: "") }
    var mistakes by remember { mutableStateOf(initial?.commonMistakes ?: "") }
    var rec by remember { mutableStateOf(initial?.recommendedSetsReps ?: "3 × 10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Custom Exercise" else "Edit Custom Exercise") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Exercise.ALL_CATEGORIES) { cat ->
                        FilterChip(selected = muscle == cat, onClick = { muscle = cat }, label = { Text(cat, maxLines = 1) })
                    }
                }
                OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rec, onValueChange = { rec = it }, label = { Text("Sets & Reps") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mistakes, onValueChange = { mistakes = it }, label = { Text("Common Mistakes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = FitRed)
                        Spacer(Modifier.width(4.dp))
                        Text("Delete Exercise", color = FitRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        Exercise(
                            id = initial?.id ?: "",
                            name = name.trim(),
                            muscleGroup = muscle,
                            difficulty = initial?.difficulty ?: "Intermediate",
                            equipment = equipment.trim().ifEmpty { "Bodyweight" },
                            instructions = instructions.trim().ifEmpty { "Perform with controlled form and full range of motion." },
                            commonMistakes = mistakes.trim().ifEmpty { "Avoid rushing or using momentum." },
                            recommendedSetsReps = rec.trim().ifEmpty { "3 × 10" },
                            imageKey = muscle.lowercase(),
                            isCustom = true
                        )
                    )
                }
            ) { Text("Save", color = FitGreen) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
