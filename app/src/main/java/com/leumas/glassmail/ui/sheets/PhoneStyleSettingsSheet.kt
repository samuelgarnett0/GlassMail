package com.leumas.glassmail.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.model.GlassStyleMode
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.ui.components.opticalGlass
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

private enum class SettingsSection(val title: String) {
    HOME("Settings"),
    CARDS("Cards"),
    GLASS("Glass & Backgrounds"),
    NOTIFICATIONS("Notifications"),
    HAPTICS_SOUND("Haptics & Sounds")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneStyleSettingsSheet(
    config: GlassThemeConfig,
    accentColor: Color,
    onUpdateConfig: (GlassThemeConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var section by remember { mutableStateOf(SettingsSection.HOME) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0C1620)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (section != SettingsSection.HOME) {
                    IconButton(onClick = { section = SettingsSection.HOME }) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = section.title,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            when (section) {
                SettingsSection.HOME -> {
                    SettingsRowTile(
                        icon = Icons.Outlined.Layers,
                        title = "Cards",
                        subtitle = "Corner radius ${config.cardCornerRadiusDp}dp • Swipe thresholds",
                        accentColor = accentColor,
                        onClick = { section = SettingsSection.CARDS }
                    )
                    SettingsRowTile(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Glass & Backgrounds",
                        subtitle = "${config.styleMode.label} • ${config.backgroundPreset.label} • Glow ${(config.cardGlowIntensity * 100).toInt()}%",
                        accentColor = accentColor,
                        onClick = { section = SettingsSection.GLASS }
                    )
                    SettingsRowTile(
                        icon = Icons.Outlined.Notifications,
                        title = "Notifications",
                        subtitle = if (config.notificationsEnabled) "Alerts enabled" else "Muted",
                        accentColor = accentColor,
                        onClick = { section = SettingsSection.NOTIFICATIONS }
                    )
                    SettingsRowTile(
                        icon = Icons.Outlined.Vibration,
                        title = "Haptics & Sounds",
                        subtitle = "Haptics ${if (config.hapticsEnabled) "On" else "Off"} • Sound ${if (config.soundsEnabled) "On" else "Off"}",
                        accentColor = accentColor,
                        onClick = { section = SettingsSection.HAPTICS_SOUND }
                    )
                }

                SettingsSection.CARDS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .opticalGlass(
                                shape = RoundedCornerShape(20.dp),
                                baseColor = Color(0xFF111E2B),
                                glassOpacity = 0.9f,
                                refractionEnabled = config.refractionEnabled,
                                glowIntensity = 0.15f,
                                accentColor = accentColor
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Card Corner Radius: ${config.cardCornerRadiusDp}dp", color = TextPrimary, fontSize = 14.sp)
                        Slider(
                            value = config.cardCornerRadiusDp.toFloat(),
                            onValueChange = { onUpdateConfig(config.copy(cardCornerRadiusDp = it.toInt())) },
                            valueRange = 8f..36f
                        )

                        Text(
                            text = "Slight Swipe Threshold: ${(config.slightSwipeThresholdFraction * 100).toInt()}%",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Slider(
                            value = config.slightSwipeThresholdFraction,
                            onValueChange = { onUpdateConfig(config.copy(slightSwipeThresholdFraction = it)) },
                            valueRange = 0.12f..0.4f
                        )

                        Text(
                            text = "Full Swipe Threshold: ${(config.fullSwipeThresholdFraction * 100).toInt()}%",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Slider(
                            value = config.fullSwipeThresholdFraction,
                            onValueChange = { onUpdateConfig(config.copy(fullSwipeThresholdFraction = it)) },
                            valueRange = 0.42f..0.8f
                        )
                    }
                }

                SettingsSection.GLASS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .opticalGlass(
                                shape = RoundedCornerShape(20.dp),
                                baseColor = Color(0xFF111E2B),
                                glassOpacity = 0.9f,
                                refractionEnabled = config.refractionEnabled,
                                glowIntensity = 0.15f,
                                accentColor = accentColor
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Surface Mode", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassStyleMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = config.styleMode == mode,
                                    onClick = {
                                        val nextOpacity = when (mode) {
                                            GlassStyleMode.LIQUID_GLASS -> 0.84f
                                            GlassStyleMode.FROSTED -> 0.93f
                                            GlassStyleMode.SOLID -> 0.99f
                                        }
                                        onUpdateConfig(
                                            config.copy(
                                                styleMode = mode,
                                                glassOpacity = nextOpacity,
                                                refractionEnabled = mode == GlassStyleMode.LIQUID_GLASS
                                            )
                                        )
                                    },
                                    label = { Text(mode.label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Text("App Background", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppBackgroundPreset.entries.take(2).forEach { preset ->
                                FilterChip(
                                    selected = config.backgroundPreset == preset,
                                    onClick = { onUpdateConfig(config.copy(backgroundPreset = preset)) },
                                    label = { Text(preset.label, fontSize = 11.sp) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppBackgroundPreset.entries.drop(2).forEach { preset ->
                                FilterChip(
                                    selected = config.backgroundPreset == preset,
                                    onClick = { onUpdateConfig(config.copy(backgroundPreset = preset)) },
                                    label = { Text(preset.label, fontSize = 11.sp) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Soft Glow", color = TextPrimary, fontSize = 14.sp)
                            Switch(
                                checked = config.softGlowEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(softGlowEnabled = it)) }
                            )
                        }

                        Text(
                            text = "Card Glow Amount (subtle default): ${(config.cardGlowIntensity * 100).toInt()}%",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        Slider(
                            value = config.cardGlowIntensity,
                            enabled = config.softGlowEnabled,
                            onValueChange = { onUpdateConfig(config.copy(cardGlowIntensity = it)) },
                            valueRange = 0f..0.75f
                        )

                        Text("Accent Tint", color = TextPrimary, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(0xFF4FD1FFL, 0xFFE5B869L, 0xFF7CF5B8L, 0xFFB794F6L).forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .clickable { onUpdateConfig(config.copy(accentColorHex = hex)) }
                                )
                            }
                        }
                    }
                }

                SettingsSection.NOTIFICATIONS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Mail Alerts", color = TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = config.notificationsEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(notificationsEnabled = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Priority Senders Only", color = TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = config.priorityOnlyNotifications,
                            onCheckedChange = { onUpdateConfig(config.copy(priorityOnlyNotifications = it)) }
                        )
                    }
                }

                SettingsSection.HAPTICS_SOUND -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Scrub & Gesture Haptics", color = TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = config.hapticsEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(hapticsEnabled = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Action Sound Effects", color = TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = config.soundsEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(soundsEnabled = it)) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SettingsRowTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opticalGlass(
                shape = RoundedCornerShape(18.dp),
                baseColor = Color(0xFF111E2B),
                glassOpacity = 0.9f,
                refractionEnabled = true,
                glowIntensity = 0.14f,
                accentColor = accentColor
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accentColor)
            Column {
                Text(text = title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, color = TextSecondary, fontSize = 12.sp)
            }
        }
        Icon(imageVector = Icons.Outlined.ChevronRight, contentDescription = null, tint = TextSecondary)
    }
}
