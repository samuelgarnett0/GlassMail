package com.leumas.glassmail.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.ui.components.AccountAvatar
import com.leumas.glassmail.ui.components.CrumpleToBinOverlay
import com.leumas.glassmail.ui.components.FloatingSearchBubble
import com.leumas.glassmail.ui.components.GlassPullToRefreshBox
import com.leumas.glassmail.ui.components.SenderDayStackCard
import com.leumas.glassmail.ui.components.SmoothScrubBar
import com.leumas.glassmail.ui.screens.EmailReaderScreen
import com.leumas.glassmail.ui.screens.GlassBackdrop
import com.leumas.glassmail.ui.screens.LoginScreen
import com.leumas.glassmail.ui.screens.SettingsScreen
import com.leumas.glassmail.ui.screens.SettingsSection
import com.leumas.glassmail.ui.screens.WelcomeScreen
import com.leumas.glassmail.ui.screens.backdropBrush
import com.leumas.glassmail.ui.sheets.QuickSummarySheet
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import com.leumas.glassmail.viewmodel.AppScreen
import com.leumas.glassmail.viewmodel.MailViewModel
import kotlinx.coroutines.delay

@Composable
fun GlassMailApp(vm: MailViewModel) {
    val config = vm.themeConfig
    val accentColor = Color(config.accentColorHex)

    if (!vm.isReady) {
        // Saved accounts are still loading: plain backdrop instead of flashing the sign-in page.
        GlassBackdrop(preset = config.backgroundPreset, accentColor = accentColor) {}
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = vm.screen,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(320)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(320))) togetherWith
                    (slideOutHorizontally(tween(260)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200)))
            },
            label = "app_screen"
        ) { screen ->
            when (screen) {
                AppScreen.WELCOME -> WelcomeScreen(
                    preset = config.backgroundPreset,
                    accentColor = accentColor,
                    onGetStarted = { vm.screen = AppScreen.LOGIN },
                    onSkip = { vm.screen = AppScreen.INBOX }
                )
                AppScreen.LOGIN -> {
                    val back = { vm.screen = if (vm.accounts.isEmpty()) AppScreen.WELCOME else AppScreen.INBOX }
                    BackHandler(onBack = back)
                    LoginScreen(
                        preset = config.backgroundPreset,
                        accentColor = accentColor,
                        isFirstAccount = vm.accounts.isEmpty(),
                        onBack = back,
                        onConnect = { vm.signIn(it) }
                    )
                }
                AppScreen.INBOX -> InboxScreen(vm)
            }
        }

        // Full-screen settings
        var lastSettingsSection by remember { mutableStateOf(SettingsSection.HOME) }
        vm.settingsSection?.let { lastSettingsSection = it }
        AnimatedVisibility(
            visible = vm.settingsSection != null,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut()
        ) {
            SettingsScreen(
                initialSection = lastSettingsSection,
                config = config,
                syncConfig = vm.syncConfig,
                usedStorageMb = vm.usedStorageMb,
                accounts = vm.accounts,
                activeAccountId = vm.activeAccountId,
                accentColor = accentColor,
                onUpdateConfig = { vm.updateThemeConfig(it) },
                onUpdateSyncConfig = { vm.updateSyncConfig(it) },
                onClearCache = { vm.clearLocalCache() },
                onSwitchAccount = { vm.switchAccount(it) },
                onSignOut = { vm.signOut(it) },
                onSetAccountPhoto = { id, uri -> vm.setAccountPhoto(id, uri) },
                onAddAccount = {
                    vm.settingsSection = null
                    vm.screen = AppScreen.LOGIN
                },
                onClose = { vm.settingsSection = null }
            )
        }

        // Full-screen email reader
        var lastOpenEmail by remember { mutableStateOf<EmailMessage?>(null) }
        vm.selectedFullEmail?.let { lastOpenEmail = it }
        AnimatedVisibility(
            visible = vm.selectedFullEmail != null,
            enter = slideInVertically { it / 3 } + fadeIn(),
            exit = slideOutVertically { it / 3 } + fadeOut()
        ) {
            lastOpenEmail?.let { email ->
                BackHandler { vm.selectedFullEmail = null }
                EmailReaderScreen(
                    email = email,
                    preset = config.backgroundPreset,
                    accentColor = accentColor,
                    autoLoadImages = vm.shouldAutoLoadImages(email),
                    allowLoadImagesOnTap = vm.syncConfig.downloadOlderImagesOnTap,
                    onBack = { vm.selectedFullEmail = null },
                    onReply = {
                        vm.selectedFullEmail = null
                        vm.replyTargetEmail = it
                        vm.showComposeSheet = true
                    },
                    onArchive = { vm.archiveEmail(it) },
                    onDelete = { vm.moveToBin(it) },
                    onToggleStar = { vm.toggleStar(it) }
                )
            }
        }

        // The crumple-into-the-Bin animation flies above everything.
        CrumpleToBinOverlay(
            state = vm.activeCrumple,
            binCenter = vm.binCenterInRoot,
            accentColor = accentColor,
            onFinished = { vm.finishCrumple() }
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

@Composable
private fun InboxScreen(vm: MailViewModel) {
    val config = vm.themeConfig
    val accentColor = Color(config.accentColorHex)
    val listState = rememberLazyListState()

    var searchExpanded by remember { mutableStateOf(false) }
    var searchBubbleVisible by remember { mutableStateOf(false) }
    var prevScrollIndex by remember { mutableIntStateOf(0) }
    var prevScrollOffset by remember { mutableIntStateOf(0) }

    BackHandler(enabled = searchExpanded) {
        vm.searchQuery = ""
        searchExpanded = false
    }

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

    val visibleEmails = vm.visibleMessages()
    val groupedStacks = remember(visibleEmails) {
        visibleEmails
            .groupBy { "${it.senderEmail.lowercase()}_${it.timestamp.toLocalDate()}" }
            .toList()
    }
    val active = vm.activeAccount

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
                var avatarMenuOpen by remember { mutableStateOf(false) }
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.clickable {
                            if (vm.accounts.isEmpty()) vm.screen = AppScreen.LOGIN else avatarMenuOpen = true
                        }
                    ) {
                        AccountAvatar(account = active, accentColor = accentColor, size = 40.dp)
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
                                text = vm.syncStatusText.ifBlank { active?.email ?: "Tap to connect your email" },
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = avatarMenuOpen,
                        onDismissRequest = { avatarMenuOpen = false },
                        containerColor = Color(0xFF0E1A26)
                    ) {
                        vm.accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(acc.email, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { AccountAvatar(account = acc, accentColor = accentColor, size = 26.dp) },
                                trailingIcon = {
                                    if (acc.id == vm.activeAccountId) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Active", tint = accentColor)
                                    }
                                },
                                onClick = {
                                    avatarMenuOpen = false
                                    vm.switchAccount(acc.id)
                                }
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        DropdownMenuItem(
                            text = { Text("Add account", color = Color.White) },
                            leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = accentColor) },
                            onClick = {
                                avatarMenuOpen = false
                                vm.screen = AppScreen.LOGIN
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sync & Storage", color = Color.White) },
                            leadingIcon = { Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = accentColor) },
                            onClick = {
                                avatarMenuOpen = false
                                vm.openSettings(SettingsSection.SYNC)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings", color = Color.White) },
                            leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null, tint = accentColor) },
                            onClick = {
                                avatarMenuOpen = false
                                vm.openSettings()
                            }
                        )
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
                binAwaitingDrop = vm.activeCrumple != null,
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
            .background(backdropBrush(config.backgroundPreset))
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
                        if (vm.accounts.isEmpty()) {
                            Text("No inbox connected", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Connect Gmail, Outlook, iCloud or any IMAP account to see your mail here.",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { vm.screen = AppScreen.LOGIN },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF04131D))
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Connect your email", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                text = if (vm.isSyncing) "Fetching your mail…" else "No emails in ${vm.currentDestination.label}",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Pull down to refresh.",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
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
                            key = { (key, _) -> key }
                        ) { (_, stack) ->
                            SenderDayStackCard(
                                messages = stack,
                                config = config,
                                accentColor = accentColor,
                                canFlickStack = { !listState.isScrollInProgress },
                                onOpenFullEmail = { vm.openFullEmail(it) },
                                onQuickSummary = { vm.openQuickSummary(it) },
                                onSlightSwipeLeft = { vm.toggleStar(it) },
                                onThrowToBin = { vm.throwToBin(it) },
                                onSlightSwipeRight = { vm.toggleRead(it) },
                                onFullSwipeRight = { vm.archiveEmail(it) },
                                onToggleStar = { vm.toggleStar(it) },
                                modifier = Modifier.animateItem()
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
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SimpleComposeSheet(
    replyTo: EmailMessage?,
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
            Button(
                onClick = { onSend(to, subject, body) },
                colors = ButtonDefaults.buttonColors(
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
