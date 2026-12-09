package com.leumas.glassmail.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leumas.glassmail.ui.theme.LocalGlassPalette

@Composable
fun Modifier.opticalGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    baseColor: Color = Color(0xFF0D1720),
    glassOpacity: Float = 0.80f,
    refractionEnabled: Boolean = true,
    glowIntensity: Float = 0.50f,
    isHighlighted: Boolean = false,
    accentColor: Color = Color(0xFF56B4E9),
    borderWidth: Dp = 1.dp
): Modifier {
    val palette = LocalGlassPalette.current
    val rim = palette.rim
    @Suppress("NAME_SHADOWING")
    val baseColor = palette.surface(baseColor)
    val deepColor = palette.surface(Color(0xFF080F16))
    // Light glass needs a little more body to read against a pale backdrop.
    @Suppress("NAME_SHADOWING")
    val glassOpacity = (glassOpacity + 0.08f * palette.daylight).coerceAtMost(0.97f)
    val fillBrush = if (refractionEnabled) {
        Brush.linearGradient(
            colors = listOf(
                baseColor.copy(alpha = (glassOpacity + 0.10f).coerceAtMost(0.96f)),
                baseColor.copy(alpha = glassOpacity),
                deepColor.copy(alpha = (glassOpacity + 0.06f).coerceAtMost(0.95f))
            ),
            start = Offset(0f, 0f),
            end = Offset(550f, 550f)
        )
    } else {
        Brush.verticalGradient(
            listOf(
                baseColor.copy(alpha = glassOpacity),
                baseColor.copy(alpha = glassOpacity)
            )
        )
    }

    val edgeBrush = if (isHighlighted) {
        Brush.linearGradient(
            colors = listOf(
                rim.copy(alpha = (0.45f * glowIntensity + 0.20f).coerceAtMost(0.9f)),
                accentColor.copy(alpha = (0.65f * glowIntensity + 0.22f).coerceAtMost(0.95f)),
                rim.copy(alpha = 0.20f)
            ),
            start = Offset(0f, 0f),
            end = Offset(280f, 220f)
        )
    } else if (refractionEnabled) {
        Brush.linearGradient(
            colors = listOf(
                rim.copy(alpha = 0.18f),
                accentColor.copy(alpha = 0.14f),
                rim.copy(alpha = 0.05f)
            ),
            start = Offset(0f, 0f),
            end = Offset(380f, 380f)
        )
    } else {
        Brush.verticalGradient(
            listOf(
                rim.copy(alpha = 0.12f),
                rim.copy(alpha = 0.08f)
            )
        )
    }

    return this
        .clip(shape)
        .background(fillBrush)
        .border(width = borderWidth, brush = edgeBrush, shape = shape)
        .drawWithContent {
            drawContent()
            if (refractionEnabled) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            rim.copy(alpha = if (isHighlighted) 0.36f else 0.15f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.12f, 1.5f),
                    end = Offset(size.width * 0.88f, 1.5f),
                    strokeWidth = 2f
                )
            }
        }
}
