package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.EmailMessage
import kotlin.math.sin

/** A card being thrown away: where it started (in root coordinates) and how big it was. */
data class CrumpleBinAnimationState(
    val email: EmailMessage,
    val startCenter: Offset,
    val startSize: Size,
    val startOffsetX: Float = 0f
)

/**
 * The "fun bin transition": the swiped card crumples into a paper ball, then arcs into the Bin icon
 * in the bottom bar. [onFinished] fires when it lands (that's when the email actually moves to the Bin
 * and the lid bounces).
 */
@Composable
fun CrumpleToBinOverlay(
    state: CrumpleBinAnimationState?,
    binCenter: Offset,
    accentColor: Color,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state ?: return
    val density = LocalDensity.current
    val finished by rememberUpdatedState(onFinished)

    val crumple = remember(active.email.id) { Animatable(0f) }
    val flight = remember(active.email.id) { Animatable(0f) }

    LaunchedEffect(active.email.id) {
        crumple.animateTo(1f, tween(durationMillis = 260, easing = CubicBezierEasing(0.3f, 0f, 0.2f, 1f)))
        flight.animateTo(1f, tween(durationMillis = 460, easing = LinearEasing))
        finished()
    }

    val start = active.startCenter + Offset(active.startOffsetX, 0f)
    // Bin may not have reported its position yet: fall back to bottom-right of the screen.
    val end = if (binCenter != Offset.Zero) binCenter else Offset(start.x, start.y + 800f)
    // Quadratic Bézier arc: control point above the midpoint so the ball is "tossed" in.
    val control = Offset(
        x = (start.x + end.x) / 2f,
        y = minOf(start.y, end.y) - with(density) { 140.dp.toPx() }
    )

    Box(modifier = modifier.fillMaxSize()) {
        val c = crumple.value
        val t = flight.value
        val tEase = t * t * (3f - 2f * t)
        val inv = 1f - tEase
        val pos = Offset(
            x = inv * inv * start.x + 2 * inv * tEase * control.x + tEase * tEase * end.x,
            y = inv * inv * start.y + 2 * inv * tEase * control.y + tEase * tEase * end.y
        )

        val ballPx = with(density) { 64.dp.toPx() }
        val cardW = active.startSize.width.coerceAtLeast(ballPx)
        val cardH = active.startSize.height.coerceAtLeast(ballPx)
        // Phase 1 squeezes the card into a ball; phase 2 shrinks it as it drops into the bin.
        val w = cardW + (ballPx - cardW) * c
        val h = cardH + (ballPx - cardH) * c
        val flightScale = 1f - 0.55f * tEase
        val startCorner = with(density) { 24.dp.toPx() }
        val corner = startCorner + (minOf(w, h) / 2f - startCorner) * c

        Box(
            modifier = Modifier
                .size(with(density) { w.toDp() }, with(density) { h.toDp() })
                .graphicsLayer {
                    transformOrigin = TransformOrigin.Center
                    translationX = pos.x - w / 2f
                    translationY = pos.y - h / 2f
                    scaleX = flightScale
                    scaleY = flightScale
                    rotationZ = c * 24f + t * 300f
                    alpha = 1f - (t - 0.85f).coerceAtLeast(0f) / 0.15f
                }
                .clip(RoundedCornerShape(with(density) { corner.toDp() }))
                .background(lerp(Color(0xFF16283A), Color(0xFFD9E4EE), c))
                .border(1.dp, accentColor.copy(alpha = 0.45f + 0.3f * c), RoundedCornerShape(with(density) { corner.toDp() }))
                .drawWithContent {
                    drawContent()
                    // Paper creases appear as it crumples.
                    if (c > 0.05f) {
                        val creaseAlpha = 0.35f * c
                        for (i in 0 until 5) {
                            val k = i / 4f
                            val wobble = sin((k + c) * 9f) * size.height * 0.18f
                            drawLine(
                                color = Color(0xFF6E8299).copy(alpha = creaseAlpha * 1.6f),
                                start = Offset(size.width * k, size.height * 0.15f + wobble),
                                end = Offset(size.width * (1f - k), size.height * 0.85f - wobble),
                                strokeWidth = 2.5f
                            )
                        }
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.25f * c),
                            radius = size.minDimension * 0.42f,
                            center = Offset(size.width * 0.58f, size.height * 0.6f)
                        )
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .graphicsLayer { alpha = (1f - c * 1.6f).coerceIn(0f, 1f) }
            ) {
                Text(
                    text = active.email.senderName,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = active.email.subject,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
