package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LuazDarkColorScheme = darkColorScheme(
    primary = LuazAmber,
    onPrimary = ClusterBg,
    primaryContainer = LuazAmberDim,
    onPrimaryContainer = LuazAmberBright,
    secondary = LuazGreen,
    onSecondary = ClusterBg,
    tertiary = LuazRed,
    onTertiary = TextPrimary,
    background = ClusterBg,
    onBackground = TextPrimary,
    surface = ClusterSurface,
    onSurface = TextPrimary,
    surfaceVariant = ClusterSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ClusterBezel,
    outlineVariant = DividerStroke,
    error = LuazRed,
    onError = TextPrimary
)

@Composable
fun LuazDashboardTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LuazDarkColorScheme,
        typography = Typography,
        content = content
    )
}
