package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.leumas.glassmail.ui.theme.LocalGlassPalette

/** Height of the bar's item track; the lens is taller so it bulges past the bar like a drop of glass. */
internal val NavTrackHeight = 52.dp
internal val NavBarPadding = 6.dp
private val LensExtraWidth = 16.dp
private val LensExtraHeight = 22.dp

private val RainbowFringe = listOf(
    Color(0xFFFF5F7E), Color(0xFFFFC65C), Color(0xFF7CF5A0),
    Color(0xFF5CD6FF), Color(0xFF9C7CFF), Color(0xFFFF7CE0), Color(0xFFFF5F7E)
)

/**
 * The "Liquid lens" selection bubble: a raised glass pill over the selected tab that magnifies what is
 * under it ([content] is the same item row, drawn again scaled up and clipped to the lens), with a
 * specular highlight and a faint chromatic (rainbow) rim where light bends at the glass edge.
 * It follows the finger while scrubbing and springs into place on release.
 */
@Composable
internal fun LiquidLens(
    indicatorX: Float,
    slotWidthPx: Float,
    trackWidthPx: Int,
    isScrubbing: Boolean,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val palette = LocalGlassPalette.current
    val shade = palette.shadeStrength
    val lensColors = listOf(Color(0xFF1A2733), Color(0xFF0C141C), Color(0xFF111C26)).map { palette.surface(it) }
    val rim = palette.rim
    val magnification by animateFloatAsState(
        targetValue = if (isScrubbing) 1.3f else 1.16f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "lens_magnification"
    )
    val swell by animateFloatAsState(
        targetValue = if (isScrubbing) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "lens_swell"
    )

    with(density) {
        val trackH = NavTrackHeight.toPx()
        val lensW = slotWidthPx + LensExtraWidth.toPx()
        val lensH = trackH + LensExtraHeight.toPx()
        val pad = NavBarPadding.toPx()
        val lensLeftInTrack = indicatorX - (lensW - slotWidthPx) / 2f
        val lensTopInTrack = (trackH - lensH) / 2f
        val shape = RoundedCornerShape(50)
        val pivotX = if (trackWidthPx > 0) (indicatorX + slotWidthPx / 2f) / trackWidthPx else 0.5f

        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = pad + lensLeftInTrack
                    translationY = pad + lensTopInTrack
                    scaleX = swell
                    scaleY = swell
                }
                .size(lensW.toDp(), lensH.toDp())
                .shadow((8 + 6 * shade).dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        lensColors
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawLensOptics(this.size, shade, rim)
                }
        ) {
            // The same items as the bar, lined up with the bar and scaled up around the lens centre.
            Box(
                modifier = Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .requiredSize(trackWidthPx.toDp(), NavTrackHeight)
                    .graphicsLayer {
                        translationX = -lensLeftInTrack
                        translationY = -lensTopInTrack
                        transformOrigin = TransformOrigin(pivotX.coerceIn(0f, 1f), 0.5f)
                        scaleX = magnification
                        scaleY = magnification
                    }
            ) {
                content()
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.drawLensOptics(size: Size, shade: Float, rim: Color) {
    val r = size.height / 2f
    val px = 1.dp.toPx()

    // Edge refraction: the glass darkens and bends light near its rim.
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.28f * shade),
            0.22f to Color.Transparent,
            0.78f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.32f * shade)
        ),
        cornerRadius = CornerRadius(r)
    )
    // Chromatic fringe: a faint rainbow just inside the edge.
    val inset = 2.2f * px
    drawRoundRect(
        brush = Brush.sweepGradient(RainbowFringe, center = Offset(size.width / 2f, size.height / 2f)),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(r - inset),
        style = Stroke(width = 2.4f * px),
        alpha = 0.42f
    )
    // Bright outer rim, strongest along the top where it catches the light.
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(rim.copy(alpha = 0.75f), rim.copy(alpha = 0.18f), rim.copy(alpha = 0.4f))
        ),
        topLeft = Offset(px / 2f, px / 2f),
        size = Size(size.width - px, size.height - px),
        cornerRadius = CornerRadius(r),
        style = Stroke(width = 1.3f * px)
    )
    // Specular glint.
    drawOval(
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
            startY = size.height * 0.08f,
            endY = size.height * 0.3f
        ),
        topLeft = Offset(size.width * 0.16f, size.height * 0.08f),
        size = Size(size.width * 0.68f, size.height * 0.22f)
    )
}
