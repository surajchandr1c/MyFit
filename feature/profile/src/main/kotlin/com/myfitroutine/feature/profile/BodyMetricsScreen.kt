package com.myfitroutine.feature.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.myfitroutine.core.common.BmiCategory
import com.myfitroutine.core.common.BmiUtils
import com.myfitroutine.core.common.Gender
import com.myfitroutine.core.common.HeightUnit
import com.myfitroutine.core.common.WeightUnit
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.components.FitPrimaryButton
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.core.designsystem.theme.FitRed
import com.myfitroutine.domain.model.UserProfile
import com.myfitroutine.domain.repository.AuthRepository
import com.myfitroutine.domain.repository.ProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

private val BmiBlue = Color(0xFF38BDF8)

fun bmiCategoryColor(category: BmiCategory): Color = when (category) {
    BmiCategory.UNDERWEIGHT -> BmiBlue
    BmiCategory.NORMAL -> FitGreen
    BmiCategory.OVERWEIGHT -> FitOrange
    BmiCategory.OBESE -> FitRed
}

data class BodyMetricsUiState(
    val profile: UserProfile? = null,
    val isSaving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class BodyMetricsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val progressRepository: ProgressRepository
) : ViewModel() {

    private val _state = MutableStateFlow(BodyMetricsUiState())
    val state: StateFlow<BodyMetricsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = authRepository.observeProfile().firstOrNull()
            _state.update { it.copy(profile = profile) }
        }
    }

    fun saveMetrics(gender: Gender, weightKg: Double, heightCm: Double, onComplete: () -> Unit) {
        val validationError = BmiUtils.validateBodyMetrics(weightKg, heightCm)
        if (validationError != null) {
            _state.update { it.copy(error = validationError) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            val current = _state.value.profile ?: authRepository.observeProfile().firstOrNull()
            if (current == null) {
                _state.update { it.copy(isSaving = false, error = "Could not load your profile.") }
                return@launch
            }
            val roundedWeight = (weightKg * 10.0).roundToInt() / 10.0
            val roundedHeight = (heightCm * 10.0).roundToInt() / 10.0
            authRepository.updateProfile(
                current.copy(
                    gender = gender.key,
                    weightKg = roundedWeight,
                    heightCm = roundedHeight
                )
            )
            progressRepository.logBodyWeight(roundedWeight, note = "Initial BMI setup (${gender.label})")
            _state.update { it.copy(isSaving = false) }
            onComplete()
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}

@Composable
fun BodyMetricsScreen(
    onSaved: () -> Unit = {},
    viewModel: BodyMetricsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Step 1: Select Gender (Male / Female) BEFORE Measurement Page
    var selectedGender by remember { mutableStateOf<Gender?>(null) }
    var showMeasurementsStep by remember { mutableStateOf(false) }

    var weightUnit by remember { mutableStateOf(WeightUnit.KG) }
    var weightInput by remember { mutableStateOf("") }

    var heightUnit by remember { mutableStateOf(HeightUnit.CM) }
    var cmInput by remember { mutableStateOf("") }
    var feetInput by remember { mutableStateOf("") }
    var inchesInput by remember { mutableStateOf("") }

    LaunchedEffect(state.profile?.userId) {
        val p = state.profile ?: return@LaunchedEffect
        if (selectedGender == null) {
            selectedGender = Gender.fromKey(p.gender)
        }
        if (weightInput.isBlank() && p.weightKg != null && p.weightKg!! > 0) {
            weightInput = String.format("%.1f", p.weightKg)
        }
        if (cmInput.isBlank() && p.heightCm != null && p.heightCm!! > 0) {
            cmInput = String.format("%.0f", p.heightCm)
            val (ft, inch) = BmiUtils.cmToFeetInches(p.heightCm!!)
            feetInput = ft.toString()
            inchesInput = inch.toString()
        }
    }

    val currentWeightKg = weightInput.toDoubleOrNull()?.let {
        if (weightUnit == WeightUnit.KG) it else BmiUtils.lbsToKg(it)
    }
    val currentHeightCm = if (heightUnit == HeightUnit.CM) {
        cmInput.toDoubleOrNull()
    } else {
        val ft = feetInput.toIntOrNull()
        val inch = inchesInput.toDoubleOrNull() ?: 0.0
        if (ft != null && ft >= 0 && inch in 0.0..11.9) {
            BmiUtils.feetInchesToCm(ft, inch)
        } else null
    }
    val liveBmi = BmiUtils.calculateBmi(currentWeightKg, currentHeightCm)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A140E), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                )
            )
    ) {
        AnimatedContent(
            targetState = showMeasurementsStep && selectedGender != null,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally(tween(340)) { it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(260)) { -it / 3 } + fadeOut(tween(200)))
                } else {
                    (slideInHorizontally(tween(340)) { -it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(260)) { it / 3 } + fadeOut(tween(200)))
                }
            },
            label = "gender_to_metrics_transition"
        ) { onMeasurements ->
            if (!onMeasurements) {
                // STEP 1: Male / Female Selection Page
                GenderSelectionStep(
                    selected = selectedGender,
                    onSelect = { selectedGender = it },
                    onContinue = {
                        if (selectedGender != null) {
                            showMeasurementsStep = true
                        }
                    }
                )
            } else {
                // STEP 2: Measurements + Gender-Aware BMI Result
                val gender = selectedGender!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showMeasurementsStep = false }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Change gender",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Gender", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FitPillBadge(
                            text = gender.label.uppercase(),
                            color = if (gender == Gender.MALE) FitGreen else FitOrange
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(FitGreen.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Rounded.Straighten, contentDescription = null, tint = FitGreen, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Your Body Metrics",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Enter your weight and height to get your ${gender.label.lowercase()} BMI score and health status.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(22.dp))

                    // Weight Card
                    FitCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.MonitorWeight, contentDescription = null, tint = FitGreen, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Weight", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            UnitToggleRow(
                                options = listOf(WeightUnit.KG.label, WeightUnit.LBS.label),
                                selectedIndex = if (weightUnit == WeightUnit.KG) 0 else 1,
                                onSelect = { idx ->
                                    val newUnit = if (idx == 0) WeightUnit.KG else WeightUnit.LBS
                                    if (newUnit != weightUnit) {
                                        val parsed = weightInput.toDoubleOrNull()
                                        if (parsed != null && parsed > 0) {
                                            val converted = if (newUnit == WeightUnit.LBS) BmiUtils.kgToLbs(parsed) else BmiUtils.lbsToKg(parsed)
                                            weightInput = String.format("%.1f", converted)
                                        }
                                        weightUnit = newUnit
                                        viewModel.clearError()
                                    }
                                }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it; viewModel.clearError() },
                            label = { Text(if (weightUnit == WeightUnit.KG) "Weight (kg)" else "Weight (pounds)") },
                            placeholder = { Text(if (weightUnit == WeightUnit.KG) "e.g. 72.5" else "e.g. 160") },
                            suffix = { Text(weightUnit.label, color = FitGreen, fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = metricFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Height Card
                    FitCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Height, contentDescription = null, tint = FitOrange, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Height", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            UnitToggleRow(
                                options = listOf(HeightUnit.CM.label, HeightUnit.FT_IN.label),
                                selectedIndex = if (heightUnit == HeightUnit.CM) 0 else 1,
                                onSelect = { idx ->
                                    val newUnit = if (idx == 0) HeightUnit.CM else HeightUnit.FT_IN
                                    if (newUnit != heightUnit) {
                                        if (newUnit == HeightUnit.FT_IN) {
                                            val cm = cmInput.toDoubleOrNull()
                                            if (cm != null && cm > 0) {
                                                val (ft, inch) = BmiUtils.cmToFeetInches(cm)
                                                feetInput = ft.toString()
                                                inchesInput = inch.toString()
                                            }
                                        } else {
                                            val ft = feetInput.toIntOrNull()
                                            val inch = inchesInput.toDoubleOrNull() ?: 0.0
                                            if (ft != null && ft > 0) {
                                                cmInput = String.format("%.0f", BmiUtils.feetInchesToCm(ft, inch))
                                            }
                                        }
                                        heightUnit = newUnit
                                        viewModel.clearError()
                                    }
                                }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        if (heightUnit == HeightUnit.CM) {
                            OutlinedTextField(
                                value = cmInput,
                                onValueChange = { cmInput = it; viewModel.clearError() },
                                label = { Text("Height (cm)") },
                                placeholder = { Text("e.g. 175") },
                                suffix = { Text("cm", color = FitOrange, fontWeight = FontWeight.Bold) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = metricFieldColors(FitOrange),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = feetInput,
                                    onValueChange = { feetInput = it; viewModel.clearError() },
                                    label = { Text("Feet") },
                                    placeholder = { Text("5") },
                                    suffix = { Text("ft", color = FitOrange, fontWeight = FontWeight.Bold) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = metricFieldColors(FitOrange),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = inchesInput,
                                    onValueChange = { inchesInput = it; viewModel.clearError() },
                                    label = { Text("Inches") },
                                    placeholder = { Text("9") },
                                    suffix = { Text("in", color = FitOrange, fontWeight = FontWeight.Bold) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = metricFieldColors(FitOrange),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Live Gender-Aware BMI Result Card
                    AnimatedVisibility(
                        visible = liveBmi != null && currentHeightCm != null,
                        enter = expandVertically() + fadeIn()
                    ) {
                        if (liveBmi != null && currentHeightCm != null) {
                            BmiResultCard(
                                bmi = liveBmi,
                                heightCm = currentHeightCm,
                                gender = gender,
                                age = state.profile?.age,
                                weightUnit = weightUnit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    state.error?.let { err ->
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = err,
                            color = FitRed,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FitRed.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    if (state.isSaving) {
                        CircularProgressIndicator(color = FitGreen, modifier = Modifier.size(32.dp))
                    } else {
                        FitPrimaryButton(
                            text = "Save & Continue",
                            containerColor = FitGreen,
                            contentColor = Color.Black,
                            onClick = {
                                viewModel.saveMetrics(
                                    gender = gender,
                                    weightKg = currentWeightKg ?: -1.0,
                                    heightCm = currentHeightCm ?: -1.0,
                                    onComplete = onSaved
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "chandr1c",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun GenderSelectionStep(
    selected: Gender?,
    onSelect: (Gender) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FitPillBadge(text = "STEP 1 OF 2", color = FitGreen)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Select Your Gender",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "We use this with your height, weight, and age to evaluate your Body Mass Index and estimated body fat range.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(30.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GenderChoiceCard(
                label = "Male",
                subtitle = "Healthy BMI 18.5–24.9",
                icon = Icons.Rounded.Male,
                accent = FitGreen,
                selected = selected == Gender.MALE,
                onClick = { onSelect(Gender.MALE) },
                modifier = Modifier.weight(1f)
            )
            GenderChoiceCard(
                label = "Female",
                subtitle = "Healthy BMI 18.5–24.0",
                icon = Icons.Rounded.Female,
                accent = FitOrange,
                selected = selected == Gender.FEMALE,
                onClick = { onSelect(Gender.FEMALE) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(28.dp))

        FitPrimaryButton(
            text = if (selected != null) "Continue as ${selected.label}" else "Select Gender to Continue",
            containerColor = if (selected != null) FitGreen else MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = if (selected != null) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = { if (selected != null) onContinue() },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(28.dp))
        Text(
            text = "chandr1c",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 2.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GenderChoiceCard(
    label: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 28.dp, horizontal = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(if (selected) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BmiResultCard(
    bmi: Double,
    heightCm: Double,
    gender: Gender? = null,
    age: Int? = null,
    weightUnit: WeightUnit = WeightUnit.KG,
    modifier: Modifier = Modifier
) {
    val assessment = BmiUtils.evaluateForGender(bmi = bmi, gender = gender, age = age)
    val accent = bmiCategoryColor(assessment.category)
    val (minKg, maxKg) = BmiUtils.healthyWeightRangeKg(heightCm, gender)
    val rangeText = "${BmiUtils.formatWeight(minKg, weightUnit)} – ${BmiUtils.formatWeight(maxKg, weightUnit)}"

    FitCard(
        modifier = modifier,
        containerColor = accent.copy(alpha = 0.10f),
        borderColor = accent.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (gender != null) "BODY MASS INDEX • ${gender.label.uppercase()}" else "BODY MASS INDEX",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format("%.1f", bmi),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            FitPillBadge(text = assessment.verdictBadge, color = accent)
        }

        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = if (assessment.isGood) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = assessment.verdictText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }

        Spacer(Modifier.height(12.dp))
        BmiScaleBar(bmi = bmi, indicatorColor = accent)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("<18.5", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = BmiBlue, maxLines = 1, softWrap = false)
            Text(if (gender == Gender.FEMALE) "18.5–24.0" else "18.5–24.9", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = FitGreen, maxLines = 1, softWrap = false)
            Text(if (gender == Gender.FEMALE) "24.1–29.9" else "25–29.9", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = FitOrange, maxLines = 1, softWrap = false)
            Text("30+", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = FitRed, maxLines = 1, softWrap = false)
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Healthy range${if (gender != null) " (${gender.label})" else ""}: $rangeText",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        assessment.estimatedBodyFatPercent?.let { bf ->
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Est. Body Fat: ${String.format("%.1f", bf)}% (adjusted for ${gender?.label} & age $age)",
                style = MaterialTheme.typography.labelMedium,
                color = FitOrange
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = assessment.advice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun BmiScaleBar(bmi: Double, indicatorColor: Color, modifier: Modifier = Modifier) {
    val fraction = BmiUtils.gaugeFraction(bmi)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        ) {
            Box(Modifier.weight(3.5f).fillMaxHeight().background(BmiBlue))
            Box(Modifier.weight(6.5f).fillMaxHeight().background(FitGreen))
            Box(Modifier.weight(5.0f).fillMaxHeight().background(FitOrange))
            Box(Modifier.weight(8.0f).fillMaxHeight().background(FitRed))
        }
        val markerOffset = (maxWidth - 14.dp) * fraction
        Box(
            modifier = Modifier
                .offset(x = markerOffset)
                .size(14.dp)
                .clip(CircleShape)
                .background(Color.White)
                .padding(2.5.dp)
                .clip(CircleShape)
                .background(indicatorColor)
        )
    }
}

@Composable
internal fun UnitToggleRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) FitGreen else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun metricFieldColors(accent: Color = FitGreen) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    focusedLabelColor = accent,
    cursorColor = accent
)
