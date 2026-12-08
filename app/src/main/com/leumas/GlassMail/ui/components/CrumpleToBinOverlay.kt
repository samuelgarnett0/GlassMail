package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.viewmodel.CrumpleBinAnimationState
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Mac-inspired Genie / Crumple-to-Trash animation:
 * The discarded email card warps, twists/shrivels like crumpled paper,
 * arcs smoothly down toward the bottom bar Bin icon, and shrinks inside it.
 */
@Composable
fun CrumpleToBinOverlay(
    animationState: CrumpleBinAnimationState?,
    onFinished: () -> Unit
) {
    if (animationState == null) return

    val progress = remember(animationState.email.id) { Animatable(0f) }

    LaunchedEffect(animationState.email.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    val p = progress.value
    val start = animationState.startCenter
    val end = animationState.targetBinCenter

    // Curved parabolic arc toward the bin icon
    val arcLift = sin(p * Math.PI).toFloat() * -110f
    val currentX = start.x + (end.x - start.x) * p - 130f
    val currentY = start.y + (end.y - start.y) * p + arcLift - 45f

    // Shriveling / Genie squeeze scale & twist
    val scaleX = (1f - 0.88f * p) * (1f - 0.18f * sin(p * Math.PI * 3).toFloat())
    val scaleY = (1f - 0.88f * p) * (1f + 0.14f * sin(p * Math.PI * 3).toFloat())
    val twistAngle = p * 26f + sin(p * Math.PI * 4).toFloat() * 9f
    val cardAlpha = (1f - (p * p * 0.92f)).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
                .width(260.dp)
                .graphicsLayer {
                    this.scaleX = scaleX.coerceAtLeast(0.06f)
                    this.scaleY = scaleY.coerceAtLeast(0.06f)
                    this.rotationZ = twistAngle
                    this.cameraDistance = 12f * density
                    this.rotationX = p * 38f
                    this.alpha = cardAlpha
                }
                .opticalGlass(
                    shape = RoundedCornerShape((20 + p * 28).dp),
                    baseColor = Color(0xFF162635),
                    glassOpacity = 0.92f,
                    refractionEnabled = true,
                    glowIntensity = 0.7f,
                    isHighlighted = true
                )
                .padding(14.dp)
        ) {
            Text(
                text = animationState.email.subject,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
