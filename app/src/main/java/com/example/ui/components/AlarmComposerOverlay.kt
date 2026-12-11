package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.DigitalAlarmTonePlayer
import com.example.data.AlarmEntity
import com.example.model.MissionCombos
import com.example.model.MissionDifficulty
import com.example.model.MissionType
import com.example.model.WakeAudioMode
import com.example.model.WeekDayMask

/**
 * Full-screen playful Alarm Composer inspired by the right screen of the mockup.
 * Combines the Curved Dual-Wheel Time Picker with Botanical Sage pills for dismiss/save,
 * quick Mission & Digital Sound pickers, and an expandable schedule options drawer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurvedAlarmComposerOverlay(
    initial: AlarmEntity,
    reducedMotion: Boolean,
    onSave: (AlarmEntity) -> Unit,
    onDelete: (AlarmEntity) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var hour24 by remember(initial.id) { mutableIntStateOf(initial.hour) }
    var minute by remember(initial.id) { mutableIntStateOf(initial.minute) }
    var useKeyboardInput by remember { mutableStateOf(false) }
    var label by remember(initial.id) { mutableStateOf(initial.label) }
    var repeatMask by remember(initial.id) { mutableIntStateOf(initial.repeatDaysMask) }
    var selectedMission by remember(initial.id) { mutableStateOf(MissionType.fromName(initial.missionTypeName)) }
    var selectedComboId by remember(initial.id) { mutableStateOf(initial.comboId) }
    var difficulty by remember(initial.id) { mutableStateOf(MissionDifficulty.fromName(initial.difficultyName)) }
    var audioMode by remember(initial.id) { mutableStateOf(WakeAudioMode.fromName(initial.audioModeName)) }
    var snoozeMinutes by remember(initial.id) { mutableIntStateOf(initial.snoozeMinutes) }
    var maxSnoozes by remember(initial.id) { mutableIntStateOf(initial.maxSnoozes.coerceAtLeast(1)) }
    var vibrate by remember(initial.id) { mutableStateOf(initial.vibrate) }

    var showMissionSheet by remember { mutableStateOf(false) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { DigitalAlarmTonePlayer.stopPreview() }
    }

    val activeMissionTitle = MissionCombos.findById(selectedComboId)?.title ?: selectedMission.title
    val isEditing = initial.id != 0

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("curved_alarm_composer")
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val isCompactHeight = maxHeight < 660.dp
            val dismissPillHeight = if (isCompactHeight) 64.dp else 88.dp
            val savePillHeight = if (isCompactHeight) 90.dp else 110.dp
            val dynamicWheelHeight = if (isCompactHeight) 248.dp else 310.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 10.dp else 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 18.dp)
            ) {
                // Top Bar: Centered Botanical Sage Pill Dismiss + Accessibility Keyboard & Delete controls
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(36.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(72.dp)
                            .height(dismissPillHeight)
                            .testTag("composer_dismiss_pill")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "Close alarm editor",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.TopEnd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { useKeyboardInput = !useKeyboardInput },
                            modifier = Modifier.testTag("alarm_time_mode_toggle")
                        ) {
                            Icon(
                                imageVector = if (useKeyboardInput) Icons.Default.Schedule else Icons.Default.Keyboard,
                                contentDescription = if (useKeyboardInput) "Switch to curved wheel" else "Switch to keyboard time input",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isEditing) {
                            IconButton(
                                onClick = { onDelete(initial) },
                                modifier = Modifier.testTag("alarm_delete_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete alarm",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Center Stage: Curved Dual-Wheel Time Picker or Keyboard TimeInput
                if (useKeyboardInput) {
                    val timePickerState = rememberTimePickerState(
                        initialHour = hour24,
                        initialMinute = minute,
                        is24Hour = false
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 24.dp)
                    ) {
                        Text(
                            text = if (isEditing) stringResource(R.string.alarms_edit) else stringResource(R.string.alarms_new),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TimeInput(state = timePickerState)
                        // Keep live state synced from keyboard input
                        hour24 = timePickerState.hour
                        minute = timePickerState.minute
                    }
                } else {
                    CurvedDualWheelTimePicker(
                        hour24 = hour24,
                        minute = minute,
                        reducedMotion = reducedMotion,
                        wheelHeight = dynamicWheelHeight,
                        onTimeChanged = { newH, newM ->
                            hour24 = newH
                            minute = newM
                        }
                    )
                }

                // Bottom Controls: Compact Schedule Options Pill + Iconic 3-Button Action Dock
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val snoozeSummary = if (snoozeMinutes > 0) "${snoozeMinutes}m snooze" else "No snooze"
                    Surface(
                        onClick = { showOptionsSheet = true },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("composer_options_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${WeekDayMask.formatSummary(repeatMask)} · $snoozeSummary · ${label.ifBlank { "Alarm" }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 3-Button Bottom Dock: [Game Pill]  [+ Add / Save Pill]  [Sound Bell Pill]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(88.dp)
                        ) {
                            Surface(
                                onClick = { showMissionSheet = true },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .size(60.dp)
                                    .shadow(4.dp, CircleShape)
                                    .testTag("composer_game_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = "Choose wake-up mission",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = activeMissionTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Tall Botanical Sage Primary Commit Pill (+ Add / Save)
                        Surface(
                            onClick = {
                                DigitalAlarmTonePlayer.stopPreview()
                                onSave(
                                    initial.copy(
                                        hour = hour24,
                                        minute = minute,
                                        label = label.ifBlank { "Morning Alarm" },
                                        enabled = true,
                                        repeatDaysMask = repeatMask,
                                        missionTypeName = selectedMission.name,
                                        comboId = selectedComboId,
                                        difficultyName = difficulty.name,
                                        audioModeName = audioMode.name,
                                        snoozeMinutes = snoozeMinutes,
                                        maxSnoozes = maxSnoozes,
                                        vibrate = vibrate
                                    )
                                )
                            },
                            shape = RoundedCornerShape(42.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .width(84.dp)
                                .height(savePillHeight)
                                .shadow(6.dp, RoundedCornerShape(42.dp))
                                .testTag("alarm_save_button")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = if (isEditing) Icons.Default.Check else Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isEditing) "Save" else "Add",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(88.dp)
                        ) {
                            Surface(
                                onClick = { showSoundSheet = true },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .size(60.dp)
                                    .shadow(4.dp, CircleShape)
                                    .testTag("composer_sound_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Choose alarm sound",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = audioMode.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMissionSheet) {
        QuickMissionPickerSheet(
            selectedMission = selectedMission,
            selectedComboId = selectedComboId,
            difficulty = difficulty,
            onSelectMission = { mission, diff ->
                selectedComboId = null
                selectedMission = mission
                difficulty = diff
                showMissionSheet = false
            },
            onSelectCombo = { comboId, diff ->
                selectedComboId = comboId
                difficulty = diff
                showMissionSheet = false
            },
            onDismiss = { showMissionSheet = false }
        )
    }

    if (showSoundSheet) {
        QuickSoundPickerSheet(
            selectedMode = audioMode,
            onSelectMode = { mode ->
                audioMode = mode
                showSoundSheet = false
            },
            onDismiss = {
                DigitalAlarmTonePlayer.stopPreview()
                showSoundSheet = false
            }
        )
    }

    if (showOptionsSheet) {
        AlarmScheduleOptionsSheet(
            label = label,
            repeatMask = repeatMask,
            snoozeMinutes = snoozeMinutes,
            maxSnoozes = maxSnoozes,
            vibrate = vibrate,
            onApply = { newLabel, newMask, newSnooze, newMax, newVibrate ->
                label = newLabel
                repeatMask = newMask
                snoozeMinutes = newSnooze
                maxSnoozes = newMax
                vibrate = newVibrate
                showOptionsSheet = false
            },
            onDismiss = { showOptionsSheet = false }
        )
    }
}

/**
 * Reusable quick mission & difficulty bottom sheet shared by the Next Wakeup GAME tile and Composer.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickMissionPickerSheet(
    selectedMission: MissionType,
    selectedComboId: String?,
    difficulty: MissionDifficulty,
    onSelectMission: (MissionType, MissionDifficulty) -> Unit,
    onSelectCombo: (String, MissionDifficulty) -> Unit,
    onPracticeSelected: ((MissionType, MissionDifficulty) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var draftDifficulty by remember { mutableStateOf(difficulty) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Wake-Up Game",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose the mission that silences your alarm.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))
            Text("Difficulty", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MissionDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = draftDifficulty == diff,
                        onClick = { draftDifficulty = diff },
                        label = { Text("${diff.displayName} · ${diff.baseXp} XP") }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Single Missions", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MissionType.entries.forEach { mission ->
                    FilterChip(
                        selected = selectedComboId == null && selectedMission == mission,
                        onClick = { onSelectMission(mission, draftDifficulty) },
                        label = { Text(mission.title) },
                        modifier = Modifier.testTag("quick_mission_${mission.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Multi-Step Combos", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MissionCombos.all.forEach { combo ->
                    FilterChip(
                        selected = selectedComboId == combo.id,
                        onClick = { onSelectCombo(combo.id, draftDifficulty) },
                        label = { Text("${combo.title} (+${combo.bonusXp} XP)") }
                    )
                }
            }

            if (onPracticeSelected != null) {
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onPracticeSelected(selectedMission, draftDifficulty)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("quick_mission_practice_button")
                ) {
                    Text("Practice ${selectedMission.title} Now")
                }
            }
        }
    }
}

/**
 * Reusable Digital Sound picker with real live preview synthesis shared by Next Wakeup SOUND tile and Composer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSoundPickerSheet(
    selectedMode: WakeAudioMode,
    onSelectMode: (WakeAudioMode) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DisposableEffect(Unit) {
        onDispose { DigitalAlarmTonePlayer.stopPreview() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Alarm Sound",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tap any digital or chime sound to preview and select.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))

            WakeAudioMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                Surface(
                    onClick = {
                        DigitalAlarmTonePlayer.preview(mode)
                        onSelectMode(mode)
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sound_option_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Preview ${mode.displayName}",
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmScheduleOptionsSheet(
    label: String,
    repeatMask: Int,
    snoozeMinutes: Int,
    maxSnoozes: Int,
    vibrate: Boolean,
    onApply: (String, Int, Int, Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var draftLabel by remember { mutableStateOf(label) }
    var draftMask by remember { mutableIntStateOf(repeatMask) }
    var draftSnooze by remember { mutableIntStateOf(snoozeMinutes) }
    var draftMaxSnoozes by remember { mutableIntStateOf(maxSnoozes) }
    var draftVibrate by remember { mutableStateOf(vibrate) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Alarm Options",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = draftLabel,
                onValueChange = { draftLabel = it },
                label = { Text("Label") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_label_input")
            )

            Spacer(Modifier.height(16.dp))
            Text("Repeat", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                WeekDayMask.orderedDays.forEachIndexed { idx, (bit, short) ->
                    val active = WeekDayMask.isDaySelected(draftMask, bit)
                    val fullDayName = WeekDayMask.fullNames[idx].second
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .testTag("weekday_chip_${fullDayName.lowercase()}")
                            .clickable { draftMask = WeekDayMask.toggleDay(draftMask, bit) }
                    ) {
                        Text(
                            text = short,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = draftMask == WeekDayMask.WEEKDAYS,
                    onClick = { draftMask = WeekDayMask.WEEKDAYS },
                    label = { Text("Weekdays") }
                )
                FilterChip(
                    selected = draftMask == WeekDayMask.EVERY_DAY,
                    onClick = { draftMask = WeekDayMask.EVERY_DAY },
                    label = { Text("Every day") }
                )
                FilterChip(
                    selected = draftMask == 0,
                    onClick = { draftMask = 0 },
                    label = { Text("Once") }
                )
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Snooze", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 5, 10, 15).forEach { mins ->
                        FilterChip(
                            selected = draftSnooze == mins,
                            onClick = { draftSnooze = mins },
                            label = { Text(if (mins == 0) "Off" else "${mins}m") }
                        )
                    }
                }
            }

            if (draftSnooze > 0) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Max Snoozes", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3, 5).forEach { count ->
                            FilterChip(
                                selected = draftMaxSnoozes == count,
                                onClick = { draftMaxSnoozes = count },
                                label = { Text("${count}x") },
                                modifier = Modifier.testTag("max_snoozes_chip_$count")
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Vibrate", style = MaterialTheme.typography.titleSmall)
                Switch(checked = draftVibrate, onCheckedChange = { draftVibrate = it })
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onApply(draftLabel, draftMask, draftSnooze, draftMaxSnoozes, draftVibrate) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("options_done_button")
            ) {
                Text("Done")
            }
        }
    }
}
