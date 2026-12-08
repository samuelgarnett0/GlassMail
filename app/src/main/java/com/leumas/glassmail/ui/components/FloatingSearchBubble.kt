package com.leumas.glassmail.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.leumas.glassmail.model.GlassThemeConfig

@Composable
fun FloatingSearchBubble(
    visible: Boolean,
    config: GlassThemeConfig,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glowAlpha = if (config.softGlowEnabled) config.cardGlowIntensity.coerceIn(0f, 0.5f) else 0f

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .opticalGlass(
                    shape = CircleShape,
                    baseColor = Color(0xFF0E1B27),
                    glassOpacity = 0.92f,
                    refractionEnabled = config.refractionEnabled,
                    glowIntensity = glowAlpha,
                    isHighlighted = true,
                    accentColor = accentColor,
                    borderWidth = 1.1.dp
                )
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
