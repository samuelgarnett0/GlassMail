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

/**
 * Clean optical refracting glass surface inspired by Nuvio & MeeTube.
 * Uses pure monochrome/ice-blue specular edge refraction — zero rainbow gradients.
 */
@Composable
fun Modifier.opticalGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    baseColor: Color = Color(0xFF0D1720),
    glassOpacity: Float = 0.78f,
    refractionEnabled: Boolean = true,
    glowIntensity: Float = 0.45f,
    isHighlighted: Boolean = false,
    accentColor: Color = Color(0xFF56B4E9),
    borderWidth: Dp = 1.dp
): Modifier {
    val fillBrush = if (refractionEnabled) {
        Brush.linearGradient(
            colors = listOf(
                baseColor.copy(alpha = (glassOpacity + 0.10f).coerceAtMost(0.96f)),
                baseColor.copy(alpha = glassOpacity),
                Color(0xFF091118).copy(alpha = (glassOpacity + 0.06f).coerceAtMost(0.95f))
            ),
            start = Offset(0f, 0f),
            end = Offset(600f, 600f)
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
                Color.White.copy(alpha = 0.55f * glowIntensity + 0.18f),
                accentColor.copy(alpha = 0.65f * glowIntensity + 0.25f),
                Color.White.copy(alpha = 0.22f)
            ),
            start = Offset(0f, 0f),
            end = Offset(300f, 250f)
        )
    } else if (refractionEnabled) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.20f),
                accentColor.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.05f)
            ),
            start = Offset(0f, 0f),
            end = Offset(400f, 400f)
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.08f)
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
                // Subtle top-edge optical specular catch-light
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (isHighlighted) 0.38f else 0.16f),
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
