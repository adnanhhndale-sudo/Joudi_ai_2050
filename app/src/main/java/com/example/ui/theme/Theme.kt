package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val JoudDarkColorScheme = darkColorScheme(
    primary = CyberGreen,
    onPrimary = OnCyberGreen,
    primaryContainer = CyberGreenContainer,
    onPrimaryContainer = CyberGreenBright,
    secondary = CyberGreenDeep,
    onSecondary = OnCyberGreen,
    secondaryContainer = CyberGreenContainerSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = OfflineAmber,
    onTertiary = OnCyberGreen,
    tertiaryContainer = OfflineAmberContainer,
    onTertiaryContainer = OfflineAmber,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianBase,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = ErrorCoral,
    onError = ObsidianVoid,
    errorContainer = ErrorCoralContainer,
    onErrorContainer = ErrorCoral
)

private val JoudShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JoudAiTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = JoudDarkColorScheme,
            typography = JoudTypography,
            shapes = JoudShapes,
            content = content
        )
    }
}
