package com.myfitroutine.feature.alarms

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.core.designsystem.theme.FitOrangeContainer
import com.myfitroutine.data.alarm.AlarmScheduler
import com.myfitroutine.data.sound.SoundManager
import com.myfitroutine.domain.model.AlarmConfig
import com.myfitroutine.domain.model.SoundCue
import com.myfitroutine.domain.repository.AlarmRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlarmsViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val alarmScheduler: AlarmScheduler,
    private val soundManager: SoundManager
) : ViewModel() {

    val alarms: StateFlow<List<AlarmConfig>> = alarmRepository.observeAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val canScheduleExact: Boolean
        get() = alarmScheduler.canScheduleExactAlarms()

    fun toggleAlarm(dayOfWeek: Int, enabled: Boolean) {
        viewModelScope.launch { alarmRepository.toggleAlarm(dayOfWeek, enabled) }
    }

    fun saveAlarm(alarm: AlarmConfig) {
        viewModelScope.launch { alarmRepository.saveAlarm(alarm) }
    }

    fun testSound(soundKey: String) {
        val cue = SoundCue.entries.firstOrNull { it.key == soundKey } ?: SoundCue.ALARM_CLASSIC
        soundManager.playCue(cue, forcePlay = true)
    }
}

@Composable
fun AlarmsScreen(
    onBack: () -> Unit,
    viewModel: AlarmsViewModel = hiltViewModel()
) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editing by remember { mutableStateOf<AlarmConfig?>(null) }

    var hasNotifPerm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPerm = granted
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("SMART REMINDERS", style = MaterialTheme.typography.labelSmall, color = FitOrange, fontWeight = FontWeight.Bold)
                    Text("Workout Alarms", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Permission & reliability honesty banner
        if (!hasNotifPerm || !viewModel.canScheduleExact) {
            item {
                FitCard(containerColor = FitOrangeContainer, borderColor = FitOrange.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = FitOrange, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("System Alarm Permissions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FitOrange)
                            Text(
                                "Some Android manufacturers restrict exact alarms or background delivery under battery saver. Grant permissions below for best reliability; exact timing cannot be guaranteed if the OS suspends the app.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                        Text("Allow Notifications", color = FitGreen)
                                    }
                                }
                                if (!viewModel.canScheduleExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    TextButton(onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                        }
                                    }) {
                                        Text("Enable Exact Alarms", color = FitOrange)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        items(alarms, key = { it.id }) { alarm ->
            FitCard(onClick = { editing = alarm }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = if (alarm.enabled) (if (alarm.isRestReminder) FitOrange else FitGreen) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = TimeUtils.formatTime12h(alarm.hour, alarm.minute),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${TimeUtils.dayName(alarm.dayOfWeek)} • ${alarm.workoutTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                FitPillBadge(
                                    text = if (alarm.isRestReminder) "REST REMINDER" else "WEEKLY REPEAT",
                                    color = if (alarm.isRestReminder) FitOrange else FitGreen
                                )
                                FitPillBadge(text = "SNOOZE ${alarm.snoozeMinutes}m", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Switch(
                        checked = alarm.enabled,
                        onCheckedChange = { viewModel.toggleAlarm(alarm.dayOfWeek, it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = if (alarm.isRestReminder) FitOrange else FitGreen)
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    editing?.let { current ->
        AlarmEditDialog(
            alarm = current,
            onDismiss = { editing = null },
            onTestSound = { key -> viewModel.testSound(key) },
            onSave = { updated ->
                viewModel.saveAlarm(updated)
                editing = null
            }
        )
    }
}

@Composable
private fun AlarmEditDialog(
    alarm: AlarmConfig,
    onDismiss: () -> Unit,
    onTestSound: (String) -> Unit,
    onSave: (AlarmConfig) -> Unit
) {
    val context = LocalContext.current
    var hour by remember { mutableIntStateOf(alarm.hour) }
    var minute by remember { mutableIntStateOf(alarm.minute) }
    var soundKey by remember { mutableStateOf(alarm.soundKey) }
    var customUri by remember { mutableStateOf(alarm.customSoundUri) }
    var vibrate by remember { mutableStateOf(alarm.vibrate) }
    var snooze by remember { mutableIntStateOf(alarm.snoozeMinutes) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            customUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${TimeUtils.dayName(alarm.dayOfWeek)} • ${alarm.workoutTitle}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Time: ${TimeUtils.formatTime12h(hour, minute)}", style = MaterialTheme.typography.headlineMedium, color = FitGreen)
                Text("Hour: $hour", style = MaterialTheme.typography.labelMedium)
                Slider(value = hour.toFloat(), onValueChange = { hour = it.toInt() }, valueRange = 0f..23f)
                Text("Minute: $minute", style = MaterialTheme.typography.labelMedium)
                Slider(value = minute.toFloat(), onValueChange = { minute = it.toInt() }, valueRange = 0f..59f)

                Text("Alarm Sound", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "alarm_classic" to "Classic",
                        "alarm_pulse" to "Pulse",
                        "alarm_bell" to "Bell"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = soundKey == key,
                            onClick = { soundKey = key },
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onTestSound(soundKey) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = FitGreen)
                        Text("Test", color = FitGreen)
                    }
                    TextButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = FitOrange)
                        Text(if (customUri != null) "Custom Set" else "Custom Audio", color = FitOrange)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibrate", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it }, colors = SwitchDefaults.colors(checkedTrackColor = FitGreen))
                }
                Text("Snooze: $snooze min", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 15, 20).forEach { m ->
                        FilterChip(selected = snooze == m, onClick = { snooze = m }, label = { Text("${m}m") })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    alarm.copy(
                        hour = hour,
                        minute = minute,
                        soundKey = soundKey,
                        customSoundUri = customUri,
                        vibrate = vibrate,
                        snoozeMinutes = snooze,
                        enabled = true
                    )
                )
            }) { Text("Save & Schedule", color = FitGreen) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
