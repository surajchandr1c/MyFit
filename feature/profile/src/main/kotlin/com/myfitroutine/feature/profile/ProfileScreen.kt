package com.myfitroutine.feature.profile

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.myfitroutine.core.common.AppConstants
import com.myfitroutine.core.common.AppResult
import com.myfitroutine.core.common.BmiUtils
import com.myfitroutine.core.common.Gender
import com.myfitroutine.core.common.HeightUnit
import com.myfitroutine.core.common.WeightUnit
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.components.FitPrimaryButton
import com.myfitroutine.core.designsystem.components.FitSectionHeader
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.core.designsystem.theme.FitRed
import com.myfitroutine.data.sound.SoundManager
import com.myfitroutine.domain.model.AppSettings
import com.myfitroutine.domain.model.SoundCue
import com.myfitroutine.domain.model.SoundSettings
import com.myfitroutine.domain.model.UserProfile
import com.myfitroutine.domain.repository.AuthRepository
import com.myfitroutine.domain.repository.ProgressRepository
import com.myfitroutine.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

data class ProfileUiState(
    val profile: UserProfile? = null,
    val settings: AppSettings = AppSettings(),
    val message: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val progressRepository: ProgressRepository,
    private val settingsRepository: SettingsRepository,
    private val soundManager: SoundManager
) : ViewModel() {

    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.observeProfile(),
        settingsRepository.settings,
        message
    ) { profile, settings, msg ->
        ProfileUiState(
            profile = profile,
            settings = settings,
            message = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState())

    fun signIn(email: String, pass: String) = viewModelScope.launch {
        when (val r = authRepository.signIn(email, pass)) {
            is AppResult.Success -> message.value = "Signed in as ${r.data.displayName}"
            is AppResult.Error -> message.value = r.message
        }
    }

    fun signUp(email: String, pass: String, name: String, age: Int?) = viewModelScope.launch {
        when (val r = authRepository.signUp(email, pass, name, age)) {
            is AppResult.Success -> message.value = "Welcome, ${r.data.displayName}! Default 6-day routine loaded."
            is AppResult.Error -> message.value = r.message
        }
    }

    fun sendPasswordReset(email: String) = viewModelScope.launch {
        when (val r = authRepository.sendPasswordReset(email)) {
            is AppResult.Success -> message.value = "Password reset email sent."
            is AppResult.Error -> message.value = r.message
        }
    }

    fun signOut() = viewModelScope.launch {
        authRepository.signOut()
        message.value = "Logged out. Your workout data is safely saved."
    }

    fun updateProfile(profile: UserProfile, logWeightChange: Boolean = false) = viewModelScope.launch {
        val rounded = profile.copy(
            heightCm = profile.heightCm?.let { (it * 10.0).roundToInt() / 10.0 },
            weightKg = profile.weightKg?.let { (it * 10.0).roundToInt() / 10.0 }
        )
        authRepository.updateProfile(rounded)
        if (logWeightChange && rounded.weightKg != null && rounded.weightKg!! >= 20.0) {
            progressRepository.logBodyWeight(rounded.weightKg!!, note = "Profile check-in")
        }
        message.value = "Profile & body metrics saved."
    }

    fun deleteAccount() = viewModelScope.launch {
        authRepository.deleteAccountAndData()
        message.value = "Account and local data deleted."
    }

    fun setDarkMode(enabled: Boolean) = viewModelScope.launch { settingsRepository.updateDarkMode(enabled) }
    fun setDefaultRest(sec: Int) = viewModelScope.launch { settingsRepository.updateDefaultRestSeconds(sec) }
    fun updateSound(s: SoundSettings) = viewModelScope.launch { settingsRepository.updateSoundSettings(s) }
    fun testSound(cue: SoundCue) = soundManager.playCue(cue, forcePlay = true)
    fun toggleBackgroundPreview(playing: Boolean) = soundManager.setBackgroundBeatPlaying(playing)
    fun clearMessage() { message.value = null }
}

@Composable
fun ProfileScreen(
    onOpenAlarms: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val context = LocalContext.current
    val profile = state.profile
    val sound = state.settings.soundSettings

    var showAuthDialog by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingCustomCue by remember { mutableStateOf<SoundCue?>(null) }

    val customAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val cue = pendingCustomCue
        if (uri != null && cue != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.updateSound(sound.copy(customCueUris = sound.customCueUris + (cue.key to uri.toString())))
        }
        pendingCustomCue = null
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHost.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("ACCOUNT & SETTINGS", style = MaterialTheme.typography.labelSmall, color = FitGreen, fontWeight = FontWeight.Bold)
                    Text("Profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            }

            // Profile card
            item {
                FitCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(62.dp).clip(CircleShape).background(FitGreen.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = FitGreen, modifier = Modifier.size(48.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile?.displayName ?: "Athlete", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(profile?.email ?: "guest@local.myfit", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FitPillBadge(
                                        text = if (profile?.isGuest != false) "GUEST MODE" else "ACCOUNT",
                                        color = if (profile?.isGuest != false) FitOrange else FitGreen
                                    )
                                }
                                item {
                                    FitPillBadge(text = profile?.experienceLevel ?: "Intermediate", color = FitGreen)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val heightText = profile?.heightCm?.let {
                        "${BmiUtils.formatHeight(it, HeightUnit.CM)} (${BmiUtils.formatHeight(it, HeightUnit.FT_IN)})"
                    } ?: "—"
                    val weightText = profile?.weightKg?.let {
                        "${BmiUtils.formatWeight(it, WeightUnit.KG)} (${BmiUtils.formatWeight(it, WeightUnit.LBS)})"
                    } ?: "—"
                    Text(
                        text = "Goal: ${profile?.fitnessGoal ?: "Muscle Building"} • Age: ${profile?.age ?: "—"} • Gender: ${Gender.fromKey(profile?.gender)?.label ?: "—"}\nHeight: $heightText\nWeight: $weightText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showEditProfile = true }, modifier = Modifier.weight(1f)) {
                            Text("Edit Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (profile?.isGuest != false) {
                            FitPrimaryButton(text = "Sign In / Register", onClick = { showAuthDialog = true }, modifier = Modifier.weight(1.2f))
                        } else {
                            OutlinedButton(onClick = viewModel::signOut, modifier = Modifier.weight(1f)) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Log Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // BMI Summary Card
            item {
                val h = profile?.heightCm
                val w = profile?.weightKg
                val bmi = BmiUtils.calculateBmi(w, h)
                if (bmi != null && h != null) {
                    BmiResultCard(
                        bmi = bmi,
                        heightCm = h,
                        gender = Gender.fromKey(profile?.gender),
                        age = profile?.age
                    )
                } else {
                    FitCard(onClick = { showEditProfile = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Straighten, contentDescription = null, tint = FitGreen)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Add Weight & Height", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Calculate your Body Mass Index (BMI) in kg/lbs & cm/ft-in", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Add →", color = FitGreen, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Quick link to Smart Alarms
            item {
                FitCard(onClick = onOpenAlarms) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = FitOrange)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Smart Workout Alarms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Daily reminders, sounds, snooze & rest day", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Manage →", color = FitOrange, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                    }
                }
            }

            // Appearance & Defaults
            item {
                FitSectionHeader(title = "Preferences")
                Spacer(Modifier.height(8.dp))
                FitCard {
                    SettingSwitch("Dark Theme", Icons.Rounded.DarkMode, state.settings.darkMode, viewModel::setDarkMode)
                    Spacer(Modifier.height(10.dp))
                    Text("Default Rest Duration: ${state.settings.defaultRestSeconds}s", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = state.settings.defaultRestSeconds.toFloat(),
                        onValueChange = { viewModel.setDefaultRest(it.toInt()) },
                        valueRange = 30f..180f
                    )
                }
            }

            // Complete Sound Management System
            item {
                FitSectionHeader(title = "Sound System")
                Spacer(Modifier.height(8.dp))
                FitCard {
                    SettingSwitch("Sound Effects", Icons.AutoMirrored.Rounded.VolumeUp, sound.soundEnabled) {
                        viewModel.updateSound(sound.copy(soundEnabled = it))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Master Volume: ${(sound.masterVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = sound.masterVolume,
                        onValueChange = { viewModel.updateSound(sound.copy(masterVolume = it)) },
                        valueRange = 0f..1f
                    )
                    SettingSwitch("Vibration Feedback", Icons.Rounded.Alarm, sound.vibrationEnabled) {
                        viewModel.updateSound(sound.copy(vibrationEnabled = it))
                    }
                    SettingSwitch("Background Workout Beat", Icons.Rounded.PlayArrow, sound.backgroundMusicEnabled) {
                        viewModel.updateSound(sound.copy(backgroundMusicEnabled = it))
                        viewModel.toggleBackgroundPreview(it)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Individual Sounds & Custom Audio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    SoundCue.entries.forEach { cue ->
                        val enabled = !sound.disabledCues.contains(cue.key)
                        val hasCustom = sound.customCueUris.containsKey(cue.key)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cue.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (hasCustom) Text("Custom file selected", style = MaterialTheme.typography.labelSmall, color = FitOrange, maxLines = 1)
                            }
                            Spacer(Modifier.width(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.testSound(cue) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Test ${cue.label}", tint = FitGreen, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    pendingCustomCue = cue
                                    customAudioLauncher.launch(arrayOf("audio/*"))
                                }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = "Pick custom audio", tint = FitOrange, modifier = Modifier.size(18.dp))
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { on ->
                                        val next = if (on) sound.disabledCues - cue.key else sound.disabledCues + cue.key
                                        viewModel.updateSound(sound.copy(disabledCues = next))
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = FitGreen)
                                )
                            }
                        }
                    }
                }
            }

            // Privacy & Data Deletion (Cloud Backup & Sync section removed per request; user data & progress stay saved)
            item {
                FitCard {
                    Text("Privacy & Account Data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "MyFit v${AppConstants.APP_VERSION} • All workouts, body metrics, weights, and progress are saved securely to your account. You can permanently delete your account and all stored data anytime.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = FitRed)
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Account & All Data", color = FitRed, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        SnackbarHost(hostState = snackbarHost, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    if (showAuthDialog) {
        AuthDialog(
            onDismiss = { showAuthDialog = false },
            onSignIn = { e, p -> viewModel.signIn(e, p); showAuthDialog = false },
            onSignUp = { e, p, n, age -> viewModel.signUp(e, p, n, age); showAuthDialog = false },
            onReset = { e -> viewModel.sendPasswordReset(e) }
        )
    }

    if (showEditProfile && profile != null) {
        EditProfileDialog(
            initial = profile,
            onDismiss = { showEditProfile = false },
            onSave = { updated, weightChanged ->
                viewModel.updateProfile(updated, logWeightChange = weightChanged)
                showEditProfile = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account & Data?") },
            text = { Text("This permanently deletes your workouts, exercise history, custom exercises, weight logs, and alarm settings for this account.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAccount()
                    showDeleteConfirm = false
                }) { Text("Delete Forever", color = FitRed) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = FitGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = FitGreen))
    }
}

@Composable
private fun AuthDialog(
    onDismiss: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String, Int?) -> Unit,
    onReset: (String) -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isRegister) "Create Account" else "Sign In") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isRegister, onClick = { isRegister = false }, label = { Text("Login") })
                    FilterChip(selected = isRegister, onClick = { isRegister = true }, label = { Text("Register") })
                }
                if (isRegister) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Password (6+ chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!isRegister) {
                    TextButton(onClick = { onReset(email) }) { Text("Forgot Password?", color = FitOrange) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (isRegister) onSignUp(email, pass, name, ageText.toIntOrNull()) else onSignIn(email, pass)
            }) { Text(if (isRegister) "Register" else "Sign In", color = FitGreen) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditProfileDialog(
    initial: UserProfile,
    onDismiss: () -> Unit,
    onSave: (UserProfile, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial.displayName) }
    var age by remember { mutableStateOf(initial.age?.toString() ?: "") }
    var gender by remember { mutableStateOf(Gender.fromKey(initial.gender)) }

    var weightUnit by remember { mutableStateOf(WeightUnit.KG) }
    var weightInput by remember { mutableStateOf(initial.weightKg?.let { String.format("%.1f", it) } ?: "") }

    var heightUnit by remember { mutableStateOf(HeightUnit.CM) }
    var cmInput by remember { mutableStateOf(initial.heightCm?.let { String.format("%.0f", it) } ?: "") }
    var feetInput by remember {
        mutableStateOf(initial.heightCm?.let { BmiUtils.cmToFeetInches(it).first.toString() } ?: "")
    }
    var inchesInput by remember {
        mutableStateOf(initial.heightCm?.let { BmiUtils.cmToFeetInches(it).second.toString() } ?: "")
    }

    var goal by remember { mutableStateOf(initial.fitnessGoal) }
    var level by remember { mutableStateOf(initial.experienceLevel) }

    val parsedWeightKg = weightInput.toDoubleOrNull()?.let {
        if (weightUnit == WeightUnit.KG) it else BmiUtils.lbsToKg(it)
    }
    val parsedHeightCm = if (heightUnit == HeightUnit.CM) {
        cmInput.toDoubleOrNull()
    } else {
        val ft = feetInput.toIntOrNull()
        val inch = inchesInput.toDoubleOrNull() ?: 0.0
        if (ft != null && ft >= 0 && inch in 0.0..11.9) BmiUtils.feetInchesToCm(ft, inch) else null
    }
    val liveBmi = BmiUtils.calculateBmi(parsedWeightKg, parsedHeightCm)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile & Body Metrics") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())

                // Gender selector
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Gender", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Gender.entries) { g ->
                            FilterChip(
                                selected = gender == g,
                                onClick = { gender = g },
                                label = { Text(g.label, maxLines = 1) }
                            )
                        }
                    }
                }

                // Weight with kg / lbs toggle
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Weight", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    UnitToggleRow(
                        options = listOf(WeightUnit.KG.label, WeightUnit.LBS.label),
                        selectedIndex = if (weightUnit == WeightUnit.KG) 0 else 1,
                        onSelect = { idx ->
                            val next = if (idx == 0) WeightUnit.KG else WeightUnit.LBS
                            if (next != weightUnit) {
                                weightInput.toDoubleOrNull()?.let { v ->
                                    if (v > 0) weightInput = String.format("%.1f", if (next == WeightUnit.LBS) BmiUtils.kgToLbs(v) else BmiUtils.lbsToKg(v))
                                }
                                weightUnit = next
                            }
                        }
                    )
                }
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = it },
                    label = { Text(if (weightUnit == WeightUnit.KG) "Weight (kg)" else "Weight (lbs)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Height with cm / ft-in toggle
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Height", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    UnitToggleRow(
                        options = listOf(HeightUnit.CM.label, HeightUnit.FT_IN.label),
                        selectedIndex = if (heightUnit == HeightUnit.CM) 0 else 1,
                        onSelect = { idx ->
                            val next = if (idx == 0) HeightUnit.CM else HeightUnit.FT_IN
                            if (next != heightUnit) {
                                if (next == HeightUnit.FT_IN) {
                                    cmInput.toDoubleOrNull()?.let { cm ->
                                        if (cm > 0) {
                                            val (ft, inch) = BmiUtils.cmToFeetInches(cm)
                                            feetInput = ft.toString()
                                            inchesInput = inch.toString()
                                        }
                                    }
                                } else {
                                    val ft = feetInput.toIntOrNull()
                                    val inch = inchesInput.toDoubleOrNull() ?: 0.0
                                    if (ft != null && ft > 0) cmInput = String.format("%.0f", BmiUtils.feetInchesToCm(ft, inch))
                                }
                                heightUnit = next
                            }
                        }
                    )
                }
                if (heightUnit == HeightUnit.CM) {
                    OutlinedTextField(
                        value = cmInput,
                        onValueChange = { cmInput = it },
                        label = { Text("Height (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = feetInput, onValueChange = { feetInput = it }, label = { Text("ft") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = inchesInput, onValueChange = { inchesInput = it }, label = { Text("in") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                }

                if (liveBmi != null) {
                    val eval = BmiUtils.evaluateForGender(liveBmi, gender, age.toIntOrNull())
                    Text(
                        text = "Live BMI: ${String.format("%.1f", liveBmi)} • ${eval.verdictBadge} (${eval.category.label})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = bmiCategoryColor(eval.category)
                    )
                }

                Text("Fitness Goal", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Muscle Building", "Fat Loss", "Strength")) { g ->
                        FilterChip(selected = goal == g, onClick = { goal = g }, label = { Text(g.substringBefore(" "), maxLines = 1) })
                    }
                }
                Text("Experience", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Beginner", "Intermediate", "Advanced")) { l ->
                        FilterChip(selected = level == l, onClick = { level = l }, label = { Text(l, maxLines = 1) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val weightChanged = parsedWeightKg != null && parsedWeightKg != initial.weightKg
                onSave(
                    initial.copy(
                        displayName = name.trim().ifEmpty { initial.displayName },
                        age = age.toIntOrNull(),
                        gender = gender?.key ?: initial.gender,
                        heightCm = parsedHeightCm ?: initial.heightCm,
                        weightKg = parsedWeightKg ?: initial.weightKg,
                        fitnessGoal = goal,
                        experienceLevel = level
                    ),
                    weightChanged
                )
            }) { Text("Save", color = FitGreen) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
