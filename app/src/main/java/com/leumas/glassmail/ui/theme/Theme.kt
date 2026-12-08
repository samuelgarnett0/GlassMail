package com.leumas.glassmail.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DefaultDeepBg = Color(0xFF060B10)
val SurfaceGlassDark = Color(0xFF0D161F)
val DefaultAccent = Color(0xFF56B4E9)
val TextPrimary = Color(0xFFF2F6FA)
val TextSecondary = Color(0xFF8EA3B5)

@Composable
fun GlassMailTheme(
    accentColor: Color = DefaultAccent,
    backgroundColor: Color = DefaultDeepBg,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color(0xFF04131D),
        secondary = Color(0xFF28485C),
        background = backgroundColor,
        surface = SurfaceGlassDark,
        onBackground = TextPrimary,
        onSurface = TextPrimary,
        onSurfaceVariant = TextSecondary
    )

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
