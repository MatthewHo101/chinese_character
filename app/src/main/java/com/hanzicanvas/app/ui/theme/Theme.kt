package com.hanzicanvas.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Vermilion = Color(0xFFB83B2A)
val VermilionDark = Color(0xFFE06D5B)
val RicePaper = Color(0xFFFAF7F2)
val WarmSurface = Color(0xFFF2ECE1)
val InkBlack = Color(0xFF1F2421)
val JadeGreen = Color(0xFF2E6F56)

private val LightColors = lightColorScheme(
    primary = Vermilion,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF9DCD7),
    onPrimaryContainer = Color(0xFF410E08),
    secondary = JadeGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2ECE0),
    onSecondaryContainer = Color(0xFF0A3324),
    background = RicePaper,
    onBackground = InkBlack,
    surface = Color.White,
    onSurface = InkBlack,
    surfaceVariant = WarmSurface,
    onSurfaceVariant = Color(0xFF524B44),
    outline = Color(0xFFD6CEC2)
)

private val DarkColors = darkColorScheme(
    primary = VermilionDark,
    onPrimary = Color(0xFF3E0B05),
    primaryContainer = Color(0xFF5F1B12),
    onPrimaryContainer = Color(0xFFFFDAD4),
    secondary = Color(0xFF83CFAF),
    onSecondary = Color(0xFF003826),
    secondaryContainer = Color(0xFF1B513D),
    onSecondaryContainer = Color(0xFFC5F0DC),
    background = Color(0xFF161614),
    onBackground = Color(0xFFEDE8DF),
    surface = Color(0xFF1E1E1B),
    onSurface = Color(0xFFEDE8DF),
    surfaceVariant = Color(0xFF2B2925),
    onSurfaceVariant = Color(0xFFC7BFB3),
    outline = Color(0xFF4A463F)
)

@Composable
fun HanziCanvasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
