package com.myfitroutine.feature.alarms

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

    fun saveAlarmAcrossDays(template: AlarmConfig, selectedDays: Set<Int>) {
        viewModelScope.launch {
            val current = alarms.value
            selectedDays.forEach { day ->
                val target = current.firstOrNull { it.dayOfWeek == day }
                if (target != null) {
                    alarmRepository.saveAlarm(
                        target.copy(
                            hour = template.hour,
                            minute = template.minute,
                            soundKey = template.soundKey,
                            customSoundUri = template.customSoundUri,
                            vibrate = template.vibrate,
                            snoozeMinutes = template.snoozeMinutes,
                            enabled = true
                        )
                    )
                }
            }
        }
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
                Column(modifier = Modifier.weight(1f)) {
                    Text("SMART REMINDERS", style = MaterialTheme.typography.labelSmall, color = FitOrange, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("Workout Alarms", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("System Alarm Permissions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FitOrange)
                            Text(
                                "Some Android manufacturers restrict exact alarms or background delivery under battery saver. Grant permissions below for best reliability; exact timing cannot be guaranteed if the OS suspends the app.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    item {
                                        TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                            Text("Allow Notifications", color = FitGreen, maxLines = 1)
                                        }
                                    }
                                }
                                if (!viewModel.canScheduleExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    item {
                                        TextButton(onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                            }
                                        }) {
                                            Text("Enable Exact Alarms", color = FitOrange, maxLines = 1)
                                        }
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = TimeUtils.formatTime12h(alarm.hour, alarm.minute),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = "${TimeUtils.dayName(alarm.dayOfWeek)} • ${alarm.workoutTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                item {
                                    FitPillBadge(
                                        text = if (alarm.isRestReminder) "REST REMINDER" else "WEEKLY REPEAT",
                                        color = if (alarm.isRestReminder) FitOrange else FitGreen
                                    )
                                }
                                item {
                                    FitPillBadge(text = "SNOOZE ${alarm.snoozeMinutes}m", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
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
            onSave = { updated, selectedDays ->
                if (selectedDays.size <= 1) viewModel.saveAlarm(updated)
                else viewModel.saveAlarmAcrossDays(updated, selectedDays)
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
    onSave: (AlarmConfig, Set<Int>) -> Unit
) {
    val context = LocalContext.current
    var hour by remember { mutableIntStateOf(alarm.hour) }
    var minute by remember { mutableIntStateOf(alarm.minute) }
    var selectedDays by remember { mutableStateOf(setOf(alarm.dayOfWeek)) }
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

    val dayLabels = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .border(1.dp, FitGreen.copy(alpha = 0.25f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Alarm title pill matching reference layout
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FitGreen.copy(alpha = 0.12f))
                        .padding(vertical = 11.dp, horizontal = 14.dp)
                ) {
                    Text(
                        text = "${TimeUtils.dayName(alarm.dayOfWeek)} • ${alarm.workoutTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Select time",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp
                        ),
                        color = FitGreen
                    )
                    FitPillBadge(
                        text = TimeUtils.formatTime12h(hour, minute).substringAfter(" "),
                        color = FitOrange
                    )
                }

                // Dual concentric curved arc dial wheel (drag or tap hours/minutes)
                RadialArcTimePicker(
                    hour = hour,
                    minute = minute,
                    onTimeChange = { h, m ->
                        hour = h
                        minute = m
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Drag or tap either ring to spin",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(14.dp))

                // Repeat day selector row matching reference image
                Text(
                    text = "Repeat",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    dayLabels.forEach { (dayNum, label) ->
                        val active = selectedDays.contains(dayNum)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) FitGreen else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .clickable {
                                    selectedDays = if (active && selectedDays.size > 1) {
                                        selectedDays - dayNum
                                    } else {
                                        selectedDays + dayNum
                                    }
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                color = if (active) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Alarm Sound", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            listOf(
                                "alarm_classic" to "Classic",
                                "alarm_pulse" to "Pulse",
                                "alarm_bell" to "Bell"
                            )
                        ) { (key, label) ->
                            FilterChip(
                                selected = soundKey == key,
                                onClick = { soundKey = key },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            TextButton(onClick = { onTestSound(soundKey) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = FitGreen)
                                Text("Test", color = FitGreen, maxLines = 1)
                            }
                        }
                        item {
                            TextButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = FitOrange)
                                Text(if (customUri != null) "Custom Set" else "Custom Audio", color = FitOrange, maxLines = 1)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vibrate", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = vibrate, onCheckedChange = { vibrate = it }, colors = SwitchDefaults.colors(checkedTrackColor = FitGreen))
                    }
                    Text("Snooze: $snooze min", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(5, 10, 15, 20)) { m ->
                            FilterChip(selected = snooze == m, onClick = { snooze = m }, label = { Text("${m}m", maxLines = 1) })
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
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
                            ),
                            selectedDays
                        )
                    }) {
                        Text(
                            text = if (selectedDays.size > 1) "Save (${selectedDays.size} days)" else "Save & Schedule",
                            color = FitGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
