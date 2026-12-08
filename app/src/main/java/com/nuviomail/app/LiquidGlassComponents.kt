package com.nuviomail.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ReportGmailerrorred
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

object NuvioTokens {
    val BgDeep = Color(0xFF070B0E)
    val BgAmoled = Color(0xFF000000)
    val GlassBase = Color(0xFF13191D)
    val GlassElevated = Color(0xFF1C242A)
    val BorderSubtle = Color(0xFF28333B)
    val BorderActive = Color(0xFF475A66)
    val TextPrimary = Color(0xFFF6F9FB)
    val TextSecondary = Color(0xFFC2CBD2)
    val TextMuted = Color(0xFF8E9AA3)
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
    opacityOverride: Float? = null,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = Color(customization.accentColorHex)
    val shape = RoundedCornerShape(customization.cornerRadiusDp.dp)
    val alpha = (opacityOverride ?: customization.glassOpacity).coerceIn(0.25f, 0.98f)

    val glassGradient = Brush.verticalGradient(
        colors = listOf(
            NuvioTokens.GlassElevated.copy(alpha = alpha),
            NuvioTokens.GlassBase.copy(alpha = (alpha * 0.90f).coerceAtMost(1f))
        )
    )

    val borderBrush = if (isHighlighted) {
        Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = 0.72f),
                Color.White.copy(alpha = 0.22f),
                NuvioTokens.BorderActive.copy(alpha = 0.45f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.20f),
                NuvioTokens.BorderSubtle.copy(alpha = 0.75f)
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
fun UserIdentityPill(
    account: EmailAccount?,
    customization: UiCustomization,
    onTap: () -> Unit,
    onSwipeCycle: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(customization.accentColorHex)
    val haptics = LocalHapticFeedback.current
    var dragDelta by remember { mutableFloatStateOf(0f) }
    val alpha = customization.headerOpacity.coerceIn(0.30f, 0.98f)

    val scale by animateFloatAsState(
        targetValue = if (dragDelta != 0f) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "userPillScale"
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        NuvioTokens.GlassElevated.copy(alpha = alpha),
                        NuvioTokens.GlassBase.copy(alpha = alpha)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            .pointerInput(account?.id) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragDelta > 26f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwipeCycle(-1)
                        } else if (dragDelta < -26f) {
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
            .clickable { onTap() }
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(account?.avatarColorHex ?: accent.value.toLong()),
                            accent.copy(alpha = 0.7f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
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
                    fontSize = 12.sp
                )
            }
        }

        Text(
            text = account?.displayName ?: "Add Account",
            color = NuvioTokens.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Switch Account",
            tint = NuvioTokens.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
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
    val dockAlpha = customization.dockOpacity.coerceIn(0.30f, 0.98f)
    val folders = visibleFolders.ifEmpty { listOf(MailFolder.INBOX) }

    var isDragging by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var hoveredIndex by remember { mutableIntStateOf(-1) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
                .shadow(18.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            NuvioTokens.GlassElevated.copy(alpha = dockAlpha),
                            NuvioTokens.GlassBase.copy(alpha = (dockAlpha + 0.05f).coerceAtMost(1f))
                        )
                    )
                )
                .border(
                    1.2.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            accent.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    ),
                    CircleShape
                )
        ) {
            val density = LocalDensity.current
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val count = folders.size.coerceAtLeast(1)
            val slotWidthDp = maxWidth / count
            val slotWidthPx = totalWidthPx / count

            val activeIndex = if (isDragging && hoveredIndex in folders.indices) {
                hoveredIndex
            } else {
                folders.indexOf(currentFolder).coerceAtLeast(0)
            }

            val targetLensOffsetDp = if (isDragging) {
                val rawDp = with(density) { dragX.toDp() } - (slotWidthDp / 2)
                rawDp.coerceIn(4.dp, (maxWidth - slotWidthDp - 4.dp).coerceAtLeast(4.dp))
            } else {
                slotWidthDp * activeIndex + 4.dp
            }

            val animatedLensOffset by animateDpAsState(
                targetValue = targetLensOffsetDp,
                animationSpec = if (isDragging) {
                    spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessHigh)
                } else {
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                },
                label = "lensOffset"
            )

            val lensScale by animateFloatAsState(
                targetValue = if (isDragging) 1.08f else 1.0f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                label = "lensScale"
            )

            Box(
                modifier = Modifier
                    .offset(x = animatedLensOffset, y = 5.dp)
                    .width((slotWidthDp - 8.dp).coerceAtLeast(44.dp))
                    .height(52.dp)
                    .graphicsLayer {
                        scaleX = lensScale
                        scaleY = lensScale
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDragging) 0.26f else 0.16f),
                                accent.copy(alpha = if (isDragging) 0.32f else 0.20f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.55f),
                                accent.copy(alpha = 0.45f)
                            )
                        ),
                        CircleShape
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(folders) {
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                isDragging = true
                                dragX = startOffset.x
                                val idx = (startOffset.x / slotWidthPx).toInt().coerceIn(0, count - 1)
                                hoveredIndex = idx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                dragX = change.position.x.coerceIn(0f, totalWidthPx)
                                val idx = (dragX / slotWidthPx).toInt().coerceIn(0, count - 1)
                                if (idx != hoveredIndex) {
                                    hoveredIndex = idx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                if (hoveredIndex in folders.indices) {
                                    onSelectFolder(folders[hoveredIndex])
                                }
                                isDragging = false
                                hoveredIndex = -1
                            },
                            onDragCancel = {
                                isDragging = false
                                hoveredIndex = -1
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                folders.forEachIndexed { index, folder ->
                    val slotCenterPx = slotWidthPx * (index + 0.5f)
                    val distanceNorm = if (isDragging) {
                        (abs(dragX - slotCenterPx) / slotWidthPx).coerceIn(0f, 1.5f)
                    } else if (index == activeIndex) {
                        0f
                    } else {
                        1.5f
                    }

                    val targetMagnification = (1.38f - (distanceNorm * 0.28f)).coerceIn(0.95f, 1.38f)
                    val animatedMag by animateFloatAsState(
                        targetValue = targetMagnification,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
                        label = "iconMagnify_$index"
                    )

                    val isFocused = index == activeIndex
                    val icon: ImageVector = when (folder) {
                        MailFolder.INBOX -> Icons.Rounded.Inbox
                        MailFolder.DRAFTS -> Icons.Rounded.Drafts
                        MailFolder.SPAM -> Icons.Rounded.ReportGmailerrorred
                        MailFolder.BIN -> Icons.Rounded.DeleteOutline
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectFolder(folder)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = folder.label,
                            tint = if (isFocused) Color.White else NuvioTokens.TextSecondary,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = animatedMag
                                    scaleY = animatedMag
                                    translationY = if (isFocused) -2f else 0f
                                }
                        )
                        AnimatedVisibility(
                            visible = isFocused || isDragging,
                            enter = fadeIn(tween(150)) + expandHorizontally(),
                            exit = fadeOut(tween(150)) + shrinkHorizontally()
                        ) {
                            Text(
                                text = folder.label,
                                color = if (isFocused) accent else NuvioTokens.TextMuted,
                                fontSize = 10.sp,
                                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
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
            shadowElevation = 16.dp,
            modifier = Modifier
                .size(56.dp)
                .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Create,
                    contentDescription = "Compose",
                    tint = Color(0xFF04121C),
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
            animation = tween(1100, easing = FastOutSlowInEasing),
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
                .height(14.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f))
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
