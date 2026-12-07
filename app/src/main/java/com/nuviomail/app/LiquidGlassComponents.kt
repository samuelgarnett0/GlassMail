package com.nuviomail.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.ReportGmailerrorred
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object NuvioTokens {
    val BgDeep = Color(0xFF0B0D0E)
    val BgAmoled = Color(0xFF000000)
    val GlassBase = Color(0xFF141718)
    val GlassElevated = Color(0xFF1B1F21)
    val BorderSubtle = Color(0xFF252A2A)
    val BorderActive = Color(0xFF3A4040)
    val TextPrimary = Color(0xFFF5F7F8)
    val TextSecondary = Color(0xFFB8BEC5)
    val TextMuted = Color(0xFF969CA3)
    val Success = Color(0xFF66BB6A)
    val Warning = Color(0xFFFFC857)
    val Danger = Color(0xFFE36A8A)
    val Info = Color(0xFF42A5F5)

    val AccentPresets = listOf(
        "Arctic Cyan" to 0xFF38BDF8,
        "Emerald" to 0xFF34D399,
        "Amethyst" to 0xFFA78BFA,
        "Crimson Rose" to 0xFFFB7185,
        "Solar Gold" to 0xFFFBBF24
    )
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    customization: UiCustomization,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = Color(customization.accentColorHex)
    val shape = RoundedCornerShape(customization.cornerRadiusDp.dp)
    val alpha = customization.glassOpacity.coerceIn(0.45f, 0.96f)

    val glassGradient = Brush.verticalGradient(
        colors = listOf(
            NuvioTokens.GlassElevated.copy(alpha = alpha),
            NuvioTokens.GlassBase.copy(alpha = (alpha * 0.92f).coerceAtMost(1f))
        )
    )

    val borderBrush = if (isHighlighted) {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = 0.65f),
                NuvioTokens.BorderActive.copy(alpha = 0.4f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                NuvioTokens.BorderSubtle.copy(alpha = 0.85f)
            )
        )
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(glassGradient)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        content = content
    )
}

@Composable
fun SwipeableAccountAvatar(
    account: EmailAccount?,
    accentColor: Color,
    onTap: () -> Unit,
    onSwipeCycle: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var dragDelta by remember { mutableFloatStateOf(0f) }
    val scale by animateFloatAsState(
        targetValue = if (dragDelta != 0f) 1.08f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "avatarScale"
    )

    Box(
        modifier = Modifier
            .size((40 * scale).dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(account?.avatarColorHex ?: accentColor.value.toLong()),
                        accentColor.copy(alpha = 0.65f)
                    )
                )
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .pointerInput(account?.id) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragDelta > 28f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwipeCycle(-1)
                        } else if (dragDelta < -28f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwipeCycle(1)
                        }
                        dragDelta = 0f
                    },
                    onDragCancel = { dragDelta = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragDelta += dragAmount
                    }
                )
            }
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = account?.initials ?: "+",
            transitionSpec = {
                (slideInVertically { it / 2 } + fadeIn()) togetherWith
                    (slideOutVertically { -it / 2 } + fadeOut())
            },
            label = "avatarInitials"
        ) { initials ->
            Text(
                text = initials,
                color = Color(0xFF061018),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun FloatingLiquidPillBar(
    visibleFolders: List<MailFolder>,
    currentFolder: MailFolder,
    customization: UiCustomization,
    onSelectFolder: (MailFolder) -> Unit,
    onComposeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(customization.accentColorHex)
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .shadow(16.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            NuvioTokens.GlassElevated.copy(alpha = 0.92f),
                            NuvioTokens.GlassBase.copy(alpha = 0.95f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleFolders.forEach { folder ->
                val selected = folder == currentFolder
                val icon: ImageVector = when (folder) {
                    MailFolder.INBOX -> Icons.Rounded.Inbox
                    MailFolder.DRAFTS -> Icons.Rounded.Drafts
                    MailFolder.SPAM -> Icons.Rounded.ReportGmailerrorred
                    MailFolder.BIN -> Icons.Rounded.DeleteOutline
                }
                val pillBg = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent
                val pillBorder = if (selected) accent.copy(alpha = 0.55f) else Color.Transparent

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(1.dp, pillBorder, CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectFolder(folder)
                        }
                        .padding(horizontal = if (selected) 14.dp else 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = folder.label,
                        tint = if (selected) accent else NuvioTokens.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    if (selected) {
                        Text(
                            text = folder.label,
                            color = NuvioTokens.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Surface(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onComposeClick()
            },
            shape = CircleShape,
            color = accent,
            shadowElevation = 14.dp,
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Create,
                    contentDescription = "Compose",
                    tint = Color(0xFF05131D),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun ShimmerEmailSkeleton(customization: UiCustomization) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            NuvioTokens.GlassBase,
            NuvioTokens.GlassElevated.copy(alpha = 0.95f),
            NuvioTokens.GlassBase
        ),
        start = Offset(shimmerX, 0f),
        end = Offset(shimmerX + 300f, 120f)
    )
    val shape = RoundedCornerShape(customization.cornerRadiusDp.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush)
            .border(1.dp, NuvioTokens.BorderSubtle, shape)
            .padding(customization.density.verticalPaddingDp.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.45f)
                .height(14.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Box(
            Modifier
                .fillMaxWidth(0.75f)
                .height(12.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )
        Box(
            Modifier
                .fillMaxWidth(0.92f)
                .height(10.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.04f))
        )
    }
}
