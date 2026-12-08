package com.nuviomail.app

import android.graphics.Bitmap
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AllInbox
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReportGmailerrorred
import androidx.compose.material.icons.rounded.ShoppingBag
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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

    val GradientPresets = listOf(
        GradientPreset("aurora", "Midnight Aurora", listOf(0xFF061A26, 0xFF0E3B43, 0xFF1E1B4B)),
        GradientPreset("sunset", "Cyber Sunset", listOf(0xFF2B091C, 0xFF4C1D3D, 0xFF1E1326)),
        GradientPreset("ocean", "Abyssal Ocean", listOf(0xFF040D1A, 0xFF0A2E46, 0xFF06141F)),
        GradientPreset("forest", "Emerald Mist", listOf(0xFF051A14, 0xFF0F3D2E, 0xFF081412)),
        GradientPreset("velvet", "Royal Velvet", listOf(0xFF140926, 0xFF2E1065, 0xFF0B0714))
    )

    val OnlineWallpapers = listOf(
        OnlineWallpaperPreset("nebula", "Deep Nebula", "https://images.unsplash.com/photo-1534796636912-3b95b3ab5986?w=1080&q=80"),
        OnlineWallpaperPreset("waves", "Liquid Waves", "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=1080&q=80"),
        OnlineWallpaperPreset("peaks", "Twilight Peaks", "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=1080&q=80"),
        OnlineWallpaperPreset("prism", "Glass Prism", "https://images.unsplash.com/photo-1557672172-298e090bd0f1?w=1080&q=80")
    )
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    customization: UiCustomization,
    effectiveAccentHex: Long = customization.accentColorHex,
    opacityOverride: Float? = null,
    isHighlighted: Boolean = false,
    watermarkBitmap: Bitmap? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = Color(effectiveAccentHex)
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

    Box(
        modifier = modifier
            .clip(shape)
            .background(glassGradient)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        if (watermarkBitmap != null && customization.showBrandWatermarks) {
            Image(
                bitmap = watermarkBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(92.dp)
                    .offset(x = 12.dp)
                    .alpha(0.14f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                NuvioTokens.GlassBase.copy(alpha = 0.72f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        Column(content = content)
    }
}

@Composable
fun SenderAvatarBadge(
    senderName: String,
    brandBitmap: Bitmap?,
    isUnread: Boolean,
    accent: Color,
    sizeDp: Int = 40
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                if (brandBitmap != null) Color.White.copy(alpha = 0.92f)
                else if (isUnread) accent.copy(alpha = 0.24f)
                else Color.White.copy(alpha = 0.08f)
            )
            .border(
                1.2.dp,
                if (isUnread) accent.copy(alpha = 0.75f) else NuvioTokens.BorderSubtle,
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (brandBitmap != null) {
            Image(
                bitmap = brandBitmap.asImageBitmap(),
                contentDescription = senderName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = senderName.take(1).uppercase(),
                color = if (isUnread) accent else NuvioTokens.TextSecondary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (sizeDp * 0.38f).sp
            )
        }
    }
}

@Composable
fun QuickCatchUpCarousel(
    messages: List<EmailMessage>,
    brandLogos: Map<String, Bitmap>,
    customization: UiCustomization,
    effectiveAccentHex: Long,
    onOpenMessage: (EmailMessage) -> Unit
) {
    if (!customization.showQuickCatchUp || messages.isEmpty()) return
    val accent = Color(effectiveAccentHex)
    val shapeConfig = customization.catchUpShape
    val cardShape = RoundedCornerShape(customization.cornerRadiusDp.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Quick Catch-Up",
                color = NuvioTokens.TextSecondary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = "${messages.size} picked",
                color = accent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { "catchup_${it.uid}" }) { msg ->
                val logo = brandLogos[msg.senderDomain]
                Box(
                    modifier = Modifier
                        .width(shapeConfig.widthDp.dp)
                        .height(shapeConfig.heightDp.dp)
                        .clip(cardShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    NuvioTokens.GlassElevated.copy(alpha = customization.glassOpacity),
                                    NuvioTokens.GlassBase.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            if (!msg.isRead) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f),
                            cardShape
                        )
                        .clickable { onOpenMessage(msg) }
                ) {
                    if (logo != null) {
                        Image(
                            bitmap = logo.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.24f)
                        )
                    }
                    // Dark readability gradient scrim over brand image
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF070B0E).copy(alpha = 0.45f),
                                        Color(0xFF070B0E).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SenderAvatarBadge(
                                senderName = msg.senderName,
                                brandBitmap = logo,
                                isUnread = !msg.isRead,
                                accent = accent,
                                sizeDp = 30
                            )
                            if (!msg.isRead) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = msg.senderName,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = msg.subject,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                maxLines = if (shapeConfig == CatchUpCardShape.PORTRAIT) 3 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = msg.dateFormatted,
                                color = NuvioTokens.TextMuted,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserIdentityPill(
    account: EmailAccount?,
    customization: UiCustomization,
    effectiveAccentHex: Long,
    onTap: () -> Unit,
    onSwipeCycle: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(effectiveAccentHex)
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
    currentSubBox: InboxSubBox,
    customization: UiCustomization,
    effectiveAccentHex: Long,
    onSelectFolder: (MailFolder) -> Unit,
    onSelectSubBox: (InboxSubBox) -> Unit,
    onComposeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(effectiveAccentHex)
    val haptics = LocalHapticFeedback.current
    val dockAlpha = customization.dockOpacity.coerceIn(0.30f, 0.98f)
    val folders = visibleFolders.ifEmpty { listOf(MailFolder.INBOX) }
    val subBoxes = InboxSubBox.entries

    var isDragging by remember { mutableStateOf(false) }
    var isPullingUpSubBoxes by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var hoveredIndex by remember { mutableIntStateOf(-1) }
    var hoveredSubBoxIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Pull-up Subfolder Mini-Pill (appears when pulling up from Inbox)
        AnimatedVisibility(
            visible = isPullingUpSubBoxes,
            enter = scaleIn(initialScale = 0.82f) + fadeIn(tween(150)) + slideInVertically { it / 2 },
            exit = scaleOut(targetScale = 0.85f) + fadeOut(tween(130)) + slideOutVertically { it / 2 }
        ) {
            Row(
                modifier = Modifier
                    .shadow(20.dp, CircleShape)
                    .clip(CircleShape)
                    .background(NuvioTokens.GlassElevated.copy(alpha = 0.96f))
                    .border(1.2.dp, accent.copy(alpha = 0.65f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                subBoxes.forEachIndexed { idx, box ->
                    val isSelected = idx == hoveredSubBoxIndex
                    val boxIcon = when (box) {
                        InboxSubBox.ALL -> Icons.Rounded.AllInbox
                        InboxSubBox.FINANCES -> Icons.Rounded.AccountBalance
                        InboxSubBox.ORDERS -> Icons.Rounded.ShoppingBag
                        InboxSubBox.PERSONAL -> Icons.Rounded.Person
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) accent else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = boxIcon,
                            contentDescription = box.label,
                            tint = if (isSelected) Color(0xFF04121C) else NuvioTokens.TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = box.label,
                            color = if (isSelected) Color(0xFF04121C) else NuvioTokens.TextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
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

                val activeIndex = if (isDragging && !isPullingUpSubBoxes && hoveredIndex in folders.indices) {
                    hoveredIndex
                } else {
                    folders.indexOf(currentFolder).coerceAtLeast(0)
                }

                val targetLensOffsetDp = if (isDragging && !isPullingUpSubBoxes) {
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
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    isDragging = true
                                    dragX = startOffset.x
                                    dragY = 0f
                                    val idx = (startOffset.x / slotWidthPx).toInt().coerceIn(0, count - 1)
                                    hoveredIndex = idx
                                    isPullingUpSubBoxes = false
                                    hoveredSubBoxIndex = subBoxes.indexOf(currentSubBox).coerceAtLeast(0)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragX = (dragX + dragAmount.x).coerceIn(0f, totalWidthPx)
                                    dragY += dragAmount.y

                                    val startedOnInbox = folders.getOrNull(hoveredIndex) == MailFolder.INBOX || isPullingUpSubBoxes
                                    if (startedOnInbox && dragY < -34f) {
                                        if (!isPullingUpSubBoxes) {
                                            isPullingUpSubBoxes = true
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        val subIdx = ((dragX / totalWidthPx) * subBoxes.size)
                                            .toInt()
                                            .coerceIn(0, subBoxes.lastIndex)
                                        if (subIdx != hoveredSubBoxIndex) {
                                            hoveredSubBoxIndex = subIdx
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    } else {
                                        if (isPullingUpSubBoxes && dragY > -15f) {
                                            isPullingUpSubBoxes = false
                                        }
                                        if (!isPullingUpSubBoxes) {
                                            val idx = (dragX / slotWidthPx).toInt().coerceIn(0, count - 1)
                                            if (idx != hoveredIndex) {
                                                hoveredIndex = idx
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (isPullingUpSubBoxes) {
                                        val chosen = subBoxes.getOrElse(hoveredSubBoxIndex) { InboxSubBox.ALL }
                                        onSelectSubBox(chosen)
                                    } else if (hoveredIndex in folders.indices) {
                                        onSelectFolder(folders[hoveredIndex])
                                    }
                                    isDragging = false
                                    isPullingUpSubBoxes = false
                                    hoveredIndex = -1
                                    dragY = 0f
                                },
                                onDragCancel = {
                                    isDragging = false
                                    isPullingUpSubBoxes = false
                                    hoveredIndex = -1
                                    dragY = 0f
                                }
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    folders.forEachIndexed { index, folder ->
                        val slotCenterPx = slotWidthPx * (index + 0.5f)
                        val distanceNorm = if (isDragging && !isPullingUpSubBoxes) {
                            (abs(dragX - slotCenterPx) / slotWidthPx).coerceIn(0f, 1.5f)
                        } else if (index == activeIndex) {
                            0f
                        } else {
                            1.5f
                        }

                        val targetMagnification = (1.36f - (distanceNorm * 0.28f)).coerceIn(0.95f, 1.36f)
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
                        val labelText = if (folder == MailFolder.INBOX && currentSubBox != InboxSubBox.ALL) {
                            currentSubBox.label
                        } else {
                            folder.label
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (folder == MailFolder.INBOX && currentFolder == MailFolder.INBOX && currentSubBox != InboxSubBox.ALL) {
                                        onSelectSubBox(InboxSubBox.ALL)
                                    } else {
                                        onSelectFolder(folder)
                                    }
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
                                    text = labelText,
                                    color = if (isFocused) accent else NuvioTokens.TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
}

@Composable
fun PeriodDividerHeader(
    divider: FeedListItem.PeriodDivider,
    accent: Color,
    onToggle: () -> Unit
) {
    val isMonth = divider.type == TimePeriodType.MONTH
    val isWeek = divider.type == TimePeriodType.WEEK

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = if (isMonth) 10.dp else if (isWeek) 6.dp else 2.dp,
                bottom = 2.dp,
                start = if (isMonth) 2.dp else if (isWeek) 8.dp else 12.dp,
                end = 4.dp
            )
            .clip(CircleShape)
            .background(
                when (divider.type) {
                    TimePeriodType.MONTH -> accent.copy(alpha = 0.14f)
                    TimePeriodType.WEEK -> NuvioTokens.GlassElevated.copy(alpha = 0.65f)
                    TimePeriodType.DAY -> Color.Transparent
                }
            )
            .clickable { onToggle() }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (divider.isCollapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                contentDescription = null,
                tint = if (isMonth) accent else NuvioTokens.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = divider.title,
                color = if (isMonth) accent else if (isWeek) NuvioTokens.TextPrimary else NuvioTokens.TextSecondary,
                fontWeight = if (isMonth) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = if (isMonth) 13.sp else 12.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(1.dp)
                    .background(NuvioTokens.BorderSubtle)
            )
            Text(
                text = "${divider.count}",
                color = NuvioTokens.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SenderBundleCard(
    bundle: SenderDayBundle,
    isExpanded: Boolean,
    brandBitmap: Bitmap?,
    customization: UiCustomization,
    effectiveAccentHex: Long,
    onToggleExpand: () -> Unit
) {
    val accent = Color(effectiveAccentHex)
    val latest = bundle.latest

    LiquidGlassCard(
        customization = customization,
        effectiveAccentHex = effectiveAccentHex,
        isHighlighted = bundle.unreadCount > 0,
        watermarkBitmap = brandBitmap,
        onClick = onToggleExpand,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = customization.density.verticalPaddingDp.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (customization.showAvatars) {
                SenderAvatarBadge(
                    senderName = bundle.senderName,
                    brandBitmap = brandBitmap,
                    isUnread = bundle.unreadCount > 0,
                    accent = accent
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = bundle.senderName,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.22f))
                                .padding(horizontal = 7.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "${bundle.messages.size} emails",
                                color = accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = latest.dateFormatted,
                        color = NuvioTokens.TextMuted,
                        fontSize = 11.sp
                    )
                }

                Text(
                    text = latest.subject,
                    color = NuvioTokens.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (isExpanded) "Tap to collapse bundle" else "Tap to expand ${bundle.messages.size} messages from today",
                    color = NuvioTokens.TextMuted,
                    fontSize = 11.sp
                )
            }

            Icon(
                imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = NuvioTokens.TextSecondary
            )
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
