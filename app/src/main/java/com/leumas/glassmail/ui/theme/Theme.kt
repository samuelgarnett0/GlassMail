package com.leumas.glassmail.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.model.AppearanceMode
import com.leumas.glassmail.model.GlassThemeConfig
import kotlinx.coroutines.delay
import java.time.LocalTime

val DefaultAccent = Color(0xFF56B4E9)

/** Text on top of an accent-coloured button. */
val OnAccent = Color(0xFF04131D)

/** Warning red for spam / scam mail; deliberately the same in every theme and accent. */
val ScamRed = Color(0xFFFF2D4B)

/** Day and night looks of one colour theme. */
private class ThemeColors(
    val night: List<Color>,
    val nightGlass: Color,
    val day: List<Color>,
    val dayGlass: Color,
    val dayInk: Color
)

private fun colorsFor(preset: AppBackgroundPreset): ThemeColors = when (preset) {
    AppBackgroundPreset.OBSIDIAN_FLOW -> ThemeColors(
        night = listOf(Color(0xFF07111B), Color(0xFF0B1826), Color(0xFF050A10)),
        nightGlass = Color(0xFF0E1B27),
        day = listOf(Color(0xFFE4F0FA), Color(0xFFD3E5F5), Color(0xFFF2F7FC)),
        dayGlass = Color(0xFFF8FBFF),
        dayInk = Color(0xFF0E1C2A)
    )
    AppBackgroundPreset.DEEP_OCEAN -> ThemeColors(
        night = listOf(Color(0xFF041824), Color(0xFF08283B), Color(0xFF040D14)),
        nightGlass = Color(0xFF0B2433),
        day = listOf(Color(0xFFD8F1F5), Color(0xFFBFE6EE), Color(0xFFEEF9FB)),
        dayGlass = Color(0xFFF5FDFE),
        dayInk = Color(0xFF0A2229)
    )
    AppBackgroundPreset.AURORA -> ThemeColors(
        night = listOf(Color(0xFF0B0F24), Color(0xFF181143), Color(0xFF06121A)),
        nightGlass = Color(0xFF151632),
        day = listOf(Color(0xFFECE6FF), Color(0xFFDDF3EF), Color(0xFFF7F5FF)),
        dayGlass = Color(0xFFFBFAFF),
        dayInk = Color(0xFF1A1533)
    )
    AppBackgroundPreset.AMBER_DUSK -> ThemeColors(
        night = listOf(Color(0xFF1A130C), Color(0xFF141822), Color(0xFF070A0F)),
        nightGlass = Color(0xFF1C1A1C),
        day = listOf(Color(0xFFFFEBD6), Color(0xFFFCDCCB), Color(0xFFFFF7EE)),
        dayGlass = Color(0xFFFFFBF6),
        dayInk = Color(0xFF2A1A10)
    )
    AppBackgroundPreset.SAKURA -> ThemeColors(
        night = listOf(Color(0xFF1A0D16), Color(0xFF241325), Color(0xFF0B070C)),
        nightGlass = Color(0xFF221422),
        day = listOf(Color(0xFFFFE9F1), Color(0xFFF8DDEA), Color(0xFFFFF7FA)),
        dayGlass = Color(0xFFFFFAFC),
        dayInk = Color(0xFF2B1220)
    )
    AppBackgroundPreset.FOREST -> ThemeColors(
        night = listOf(Color(0xFF08140F), Color(0xFF0E2219), Color(0xFF050B08)),
        nightGlass = Color(0xFF10211A),
        day = listOf(Color(0xFFE5F3E7), Color(0xFFD3EBD8), Color(0xFFF4FAF4)),
        dayGlass = Color(0xFFF9FDF9),
        dayInk = Color(0xFF10241A)
    )
    AppBackgroundPreset.PURE_VOID -> ThemeColors(
        night = listOf(Color(0xFF030508), Color(0xFF06090F), Color(0xFF020305)),
        nightGlass = Color(0xFF0D0F12),
        day = listOf(Color(0xFFF1F1F3), Color(0xFFE6E6EA), Color(0xFFFAFAFA)),
        dayGlass = Color(0xFFFFFFFF),
        dayInk = Color(0xFF111114)
    )
}

/**
 * The resolved look for this moment: a blend between the theme's night and day colours.
 * [daylight] is 0 at night, 1 in the day and in between at dawn/dusk (or while animating a switch).
 */
@Immutable
class GlassPalette(
    val daylight: Float,
    val backdropColors: List<Color>,
    private val nightGlass: Color,
    private val dayGlass: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    /** Rim / specular colour for glass edges: white at night, a soft grey line by day. */
    val rim: Color,
    /** Menus and bottom sheets. */
    val sheet: Color,
    val accent: Color
) {
    val isLight: Boolean get() = daylight >= 0.5f

    val backdrop: Brush get() = Brush.verticalGradient(backdropColors)

    /**
     * Maps one of the app's dark glass colours to what it should be right now:
     * nudged towards the theme's hue at night, frosted white-ish by day.
     */
    fun surface(darkGlass: Color): Color {
        val night = lerp(darkGlass, nightGlass, 0.45f)
        return if (daylight <= 0.001f) night else lerp(night, dayGlass, daylight)
    }

    /** How strongly dark shading (shadows, edge darkening) should show: less in daylight. */
    val shadeStrength: Float get() = 1f - 0.7f * daylight

    companion object {
        fun resolve(config: GlassThemeConfig, daylight: Float): GlassPalette {
            val c = colorsFor(config.backgroundPreset)
            val d = daylight.coerceIn(0f, 1f)
            val rawAccent = Color(config.accentColorHex)
            return GlassPalette(
                daylight = d,
                backdropColors = c.night.indices.map { lerp(c.night[it], c.day[it], d) },
                nightGlass = c.nightGlass,
                dayGlass = c.dayGlass,
                textPrimary = lerp(Color(0xFFF2F6FA), c.dayInk, d),
                textSecondary = lerp(Color(0xFF8EA3B5), lerp(c.dayInk, Color(0xFF8A96A3), 0.55f), d),
                rim = lerp(Color.White, Color(0xFF8C9BAD), d * 0.75f),
                sheet = lerp(Color(0xFF0E1A26), c.dayGlass, d),
                // Pale accents vanish on light glass: deepen them a little by day.
                accent = lerp(rawAccent, lerp(rawAccent, Color.Black, 0.3f), d)
            )
        }
    }
}

val LocalGlassPalette = staticCompositionLocalOf {
    GlassPalette.resolve(GlassThemeConfig(), daylight = 0f)
}

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalGlassPalette.current.textPrimary

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalGlassPalette.current.textSecondary

/** Natural daylight for a time of day: dawn ramps up 05:30–07:30, dusk ramps down 18:30–20:30. */
fun daylightAt(time: LocalTime): Float {
    val h = time.hour + time.minute / 60f
    fun smooth(a: Float, b: Float, x: Float): Float {
        val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
    return smooth(5.5f, 7.5f, h) * (1f - smooth(18.5f, 20.5f, h))
}

/** Resolves the palette for [config], following the clock in day & night cycle mode. */
@Composable
fun rememberGlassPalette(config: GlassThemeConfig): GlassPalette {
    val systemDark = isSystemInDarkTheme()
    val clockDaylight by produceState(initialValue = daylightAt(LocalTime.now())) {
        while (true) {
            value = daylightAt(LocalTime.now())
            delay(60_000L)
        }
    }
    val target = when (config.appearanceMode) {
        AppearanceMode.AUTO_SUN -> clockDaylight
        AppearanceMode.DAY -> 1f
        AppearanceMode.NIGHT -> 0f
        AppearanceMode.SYSTEM -> if (systemDark) 0f else 1f
    }
    val daylight by animateFloatAsState(targetValue = target, animationSpec = tween(900), label = "daylight")
    return remember(config, daylight) { GlassPalette.resolve(config, daylight) }
}

@Composable
fun GlassMailTheme(
    config: GlassThemeConfig,
    content: @Composable () -> Unit
) {
    val palette = rememberGlassPalette(config)
    val scheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.accent.copy(alpha = 0.8f),
            background = palette.backdropColors[1],
            surface = palette.sheet,
            surfaceContainer = palette.sheet,
            surfaceContainerLow = palette.sheet,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = OnAccent,
            secondary = Color(0xFF28485C),
            background = palette.backdropColors[1],
            surface = palette.sheet,
            surfaceContainer = palette.sheet,
            surfaceContainerLow = palette.sheet,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary
        )
    }
    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
