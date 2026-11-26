package org.openguard.family.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CrimsonBg = Color(0xFF060000)
val CrimsonCard = Color(0xFF2B0001)
val CrimsonPrimary = Color(0xFFBF0C1C)
val CrimsonNeon = Color(0xFFEC4C5B)
val CrimsonButton = Color(0xFF930007)
val CrimsonText = Color(0xFFFFFFFF)
val CrimsonTextSecondary = Color(0xFFF1D1DB)

private val OpenGuardDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = CrimsonText,
    primaryContainer = CrimsonButton,
    onPrimaryContainer = CrimsonText,
    secondary = CrimsonNeon,
    onSecondary = CrimsonText,
    background = CrimsonBg,
    onBackground = CrimsonText,
    surface = CrimsonBg,
    onSurface = CrimsonText,
    surfaceVariant = CrimsonCard,
    onSurfaceVariant = CrimsonTextSecondary,
    outline = CrimsonNeon,
    outlineVariant = CrimsonNeon,
    error = CrimsonNeon,
    onError = CrimsonText
)

@Composable
fun OpenGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OpenGuardDarkColorScheme,
        content = content
    )
}
