package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.domain.EmailInfoExtractor
import com.leumas.glassmail.domain.SenderBrandResolver
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.GlassStyleMode
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One sender's emails for one day, shown as a physical deck of glass cards.
 *
 *  - Flick UP on the deck to deal the next card, flick DOWN to bring the previous one back.
 *    A flick is only claimed when the list is standing still ([canFlickStack]), it is quick, and there is
 *    a card in that direction. Anything else (slow drags, flicks on the first card downwards, flicks while
 *    the list is still gliding) scrolls the inbox as normal.
 *  - Swipe sideways: slight = star / read, full = archive / crumple into the Bin.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SenderDayStackCard(
    messages: List<EmailMessage>,
    config: GlassThemeConfig,
    accentColor: Color,
    canFlickStack: () -> Boolean,
    onOpenFullEmail: (EmailMessage) -> Unit,
    onQuickSummary: (EmailMessage) -> Unit,
    onSlightSwipeLeft: (EmailMessage) -> Unit,
    onThrowToBin: (CrumpleBinAnimationState) -> Unit,
    onSlightSwipeRight: (EmailMessage) -> Unit,
    onFullSwipeRight: (EmailMessage) -> Unit,
    onToggleStar: (EmailMessage) -> Unit,
    modifier: Modifier = Modifier
) {
    if (messages.isEmpty()) return

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var topIndex by remember(messages.first().senderEmail, messages.first().timestamp.toLocalDate()) {
        mutableIntStateOf(0)
    }
    val safeIndex = topIndex.coerceIn(0, messages.lastIndex)
    val activeEmail = messages[safeIndex]

    val latestMessages by rememberUpdatedState(messages)
    val latestCanFlick by rememberUpdatedState(canFlickStack)
    val hapticsOn by rememberUpdatedState(config.hapticsEnabled)

    val brand = remember(activeEmail.senderName, activeEmail.senderEmail) {
        SenderBrandResolver.resolve(activeEmail.senderName, activeEmail.senderEmail)
    }
    val logoUrl = rememberSenderLogo(activeEmail.senderEmail)
    var logoFailed by remember(logoUrl) { mutableStateOf(false) }
    val showLogo = logoUrl != null && !logoFailed

    val keyPills = remember(activeEmail.id, activeEmail.subject, activeEmail.body) {
        EmailInfoExtractor.extractPills(activeEmail.subject, activeEmail.body)
    }

    var cardWidthPx by remember { mutableIntStateOf(1) }
    var cardHeightPx by remember { mutableIntStateOf(1) }
    var boundsInRoot by remember { mutableStateOf(Rect.Zero) }
    val dragOffsetX = remember { Animatable(0f) }
    val deckOffsetY = remember { Animatable(0f) }
    var lastHapticStage by remember { mutableIntStateOf(0) }

    val cardRadius = config.cardCornerRadiusDp.dp
    val glowStrength = if (config.softGlowEnabled) config.cardGlowIntensity.coerceIn(0f, 0.75f) else 0f
    val baseGlassColor = when (config.styleMode) {
        GlassStyleMode.LIQUID_GLASS -> Color(0xFF0E1B27)
        GlassStyleMode.FROSTED -> Color(0xFF132230)
        GlassStyleMode.SOLID -> Color(0xFF0C151E)
    }

    val swipeRatio = (dragOffsetX.value / cardWidthPx.toFloat().coerceAtLeast(1f)).coerceIn(-1f, 1f)
    val absRatio = abs(swipeRatio)
    val currentStage = when {
        absRatio >= config.fullSwipeThresholdFraction -> 2
        absRatio >= config.slightSwipeThresholdFraction -> 1
        else -> 0
    }

    /** Animates the deck to the next (+1) or previous (-1) card. */
    fun dealCard(direction: Int) {
        val count = latestMessages.size
        val target = topIndex + direction
        if (target !in 0 until count) return
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            val h = cardHeightPx.toFloat().coerceAtLeast(1f)
            deckOffsetY.animateTo(-direction * h * 0.45f, tween(120))
            topIndex = target
            deckOffsetY.snapTo(direction * h * 0.3f)
            deckOffsetY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged {
                cardWidthPx = it.width.coerceAtLeast(1)
                cardHeightPx = it.height.coerceAtLeast(1)
            }
            .onGloballyPositioned { boundsInRoot = it.boundsInRoot() }
    ) {
        val remainingBehind = (messages.size - 1 - safeIndex).coerceIn(0, 2)
        for (layer in remainingBehind downTo 1) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = (layer * 8).dp)
                    .offset(y = (layer * 7).dp)
                    .opticalGlass(
                        shape = RoundedCornerShape(cardRadius),
                        baseColor = baseGlassColor.copy(alpha = 0.75f),
                        glassOpacity = (config.glassOpacity - 0.1f * layer).coerceIn(0.45f, 0.95f),
                        refractionEnabled = config.refractionEnabled,
                        glowIntensity = glowStrength * 0.4f,
                        accentColor = brand.brandColor
                    )
            )
        }

        if (absRatio > 0.04f) {
            val isPullingRight = swipeRatio > 0f
            val stageColor = when {
                currentStage == 2 && !isPullingRight -> Color(0xFFFF5C7A)
                currentStage == 2 && isPullingRight -> Color(0xFF56E39F)
                else -> brand.brandColor
            }
            val stageLabel = when {
                isPullingRight && currentStage == 2 -> "Archive"
                isPullingRight -> if (activeEmail.isUnread) "Mark Read" else "Mark Unread"
                !isPullingRight && currentStage == 2 -> "Bin it"
                else -> if (activeEmail.isStarred) "Unstar" else "Star"
            }
            val stageIcon = when {
                isPullingRight && currentStage == 2 -> Icons.Outlined.Archive
                isPullingRight -> Icons.Outlined.MarkEmailRead
                !isPullingRight && currentStage == 2 -> Icons.Outlined.DeleteOutline
                else -> Icons.Rounded.Star
            }

            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(cardRadius))
                    .background(stageColor.copy(alpha = if (currentStage == 2) 0.24f else 0.12f))
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isPullingRight) Arrangement.Start else Arrangement.End
            ) {
                Icon(stageIcon, contentDescription = stageLabel, tint = stageColor, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(stageLabel, color = stageColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
                .graphicsLayer {
                    rotationZ = swipeRatio * 3.2f
                    val h = cardHeightPx.toFloat().coerceAtLeast(1f)
                    val lift = (abs(deckOffsetY.value) / h).coerceIn(0f, 1f)
                    translationY = deckOffsetY.value
                    alpha = 1f - lift * 0.9f
                    val s = 1f - lift * 0.06f
                    scaleX = s
                    scaleY = s
                }
                .fillMaxWidth()
                .opticalGlass(
                    shape = RoundedCornerShape(cardRadius),
                    baseColor = baseGlassColor,
                    glassOpacity = config.glassOpacity,
                    refractionEnabled = config.refractionEnabled,
                    glowIntensity = glowStrength,
                    isHighlighted = activeEmail.isUnread,
                    accentColor = brand.brandColor,
                    borderWidth = if (activeEmail.isUnread) 1.1.dp else 0.75.dp
                )
                // Vertical flick through the deck.
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    val minFlickSpeed = 0.45.dp.toPx() // px per ms, measured from touch-down to slop
                    val commitDistance = 24.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (latestMessages.size < 2 || !latestCanFlick()) return@awaitEachGesture
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var claimed = false
                        var dragY = 0f
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            tracker.addPosition(change.uptimeMillis, change.position)
                            if (!change.pressed) {
                                if (claimed) {
                                    change.consume()
                                    val vy = tracker.calculateVelocity().y
                                    val dir = if (dragY < 0f) 1 else -1
                                    val strongEnough = abs(dragY) > commitDistance || abs(vy) > 600f
                                    if (strongEnough) {
                                        dealCard(dir)
                                    } else {
                                        scope.launch { deckOffsetY.animateTo(0f, spring(dampingRatio = 0.6f)) }
                                    }
                                }
                                break
                            }
                            if (!claimed && change.isConsumed) break // a sideways swipe owns this gesture
                            val total = change.position - down.position
                            if (!claimed) {
                                if (abs(total.x) > slop && abs(total.x) >= abs(total.y)) break
                                if (abs(total.y) > slop && abs(total.y) > abs(total.x) * 1.2f) {
                                    val elapsed = (change.uptimeMillis - down.uptimeMillis).coerceAtLeast(1L)
                                    val speed = abs(total.y) / elapsed
                                    val wantsNext = total.y < 0f
                                    val hasCard = if (wantsNext) topIndex < latestMessages.lastIndex else topIndex > 0
                                    if (hasCard && speed >= minFlickSpeed && elapsed < 220L) {
                                        claimed = true
                                    } else {
                                        break // let the inbox scroll
                                    }
                                }
                            }
                            if (claimed) {
                                change.consume()
                                dragY = total.y
                                scope.launch { deckOffsetY.snapTo(total.y * 0.55f) }
                            }
                        }
                    }
                }
                .pointerInput(activeEmail.id, config.slightSwipeThresholdFraction, config.fullSwipeThresholdFraction) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val ratio = dragOffsetX.value / cardWidthPx.toFloat().coerceAtLeast(1f)
                            scope.launch {
                                when {
                                    ratio >= config.fullSwipeThresholdFraction -> {
                                        if (config.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onFullSwipeRight(activeEmail)
                                        dragOffsetX.snapTo(0f)
                                    }
                                    ratio >= config.slightSwipeThresholdFraction -> {
                                        onSlightSwipeRight(activeEmail)
                                        dragOffsetX.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
                                    }
                                    ratio <= -config.fullSwipeThresholdFraction -> {
                                        if (config.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onThrowToBin(
                                            CrumpleBinAnimationState(
                                                email = activeEmail,
                                                startCenter = boundsInRoot.center,
                                                startSize = boundsInRoot.size,
                                                startOffsetX = dragOffsetX.value
                                            )
                                        )
                                        dragOffsetX.snapTo(0f)
                                    }
                                    ratio <= -config.slightSwipeThresholdFraction -> {
                                        onSlightSwipeLeft(activeEmail)
                                        dragOffsetX.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
                                    }
                                    else -> {
                                        dragOffsetX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
                                    }
                                }
                                lastHapticStage = 0
                            }
                        },
                        onDragCancel = {
                            lastHapticStage = 0
                            scope.launch { dragOffsetX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)) }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (dragOffsetX.value + dragAmount).coerceIn(-cardWidthPx * 0.85f, cardWidthPx * 0.85f)
                            val nextMag = abs(next) / cardWidthPx.toFloat().coerceAtLeast(1f)
                            val stage = when {
                                nextMag >= config.fullSwipeThresholdFraction -> 2
                                nextMag >= config.slightSwipeThresholdFraction -> 1
                                else -> 0
                            }
                            if (stage != lastHapticStage) {
                                lastHapticStage = stage
                                if (stage > 0 && config.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            scope.launch { dragOffsetX.snapTo(next) }
                        }
                    )
                }
                .combinedClickable(
                    onClick = { onOpenFullEmail(activeEmail) },
                    onLongClick = {
                        if (config.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onQuickSummary(activeEmail)
                    }
                )
        ) {
            if (glowStrength > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    brand.brandColor.copy(alpha = glowStrength * 0.35f),
                                    Color.Transparent,
                                    brand.brandColor.copy(alpha = glowStrength * 0.25f)
                                )
                            )
                        )
                )
            }

            // Large faded brand mark on the right of the card.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(brand.brandColor.copy(alpha = brand.watermarkAlpha))
                    .border(1.dp, brand.brandColor.copy(alpha = brand.watermarkAlpha * 1.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (showLogo) {
                    SenderLogoImage(
                        url = logoUrl!!,
                        modifier = Modifier
                            .size(60.dp)
                            .graphicsLayer { alpha = 0.16f },
                        onError = { logoFailed = true }
                    )
                } else {
                    Text(
                        text = brand.shortBadge,
                        color = brand.brandColor.copy(alpha = brand.watermarkAlpha * 2.4f),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SenderAvatar(
                        logoUrl = if (showLogo) logoUrl else null,
                        badge = brand.shortBadge,
                        brandColor = brand.brandColor,
                        size = 38.dp,
                        onLogoError = { logoFailed = true }
                    )

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeEmail.senderName,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (activeEmail.isUnread) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (messages.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(brand.brandColor.copy(alpha = 0.22f))
                                        .padding(start = 4.dp, end = 6.dp, top = 1.dp, bottom = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Flick up for the next email",
                                        tint = brand.brandColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${safeIndex + 1}/${messages.size}",
                                        color = brand.brandColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Text(
                            text = activeEmail.subject,
                            color = if (activeEmail.isUnread) Color.White else TextPrimary.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            fontWeight = if (activeEmail.isUnread) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = activeEmail.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")),
                            color = if (activeEmail.isUnread) brand.brandColor else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (activeEmail.isUnread) FontWeight.SemiBold else FontWeight.Normal
                        )
                        IconButton(onClick = { onToggleStar(activeEmail) }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = if (activeEmail.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Star",
                                tint = if (activeEmail.isStarred) Color(0xFFFFD166) else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (activeEmail.preview.isNotBlank()) {
                    Text(
                        text = activeEmail.preview,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }

                if (keyPills.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        keyPills.forEach { pill ->
                            val pillTint = if (pill.isUrgent) brand.brandColor else accentColor
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pillTint.copy(alpha = 0.16f))
                                    .border(0.8.dp, pillTint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(pill.label, color = pillTint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
