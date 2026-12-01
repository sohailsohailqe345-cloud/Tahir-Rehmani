package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SharuDarkColorScheme = darkColorScheme(
    primary = SharuGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = ChampagneGold,
    secondary = ChampagneGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = CharcoalCard,
    onSecondaryContainer = IvoryText,
    tertiary = AmberGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryText,
    surface = CharcoalBase,
    onSurface = IvoryText,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = WarmSilverText,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalBase,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = CharcoalCard,
    outline = GoldBorderSubtle,
    outlineVariant = CharcoalCard,
    error = ErrorCrimson,
    onError = ObsidianBlack
)

val SharuShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun SharuAiStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SharuDarkColorScheme,
        typography = Typography,
        shapes = SharuShapes,
        content = content
    )
}
