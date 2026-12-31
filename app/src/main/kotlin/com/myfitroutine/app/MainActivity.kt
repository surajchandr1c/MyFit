package com.myfitroutine.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.myfitroutine.core.common.TimeUtils
import com.myfitroutine.core.designsystem.components.FitCard
import com.myfitroutine.core.designsystem.components.FitPillBadge
import com.myfitroutine.core.designsystem.components.FitPrimaryButton
import com.myfitroutine.core.designsystem.theme.FitAmber
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import com.myfitroutine.core.designsystem.theme.MyFitRoutineTheme
import com.myfitroutine.data.alarm.AlarmScheduler
import com.myfitroutine.data.timer.BoxingTimerEngine
import com.myfitroutine.data.timer.TimerForegroundService
import com.myfitroutine.data.timer.WorkoutTimerEngine
import com.myfitroutine.data.update.AppUpdateManager
import com.myfitroutine.domain.model.AppUpdateState
import com.myfitroutine.domain.model.BoxingPhase
import com.myfitroutine.domain.model.BoxingTimerState
import com.myfitroutine.domain.model.WorkoutTimerPhase
import com.myfitroutine.domain.model.WorkoutTimerState
import com.myfitroutine.domain.repository.AuthRepository
import com.myfitroutine.domain.repository.SettingsRepository
import com.myfitroutine.domain.repository.UpdateRepository
import com.myfitroutine.feature.alarms.AlarmsScreen
import com.myfitroutine.feature.boxing.BoxingScreen
import com.myfitroutine.feature.dashboard.DashboardScreen
import com.myfitroutine.feature.exercises.ExerciseLibraryScreen
import com.myfitroutine.feature.profile.AuthScreen
import com.myfitroutine.feature.profile.BodyMetricsScreen
import com.myfitroutine.feature.profile.ProfileScreen
import com.myfitroutine.feature.progress.ProgressScreen
import com.myfitroutine.feature.timer.WorkoutTimerScreen
import com.myfitroutine.feature.workout.WorkoutScreen
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class Route(val path: String) {
    data object Home : Route("home")
    data object Workout : Route("workout")
    data object Boxing : Route("boxing")
    data object Progress : Route("progress")
    data object Profile : Route("profile")
    data object Exercises : Route("exercises")
    data object Alarms : Route("alarms")
    data object Timer : Route("timer?name={name}&sets={sets}&rest={rest}") {
        fun build(name: String? = null, sets: Int? = null, rest: Int? = null): String {
            val enc = Uri.encode(name ?: "Workout Timer")
            return "timer?name=$enc&sets=${sets ?: 3}&rest=${rest ?: 75}"
        }
    }
}

private data class BottomNavTab(
    val route: Route,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(Route.Home, "Home", Icons.Rounded.Home),
    BottomNavTab(Route.Workout, "Workout", Icons.Rounded.FitnessCenter),
    BottomNavTab(Route.Boxing, "Boxing", Icons.Rounded.SportsMma),
    BottomNavTab(Route.Progress, "Progress", Icons.AutoMirrored.Rounded.TrendingUp),
    BottomNavTab(Route.Profile, "Profile", Icons.Rounded.Person)
)

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    authRepository: AuthRepository,
    private val boxingTimerEngine: BoxingTimerEngine,
    private val workoutTimerEngine: WorkoutTimerEngine,
    private val updateRepository: UpdateRepository
) : ViewModel() {
    val darkMode = settingsRepository.settings.map { it.darkMode }
    val isSignedIn = authRepository.isSignedIn
    val profile = authRepository.observeProfile()
    val boxingState = boxingTimerEngine.state
    val workoutTimerState = workoutTimerEngine.state
    val updateState = updateRepository.state

    fun toggleBoxingPause() {
        if (boxingState.value.isRunning) boxingTimerEngine.pause()
        else boxingTimerEngine.startOrResume()
    }

    fun stopBoxing() = boxingTimerEngine.restart()

    fun toggleWorkoutTimerPause() {
        if (workoutTimerState.value.isRunning) workoutTimerEngine.pause()
        else workoutTimerEngine.startOrResume()
    }

    fun stopWorkoutTimer() = workoutTimerEngine.restart()

    fun checkForUpdates() {
        viewModelScope.launch { updateRepository.checkForUpdates(notifyIfNew = false) }
    }

    fun markUpdatesSeen() {
        viewModelScope.launch { updateRepository.markUpdatesSeen() }
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var launchWorkoutDay = mutableStateOf<Int?>(null)
    private var launchTimerRoute = mutableStateOf<String?>(null)
    private var openUpdatesFromNotif = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readLaunchIntents(intent)

        setContent {
            val vm: MainViewModel = hiltViewModel()
            val darkTheme by vm.darkMode.collectAsStateWithLifecycle(initialValue = true)
            val isSignedIn by vm.isSignedIn.collectAsStateWithLifecycle(initialValue = false)
            val profile by vm.profile.collectAsStateWithLifecycle(initialValue = null)
            var showSplash by remember { mutableStateOf(true) }
            val openDay by launchWorkoutDay
            val openTimerRoute by launchTimerRoute
            val openUpdates by openUpdatesFromNotif
            val view = LocalView.current

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }

            val needsBodyMetrics = profile != null &&
                (profile!!.heightCm == null || profile!!.heightCm!! <= 0.0 ||
                    profile!!.weightKg == null || profile!!.weightKg!! <= 0.0)

            MyFitRoutineTheme(darkTheme = darkTheme) {
                val screenKey = when {
                    showSplash -> "splash"
                    !isSignedIn -> "auth"
                    needsBodyMetrics -> "metrics"
                    else -> "main"
                }
                AnimatedContent(
                    targetState = screenKey,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(550)) +
                            slideInVertically(animationSpec = tween(550)) { it / 14 }) togetherWith
                            fadeOut(animationSpec = tween(380))
                    },
                    label = "app_launch_transition"
                ) { target ->
                    when (target) {
                        "splash" -> MyFitSplashScreen(onFinished = { showSplash = false })
                        "auth" -> AuthScreen()
                        "metrics" -> BodyMetricsScreen()
                        else -> MyFitNavHost(
                            vm = vm,
                            initialAlarmDay = openDay,
                            initialTimerRoute = openTimerRoute,
                            openUpdatesSignal = openUpdates,
                            onConsumeAlarmDay = { launchWorkoutDay.value = null },
                            onConsumeTimerRoute = { launchTimerRoute.value = null },
                            onConsumeOpenUpdates = { openUpdatesFromNotif.value = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readLaunchIntents(intent)
    }

    private fun readLaunchIntents(intent: Intent?) {
        val day = intent?.getIntExtra(AlarmScheduler.EXTRA_OPEN_WORKOUT_DAY, -1) ?: -1
        if (day in 1..7) {
            launchWorkoutDay.value = day
        }
        val route = intent?.getStringExtra(TimerForegroundService.EXTRA_OPEN_ROUTE)
        if (!route.isNullOrBlank()) {
            launchTimerRoute.value = route
        }
        if (intent?.getBooleanExtra(AppUpdateManager.EXTRA_OPEN_UPDATES, false) == true) {
            openUpdatesFromNotif.value = true
        }
    }
}

@Composable
private fun MyFitNavHost(
    vm: MainViewModel,
    initialAlarmDay: Int?,
    initialTimerRoute: String?,
    openUpdatesSignal: Boolean,
    onConsumeAlarmDay: () -> Unit,
    onConsumeTimerRoute: () -> Unit,
    onConsumeOpenUpdates: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    var pendingWorkoutDay by remember { mutableStateOf<Int?>(null) }
    var showUpdatesDialog by remember { mutableStateOf(false) }

    val boxingState by vm.boxingState.collectAsStateWithLifecycle()
    val workoutState by vm.workoutTimerState.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle(initialValue = AppUpdateState())
    val context = LocalContext.current

    // Prompt for POST_NOTIFICATIONS on Android 13+ so live timers and app update alerts always appear.
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(openUpdatesSignal) {
        if (openUpdatesSignal) {
            showUpdatesDialog = true
            vm.markUpdatesSeen()
            onConsumeOpenUpdates()
        }
    }

    LaunchedEffect(initialAlarmDay) {
        if (initialAlarmDay != null) {
            pendingWorkoutDay = initialAlarmDay
            navController.navigate(Route.Workout.path) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeAlarmDay()
        }
    }

    LaunchedEffect(initialTimerRoute) {
        if (initialTimerRoute == TimerForegroundService.ROUTE_BOXING) {
            navController.navigate(Route.Boxing.path) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeTimerRoute()
        } else if (initialTimerRoute == TimerForegroundService.ROUTE_TIMER) {
            navController.navigate(Route.Timer.build()) { launchSingleTop = true }
            onConsumeTimerRoute()
        }
    }

    val showBottomBar = currentRoute in bottomTabs.map { it.route.path }
    val showBoxingBanner = boxingState.phase != BoxingPhase.IDLE &&
        boxingState.phase != BoxingPhase.COMPLETED &&
        currentRoute != Route.Boxing.path
    val showWorkoutBanner = workoutState.phase != WorkoutTimerPhase.IDLE &&
        workoutState.phase != WorkoutTimerPhase.COMPLETED &&
        currentRoute?.startsWith("timer") != true

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route.path
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route.path) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = {
                                    Text(
                                        tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = FitGreen,
                                    selectedTextColor = FitGreen,
                                    indicatorColor = FitGreen.copy(alpha = 0.14f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
                Text(
                    text = "chandr1c",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (showBottomBar) 0.dp else 4.dp, bottom = 4.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            // Live Boxing Timer Banner
            AnimatedVisibility(
                visible = showBoxingBanner,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                BoxingTopTimerBanner(
                    state = boxingState,
                    onClick = {
                        navController.navigate(Route.Boxing.path) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onTogglePause = vm::toggleBoxingPause,
                    onStop = vm::stopBoxing
                )
            }

            // Live Workout / Rest Timer Banner
            AnimatedVisibility(
                visible = showWorkoutBanner,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                WorkoutTopTimerBanner(
                    state = workoutState,
                    onClick = {
                        navController.navigate(
                            Route.Timer.build(
                                workoutState.exerciseName,
                                workoutState.totalSets,
                                workoutState.restDurationSeconds
                            )
                        ) { launchSingleTop = true }
                    },
                    onTogglePause = vm::toggleWorkoutTimerPause,
                    onStop = vm::stopWorkoutTimer
                )
            }

            // New App Update Banner when a higher version is released
            AnimatedVisibility(
                visible = updateState.hasUpdateAvailable && currentRoute == Route.Home.path,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val rel = updateState.latestRelease
                if (rel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FitGreen.copy(alpha = 0.14f))
                            .border(1.dp, FitGreen.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable {
                                showUpdatesDialog = true
                                vm.markUpdatesSeen()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = FitGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update v${rel.versionName} Available",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = FitGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Tap to see new features, bug fixes & update",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        FitPillBadge("UPDATE", color = FitOrange)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                NavHost(
                    navController = navController,
                    startDestination = Route.Home.path,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() }
                ) {
                    composable(Route.Home.path) {
                        DashboardScreen(
                            onOpenWorkoutDay = { day ->
                                pendingWorkoutDay = day
                                navController.navigate(Route.Workout.path) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenBoxing = {
                                navController.navigate(Route.Boxing.path) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenTimer = { navController.navigate(Route.Timer.build()) },
                            onOpenAlarms = { navController.navigate(Route.Alarms.path) },
                            onOpenExercises = { navController.navigate(Route.Exercises.path) },
                            onOpenProgress = {
                                navController.navigate(Route.Progress.path) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenUpdates = {
                                showUpdatesDialog = true
                                vm.markUpdatesSeen()
                                vm.checkForUpdates()
                            },
                            hasUnreadUpdates = updateState.hasUnreadNotification
                        )
                    }

                    composable(Route.Workout.path) {
                        WorkoutScreen(
                            initialDayOfWeek = pendingWorkoutDay,
                            onLaunchTimerForExercise = { name, sets, rest ->
                                navController.navigate(Route.Timer.build(name, sets, rest))
                            },
                            onOpenExerciseLibrary = {
                                navController.navigate(Route.Exercises.path)
                            }
                        )
                    }

                    composable(Route.Boxing.path) { BoxingScreen() }
                    composable(Route.Progress.path) { ProgressScreen() }
                    composable(Route.Profile.path) {
                        ProfileScreen(onOpenAlarms = { navController.navigate(Route.Alarms.path) })
                    }
                    composable(Route.Exercises.path) {
                        ExerciseLibraryScreen(onBack = { navController.popBackStack() })
                    }
                    composable(Route.Alarms.path) {
                        AlarmsScreen(onBack = { navController.popBackStack() })
                    }
                    composable(Route.Timer.path) { entry ->
                        val name = entry.arguments?.getString("name")
                        val sets = entry.arguments?.getString("sets")?.toIntOrNull()
                        val rest = entry.arguments?.getString("rest")?.toIntOrNull()
                        WorkoutTimerScreen(
                            exerciseName = name,
                            totalSets = sets,
                            restSeconds = rest,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showUpdatesDialog) {
        UpdatesCenterDialog(
            state = updateState,
            onDismiss = { showUpdatesDialog = false },
            onCheckNow = vm::checkForUpdates,
            onDownloadUpdate = { url ->
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }
            }
        )
    }
}

@Composable
private fun UpdatesCenterDialog(
    state: AppUpdateState,
    onDismiss: () -> Unit,
    onCheckNow: () -> Unit,
    onDownloadUpdate: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = FitGreen)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Updates & What's New",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (state.isChecking) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = FitGreen, strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = onCheckNow, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Check for updates", tint = FitOrange)
                    }
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Installed Version: v${state.currentVersionName} (build ${state.currentVersionCode})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val latest = state.latestRelease
                if (state.hasUpdateAvailable && latest != null) {
                    FitCard(
                        containerColor = FitGreen.copy(alpha = 0.12f),
                        borderColor = FitGreen.copy(alpha = 0.45f)
                    ) {
                        FitPillBadge("NEW UPDATE • v${latest.versionName}", color = FitGreen)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = latest.releaseNotes.ifBlank { "New features and bug fixes available." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        FitPrimaryButton(
                            text = "Update Now",
                            icon = Icons.Rounded.Download,
                            containerColor = FitGreen,
                            contentColor = Color.Black,
                            onClick = { onDownloadUpdate(latest.downloadUrl) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    FitCard {
                        Text(
                            text = "You're up to date!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = FitGreen
                        )
                        Text(
                            text = state.lastError
                                ?: "You'll receive a notification automatically whenever new features or bug fixes are published.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.notifications.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Messages & Announcements", style = MaterialTheme.typography.labelLarge, color = FitGreen)
                    state.notifications.forEach { msg ->
                        FitCard(
                            containerColor = if (msg.targetType == "selected") FitOrange.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            borderColor = (if (msg.targetType == "selected") FitOrange else FitGreen).copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FitPillBadge(
                                    text = if (msg.targetType == "selected") "FOR YOU" else msg.category.uppercase(),
                                    color = if (msg.targetType == "selected") FitOrange else FitGreen,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = msg.createdAt?.take(10) ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(msg.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = msg.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (state.releaseHistory.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Release History", style = MaterialTheme.typography.labelLarge, color = FitOrange)
                    state.releaseHistory.forEach { rel ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("v${rel.versionName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(rel.publishedAt?.take(10) ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            }
                            Text(
                                text = rel.releaseNotes.ifBlank { "Bug fixes and improvements." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = FitGreen) }
        }
    )
}

@Composable
private fun BoxingTopTimerBanner(
    state: BoxingTimerState,
    onClick: () -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    val accent = when (state.phase) {
        BoxingPhase.ROUND -> FitGreen
        BoxingPhase.REST -> FitOrange
        BoxingPhase.PREP -> FitAmber
        else -> FitOrange
    }
    val label = when (state.phase) {
        BoxingPhase.PREP -> "Boxing Prep"
        BoxingPhase.ROUND -> "Boxing Round ${state.currentRound}/${state.config.rounds}"
        BoxingPhase.REST -> "Boxing Rest (R${state.currentRound})"
        else -> "Boxing Timer"
    }
    ActiveTimerBanner(
        icon = Icons.Rounded.SportsMma,
        label = if (state.isRunning) label else "$label • Paused",
        timeText = TimeUtils.formatMillis(state.remainingMillis),
        accent = accent,
        isRunning = state.isRunning,
        onClick = onClick,
        onTogglePause = onTogglePause,
        onStop = onStop
    )
}

@Composable
private fun WorkoutTopTimerBanner(
    state: WorkoutTimerState,
    onClick: () -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    val accent = if (state.phase == WorkoutTimerPhase.REST) FitOrange else FitGreen
    val phaseText = if (state.phase == WorkoutTimerPhase.REST) "Rest" else state.exerciseName
    val label = "$phaseText • Set ${state.currentSet}/${state.totalSets}"
    ActiveTimerBanner(
        icon = Icons.Rounded.Timer,
        label = if (state.isRunning) label else "$label • Paused",
        timeText = TimeUtils.formatMillis(state.remainingMillis),
        accent = accent,
        isRunning = state.isRunning,
        onClick = onClick,
        onTogglePause = onTogglePause,
        onStop = onStop
    )
}

@Composable
private fun ActiveTimerBanner(
    icon: ImageVector,
    label: String,
    timeText: String,
    accent: Color,
    isRunning: Boolean,
    onClick: () -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onTogglePause, modifier = Modifier.size(38.dp)) {
                Icon(
                    if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isRunning) "Pause timer" else "Resume timer",
                    tint = accent
                )
            }
            IconButton(onClick = onStop, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Stop timer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
