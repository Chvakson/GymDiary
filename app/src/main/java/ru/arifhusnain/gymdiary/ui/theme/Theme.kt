package ru.arifhusnain.gymdiary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF062E6F),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF2A2A2E),
    onSurfaceVariant = Color(0xFFC4C7C5),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE8EAED),
    outline = Color(0xFF8E918F),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    surface = Color(0xFFF7F7F8),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE4E4E8),
    background = Color(0xFFF7F7F8),
    onBackground = Color(0xFF1C1B1F),
)

@Composable
fun GymDiaryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
