package com.leumas.glassmail.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.ui.theme.OnAccent
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

/**
 * A round button: glass with an accent icon, or (when [filled]) solid accent like a compose button.
 */
@Composable
fun GlassRoundButton(
    icon: ImageVector,
    contentDescription: String,
    config: GlassThemeConfig,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = 56.dp
) {
    val glowAlpha = if (config.softGlowEnabled) config.cardGlowIntensity.coerceIn(0f, 0.5f) else 0f
    val base = if (filled) {
        modifier
            .size(size)
            .shadow((6 + 10 * glowAlpha).dp, CircleShape, spotColor = accentColor.copy(alpha = 0.45f))
            .background(accentColor, CircleShape)
    } else {
        modifier
            .size(size)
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
    }
    Box(modifier = base.clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (filled) OnAccent else accentColor,
            modifier = Modifier.size(size * 0.42f)
        )
    }
}

/** A round button that floats above the bottom bar and hides while you scroll down. */
@Composable
fun FloatingActionBubble(
    visible: Boolean,
    icon: ImageVector,
    contentDescription: String,
    config: GlassThemeConfig,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        GlassRoundButton(
            icon = icon,
            contentDescription = contentDescription,
            config = config,
            accentColor = accentColor,
            onClick = onClick,
            filled = filled,
            size = if (filled) 54.dp else 48.dp
        )
    }
}

@Composable
fun FloatingSearchBubble(
    visible: Boolean,
    config: GlassThemeConfig,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) = FloatingActionBubble(visible, Icons.Rounded.Search, "Search", config, accentColor, onClick, modifier)

/** Glass search field used at the top or bottom of the inbox. */
@Composable
fun GlassSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    config: GlassThemeConfig,
    accentColor: Color,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    onClose: (() -> Unit)? = null
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(autoFocus) { if (autoFocus) runCatching { focus.requestFocus() } }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .opticalGlass(
                shape = CircleShape,
                baseColor = Color(0xFF0E1B27),
                glassOpacity = 0.92f,
                refractionEnabled = config.refractionEnabled,
                glowIntensity = if (config.softGlowEnabled) config.cardGlowIntensity else 0f,
                isHighlighted = query.isNotEmpty(),
                accentColor = accentColor
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text("Search mail", color = TextSecondary, fontSize = 15.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
                cursorBrush = SolidColor(accentColor),
                modifier = Modifier.fillMaxWidth().focusRequester(focus)
            )
        }
        if (query.isNotEmpty() || onClose != null) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Clear search",
                tint = TextSecondary,
                modifier = Modifier
                    .size(32.dp)
                    .clickable {
                        onQueryChange("")
                        onClose?.invoke()
                    }
                    .padding(6.dp)
            )
        }
    }
}
