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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

private data class CategoryPillSpec(
    val category: MailCategory,
    val shortLabel: String,
    val icon: ImageVector
)

@Composable
fun SmoothScrubBar(
    currentDestination: MailDestination,
    selectedCategory: MailCategory,
    config: GlassThemeConfig,
    accentColor: Color,
    binLidBounceTrigger: Int,
    onSelectDestination: (MailDestination) -> Unit,
    onSelectCategory: (MailCategory) -> Unit,
    onBinPositioned: (Offset) -> Unit,
    onComposeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val destinations = MailDestination.entries

    val categorySpecs = remember {
        listOf(
            CategoryPillSpec(MailCategory.PRIMARY, "Primary", Icons.Outlined.Inbox),
            CategoryPillSpec(MailCategory.PROMOTIONS, "Promos", Icons.Outlined.LocalOffer),
            CategoryPillSpec(MailCategory.UPDATES, "Updates", Icons.Outlined.Notifications),
            CategoryPillSpec(MailCategory.SOCIAL, "Social", Icons.Outlined.People),
            CategoryPillSpec(MailCategory.ALL, "All", Icons.Outlined.AllInbox)
        )
    }

    var trackWidthPx by remember { mutableIntStateOf(1) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFingerX by remember { mutableFloatStateOf(0f) }
    var lastHapticSlot by remember { mutableIntStateOf(-1) }

    var categoryScrubOpen by remember { mutableStateOf(false) }
    var categoryStripWidthPx by remember { mutableIntStateOf(1) }
    var categoryFingerX by remember { mutableFloatStateOf(-1f) }
    var hoveredCategoryIndex by remember {
        mutableIntStateOf(categorySpecs.indexOfFirst { it.category == selectedCategory }.coerceAtLeast(0))
    }

    val binBounce = remember { Animatable(0f) }
    LaunchedEffect(binLidBounceTrigger) {
        if (binLidBounceTrigger > 0) {
            binBounce.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
            binBounce.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
        }
    }

    val slotWidthPx = trackWidthPx.toFloat() / destinations.size.coerceAtLeast(1)
    val currentDestIndex = destinations.indexOf(currentDestination).coerceAtLeast(0)
    val targetIndicatorX = if (isScrubbing) {
        (scrubFingerX - slotWidthPx / 2f).coerceIn(0f, (trackWidthPx - slotWidthPx).coerceAtLeast(0f))
    } else {
        currentDestIndex * slotWidthPx
    }

    val smoothIndicatorX by animateFloatAsState(
        targetValue = targetIndicatorX,
        animationSpec = if (isScrubbing) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f)
        },
        label = "smooth_scrub_indicator"
    )

    val hoveredSlotIndex = if (isScrubbing) {
        (scrubFingerX / slotWidthPx).toInt().coerceIn(0, destinations.lastIndex)
    } else {
        currentDestIndex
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
        // Sleek horizontal icon + small-label category scrubber above the pill when holding Inbox
        AnimatedVisibility(
            visible = categoryScrubOpen,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            val catCount = categorySpecs.size
            val catSlotWidthPx = categoryStripWidthPx.toFloat() / catCount.coerceAtLeast(1)
            val activeCatIdx = hoveredCategoryIndex.coerceIn(0, categorySpecs.lastIndex)
            val catLensX = if (categoryFingerX >= 0f) {
                (categoryFingerX - catSlotWidthPx / 2f).coerceIn(0f, (categoryStripWidthPx - catSlotWidthPx).coerceAtLeast(0f))
            } else {
                activeCatIdx * catSlotWidthPx
            }
            val smoothCatLensX by animateFloatAsState(
                targetValue = catLensX,
                animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy),
                label = "cat_scrub_lens"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(52.dp)
                    .onGloballyPositioned { categoryStripWidthPx = it.size.width.coerceAtLeast(1) }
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
                    .pointerInput(catCount) {
                        detectDragGestures(
                            onDragStart = { offset: Offset ->
                                categoryFingerX = offset.x.coerceIn(0f, categoryStripWidthPx.toFloat())
                                val idx = (categoryFingerX / catSlotWidthPx).toInt().coerceIn(0, categorySpecs.lastIndex)
                                hoveredCategoryIndex = idx
                                if (config.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDrag = { change: PointerInputChange, _: Offset ->
                                change.consume()
                                categoryFingerX = change.position.x.coerceIn(0f, categoryStripWidthPx.toFloat())
                                val idx = (categoryFingerX / catSlotWidthPx).toInt().coerceIn(0, categorySpecs.lastIndex)
                                if (idx != hoveredCategoryIndex) {
                                    hoveredCategoryIndex = idx
                                    if (config.hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onDragEnd = {
                                val chosen = categorySpecs[hoveredCategoryIndex.coerceIn(0, categorySpecs.lastIndex)].category
                                onSelectDestination(MailDestination.INBOX)
                                onSelectCategory(chosen)
                                categoryScrubOpen = false
                                categoryFingerX = -1f
                                if (config.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onDragCancel = {
                                categoryScrubOpen = false
                                categoryFingerX = -1f
                            }
                        )
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(smoothCatLensX.roundToInt(), 0) }
                        .width(with(density) { (catSlotWidthPx - 4f).coerceAtLeast(0f).toDp() })
                        .height(44.dp)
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

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    categorySpecs.forEachIndexed { idx, spec ->
                        val itemCenterX = catSlotWidthPx * (idx + 0.5f)
                        val dist = if (categoryFingerX >= 0f) abs(categoryFingerX - itemCenterX) else Float.MAX_VALUE
                        val proximity = if (categoryFingerX >= 0f && catSlotWidthPx > 0f) {
                            (1f - (dist / (catSlotWidthPx * 0.9f))).coerceIn(0f, 1f)
                        } else if (idx == activeCatIdx) {
                            0.35f
                        } else {
                            0f
                        }
                        val itemScale by animateFloatAsState(
                            targetValue = 1f + (0.28f * proximity),
                            animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.72f),
                            label = "cat_item_scale_$idx"
                        )
                        val highlighted = idx == activeCatIdx || proximity > 0.45f

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = itemScale
                                    scaleY = itemScale
                                }
                                .clickable {
                                    onSelectDestination(MailDestination.INBOX)
                                    onSelectCategory(spec.category)
                                    categoryScrubOpen = false
                                    categoryFingerX = -1f
                                }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = spec.shortLabel,
                                tint = if (highlighted) accentColor else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = spec.shortLabel,
                                color = if (highlighted) Color.White else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .opticalGlass(
                        shape = RoundedCornerShape(pillRadius),
                        baseColor = Color(0xFF0A131C),
                        glassOpacity = config.glassOpacity,
                        refractionEnabled = config.refractionEnabled,
                        glowIntensity = glowAlpha,
                        accentColor = accentColor
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            trackWidthPx = coords.size.width.coerceAtLeast(1)
                        }
                        .pointerInput(destinations.size) {
                            detectDragGestures(
                                onDragStart = { offset: Offset ->
                                    if (categoryScrubOpen) {
                                        categoryFingerX = offset.x.coerceIn(0f, categoryStripWidthPx.toFloat())
                                        return@detectDragGestures
                                    }
                                    isScrubbing = true
                                    scrubFingerX = offset.x.coerceIn(0f, trackWidthPx.toFloat())
                                    val slot = (scrubFingerX / slotWidthPx).toInt().coerceIn(0, destinations.lastIndex)
                                    lastHapticSlot = slot
                                    if (config.hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    if (categoryScrubOpen) {
                                        val chosen = categorySpecs[hoveredCategoryIndex.coerceIn(0, categorySpecs.lastIndex)].category
                                        onSelectDestination(MailDestination.INBOX)
                                        onSelectCategory(chosen)
                                        categoryScrubOpen = false
                                        categoryFingerX = -1f
                                        return@detectDragGestures
                                    }
                                    if (isScrubbing) {
                                        val finalSlot = (scrubFingerX / slotWidthPx).toInt().coerceIn(0, destinations.lastIndex)
                                        onSelectDestination(destinations[finalSlot])
                                        if (config.hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    }
                                    isScrubbing = false
                                    lastHapticSlot = -1
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                    lastHapticSlot = -1
                                    categoryScrubOpen = false
                                    categoryFingerX = -1f
                                },
                                onDrag = { change: PointerInputChange, _: Offset ->
                                    change.consume()
                                    if (categoryScrubOpen) {
                                        categoryFingerX = change.position.x.coerceIn(0f, categoryStripWidthPx.toFloat())
                                        val catSlotW = categoryStripWidthPx.toFloat() / categorySpecs.size.coerceAtLeast(1)
                                        val idx = (categoryFingerX / catSlotW).toInt().coerceIn(0, categorySpecs.lastIndex)
                                        if (idx != hoveredCategoryIndex) {
                                            hoveredCategoryIndex = idx
                                            if (config.hapticsEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                        return@detectDragGestures
                                    }
                                    scrubFingerX = change.position.x.coerceIn(0f, trackWidthPx.toFloat())
                                    val slot = (scrubFingerX / slotWidthPx).toInt().coerceIn(0, destinations.lastIndex)
                                    if (slot != lastHapticSlot) {
                                        lastHapticSlot = slot
                                        if (config.hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    val thumbWidthDp = with(density) { slotWidthPx.toDp() }
                    val thumbScale by animateFloatAsState(
                        targetValue = if (isScrubbing) 1.08f else 1.0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "thumb_magnify_scale"
                    )
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(smoothIndicatorX.roundToInt(), 0) }
                            .width(thumbWidthDp)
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val items = listOf(
                            Triple(MailDestination.INBOX, "Inbox", Icons.Outlined.Inbox),
                            Triple(MailDestination.DRAFTS_SENT, "Sent", Icons.Outlined.Drafts),
                            Triple(MailDestination.SPAM, "Spam", Icons.Outlined.Report),
                            Triple(MailDestination.BIN, "Bin", Icons.Outlined.Delete)
                        )

                        items.forEachIndexed { index, (dest, label, icon) ->
                            val active = hoveredSlotIndex == index
                            val isBin = dest == MailDestination.BIN
                            val isInbox = dest == MailDestination.INBOX

                            val centerPx = slotWidthPx * (index + 0.5f)
                            val distFromFinger = if (isScrubbing) abs(scrubFingerX - centerPx) else Float.MAX_VALUE
                            val proximity = if (isScrubbing && slotWidthPx > 0f) {
                                (1f - (distFromFinger / (slotWidthPx * 0.9f))).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val itemScale by animateFloatAsState(
                                targetValue = 1f + (0.32f * proximity),
                                animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.7f),
                                label = "nav_icon_magnify_$index"
                            )

                            val inboxGestures = if (isInbox) {
                                Modifier
                                    .pointerInput(categorySpecs.size) {
                                        detectTapGestures(
                                            onTap = {
                                                categoryScrubOpen = false
                                                categoryFingerX = -1f
                                                onSelectDestination(MailDestination.INBOX)
                                            },
                                            onLongPress = {
                                                hoveredCategoryIndex = categorySpecs
                                                    .indexOfFirst { it.category == selectedCategory }
                                                    .coerceAtLeast(0)
                                                categoryFingerX = categoryStripWidthPx * ((hoveredCategoryIndex + 0.5f) / categorySpecs.size)
                                                categoryScrubOpen = true
                                                if (config.hapticsEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            }
                                        )
                                    }
                            } else {
                                Modifier.clickable {
                                    categoryScrubOpen = false
                                    onSelectDestination(dest)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .then(
                                        if (isBin) {
                                            Modifier.onGloballyPositioned { coords ->
                                                onBinPositioned(coords.boundsInRoot().center)
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .then(inboxGestures)
                                    .graphicsLayer {
                                        scaleX = itemScale
                                        scaleY = itemScale
                                    }
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (active || proximity > 0.45f) Color.White else TextSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer {
                                                if (isBin) {
                                                    val b = binBounce.value
                                                    scaleX = 1f + b * 0.35f
                                                    scaleY = 1f + b * 0.35f
                                                    rotationZ = b * -18f
                                                }
                                            }
                                    )
                                    if (active || proximity > 0.45f) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = if (isInbox && selectedCategory != MailCategory.ALL) {
                                                selectedCategory.label.take(7)
                                            } else {
                                                label
                                            },
                                            color = accentColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(
                        elevation = (10 * glowAlpha).dp,
                        shape = CircleShape,
                        spotColor = accentColor.copy(alpha = 0.45f)
                    )
                    .background(accentColor, CircleShape)
                    .clickable { onComposeClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Compose",
                    tint = Color(0xFF04131D),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
