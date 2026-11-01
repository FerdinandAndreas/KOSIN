package com.kosin.app.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val KosinColorScheme = lightColorScheme(
    primary = KosinPrimary,
    onPrimary = KosinSurface,
    primaryContainer = KosinPrimaryLight,
    onPrimaryContainer = KosinPrimaryDark,
    secondary = KosinPrimaryGradientEnd,
    onSecondary = KosinSurface,
    background = KosinBackground,
    onBackground = KosinTextPrimary,
    surface = KosinSurface,
    onSurface = KosinTextPrimary,
    surfaceVariant = KosinSurfaceVariant,
    onSurfaceVariant = KosinTextSecondary,
    outline = KosinBorder
)

@Composable
fun KosinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KosinColorScheme,
        typography = KosinTypography,
        content = content
    )
}
