package com.leumas.glassmail.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.ui.components.opticalGlass
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

/** Landing page shown on first launch (and whenever no account is signed in). */
@Composable
fun WelcomeScreen(
    preset: AppBackgroundPreset,
    accentColor: Color,
    onGetStarted: () -> Unit,
    onSkip: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "welcome_pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val float by pulse.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )

    GlassBackdrop(preset = preset, accentColor = accentColor) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(72.dp))

            Box(
                modifier = Modifier
                    .size(132.dp)
                    .graphicsLayer { translationY = float.dp.toPx() }
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(accentColor.copy(alpha = 0.45f * glow), Color.Transparent),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width
                            ),
                            radius = size.width
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .opticalGlass(
                            shape = RoundedCornerShape(32.dp),
                            baseColor = Color(0xFF12263A),
                            glassOpacity = 0.9f,
                            refractionEnabled = true,
                            glowIntensity = 0.6f,
                            isHighlighted = true,
                            accentColor = accentColor,
                            borderWidth = 1.4.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.MailOutline,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(52.dp)
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
            Text("GlassMail", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(6.dp))
            Text(
                "Your inbox, refracted.",
                color = TextSecondary,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(40.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureRow(Icons.Outlined.Layers, "Day stacks", "Every sender's emails for a day, dealt as one deck. Flick up to flip through.", accentColor)
                FeatureRow(Icons.Outlined.Swipe, "Swipe to tidy", "Star, read, archive — or crumple straight into the Bin.", accentColor)
                FeatureRow(Icons.Outlined.TouchApp, "Scrub the bar", "Slide across the bottom bar like a magnifier. Hold Inbox for categories.", accentColor)
            }

            Spacer(Modifier.height(36.dp))

            Button(
                onClick = onGetStarted,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF04131D)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Get started", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            TextButton(onClick = onSkip) {
                Text("Look around first", color = TextSecondary)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.size(6.dp))
                Text(
                    "Passwords are encrypted and never leave this device.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String, accentColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opticalGlass(
                shape = RoundedCornerShape(20.dp),
                baseColor = Color(0xFF0F1D2A),
                glassOpacity = 0.82f,
                refractionEnabled = true,
                glowIntensity = 0.12f,
                accentColor = accentColor
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(accentColor.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.size(14.dp))
        Column {
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}
