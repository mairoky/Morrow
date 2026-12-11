package com.example.missions

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MissionDifficulty
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun MathMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val prompts = remember(difficulty) { MissionContentBank.generateMathPrompts(difficulty) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var wrongChoice by remember { mutableStateOf<Int?>(null) }

    val current = prompts[currentIndex]

    LaunchedEffect(wrongChoice) {
        if (wrongChoice != null) {
            delay(450L)
            wrongChoice = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressDots(total = prompts.size, completed = currentIndex)
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Problem ${currentIndex + 1} of ${prompts.size}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = current.expression,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 38.sp
                ),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 36.dp, horizontal = 16.dp)
            )
        }
        Spacer(Modifier.height(24.dp))

        val rows = current.choices.chunked(2)
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { option ->
                    val isWrong = wrongChoice == option
                    val containerColor by animateColorAsState(
                        targetValue = if (isWrong) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                        label = "math_option_color"
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = containerColor,
                        border = BorderStroke(
                            1.dp,
                            if (isWrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .testTag("math_option_$option")
                            .clickable {
                                if (option == current.answer) {
                                    if (currentIndex + 1 >= prompts.size) {
                                        onCompleted()
                                    } else {
                                        currentIndex++
                                    }
                                } else {
                                    wrongChoice = option
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = option.toString(),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = if (isWrong) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun MemorySequenceMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val sequenceLength = when (difficulty) {
        MissionDifficulty.EASY -> 3
        MissionDifficulty.MEDIUM -> 4
        MissionDifficulty.HARD -> 5
    }
    var roundKey by remember { mutableIntStateOf(0) }
    val sequence = remember(difficulty, roundKey) {
        List(sequenceLength) { Random.nextInt(0, 9) }
    }
    var showingIndex by remember { mutableIntStateOf(-1) }
    var isPlayback by remember { mutableStateOf(true) }
    var userStep by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("Watch the pattern...") }
    var flashTile by remember { mutableIntStateOf(-1) }

    LaunchedEffect(sequence) {
        isPlayback = true
        userStep = 0
        statusText = "Watch the pattern..."
        delay(500L)
        for (tile in sequence) {
            showingIndex = tile
            delay(620L)
            showingIndex = -1
            delay(240L)
        }
        isPlayback = false
        statusText = "Tap the $sequenceLength tiles in order"
    }

    LaunchedEffect(flashTile) {
        if (flashTile != -1) {
            delay(260L)
            flashTile = -1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressDots(total = sequenceLength, completed = userStep)
        Spacer(Modifier.height(14.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(20.dp))

        for (row in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (col in 0 until 3) {
                    val idx = row * 3 + col
                    val isLit = showingIndex == idx || flashTile == idx
                    val tileColor by animateColorAsState(
                        targetValue = if (isLit) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        label = "memory_tile_$idx"
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = tileColor,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .testTag("memory_tile_$idx")
                            .clickable(enabled = !isPlayback) {
                                flashTile = idx
                                if (sequence[userStep] == idx) {
                                    userStep++
                                    if (userStep >= sequence.size) {
                                        onCompleted()
                                    }
                                } else {
                                    statusText = "Not quite — watch again"
                                    roundKey++
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLit) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { roundKey++ },
            enabled = !isPlayback,
            modifier = Modifier
                .height(48.dp)
                .testTag("memory_replay_button")
        ) {
            Text("Replay Pattern")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordScrambleMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val words = remember(difficulty) { MissionContentBank.pickWordScrambles(difficulty) }
    var wordIndex by remember { mutableIntStateOf(0) }
    val (targetWord, clue) = words[wordIndex]
    val scrambled = remember(targetWord) { MissionContentBank.scrambleWord(targetWord) }
    val pickedIndices = remember(targetWord) { mutableStateListOf<Int>() }
    var feedback by remember(targetWord) { mutableStateOf<String?>(null) }

    val builtWord = pickedIndices.map { scrambled[it] }.joinToString("")

    LaunchedEffect(builtWord) {
        if (builtWord.length == targetWord.length) {
            if (builtWord == targetWord) {
                delay(280L)
                if (wordIndex + 1 >= words.size) {
                    onCompleted()
                } else {
                    wordIndex++
                }
            } else {
                feedback = "Almost there — try another order"
                delay(700L)
                pickedIndices.clear()
                feedback = null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressDots(total = words.size, completed = wordIndex)
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Clue: $clue",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        // Answer slots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            targetWord.indices.forEach { slot ->
                val ch = builtWord.getOrNull(slot)?.toString() ?: ""
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (ch.isNotEmpty()) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(width = 42.dp, height = 52.dp)
                        .clickable(enabled = slot < pickedIndices.size) {
                            if (slot < pickedIndices.size) pickedIndices.removeAt(slot)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ch,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        if (feedback != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = feedback.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Spacer(Modifier.height(28.dp))

        // Letter bank
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            scrambled.forEachIndexed { idx, letter ->
                val used = idx in pickedIndices
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (used) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("scramble_letter_$idx")
                        .clickable(enabled = !used) {
                            pickedIndices.add(idx)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = if (used) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        OutlinedButton(
            onClick = { pickedIndices.clear() },
            enabled = pickedIndices.isNotEmpty()
        ) {
            Text("Clear Letters")
        }
    }
}

@Composable
fun VocabMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val prompts = remember(difficulty) { MissionContentBank.pickVocabPrompts(difficulty) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var wrongChoice by remember { mutableStateOf<String?>(null) }

    val current = prompts[currentIndex]
    val shuffledChoices = remember(current) {
        (current.distractors + current.correctDefinition).shuffled()
    }

    LaunchedEffect(wrongChoice) {
        if (wrongChoice != null) {
            delay(500L)
            wrongChoice = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressDots(total = prompts.size, completed = currentIndex)
        Spacer(Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = current.partOfSpeech.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = current.word,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Select the matching meaning",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        shuffledChoices.forEachIndexed { idx, def ->
            val isWrong = wrongChoice == def
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isWrong) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    1.dp,
                    if (isWrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .testTag("vocab_choice_$idx")
                    .clickable {
                        if (def == current.correctDefinition) {
                            if (currentIndex + 1 >= prompts.size) onCompleted()
                            else currentIndex++
                        } else {
                            wrongChoice = def
                        }
                    }
            ) {
                Text(
                    text = def,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isWrong) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@Composable
fun KnowledgeQuizMissionView(
    difficulty: MissionDifficulty,
    onCompleted: () -> Unit
) {
    val prompts = remember(difficulty) { MissionContentBank.pickQuizPrompts(difficulty) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var wrongChoice by remember { mutableStateOf<String?>(null) }
    var showingNote by remember { mutableStateOf(false) }

    val current = prompts[currentIndex]
    val shuffled = remember(current) { current.options.shuffled() }

    LaunchedEffect(wrongChoice) {
        if (wrongChoice != null) {
            delay(450L)
            wrongChoice = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepProgressDots(total = prompts.size, completed = currentIndex)
        Spacer(Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = current.question,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(22.dp)
            )
        }
        Spacer(Modifier.height(16.dp))

        if (showingNote) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Correct • ${current.correctAnswer}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = current.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            showingNote = false
                            if (currentIndex + 1 >= prompts.size) onCompleted()
                            else currentIndex++
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("quiz_next_button")
                    ) {
                        Text(if (currentIndex + 1 >= prompts.size) "Complete Mission" else "Next Question")
                    }
                }
            }
        } else {
            shuffled.forEachIndexed { idx, opt ->
                val isWrong = wrongChoice == opt
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isWrong) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        1.dp,
                        if (isWrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .testTag("quiz_option_$idx")
                        .clickable {
                            if (opt == current.correctAnswer) {
                                showingNote = true
                            } else {
                                wrongChoice = opt
                            }
                        }
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isWrong) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StepProgressDots(total: Int, completed: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { index ->
            val color = when {
                index < completed -> MaterialTheme.colorScheme.primary
                index == completed -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(
                modifier = Modifier
                    .size(width = if (index == completed) 22.dp else 8.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
