package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.data.local.ThemeMode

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

private val NexusLightColorScheme = lightColorScheme(
    primary = CyanLightPrimary,
    onPrimary = SlateLightSurface,
    primaryContainer = CyanLightContainer,
    onPrimaryContainer = CyanLightPrimary,
    secondary = AmberLightSecondary,
    onSecondary = SlateLightSurface,
    secondaryContainer = AmberLightContainer,
    onSecondaryContainer = AmberLightSecondary,
    tertiary = EmeraldLightTertiary,
    onTertiary = SlateLightSurface,
    tertiaryContainer = EmeraldLightContainer,
    onTertiaryContainer = EmeraldLightTertiary,
    error = CrimsonAlert,
    onError = SlateLightSurface,
    errorContainer = CrimsonContainer,
    onErrorContainer = SlateLightSurface,
    background = SlateLightCanvas,
    onBackground = SlateLightTextPrimary,
    surface = SlateLightSurface,
    onSurface = SlateLightTextPrimary,
    surfaceVariant = SlateLightContainer,
    onSurfaceVariant = SlateLightTextSecondary,
    surfaceContainerLowest = SlateLightSurface,
    surfaceContainerLow = SlateLightSurface,
    surfaceContainer = SlateLightContainer,
    surfaceContainerHigh = SlateLightContainerHigh,
    surfaceContainerHighest = SlateLightOutline,
    outline = SlateLightOutline,
    outlineVariant = SlateLightContainerHigh
)

@Composable
fun NexusSpaceTheme(
    themeMode: ThemeMode = ThemeMode.OBSIDIAN,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.OBSIDIAN -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) NexusDarkColorScheme else NexusLightColorScheme,
        typography = NexusTypography,
        shapes = NexusShapes,
        content = content
    )
}
