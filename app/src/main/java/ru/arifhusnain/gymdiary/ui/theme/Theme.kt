package ru.arifhusnain.gymdiary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import ru.arifhusnain.gymdiary.data.model.ThemeMode

private val Emerald = Color(0xFF10B981)
private val EmeraldBright = Color(0xFF34D399)
private val EmeraldDeep = Color(0xFF059669)
private val Black = Color(0xFF000000)
private val NearBlack = Color(0xFF0A0A0A)
private val Charcoal = Color(0xFF161616)
private val White = Color(0xFFFFFFFF)
private val OffWhite = Color(0xFFF4F4F5)

private val DarkColors = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = Black,
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Emerald,
    onSecondary = Black,
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = EmeraldDeep,
    onTertiary = White,
    tertiaryContainer = Color(0xFF022C22),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = Black,
    onBackground = White,
    surface = NearBlack,
    onSurface = White,
    surfaceVariant = Charcoal,
    onSurfaceVariant = Color(0xFFE4E4E7),
    surfaceTint = Emerald,
    inverseSurface = OffWhite,
    inverseOnSurface = Black,
    inversePrimary = EmeraldDeep,
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0xFF27272A),
    error = Color(0xFFF87171),
    onError = Black,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
    scrim = Black,
)

private val LightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF022C22),
    secondary = Emerald,
    onSecondary = Black,
    secondaryContainer = Color(0xFFA7F3D0),
    onSecondaryContainer = Color(0xFF022C22),
    tertiary = Color(0xFF064E3B),
    onTertiary = White,
    tertiaryContainer = Color(0xFFECFDF5),
    onTertiaryContainer = Black,
    background = White,
    onBackground = Black,
    surface = OffWhite,
    onSurface = Black,
    surfaceVariant = Color(0xFFE4E4E7),
    onSurfaceVariant = Color(0xFF27272A),
    surfaceTint = EmeraldDeep,
    inverseSurface = NearBlack,
    inverseOnSurface = White,
    inversePrimary = EmeraldBright,
    outline = Color(0xFFA1A1AA),
    outlineVariant = Color(0xFFD4D4D8),
    error = Color(0xFFB91C1C),
    onError = White,
    errorContainer = Color(0xFFFECACA),
    onErrorContainer = Color(0xFF7F1D1D),
    scrim = Black,
)

@Composable
fun GymDiaryTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
