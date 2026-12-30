package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CyberDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = CyberBgDark,
    secondary = NeonBlue,
    onSecondary = CyberTextMain,
    tertiary = NeonGreen,
    onTertiary = CyberBgDark,
    background = CyberBgDark,
    onBackground = CyberTextMain,
    surface = CyberSurface,
    onSurface = CyberTextMain,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = CyberTextMuted,
    error = NeonRed,
    onError = CyberTextMain
)

@Composable
fun AlMutaaqibTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = AlMutaaqibTypography,
        content = content
    )
}
