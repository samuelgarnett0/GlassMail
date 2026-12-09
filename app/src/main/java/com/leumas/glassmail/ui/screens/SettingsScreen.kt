package com.leumas.glassmail.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.model.BottomBarLabelMode
import com.leumas.glassmail.model.BottomBarStyle
import com.leumas.glassmail.model.ConnectedAccount
import com.leumas.glassmail.model.FetchFrequencyOption
import com.leumas.glassmail.model.GlassStyleMode
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.model.ImageAutoDownloadThreshold
import com.leumas.glassmail.model.SyncStorageConfig
import com.leumas.glassmail.ui.components.AccountAvatar
import com.leumas.glassmail.ui.components.opticalGlass
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

enum class SettingsSection(val title: String) {
    HOME("Settings"),
    ACCOUNTS("Accounts"),
    BOTTOM_BAR("Bottom Bar"),
    CARDS("Cards"),
    GLASS("Glass & Backgrounds"),
    SYNC("Sync & Storage"),
    NOTIFICATIONS("Notifications"),
    HAPTICS_SOUND("Haptics & Sounds")
}

@Composable
fun SettingsScreen(
    initialSection: SettingsSection,
    config: GlassThemeConfig,
    syncConfig: SyncStorageConfig,
    usedStorageMb: Float,
    accounts: List<ConnectedAccount>,
    activeAccountId: String,
    accentColor: Color,
    onUpdateConfig: (GlassThemeConfig) -> Unit,
    onUpdateSyncConfig: (SyncStorageConfig) -> Unit,
    onClearCache: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onSignOut: (String) -> Unit,
    onSetAccountPhoto: (String, android.net.Uri?) -> Unit,
    onAddAccount: () -> Unit,
    onClose: () -> Unit
) {
    var section by remember { mutableStateOf(initialSection) }
    val goBack: () -> Unit = {
        if (section != SettingsSection.HOME && initialSection == SettingsSection.HOME) {
            section = SettingsSection.HOME
        } else {
            onClose()
        }
    }
    BackHandler(onBack = goBack)

    GlassScreen(
        title = section.title,
        preset = config.backgroundPreset,
        accentColor = accentColor,
        onBack = goBack
    ) {
        AnimatedContent(
            targetState = section,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal || initialState == SettingsSection.HOME
                (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut())
            },
            label = "settings_section",
            modifier = Modifier.weight(1f)
        ) { current ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (current) {
                    SettingsSection.HOME -> HomeSection(config, syncConfig, accounts, activeAccountId, accentColor) { section = it }
                    SettingsSection.ACCOUNTS -> AccountsSection(
                        accounts, activeAccountId, accentColor, onSwitchAccount, onSignOut, onSetAccountPhoto, onAddAccount
                    )
                    SettingsSection.BOTTOM_BAR -> BottomBarSection(config, accentColor, onUpdateConfig)
                    SettingsSection.CARDS -> CardsSection(config, accentColor, onUpdateConfig)
                    SettingsSection.GLASS -> GlassSection(config, accentColor, onUpdateConfig)
                    SettingsSection.SYNC -> SyncSection(syncConfig, usedStorageMb, accentColor, onUpdateSyncConfig, onClearCache)
                    SettingsSection.NOTIFICATIONS -> {
                        GlassPanel(accentColor) {
                            SwitchRow("Enable mail alerts", config.notificationsEnabled) {
                                onUpdateConfig(config.copy(notificationsEnabled = it))
                            }
                            SwitchRow("Priority senders only", config.priorityOnlyNotifications) {
                                onUpdateConfig(config.copy(priorityOnlyNotifications = it))
                            }
                        }
                    }
                    SettingsSection.HAPTICS_SOUND -> {
                        GlassPanel(accentColor) {
                            SwitchRow("Scrub & gesture haptics", config.hapticsEnabled) {
                                onUpdateConfig(config.copy(hapticsEnabled = it))
                            }
                            SwitchRow("Action sound effects", config.soundsEnabled) {
                                onUpdateConfig(config.copy(soundsEnabled = it))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun HomeSection(
    config: GlassThemeConfig,
    syncConfig: SyncStorageConfig,
    accounts: List<ConnectedAccount>,
    activeAccountId: String,
    accentColor: Color,
    open: (SettingsSection) -> Unit
) {
    val active = accounts.firstOrNull { it.id == activeAccountId }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opticalGlass(
                shape = RoundedCornerShape(22.dp),
                baseColor = Color(0xFF132538),
                glassOpacity = 0.9f,
                refractionEnabled = true,
                glowIntensity = 0.3f,
                isHighlighted = true,
                accentColor = accentColor
            )
            .clickable { open(SettingsSection.ACCOUNTS) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccountAvatar(account = active, accentColor = accentColor, size = 52.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                active?.email ?: "Not signed in",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (accounts.size > 1) "${accounts.size} accounts • Manage" else "Manage account & photo",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = TextSecondary)
    }

    SettingsRowTile(Icons.Outlined.ViewDay, "Bottom Bar", "${config.bottomBarStyle.label} • ${config.bottomBarLabelMode.label}", accentColor) { open(SettingsSection.BOTTOM_BAR) }
    SettingsRowTile(Icons.Outlined.Layers, "Cards", "Corner radius ${config.cardCornerRadiusDp}dp • Swipe thresholds", accentColor) { open(SettingsSection.CARDS) }
    SettingsRowTile(
        Icons.Outlined.AutoAwesome,
        "Glass & Backgrounds",
        "${config.styleMode.label} • ${config.backgroundPreset.label}",
        accentColor
    ) { open(SettingsSection.GLASS) }
    SettingsRowTile(
        Icons.Outlined.CloudSync,
        "Sync & Storage",
        "${syncConfig.fetchFrequency.label} • ${syncConfig.storageLimitMb} MB limit",
        accentColor
    ) { open(SettingsSection.SYNC) }
    SettingsRowTile(
        Icons.Outlined.Notifications,
        "Notifications",
        if (config.notificationsEnabled) "Alerts enabled" else "Muted",
        accentColor
    ) { open(SettingsSection.NOTIFICATIONS) }
    SettingsRowTile(
        Icons.Outlined.Vibration,
        "Haptics & Sounds",
        "Haptics ${if (config.hapticsEnabled) "on" else "off"} • Sound ${if (config.soundsEnabled) "on" else "off"}",
        accentColor
    ) { open(SettingsSection.HAPTICS_SOUND) }
}

@Composable
private fun AccountsSection(
    accounts: List<ConnectedAccount>,
    activeAccountId: String,
    accentColor: Color,
    onSwitchAccount: (String) -> Unit,
    onSignOut: (String) -> Unit,
    onSetAccountPhoto: (String, android.net.Uri?) -> Unit,
    onAddAccount: () -> Unit
) {
    var photoTarget by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = photoTarget
        if (target != null && uri != null) onSetAccountPhoto(target, uri)
        photoTarget = null
    }
    var confirmSignOut by remember { mutableStateOf<String?>(null) }

    if (accounts.isEmpty()) {
        Text("No accounts connected yet.", color = TextSecondary, fontSize = 14.sp)
    }

    accounts.forEach { acc ->
        val isActive = acc.id == activeAccountId
        GlassPanel(accentColor, highlighted = isActive) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(enabled = !isActive) { onSwitchAccount(acc.id) }
            ) {
                AccountAvatar(account = acc, accentColor = accentColor, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(acc.email, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${acc.displayName} • ${acc.imapHost}", color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (isActive) {
                    Icon(Icons.Rounded.Check, contentDescription = "Active", tint = accentColor)
                } else {
                    Text("Switch", color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                "Gmail doesn't share profile photos with apps using an app password, so GlassMail uses your Gravatar " +
                    "if you have one — or pick a photo yourself.",
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        photoTarget = acc.id
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (acc.avatarPath != null) "Change photo" else "Choose photo", fontSize = 12.sp)
                }
                if (acc.avatarPath != null) {
                    TextButton(onClick = { onSetAccountPhoto(acc.id, null) }) {
                        Text("Remove", color = TextSecondary, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { confirmSignOut = acc.id }) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = Color(0xFFFF8A9B), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sign out", color = Color(0xFFFF8A9B), fontSize = 12.sp)
                }
            }
            if (confirmSignOut == acc.id) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFF5C7A).copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Remove this account and its cached mail?", color = TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { confirmSignOut = null }) { Text("Cancel", color = TextSecondary, fontSize = 12.sp) }
                    TextButton(onClick = { confirmSignOut = null; onSignOut(acc.id) }) {
                        Text("Sign out", color = Color(0xFFFF8A9B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    SettingsRowTile(Icons.Rounded.Add, "Add another account", "Gmail, Outlook, iCloud or any IMAP server", accentColor, onAddAccount)
}

@Composable
private fun BottomBarSection(config: GlassThemeConfig, accentColor: Color, onUpdateConfig: (GlassThemeConfig) -> Unit) {
    Text("Style", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    BottomBarStyle.entries.forEach { style ->
        val selected = config.bottomBarStyle == style
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .opticalGlass(
                    shape = RoundedCornerShape(20.dp),
                    baseColor = if (selected) Color(0xFF15293C) else Color(0xFF111E2B),
                    glassOpacity = 0.9f,
                    refractionEnabled = true,
                    glowIntensity = if (selected) 0.4f else 0.12f,
                    isHighlighted = selected,
                    accentColor = accentColor
                )
                .clickable { onUpdateConfig(config.copy(bottomBarStyle = style)) }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(style.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(style.description, color = TextSecondary, fontSize = 12.sp)
            }
            RadioDot(selected, accentColor)
        }
    }
    Spacer(Modifier.height(4.dp))
    Text("Labels", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Text(
        "How the bar labels Inbox, Sent, Spam and Bin.",
        color = TextSecondary,
        fontSize = 13.sp
    )
    BottomBarLabelMode.entries.forEach { mode ->
        val selected = config.bottomBarLabelMode == mode
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .opticalGlass(
                    shape = RoundedCornerShape(20.dp),
                    baseColor = if (selected) Color(0xFF15293C) else Color(0xFF111E2B),
                    glassOpacity = 0.9f,
                    refractionEnabled = true,
                    glowIntensity = if (selected) 0.4f else 0.12f,
                    isHighlighted = selected,
                    accentColor = accentColor
                )
                .clickable { onUpdateConfig(config.copy(bottomBarLabelMode = mode)) }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(mode.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(mode.description, color = TextSecondary, fontSize = 12.sp)
                }
                RadioDot(selected, accentColor)
            }
            LabelModePreview(mode, accentColor)
        }
    }
    GlassPanel(accentColor) {
        Text("Gestures", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "• Slide across the bar to scrub — release to jump there.\n" +
                "• Hold Inbox, or pull up from it, to open categories. Keep your finger down and slide to pick one.",
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun RadioDot(selected: Boolean, accentColor: Color) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .border(2.dp, if (selected) accentColor else TextSecondary, CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .background(if (selected) accentColor else Color.Transparent)
    )
}

@Composable
private fun LabelModePreview(mode: BottomBarLabelMode, accentColor: Color) {
    val items = listOf(Icons.Outlined.Inbox to "Inbox", Icons.Outlined.Drafts to "Sent", Icons.Outlined.Report to "Spam", Icons.Outlined.Delete to "Bin")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A131C))
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { i, (icon, label) ->
            val on = i == 0
            val tint = if (on) Color.White else TextSecondary
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.height(36.dp),
                verticalArrangement = Arrangement.Center
            ) {
                val showIcon = mode != BottomBarLabelMode.TEXT_ONLY
                val showText = mode == BottomBarLabelMode.TEXT_ONLY || mode == BottomBarLabelMode.BOTH ||
                    (mode == BottomBarLabelMode.HYBRID && on)
                if (showIcon) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                if (showText) {
                    Text(
                        label,
                        color = if (on) accentColor else TextSecondary,
                        fontSize = if (mode == BottomBarLabelMode.TEXT_ONLY) 12.sp else 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CardsSection(config: GlassThemeConfig, accentColor: Color, onUpdateConfig: (GlassThemeConfig) -> Unit) {
    GlassPanel(accentColor) {
        Text("Card corner radius: ${config.cardCornerRadiusDp}dp", color = TextPrimary, fontSize = 14.sp)
        Slider(
            value = config.cardCornerRadiusDp.toFloat(),
            onValueChange = { onUpdateConfig(config.copy(cardCornerRadiusDp = it.toInt())) },
            valueRange = 8f..36f
        )
        Text("Slight swipe threshold: ${(config.slightSwipeThresholdFraction * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
        Slider(
            value = config.slightSwipeThresholdFraction,
            onValueChange = { onUpdateConfig(config.copy(slightSwipeThresholdFraction = it)) },
            valueRange = 0.12f..0.4f
        )
        Text("Full swipe threshold: ${(config.fullSwipeThresholdFraction * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
        Slider(
            value = config.fullSwipeThresholdFraction,
            onValueChange = { onUpdateConfig(config.copy(fullSwipeThresholdFraction = it)) },
            valueRange = 0.42f..0.8f
        )
    }
    GlassPanel(accentColor) {
        Text("Day stacks", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Flick up on a stack to see the next email from that sender, flick down to go back. " +
                "Flicks only flip cards while the list is standing still — once it's scrolling, keep flicking to scroll.",
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassSection(config: GlassThemeConfig, accentColor: Color, onUpdateConfig: (GlassThemeConfig) -> Unit) {
    GlassPanel(accentColor) {
        Text("Surface mode", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    label = { Text(mode.label, fontSize = 12.sp) }
                )
            }
        }
        Text("App background", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppBackgroundPreset.entries.forEach { preset ->
                FilterChip(
                    selected = config.backgroundPreset == preset,
                    onClick = { onUpdateConfig(config.copy(backgroundPreset = preset)) },
                    label = { Text(preset.label, fontSize = 12.sp) }
                )
            }
        }
        SwitchRow("Soft glow", config.softGlowEnabled) { onUpdateConfig(config.copy(softGlowEnabled = it)) }
        Text("Card glow amount: ${(config.cardGlowIntensity * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
        Slider(
            value = config.cardGlowIntensity,
            enabled = config.softGlowEnabled,
            onValueChange = { onUpdateConfig(config.copy(cardGlowIntensity = it)) },
            valueRange = 0f..0.75f
        )
        Text("Accent tint", color = TextPrimary, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(0xFF4FD1FFL, 0xFFE5B869L, 0xFF7CF5B8L, 0xFFB794F6L, 0xFFFF7B9CL).forEach { hex ->
                val selected = config.accentColorHex == hex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (selected) 3.dp else 0.dp, Color.White, CircleShape)
                        .clickable { onUpdateConfig(config.copy(accentColorHex = hex)) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SyncSection(
    config: SyncStorageConfig,
    usedStorageMb: Float,
    accentColor: Color,
    onUpdateConfig: (SyncStorageConfig) -> Unit,
    onClearCache: () -> Unit
) {
    GlassPanel(accentColor) {
        Text("Background fetch frequency", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("Checks only for brand-new emails after the first full sync.", color = TextSecondary, fontSize = 12.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FetchFrequencyOption.entries.forEach { option ->
                FilterChip(
                    selected = config.fetchFrequency == option,
                    onClick = { onUpdateConfig(config.copy(fetchFrequency = option)) },
                    label = { Text(option.label, fontSize = 12.sp) }
                )
            }
        }
    }
    GlassPanel(accentColor) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Local storage limit", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("${"%.1f".format(usedStorageMb)} / ${config.storageLimitMb} MB", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = config.storageLimitMb.toFloat(),
            onValueChange = { onUpdateConfig(config.copy(storageLimitMb = it.toInt())) },
            valueRange = 50f..2000f
        )
        OutlinedButton(
            onClick = onClearCache,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Clear local mail cache & re-sync", fontSize = 12.sp)
        }
    }
    GlassPanel(accentColor) {
        Text("Email image auto-download", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Emails newer than this show their images straight away. Older emails hide images until you tap to show them.",
            color = TextSecondary,
            fontSize = 12.sp
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ImageAutoDownloadThreshold.entries.forEach { threshold ->
                FilterChip(
                    selected = config.imageAgeThreshold == threshold,
                    onClick = { onUpdateConfig(config.copy(imageAgeThreshold = threshold)) },
                    label = { Text(threshold.label, fontSize = 12.sp) }
                )
            }
        }
        SwitchRow("Allow showing older images on tap", config.downloadOlderImagesOnTap) {
            onUpdateConfig(config.copy(downloadOlderImagesOnTap = it))
        }
    }
}

@Composable
private fun GlassPanel(accentColor: Color, highlighted: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opticalGlass(
                shape = RoundedCornerShape(20.dp),
                baseColor = Color(0xFF111E2B),
                glassOpacity = 0.9f,
                refractionEnabled = true,
                glowIntensity = if (highlighted) 0.35f else 0.14f,
                isHighlighted = highlighted,
                accentColor = accentColor
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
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
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accentColor)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(imageVector = Icons.Outlined.ChevronRight, contentDescription = null, tint = TextSecondary)
    }
}
