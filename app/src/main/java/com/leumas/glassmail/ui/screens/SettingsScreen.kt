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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.NewReleases
import com.leumas.glassmail.domain.Changelog
import com.leumas.glassmail.domain.Release
import com.leumas.glassmail.model.CardDensity
import com.leumas.glassmail.model.GridColumns
import com.leumas.glassmail.model.WatermarkStyle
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
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.model.BottomBarLabelMode
import com.leumas.glassmail.model.BottomBarStyle
import com.leumas.glassmail.model.ConnectedAccount
import com.leumas.glassmail.model.FetchFrequencyOption
import com.leumas.glassmail.model.GlassStyleMode
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.model.ImageAutoDownloadThreshold
import com.leumas.glassmail.model.SyncStorageConfig
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.ui.graphics.Brush
import com.leumas.glassmail.model.AppearanceMode
import com.leumas.glassmail.model.HeaderAvatarPosition
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.NavIconSet
import com.leumas.glassmail.model.SearchPlacement
import com.leumas.glassmail.model.SwipeLayout
import com.leumas.glassmail.ui.components.navIconFor
import com.leumas.glassmail.ui.theme.GlassPalette
import com.leumas.glassmail.ui.components.AccountAvatar
import com.leumas.glassmail.ui.components.opticalGlass
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

/** What Settings → What's new shows about in-app updates. */
data class UpdateInfo(
    val installedVersion: String,
    val available: com.leumas.glassmail.data.remote.AppUpdate?,
    val status: com.leumas.glassmail.data.remote.UpdateStatus
)

enum class SettingsSection(val title: String) {
    HOME("Settings"),
    ACCOUNTS("Accounts"),
    APPEARANCE("Look & Colours"),
    LAYOUT("Inbox Layout"),
    BOTTOM_BAR("Bottom Bar"),
    CARDS("Cards & Gestures"),
    GLASS("Glass"),
    SYNC("Sync & Storage"),
    NOTIFICATIONS("Notifications"),
    HAPTICS_SOUND("Haptics & Sounds"),
    WHATS_NEW("What's new")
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
    onSetNickname: (String, String) -> Unit,
    updateInfo: UpdateInfo,
    onCheckUpdates: () -> Unit,
    onOpenUpdate: () -> Unit,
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
                        accounts, activeAccountId, accentColor, onSwitchAccount, onSignOut, onSetAccountPhoto, onSetNickname, onAddAccount
                    )
                    SettingsSection.APPEARANCE -> AppearanceSection(config, accentColor, onUpdateConfig)
                    SettingsSection.LAYOUT -> LayoutSection(config, accentColor, onUpdateConfig)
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
                    SettingsSection.WHATS_NEW -> WhatsNewSection(config, updateInfo, accentColor, onUpdateConfig, onCheckUpdates, onOpenUpdate)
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

    SettingsRowTile(
        Icons.Outlined.Palette,
        "Look & Colours",
        "${config.appearanceMode.label} • ${config.backgroundPreset.label}",
        accentColor
    ) { open(SettingsSection.APPEARANCE) }
    SettingsRowTile(
        Icons.Outlined.Dashboard,
        "Inbox Layout",
        "${config.searchPlacement.label} • Quick glance ${if (config.quickGlanceEnabled) "on" else "off"} • Sections",
        accentColor
    ) { open(SettingsSection.LAYOUT) }
    SettingsRowTile(Icons.Outlined.ViewDay, "Bottom Bar", "${config.bottomBarStyle.label} • ${config.bottomBarLabelMode.label} • ${config.navIconSet.label} icons", accentColor) { open(SettingsSection.BOTTOM_BAR) }
    SettingsRowTile(Icons.Outlined.Layers, "Cards & Gestures", "${config.cardDensity.label} • ${config.gridColumns.label} • Bin on ${if (config.binOnRight) "right" else "left"}", accentColor) { open(SettingsSection.CARDS) }
    SettingsRowTile(
        Icons.Outlined.AutoAwesome,
        "Glass",
        "${config.styleMode.label} • Glow ${(config.cardGlowIntensity * 100).toInt()}%",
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
    SettingsRowTile(
        Icons.Outlined.NewReleases,
        "What's new",
        "Version ${Changelog.latest.version} • ${Changelog.latest.title}",
        accentColor
    ) { open(SettingsSection.WHATS_NEW) }
}

@Composable
private fun WhatsNewSection(
    config: GlassThemeConfig,
    updateInfo: UpdateInfo,
    accentColor: Color,
    onUpdateConfig: (GlassThemeConfig) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdate: () -> Unit
) {
    GlassPanel(accentColor, highlighted = updateInfo.available != null) {
        Text("App updates", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("You have version ${updateInfo.installedVersion}", color = TextSecondary, fontSize = 12.sp)
        val status = updateInfo.status
        val available = updateInfo.available
        val line = when {
            status is com.leumas.glassmail.data.remote.UpdateStatus.Checking -> "Checking…"
            status is com.leumas.glassmail.data.remote.UpdateStatus.Downloading -> "Downloading… ${(status.progress * 100).toInt()}%"
            available != null -> "Version ${available.versionName} is available"
            status is com.leumas.glassmail.data.remote.UpdateStatus.UpToDate -> "You're up to date"
            status is com.leumas.glassmail.data.remote.UpdateStatus.Failed -> status.message
            else -> null
        }
        if (line != null) Text(line, color = if (available != null) accentColor else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (available != null) {
                OutlinedButton(
                    onClick = onOpenUpdate,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor)
                ) { Text("See what's new & update", fontSize = 12.sp) }
            } else {
                OutlinedButton(
                    onClick = onCheckUpdates,
                    enabled = status !is com.leumas.glassmail.data.remote.UpdateStatus.Checking,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) { Text("Check for updates", fontSize = 12.sp) }
            }
        }
        SwitchRow("Check for updates automatically", config.autoCheckUpdates) {
            onUpdateConfig(config.copy(autoCheckUpdates = it))
        }
    }
    Changelog.releases.forEachIndexed { i, release ->
        GlassPanel(accentColor, highlighted = i == 0) {
            ReleaseNotes(release, accentColor)
        }
    }
}

/** One release's notes; shared by Settings → What's new and the post-update popup. */
@Composable
fun ReleaseNotes(release: Release, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "v${release.version}",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(release.date, color = TextSecondary, fontSize = 12.sp)
        }
        Text(release.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        release.changes.forEach { change ->
            Row {
                Text("•", color = accentColor, fontSize = 13.sp, modifier = Modifier.padding(end = 8.dp))
                Text(change, color = TextPrimary.copy(alpha = 0.9f), fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun AccountsSection(
    accounts: List<ConnectedAccount>,
    activeAccountId: String,
    accentColor: Color,
    onSwitchAccount: (String) -> Unit,
    onSignOut: (String) -> Unit,
    onSetAccountPhoto: (String, android.net.Uri?) -> Unit,
    onSetNickname: (String, String) -> Unit,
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
                    Text(acc.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${acc.email} • ${acc.imapHost}", color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (isActive) {
                    Icon(Icons.Rounded.Check, contentDescription = "Active", tint = accentColor)
                } else {
                    Text("Switch", color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            var nickname by remember(acc.id, acc.nickname) { mutableStateOf(acc.nickname.orEmpty()) }
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.take(24) },
                label = { Text("Account name", fontSize = 12.sp) },
                placeholder = { Text("e.g. Gmail, Main, Work", color = TextSecondary, fontSize = 13.sp) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 14.sp),
                trailingIcon = {
                    if (nickname.trim() != acc.nickname.orEmpty()) {
                        TextButton(onClick = { onSetNickname(acc.id, nickname) }) {
                            Text("Save", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSetNickname(acc.id, nickname) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                    focusedLabelColor = accentColor,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = accentColor
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Shown in a pill under your picture. Swipe the picture left or right to switch accounts.",
                color = TextSecondary,
                fontSize = 11.sp
            )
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
    Text("Icons", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    NavIconSet.entries.forEach { set ->
        val selected = config.navIconSet == set
        OptionCard(selected, accentColor, onClick = { onUpdateConfig(config.copy(navIconSet = set)) }) {
            Text(set.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(90.dp))
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                MailDestination.entries.forEach { d ->
                    Icon(navIconFor(d, set), contentDescription = null, tint = if (selected) accentColor else TextSecondary, modifier = Modifier.size(22.dp))
                }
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
            LabelModePreview(mode, config.navIconSet, accentColor)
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

private val AccentChoices = listOf(
    0xFF4FD1FFL, 0xFF5B8CFFL, 0xFFB794F6L, 0xFFFF7B9CL, 0xFFFF8A4CL,
    0xFFE5B869L, 0xFF7CF5B8L, 0xFF2FBF71L, 0xFF9AA5B1L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSection(config: GlassThemeConfig, accentColor: Color, onUpdateConfig: (GlassThemeConfig) -> Unit) {
    Text("Day & night", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    AppearanceMode.entries.forEach { mode ->
        val selected = config.appearanceMode == mode
        OptionCard(selected, accentColor, onClick = { onUpdateConfig(config.copy(appearanceMode = mode)) }) {
            Icon(
                when (mode) {
                    AppearanceMode.AUTO_SUN -> Icons.Outlined.WbTwilight
                    AppearanceMode.DAY -> Icons.Outlined.LightMode
                    AppearanceMode.NIGHT -> Icons.Outlined.DarkMode
                    AppearanceMode.SYSTEM -> Icons.Outlined.PhoneAndroid
                },
                contentDescription = null,
                tint = if (selected) accentColor else TextSecondary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(mode.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(mode.description, color = TextSecondary, fontSize = 12.sp)
            }
            RadioDot(selected, accentColor)
        }
    }

    Spacer(Modifier.height(4.dp))
    Text("Colour theme", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Text("Each theme has a day and a night look. Your accent colour sits on top.", color = TextSecondary, fontSize = 12.sp)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = 4,
        modifier = Modifier.fillMaxWidth()
    ) {
        AppBackgroundPreset.entries.forEach { preset ->
            val selected = config.backgroundPreset == preset
            val day = remember(preset) { GlassPalette.resolve(config.copy(backgroundPreset = preset), 1f).backdropColors }
            val night = remember(preset) { GlassPalette.resolve(config.copy(backgroundPreset = preset), 0f).backdropColors }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onUpdateConfig(config.copy(backgroundPreset = preset)) }
                    .padding(vertical = 4.dp)
            ) {
                // Split swatch: day on the left, night on the right.
                Row(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .border(if (selected) 3.dp else 1.dp, if (selected) accentColor else TextSecondary.copy(alpha = 0.4f), CircleShape)
                ) {
                    Box(Modifier.weight(1f).fillMaxSize().background(Brush.verticalGradient(day)))
                    Box(Modifier.weight(1f).fillMaxSize().background(Brush.verticalGradient(night)))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    preset.label,
                    color = if (selected) accentColor else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }

    Spacer(Modifier.height(4.dp))
    Text("Accent", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AccentChoices.forEach { hex ->
            val selected = config.accentColorHex == hex
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(if (selected) 3.dp else 0.dp, TextPrimary, CircleShape)
                    .clickable { onUpdateConfig(config.copy(accentColorHex = hex)) }
            )
        }
    }
}

@Composable
private fun LayoutSection(config: GlassThemeConfig, accentColor: Color, onUpdateConfig: (GlassThemeConfig) -> Unit) {
    Text("Search & compose", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    SearchPlacement.entries.forEach { p ->
        val selected = config.searchPlacement == p
        OptionCard(selected, accentColor, onClick = { onUpdateConfig(config.copy(searchPlacement = p)) }) {
            Column(modifier = Modifier.weight(1f)) {
                Text(p.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(p.description, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
            RadioDot(selected, accentColor)
        }
    }
    Spacer(Modifier.height(4.dp))
    Text("Your picture", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Text("Sits at the top of the inbox; slides away as you scroll down and back when you scroll up.", color = TextSecondary, fontSize = 12.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HeaderAvatarPosition.entries.forEach { pos ->
            val selected = config.headerAvatarPosition == pos
            OptionCard(
                selected,
                accentColor,
                onClick = { onUpdateConfig(config.copy(headerAvatarPosition = pos)) },
                modifier = Modifier.weight(1f)
            ) {
                Text(pos.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                RadioDot(selected, accentColor)
            }
        }
    }
    GroupingSettings(config, accentColor, onUpdateConfig)
}

@Composable
private fun GroupingSettings(config: GlassThemeConfig, accentColor: Color, onUpdateConfig: (GlassThemeConfig) -> Unit) {
    Spacer(Modifier.height(4.dp))
    Text("Quick glance", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    GlassPanel(accentColor) {
        SwitchRow("Show important emails at the top", config.quickGlanceEnabled) {
            onUpdateConfig(config.copy(quickGlanceEnabled = it))
        }
        Text(
            "A sideways carousel of unread, starred and time-sensitive mail (deliveries, codes, bills, bookings).",
            color = TextSecondary,
            fontSize = 12.sp
        )
        if (config.quickGlanceEnabled) {
            Text("Up to ${config.quickGlanceCount} emails", color = TextPrimary, fontSize = 13.sp)
            Slider(
                value = config.quickGlanceCount.toFloat(),
                onValueChange = { onUpdateConfig(config.copy(quickGlanceCount = it.toInt())) },
                valueRange = 3f..12f,
                steps = 8
            )
        }
    }

    Spacer(Modifier.height(4.dp))
    Text("Date sections", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    GlassPanel(accentColor) {
        SwitchRow("Group mail into collapsible sections", config.dateGroupingEnabled) {
            onUpdateConfig(config.copy(dateGroupingEnabled = it))
        }
        if (config.dateGroupingEnabled) {
            val days = config.dailySectionDays
            val weeks = config.weeklySectionWeeks
            val months = config.monthlySectionMonths
            Text(
                "Daily for $days ${if (days == 1) "day" else "days"}, then weekly up to $weeks ${if (weeks == 1) "week" else "weeks"} back, " +
                    "then monthly up to $months ${if (months == 1) "month" else "months"} back, then by year.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            Text("Daily sections: $days ${if (days == 1) "day" else "days"}", color = TextPrimary, fontSize = 13.sp)
            Slider(
                value = days.toFloat(),
                onValueChange = { onUpdateConfig(config.copy(dailySectionDays = it.toInt())) },
                valueRange = 1f..14f,
                steps = 12
            )
            Text(if (weeks == 0) "Weekly sections: off" else "Weekly sections: up to $weeks ${if (weeks == 1) "week" else "weeks"} back", color = TextPrimary, fontSize = 13.sp)
            Slider(
                value = weeks.toFloat(),
                onValueChange = { onUpdateConfig(config.copy(weeklySectionWeeks = it.toInt())) },
                valueRange = 0f..12f,
                steps = 11
            )
            Text(if (months == 0) "Monthly sections: off" else "Monthly sections: up to $months ${if (months == 1) "month" else "months"} back", color = TextPrimary, fontSize = 13.sp)
            Slider(
                value = months.toFloat(),
                onValueChange = { onUpdateConfig(config.copy(monthlySectionMonths = it.toInt())) },
                valueRange = 0f..36f,
                steps = 35
            )
            SwitchRow("Start older sections collapsed", config.collapseOlderSections) {
                onUpdateConfig(config.copy(collapseOlderSections = it))
            }
            Text("Tap any section header to open or close it.", color = TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun OptionCard(
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .opticalGlass(
                shape = RoundedCornerShape(20.dp),
                baseColor = if (selected) Color(0xFF15293C) else Color(0xFF111E2B),
                glassOpacity = 0.9f,
                refractionEnabled = true,
                glowIntensity = if (selected) 0.4f else 0.12f,
                isHighlighted = selected,
                accentColor = accentColor
            )
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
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
private fun LabelModePreview(mode: BottomBarLabelMode, iconSet: NavIconSet, accentColor: Color) {
    val items = MailDestination.entries.map { navIconFor(it, iconSet) to it.label }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LocalGlassPalette.current.surface(Color(0xFF0A131C)))
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { i, (icon, label) ->
            val on = i == 0
            val tint = if (on) TextPrimary else TextSecondary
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
    Text("Columns", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Text(
        "On an open foldable or a tablet, cards can sit side by side.",
        color = TextSecondary,
        fontSize = 12.sp
    )
    GridColumns.entries.forEach { cols ->
        val selected = config.gridColumns == cols
        OptionCard(selected, accentColor, onClick = { onUpdateConfig(config.copy(gridColumns = cols)) }) {
            Column(modifier = Modifier.weight(1f)) {
                Text(cols.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(cols.description, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
            RadioDot(selected, accentColor)
        }
    }

    Text("Card size", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        CardDensity.entries.forEach { d ->
            val selected = config.cardDensity == d
            OptionCard(
                selected,
                accentColor,
                onClick = { onUpdateConfig(config.copy(cardDensity = d)) },
                modifier = Modifier.weight(1f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    DensityPreview(d, accentColor)
                    Spacer(Modifier.height(8.dp))
                    Text(d.label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(d.description, color = TextSecondary, fontSize = 10.sp, lineHeight = 13.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }

    GlassPanel(accentColor) {
        SwitchRow("Round sender logo", config.showSenderLogo) {
            onUpdateConfig(config.copy(showSenderLogo = it))
        }
        SwitchRow("Background logo watermark", config.showLogoWatermark) {
            onUpdateConfig(config.copy(showLogoWatermark = it))
        }
        if (config.showLogoWatermark) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                WatermarkStyle.entries.forEach { style ->
                    val selected = config.watermarkStyle == style
                    OptionCard(
                        selected,
                        accentColor,
                        onClick = { onUpdateConfig(config.copy(watermarkStyle = style)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(style.description, color = TextSecondary, fontSize = 10.sp, lineHeight = 13.sp)
                        }
                        RadioDot(selected, accentColor)
                    }
                }
            }
        }
        SwitchRow("Key info & smart actions", config.showKeyInfo) {
            onUpdateConfig(config.copy(showKeyInfo = it))
        }
        Text(
            "Key info pills pick out tracking numbers, amounts, codes, dates and phone numbers. " +
                "Tap one to track the parcel, copy it, call, or add it to your calendar.",
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }

    Text("Bin side", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(false to "Left", true to "Right").forEach { (right, label) ->
            val selected = config.binOnRight == right
            OptionCard(
                selected,
                accentColor,
                onClick = { onUpdateConfig(config.copy(binOnRight = right)) },
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("$label${if (right) " (default)" else ""}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (right) "Pull right to bin, left to archive" else "Pull left to bin, right to archive",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
                RadioDot(selected, accentColor)
            }
        }
    }
    Text(
        "Match it to where the Bin sits in your bottom bar so the crumpled card drops straight in.",
        color = TextSecondary,
        fontSize = 11.sp
    )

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
    Text("Sideways swipe", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    SwipeLayout.entries.forEach { layout ->
        val selected = config.swipeLayout == layout
        OptionCard(selected, accentColor, onClick = { onUpdateConfig(config.copy(swipeLayout = layout)) }) {
            Column(modifier = Modifier.weight(1f)) {
                Text(layout.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(layout.description, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
            RadioDot(selected, accentColor)
        }
    }
    GlassPanel(accentColor) {
        SwitchRow("Flick up / down through stacks", config.verticalStackFlick) {
            onUpdateConfig(config.copy(verticalStackFlick = it))
        }
        Text(
            "Flick up on a stack for the next email from that sender, down to go back. " +
                "A short, quick flick flips the stack; a longer drag scrolls. Only while the list is standing still.",
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        if (config.verticalStackFlick) {
            val s = config.flickSensitivity
            Text(
                "Flick sensitivity: ${when { s < 0.34f -> "Firm"; s < 0.67f -> "Balanced"; else -> "Light" }}",
                color = TextPrimary,
                fontSize = 13.sp
            )
            Slider(
                value = s,
                onValueChange = { onUpdateConfig(config.copy(flickSensitivity = it)) },
                valueRange = 0f..1f
            )
            Text(
                "Lighter = a gentler flick flips the stack. Firmer = fewer accidental flips while scrolling.",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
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
        SwitchRow("Soft glow", config.softGlowEnabled) { onUpdateConfig(config.copy(softGlowEnabled = it)) }
        Text("Card glow amount: ${(config.cardGlowIntensity * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
        Slider(
            value = config.cardGlowIntensity,
            enabled = config.softGlowEnabled,
            onValueChange = { onUpdateConfig(config.copy(cardGlowIntensity = it)) },
            valueRange = 0f..0.75f
        )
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
private fun DensityPreview(density: CardDensity, accentColor: Color) {
    val line = TextSecondary.copy(alpha = 0.45f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(LocalGlassPalette.current.surface(Color(0xFF0A131C)))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.fillMaxWidth(0.55f).height(5.dp).clip(RoundedCornerShape(50)).background(accentColor.copy(alpha = 0.8f)))
        Box(Modifier.fillMaxWidth(0.85f).height(4.dp).clip(RoundedCornerShape(50)).background(TextPrimary.copy(alpha = 0.6f)))
        repeat(density.previewLines) { i ->
            Box(Modifier.fillMaxWidth(if (i == density.previewLines - 1) 0.6f else 1f).height(3.dp).clip(RoundedCornerShape(50)).background(line))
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
