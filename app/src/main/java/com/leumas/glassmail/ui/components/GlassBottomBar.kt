package com.leumas.glassmail.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.GlassCustomization
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun GlassBottomBar(
    currentDestination: MailDestination,
    selectedCategory: MailCategory,
    customization: GlassCustomization,
    accentColor: Color,
    binLidBounceTrigger: Int,
    onSelectDestination: (MailDestination) -> Unit,
    onSelectCategory: (MailCategory) -> Unit,
    onBinPositioned: (Offset) -> Unit,
    onComposeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val destinations = MailDestination.entries
    val categories = MailCategory.entries

    var rowWidthPx by remember { mutableIntStateOf(1) }
    var scrubbingIndex by remember { mutableStateOf<Int?>(null) }

    var inboxPullUpActive by remember { mutableStateOf(false) }
    var inboxPullUpOffsetY by remember { mutableStateOf(0f) }
    var hoveredCategoryIndex by remember { mutableStateOf<Int?>(null) }

    val binLidBounce = remember { Animatable(0f) }

    LaunchedEffect(binLidBounceTrigger) {
        if (binLidBounceTrigger > 0) {
            binLidBounce.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
            binLidBounce.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
        }
    }

    val pillRadius = (customization.cornerRadiusDp + 12).dp
    val highlightedIndex = scrubbingIndex ?: destinations.indexOf(currentDestination).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // Vertical subcategory pill anchored above Inbox when holding Inbox and pulling up
        AnimatedVisibility(
            visible = inboxPullUpActive,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(196.dp)
                    .opticalGlass(
                        shape = RoundedCornerShape(24.dp),
                        baseColor = Color(0xFF0D1823),
                        glassOpacity = 0.94f,
                        refractionEnabled = customization.refractionEnabled,
                        glowIntensity = customization.glowIntensity,
                        isHighlighted = true,
                        accentColor = accentColor,
                        borderWidth = 1.2.dp
                    )
                    .padding(vertical = 8.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "INBOX CATEGORIES",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
                categories.forEachIndexed { idx, cat ->
                    val isHovered = hoveredCategoryIndex == idx
                    val isCurrent = selectedCategory == cat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isHovered || isCurrent) {
                                    Modifier.opticalGlass(
                                        shape = RoundedCornerShape(16.dp),
                                        baseColor = if (isHovered) Color(0xFF1A3348) else Color(0xFF132433),
                                        glassOpacity = 0.92f,
                                        refractionEnabled = customization.refractionEnabled,
                                        glowIntensity = customization.glowIntensity,
                                        isHighlighted = isHovered,
                                        accentColor = accentColor
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                onSelectDestination(MailDestination.INBOX)
                                onSelectCategory(cat)
                                inboxPullUpActive = false
                                hoveredCategoryIndex = null
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = cat.label,
                            color = when {
                                isHovered -> Color.White
                                isCurrent -> accentColor
                                else -> TextPrimary
                            },
                            fontSize = 13.sp,
                            fontWeight = if (isHovered || isCurrent) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (isCurrent) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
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
                        baseColor = Color(0xFF0B141D),
                        glassOpacity = customization.glassOpacity,
                        refractionEnabled = customization.refractionEnabled,
                        glowIntensity = customization.glowIntensity,
                        accentColor = accentColor
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            rowWidthPx = coords.size.width.coerceAtLeast(1)
                        }
                        .pointerInput(destinations.size) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    if (inboxPullUpActive) return@detectDragGestures
                                    val slotWidth = rowWidthPx.toFloat() / destinations.size
                                    val idx = (offset.x / slotWidth).toInt().coerceIn(0, destinations.lastIndex)
                                    scrubbingIndex = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDragEnd = {
                                    val targetIdx = scrubbingIndex
                                    scrubbingIndex = null
                                    if (targetIdx != null) {
                                        onSelectDestination(destinations[targetIdx])
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDragCancel = {
                                    scrubbingIndex = null
                                },
                                onHorizontalDrag = { change, _ ->
                                    if (inboxPullUpActive) return@onHorizontalDrag
                                    change.consume()
                                    val slotWidth = rowWidthPx.toFloat() / destinations.size
                                    val idx = (change.position.x / slotWidth).toInt().coerceIn(0, destinations.lastIndex)
                                    if (scrubbingIndex != idx) {
                                        scrubbingIndex = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val items = listOf(
                        Triple(MailDestination.INBOX, "Inbox", Icons.Outlined.Inbox),
                        Triple(MailDestination.DRAFTS_SENT, "Sent", Icons.Outlined.Drafts),
                        Triple(MailDestination.SPAM, "Spam", Icons.Outlined.Report),
                        Triple(MailDestination.BIN, "Bin", Icons.Outlined.Delete)
                    )

                    items.forEachIndexed { index, (dest, shortLabel, icon) ->
                        val isHighlighted = highlightedIndex == index
                        val isBin = dest == MailDestination.BIN
                        val isInbox = dest == MailDestination.INBOX

                        val glowShadow = if (isHighlighted && customization.glowIntensity > 0.05f) {
                            Modifier.shadow(
                                elevation = (14 * customization.glowIntensity).dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = accentColor.copy(alpha = 0.55f),
                                spotColor = accentColor.copy(alpha = 0.65f)
                            )
                        } else {
                            Modifier
                        }

                        val inboxGestureModifier = if (isInbox) {
                            Modifier
                                .pointerInput(categories.size) {
                                    detectTapGestures(
                                        onTap = {
                                            inboxPullUpActive = false
                                            hoveredCategoryIndex = null
                                            onSelectDestination(MailDestination.INBOX)
                                        },
                                        onLongPress = {
                                            inboxPullUpActive = true
                                            inboxPullUpOffsetY = 0f
                                            hoveredCategoryIndex = categories.indexOf(selectedCategory).coerceAtLeast(0)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    )
                                }
                                .pointerInput(categories.size) {
                                    detectDragGestures(
                                        onDragStart = {
                                            inboxPullUpActive = true
                                            inboxPullUpOffsetY = 0f
                                            hoveredCategoryIndex = categories.indexOf(selectedCategory).coerceAtLeast(0)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragEnd = {
                                            val chosenIdx = hoveredCategoryIndex
                                            if (inboxPullUpActive && chosenIdx != null) {
                                                onSelectDestination(MailDestination.INBOX)
                                                onSelectCategory(categories[chosenIdx])
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            inboxPullUpActive = false
                                            inboxPullUpOffsetY = 0f
                                            hoveredCategoryIndex = null
                                        },
                                        onDragCancel = {
                                            inboxPullUpActive = false
                                            inboxPullUpOffsetY = 0f
                                            hoveredCategoryIndex = null
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            inboxPullUpActive = true
                                            inboxPullUpOffsetY = (inboxPullUpOffsetY + dragAmount).coerceAtMost(0f)
                                            val stepPx = 110f
                                            val stepsUp = ((-inboxPullUpOffsetY) / stepPx).toInt()
                                            val nextIdx = (categories.lastIndex - stepsUp).coerceIn(0, categories.lastIndex)
                                            if (hoveredCategoryIndex != nextIdx) {
                                                hoveredCategoryIndex = nextIdx
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    )
                                }
                        } else {
                            Modifier.clickable { onSelectDestination(dest) }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(glowShadow)
                                .then(
                                    if (isBin) {
                                        Modifier.onGloballyPositioned { coords ->
                                            onBinPositioned(coords.boundsInRoot().center)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(
                                    if (isHighlighted) {
                                        Modifier.opticalGlass(
                                            shape = RoundedCornerShape(24.dp),
                                            baseColor = Color(0xFF132433),
                                            glassOpacity = 0.90f,
                                            refractionEnabled = customization.refractionEnabled,
                                            glowIntensity = customization.glowIntensity,
                                            isHighlighted = true,
                                            accentColor = accentColor,
                                            borderWidth = 1.2.dp
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .then(inboxGestureModifier)
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = shortLabel,
                                    tint = if (isHighlighted) Color.White else TextSecondary,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            if (isBin) {
                                                val b = binLidBounce.value
                                                scaleX = 1f + b * 0.35f
                                                scaleY = 1f + b * 0.35f
                                                rotationZ = b * -18f
              Modifier
                                    }
                                )
                                .clickable { onSelectDestination(dest) }
                                .padding(
                                    horizontal = if (isSelected) 16.dp else 13.dp,
                                    vertical = 8.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = shortLabel,
                                    tint = if (isSelected) Color.White else TextSecondary,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            if (isBin) {
                                                val b = binLidBounce.value
                                                scaleX = 1f + b * 0.35f
                                                scaleY = 1f + b * 0.35f
                                                rotationZ = b * -18f
                                            }
                                        }
                                )
                                if (isSelected) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = shortLabel,
                                        color = accentColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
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
                    elevation = (10 * customization.glowIntensity).dp,
                    shape = CircleShape,
                    spotColor = accentColor.copy(alpha = 0.5f)
                )
                .background(accentColor, CircleShape)
                .clickable { onComposeClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Compose email",
                tint = Color(0xFF04131D),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
