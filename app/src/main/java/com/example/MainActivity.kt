package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ads.AdPrivacyTransparencyDialog
import com.example.ads.RewardedPerkType
import com.example.data.AlarmEntity
import com.example.missions.MissionRunnerScreen
import com.example.missions.MissionVictoryView
import com.example.ui.AlarmsScreen
import com.example.ui.MissionsScreen
import com.example.ui.MorrowUiState
import com.example.ui.MorrowViewModel
import com.example.ui.OnboardingScreen
import com.example.ui.ProfileScreen
import com.example.ui.RoutineHubScreen
import com.example.ui.components.CurvedAlarmComposerOverlay
import com.example.ui.theme.MorrowTheme

private const val ROUTE_ALARMS = "alarms"
private const val ROUTE_MISSIONS = "missions"
private const val ROUTE_ROUTINE = "routine"
private const val ROUTE_SETTINGS = "settings"

private data class MorrowDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val morrowDestinations = listOf(
    MorrowDestination(ROUTE_ALARMS, R.string.nav_alarms, Icons.Filled.Alarm, Icons.Outlined.Alarm),
    MorrowDestination(ROUTE_MISSIONS, R.string.nav_missions, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    MorrowDestination(ROUTE_ROUTINE, R.string.nav_routine, Icons.Filled.WbSunny, Icons.Outlined.WbSunny),
    MorrowDestination(ROUTE_SETTINGS, R.string.nav_settings, Icons.Filled.Tune, Icons.Outlined.Tune)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MorrowViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (state.profile.darkModePreference) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }

            MorrowTheme(
                darkTheme = darkTheme,
                identityAccentLight = state.identity.accentColor,
                identityAccentDark = state.identity.darkAccentColor,
                highContrast = state.profile.highContrastEnabled
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    MorrowRootContent(
                        state = state,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun MorrowRootContent(
    state: MorrowUiState,
    viewModel: MorrowViewModel
) {
    when {
        state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        state.activePractice != null -> {
            val practice = state.activePractice
            MissionRunnerScreen(
                title = practice.title,
                steps = practice.steps,
                difficulty = practice.difficulty,
                isPractice = true,
                qrTarget = state.qrTarget,
                photoTarget = state.photoTarget,
                reducedMotion = state.profile.reducedMotionEnabled,
                accessibleAlternativesEnabled = state.profile.accessibleAlternativesEnabled,
                onIntentionSaved = { viewModel.saveTodayIntention(it) },
                onFinished = { sec -> viewModel.completePractice(sec) },
                onEmergencyDismiss = { viewModel.cancelPractice() },
                onCancelPractice = { viewModel.cancelPractice() }
            )
        }
        state.practiceVictory != null -> {
            val victory = state.practiceVictory
            MissionVictoryView(
                missionTitle = victory.missionTitle,
                xpEarned = victory.xpEarned,
                durationSeconds = victory.durationSeconds,
                isPractice = true,
                onDone = { viewModel.dismissPracticeVictory() }
            )
        }
        !state.profile.onboardingCompleted -> {
            OnboardingScreen(
                onFinish = { identity, hour, minute, mission, useCombo ->
                    viewModel.completeOnboarding(identity, hour, minute, mission, useCombo)
                }
            )
        }
        else -> {
            MorrowMainShell(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun MorrowMainShell(
    state: MorrowUiState,
    viewModel: MorrowViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    var composerAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showPrivacyTransparencyDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findActivity() }

    // Consent-first AdMob initialization after onboarding completes (never on lock screen)
    LaunchedEffect(hostActivity) {
        if (hostActivity != null) {
            viewModel.initializeMonetization(hostActivity)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearSnackbarMessage()
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 2.dp
                        ) {
                            morrowDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                val label = stringResource(dest.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            morrowDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                val label = stringResource(dest.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_ALARMS,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(ROUTE_ALARMS) {
                            AlarmsScreen(
                                state = state,
                                onOpenComposer = { alarm -> composerAlarm = alarm },
                                onToggleAlarm = { alarm, enabled -> viewModel.toggleAlarm(alarm, enabled) },
                                onQuickUpdateMission = { alarm, mission, comboId ->
                                    viewModel.updateAlarmMission(alarm, mission, comboId)
                                },
                                onQuickUpdateSound = { alarm, mode ->
                                    viewModel.updateAlarmAudioMode(alarm, mode)
                                },
                                onSkipNextAlarm = { viewModel.skipNextOccurrence(it) },
                                onUndoSkipAlarm = { viewModel.undoSkipAlarm(it) },
                                onToggleHolidayPause = { viewModel.toggleHolidayPause(it) },
                                onTestAlarm = { viewModel.triggerTestRing(it) },
                                onPracticeMission = { mission, diff ->
                                    viewModel.startPracticeMission(mission, diff)
                                },
                                onOpenRoutine = { navigateTab(ROUTE_ROUTINE) }
                            )
                        }
                        composable(ROUTE_MISSIONS) {
                            MissionsScreen(
                                state = state,
                                onPracticeMission = { mission, diff ->
                                    viewModel.startPracticeMission(mission, diff)
                                },
                                onPracticeCombo = { combo, diff ->
                                    viewModel.startPracticeCombo(combo, diff)
                                },
                                onApplyRecommendedToAlarm = { mission, diff ->
                                    viewModel.applyRecommendedMissionToNextAlarm(mission, diff)
                                },
                                onSaveQrTarget = { label, value -> viewModel.saveQrTarget(label, value) },
                                onSavePhotoTarget = { label, path, fp -> viewModel.savePhotoTarget(label, path, fp) },
                                onClearMissionTarget = { type -> viewModel.clearMissionTarget(type) }
                            )
                        }
                        composable(ROUTE_ROUTINE) {
                            RoutineHubScreen(
                                state = state,
                                onToggleRoutine = { viewModel.toggleRoutineItem(it) },
                                onAddRoutineItem = { title, mins -> viewModel.addRoutineItem(title, mins) },
                                onDeleteRoutineItem = { viewModel.deleteRoutineItem(it) },
                                onToggleMorningGoal = { viewModel.toggleMorningGoal(it) },
                                onAddMorningGoal = { title, days -> viewModel.addMorningGoal(title, days) },
                                onDeleteMorningGoal = { viewModel.deleteMorningGoal(it) },
                                onSaveIntention = { viewModel.saveTodayIntention(it) },
                                onWatchAdForStreakShield = {
                                    hostActivity?.let {
                                        viewModel.watchRewardedAdForPerk(it, RewardedPerkType.STREAK_SHIELD)
                                    }
                                },
                                onWatchAdForAdFreePass = {
                                    hostActivity?.let {
                                        viewModel.watchRewardedAdForPerk(it, RewardedPerkType.AD_FREE_24H)
                                    }
                                }
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            ProfileScreen(
                                state = state,
                                onSelectIdentity = { identity, refresh ->
                                    viewModel.selectIdentity(identity, refresh)
                                },
                                onSetDarkMode = { mode -> viewModel.setDarkModePreference(mode) },
                                onSetReducedMotion = { enabled -> viewModel.setReducedMotion(enabled) },
                                onSetHighContrast = { enabled -> viewModel.setHighContrast(enabled) },
                                onSetAccessibleAlternatives = { enabled -> viewModel.setAccessibleAlternatives(enabled) },
                                onLogHealthCheck = { summary -> viewModel.logManualReliabilityCheck(summary) },
                                onClearDiagnostics = { viewModel.clearDiagnosticEvents() },
                                onOpenAdPrivacyChoices = {
                                    val activity = hostActivity
                                    if (activity != null) {
                                        viewModel.openPrivacyOptions(activity) {
                                            showPrivacyTransparencyDialog = true
                                        }
                                    } else {
                                        showPrivacyTransparencyDialog = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Full-screen Curved Dual-Wheel Alarm Composer overlay
        val activeAlarm = composerAlarm
        AnimatedVisibility(
            visible = activeAlarm != null,
            enter = if (state.profile.reducedMotionEnabled) fadeIn() else slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = if (state.profile.reducedMotionEnabled) fadeOut() else slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            if (activeAlarm != null) {
                CurvedAlarmComposerOverlay(
                    initial = activeAlarm,
                    reducedMotion = state.profile.reducedMotionEnabled,
                    onSave = { updated ->
                        viewModel.saveAlarm(updated)
                        composerAlarm = null
                    },
                    onDelete = { toDelete ->
                        viewModel.deleteAlarm(toDelete)
                        composerAlarm = null
                    },
                    onDismiss = { composerAlarm = null }
                )
            }
        }
        if (showPrivacyTransparencyDialog) {
            AdPrivacyTransparencyDialog(
                consentStatusLabel = state.adState.consentStatusLabel,
                isUsingTestAds = state.adState.isUsingTestAds,
                onDismiss = { showPrivacyTransparencyDialog = false }
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
