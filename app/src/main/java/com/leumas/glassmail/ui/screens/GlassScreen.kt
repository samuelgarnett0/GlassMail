package com.leumas.glassmail.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.ui.theme.TextPrimary

/** The current theme's background (day, night, or the blend between them). */
@Composable
fun backdropBrush(@Suppress("UNUSED_PARAMETER") preset: AppBackgroundPreset): Brush = LocalGlassPalette.current.backdrop

/** Full-bleed app background with a soft accent glow, used behind every full-screen page. */
@Composable
fun GlassBackdrop(
    preset: AppBackgroundPreset,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glowAlpha = 0.16f - 0.06f * LocalGlassPalette.current.daylight
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush(preset))
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accentColor.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.9f
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.85f, size.height * 0.08f)
                )
            },
        content = content
    )
}

/**
 * Full-screen page: backdrop, status-bar-safe top bar with a back arrow, then [content].
 * Swallows touches so nothing underneath can be tapped through it.
 */
@Composable
fun GlassScreen(
    title: String,
    preset: AppBackgroundPreset,
    accentColor: Color,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    GlassBackdrop(
        preset = preset,
        accentColor = accentColor,
        modifier = Modifier.pointerInput(Unit) { /* consume taps that miss content */ }
    ) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                )
                actions()
            }
            content()
        }
    }
}
