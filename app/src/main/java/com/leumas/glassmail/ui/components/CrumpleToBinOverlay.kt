package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.EmailMessage
import kotlin.math.roundToInt

data class CrumpleBinAnimationState(
    val email: EmailMessage,
    val startCenter: Offset,
    val targetBinCenter: Offset
)

@Composable
fun CrumpleToBinOverlay(
    state: CrumpleBinAnimationState?,
    accentColor: Color,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state ?: return

    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        finishedListener = { onFinished() },
        label = "crumple_progress"
    )

    LaunchedEffect(active.email.id) {
        // Animation runs automatically via animateFloatAsState
    }

    val currentPos = Offset(
        x = active.startCenter.x * (1f - progress) + active.targetBinCenter.x * progress,
        y = active.startCenter.y * (1f - progress) + active.targetBinCenter.y * progress
    )
    val scale = (1f - 0.82f * progress).coerceAtLeast(0.15f)
    val rotation = 32f * progress
    val alpha = (1f - progress * 0.85f).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = currentPos.x.roundToInt(),
                        y = currentPos.y.roundToInt()
                    )
                }
                .scale(scale)
                .rotate(rotation)
                .alpha(alpha)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF142230))
                .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = active.email.subject,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
