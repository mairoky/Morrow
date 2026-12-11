package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AlarmEntity
import com.example.model.MissionCombos
import com.example.model.MissionDifficulty
import com.example.model.MissionType
import com.example.model.WakeAudioMode
import com.example.model.WeekDayMask
import com.example.model.formatTime12Hour
import com.example.ui.components.MissionTileArtwork
import com.example.ui.components.MorrowSunriseBuddy
import com.example.ui.components.PlayfulAlarmSwitch
import com.example.ui.components.QuickMissionPickerSheet
import com.example.ui.components.QuickSoundPickerSheet
import com.example.ui.components.SoundBellArtwork
import com.example.ui.components.StreakFlameBadge
import com.example.ui.components.WeeklySunriseStreakStrip
import com.example.ui.theme.ClockHeroNumeralStyle
import com.example.ui.theme.ClockRowNumeralStyle
import com.example.ui.theme.PlusJakartaSansFontFamily

/**
 * Alarm-first Morrow Home Hub modeled after the playful reference layout while preserving
 * Botanical Sage surfaces, Sunrise Buddy streaks, quick Game & Sound tiles, and exact alarm controls.
 */
@Composable
fun AlarmsScreen(
    state: MorrowUiState,
    onOpenComposer: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onQuickUpdateMission: (AlarmEntity, MissionType, String?) -> Unit,
    onQuickUpdateSound: (AlarmEntity, WakeAudioMode) -> Unit,
    onSkipNextAlarm: (AlarmEntity) -> Unit,
    onUndoSkipAlarm: (AlarmEntity) -> Unit,
    onToggleHolidayPause: (Boolean) -> Unit,
    onTestAlarm: (AlarmEntity?) -> Unit,
    onPracticeMission: (MissionType, MissionDifficulty) -> Unit,
    onOpenRoutine: () -> Unit
) {
    var quickMissionAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var quickSoundAlarm by remember { mutableStateOf<AlarmEntity?>(null) }

    val openNewAlarmComposer: () -> Unit = {
        onOpenComposer(
            AlarmEntity(
                hour = state.profile.preferredHour,
                minute = state.profile.preferredMinute,
                label = "Morning Alarm",
                repeatDaysMask = WeekDayMask.WEEKDAYS,
                missionTypeName = MissionType.MEMORY_SEQUENCE.name,
                difficultyName = state.adaptiveRecommendation.suggestedDifficulty.name,
                audioModeName = WakeAudioMode.DIGITAL_BEEP.name
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Brand Header: Sunrise Buddy Mascot + Morrow + Golden Streak Flame Badge
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MorrowSunriseBuddy(
                                awake = true,
                                isHeaderMark = true,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.6).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        StreakFlameBadge(
                            streakCount = state.profile.currentStreak,
                            onClick = onOpenRoutine
                        )
                    }
                }

                // Playful 7-Day Sunrise Buddy Weekly Streak Strip (S M T W T F S)
                item {
                    WeeklySunriseStreakStrip(
                        days = state.weekStreak,
                        reducedMotion = state.profile.reducedMotionEnabled,
                        onClick = onOpenRoutine
                    )
                }

                // Next Wakeup Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Next Wakeup",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (state.nextAlarm != null && !state.profile.holidayPauseEnabled) {
                                TextButton(
                                    onClick = { onTestAlarm(state.nextAlarm) },
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("home_test_ring_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test Ring", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        NextWakeupHeroCard(
                            nextAlarm = state.nextAlarm,
                            dayLabel = state.nextAlarmDayLabel,
                            countdown = state.nextAlarmCountdown,
                            holidayPaused = state.profile.holidayPauseEnabled,
                            onEditNext = { alarm -> onOpenComposer(alarm) },
                            onOpenGamePicker = { alarm -> quickMissionAlarm = alarm },
                            onOpenSoundPicker = { alarm -> quickSoundAlarm = alarm },
                            onSkipNext = onSkipNextAlarm,
                            onResumeHoliday = { onToggleHolidayPause(false) },
                            onCreateFirstAlarm = openNewAlarmComposer
                        )
                    }
                }

                // All Alarms Header + Quick Holiday Pause Toggle
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "All alarms",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        FilterChip(
                            selected = state.profile.holidayPauseEnabled,
                            onClick = { onToggleHolidayPause(!state.profile.holidayPauseEnabled) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.BeachAccess,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (state.profile.holidayPauseEnabled) "Paused" else "Holiday Pause",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("holiday_pause_switch")
                        )
                    }
                }

                if (state.alarms.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp, horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AlarmAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.alarms_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.alarms_empty_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(state.alarms, key = { it.id }) { alarm ->
                        PlayfulAlarmRowCard(
                            alarm = alarm,
                            nowMillis = state.nowMillis,
                            holidayPaused = state.profile.holidayPauseEnabled,
                            reducedMotion = state.profile.reducedMotionEnabled,
                            onToggle = { onToggleAlarm(alarm, it) },
                            onUndoSkip = { onUndoSkipAlarm(alarm) },
                            onEdit = { onOpenComposer(alarm) }
                        )
                    }
                }
            }
        }

        // Centered Floating Botanical Sage '+' Action Button (mirrors reference mockup)
        Surface(
            onClick = openNewAlarmComposer,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
                .size(64.dp)
                .shadow(10.dp, CircleShape)
                .testTag("add_alarm_fab")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create new alarm",
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }

    // Quick Mission Picker Sheet launched from Next Wakeup GAME tile
    val missionTargetAlarm = quickMissionAlarm
    if (missionTargetAlarm != null) {
        QuickMissionPickerSheet(
            selectedMission = MissionType.fromName(missionTargetAlarm.missionTypeName),
            selectedComboId = missionTargetAlarm.comboId,
            difficulty = MissionDifficulty.fromName(missionTargetAlarm.difficultyName),
            onSelectMission = { mission, diff ->
                onQuickUpdateMission(
                    missionTargetAlarm.copy(difficultyName = diff.name),
                    mission,
                    null
                )
                quickMissionAlarm = null
            },
            onSelectCombo = { comboId, diff ->
                onQuickUpdateMission(
                    missionTargetAlarm.copy(difficultyName = diff.name),
                    MissionType.fromName(missionTargetAlarm.missionTypeName),
                    comboId
                )
                quickMissionAlarm = null
            },
            onPracticeSelected = onPracticeMission,
            onDismiss = { quickMissionAlarm = null }
        )
    }

    // Quick Sound Picker Sheet launched from Next Wakeup SOUND tile
    val soundTargetAlarm = quickSoundAlarm
    if (soundTargetAlarm != null) {
        QuickSoundPickerSheet(
            selectedMode = WakeAudioMode.fromName(soundTargetAlarm.audioModeName),
            onSelectMode = { mode ->
                onQuickUpdateSound(soundTargetAlarm, mode)
                quickSoundAlarm = null
            },
            onDismiss = { quickSoundAlarm = null }
        )
    }
}

@Composable
private fun NextWakeupHeroCard(
    nextAlarm: AlarmEntity?,
    dayLabel: String,
    countdown: String,
    holidayPaused: Boolean,
    onEditNext: (AlarmEntity) -> Unit,
    onOpenGamePicker: (AlarmEntity) -> Unit,
    onOpenSoundPicker: (AlarmEntity) -> Unit,
    onSkipNext: (AlarmEntity) -> Unit,
    onResumeHoliday: () -> Unit,
    onCreateFirstAlarm: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_next_alarm_card")
    ) {
        when {
            holidayPaused -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_holiday_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = stringResource(R.string.home_holiday_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onResumeHoliday,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_resume_holiday_button")
                    ) {
                        Text(stringResource(R.string.home_resume_alarms))
                    }
                }
            }

            nextAlarm != null -> {
                val (timeStr, amPm) = formatTime12Hour(nextAlarm.hour, nextAlarm.minute)
                val missionType = MissionType.fromName(nextAlarm.missionTypeName)
                val missionTitle = MissionCombos.findById(nextAlarm.comboId)?.title ?: missionType.title
                val audioMode = WakeAudioMode.fromName(nextAlarm.audioModeName)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Row: Tomorrow + Countdown on left, giant 7:30 AM on right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditNext(nextAlarm) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dayLabel.ifBlank { "Upcoming" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (countdown.isNotBlank()) "Rings $countdown" else nextAlarm.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = timeStr,
                                style = ClockHeroNumeralStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = amPm,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }

                    // Bottom 2-Column Interactive Quick Tiles: [GAME] and [SOUND]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // GAME Quick Tile
                        Surface(
                            onClick = { onOpenGamePicker(nextAlarm) },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 114.dp)
                                .testTag("next_wakeup_game_tile")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "GAME",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.8.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = missionTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Change game",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.BottomEnd
                                ) {
                                    MissionTileArtwork(
                                        missionType = missionType,
                                        modifier = Modifier.size(width = 72.dp, height = 46.dp)
                                    )
                                }
                            }
                        }

                        // SOUND Quick Tile
                        Surface(
                            onClick = { onOpenSoundPicker(nextAlarm) },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 114.dp)
                                .testTag("next_wakeup_sound_tile")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "SOUND",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.8.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = audioMode.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Change sound",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.BottomEnd
                                ) {
                                    SoundBellArtwork(
                                        audioMode = audioMode,
                                        modifier = Modifier.size(width = 58.dp, height = 46.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact Skip Next strip at the bottom of the hero card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${nextAlarm.label} · ${WeekDayMask.formatSummary(nextAlarm.repeatDaysMask)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = { onSkipNext(nextAlarm) },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.testTag("home_skip_next_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.home_skip_next),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_no_active_alarm),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.home_no_active_alarm_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onCreateFirstAlarm,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_secondary_action_button")
                    ) {
                        Text(stringResource(R.string.home_add_alarm))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayfulAlarmRowCard(
    alarm: AlarmEntity,
    nowMillis: Long,
    holidayPaused: Boolean,
    reducedMotion: Boolean,
    onToggle: (Boolean) -> Unit,
    onUndoSkip: () -> Unit,
    onEdit: () -> Unit
) {
    val (timeText, amPm) = formatTime12Hour(alarm.hour, alarm.minute)
    val combo = MissionCombos.findById(alarm.comboId)
    val missionLabel = combo?.title ?: MissionType.fromName(alarm.missionTypeName).title
    val audioMode = WakeAudioMode.fromName(alarm.audioModeName)
    val repeatSummary = WeekDayMask.formatSummary(alarm.repeatDaysMask).replace("One-time", "Once")
    val hasActiveSkip = alarm.skipUntilMillis > nowMillis
    val active = alarm.enabled && !holidayPaused

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = if (active) 1.dp else 0.dp,
        shadowElevation = if (active) 1.dp else 0.dp,
        border = if (!active) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (active) 1f else 0.68f)
            .testTag("alarm_card_${alarm.id}")
            .clickable { onEdit() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        style = ClockRowNumeralStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = amPm,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                PlayfulAlarmSwitch(
                    checked = alarm.enabled,
                    onCheckedChange = onToggle,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.testTag("alarm_switch_${alarm.id}")
                )
            }

            // Compact wrapping icon metadata row: Calendar (Once) • Gamepad (Memory) • Bell (Digital Beep)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = repeatSummary,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = missionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = audioMode.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (active && hasActiveSkip) {
                    TextButton(
                        onClick = onUndoSkip,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("alarm_undo_skip_${alarm.id}")
                    ) {
                        Text("Undo Skip", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
