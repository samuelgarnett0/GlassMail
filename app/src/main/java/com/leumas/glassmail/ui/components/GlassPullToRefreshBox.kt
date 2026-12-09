package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Bouncy Liquid Glass pull-to-refresh wrapper:
 * Pulling down stretches a glass circle containing a rotating refresh arrow with spring bounce physics.
 */
@Composable
fun GlassPullToRefreshBox(
    isRefreshing: Boolean,
    accentColor: Color,
    hapticsEnabled: Boolean = true,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    /** Extra space above the spinner, e.g. for a header drawn over the list. */
    indicatorTopPadding: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val triggerThresholdPx = 190f
    val maxPullPx = 310f

    val pullOffset = remember { Animatable(0f) }
    var armedHapticFired by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            pullOffset.animateTo(
                targetValue = 135f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
            )
        } else {
            pullOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
            )
            armedHapticFired = 0f
        }
    }

    val nestedConnection = remember(isRefreshing, hapticsEnabled) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && pullOffset.value > 0f && !isRefreshing) {
                    val consumedY = available.y.coerceAtLeast(-pullOffset.value)
                    scope.launch {
                        pullOffset.snapTo((pullOffset.value + consumedY).coerceAtLeast(0f))
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && !isRefreshing) {
                    val resistance = 0.52f * (1f - (pullOffset.value / maxPullPx).coerceIn(0f, 0.85f))
                    val next = (pullOffset.value + available.y * resistance).coerceIn(0f, maxPullPx)
                    scope.launch {
                        pullOffset.snapTo(next)
                    }
                    if (next >= triggerThresholdPx && armedHapticFired == 0f) {
                        armedHapticFired = 1f
                        if (hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    } else if (next < triggerThresholdPx) {
                        armedHapticFired = 0f
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!isRefreshing && pullOffset.value > 0f) {
                    if (pullOffset.value >= triggerThresholdPx) {
                        if (hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onRefresh()
                        pullOffset.animateTo(
                            targetValue = 135f,
                            animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                        )
                    } else {
                        pullOffset.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                }
                return Velocity.Zero
            }
        }
    }

    val spinTransition = rememberInfiniteTransition(label = "glass_refresh_spin")
    val continuousAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )

    val progress = (pullOffset.value / triggerThresholdPx).coerceIn(0f, 1.35f)
    val indicatorVisible = pullOffset.value > 6f || isRefreshing

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedConnection)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = pullOffset.value * 0.45f
                },
            content = content
        )

        if (indicatorVisible) {
            val scale = (0.55f + 0.45f * progress.coerceAtMost(1.15f))
            val rotation = if (isRefreshing) continuousAngle else pullOffset.value * 1.6f

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp + indicatorTopPadding)
                    .offset { IntOffset(0, (pullOffset.value * 0.55f).roundToInt()) }
                    .size(46.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = progress.coerceIn(0f, 1f)
                    }
                    .opticalGlass(
                        shape = CircleShape,
                        baseColor = Color(0xFF0E1D2B),
                        glassOpacity = 0.92f,
                        refractionEnabled = true,
                        glowIntensity = 0.35f,
                        isHighlighted = true,
                        accentColor = accentColor,
                        borderWidth = 1.2.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refreshing mail",
                    tint = accentColor,
                    modifier = Modifier
                        .size(23.dp)
                        .graphicsLayer {
                            rotationZ = rotation
                        }
                )
            }
        }
    }
}
