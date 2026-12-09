package com.leumas.glassmail.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AllInbox
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.sharp.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.sharp.Delete
import androidx.compose.material.icons.sharp.Inbox
import androidx.compose.material.icons.sharp.Report
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.model.BottomBarLabelMode
import com.leumas.glassmail.model.BottomBarStyle
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.NavIconSet
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

private data class CategoryPillSpec(
    val category: MailCategory,
    val shortLabel: String,
    val icon: ImageVector
)

private data class NavSpec(
    val destination: MailDestination,
    val label: String
)

private val NavItems = listOf(
    NavSpec(MailDestination.INBOX, "Inbox"),
    NavSpec(MailDestination.DRAFTS_SENT, "Sent"),
    NavSpec(MailDestination.SPAM, "Spam"),
    NavSpec(MailDestination.BIN, "Bin")
)

/** The bottom bar icon for [destination] in the chosen icon family. */
fun navIconFor(destination: MailDestination, set: NavIconSet): ImageVector = when (set) {
    NavIconSet.OUTLINED -> when (destination) {
        MailDestination.INBOX -> Icons.Outlined.Inbox
        MailDestination.DRAFTS_SENT -> Icons.AutoMirrored.Outlined.Send
        MailDestination.SPAM -> Icons.Outlined.Report
        MailDestination.BIN -> Icons.Outlined.Delete
    }
    NavIconSet.FILLED -> when (destination) {
        MailDestination.INBOX -> Icons.Filled.Inbox
        MailDestination.DRAFTS_SENT -> Icons.AutoMirrored.Filled.Send
        MailDestination.SPAM -> Icons.Filled.Report
        MailDestination.BIN -> Icons.Filled.Delete
    }
    NavIconSet.ROUNDED -> when (destination) {
        MailDestination.INBOX -> Icons.Rounded.Inbox
        MailDestination.DRAFTS_SENT -> Icons.AutoMirrored.Rounded.Send
        MailDestination.SPAM -> Icons.Rounded.Report
        MailDestination.BIN -> Icons.Rounded.Delete
    }
    NavIconSet.SHARP -> when (destination) {
        MailDestination.INBOX -> Icons.Sharp.Inbox
        MailDestination.DRAFTS_SENT -> Icons.AutoMirrored.Sharp.Send
        MailDestination.SPAM -> Icons.Sharp.Report
        MailDestination.BIN -> Icons.Sharp.Delete
    }
    NavIconSet.PLAYFUL -> when (destination) {
        MailDestination.INBOX -> Icons.Rounded.Mail
        MailDestination.DRAFTS_SENT -> Icons.Rounded.RocketLaunch
        MailDestination.SPAM -> Icons.Rounded.GppMaybe
        MailDestination.BIN -> Icons.Rounded.DeleteSweep
    }
}

private val CategoryItems = listOf(
    CategoryPillSpec(MailCategory.PRIMARY, "Primary", Icons.Outlined.Inbox),
    CategoryPillSpec(MailCategory.PROMOTIONS, "Promos", Icons.Outlined.LocalOffer),
    CategoryPillSpec(MailCategory.UPDATES, "Updates", Icons.Outlined.Notifications),
    CategoryPillSpec(MailCategory.SOCIAL, "Social", Icons.Outlined.People),
    CategoryPillSpec(MailCategory.ALL, "All", Icons.Outlined.AllInbox)
)

private enum class BarGesture { NONE, SCRUB, CATEGORIES }

/** Smooth 0..1 falloff around the finger, like a dock magnifier (no hard edges = no "pop"). */
private fun lensStrength(distancePx: Float, radiusPx: Float): Float {
    if (radiusPx <= 0f) return 0f
    val t = (1f - distancePx / radiusPx).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Floating glass navigation pill.
 *
 * Gestures (all on one pointer stream so they can flow into each other without lifting a finger):
 *  - tap an item                       -> go there
 *  - drag sideways                     -> scrub with a magnifying lens; release to select
 *  - press & hold Inbox, or pull up from Inbox -> category strip opens; slide to a category; release to pick
 */
@Composable
fun SmoothScrubBar(
    currentDestination: MailDestination,
    selectedCategory: MailCategory,
    config: GlassThemeConfig,
    accentColor: Color,
    binLidBounceTrigger: Int,
    binAwaitingDrop: Boolean,
    onSelectDestination: (MailDestination) -> Unit,
    onSelectCategory: (MailCategory) -> Unit,
    onBinPositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    /** Round button shown to the right of the bar (search or compose, per settings). */
    trailingButton: (@Composable () -> Unit)? = null,
    /** Content stacked just above the bar (e.g. the bottom search field). */
    aboveBar: (@Composable () -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val labelMode = config.bottomBarLabelMode
    val barStyle = config.bottomBarStyle

    var trackWidthPx by remember { mutableIntStateOf(1) }
    var trackLeftInRoot by remember { mutableFloatStateOf(0f) }
    var gesture by remember { mutableStateOf(BarGesture.NONE) }
    var fingerX by remember { mutableFloatStateOf(0f) }

    var categoryOpen by remember { mutableStateOf(false) }
    var stripWidthPx by remember { mutableIntStateOf(1) }
    var stripLeftInRoot by remember { mutableFloatStateOf(0f) }
    var categoryFingerX by remember { mutableFloatStateOf(-1f) }
    var hoveredCategory by remember { mutableIntStateOf(0) }

    val latestCategory by rememberUpdatedState(selectedCategory)
    val latestSelectDestination by rememberUpdatedState(onSelectDestination)
    val latestSelectCategory by rememberUpdatedState(onSelectCategory)
    val hapticsOn by rememberUpdatedState(config.hapticsEnabled)

    fun tick() {
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun thunk() {
        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val binBounce = remember { Animatable(0f) }
    LaunchedEffect(binLidBounceTrigger) {
        if (binLidBounceTrigger > 0) {
            binBounce.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
            binBounce.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
        }
    }
    val binOpen by animateFloatAsState(
        targetValue = if (binAwaitingDrop) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "bin_open"
    )

    val slotCount = NavItems.size
    val slotWidthPx = trackWidthPx.toFloat() / slotCount
    val currentIndex = NavItems.indexOfFirst { it.destination == currentDestination }.coerceAtLeast(0)
    val isScrubbing = gesture == BarGesture.SCRUB
    val hoveredIndex = if (isScrubbing) {
        (fingerX / slotWidthPx).toInt().coerceIn(0, slotCount - 1)
    } else {
        currentIndex
    }

    val indicatorTarget = if (isScrubbing) {
        (fingerX - slotWidthPx / 2f).coerceIn(0f, (trackWidthPx - slotWidthPx).coerceAtLeast(0f))
    } else {
        currentIndex * slotWidthPx
    }
    val indicatorX by animateFloatAsState(
        targetValue = indicatorTarget,
        animationSpec = if (isScrubbing) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f)
        },
        label = "scrub_indicator"
    )

    fun categoryIndexAt(xInStrip: Float): Int {
        val w = stripWidthPx.toFloat() / CategoryItems.size
        return (xInStrip / w).toInt().coerceIn(0, CategoryItems.lastIndex)
    }

    fun openCategories() {
        hoveredCategory = CategoryItems.indexOfFirst { it.category == latestCategory }.coerceAtLeast(0)
        categoryFingerX = -1f
        categoryOpen = true
        gesture = BarGesture.CATEGORIES
        thunk()
    }

    fun closeCategories() {
        categoryOpen = false
        categoryFingerX = -1f
    }

    val pillRadius = (config.pillCornerRadiusDp + 10).dp
    val glowAlpha = if (config.softGlowEnabled) config.cardGlowIntensity.coerceIn(0f, 0.65f) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.Start
    ) {
        aboveBar?.let {
            Box(Modifier.padding(bottom = 10.dp)) { it() }
        }

        AnimatedVisibility(
            visible = categoryOpen,
            enter = fadeIn() + scaleIn(initialScale = 0.92f) + slideInVertically { it / 3 },
            exit = fadeOut() + scaleOut(targetScale = 0.92f) + slideOutVertically { it / 3 },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            val catSlotW = stripWidthPx.toFloat() / CategoryItems.size
            val activeCat = hoveredCategory.coerceIn(0, CategoryItems.lastIndex)
            val lensTarget = if (categoryFingerX >= 0f) {
                (categoryFingerX - catSlotW / 2f).coerceIn(0f, (stripWidthPx - catSlotW).coerceAtLeast(0f))
            } else {
                activeCat * catSlotW
            }
            val lensX by animateFloatAsState(
                targetValue = lensTarget,
                animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy),
                label = "category_lens"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(56.dp)
                    .opticalGlass(
                        shape = CircleShape,
                        baseColor = Color(0xFF0D1924),
                        glassOpacity = config.glassOpacity.coerceAtLeast(0.92f),
                        refractionEnabled = config.refractionEnabled,
                        glowIntensity = glowAlpha,
                        isHighlighted = true,
                        accentColor = accentColor,
                        borderWidth = 1.1.dp
                    )
                    .padding(4.dp)
                    .onGloballyPositioned {
                        stripWidthPx = it.size.width.coerceAtLeast(1)
                        stripLeftInRoot = it.positionInRoot().x
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(lensX.roundToInt(), 0) }
                        .width(with(density) { (catSlotW - 2f).coerceAtLeast(0f).toDp() })
                        .height(48.dp)
                        .opticalGlass(
                            shape = CircleShape,
                            baseColor = Color(0xFF172D40),
                            glassOpacity = 0.94f,
                            refractionEnabled = config.refractionEnabled,
                            glowIntensity = glowAlpha,
                            isHighlighted = true,
                            accentColor = accentColor,
                            borderWidth = 1.dp
                        )
                )

                Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    CategoryItems.forEachIndexed { idx, spec ->
                        val center = catSlotW * (idx + 0.5f)
                        val lens = if (categoryFingerX >= 0f) {
                            lensStrength(abs(categoryFingerX - center), catSlotW * 1.2f)
                        } else if (idx == activeCat) {
                            0.4f
                        } else {
                            0f
                        }
                        val scale by animateFloatAsState(
                            targetValue = 1f + 0.3f * lens,
                            animationSpec = spring(stiffness = 1400f, dampingRatio = 0.85f),
                            label = "cat_scale_$idx"
                        )
                        val lit = idx == activeCat
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable {
                                    latestSelectDestination(MailDestination.INBOX)
                                    latestSelectCategory(spec.category)
                                    closeCategories()
                                    thunk()
                                }
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = if (lit) accentColor else TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = spec.shortLabel,
                                color = if (lit) TextPrimary else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (lit) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .opticalGlass(
                        shape = if (barStyle == BottomBarStyle.LIQUID_LENS) CircleShape else RoundedCornerShape(pillRadius),
                        baseColor = Color(0xFF0A131C),
                        glassOpacity = config.glassOpacity,
                        refractionEnabled = config.refractionEnabled,
                        glowIntensity = glowAlpha,
                        accentColor = accentColor
                    )
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .onGloballyPositioned { coords ->
                            trackWidthPx = coords.size.width.coerceAtLeast(1)
                            trackLeftInRoot = coords.positionInRoot().x
                        }
                        .pointerInput(Unit) {
                            val slop = viewConfiguration.touchSlop
                            val holdMs = 320L
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val slotW = size.width.toFloat() / slotCount
                                val downSlot = (down.position.x / slotW).toInt().coerceIn(0, slotCount - 1)
                                val startedOnInbox = downSlot == 0
                                val categoriesWereOpen = categoryOpen
                                var mode = BarGesture.NONE
                                var movedInCategories = false
                                var categoryStartX = 0f
                                var lastEventTime = down.uptimeMillis

                                fun updateCategoryFinger(xInTrack: Float) {
                                    val x = (xInTrack + trackLeftInRoot - stripLeftInRoot)
                                        .coerceIn(0f, stripWidthPx.toFloat())
                                    categoryFingerX = x
                                    val idx = categoryIndexAt(x)
                                    if (idx != hoveredCategory) {
                                        hoveredCategory = idx
                                        tick()
                                    }
                                }

                                while (true) {
                                    val waitForHold = mode == BarGesture.NONE && startedOnInbox && !categoriesWereOpen
                                    val remaining = holdMs - (lastEventTime - down.uptimeMillis)
                                    val event = if (waitForHold) {
                                        withTimeoutOrNull(remaining.coerceAtLeast(1L)) { awaitPointerEvent() }
                                    } else {
                                        awaitPointerEvent()
                                    }

                                    if (event == null) {
                                        // Held Inbox without moving: open the category strip.
                                        mode = BarGesture.CATEGORIES
                                        categoryStartX = down.position.x
                                        openCategories()
                                        continue
                                    }

                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    lastEventTime = change.uptimeMillis
                                    if (!change.pressed) {
                                        when (mode) {
                                            BarGesture.NONE -> {
                                                if (categoriesWereOpen) closeCategories()
                                                latestSelectDestination(NavItems[downSlot].destination)
                                            }
                                            BarGesture.SCRUB -> {
                                                val finalSlot = (fingerX / slotW).toInt().coerceIn(0, slotCount - 1)
                                                latestSelectDestination(NavItems[finalSlot].destination)
                                                thunk()
                                            }
                                            BarGesture.CATEGORIES -> {
                                                if (movedInCategories) {
                                                    latestSelectDestination(MailDestination.INBOX)
                                                    latestSelectCategory(CategoryItems[hoveredCategory].category)
                                                    closeCategories()
                                                    thunk()
                                                }
                                                // Held without sliding: leave the strip open so it can be tapped.
                                            }
                                        }
                                        change.consume()
                                        break
                                    }

                                    val delta = change.position - down.position
                                    if (mode == BarGesture.NONE) {
                                        val pullingUp = -delta.y > slop && abs(delta.y) > abs(delta.x)
                                        when {
                                            startedOnInbox && pullingUp -> {
                                                mode = BarGesture.CATEGORIES
                                                categoryStartX = change.position.x
                                                openCategories()
                                            }
                                            abs(delta.x) > slop -> {
                                                if (categoriesWereOpen) closeCategories()
                                                mode = BarGesture.SCRUB
                                                gesture = BarGesture.SCRUB
                                                fingerX = change.position.x.coerceIn(0f, size.width.toFloat())
                                                tick()
                                            }
                                        }
                                    }

                                    when (mode) {
                                        BarGesture.SCRUB -> {
                                            val before = (fingerX / slotW).toInt()
                                            fingerX = change.position.x.coerceIn(0f, size.width.toFloat())
                                            if ((fingerX / slotW).toInt() != before) tick()
                                            change.consume()
                                        }
                                        BarGesture.CATEGORIES -> {
                                            if (abs(change.position.x - categoryStartX) > slop) movedInCategories = true
                                            if (movedInCategories) updateCategoryFinger(change.position.x)
                                            change.consume()
                                        }
                                        BarGesture.NONE -> Unit
                                    }
                                }
                                gesture = BarGesture.NONE
                            }
                        }
                ) {
                    if (barStyle == BottomBarStyle.CLASSIC) {
                        val thumbScale by animateFloatAsState(
                            targetValue = if (isScrubbing) 1.06f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "thumb_scale"
                        )
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(indicatorX.roundToInt(), 0) }
                                .width(with(density) { slotWidthPx.toDp() })
                                .height(52.dp)
                                .graphicsLayer {
                                    scaleX = thumbScale
                                    scaleY = thumbScale
                                }
                                .opticalGlass(
                                    shape = RoundedCornerShape(22.dp),
                                    baseColor = Color(0xFF142738),
                                    glassOpacity = 0.92f,
                                    refractionEnabled = config.refractionEnabled,
                                    glowIntensity = glowAlpha,
                                    isHighlighted = true,
                                    accentColor = accentColor,
                                    borderWidth = 1.1.dp
                                )
                        )
                    }

                    NavItemsRow(
                        labelMode = labelMode,
                        iconSet = config.navIconSet,
                        hoveredIndex = hoveredIndex,
                        isScrubbing = isScrubbing,
                        fingerX = fingerX,
                        slotWidthPx = slotWidthPx,
                        selectedCategory = selectedCategory,
                        accentColor = accentColor,
                        binBounce = binBounce.value,
                        binOpen = binOpen,
                        perItemMagnify = barStyle == BottomBarStyle.CLASSIC,
                        inLens = false,
                        onBinPositioned = onBinPositioned,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (barStyle == BottomBarStyle.LIQUID_LENS) {
                LiquidLens(
                    indicatorX = indicatorX,
                    slotWidthPx = slotWidthPx,
                    trackWidthPx = trackWidthPx,
                    isScrubbing = isScrubbing
                ) {
                    NavItemsRow(
                        labelMode = labelMode,
                        iconSet = config.navIconSet,
                        hoveredIndex = hoveredIndex,
                        isScrubbing = isScrubbing,
                        fingerX = fingerX,
                        slotWidthPx = slotWidthPx,
                        selectedCategory = selectedCategory,
                        accentColor = accentColor,
                        binBounce = binBounce.value,
                        binOpen = binOpen,
                        perItemMagnify = false,
                        inLens = true,
                        onBinPositioned = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            }

            trailingButton?.invoke()
        }
    }
}

/** The four destinations. Drawn once normally and, in Liquid lens style, again magnified inside the lens. */
@Composable
private fun NavItemsRow(
    labelMode: BottomBarLabelMode,
    iconSet: NavIconSet,
    hoveredIndex: Int,
    isScrubbing: Boolean,
    fingerX: Float,
    slotWidthPx: Float,
    selectedCategory: MailCategory,
    accentColor: Color,
    binBounce: Float,
    binOpen: Float,
    perItemMagnify: Boolean,
    inLens: Boolean,
    onBinPositioned: ((Offset) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        NavItems.forEachIndexed { index, spec ->
            val icon = navIconFor(spec.destination, iconSet)
            val isBin = spec.destination == MailDestination.BIN
            val selected = hoveredIndex == index
            val center = slotWidthPx * (index + 0.5f)
            val lens = if (isScrubbing && perItemMagnify) lensStrength(abs(fingerX - center), slotWidthPx * 1.25f) else 0f

            // Springs that follow the finger closely while scrubbing, then settle softly.
            val stiffness = if (isScrubbing) 1500f else Spring.StiffnessLow
            val magnify by animateFloatAsState(
                targetValue = lens,
                animationSpec = spring(stiffness = stiffness, dampingRatio = 0.85f),
                label = "nav_lens_$index"
            )
            val reveal by animateFloatAsState(
                targetValue = if (inLens) 1f else if (isScrubbing && perItemMagnify) lens else if (selected) 1f else 0f,
                animationSpec = spring(stiffness = stiffness, dampingRatio = 0.9f),
                label = "nav_reveal_$index"
            )
            val tint = if (inLens) TextPrimary else lerp(TextSecondary, TextPrimary, maxOf(magnify, if (selected) 1f else 0f))
            val labelText = if (spec.destination == MailDestination.INBOX && selectedCategory != MailCategory.ALL) {
                selectedCategory.label
            } else {
                spec.label
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .then(
                        if (isBin && onBinPositioned != null) {
                            Modifier.onGloballyPositioned { onBinPositioned(it.boundsInRoot().center) }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val binExtra = if (isBin) binBounce * 0.35f + binOpen * 0.22f else 0f
                val iconModifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                        val s = 1f + 0.42f * magnify + binExtra
                        scaleX = s
                        scaleY = s
                        if (labelMode == BottomBarLabelMode.HYBRID) {
                            translationY = -7.dp.toPx() * reveal
                        }
                        if (isBin) rotationZ = binBounce * -18f + binOpen * -12f
                    }
                val iconTint = if (isBin && binOpen > 0.01f) lerp(tint, Color(0xFFFF6B81), binOpen) else tint

                when (labelMode) {
                    BottomBarLabelMode.ICON_ONLY -> {
                        Icon(icon, contentDescription = spec.label, tint = iconTint, modifier = iconModifier)
                    }
                    BottomBarLabelMode.TEXT_ONLY -> {
                        Text(
                            text = labelText,
                            color = if (selected || inLens) accentColor else tint,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.graphicsLayer {
                                val s = 1f + 0.28f * magnify + binExtra * 0.5f
                                scaleX = s
                                scaleY = s
                            }
                        )
                    }
                    BottomBarLabelMode.BOTH -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer {
                                val s = 1f + 0.22f * magnify
                                scaleX = s
                                scaleY = s
                            }
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        if (isBin) {
                                            val s = 1f + binExtra
                                            scaleX = s
                                            scaleY = s
                                            rotationZ = binBounce * -18f + binOpen * -12f
                                        }
                                    }
                            )
                            Text(
                                text = labelText,
                                color = if (selected || inLens) accentColor else tint,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                    BottomBarLabelMode.HYBRID -> {
                        Icon(icon, contentDescription = spec.label, tint = iconTint, modifier = iconModifier)
                        // Always laid out, only faded/moved with graphicsLayer:
                        // the label never changes the slot's height, so the icon can't jump.
                        Text(
                            text = labelText,
                            color = accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 3.dp)
                                .graphicsLayer {
                                    alpha = reveal
                                    translationY = 4.dp.toPx() * (1f - reveal)
                                    val s = 0.85f + 0.15f * reveal
                                    scaleX = s
                                    scaleY = s
                                }
                        )
                    }
                }
            }
        }
    }
}
