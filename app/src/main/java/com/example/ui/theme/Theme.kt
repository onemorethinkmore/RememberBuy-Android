package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CleanWhiteColorScheme = lightColorScheme(
    primary = CoralCTA,
    onPrimary = OnCoralCTA,
    primaryContainer = BurntTerracotta,
    onPrimaryContainer = Color.White,
    secondary = EmeraldSolid,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF18A360),
    onSecondaryContainer = Color.White,
    tertiary = OceanBlueSolid,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF1F8FEB),
    onTertiaryContainer = Color.White,
    background = DarkEspressoBg,
    onBackground = WarmIvoryText,
    surface = DarkCardSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = WarmSandSubtext,
    surfaceContainerLowest = DarkEspressoBg,
    surfaceContainerLow = DarkCardSurface,
    surfaceContainer = DarkCardElevated,
    surfaceContainerHigh = Color(0xFFEDE9E2),
    surfaceContainerHighest = Color(0xFFE4DFD7),
    outline = WarmMutedHint,
    outlineVariant = DarkWarmBorder,
    error = CrimsonSolid,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEA),
    onErrorContainer = Color(0xFF7D2A22)
)

val StationeryShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CleanWhiteColorScheme,
        typography = Typography,
        shapes = StationeryShapes,
        content = content
    )
}
