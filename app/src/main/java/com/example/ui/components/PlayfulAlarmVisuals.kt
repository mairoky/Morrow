package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalendarStreakDay
import com.example.model.MissionCategory
import com.example.model.MissionType
import com.example.model.WakeAudioMode
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.StreakFlameGold
import com.example.ui.theme.StreakFlameGoldDark
import com.example.ui.theme.StreakTrayDark
import com.example.ui.theme.StreakTrayLight
import com.example.ui.theme.SunriseBuddyCheek
import com.example.ui.theme.SunriseBuddyInk
import com.example.ui.theme.SunriseBuddyShellDark
import com.example.ui.theme.SunriseBuddyShellLight

/**
 * Custom Morrow Sunrise Buddy mascot rendered with crisp vector geometry.
 * Displays an awake smiling buddy on completed streak days or brand header,
 * and a cozy resting silhouette on upcoming/uncompleted streak slots.
 */
@Composable
fun MorrowSunriseBuddy(
    awake: Boolean,
    modifier: Modifier = Modifier,
    isHeaderMark: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val shellColor = if (isDark) SunriseBuddyShellDark else SunriseBuddyShellLight
    val restingFill = MaterialTheme.colorScheme.surfaceContainerHigh
    val restingOutline = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.56f

        if (isHeaderMark) {
            // Bold playful Botanical Sage mascot silhouette with golden sunrise crest & bright eyes
            val crestR = w * 0.14f
            drawCircle(
                color = tertiary,
                radius = crestR,
                center = Offset(cx, h * 0.16f)
            )
            // Side mini rays
            drawLine(
                color = secondary,
                start = Offset(cx - w * 0.28f, h * 0.22f),
                end = Offset(cx - w * 0.38f, h * 0.12f),
                strokeWidth = w * 0.08f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = secondary,
                start = Offset(cx + w * 0.28f, h * 0.22f),
                end = Offset(cx + w * 0.38f, h * 0.12f),
                strokeWidth = w * 0.08f,
                cap = StrokeCap.Round
            )
            // Rounded buddy body
            drawRoundRect(
                color = primary,
                topLeft = Offset(w * 0.10f, h * 0.24f),
                size = Size(w * 0.80f, h * 0.68f),
                cornerRadius = CornerRadius(w * 0.36f, w * 0.36f)
            )
            // Bright playful eyes
            val eyeY = h * 0.57f
            val eyeOffset = w * 0.17f
            val eyeR = w * 0.12f
            drawCircle(color = shellColor, radius = eyeR, center = Offset(cx - eyeOffset, eyeY))
            drawCircle(color = shellColor, radius = eyeR, center = Offset(cx + eyeOffset, eyeY))
            drawCircle(color = SunriseBuddyInk, radius = eyeR * 0.50f, center = Offset(cx - eyeOffset + eyeR * 0.12f, eyeY))
            drawCircle(color = SunriseBuddyInk, radius = eyeR * 0.50f, center = Offset(cx + eyeOffset + eyeR * 0.12f, eyeY))
            // Tiny beak / warm smile accent
            drawCircle(
                color = tertiary,
                radius = w * 0.06f,
                center = Offset(cx, h * 0.72f)
            )
            return@Canvas
        }

        if (awake) {
            // Soft warm drop shadow under awake sunrise buddy
            drawOval(
                color = primary.copy(alpha = 0.16f),
                topLeft = Offset(w * 0.14f, h * 0.80f),
                size = Size(w * 0.72f, h * 0.18f)
            )
            // Playful botanical sprout / sunrise crest on top
            drawOval(
                color = primary,
                topLeft = Offset(cx - w * 0.14f, h * 0.04f),
                size = Size(w * 0.16f, h * 0.18f)
            )
            drawOval(
                color = tertiary,
                topLeft = Offset(cx + w * 0.01f, h * 0.07f),
                size = Size(w * 0.14f, h * 0.15f)
            )
            // Rounded egg-sun body
            drawOval(
                color = shellColor,
                topLeft = Offset(w * 0.10f, h * 0.16f),
                size = Size(w * 0.80f, h * 0.74f)
            )
            drawOval(
                color = primary.copy(alpha = 0.22f),
                topLeft = Offset(w * 0.10f, h * 0.16f),
                size = Size(w * 0.80f, h * 0.74f),
                style = Stroke(width = w * 0.04f)
            )
            // Rosy cheeks
            val cheekY = cy + h * 0.07f
            drawCircle(
                color = SunriseBuddyCheek.copy(alpha = 0.45f),
                radius = w * 0.08f,
                center = Offset(cx - w * 0.22f, cheekY)
            )
            drawCircle(
                color = SunriseBuddyCheek.copy(alpha = 0.45f),
                radius = w * 0.08f,
                center = Offset(cx + w * 0.22f, cheekY)
            )
            // Expressive eyes with sparkle
            val eyeY = cy - h * 0.03f
            val eyeOffset = w * 0.15f
            val eyeR = w * 0.075f
            drawCircle(color = SunriseBuddyInk, radius = eyeR, center = Offset(cx - eyeOffset, eyeY))
            drawCircle(color = SunriseBuddyInk, radius = eyeR, center = Offset(cx + eyeOffset, eyeY))
            drawCircle(color = Color.White, radius = eyeR * 0.34f, center = Offset(cx - eyeOffset - eyeR * 0.24f, eyeY - eyeR * 0.24f))
            drawCircle(color = Color.White, radius = eyeR * 0.34f, center = Offset(cx + eyeOffset - eyeR * 0.24f, eyeY - eyeR * 0.24f))

            // Warm happy smile arc
            val smilePath = Path().apply {
                moveTo(cx - w * 0.11f, cy + h * 0.07f)
                quadraticTo(cx, cy + h * 0.17f, cx + w * 0.11f, cy + h * 0.07f)
            }
            drawPath(
                path = smilePath,
                color = SunriseBuddyInk,
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )
        } else {
            // Cozy resting egg-capsule silhouette
            drawOval(
                color = restingFill,
                topLeft = Offset(w * 0.14f, h * 0.24f),
                size = Size(w * 0.72f, h * 0.64f)
            )
            drawOval(
                color = restingOutline.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.14f, h * 0.24f),
                size = Size(w * 0.72f, h * 0.64f),
                style = Stroke(width = w * 0.035f)
            )
        }
    }
}

/**
 * Header Streak Flame counter styled like the reference mockup's vibrant top-right streak badge.
 */
@Composable
fun StreakFlameBadge(
    streakCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val flameColor = if (isDark) StreakFlameGoldDark else StreakFlameGold

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = flameColor.copy(alpha = if (isDark) 0.18f else 0.14f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("header_streak_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.LocalFireDepartment,
                contentDescription = "Wake-up streak",
                tint = flameColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = streakCount.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = flameColor
            )
        }
    }
}

/**
 * Playful 7-day Sunday-Saturday Sunrise Buddy streak nest inspired by the reference mockup.
 */
@Composable
fun WeeklySunriseStreakStrip(
    days: List<CalendarStreakDay>,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val trayBase = if (isDark) StreakTrayDark else StreakTrayLight
    val trayTop = MaterialTheme.colorScheme.surfaceContainerLow

    val displayDays = if (days.size == 7) days else {
        listOf("S", "M", "T", "W", "T", "F", "S").mapIndexed { i, init ->
            CalendarStreakDay("", init, init, isCompleted = false, isToday = i == 0, isFuture = i > 0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("weekly_sunrise_streak_strip")
    ) {
        // S M T W T F S day header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            displayDays.forEach { day ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.dayInitial,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (day.isToday || day.isCompleted) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        color = when {
                            day.isToday -> MaterialTheme.colorScheme.primary
                            day.isCompleted -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Connected nest tray with 7 Sunrise Buddy slots
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            // Soft sculpted pill recess behind the 7 tokens
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(trayTop, trayBase)
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                displayDays.forEach { day ->
                    val lift by animateDpAsState(
                        targetValue = if (day.isCompleted) (-3).dp else 0.dp,
                        animationSpec = if (reducedMotion) spring(stiffness = Spring.StiffnessHigh)
                        else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        label = "buddy_lift_${day.dateKey}"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .semantics {
                                contentDescription = "${day.fullDayName}: " + when {
                                    day.isCompleted -> "wake-up completed"
                                    day.isToday -> "today, not completed yet"
                                    else -> "not completed"
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        MorrowSunriseBuddy(
                            awake = day.isCompleted,
                            modifier = Modifier
                                .size(38.dp)
                                .offset(y = lift)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Today indicator dot aligned cleanly beneath the active day
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            displayDays.forEach { day ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (day.isToday) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Playful mini-illustration inside the Next Wakeup GAME tile (mirrors the golden memory board in the mockup).
 */
@Composable
fun MissionTileArtwork(
    missionType: MissionType,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        when (missionType.category) {
            MissionCategory.BRAIN_ACTIVATION -> {
                // Playful tilted 3x3 Memory Grid board in Morning Gold + Terracotta accent piece
                rotate(degrees = -12f, pivot = Offset(w * 0.62f, h * 0.65f)) {
                    val boardW = w * 0.66f
                    val boardH = h * 0.80f
                    val left = w * 0.32f
                    val top = h * 0.14f
                    drawRoundRect(
                        color = tertiary,
                        topLeft = Offset(left, top),
                        size = Size(boardW, boardH),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    )
                    val pad = boardW * 0.12f
                    val gap = boardW * 0.08f
                    val cellW = (boardW - pad * 2 - gap * 2) / 3f
                    val cellH = (boardH - pad * 2 - gap * 2) / 3f
                    for (r in 0..2) {
                        for (c in 0..2) {
                            val cellColor = if ((r == 0 && c == 1) || (r == 1 && c == 2)) {
                                Color.White.copy(alpha = 0.85f)
                            } else {
                                Color.Black.copy(alpha = 0.14f)
                            }
                            drawRoundRect(
                                color = cellColor,
                                topLeft = Offset(left + pad + c * (cellW + gap), top + pad + r * (cellH + gap)),
                                size = Size(cellW, cellH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
                // Playful floating terracotta tile piece beside the board
                rotate(degrees = 14f, pivot = Offset(w * 0.18f, h * 0.68f)) {
                    drawRoundRect(
                        color = secondary,
                        topLeft = Offset(w * 0.08f, h * 0.52f),
                        size = Size(w * 0.22f, h * 0.34f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            MissionCategory.GET_OUT_OF_BED -> {
                // Crisp scanner / movement target reticle in Botanical Sage & Terracotta
                val cx = w * 0.62f
                val cy = h * 0.54f
                val boxSize = minOf(w, h) * 0.68f
                drawRoundRect(
                    color = primary.copy(alpha = 0.16f),
                    topLeft = Offset(cx - boxSize / 2f, cy - boxSize / 2f),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(cx - boxSize * 0.30f, cy - boxSize * 0.30f),
                    size = Size(boxSize * 0.60f, boxSize * 0.60f),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = secondary,
                    radius = boxSize * 0.16f,
                    center = Offset(cx, cy)
                )
            }

            MissionCategory.MINDFULNESS -> {
                // Soft concentric breathing rings in Botanical Sage
                val cx = w * 0.64f
                val cy = h * 0.58f
                drawCircle(color = primary.copy(alpha = 0.16f), radius = h * 0.44f, center = Offset(cx, cy))
                drawCircle(color = primary.copy(alpha = 0.32f), radius = h * 0.30f, center = Offset(cx, cy))
                drawCircle(color = primary, radius = h * 0.15f, center = Offset(cx, cy))
            }

            MissionCategory.LEARNING -> {
                // Stacked flashcard pages in Sage + Gold
                rotate(degrees = -8f, pivot = Offset(w * 0.62f, h * 0.56f)) {
                    drawRoundRect(
                        color = surfaceHigh,
                        topLeft = Offset(w * 0.26f, h * 0.18f),
                        size = Size(w * 0.58f, h * 0.68f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
                rotate(degrees = 6f, pivot = Offset(w * 0.64f, h * 0.58f)) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(w * 0.34f, h * 0.20f),
                        size = Size(w * 0.56f, h * 0.68f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = Offset(w * 0.44f, h * 0.44f),
                        end = Offset(w * 0.78f, h * 0.44f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = tertiary,
                        start = Offset(w * 0.44f, h * 0.60f),
                        end = Offset(w * 0.68f, h * 0.60f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            MissionCategory.FUN_CREATIVITY -> {
                // Playful overlapping color dots
                drawCircle(color = tertiary, radius = h * 0.28f, center = Offset(w * 0.44f, h * 0.56f))
                drawCircle(color = primary, radius = h * 0.28f, center = Offset(w * 0.68f, h * 0.48f))
                drawCircle(color = secondary, radius = h * 0.22f, center = Offset(w * 0.56f, h * 0.72f))
            }
        }
    }
}

/**
 * Minimal sculptural bell artwork inside the Next Wakeup SOUND tile.
 */
@Composable
fun SoundBellArtwork(
    audioMode: WakeAudioMode,
    modifier: Modifier = Modifier
) {
    val bellFill = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    val accent = when (audioMode) {
        WakeAudioMode.DIGITAL_BEEP -> MaterialTheme.colorScheme.primary
        WakeAudioMode.MORNING_CHIME -> MaterialTheme.colorScheme.tertiary
        WakeAudioMode.GENTLE_FADE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
        WakeAudioMode.ENERGIZE -> MaterialTheme.colorScheme.secondary
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.58f

        // Sound wave arcs on the left/right of the bell
        drawArc(
            color = accent.copy(alpha = 0.55f),
            startAngle = -35f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.04f, h * 0.18f),
            size = Size(w * 0.42f, h * 0.52f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = accent.copy(alpha = 0.30f),
            startAngle = -40f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(cx + w * 0.02f, h * 0.10f),
            size = Size(w * 0.52f, h * 0.68f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Bell top knob
        drawCircle(
            color = bellFill,
            radius = w * 0.07f,
            center = Offset(cx, h * 0.16f)
        )
        // Bell dome body
        val bellPath = Path().apply {
            moveTo(cx - w * 0.24f, h * 0.74f)
            cubicTo(
                cx - w * 0.22f, h * 0.26f,
                cx - w * 0.14f, h * 0.18f,
                cx, h * 0.18f
            )
            cubicTo(
                cx + w * 0.14f, h * 0.18f,
                cx + w * 0.22f, h * 0.26f,
                cx + w * 0.24f, h * 0.74f
            )
            close()
        }
        drawPath(path = bellPath, color = bellFill)

        // Bell bottom rim
        drawRoundRect(
            color = bellFill,
            topLeft = Offset(cx - w * 0.28f, h * 0.70f),
            size = Size(w * 0.56f, h * 0.12f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )

        // Clapper dot in active mode accent
        drawCircle(
            color = accent,
            radius = w * 0.085f,
            center = Offset(cx, h * 0.85f)
        )
    }
}

/**
 * Clean, tactile Botanical Sage pill switch modeled after the reference mockup's friendly toggle.
 */
@Composable
fun PlayfulAlarmSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "alarm_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = if (reducedMotion) spring(stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "alarm_switch_thumb"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(trackColor)
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}
