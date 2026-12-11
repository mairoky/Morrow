package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdFreeActiveBannerPill
import com.example.ads.AdaptiveBannerAdCard
import com.example.data.MissionTargetEntity
import com.example.missions.CameraTargetSetupSheet
import com.example.model.MissionCategory
import com.example.model.MissionCombo
import com.example.model.MissionCombos
import com.example.model.MissionDifficulty
import com.example.model.MissionType
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun MissionsScreen(
    state: MorrowUiState,
    onPracticeMission: (MissionType, MissionDifficulty) -> Unit,
    onPracticeCombo: (MissionCombo, MissionDifficulty) -> Unit,
    onApplyRecommendedToAlarm: (MissionType, MissionDifficulty) -> Unit,
    onSaveQrTarget: (label: String, barcodeValue: String) -> Unit,
    onSavePhotoTarget: (label: String, photoPath: String, fingerprint: String) -> Unit,
    onClearMissionTarget: (targetType: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<MissionCategory?>(null) }
    var selectedDifficulty by remember { mutableStateOf(state.adaptiveRecommendation.suggestedDifficulty) }
    var setupTargetType by remember { mutableStateOf<String?>(null) }
    var appliedToast by remember { mutableStateOf(false) }

    val filteredMissions = remember(selectedCategory) {
        if (selectedCategory == null) MissionType.entries
        else MissionType.entries.filter { it.category == selectedCategory }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = stringResource(R.string.missions_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${MissionType.entries.size} wake-up challenges across 5 categories, including QR and Photo Spot missions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Smart On-Device Mission Recommendation Banner
            item {
                val rec = state.missionRecommendation
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("mission_recommendation_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "RECOMMENDED FOR TOMORROW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = rec.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = rec.headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = rec.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPracticeMission(rec.mission, rec.difficulty) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("rec_try_now_button")
                            ) {
                                Text("Try Now")
                            }
                            if (state.alarms.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        onApplyRecommendedToAlarm(rec.mission, rec.difficulty)
                                        appliedToast = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("rec_apply_alarm_button")
                                ) {
                                    Text(if (appliedToast) "Applied to Alarm" else "Use on Next Alarm")
                                }
                            }
                        }
                    }
                }
            }

            // Ad-Free status celebration OR policy-compliant Adaptive Banner (never on Alarms tab)
            if (state.isAdFreeActive && state.adFreeRemainingLabel != null) {
                item(key = "missions_ad_free_pill") {
                    AdFreeActiveBannerPill(
                        remainingLabel = state.adFreeRemainingLabel,
                        streakShieldCount = state.streakShieldCount,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            } else {
                item(key = "missions_adaptive_banner") {
                    AdaptiveBannerAdCard(
                        canRequestAds = state.adState.canRequestAds,
                        isAdFreeActive = state.isAdFreeActive,
                        isUsingTestAds = state.adState.isUsingTestAds,
                        reducedMotion = state.profile.reducedMotionEnabled,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            // Camera Target Quick Setup Strip (QR / Barcode + Photo Spot)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CameraTargetTile(
                        icon = Icons.Default.QrCodeScanner,
                        title = "QR / Barcode",
                        subtitle = state.qrTarget?.label ?: "Not registered",
                        isConfigured = state.qrTarget != null && state.qrTarget.barcodeValue.isNotBlank(),
                        onClick = { setupTargetType = MissionTargetEntity.TYPE_QR_BARCODE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_qr_target_tile")
                    )
                    CameraTargetTile(
                        icon = Icons.Default.CameraAlt,
                        title = "Photo Spot",
                        subtitle = state.photoTarget?.label ?: "Not registered",
                        isConfigured = state.photoTarget != null && state.photoTarget.photoFingerprint.isNotBlank(),
                        onClick = { setupTargetType = MissionTargetEntity.TYPE_PHOTO_SPOT },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_photo_target_tile")
                    )
                }
            }

            // Difficulty Selector
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    MissionDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { selectedDifficulty = diff },
                            label = { Text("${diff.displayName} · ${diff.baseXp} XP") },
                            modifier = Modifier.testTag("difficulty_chip_${diff.name.lowercase()}")
                        )
                    }
                }
            }

            // Category Filter Bar
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${MissionType.entries.size})") }
                    )
                    MissionCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) },
                            modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // Horizontal Carousel of Multi-Step Combos
            if (selectedCategory == null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.missions_combos_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .semantics { heading() }
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(MissionCombos.all, key = { it.id }) { combo ->
                                val isIdentityMatch = combo.recommendedIdentity == state.identity
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (isIdentityMatch) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    tonalElevation = if (isIdentityMatch) 2.dp else 1.dp,
                                    modifier = Modifier.width(276.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = combo.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = "+${combo.bonusXp} XP",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily
                                                    ),
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = combo.steps.joinToString(" → ") { it.title },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = combo.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            minLines = 2
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        FilledTonalButton(
                                            onClick = { onPracticeCombo(combo, selectedDifficulty) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("practice_combo_${combo.id}")
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.missions_try_combo))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = selectedCategory?.displayName ?: stringResource(R.string.missions_all_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .semantics { heading() }
                )
            }

            // Grouped Mission Directory List
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        filteredMissions.forEachIndexed { index, mission ->
                            val targetNote = when (mission) {
                                MissionType.QR_SCAN -> state.qrTarget?.label?.let { "Target: $it" }
                                MissionType.PHOTO_MATCH -> state.photoTarget?.label?.let { "Spot: $it" }
                                else -> null
                            }
                            MissionListRow(
                                mission = mission,
                                recommendedForIdentity = mission in state.identity.recommendedMissions,
                                targetNote = targetNote,
                                onConfigureTarget = when (mission) {
                                    MissionType.QR_SCAN -> { { setupTargetType = MissionTargetEntity.TYPE_QR_BARCODE } }
                                    MissionType.PHOTO_MATCH -> { { setupTargetType = MissionTargetEntity.TYPE_PHOTO_SPOT } }
                                    else -> null
                                },
                                onPractice = { onPracticeMission(mission, selectedDifficulty) }
                            )
                            if (index < filteredMissions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    val activeSetupType = setupTargetType
    if (activeSetupType != null) {
        val existing = if (activeSetupType == MissionTargetEntity.TYPE_QR_BARCODE) {
            state.qrTarget
        } else {
            state.photoTarget
        }
        CameraTargetSetupSheet(
            targetType = activeSetupType,
            existingTarget = existing,
            onSaveQrTarget = onSaveQrTarget,
            onSavePhotoTarget = onSavePhotoTarget,
            onClearTarget = onClearMissionTarget,
            onDismiss = { setupTargetType = null }
        )
    }
}

@Composable
private fun CameraTargetTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isConfigured: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (isConfigured) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (isConfigured) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isConfigured) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isConfigured) "Edit" else "Set up",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MissionListRow(
    mission: MissionType,
    recommendedForIdentity: Boolean,
    targetNote: String?,
    onConfigureTarget: (() -> Unit)?,
    onPractice: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = missionIcon(mission),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mission.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (recommendedForIdentity) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Suggested",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = mission.shortDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = targetNote ?: "${mission.category.displayName} · ~${mission.estimatedSeconds}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (onConfigureTarget != null) {
                    Spacer(Modifier.width(6.dp))
                    TextButton(
                        onClick = onConfigureTarget,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = if (targetNote != null) "Change" else "Register",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        FilledTonalButton(
            onClick = onPractice,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("practice_mission_${mission.name.lowercase()}")
        ) {
            Text(stringResource(R.string.missions_practice))
        }
    }
}

private fun missionIcon(mission: MissionType): ImageVector = when (mission) {
    MissionType.QR_SCAN -> Icons.Default.QrCodeScanner
    MissionType.PHOTO_MATCH -> Icons.Default.CameraAlt
    else -> when (mission.category) {
        MissionCategory.BRAIN_ACTIVATION -> Icons.Default.Psychology
        MissionCategory.GET_OUT_OF_BED -> Icons.Default.DirectionsWalk
        MissionCategory.MINDFULNESS -> Icons.Default.SelfImprovement
        MissionCategory.LEARNING -> Icons.Default.MenuBook
        MissionCategory.FUN_CREATIVITY -> Icons.Default.Palette
    }
}
