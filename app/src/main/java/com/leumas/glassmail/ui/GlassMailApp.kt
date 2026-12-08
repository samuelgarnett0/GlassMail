package com.leumas.glassmail.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.ui.components.FloatingSearchBubble
import com.leumas.glassmail.ui.components.GlassPullToRefreshBox
import com.leumas.glassmail.ui.components.SenderDayStackCard
import com.leumas.glassmail.ui.components.SmoothScrubBar
import com.leumas.glassmail.ui.components.opticalGlass
import com.leumas.glassmail.ui.sheets.FullEmailReaderSheet
import com.leumas.glassmail.ui.sheets.PhoneStyleSettingsSheet
import com.leumas.glassmail.ui.sheets.QuickSummarySheet
import com.leumas.glassmail.ui.sheets.SyncStorageSettingsSheet
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import com.leumas.glassmail.viewmodel.ConnectedAccount
import com.leumas.glassmail.viewmodel.MailViewModel
import kotlinx.coroutines.delay

@Composable
fun GlassMailApp(vm: MailViewModel) {
    val config = vm.themeConfig
    val accentColor = Color(config.accentColorHex)
    val listState = rememberLazyListState()

    var searchExpanded by remember { mutableStateOf(false) }
    var searchBubbleVisible by remember { mutableStateOf(false) }
    var prevScrollIndex by remember { mutableIntStateOf(0) }
    var prevScrollOffset by remember { mutableIntStateOf(0) }

    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }
    val currentScrollKey by remember {
        derivedStateOf { listState.firstVisibleItemIndex * 10000 + listState.firstVisibleItemScrollOffset }
    }

    // Show bottom-right magnifying glass when scrolling upwards or after pausing scroll briefly
    LaunchedEffect(currentScrollKey, isScrolling, searchExpanded) {
        if (searchExpanded) {
            searchBubbleVisible = false
            return@LaunchedEffect
        }
        val curIdx = listState.firstVisibleItemIndex
        val curOff = listState.firstVisibleItemScrollOffset
        val scrollingUp = curIdx < prevScrollIndex || (curIdx == prevScrollIndex && curOff < prevScrollOffset)
        val scrollingDown = curIdx > prevScrollIndex || (curIdx == prevScrollIndex && curOff > prevScrollOffset)

        prevScrollIndex = curIdx
        prevScrollOffset = curOff

        if (scrollingUp) {
            searchBubbleVisible = true
        } else if (scrollingDown && isScrolling) {
            searchBubbleVisible = false
        }

        if (!isScrolling) {
            delay(1100L)
            searchBubbleVisible = true
        }
    }

    val backdropBrush = when (config.backgroundPreset) {
        AppBackgroundPreset.OBSIDIAN_FLOW -> Brush.verticalGradient(
            listOf(Color(0xFF07111B), Color(0xFF0B1826), Color(0xFF050A10))
        )
        AppBackgroundPreset.DEEP_OCEAN -> Brush.verticalGradient(
            listOf(Color(0xFF041824), Color(0xFF08283B), Color(0xFF040D14))
        )
        AppBackgroundPreset.AMBER_DUSK -> Brush.verticalGradient(
            listOf(Color(0xFF1A130C), Color(0xFF141822), Color(0xFF070A0F))
        )
        AppBackgroundPreset.PURE_VOID -> Brush.verticalGradient(
            listOf(Color(0xFF030508), Color(0xFF06090F), Color(0xFF020305))
        )
    }

    val visibleEmails = vm.visibleMessages()
    val groupedStacks = remember(visibleEmails) {
        visibleEmails
            .groupBy { "${it.senderEmail.lowercase()}_${it.timestamp.toLocalDate()}" }
            .values
            .toList()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    var avatarMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.clickable { avatarMenuOpen = !avatarMenuOpen }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "GM",
                                    color = accentColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Column {
                                Text(
                                    text = if (vm.currentDestination == MailDestination.INBOX && vm.selectedCategory != MailCategory.ALL) {
                                        "Inbox • ${vm.selectedCategory.label}"
                                    } else {
                                        vm.currentDestination.label
                                    },
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = vm.syncStatusText.ifBlank {
                                        vm.accounts.firstOrNull { it.id == vm.activeAccountId }?.email
                                            ?: "Tap to connect Gmail or Outlook"
                                    },
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        androidx.compose.material3.DropdownMenu(
                            expanded = avatarMenuOpen,
                            onDismissRequest = { avatarMenuOpen = false },
                            containerColor = Color(0xFF0E1A26)
                        ) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Accounts & Add Account", color = Color.White) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.PersonAdd,
                                        contentDescription = null,
                                        tint = accentColor
                                    )
                                },
                                onClick = {
                                    avatarMenuOpen = false
                                    vm.showAccountSheet = true
                                }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Sync & Storage", color = Color.White) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.CloudSync,
                                        contentDescription = null,
                                        tint = accentColor
                                    )
                                },
                                onClick = {
                                    avatarMenuOpen = false
                                    vm.showSyncStorageSheet = true
                                }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Settings", color = Color.White) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Settings,
                                        contentDescription = null,
                                        tint = accentColor
                                    )
                                },
                                onClick = {
                                    avatarMenuOpen = false
                                    vm.showSettingsSheet = true
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = searchExpanded) {
                    OutlinedTextField(
                        value = vm.searchQuery,
                        onValueChange = { vm.searchQuery = it },
                        placeholder = { Text("Search sender, subject, or details…") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                vm.searchQuery = ""
                                searchExpanded = false
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close search")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            }
        },
        bottomBar = {
            SmoothScrubBar(
                currentDestination = vm.currentDestination,
                selectedCategory = vm.selectedCategory,
                config = config,
                accentColor = accentColor,
                binLidBounceTrigger = vm.binLidBounceTrigger,
                onSelectDestination = { vm.currentDestination = it },
                onSelectCategory = { vm.selectedCategory = it },
                onBinPositioned = { vm.binCenterInRoot = it },
                onComposeClick = {
                    vm.replyTargetEmail = null
                    vm.showComposeSheet = true
                }
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            GlassPullToRefreshBox(
                isRefreshing = vm.isSyncing,
                accentColor = accentColor,
                hapticsEnabled = config.hapticsEnabled,
                onRefresh = { vm.refreshActiveAccount() }
            ) {
                if (groupedStacks.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "No emails in ${vm.currentDestination.label}",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Pull down to refresh or tap the top-left badge to add Gmail / Outlook.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = groupedStacks,
                            key = { stack -> stack.first().id }
                        ) { stack ->
                            SenderDayStackCard(
                                messages = stack,
                                config = config,
                                accentColor = accentColor,
                                onOpenFullEmail = { vm.openFullEmail(it) },
                                onQuickSummary = { vm.openQuickSummary(it) },
                                onSlightSwipeLeft = { vm.toggleStar(it) },
                                onFullSwipeLeft = { vm.moveToBin(it) },
                                onSlightSwipeRight = { vm.toggleRead(it) },
                                onFullSwipeRight = { vm.archiveEmail(it) },
                                onToggleStar = { vm.toggleStar(it) }
                            )
                        }
                        item {
                            Spacer(Modifier.height(72.dp))
                        }
                    }
                }
            }

            // Bottom-right magnifying glass above the bottom pill: appears on upward scroll or pause
            FloatingSearchBubble(
                visible = searchBubbleVisible && !searchExpanded,
                config = config,
                accentColor = accentColor,
                onClick = { searchExpanded = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 12.dp)
            )
        }
    }

    vm.selectedFullEmail?.let { email ->
        FullEmailReaderSheet(
            email = email,
            accentColor = accentColor,
            allowLoadImagesOnTap = vm.syncConfig.downloadOlderImagesOnTap,
            onReply = {
                vm.selectedFullEmail = null
                vm.replyTargetEmail = it
                vm.showComposeSheet = true
            },
            onArchive = { vm.archiveEmail(it) },
            onDelete = { vm.moveToBin(it) },
            onDismiss = { vm.selectedFullEmail = null }
        )
    }

    vm.selectedSummaryEmail?.let { email ->
        QuickSummarySheet(
            email = email,
            accentColor = accentColor,
            onOpenFull = { vm.openFullEmail(it) },
            onDismiss = { vm.selectedSummaryEmail = null }
        )
    }

    if (vm.showSettingsSheet) {
        PhoneStyleSettingsSheet(
            config = config,
            accentColor = accentColor,
            onUpdateConfig = { vm.updateThemeConfig(it) },
            onDismiss = { vm.showSettingsSheet = false }
        )
    }

    if (vm.showSyncStorageSheet) {
        SyncStorageSettingsSheet(
            config = vm.syncConfig,
            usedStorageMb = vm.usedStorageMb,
            accentColor = accentColor,
            onUpdateConfig = { vm.updateSyncConfig(it) },
            onClearCache = { vm.clearLocalCache() },
            onDismiss = { vm.showSyncStorageSheet = false }
        )
    }

    if (vm.showAccountSheet) {
        AccountConnectDialogSheet(
            accounts = vm.accounts,
            activeAccountId = vm.activeAccountId,
            accentColor = accentColor,
            onConnectAccount = { vm.connectAccount(it) },
            onSwitchAccount = { vm.switchAccount(it) },
            onDismiss = { vm.showAccountSheet = false }
        )
    }

    if (vm.showComposeSheet) {
        SimpleComposeSheet(
            replyTo = vm.replyTargetEmail,
            accentColor = accentColor,
            onSend = { to, sub, body ->
                vm.sendDraftOrReply(to, sub, body)
                vm.showComposeSheet = false
            },
            onDismiss = { vm.showComposeSheet = false }
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AccountConnectDialogSheet(
    accounts: List<ConnectedAccount>,
    activeAccountId: String,
    accentColor: Color,
    onConnectAccount: (ConnectedAccount) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var provider by remember { mutableStateOf("Gmail") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var customHost by remember { mutableStateOf("imap.gmail.com") }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0C1620)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Accounts & Providers", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)

            accounts.forEach { acc ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .opticalGlass(
                            shape = RoundedCornerShape(14.dp),
                            baseColor = if (acc.id == activeAccountId) Color(0xFF162C3E) else Color(0xFF101C27),
                            glassOpacity = 0.9f,
                            refractionEnabled = true,
                            glowIntensity = 0.15f,
                            isHighlighted = acc.id == activeAccountId,
                            accentColor = accentColor
                        )
                        .clickable {
                            onSwitchAccount(acc.id)
                            onDismiss()
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(acc.displayName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(acc.email, color = TextSecondary, fontSize = 12.sp)
                    }
                    if (acc.id == activeAccountId) {
                        Text("Active", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Gmail", "Outlook", "iCloud", "Custom").forEach { p ->
                    androidx.compose.material3.FilterChip(
                        selected = provider == p,
                        onClick = {
                            provider = p
                            customHost = when (p) {
                                "Gmail" -> "imap.gmail.com"
                                "Outlook" -> "outlook.office365.com"
                                "iCloud" -> "imap.mail.me.com"
                                else -> customHost
                            }
                        },
                        label = { Text(p, fontSize = 12.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(if (provider == "Gmail") "Gmail App Password" else "Password / App Password") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (provider == "Custom") {
                OutlinedTextField(
                    value = customHost,
                    onValueChange = { customHost = it },
                    label = { Text("IMAP Host") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            androidx.compose.material3.Button(
                onClick = {
                    if (email.isNotBlank() && password.isNotBlank()) {
                        onConnectAccount(
                            ConnectedAccount(
                                id = email.trim().lowercase(),
                                displayName = provider,
                                email = email.trim(),
                                passwordOrToken = password.trim(),
                                imapHost = customHost.trim()
                            )
                        )
                    }
                },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF04131D)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Connect & Sync Full History", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SimpleComposeSheet(
    replyTo: com.leumas.glassmail.model.EmailMessage?,
    accentColor: Color,
    onSend: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var to by remember { mutableStateOf(replyTo?.senderEmail.orEmpty()) }
    var subject by remember {
        mutableStateOf(if (replyTo != null) "Re: ${replyTo.subject}" else "")
    }
    var body by remember { mutableStateOf("") }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0C1620)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (replyTo != null) "Reply" else "New Email",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = to,
                onValueChange = { to = it },
                label = { Text("To") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Message") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.material3.Button(
                onClick = { onSend(to, subject, body) },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF04131D)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Send", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
