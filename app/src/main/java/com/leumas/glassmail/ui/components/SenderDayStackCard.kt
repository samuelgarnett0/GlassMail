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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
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
import com.leumas.glassmail.model.CardDensity
import com.leumas.glassmail.model.WatermarkStyle
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentWidth
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.SwipeLayout
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.ui.theme.ScamRed
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SwipeStage { NONE, BROWSE, QUICK, FULL }

/**
 * One sender's emails for one day, shown as a physical deck of glass cards.
 *
 *  - Flick UP on the deck to deal the next card, flick DOWN to bring the previous one back.
 *    A flick is only claimed when the list is standing still ([canFlickStack]), it is quick, and there is
 *    a card in that direction. Anything else (slow drags, flicks on the first card downwards, flicks while
 *    the list is still gliding) scrolls the inbox as normal.
 *    How easily a flick counts is set by [GlassThemeConfig.flickSensitivity]; it can be turned off.
 *  - Swipe sideways, per [GlassThemeConfig.swipeLayout]:
 *      TWO_STAGE        slight = star / read, full = archive / crumple into the Bin
 *      THREE_STAGE      tiny = next / previous card, medium = star / read, full = archive / Bin
 *      BROWSE_AND_FULL  short = next / previous card, full = archive / Bin
 *    Pulling left goes to the next card (it slides away like a dealt card), pulling right goes back.
 *  - The card glows in the colour of the sender's logo; mail in Spam glows red, whatever the theme.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SenderDayStackCard(
    messages: List<EmailMessage>,
    config: GlassThemeConfig,
    accentColor: Color,
    canFlickStack: () -> Boolean,
    /** A finger went down on the card while the list was still: remember the scroll position. */
    onFlickGestureStart: () -> Unit = {},
    /** A flick was recognised after the list had started scrolling with it: put the list back. */
    onFlickRevertScroll: () -> Unit = {},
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
    val latestOnFlickStart by rememberUpdatedState(onFlickGestureStart)
    val latestOnFlickRevert by rememberUpdatedState(onFlickRevertScroll)
    var cardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val hapticsOn by rememberUpdatedState(config.hapticsEnabled)

    val resolvedBrand = remember(activeEmail.senderName, activeEmail.senderEmail) {
        SenderBrandResolver.resolve(activeEmail.senderName, activeEmail.senderEmail)
    }
    val logoUrl = rememberSenderLogo(activeEmail.senderEmail)
    var logoFailed by remember(logoUrl) { mutableStateOf(false) }
    val showLogo = logoUrl != null && !logoFailed
    val logoAccent = rememberLogoAccent(if (showLogo) logoUrl else null)
    val isSpam = activeEmail.destination == MailDestination.SPAM
    val brandColor = when {
        isSpam -> ScamRed
        logoAccent != null -> logoAccent
        else -> resolvedBrand.brandColor
    }
    // Pale brand colours (mint, sky blue) disappear on light glass: deepen them by day.
    val daylight = LocalGlassPalette.current.daylight
    val brand = resolvedBrand.copy(
        brandColor = if (isSpam) brandColor else lerp(brandColor, Color.Black, 0.4f * daylight * brandColor.luminance())
    )

    val keyPills = remember(activeEmail.id, activeEmail.subject, activeEmail.body, config.showKeyInfo) {
        if (!config.showKeyInfo) {
            emptyList()
        } else {
            EmailInfoExtractor.extractPills(
                activeEmail.subject,
                activeEmail.body,
                maxPills = if (config.cardDensity == CardDensity.COMPACT) 1 else 2,
                html = activeEmail.htmlBody,
                senderEmail = activeEmail.senderEmail
            )
        }
    }

    var cardWidthPx by remember { mutableIntStateOf(1) }
    var cardHeightPx by remember { mutableIntStateOf(1) }
    var boundsInRoot by remember { mutableStateOf(Rect.Zero) }
    val dragOffsetX = remember { Animatable(0f) }
    val deckOffsetY = remember { Animatable(0f) }
    var lastHapticStage by remember { mutableIntStateOf(0) }

    val cardRadius = config.cardCornerRadiusDp.dp
    val userGlow = if (config.softGlowEnabled) config.cardGlowIntensity.coerceIn(0f, 0.75f) else 0f
    // Spam always glows, and harder, so scams stand out even with glow turned down.
    val glowStrength = if (isSpam) maxOf(userGlow, 0.5f) else userGlow
    val baseGlassColor = when (config.styleMode) {
        GlassStyleMode.LIQUID_GLASS -> Color(0xFF0E1B27)
        GlassStyleMode.FROSTED -> Color(0xFF132230)
        GlassStyleMode.SOLID -> Color(0xFF0C151E)
    }

    var isDealing by remember { mutableStateOf(false) }
    val layout = config.swipeLayout
    val browseAt = when (layout) {
        SwipeLayout.TWO_STAGE -> Float.MAX_VALUE
        SwipeLayout.THREE_STAGE -> 0.1f
        SwipeLayout.BROWSE_AND_FULL -> 0.12f
    }
    val quickAt = when (layout) {
        SwipeLayout.TWO_STAGE -> config.slightSwipeThresholdFraction
        SwipeLayout.THREE_STAGE -> maxOf(config.slightSwipeThresholdFraction, 0.3f)
        SwipeLayout.BROWSE_AND_FULL -> Float.MAX_VALUE
    }
    val fullAt = when (layout) {
        SwipeLayout.THREE_STAGE -> maxOf(config.fullSwipeThresholdFraction, quickAt + 0.2f).coerceAtMost(0.8f)
        else -> config.fullSwipeThresholdFraction
    }

    fun stageFor(ratio: Float): SwipeStage {
        val a = abs(ratio)
        return when {
            a >= fullAt -> SwipeStage.FULL
            a >= quickAt -> SwipeStage.QUICK
            a >= browseAt -> SwipeStage.BROWSE
            else -> SwipeStage.NONE
        }
    }

    val swipeRatio = (dragOffsetX.value / cardWidthPx.toFloat().coerceAtLeast(1f)).coerceIn(-1f, 1f)
    val absRatio = abs(swipeRatio)
    val currentStage = stageFor(swipeRatio)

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

    /** Slides the card away sideways and the next (+1) / previous (-1) one in. */
    fun dealSideways(direction: Int) {
        val target = topIndex + direction
        if (target !in 0 until latestMessages.size) {
            scope.launch { dragOffsetX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)) }
            return
        }
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            isDealing = true
            val w = cardWidthPx.toFloat()
            dragOffsetX.animateTo(-direction * w * 0.9f, tween(130))
            topIndex = target
            dragOffsetX.snapTo(direction * w * 0.45f)
            isDealing = false
            dragOffsetX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged {
                cardWidthPx = it.width.coerceAtLeast(1)
                cardHeightPx = it.height.coerceAtLeast(1)
            }
            .onGloballyPositioned {
                boundsInRoot = it.boundsInRoot()
                cardCoords = it
            }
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

        if (absRatio > 0.04f && !isDealing) {
            val isPullingRight = swipeRatio > 0f
            // Pulling towards the Bin side: star (short) / bin (long). The other way: read / archive.
            val towardBin = isPullingRight == config.binOnRight
            val browseTarget = safeIndex + if (isPullingRight) -1 else 1
            val canBrowse = browseTarget in messages.indices
            val stageColor = when {
                currentStage == SwipeStage.FULL && towardBin -> Color(0xFFFF5C7A)
                currentStage == SwipeStage.FULL -> Color(0xFF56E39F)
                currentStage == SwipeStage.BROWSE -> if (canBrowse) accentColor else TextSecondary
                else -> brand.brandColor
            }
            val stageLabel = when (currentStage) {
                SwipeStage.FULL -> if (towardBin) "Bin it" else "Archive"
                SwipeStage.QUICK -> if (!towardBin) {
                    if (activeEmail.isUnread) "Mark Read" else "Mark Unread"
                } else {
                    if (activeEmail.isStarred) "Unstar" else "Star"
                }
                SwipeStage.BROWSE -> when {
                    !canBrowse -> if (isPullingRight) "First email" else "Last email"
                    isPullingRight -> "Previous ${browseTarget + 1}/${messages.size}"
                    else -> "Next ${browseTarget + 1}/${messages.size}"
                }
                SwipeStage.NONE -> when {
                    layout != SwipeLayout.TWO_STAGE && messages.size > 1 -> if (isPullingRight) "Previous" else "Next"
                    layout == SwipeLayout.BROWSE_AND_FULL -> if (towardBin) "Bin it" else "Archive"
                    !towardBin -> if (activeEmail.isUnread) "Mark Read" else "Mark Unread"
                    else -> if (activeEmail.isStarred) "Unstar" else "Star"
                }
            }
            val stageIcon = when {
                currentStage == SwipeStage.FULL && !towardBin -> Icons.Outlined.Archive
                currentStage == SwipeStage.FULL -> Icons.Outlined.DeleteOutline
                currentStage == SwipeStage.BROWSE || (currentStage == SwipeStage.NONE && layout != SwipeLayout.TWO_STAGE && messages.size > 1) ->
                    if (isPullingRight) Icons.AutoMirrored.Rounded.ArrowBack else Icons.AutoMirrored.Rounded.ArrowForward
                !towardBin -> Icons.Outlined.MarkEmailRead
                else -> Icons.Rounded.Star
            }
            val strong = currentStage == SwipeStage.FULL

            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(cardRadius))
                    .background(stageColor.copy(alpha = if (strong) 0.24f else 0.12f))
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isPullingRight) Arrangement.Start else Arrangement.End
            ) {
                Icon(stageIcon, contentDescription = stageLabel, tint = stageColor, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stageLabel,
                    color = stageColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.graphicsLayer { alpha = if (currentStage == SwipeStage.NONE) 0.55f else 1f }
                )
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
                .shadow(
                    elevation = (4f + 16f * glowStrength).dp,
                    shape = RoundedCornerShape(cardRadius),
                    ambientColor = brand.brandColor.copy(alpha = 0.6f),
                    spotColor = brand.brandColor
                )
                .opticalGlass(
                    shape = RoundedCornerShape(cardRadius),
                    baseColor = baseGlassColor,
                    glassOpacity = config.glassOpacity,
                    refractionEnabled = config.refractionEnabled,
                    glowIntensity = glowStrength,
                    isHighlighted = activeEmail.isUnread || isSpam,
                    accentColor = brand.brandColor,
                    borderWidth = if (activeEmail.isUnread || isSpam) 1.1.dp else 0.75.dp
                )
                // Vertical flick through the deck.
                //
                // Two ways to catch a flick:
                //  1. Early: the finger is already moving fast when it passes touch slop -> the card takes the
                //     gesture straight away and follows the finger.
                //  2. Late: the flick started gently, so the list began scrolling with it. When the finger lifts,
                //     if it was a short, quick, mostly-vertical flick, we take it back: cancel the list's fling,
                //     put the list back where it was and flip the card. Long or slow drags stay scrolls.
                .pointerInput(config.verticalStackFlick, config.flickSensitivity) {
                    if (!config.verticalStackFlick) return@pointerInput
                    val sens = config.flickSensitivity.coerceIn(0f, 1f)
                    val slop = viewConfiguration.touchSlop
                    val earlySpeed = (0.6f - 0.36f * sens).dp.toPx() // px/ms at touch slop
                    val earlyMaxMs = (170f + 200f * sens).toLong()
                    val verticalBias = 1.4f - 0.4f * sens
                    val commitDistance = (28f - 14f * sens).dp.toPx()
                    val lateMinDy = 18.dp.toPx()
                    val lateMaxDy = (130f + 80f * sens).dp.toPx()
                    val lateMaxMs = (230f + 170f * sens).toLong()
                    val lateSpeed = (1.5f - 0.85f * sens).dp.toPx() * 1000f // px/s at release
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (latestMessages.size < 2 || !latestCanFlick()) return@awaitEachGesture
                        latestOnFlickStart()
                        fun root(p: Offset): Offset = cardCoords?.takeIf { it.isAttached }?.localToRoot(p) ?: p
                        val downRoot = root(down.position)
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, downRoot)
                        var claimed = false
                        var passive = false // list is scrolling with the finger; we're only watching
                        var dragY = 0f
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val pos = root(change.position)
                            tracker.addPosition(change.uptimeMillis, pos)
                            val total = pos - downRoot
                            if (!change.pressed) {
                                if (claimed) {
                                    change.consume()
                                    val vy = tracker.calculateVelocity().y
                                    val dir = if (dragY < 0f) 1 else -1
                                    if (abs(dragY) > commitDistance || abs(vy) > 400f) {
                                        dealCard(dir)
                                    } else {
                                        scope.launch { deckOffsetY.animateTo(0f, spring(dampingRatio = 0.6f)) }
                                    }
                                } else if (passive) {
                                    val elapsed = change.uptimeMillis - down.uptimeMillis
                                    val vy = tracker.calculateVelocity().y
                                    val wantsNext = total.y < 0f
                                    val hasCard = if (wantsNext) topIndex < latestMessages.lastIndex else topIndex > 0
                                    val quickFlick = elapsed <= lateMaxMs &&
                                        abs(total.y) in lateMinDy..lateMaxDy &&
                                        abs(total.y) > abs(total.x) * verticalBias &&
                                        abs(vy) >= lateSpeed &&
                                        (vy < 0f) == wantsNext
                                    if (hasCard && quickFlick) {
                                        change.consume() // stops the list's fling
                                        latestOnFlickRevert()
                                        dealCard(if (wantsNext) 1 else -1)
                                    }
                                }
                                break
                            }
                            if (!claimed && change.isConsumed && !passive) break // a sideways swipe owns this gesture
                            if (!claimed && !passive) {
                                if (abs(total.x) > slop && abs(total.x) >= abs(total.y)) break
                                if (abs(total.y) > slop && abs(total.y) > abs(total.x) * verticalBias) {
                                    val elapsed = (change.uptimeMillis - down.uptimeMillis).coerceAtLeast(1L)
                                    val speed = maxOf(abs(total.y) / elapsed, abs(tracker.calculateVelocity().y) / 1000f)
                                    val wantsNext = total.y < 0f
                                    val hasCard = if (wantsNext) topIndex < latestMessages.lastIndex else topIndex > 0
                                    if (hasCard && speed >= earlySpeed && elapsed < earlyMaxMs && latestCanFlick()) {
                                        claimed = true
                                    } else {
                                        passive = true // let the inbox scroll, but keep watching for a quick flick
                                    }
                                }
                            }
                            if (claimed) {
                                change.consume()
                                dragY = change.position.y - down.position.y
                                scope.launch { deckOffsetY.snapTo(dragY * 0.55f) }
                            }
                        }
                    }
                }
                .pointerInput(activeEmail.id, safeIndex, messages.size, browseAt, quickAt, fullAt) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val ratio = dragOffsetX.value / cardWidthPx.toFloat().coerceAtLeast(1f)
                            val pullingRight = ratio > 0f
                            val towardBin = pullingRight == config.binOnRight
                            lastHapticStage = 0
                            when (stageFor(ratio)) {
                                SwipeStage.FULL -> scope.launch {
                                    if (config.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (!towardBin) {
                                        onFullSwipeRight(activeEmail)
                                    } else {
                                        onThrowToBin(
                                            CrumpleBinAnimationState(
                                                email = activeEmail,
                                                startCenter = boundsInRoot.center,
                                                startSize = boundsInRoot.size,
                                                startOffsetX = dragOffsetX.value
                                            )
                                        )
                                    }
                                    dragOffsetX.snapTo(0f)
                                }
                                SwipeStage.QUICK -> scope.launch {
                                    if (!towardBin) onSlightSwipeRight(activeEmail) else onSlightSwipeLeft(activeEmail)
                                    dragOffsetX.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
                                }
                                SwipeStage.BROWSE -> dealSideways(if (pullingRight) -1 else 1)
                                SwipeStage.NONE -> scope.launch {
                                    dragOffsetX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
                                }
                            }
                        },
                        onDragCancel = {
                            lastHapticStage = 0
                            scope.launch { dragOffsetX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)) }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (dragOffsetX.value + dragAmount).coerceIn(-cardWidthPx * 0.85f, cardWidthPx * 0.85f)
                            val stage = stageFor(next / cardWidthPx.toFloat().coerceAtLeast(1f)).ordinal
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
                                    brand.brandColor.copy(alpha = 0.06f + glowStrength * 0.45f),
                                    brand.brandColor.copy(alpha = 0.02f),
                                    brand.brandColor.copy(alpha = 0.04f + glowStrength * 0.3f)
                                )
                            )
                        )
                )
            }

            // Large faded brand mark on the right of the card.
            if (config.showLogoWatermark && config.watermarkStyle == WatermarkStyle.BIG) {
                // Big blown-up logo, cut off by the card's edge.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(cardRadius))
                ) {
                    val bigModifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 46.dp)
                        .requiredSize(170.dp)
                        .graphicsLayer { alpha = if (showLogo) 0.17f else 1f }
                    if (showLogo) {
                        LogoWatermarkImage(url = logoUrl!!, modifier = bigModifier, onError = { logoFailed = true })
                    } else {
                        Text(
                            text = brand.shortBadge,
                            color = brand.brandColor.copy(alpha = brand.watermarkAlpha * 2.4f),
                            fontSize = 96.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-4).sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .offset(x = 30.dp)
                                .wrapContentWidth(unbounded = true)
                        )
                    }
                }
            } else if (config.showLogoWatermark) Box(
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
                    LogoWatermarkImage(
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
                    .padding(
                        horizontal = 14.dp,
                        vertical = when (config.cardDensity) {
                            CardDensity.COMPACT -> 9.dp
                            CardDensity.COMFORTABLE -> 13.dp
                            CardDensity.SPACIOUS -> 16.dp
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(if (config.cardDensity == CardDensity.COMPACT) 4.dp else 6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (config.showSenderLogo) {
                        SenderAvatar(
                            logoUrl = if (showLogo) logoUrl else null,
                            badge = brand.shortBadge,
                            brandColor = brand.brandColor,
                            size = if (config.cardDensity == CardDensity.COMPACT) 32.dp else 38.dp,
                            onLogoError = { logoFailed = true }
                        )
                        Spacer(Modifier.width(10.dp))
                    }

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
                                        if (config.verticalStackFlick || layout == SwipeLayout.TWO_STAGE) {
                                            Icons.Rounded.KeyboardArrowUp
                                        } else {
                                            Icons.Rounded.SwapHoriz
                                        },
                                        contentDescription = "More emails from this sender",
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
                            color = if (activeEmail.isUnread) TextPrimary else TextPrimary.copy(alpha = 0.9f),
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

                val previewLines = config.cardDensity.previewLines
                if (previewLines > 0 && activeEmail.preview.isNotBlank()) {
                    Text(
                        text = activeEmail.preview,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = previewLines,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }

                if (isSpam) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ScamRed.copy(alpha = 0.18f))
                            .border(0.8.dp, ScamRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ScamRed, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Marked as spam — don't trust links or payment requests",
                            color = ScamRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (keyPills.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        keyPills.forEach { pill ->
                            KeyInfoPill(pill, tint = if (pill.isUrgent) brand.brandColor else accentColor)
                        }
                    }
                }
            }
        }
    }
}
