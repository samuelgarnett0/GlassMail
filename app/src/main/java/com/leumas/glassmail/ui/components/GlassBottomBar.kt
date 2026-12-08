package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun GlassBottomBar(
    currentDestination: MailDestination,
    customization: GlassCustomization,
    accentColor: Color,
    binLidBounceTrigger: Int,
    onSelectDestination: (MailDestination) -> Unit,
    onPullUpCategories: () -> Unit,
    onBinPositioned: (Offset) -> Unit,
    onComposeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val destinations = MailDestination.entries
    val currentIdx = destinations.indexOf(currentDestination).coerceAtLeast(0)

    val pillDragX = remember { Animatable(0f) }
    val binLidBounce = remember { Animatable(0f) }

    LaunchedEffect(binLidBounceTrigger) {
        if (binLidBounceTrigger > 0) {
            binLidBounce.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
            binLidBounce.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
        }
    }

    val pillRadius = (customization.cornerRadiusDp + 12).dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                // Horizontal scrub/swipe across the pill switches tabs smoothly
                .pointerInput(currentIdx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val dx = pillDragX.value
                                if (dx < -48f && currentIdx < destinations.lastIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectDestination(destinations[currentIdx + 1])
                                } else if (dx > 48f && currentIdx > 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectDestination(destinations[currentIdx - 1])
                                }
                                pillDragX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        },
                        onDragCancel = {
                            scope.launch { pillDragX.animateTo(0f) }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                pillDragX.snapTo((pillDragX.value + dragAmount).coerceIn(-120f, 120f))
                            }
                        }
                    )
                }
                // Vertical drag upward opens Categories / Subcategories sheet
                .pointerInput(Unit) {
                    var totalDragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDragY = 0f },
                        onDragEnd = {
                            if (totalDragY < -38f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPullUpCategories()
                            }
                            totalDragY = 0f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            totalDragY += dragAmount
                        }
                    )
                }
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp, bottom = 4.dp)
                        .width(26.dp)
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.24f), CircleShape)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationX = (pillDragX.value * 0.12f)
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

                    items.forEach { (dest, shortLabel, icon) ->
                        val isSelected = currentDestination == dest
                        val isBin = dest == MailDestination.BIN

                        val glowShadow = if (isSelected && customization.glowIntensity > 0.05f) {
                            Modifier.shadow(
                                elevation = (14 * customization.glowIntensity).dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = accentColor.copy(alpha = 0.55f),
                                spotColor = accentColor.copy(alpha = 0.65f)
                            )
                        } else {
                            Modifier
                        }

                        Box(
                            modifier = Modifier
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
                                    if (isSelected) {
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
