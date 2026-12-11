package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.StreakFlameGold
import com.example.ui.theme.StreakFlameGoldDark
import com.example.ui.theme.WheelFocusNumeralStyle
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure geometry and circular time conversion helpers for the Curved Dual-Wheel Time Picker.
 */
object CurvedWheelMath {
    fun wrapIndex(index: Int, count: Int): Int {
        if (count <= 0) return 0
        val mod = index % count
        return if (mod < 0) mod + count else mod
    }

    fun from24Hour(hour24: Int): Pair<Int, Boolean> {
        val clamped = hour24.coerceIn(0, 23)
        val isPm = clamped >= 12
        val hour12 = when {
            clamped == 0 -> 12
            clamped > 12 -> clamped - 12
            else -> clamped
        }
        return hour12 to isPm
    }

    fun to24Hour(hour12: Int, isPm: Boolean): Int {
        val normalized = hour12.coerceIn(1, 12)
        return when {
            !isPm && normalized == 12 -> 0
            !isPm -> normalized
            normalized == 12 -> 12
            else -> normalized + 12
        }
    }

    /**
     * Returns an outward horizontal curve factor [0..1] based on vertical slot delta from center.
     * At center (delta == 0) offset is 0; at ±3 slots it bends gracefully outward along a parabola.
     */
    fun arcOutwardFactor(deltaFromCenter: Float): Float {
        val normalized = (abs(deltaFromCenter) / 3.1f).coerceIn(0f, 1.35f)
        return normalized * normalized
    }

    fun slotAlpha(deltaFromCenter: Float): Float {
        val d = abs(deltaFromCenter)
        return when {
            d < 0.25f -> 1f
            d < 1.5f -> (1f - (d - 0.25f) * 0.44f).coerceIn(0.35f, 1f)
            else -> (0.45f - (d - 1.5f) * 0.16f).coerceIn(0.14f, 0.45f)
        }
    }

    fun slotScale(deltaFromCenter: Float): Float {
        val d = abs(deltaFromCenter)
        return (1f - d * 0.11f).coerceIn(0.64f, 1f)
    }
}

/**
 * Playful opposing curved dual-wheel time selector inspired by the reference design.
 * Hours curve inward on the left, minutes curve inward on the right, converging on a
 * bold center focal readout crowned by a Morning Gold diamond indicator and AM/PM toggle.
 */
@Composable
fun CurvedDualWheelTimePicker(
    hour24: Int,
    minute: Int,
    reducedMotion: Boolean,
    onTimeChanged: (newHour24: Int, newMinute: Int) -> Unit,
    modifier: Modifier = Modifier,
    wheelHeight: androidx.compose.ui.unit.Dp = 310.dp
) {
    val (initialHour12, initialIsPm) = CurvedWheelMath.from24Hour(hour24)
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val diamondColor = if (isDark) StreakFlameGoldDark else StreakFlameGold
    val trackColor = MaterialTheme.colorScheme.surfaceContainerLow

    val hourIndex = (initialHour12 - 1).coerceIn(0, 11)
    val minuteIndex = minute.coerceIn(0, 59)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(wheelHeight),
            contentAlignment = Alignment.Center
        ) {
            val totalWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val totalHeightPx = with(LocalDensity.current) { maxHeight.toPx() }
            val arcTrackStroke = with(LocalDensity.current) { 58.dp.toPx() }

            // Sculpted opposing curved arc backdrop tracks
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = totalHeightPx * 0.62f
                val leftCircleCenterX = totalWidthPx * 0.30f - radius
                val rightCircleCenterX = totalWidthPx * 0.70f + radius
                val centerY = totalHeightPx * 0.50f

                drawArc(
                    color = trackColor,
                    startAngle = -54f,
                    sweepAngle = 108f,
                    useCenter = false,
                    topLeft = Offset(leftCircleCenterX - radius, centerY - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = arcTrackStroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = trackColor,
                    startAngle = 126f,
                    sweepAngle = 108f,
                    useCenter = false,
                    topLeft = Offset(rightCircleCenterX - radius, centerY - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = arcTrackStroke, cap = StrokeCap.Round)
                )
            }

            // Left curved Hour wheel (01..12)
            CurvedArcColumn(
                selectedIndex = hourIndex,
                itemCount = 12,
                curveLeftSide = true,
                reducedMotion = reducedMotion,
                labelForIndex = { idx -> String.format(Locale.US, "%02d", idx + 1) },
                accessibilityPrefix = "Hour",
                testTag = "curved_hour_wheel",
                onIndexSelected = { newIdx ->
                    val nextHour24 = CurvedWheelMath.to24Hour(newIdx + 1, initialIsPm)
                    onTimeChanged(nextHour24, minuteIndex)
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(0.46f)
                    .fillMaxHeight()
            )

            // Right curved Minute wheel (00..59)
            CurvedArcColumn(
                selectedIndex = minuteIndex,
                itemCount = 60,
                curveLeftSide = false,
                reducedMotion = reducedMotion,
                labelForIndex = { idx -> String.format(Locale.US, "%02d", idx) },
                accessibilityPrefix = "Minute",
                testTag = "curved_minute_wheel",
                onIndexSelected = { newIdx ->
                    onTimeChanged(hour24, newIdx)
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.46f)
                    .fillMaxHeight()
            )

            // Center Morning Gold rounded diamond indicator above the colon
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-62).dp)
                    .size(34.dp)
                    .rotate(45f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(diamondColor)
            )

            // Crisp center colon aligned with the two focal numerals
            Text(
                text = ":",
                style = WheelFocusNumeralStyle.copy(fontSize = 42.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-3).dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        // Tappable AM / PM Pill Toggle
        Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AmPmTogglePill(
                label = "AM",
                selected = !initialIsPm,
                onClick = {
                    val nextHour24 = CurvedWheelMath.to24Hour(initialHour12, isPm = false)
                    onTimeChanged(nextHour24, minuteIndex)
                },
                testTag = "wheel_am_button"
            )
            AmPmTogglePill(
                label = "PM",
                selected = initialIsPm,
                onClick = {
                    val nextHour24 = CurvedWheelMath.to24Hour(initialHour12, isPm = true)
                    onTimeChanged(nextHour24, minuteIndex)
                },
                testTag = "wheel_pm_button"
            )
        }
    }
}

@Composable
private fun AmPmTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun CurvedArcColumn(
    selectedIndex: Int,
    itemCount: Int,
    curveLeftSide: Boolean,
    reducedMotion: Boolean,
    labelForIndex: (Int) -> String,
    accessibilityPrefix: String,
    testTag: String,
    onIndexSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val slotSpacingPx = with(density) { 46.dp.toPx() }
    val maxArcBendPx = with(density) { 64.dp.toPx() }
    val focalEdgeInsetPx = with(density) { 18.dp.toPx() }

    val scrollPosition = remember { Animatable(selectedIndex.toFloat()) }
    var lastHapticIndex by remember { mutableIntStateOf(selectedIndex) }

    // Keep external updates (e.g. from keyboard TimeInput or switching alarms) synced smoothly
    LaunchedEffect(selectedIndex) {
        val currentWrapped = CurvedWheelMath.wrapIndex(scrollPosition.value.roundToInt(), itemCount)
        if (currentWrapped != selectedIndex) {
            scrollPosition.snapTo(selectedIndex.toFloat())
            lastHapticIndex = selectedIndex
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .semantics {
                contentDescription = "$accessibilityPrefix wheel, selected ${labelForIndex(selectedIndex)}"
            }
            .testTag(testTag)
            .pointerInput(itemCount, reducedMotion) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val deltaSlots = -dragAmount / slotSpacingPx
                        scope.launch {
                            val nextVal = scrollPosition.value + deltaSlots
                            scrollPosition.snapTo(nextVal)
                            val snapped = CurvedWheelMath.wrapIndex(nextVal.roundToInt(), itemCount)
                            if (snapped != lastHapticIndex) {
                                lastHapticIndex = snapped
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onIndexSelected(snapped)
                            }
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            val target = scrollPosition.value.roundToInt().toFloat()
                            if (reducedMotion) {
                                scrollPosition.snapTo(target)
                            } else {
                                scrollPosition.animateTo(
                                    targetValue = target,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                            val finalIdx = CurvedWheelMath.wrapIndex(target.roundToInt(), itemCount)
                            onIndexSelected(finalIdx)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val basePos = scrollPosition.value
        val centerAnchor = basePos.roundToInt()
        val halfWidthPx = with(density) { (maxWidth / 2f).toPx() }

        for (slotOffset in -3..3) {
            val virtualIndex = centerAnchor + slotOffset
            val wrappedIndex = CurvedWheelMath.wrapIndex(virtualIndex, itemCount)
            val delta = virtualIndex - basePos // negative = above center, positive = below center

            val yPx = delta * slotSpacingPx
            val bendFactor = CurvedWheelMath.arcOutwardFactor(delta)
            // Left wheel sits closer to center-right at delta=0 and bends LEFT as |delta| increases.
            // Right wheel sits closer to center-left at delta=0 and bends RIGHT as |delta| increases.
            val xPx = if (curveLeftSide) {
                (halfWidthPx - focalEdgeInsetPx - with(density) { 26.dp.toPx() }) - bendFactor * maxArcBendPx
            } else {
                -(halfWidthPx - focalEdgeInsetPx - with(density) { 26.dp.toPx() }) + bendFactor * maxArcBendPx
            }

            val isFocused = abs(delta) < 0.45f
            val alpha = CurvedWheelMath.slotAlpha(delta)
            val scale = CurvedWheelMath.slotScale(delta)

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .scale(scale)
                    .alpha(alpha)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        scope.launch {
                            val target = virtualIndex.toFloat()
                            if (reducedMotion) {
                                scrollPosition.snapTo(target)
                            } else {
                                scrollPosition.animateTo(
                                    targetValue = target,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            lastHapticIndex = wrappedIndex
                            onIndexSelected(wrappedIndex)
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelForIndex(wrappedIndex),
                    style = if (isFocused) {
                        WheelFocusNumeralStyle
                    } else {
                        WheelFocusNumeralStyle.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    color = if (isFocused) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
