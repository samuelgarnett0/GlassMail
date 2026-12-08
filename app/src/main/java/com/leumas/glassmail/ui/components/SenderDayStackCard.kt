package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.leumas.glassmail.domain.SenderBrandResolver
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.GlassCustomization
import com.leumas.glassmail.model.SenderDayCardStack
import com.leumas.glassmail.model.SwipeSecondaryAction
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SenderDayStackCard(
    stack: SenderDayCardStack,
    customization: GlassCustomization,
    accentColor: Color,
    onOpenFullEmail: (EmailMessage) -> Unit,
    onLongPressSummary: (EmailMessage) -> Unit,
    onSecondaryAction: (EmailMessage) -> Unit,
    onDiscardToBin: (EmailMessage, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var currentIndex by remember(stack.senderKey, stack.emails.size) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, (stack.emails.size - 1).coerceAtLeast(0))
    val activeEmail = stack.emails[safeIndex]

    val remainingInStack = stack.emails.size - safeIndex
    val isAtBottomOfStack = remainingInStack == 1

    val brand = remember(activeEmail.senderName, activeEmail.senderEmail, accentColor) {
        SenderBrandResolver.resolve(activeEmail.senderName, activeEmail.senderEmail, accentColor)
    }

    val cardShape = RoundedCornerShape(customization.cornerRadiusDp.dp)
    val dragOffsetX = remember { Animatable(0f) }
    var cardCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var lastHapticStage by remember { mutableIntStateOf(0) }

    val dayLabel = when (stack.date) {
        LocalDate.now() -> "Today"
        LocalDate.now().minusDays(1) -> "Yesterday"
        else -> stack.date.format(DateTimeFormatter.ofPattern("dd MMM"))
    }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = if (remainingInStack > 1) 12.dp else 2.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val peekCount = (remainingInStack - 1).coerceIn(0, 2)
        for (depth in peekCount downTo 1) {
            val peekEmail = stack.emails[(safeIndex + depth).coerceAtMost(stack.emails.lastIndex)]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (depth * 7).dp)
                    .scale(1f - depth * 0.03f)
                    .alpha(1f - depth * 0.25f)
                    .opticalGlass(
                        shape = cardShape,
                        baseColor = Color(0xFF0B141D),
                        glassOpacity = customization.glassOpacity,
                        refractionEnabled = customization.refractionEnabled,
                        glowIntensity = 0.2f,
                        accentColor = brand.accentColor
                    )
                    .padding(14.dp)
            ) {
                Text(
                    text = peekEmail.subject,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isAtBottomOfStack && abs(dragOffsetX.value) > 18f) {
            val isHardBinPull = abs(dragOffsetX.value) >= 240f
            val bgTint = if (isHardBinPull) {
                Color(0xFF5C1E26).copy(alpha = 0.65f)
            } else {
                Color(0xFF19374A).copy(alpha = 0.65f)
            }
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgTint, cardShape)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (dragOffsetX.value > 0) Arrangement.Start else Arrangement.End
            ) {
                val actionIcon = if (isHardBinPull) {
                    Icons.Rounded.DeleteOutline
                } else {
                    when (customization.swipeSecondaryAction) {
                        SwipeSecondaryAction.ARCHIVE -> Icons.Rounded.Archive
                        SwipeSecondaryAction.TOGGLE_READ -> Icons.Rounded.DoneAll
                        SwipeSecondaryAction.STAR -> Icons.Rounded.Star
                    }
                }
                val actionLabel = if (isHardBinPull) "Bin" else customization.swipeSecondaryAction.label
                Icon(
                    imageVector = actionIcon,
                    contentDescription = actionLabel,
                    tint = if (isHardBinPull) Color(0xFFFF8A98) else accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = actionLabel,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    cardCenterInRoot = coords.boundsInRoot().center
                }
                .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
                .graphicsLayer {
                    rotationZ = (dragOffsetX.value / 45f).coerceIn(-6f, 6f)
                }
                .pointerInput(safeIndex, remainingInStack) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val dx = dragOffsetX.value
                            scope.launch {
                                if (remainingInStack > 1) {
                                    if (abs(dx) > 65f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentIndex = (safeIndex + 1).coerceAtMost(stack.emails.lastIndex)
                                    }
                                    dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                } else {
                                    when {
                                        abs(dx) >= 240f -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragOffsetX.snapTo(0f)
                                            onDiscardToBin(activeEmail, cardCenterInRoot)
                                        }
                                        abs(dx) >= 105f -> {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dragOffsetX.animateTo(0f)
                                            onSecondaryAction(activeEmail)
                                        }
                                        else -> {
                                            dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                        }
                                    }
                                }
                                lastHapticStage = 0
                            }
                        },
                        onDragCancel = {
                            scope.launch { dragOffsetX.animateTo(0f) }
                            lastHapticStage = 0
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                val rawNext = dragOffsetX.value + dragAmount
                                val next = if (remainingInStack > 1) {
                                    rawNext.coerceIn(-145f, 145f)
                                } else {
                                    rawNext
                                }
                                dragOffsetX.snapTo(next)
                                val stage = when {
                                    remainingInStack == 1 && abs(next) >= 240f -> 2
                                    remainingInStack == 1 && abs(next) >= 105f -> 1
                                    remainingInStack > 1 && abs(next) >= 65f -> 1
                                    else -> 0
                                }
                                if (stage != lastHapticStage && stage > 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                lastHapticStage = stage
                            }
                        }
                    )
                }
                .opticalGlass(
                    shape = cardShape,
                    baseColor = Color(0xFF0E1924),
                    glassOpacity = customization.glassOpacity,
                    refractionEnabled = customization.refractionEnabled,
                    glowIntensity = customization.glowIntensity,
                    isHighlighted = activeEmail.isUnread,
                    accentColor = brand.accentColor
                )
                .combinedClickable(
                    onClick = { onOpenFullEmail(activeEmail) },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressSummary(activeEmail)
                    }
                )
                .padding(15.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(brand.badgeBgColor, CircleShape)
                            .opticalGlass(
                                shape = CircleShape,
                                baseColor = brand.badgeBgColor,
                                refractionEnabled = customization.refractionEnabled,
                                glowIntensity = 0.35f,
                                isHighlighted = activeEmail.isUnread,
                                accentColor = brand.accentColor
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = brand.monogram,
                            color = brand.accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeEmail.senderName,
                                color = brand.accentColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (stack.emails.size > 1) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Layers,
                                        contentDescription = "Same-sender stack",
                                        tint = brand.accentColor.copy(alpha = 0.85f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${safeIndex + 1}/${stack.emails.size}",
                                        color = brand.accentColor.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (activeEmail.isStarred) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Starred",
                                    tint = Color(0xFFE5C065),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = "$dayLabel · ${activeEmail.timestamp.format(timeFormatter)}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    if (activeEmail.isUnread) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(brand.accentColor, CircleShape)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = activeEmail.subject,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = if (activeEmail.isUnread) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = activeEmail.preview,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
