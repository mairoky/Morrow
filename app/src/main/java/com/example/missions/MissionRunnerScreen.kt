package com.example.missions

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MissionTargetEntity
import com.example.model.MissionDifficulty
import com.example.model.MissionType
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MissionRunnerScreen(
    title: String,
    steps: List<MissionType>,
    difficulty: MissionDifficulty,
    isPractice: Boolean,
    qrTarget: MissionTargetEntity? = null,
    photoTarget: MissionTargetEntity? = null,
    reducedMotion: Boolean = false,
    accessibleAlternativesEnabled: Boolean = false,
    onIntentionSaved: (String) -> Unit,
    onFinished: (durationSeconds: Int) -> Unit,
    onEmergencyDismiss: () -> Unit,
    onCancelPractice: () -> Unit
) {
    val startTime = remember { mutableLongStateOf(System.currentTimeMillis()) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var completedAll by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (isPractice) onCancelPractice()
    }

    LaunchedEffect(completedAll) {
        while (!completedAll) {
            delay(1000L)
            elapsedSec = ((System.currentTimeMillis() - startTime.longValue) / 1000L).toInt()
        }
    }

    val safeSteps = if (steps.isEmpty()) listOf(MissionType.GUIDED_BREATHING) else steps
    val currentMission = safeSteps[currentStepIndex.coerceIn(0, safeSteps.lastIndex)]
    val stepProgress by animateFloatAsState(
        targetValue = (currentStepIndex.toFloat() + if (completedAll) 1f else 0f) / safeSteps.size.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mission_step_progress"
    )

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isPractice) {
                    IconButton(
                        onClick = onCancelPractice,
                        modifier = Modifier.testTag("mission_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit practice"
                        )
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (safeSteps.size > 1) {
                            "Step ${currentStepIndex + 1} of ${safeSteps.size}: ${currentMission.title}"
                        } else {
                            "${currentMission.category.displayName} (${difficulty.displayName})"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (safeSteps.size > 1) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { stepProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                val advanceStep: () -> Unit = {
                    if (currentStepIndex + 1 >= safeSteps.size) {
                        completedAll = true
                        onFinished(elapsedSec.coerceAtLeast(1))
                    } else {
                        currentStepIndex++
                    }
                }

                AnimatedContent(
                    targetState = currentStepIndex to currentMission,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn() togetherWith fadeOut()
                        } else {
                            (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 4 } + fadeOut())
                        }
                    },
                    label = "mission_step_transition"
                ) { (_, mission) ->
                    when (mission) {
                        MissionType.MATH_SOLVE -> MathMissionView(difficulty, advanceStep)
                        MissionType.MEMORY_SEQUENCE -> MemorySequenceMissionView(difficulty, advanceStep)
                        MissionType.WORD_SCRAMBLE -> WordScrambleMissionView(difficulty, advanceStep)
                        MissionType.SHAKE_WAKE -> ShakeWakeMissionView(difficulty, advanceStep)
                        MissionType.STEP_WALK -> StepWalkMissionView(difficulty, advanceStep)
                        MissionType.QR_SCAN -> QrBarcodeMissionView(
                            difficulty = difficulty,
                            savedTarget = qrTarget,
                            accessibleAlternativesEnabled = accessibleAlternativesEnabled,
                            onComplete = advanceStep
                        )
                        MissionType.PHOTO_MATCH -> PhotoSpotMissionView(
                            difficulty = difficulty,
                            savedTarget = photoTarget,
                            accessibleAlternativesEnabled = accessibleAlternativesEnabled,
                            reducedMotion = reducedMotion,
                            onComplete = advanceStep
                        )
                        MissionType.GUIDED_BREATHING -> GuidedBreathingMissionView(difficulty, advanceStep)
                        MissionType.DAILY_INTENTION -> DailyIntentionMissionView(onIntentionSaved, advanceStep)
                        MissionType.VOCAB_CHALLENGE -> VocabMissionView(difficulty, advanceStep)
                        MissionType.KNOWLEDGE_QUIZ -> KnowledgeQuizMissionView(difficulty, advanceStep)
                        MissionType.COLOR_MATCH -> ColorMatchMissionView(difficulty, advanceStep)
                        MissionType.REACTION_TAP -> ReactionTapMissionView(difficulty, advanceStep)
                    }
                }
            }

            if (!isPractice) {
                Spacer(Modifier.height(12.dp))
                EmergencyHoldDismissBar(onEmergencyDismiss = onEmergencyDismiss)
            }
        }
        }
    }
}

@Composable
fun EmergencyHoldDismissBar(
    onEmergencyDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var holdJob by remember { mutableStateOf<Job?>(null) }
    val idleLabel = stringResource(R.string.alarm_emergency_hold)
    val holdingLabel = stringResource(R.string.alarm_emergency_holding)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("emergency_hold_dismiss")
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            holdJob?.cancel()
                            holdJob = scope.launch {
                                val start = System.currentTimeMillis()
                                val durationMs = 3_000L
                                while (isActive && holdProgress < 1f) {
                                    val elapsed = System.currentTimeMillis() - start
                                    holdProgress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                                    if (holdProgress >= 1f) {
                                        onEmergencyDismiss()
                                        break
                                    }
                                    delay(30L)
                                }
                            }
                            tryAwaitRelease()
                            holdJob?.cancel()
                            if (holdProgress < 1f) holdProgress = 0f
                        }
                    )
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (holdProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { holdProgress },
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                        trackColor = Color.Transparent,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (holdProgress > 0f) holdingLabel else idleLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MissionVictoryView(
    missionTitle: String,
    xpEarned: Int,
    durationSeconds: Int,
    isPractice: Boolean,
    onDone: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Mission complete",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = if (isPractice) "Practice Complete" else "You're Up",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Finished $missionTitle in ${durationSeconds}s.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "+$xpEarned XP",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isPractice) "Added to your progress"
                        else "Alarm dismissed. Have a great day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("mission_victory_done_button")
            ) {
                Text(if (isPractice) "Back to Missions" else "Done")
            }
        }
        }
    }
}
