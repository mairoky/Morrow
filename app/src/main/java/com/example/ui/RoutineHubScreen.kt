package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdaptiveBannerAdCard
import com.example.ads.MorningPerksCard
import com.example.data.MorningGoalEntity
import com.example.data.RoutineItemEntity
import com.example.model.MorningGoalCalculator
import com.example.ui.components.StreakFlameBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

/**
 * Unified Routine & Streaks tab combining Today's Priority, Morning Goals, Morning Checklist,
 * and Morrow's Streak / XP / Achievements dashboard inside a clean 2-segment switcher.
 */
@Composable
fun RoutineHubScreen(
    state: MorrowUiState,
    onToggleRoutine: (RoutineItemEntity) -> Unit,
    onAddRoutineItem: (String, Int) -> Unit,
    onDeleteRoutineItem: (RoutineItemEntity) -> Unit,
    onToggleMorningGoal: (MorningGoalEntity) -> Unit,
    onAddMorningGoal: (String, Int) -> Unit,
    onDeleteMorningGoal: (MorningGoalEntity) -> Unit,
    onSaveIntention: (String) -> Unit,
    onWatchAdForStreakShield: () -> Unit,
    onWatchAdForAdFreePass: () -> Unit
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Progress & Badges

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Shared top segmented header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.nav_routine),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Lv ${state.levelProgress.level} · ${state.levelProgress.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StreakFlameBadge(
                    streakCount = state.profile.currentStreak,
                    onClick = { selectedSegment = 1 }
                )
            }

            // Soft pill segmented toggle: Today | Streaks & Badges
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RoutineSegmentPill(
                        label = "Today",
                        selected = selectedSegment == 0,
                        onClick = { selectedSegment = 0 },
                        testTag = "routine_tab_today",
                        modifier = Modifier.weight(1f)
                    )
                    RoutineSegmentPill(
                        label = "Streaks & Badges",
                        selected = selectedSegment == 1,
                        onClick = { selectedSegment = 1 },
                        testTag = "routine_tab_progress",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (selectedSegment == 0) {
            TodayRoutineSection(
                state = state,
                onToggleRoutine = onToggleRoutine,
                onAddRoutineItem = onAddRoutineItem,
                onDeleteRoutineItem = onDeleteRoutineItem,
                onToggleMorningGoal = onToggleMorningGoal,
                onAddMorningGoal = onAddMorningGoal,
                onDeleteMorningGoal = onDeleteMorningGoal,
                onSaveIntention = onSaveIntention,
                onWatchAdForStreakShield = onWatchAdForStreakShield,
                onWatchAdForAdFreePass = onWatchAdForAdFreePass
            )
        } else {
            ProgressScreen(state = state)
        }
    }
}

@Composable
private fun RoutineSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest
        else MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .height(44.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TodayRoutineSection(
    state: MorrowUiState,
    onToggleRoutine: (RoutineItemEntity) -> Unit,
    onAddRoutineItem: (String, Int) -> Unit,
    onDeleteRoutineItem: (RoutineItemEntity) -> Unit,
    onToggleMorningGoal: (MorningGoalEntity) -> Unit,
    onAddMorningGoal: (String, Int) -> Unit,
    onDeleteMorningGoal: (MorningGoalEntity) -> Unit,
    onSaveIntention: (String) -> Unit,
    onWatchAdForStreakShield: () -> Unit,
    onWatchAdForAdFreePass: () -> Unit
) {
    var showIntentionDialog by remember { mutableStateOf(false) }
    var showAddRoutineDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }

    val completedRoutineCount = state.routineItems.count { it.completedDate == state.todayDateKey }
    val intentionForToday = if (state.profile.todayIntentionDate == state.todayDateKey) {
        state.profile.todayIntention
    } else ""

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Compact Rhythm Metrics Strip
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoutineMetricCell(
                            value = "${state.profile.currentStreak}",
                            label = stringResource(R.string.progress_streak_days),
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        RoutineMetricCell(
                            value = "${state.profile.totalXp}",
                            label = "Total XP",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        RoutineMetricCell(
                            value = "$completedRoutineCount/${state.routineItems.size}",
                            label = "Checklist",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Today's Priority Accent Card
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .testTag("home_intention_card")
                        .clickable { showIntentionDialog = true }
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_daily_intention).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = intentionForToday.ifBlank {
                                stringResource(R.string.home_intention_placeholder)
                            },
                            style = if (intentionForToday.isNotBlank()) MaterialTheme.typography.titleMedium
                            else MaterialTheme.typography.bodyLarge,
                            color = if (intentionForToday.isNotBlank()) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showIntentionDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit today's priority",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Morning Goals Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Morning Goals",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Weekly habits to check in on after waking",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { showAddGoalDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_add_goal_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Goal")
                        }
                    }

                    if (state.morningGoals.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No morning goals yet. Add a weekly habit like \"Sunlight walk\" or \"No phone for 20 min\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                state.morningGoals.forEachIndexed { index, goal ->
                                    val progress = MorningGoalCalculator.computeProgress(goal, state.todayDateKey)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("morning_goal_${goal.id}")
                                            .semantics {
                                                stateDescription = if (progress.isDoneToday) {
                                                    "Checked in today, ${progress.completedThisWeek} of ${progress.targetDaysPerWeek} days this week"
                                                } else {
                                                    "Not checked in today, ${progress.completedThisWeek} of ${progress.targetDaysPerWeek} days this week"
                                                }
                                            }
                                            .clickable { onToggleMorningGoal(goal) }
                                            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (progress.isDoneToday) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                                contentDescription = if (progress.isDoneToday) "Completed today" else "Mark done today",
                                                tint = if (progress.isDoneToday) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = goal.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = "${progress.completedThisWeek}/${progress.targetDaysPerWeek} days this week" +
                                                        if (goal.currentStreak > 0) " · ${goal.currentStreak}d streak" else "",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily
                                                    ),
                                                    color = if (progress.isDoneToday) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteMorningGoal(goal) },
                                                modifier = Modifier.testTag("delete_goal_${goal.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove goal ${goal.title}",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { progress.weeklyFraction },
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 34.dp, end = 12.dp)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                    }
                                    if (index < state.morningGoals.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Morning Checklist Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_morning_routine),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = stringResource(R.string.home_morning_routine_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { showAddRoutineDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_add_routine_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.home_add_routine_step))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.routineItems.isEmpty()) {
                            Text(
                                text = stringResource(R.string.home_routine_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                state.routineItems.forEachIndexed { index, item ->
                                    val done = item.completedDate == state.todayDateKey
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("routine_item_${item.id}")
                                            .clickable { onToggleRoutine(item) }
                                            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (done) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                            contentDescription = if (done) "Completed" else "Not completed",
                                            tint = if (done) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${item.durationMinutes}m",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        IconButton(
                                            onClick = { onDeleteRoutineItem(item) },
                                            modifier = Modifier.testTag("delete_routine_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove ${item.title}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (index < state.routineItems.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Opt-in Rewarded Ad Perks (Streak Shield + 24-Hour Ad-Free Pass)
            item(key = "routine_morning_perks") {
                MorningPerksCard(
                    streakShieldCount = state.streakShieldCount,
                    adFreeRemainingLabel = state.adFreeRemainingLabel,
                    shieldSavedToday = state.shieldSavedToday,
                    canRequestAds = state.adState.canRequestAds,
                    isUsingTestAds = state.adState.isUsingTestAds,
                    rewardedStatus = state.adState.rewardedStatus,
                    reducedMotion = state.profile.reducedMotionEnabled,
                    onWatchForStreakShield = onWatchAdForStreakShield,
                    onWatchForAdFreePass = onWatchAdForAdFreePass
                )
            }

            // Policy-compliant Adaptive Banner (collapses to 0dp when Ad-Free Pass is active or offline)
            item(key = "routine_adaptive_banner") {
                AdaptiveBannerAdCard(
                    canRequestAds = state.adState.canRequestAds,
                    isAdFreeActive = state.isAdFreeActive,
                    isUsingTestAds = state.adState.isUsingTestAds,
                    reducedMotion = state.profile.reducedMotionEnabled
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showIntentionDialog) {
        var draft by remember(intentionForToday) { mutableStateOf(intentionForToday) }
        AlertDialog(
            onDismissRequest = { showIntentionDialog = false },
            title = { Text(stringResource(R.string.home_daily_intention)) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("One main thing to finish today...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveIntention(draft)
                        showIntentionDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showIntentionDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddRoutineDialog) {
        var title by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("5") }
        AlertDialog(
            onDismissRequest = { showAddRoutineDialog = false },
            title = { Text("Add Checklist Step") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Step name") },
                        placeholder = { Text("e.g., Drink water & open curtains") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mins,
                        onValueChange = { mins = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onAddRoutineItem(title, mins.toIntOrNull() ?: 5)
                        showAddRoutineDialog = false
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRoutineDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddGoalDialog) {
        var goalTitle by remember { mutableStateOf("") }
        var targetDays by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { showAddGoalDialog = false },
            title = { Text("Add Morning Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = goalTitle,
                        onValueChange = { goalTitle = it },
                        label = { Text("Goal") },
                        placeholder = { Text("e.g., 10 min daylight walk") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Weekly target: $targetDays days / week",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 4, 5, 6, 7).forEach { days ->
                            FilterChip(
                                selected = targetDays == days,
                                onClick = { targetDays = days },
                                label = { Text("${days}d") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = goalTitle.isNotBlank(),
                    onClick = {
                        onAddMorningGoal(goalTitle, targetDays)
                        showAddGoalDialog = false
                    }
                ) { Text("Save Goal") }
            },
            dismissButton = {
                TextButton(onClick = { showAddGoalDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RoutineMetricCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 2.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
