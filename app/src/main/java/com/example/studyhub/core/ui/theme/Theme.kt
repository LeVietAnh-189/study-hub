package com.example.studyhub.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Giao diện tối: navy đậm, chữ sáng (mặc định). */
private val NavyDarkColors = darkColorScheme(
    primary = Color(0xFF4DA3FF),
    onPrimary = Color(0xFF003063),
    primaryContainer = Color(0xFF1B3A6B),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFFB9C7E9),
    onSecondary = Color(0xFF0A1F44),
    secondaryContainer = Color(0xFF1B3A6B),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = Color(0xFFFFD54F),
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = Color(0xFF5C4400),
    onTertiaryContainer = Color(0xFFFFE082),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF69000A),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0A1F44),
    onBackground = Color(0xFFE6ECF7),
    surface = Color(0xFF0F2547),
    onSurface = Color(0xFFE6ECF7),
    surfaceVariant = Color(0xFF1B3A6B),
    onSurfaceVariant = Color(0xFFB9C7E9),
    surfaceContainerLowest = Color(0xFF081833),
    surfaceContainerLow = Color(0xFF0C2140),
    surfaceContainer = Color(0xFF0F2547),
    surfaceContainerHigh = Color(0xFF142C54),
    surfaceContainerHighest = Color(0xFF1B3A6B),
    outline = Color(0xFF3E5C8F),
    outlineVariant = Color(0xFF2A4470),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE6ECF7),
    inverseOnSurface = Color(0xFF0A1F44),
    inversePrimary = Color(0xFF003063),
    surfaceTint = Color(0xFF4DA3FF),
)

/** Giao diện sáng: xanh nhạt, chữ đen. */
private val LightBlueColors = lightColorScheme(
    primary = Color(0xFF1D6FD1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFE3FA),
    onPrimaryContainer = Color(0xFF0A1F44),
    secondary = Color(0xFF33507A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E6F5),
    onSecondaryContainer = Color(0xFF0A1F44),
    tertiary = Color(0xFF8A6D00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE082),
    onTertiaryContainer = Color(0xFF3F2E00),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFE3F0FB),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFF5F9FF),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFDCEAF7),
    onSurfaceVariant = Color(0xFF3A4A63),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFCFF),
    surfaceContainer = Color(0xFFF5F9FF),
    surfaceContainerHigh = Color(0xFFEDF4FC),
    surfaceContainerHighest = Color(0xFFD6E6F5),
    outline = Color(0xFF7C93B8),
    outlineVariant = Color(0xFFB9CBE4),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF101418),
    inverseOnSurface = Color(0xFFF5F9FF),
    inversePrimary = Color(0xFF4DA3FF),
    surfaceTint = Color(0xFF1D6FD1),
)

@Composable
fun StudyHubTheme(
    darkTheme: Boolean = ThemeManager.isDark.value,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) NavyDarkColors else LightBlueColors,
        content = content,
    )
}