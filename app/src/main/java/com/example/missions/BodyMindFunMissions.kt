package com.example.missions

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MissionDifficulty
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun ShakeWakeMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val targetShakes = when (difficulty) {
        MissionDifficulty.EASY -> 12
        MissionDifficulty.MEDIUM -> 20
        MissionDifficulty.HARD -> 30
    }
    var count by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    var sensorAvailable by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accel == null) {
            sensorAvailable = false
            onDispose { }
        } else {
            var lastTrigger = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val gX = event.values[0] / SensorManager.GRAVITY_EARTH
                    val gY = event.values[1] / SensorManager.GRAVITY_EARTH
                    val gZ = event.values[2] / SensorManager.GRAVITY_EARTH
                    val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)
                    val now = System.currentTimeMillis()
                    if (gForce > 1.75f && now - lastTrigger > 220L) {
                        lastTrigger = now
                        if (count < targetShakes) {
                            count++
                            if (count >= targetShakes) onCompleted()
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    val progress by animateFloatAsState(
        targetValue = (count.toFloat() / targetShakes.toFloat()).coerceIn(0f, 1f),
        label = "shake_progress"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Shake your phone to wake up",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(24.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(210.dp)
        ) {
            Canvas(modifier = Modifier.size(200.dp)) {
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$count / $targetShakes",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "shakes",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = if (sensorAvailable) "Motion sensor active. Tap below if you prefer seated mode."
            else "Motion sensor unavailable on this device. Tap below to count.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = {
                if (count < targetShakes) {
                    count++
                    if (count >= targetShakes) onCompleted()
                }
            },
            modifier = Modifier
                .height(52.dp)
                .testTag("shake_gentle_tap_button")
        ) {
            Text("Tap to Count (+1)")
        }
    }
}

@Composable
fun StepWalkMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val targetSteps = when (difficulty) {
        MissionDifficulty.EASY -> 15
        MissionDifficulty.MEDIUM -> 30
        MissionDifficulty.HARD -> 50
    }
    var steps by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    var usingStepDetector by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        var lastPeakTime = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
                    if (steps < targetSteps) {
                        steps++
                        if (steps >= targetSteps) onCompleted()
                    }
                } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    val mag = sqrt(
                        event.values[0] * event.values[0] +
                            event.values[1] * event.values[1] +
                            event.values[2] * event.values[2]
                    )
                    val now = System.currentTimeMillis()
                    if (mag > 12.2f && now - lastPeakTime > 380L) {
                        lastPeakTime = now
                        if (steps < targetSteps) {
                            steps++
                            if (steps >= targetSteps) onCompleted()
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (stepSensor != null) {
            usingStepDetector = true
            sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (accelSensor != null) {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose { sensorManager.unregisterListener(listener) }
    }

    val progress by animateFloatAsState(
        targetValue = (steps.toFloat() / targetSteps.toFloat()).coerceIn(0f, 1f),
        label = "step_progress"
    )
    val accent = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Get out of bed and walk",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(24.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(210.dp)
        ) {
            Canvas(modifier = Modifier.size(200.dp)) {
                drawArc(
                    color = track,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$steps / $targetSteps",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "steps",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (usingStepDetector) "Step sensor active. Unwell today? Use seated tap mode safely."
            else "Stride motion sensor active. Tap below for seated or accessible pacing.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = {
                if (steps < targetSteps) {
                    steps++
                    if (steps >= targetSteps) onCompleted()
                }
            },
            modifier = Modifier
                .height(52.dp)
                .testTag("step_accessible_tap_button")
        ) {
            Text("Log Step (+1)")
        }
    }
}

@Composable
fun GuidedBreathingMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val totalCycles = when (difficulty) {
        MissionDifficulty.EASY -> 2
        MissionDifficulty.MEDIUM -> 3
        MissionDifficulty.HARD -> 4
    }
    var cycle by remember { mutableIntStateOf(0) }
    var phaseLabel by remember { mutableStateOf("Inhale slowly") }
    var targetScale by remember { mutableStateOf(0.55f) }
    var animDuration by remember { mutableIntStateOf(3500) }
    var countdownSec by remember { mutableIntStateOf(4) }

    LaunchedEffect(totalCycles) {
        for (c in 0 until totalCycles) {
            cycle = c
            // Inhale 4s
            phaseLabel = "Inhale slowly"
            animDuration = 3800
            targetScale = 1.0f
            for (s in 4 downTo 1) {
                countdownSec = s
                delay(1000L)
            }
            // Hold 2s
            phaseLabel = "Hold gently"
            animDuration = 400
            targetScale = 1.0f
            for (s in 2 downTo 1) {
                countdownSec = s
                delay(1000L)
            }
            // Exhale 4s
            phaseLabel = "Exhale softly"
            animDuration = 3800
            targetScale = 0.52f
            for (s in 4 downTo 1) {
                countdownSec = s
                delay(1000L)
            }
        }
        onCompleted()
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = animDuration, easing = LinearEasing),
        label = "breath_orb"
    )
    val sage = MaterialTheme.colorScheme.primary
    val terracotta = MaterialTheme.colorScheme.secondary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressDots(total = totalCycles, completed = cycle)
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Cycle ${cycle + 1} of $totalCycles",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(230.dp)
        ) {
            Canvas(modifier = Modifier.size(220.dp)) {
                val maxRadius = size.minDimension / 2f
                drawCircle(
                    color = sage.copy(alpha = 0.14f),
                    radius = maxRadius * animatedScale
                )
                drawCircle(
                    color = sage.copy(alpha = 0.28f),
                    radius = maxRadius * animatedScale * 0.78f
                )
                drawCircle(
                    color = terracotta.copy(alpha = 0.22f),
                    radius = maxRadius * animatedScale * 0.54f
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${countdownSec}s",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Follow the timer for each breath.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyIntentionMissionView(
    onIntentionSaved: (String) -> Unit,
    onCompleted: () -> Unit
) {
    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Pick today's main priority",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Write one thing you want to get done today, or tap a quick suggestion below.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("One thing I want to get done today...") },
            shape = RoundedCornerShape(18.dp),
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("intention_mission_input")
        )

        Spacer(Modifier.height(14.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MissionContentBank.intentionSuggestions.forEach { suggestion ->
                FilterChip(
                    selected = text == suggestion,
                    onClick = { text = suggestion },
                    label = { Text(suggestion, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                onIntentionSaved(text.trim())
                onCompleted()
            },
            enabled = text.trim().length >= 3,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("intention_complete_button")
        ) {
            Text("Save Priority")
        }
    }
}

@Composable
fun ColorMatchMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val rounds = when (difficulty) {
        MissionDifficulty.EASY -> 3
        MissionDifficulty.MEDIUM -> 4
        MissionDifficulty.HARD -> 5
    }
    var roundIndex by remember { mutableIntStateOf(0) }
    var wrongName by remember { mutableStateOf<String?>(null) }

    val target = remember(roundIndex) { MissionContentBank.hueOptions.random() }
    val inkColor = remember(roundIndex, difficulty) {
        if (difficulty == MissionDifficulty.EASY) target.color
        else MissionContentBank.hueOptions.filter { it.name != target.name }.random().color
    }
    val options = remember(roundIndex) {
        (MissionContentBank.hueOptions.filter { it.name != target.name }.shuffled().take(3) + target).shuffled()
    }

    LaunchedEffect(wrongName) {
        if (wrongName != null) {
            delay(450L)
            wrongName = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressDots(total = rounds, completed = roundIndex)
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (difficulty == MissionDifficulty.EASY) "Tap the matching color swatch"
            else "Match the WRITTEN word — ignore the text color",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = target.name,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                color = inkColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 28.dp)
            )
        }
        Spacer(Modifier.height(22.dp))

        options.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { swatch ->
                    val isWrong = wrongName == swatch.name
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = swatch.color,
                        border = if (isWrong) BorderStroke(3.dp, MaterialTheme.colorScheme.error) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(86.dp)
                            .testTag("color_swatch_${swatch.name}")
                            .clickable {
                                if (swatch.name == target.name) {
                                    if (roundIndex + 1 >= rounds) onCompleted()
                                    else roundIndex++
                                } else {
                                    wrongName = swatch.name
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (difficulty == MissionDifficulty.EASY) {
                                Text(
                                    text = swatch.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = androidx.compose.ui.graphics.Color.White
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun ReactionTapMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val rounds = when (difficulty) {
        MissionDifficulty.EASY -> 3
        MissionDifficulty.MEDIUM -> 4
        MissionDifficulty.HARD -> 5
    }
    var completedRounds by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf("WAITING") } // WAITING, READY, TOO_EARLY
    var readyAtMillis by remember { mutableLongStateOf(0L) }
    var lastReactionMs by remember { mutableStateOf<Long?>(null) }
    var triggerKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(completedRounds, triggerKey) {
        state = "WAITING"
        val waitMs = Random.nextLong(1200L, 2800L)
        delay(waitMs)
        readyAtMillis = System.currentTimeMillis()
        state = "READY"
    }

    val orbColor = when (state) {
        "READY" -> MaterialTheme.colorScheme.secondary
        "TOO_EARLY" -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressDots(total = rounds, completed = completedRounds)
        Spacer(Modifier.height(16.dp))
        Text(
            text = when (state) {
                "READY" -> "Tap now!"
                "TOO_EARLY" -> "Too early — wait for the color change"
                else -> "Wait for the target to light up..."
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(210.dp)
                .clip(CircleShape)
                .background(orbColor)
                .testTag("reaction_tap_orb")
                .clickable {
                    when (state) {
                        "READY" -> {
                            lastReactionMs = (System.currentTimeMillis() - readyAtMillis).coerceAtLeast(1L)
                            if (completedRounds + 1 >= rounds) {
                                onCompleted()
                            } else {
                                completedRounds++
                            }
                        }
                        "WAITING" -> {
                            state = "TOO_EARLY"
                            triggerKey++
                        }
                    }
                }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (state == "READY") "TAP" else "WAIT",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 26.sp
                    ),
                    color = if (state == "READY") MaterialTheme.colorScheme.onSecondary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                lastReactionMs?.let { ms ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${ms}ms",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state == "READY") MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.85f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
