package com.example.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.data.MissionTargetEntity
import com.example.data.MorrowDatabase
import com.example.data.MorrowRepository
import com.example.data.UserProfileEntity
import com.example.missions.EmergencyHoldDismissBar
import com.example.missions.MissionRunnerScreen
import com.example.missions.MissionVictoryView
import com.example.model.MissionCombos
import com.example.model.MissionDifficulty
import com.example.model.MissionType
import com.example.ui.theme.MorrowTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenWindow()

        val payload = AlarmPayload.fromIntent(intent)
        val alarmId = payload.alarmId
        val label = payload.label
        val missionTypeName = payload.missionTypeName
        val comboId = payload.comboId
        val difficultyName = payload.difficultyName
        val snoozeMinutes = payload.snoozeMinutes
        val snoozeCount = payload.snoozeCount
        val isTest = payload.isTest

        val combo = MissionCombos.findById(comboId)
        val singleMission = MissionType.fromName(missionTypeName)
        val steps = combo?.steps ?: listOf(singleMission)
        val missionTitle = combo?.title ?: singleMission.title
        val difficulty = MissionDifficulty.fromName(difficultyName)
        val repository = MorrowRepository(MorrowDatabase.getInstance(applicationContext))

        setContent {
            val profile by repository.profileFlow.collectAsStateWithLifecycle(initialValue = UserProfileEntity())
            val targets by repository.missionTargetsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
            val qrTarget = targets.firstOrNull { it.targetType == MissionTargetEntity.TYPE_QR_BARCODE }
            val photoTarget = targets.firstOrNull { it.targetType == MissionTargetEntity.TYPE_PHOTO_SPOT }

            val identity = com.example.model.MorningIdentity.fromName(profile.identityName)
            val darkTheme = when (profile.darkModePreference) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }

            MorrowTheme(
                darkTheme = darkTheme,
                identityAccentLight = identity.accentColor,
                identityAccentDark = identity.darkAccentColor,
                highContrast = profile.highContrastEnabled
            ) {
                val scope = rememberCoroutineScope()
                var phase by remember { mutableStateOf("RINGING") } // RINGING, MISSION, VICTORY
                var earnedXp by remember { mutableIntStateOf(0) }
                var completedDuration by remember { mutableIntStateOf(0) }

                LaunchedEffect(alarmId) {
                    AlarmForegroundService.dismissEvents.collect { dismissedId ->
                        if (phase == "RINGING" && (dismissedId == alarmId || dismissedId == -1)) {
                            finish()
                        }
                    }
                }

                when (phase) {
                    "RINGING" -> AlarmRingingHorizonScreen(
                        label = label,
                        missionTitle = missionTitle,
                        difficultyLabel = difficulty.displayName,
                        canSnooze = payload.canSnooze,
                        snoozeMinutes = snoozeMinutes,
                        isTest = isTest,
                        onStartMission = {
                            AlarmForegroundService.soften(this@AlarmRingActivity)
                            phase = "MISSION"
                        },
                        onSnooze = {
                            sendBroadcast(
                                AlarmScheduler.buildSnoozeActionIntent(
                                    this@AlarmRingActivity,
                                    payload
                                )
                            )
                            finish()
                        },
                        onEmergencyDismiss = {
                            AlarmForegroundService.stop(this@AlarmRingActivity)
                            scope.launch {
                                repository.ensureInitialized()
                                repository.recordMissionCompletion(
                                    alarmId = alarmId.takeIf { it > 0 },
                                    missionTitle = missionTitle,
                                    category = steps.first().category,
                                    difficulty = difficulty,
                                    durationSeconds = 1,
                                    snoozeCount = snoozeCount,
                                    usedEmergencyDismiss = true,
                                    isPractice = isTest
                                )
                                finish()
                            }
                        }
                    )

                    "MISSION" -> MissionRunnerScreen(
                        title = missionTitle,
                        steps = steps,
                        difficulty = difficulty,
                        isPractice = false,
                        qrTarget = qrTarget,
                        photoTarget = photoTarget,
                        reducedMotion = profile.reducedMotionEnabled,
                        accessibleAlternativesEnabled = profile.accessibleAlternativesEnabled,
                        onIntentionSaved = { intention ->
                            scope.launch { repository.saveTodayIntention(intention) }
                        },
                        onFinished = { seconds ->
                            AlarmForegroundService.stop(this@AlarmRingActivity)
                            completedDuration = seconds
                            scope.launch {
                                repository.ensureInitialized()
                                earnedXp = repository.recordMissionCompletion(
                                    alarmId = alarmId.takeIf { it > 0 },
                                    missionTitle = missionTitle,
                                    category = steps.first().category,
                                    difficulty = difficulty,
                                    durationSeconds = seconds,
                                    snoozeCount = snoozeCount,
                                    usedEmergencyDismiss = false,
                                    isPractice = isTest,
                                    xpOverride = combo?.bonusXp
                                )
                                phase = "VICTORY"
                            }
                        },
                        onEmergencyDismiss = {
                            AlarmForegroundService.stop(this@AlarmRingActivity)
                            scope.launch {
                                repository.ensureInitialized()
                                repository.recordMissionCompletion(
                                    alarmId = alarmId.takeIf { it > 0 },
                                    missionTitle = missionTitle,
                                    category = steps.first().category,
                                    difficulty = difficulty,
                                    durationSeconds = 1,
                                    snoozeCount = snoozeCount,
                                    usedEmergencyDismiss = true,
                                    isPractice = isTest
                                )
                                finish()
                            }
                        },
                        onCancelPractice = { }
                    )

                    "VICTORY" -> MissionVictoryView(
                        missionTitle = missionTitle,
                        xpEarned = earnedXp,
                        durationSeconds = completedDuration,
                        isPractice = isTest,
                        onDone = {
                            startActivity(
                                Intent(this@AlarmRingActivity, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                            )
                            finish()
                        }
                    )
                }
            }
        }
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun AlarmRingingHorizonScreen(
    label: String,
    missionTitle: String,
    difficultyLabel: String,
    canSnooze: Boolean,
    snoozeMinutes: Int,
    isTest: Boolean,
    onStartMission: () -> Unit,
    onSnooze: () -> Unit,
    onEmergencyDismiss: () -> Unit
) {
    var clockText by remember { mutableStateOf(formatCurrentClock()) }
    var dateText by remember { mutableStateOf(formatCurrentDate()) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatCurrentClock()
            dateText = formatCurrentDate()
            delay(5_000L)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ring_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )
    val terracotta = MaterialTheme.colorScheme.secondary
    val sage = MaterialTheme.colorScheme.primary

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isTest) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "LIVE TEST ALARM",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(260.dp)
            ) {
                Canvas(modifier = Modifier.size(250.dp)) {
                    val r = size.minDimension / 2f
                    drawCircle(color = terracotta.copy(alpha = 0.12f), radius = r * pulse)
                    drawCircle(color = sage.copy(alpha = 0.14f), radius = r * pulse * 0.75f)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "$missionTitle • $difficultyLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onStartMission,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("start_mission_dismiss_button")
                ) {
                    Text(
                        text = "Start Mission to Dismiss",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (canSnooze) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSnooze,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("snooze_alarm_button")
                    ) {
                        Text("Snooze ${snoozeMinutes} min")
                    }
                }
                Spacer(Modifier.height(16.dp))
                EmergencyHoldDismissBar(onEmergencyDismiss = onEmergencyDismiss)
            }
        }
        }
    }
}

private fun formatCurrentClock(): String =
    SimpleDateFormat("h:mm", Locale.getDefault()).format(Date())

private fun formatCurrentDate(): String =
    SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
