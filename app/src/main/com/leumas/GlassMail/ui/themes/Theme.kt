package com.leumas.glassmail.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DeepObsidianBg = Color(0xFF060B10)
val SurfaceGlassDark = Color(0xFF0D161F)
val SurfaceGlassElevated = Color(0xFF13202C)
val IceBlueAccent = Color(0xFF56B4E9)
val MutedFrostTeal = Color(0xFF28485C)
val CrispGlassBorder = Color(0x339AD5F5)
val SubtleGlassBorder = Color(0x1FFFFFFF)
val TextPrimary = Color(0xFFF2F6FA)
val TextSecondary = Color(0xFF8EA3B5)

private val GlassDarkScheme = darkColorScheme(
    primary = IceBlueAccent,
    onPrimary = Color(0xFF04131D),
    secondary = MutedFrostTeal,
    background = DeepObsidianBg,
    surface = SurfaceGlassDark,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun GlassMailTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlassDarkScheme,
        content = content
    )
}
