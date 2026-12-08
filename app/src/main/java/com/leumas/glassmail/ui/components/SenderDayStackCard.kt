package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.GlassCustomization
import com.leumas.glassmail.model.KeyInfoChip
import com.leumas.glassmail.model.SenderDayCardStack
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SenderDayStackCard(
    stack: SenderDayCardStack,
    customization: GlassCustomization,
    accentColor: Color,
    onOpenFullEmail: (EmailMessage) -> Unit,
    onLongPressSummary: (EmailMessage) -> Unit,
    onToggleStar: (EmailMessage) -> Unit,
    onSecondaryAction: (EmailMessage) -> Unit,
    onDiscardToBin: (EmailMessage, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(stack.senderKey) { mutableStateOf(false) }
    val corner = customization.cornerRadiusDp.dp

    if (stack.count == 1) {
        SingleEmailGlassRow(
            email = stack.topEmail,
            customization = customization,
            accentColor = accentColor,
            isBottomCardInStack = true,
            stackCount = 1,
            expanded = false,
            onToggleExpand = {},
            onOpenFullEmail = { onOpenFullEmail(stack.topEmail) },
            onLongPressSummary = { onLongPressSummary(stack.topEmail) },
            onToggleStar = { onToggleStar(stack.topEmail) },
            onSecondaryAction = { onSecondaryAction(stack.topEmail) },
            onDiscardToBin = { center -> onDiscardToBin(stack.topEmail, center) },
            modifier = modifier
        )
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (expanded) 8.dp else 0.dp)
        ) {
            if (!expanded) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .offset(y = 10.dp)
                            .height(68.dp)
                            .opticalGlass(
                                shape = RoundedCornerShape(corner),
                                baseColor = Color(0xFF0A131C),
                                glassOpacity = (customization.glassOpacity - 0.14f).coerceAtLeast(0.45f),
                                refractionEnabled = customization.refractionEnabled,
                                glowIntensity = customization.glowIntensity * 0.4f,
                                accentColor = accentColor
                            )
                    )
                    SingleEmailGlassRow(
                        email = stack.topEmail,
                        customization = customization,
                        accentColor = accentColor,
                        isBottomCardInStack = false,
                        stackCount = stack.count,
                        expanded = false,
                        onToggleExpand = { expanded = true },
                        onOpenFullEmail = { onOpenFullEmail(stack.topEmail) },
                        onLongPressSummary = { onLongPressSummary(stack.topEmail) },
                        onToggleStar = { onToggleStar(stack.topEmail) },
                        onSecondaryAction = { onSecondaryAction(stack.topEmail) },
                        onDiscardToBin = {}
                    )
                }
                Spacer(Modifier.height(10.dp))
            } else {
                stack.emails.forEachIndexed { idx, email ->
                    val isLastInExpanded = idx == stack.emails.lastIndex
                    SingleEmailGlassRow(
                        email = email,
                        customization = customization,
                        accentColor = accentColor,
                        isBottomCardInStack = isLastInExpanded,
                        stackCount = if (idx == 0) stack.count else 1,
                        expanded = idx == 0,
                        onToggleExpand = { if (idx == 0) expanded = false },
                        onOpenFullEmail = { onOpenFullEmail(email) },
                        onLongPressSummary = { onLongPressSummary(email) },
                        onToggleStar = { onToggleStar(email) },
                        onSecondaryAction = { onSecondaryAction(email) },
                        onDiscardToBin = { center ->
                            if (isLastInExpanded) {
                                onDiscardToBin(email, center)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun SingleEmailGlassRow(
    email: EmailMessage,
    customization: GlassCustomization,
    accentColor: Color,
    isBottomCardInStack: Boolean,
    stackCount: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenFullEmail: () -> Unit,
    onLongPressSummary: () -> Unit,
    onToggleStar: () -> Unit,
    onSecondaryAction: () -> Unit,
    onDiscardToBin: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val offsetX = remember(email.id) { Animatable(0f) }
    var cardCenterInRoot by remember { mutableStateOf(Offset.Zero) }

    val corner = customization.cornerRadiusDp.dp
    val deleteThreshold = 230f
    val secondaryThreshold = -210f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                cardCenterInRoot = coords.boundsInRoot().center
            }
    ) {
        if (offsetX.value > 24f && isBottomCardInStack) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(corner))
                    .background(Color(0xFF47161E))
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete",
                    tint = Color(0xFFFF8A9B),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Move to Bin",
                    color = Color(0xFFFFB4BF),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else if (offsetX.value < -24f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(corner))
                    .background(Color(0xFF102A3C))
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = customization.swipeSecondaryAction.label,
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Column(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .fillMaxWidth()
                .opticalGlass(
                    shape = RoundedCornerShape(corner),
                    baseColor = if (email.isUnread) Color(0xFF112130) else Color(0xFF0C1620),
                    glassOpacity = customization.glassOpacity,
                    refractionEnabled = customization.refractionEnabled,
                    glowIntensity = if (email.isUnread) customization.glowIntensity else customization.glowIntensity * 0.35f,
                    isHighlighted = email.isUnread,
                    accentColor = accentColor
                )
                .pointerInput(email.id, isBottomCardInStack) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val current = offsetX.value
                                when {
                                    isBottomCardInStack && current > deleteThreshold -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDiscardToBin(cardCenterInRoot)
                                        offsetX.snapTo(0f)
                                    }
                                    current < secondaryThreshold -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSecondaryAction()
                                        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                    }
                                    else -> {
                                        offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                val next = (offsetX.value + dragAmount).let { raw ->
                                    if (!isBottomCardInStack && raw > 0f) raw * 0.18f else raw
                                }
                                offsetX.snapTo(next.coerceIn(-320f, 340f))
                            }
                        }
                    )
                }
                .combinedClickable(
                    onClick = { onOpenFullEmail() },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressSummary()
                    }
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (email.isUnread) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                    Text(
                        text = email.senderName,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = if (email.isUnread) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (stackCount > 1) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentColor.copy(alpha = 0.18f))
                                .clickable { onToggleExpand() }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "$stackCount",
                                color = accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = "Expand stack",
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (email.imageUrls.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Contains images",
                            tint = TextSecondary,
                            modifier = Modifier
                                .size(15.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    Text(
                        text = "${email.dateGroup} • ${email.formattedTime}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    IconButton(
                        onClick = onToggleStar,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (email.isStarred) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Star",
                            tint = if (email.isStarred) Color(0xFFFFD54F) else TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Text(
                text = email.subject,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = if (email.isUnread) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = email.preview,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (email.keyInsights.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    email.keyInsights.forEach { chip: KeyInfoChip ->
                        val chipColor = when (chip.type) {
                            "DELIVERY" -> Color(0xFF7CF5B8)
                            "CODE" -> Color(0xFFFFD54F)
                            else -> accentColor
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(chipColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (chip.type == "DELIVERY") Icons.Outlined.LocalShipping else Icons.Outlined.Tag,
                                contentDescription = null,
                                tint = chipColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${chip.label}: ${chip.value}",
                                color = chipColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
