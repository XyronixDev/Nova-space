package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.data.local.ThemeMode

private val CloneXLightColorScheme = lightColorScheme(
    primary = CloneXBlue,
    onPrimary = CloneXSurface,
    primaryContainer = CloneXBluePillBg,
    onPrimaryContainer = CloneXBlueDeep,
    secondary = CloneXViolet,
    onSecondary = CloneXSurface,
    secondaryContainer = ColorTokens.VioletTint,
    onSecondaryContainer = CloneXViolet,
    tertiary = EmeraldLightTertiary,
    onTertiary = CloneXSurface,
    tertiaryContainer = EmeraldLightContainer,
    onTertiaryContainer = EmeraldLightTertiary,
    error = CrimsonAlert,
    onError = CloneXSurface,
    errorContainer = ColorTokens.RedTint,
    onErrorContainer = CrimsonAlert,
    background = CloneXCanvas,
    onBackground = CloneXTextPrimary,
    surface = CloneXSurface,
    onSurface = CloneXTextPrimary,
    surfaceVariant = CloneXContainer,
    onSurfaceVariant = CloneXTextSecondary,
    surfaceContainerLowest = CloneXSurface,
    surfaceContainerLow = CloneXSurfaceSoft,
    surfaceContainer = CloneXSurface,
    surfaceContainerHigh = CloneXContainer,
    surfaceContainerHighest = CloneXContainerHigh,
    outline = CloneXOutline,
    outlineVariant = CloneXOutlineVariant
)

private object ColorTokens {
    val VioletTint = androidx.compose.ui.graphics.Color(0xFFEDE9FE)
    val RedTint = androidx.compose.ui.graphics.Color(0xFFFEE2E2)
}

private val NexusDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = HyperAmber,
    onSecondary = OnHyperAmber,
    secondaryContainer = HyperAmberContainer,
    onSecondaryContainer = HyperAmber,
    tertiary = EmeraldReady,
    onTertiary = OnEmerald,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldReady,
    error = CrimsonAlert,
    onError = OnCrimson,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert,
    background = ObsidianCanvas,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianContainerLow,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianContainerHigh,
    surfaceContainerHighest = ObsidianContainerHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

@Composable
fun NexusSpaceTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.OBSIDIAN -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) NexusDarkColorScheme else CloneXLightColorScheme,
        typography = NexusTypography,
        shapes = NexusShapes,
        content = content
    )
}
