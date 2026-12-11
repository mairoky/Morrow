package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MorrowLightColorScheme = lightColorScheme(
    primary = BotanicalSage,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = DawnTerracotta,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = MorningGold,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = LinenBackground,
    onBackground = DeepMossText,
    surface = LinenSurface,
    onSurface = DeepMossText,
    surfaceVariant = OatSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = MistSurfaceHigh,
    surfaceContainerLow = StoneSurfaceContainer,
    surfaceContainer = OatSurfaceVariant,
    surfaceContainerHigh = SandSurfaceContainerHigh,
    outline = SandOutline,
    outlineVariant = WarmOutlineVariant,
    error = SoftClayError,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val MorrowDarkColorScheme = darkColorScheme(
    primary = SoftEucalyptus,
    onPrimary = OnSoftEucalyptus,
    primaryContainer = DarkSageContainer,
    onPrimaryContainer = OnDarkSageContainer,
    secondary = WarmPeachGlow,
    onSecondary = OnWarmPeachGlow,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = OnDarkTerracottaContainer,
    tertiary = SoftAmberGold,
    onTertiary = OnSoftAmberGold,
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = OnDarkGoldContainer,
    background = MidnightBackground,
    onBackground = AlabasterText,
    surface = MidnightSurface,
    onSurface = AlabasterText,
    surfaceVariant = PineCharcoalCard,
    onSurfaceVariant = SoftStoneText,
    surfaceContainerLowest = MidnightLowest,
    surfaceContainerLow = PineCharcoalCard,
    surfaceContainer = ElevatedPineCard,
    surfaceContainerHigh = PineSurfaceContainerHigh,
    outline = DeepOutline,
    outlineVariant = DeepOutlineVariant,
    error = SoftRoseError,
    onError = OnSoftRoseError,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val MorrowShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MorrowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    identityAccentLight: Color? = null,
    identityAccentDark: Color? = null,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseScheme = if (darkTheme) MorrowDarkColorScheme else MorrowLightColorScheme
    val accented = when {
        !darkTheme && identityAccentLight != null -> baseScheme.copy(secondary = identityAccentLight)
        darkTheme && identityAccentDark != null -> baseScheme.copy(secondary = identityAccentDark)
        else -> baseScheme
    }
    val colorScheme = if (!highContrast) {
        accented
    } else if (darkTheme) {
        accented.copy(
            background = Color.Black,
            surface = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = AlabasterText,
            outline = Color.White,
            outlineVariant = SoftStoneText
        )
    } else {
        accented.copy(
            background = Color.White,
            surface = Color.White,
            onBackground = Color.Black,
            onSurface = Color.Black,
            onSurfaceVariant = DeepMossText,
            outline = Color.Black,
            outlineVariant = DeepMossText
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MorrowTypography,
        shapes = MorrowShapes,
        content = content
    )
}
