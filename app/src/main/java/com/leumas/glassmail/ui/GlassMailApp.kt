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
import com.leumas.glassmail.ui.theme.LocalGlassPalette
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
import com.leumas.glassmail.ui.screens.UpdateInfo
import com.leumas.glassmail.ui.screens.WelcomeScreen
import com.leumas.glassmail.ui.screens.backdropBrush
import com.leumas.glassmail.ui.sheets.QuickSummarySheet
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import com.leumas.glassmail.viewmodel.AppScreen
import com.leumas.glassmail.viewmodel.MailViewModel
import kotlinx.coroutines.delay
import com.leumas.glassmail.ui.components.UpdatePill
import com.leumas.glassmail.ui.components.UpdateSheet
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.material3.TextButton
import com.leumas.glassmail.domain.Changelog
import com.leumas.glassmail.ui.screens.ReleaseNotes
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import com.leumas.glassmail.model.GridColumns
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.leumas.glassmail.ui.components.opticalGlass
import androidx.compose.ui.layout.layout
import com.leumas.glassmail.domain.DateSection
import com.leumas.glassmail.domain.DateSectioner
import com.leumas.glassmail.ui.components.DateSectionHeader
import com.leumas.glassmail.ui.components.QuickGlanceCarousel
import java.time.LocalDate
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.leumas.glassmail.model.HeaderAvatarPosition
import com.leumas.glassmail.model.SearchPlacement
import com.leumas.glassmail.ui.components.FloatingActionBubble
import com.leumas.glassmail.ui.components.GlassRoundButton
import com.leumas.glassmail.ui.components.GlassSearchField
import com.leumas.glassmail.ui.theme.OnAccent
import kotlinx.coroutines.launch

@Composable
fun GlassMailApp(vm: MailViewModel) {
    val config = vm.themeConfig
    val accentColor = LocalGlassPalette.current.accent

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
                onSetNickname = { id, name -> vm.setAccountNickname(id, name) },
                updateInfo = UpdateInfo(
                    installedVersion = vm.installedVersionName,
                    available = vm.availableUpdate,
                    status = vm.updateStatus
                ),
                onCheckUpdates = { vm.checkForUpdates(manual = true) },
                onOpenUpdate = { vm.showUpdateSheet = true },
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
                    onToggleStar = { vm.toggleStar(it) },
                    onToggleSpam = { vm.toggleSpam(it) }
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
            onToggleSpam = { vm.toggleSpam(it) },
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

    // In-app update: what's new in it, and the download / install button.
    val pendingUpdate = vm.availableUpdate
    if (vm.showUpdateSheet && pendingUpdate != null) {
        UpdateSheet(
            update = pendingUpdate,
            status = vm.updateStatus,
            currentVersion = vm.installedVersionName,
            accentColor = accentColor,
            onUpdate = { vm.startUpdate() },
            onCancelDownload = { vm.cancelUpdateDownload() },
            onDismiss = { vm.showUpdateSheet = false }
        )
    }

    // "What's new" once after each update.
    val latest = Changelog.latest
    if (vm.screen == AppScreen.INBOX && vm.settingsSection == null && vm.selectedFullEmail == null &&
        config.lastSeenChangelog.isNotBlank() && config.lastSeenChangelog != latest.version
    ) {
        val dismiss = { vm.updateThemeConfig(vm.themeConfig.copy(lastSeenChangelog = latest.version)) }
        Dialog(onDismissRequest = dismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(LocalGlassPalette.current.sheet)
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Text("What's new", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    ReleaseNotes(latest, accentColor)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        dismiss()
                        vm.settingsSection = SettingsSection.WHATS_NEW
                    }) { Text("Full changelog", color = TextSecondary) }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = dismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = OnAccent)
                    ) { Text("Got it", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun InboxScreen(vm: MailViewModel) {
    val config = vm.themeConfig
    val palette = LocalGlassPalette.current
    val accentColor = palette.accent
    val listState = rememberLazyStaggeredGridState()
    val density = LocalDensity.current
    val placement = config.searchPlacement

    var searchExpanded by remember { mutableStateOf(false) }
    var floatingVisible by remember { mutableStateOf(true) }
    var prevScrollIndex by remember { mutableIntStateOf(0) }
    var prevScrollOffset by remember { mutableIntStateOf(0) }

    BackHandler(enabled = searchExpanded || vm.searchQuery.isNotEmpty()) {
        vm.searchQuery = ""
        searchExpanded = false
    }

    val isScrolling by remember { derivedStateOf { listState.isScrollInProgress } }
    val currentScrollKey by remember {
        derivedStateOf { listState.firstVisibleItemIndex * 10000 + listState.firstVisibleItemScrollOffset }
    }

    // Floating button above the bar: hides while scrolling down, back on scroll up or a short pause.
    LaunchedEffect(currentScrollKey, isScrolling, searchExpanded) {
        if (searchExpanded) {
            floatingVisible = false
            return@LaunchedEffect
        }
        val curIdx = listState.firstVisibleItemIndex
        val curOff = listState.firstVisibleItemScrollOffset
        val scrollingUp = curIdx < prevScrollIndex || (curIdx == prevScrollIndex && curOff < prevScrollOffset)
        val scrollingDown = curIdx > prevScrollIndex || (curIdx == prevScrollIndex && curOff > prevScrollOffset)
        prevScrollIndex = curIdx
        prevScrollOffset = curOff
        if (scrollingUp) {
            floatingVisible = true
        } else if (scrollingDown && isScrolling) {
            floatingVisible = false
        }
        if (!isScrolling) {
            delay(1100L)
            floatingVisible = true
        }
    }

    // Header slides away as you scroll down and comes back as soon as you scroll up.
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val headerPinned = searchExpanded || placement == SearchPlacement.TOP_FIELD && vm.searchQuery.isNotEmpty()
    val headerConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val next = (headerOffset.value + available.y).coerceIn(-headerHeightPx.toFloat(), 0f)
                scope.launch { headerOffset.snapTo(next) }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(isScrolling, headerPinned) {
        if (headerPinned) {
            headerOffset.animateTo(0f)
        } else if (!isScrolling && headerHeightPx > 0) {
            // Settle fully open or fully closed, never half-way. Always open at the top of the list.
            val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < headerHeightPx
            val open = atTop || headerOffset.value > -headerHeightPx / 2f
            headerOffset.animateTo(if (open) 0f else -headerHeightPx.toFloat(), spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    val visibleEmails = vm.visibleMessages()
    val groupedStacks = remember(visibleEmails) {
        visibleEmails
            .groupBy { "${it.senderEmail.lowercase()}_${it.timestamp.toLocalDate()}" }
            .toList()
    }

    // Date sections: daily, then weekly, monthly, yearly (Settings -> Inbox Layout).
    val today = LocalDate.now()
    val sectioner = remember(today, config.dailySectionDays, config.weeklySectionWeeks, config.monthlySectionMonths) {
        DateSectioner(today, config.dailySectionDays, config.weeklySectionWeeks, config.monthlySectionMonths)
    }
    val sections: List<Pair<DateSection?, List<Pair<String, List<EmailMessage>>>>> =
        remember(groupedStacks, sectioner, config.dateGroupingEnabled) {
            if (!config.dateGroupingEnabled) {
                listOf(null to groupedStacks)
            } else {
                groupedStacks
                    .groupBy { (_, stack) -> sectioner.sectionFor(stack.first().timestamp.toLocalDate()) }
                    .map { (section, stacks) -> section to stacks }
            }
        }
    val glanceEmails = if (
        config.quickGlanceEnabled &&
        vm.currentDestination == MailDestination.INBOX &&
        vm.searchQuery.isBlank()
    ) {
        vm.quickGlanceEmails()
    } else {
        emptyList()
    }
    // Where the list was when a finger went down, so a flick that the list briefly scrolled with can be undone.
    var flickAnchor by remember { mutableStateOf(0 to 0) }

    val openCompose = {
        vm.replyTargetEmail = null
        vm.showComposeSheet = true
    }

    Scaffold(
        containerColor = Color.Transparent,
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
                modifier = Modifier.imePadding(),
                trailingButton = when (placement) {
                    SearchPlacement.BAR_BUTTON -> {
                        {
                            GlassRoundButton(
                                icon = Icons.Rounded.Search,
                                contentDescription = "Search",
                                config = config,
                                accentColor = accentColor,
                                onClick = { searchExpanded = !searchExpanded }
                            )
                        }
                    }
                    SearchPlacement.FLOATING -> {
                        {
                            GlassRoundButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Compose",
                                config = config,
                                accentColor = accentColor,
                                filled = true,
                                onClick = openCompose
                            )
                        }
                    }
                    else -> null
                },
                aboveBar = if (placement == SearchPlacement.BOTTOM_FIELD) {
                    {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassSearchField(
                                query = vm.searchQuery,
                                onQueryChange = { vm.searchQuery = it },
                                config = config,
                                accentColor = accentColor,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            GlassRoundButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Compose",
                                config = config,
                                accentColor = accentColor,
                                filled = true,
                                size = 48.dp,
                                onClick = openCompose
                            )
                        }
                    }
                } else {
                    null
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
                .padding(bottom = innerPadding.calculateBottomPadding())
                .nestedScroll(headerConnection)
        ) {
            val headerHeightDp = with(density) { headerHeightPx.toDp() }
            GlassPullToRefreshBox(
                isRefreshing = vm.isSyncing,
                accentColor = accentColor,
                hapticsEnabled = config.hapticsEnabled,
                onRefresh = { vm.refreshActiveAccount() },
                indicatorTopPadding = headerHeightDp
            ) {
                if (groupedStacks.isEmpty() && glanceEmails.isEmpty()) {
                    Box(Modifier.padding(top = headerHeightDp)) { InboxEmptyState(vm, accentColor) }
                } else {
                    // One column on phones; two or three side by side on an open foldable / tablet.
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                    val columns = when (config.gridColumns) {
                        GridColumns.ONE -> 1
                        GridColumns.TWO -> if (maxWidth >= 600.dp) 2 else 1
                        GridColumns.THREE -> when {
                            maxWidth >= 600.dp -> 3
                            else -> 1
                        }
                        GridColumns.AUTO -> when {
                            maxWidth >= 840.dp -> 3
                            maxWidth >= 600.dp -> 2
                            else -> 1
                        }
                    }
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(columns),
                        state = listState,
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = headerHeightDp + 4.dp, bottom = 8.dp),
                        verticalItemSpacing = 12.dp,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (glanceEmails.isNotEmpty()) {
                            item(key = "quick_glance", span = StaggeredGridItemSpan.FullLine) {
                                QuickGlanceCarousel(
                                    emails = glanceEmails,
                                    config = config,
                                    accentColor = accentColor,
                                    onOpen = { vm.openFullEmail(it) },
                                    onSummary = { vm.openQuickSummary(it) },
                                    // Full-bleed: undo the list's side padding so it scrolls edge to edge.
                                    modifier = Modifier.layout { measurable, constraints ->
                                        val extra = 28.dp.roundToPx()
                                        val p = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + extra, minWidth = constraints.maxWidth + extra))
                                        layout(constraints.maxWidth, p.height) { p.place(-extra / 2, 0) }
                                    }
                                )
                            }
                        }
                        sections.forEach { (section, stacks) ->
                            val expanded = section == null || vm.isSectionExpanded(section)
                            if (section != null) {
                                item(key = "section_${section.key}", span = StaggeredGridItemSpan.FullLine) {
                                    DateSectionHeader(
                                        section = section,
                                        expanded = expanded,
                                        count = stacks.sumOf { it.second.size },
                                        unread = stacks.sumOf { (_, s) -> s.count { it.isUnread } },
                                        senderPreview = stacks.map { it.second.first().senderName }.distinct().let { names ->
                                            names.take(3).joinToString(", ") + if (names.size > 3) " +${names.size - 3}" else ""
                                        },
                                        accentColor = accentColor,
                                        onToggle = { vm.toggleSection(section) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                            if (expanded) {
                                items(
                                    items = stacks,
                                    key = { (key, _) -> key }
                                ) { (_, stack) ->
                                    SenderDayStackCard(
                                        messages = stack,
                                        config = config,
                                        accentColor = accentColor,
                                        canFlickStack = { !listState.isScrollInProgress },
                                        onFlickGestureStart = {
                                            flickAnchor = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                                        },
                                        onFlickRevertScroll = {
                                            scope.launch { listState.animateScrollToItem(flickAnchor.first, flickAnchor.second) }
                                        },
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
                            }
                        }
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Spacer(Modifier.height(72.dp))
                        }
                    }
                    }
                }
            }

            InboxHeader(
                vm = vm,
                accentColor = accentColor,
                searchFieldVisible = placement == SearchPlacement.TOP_FIELD || searchExpanded,
                autoFocusSearch = searchExpanded,
                onCloseSearch = if (placement == SearchPlacement.TOP_FIELD) null else ({ searchExpanded = false }),
                modifier = Modifier
                    .onSizeChanged { headerHeightPx = it.height }
                    .graphicsLayer {
                        translationY = headerOffset.value
                        alpha = if (headerHeightPx > 0) 1f + headerOffset.value / headerHeightPx else 1f
                    }
            )

            when (placement) {
                SearchPlacement.FLOATING -> FloatingActionBubble(
                    visible = floatingVisible && !searchExpanded,
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search",
                    config = config,
                    accentColor = accentColor,
                    onClick = { searchExpanded = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = 12.dp)
                )
                SearchPlacement.BAR_BUTTON, SearchPlacement.TOP_FIELD -> FloatingActionBubble(
                    visible = floatingVisible && !searchExpanded,
                    icon = Icons.Rounded.Edit,
                    contentDescription = "Compose",
                    config = config,
                    accentColor = accentColor,
                    filled = true,
                    onClick = openCompose,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = 12.dp)
                )
                SearchPlacement.BOTTOM_FIELD -> Unit
            }
        }
    }
}

/** Just the account picture (centred or on the left), plus an optional search field. No titles. */
@Composable
private fun InboxHeader(
    vm: MailViewModel,
    accentColor: Color,
    searchFieldVisible: Boolean,
    autoFocusSearch: Boolean,
    onCloseSearch: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val config = vm.themeConfig
    val palette = LocalGlassPalette.current
    val active = vm.activeAccount
    val centred = config.headerAvatarPosition == HeaderAvatarPosition.CENTER
    var avatarMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to palette.backdropColors.first(),
                    0.75f to palette.backdropColors.first().copy(alpha = 0.85f),
                    1f to Color.Transparent
                )
            )
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
        horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val update = vm.availableUpdate
        AnimatedVisibility(
            visible = update != null && !vm.updatePillDismissed,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            if (update != null) {
                UpdatePill(
                    update = update,
                    status = vm.updateStatus,
                    accentColor = accentColor,
                    onOpen = { vm.showUpdateSheet = true },
                    onDismiss = { vm.updatePillDismissed = true }
                )
            }
        }

        AccountSwitcherAvatar(
            vm = vm,
            accentColor = accentColor,
            onTap = { if (vm.accounts.isEmpty()) vm.screen = AppScreen.LOGIN else avatarMenuOpen = true },
            menu = { AccountMenu(vm, accentColor, expanded = avatarMenuOpen, onDismiss = { avatarMenuOpen = false }) }
        )

        AnimatedVisibility(visible = searchFieldVisible) {
            GlassSearchField(
                query = vm.searchQuery,
                onQueryChange = { vm.searchQuery = it },
                config = config,
                accentColor = accentColor,
                autoFocus = autoFocusSearch,
                onClose = onCloseSearch
            )
        }
    }
}

/**
 * Your picture, with the account's name in a small pill tucked under it.
 * Swipe it left/right to jump to the next/previous account; tap for the account menu.
 */
@Composable
private fun AccountSwitcherAvatar(
    vm: MailViewModel,
    accentColor: Color,
    onTap: () -> Unit,
    menu: @Composable () -> Unit
) {
    val active = vm.activeAccount
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val density = LocalDensity.current
    val switchAt = with(density) { 44.dp.toPx() }
    val canSwipe = vm.accounts.size > 1

    Box(contentAlignment = Alignment.TopCenter) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .graphicsLayer {
                    translationX = dragX.value
                    alpha = 1f - (kotlin.math.abs(dragX.value) / (switchAt * 3f)).coerceIn(0f, 0.6f)
                    rotationZ = dragX.value / switchAt * 6f
                }
                .pointerInput(canSwipe) {
                    if (!canSwipe) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val dir = when {
                                dragX.value <= -switchAt -> 1
                                dragX.value >= switchAt -> -1
                                else -> 0
                            }
                            scope.launch {
                                if (dir != 0) {
                                    if (vm.themeConfig.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val w = switchAt * 3f
                                    dragX.animateTo(-dir * w, tween(120))
                                    vm.cycleAccount(dir)
                                    dragX.snapTo(dir * w)
                                }
                                dragX.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
                            }
                        },
                        onDragCancel = { scope.launch { dragX.animateTo(0f, spring()) } },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch { dragX.snapTo((dragX.value + amount * 0.8f).coerceIn(-switchAt * 2.5f, switchAt * 2.5f)) }
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .zIndex(1f)
                    .clip(CircleShape)
                    .clickable { onTap() }
            ) {
                AccountAvatar(account = active, accentColor = accentColor, size = 44.dp)
                if (vm.isSyncing) {
                    CircularProgressIndicator(
                        color = accentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            if (active != null) {
                // Name pill, pulled up so the picture overlaps its top edge.
                Row(
                    modifier = Modifier
                        .offset(y = (-7).dp)
                        .opticalGlass(
                            shape = CircleShape,
                            baseColor = Color(0xFF15293C),
                            glassOpacity = 0.94f,
                            refractionEnabled = true,
                            glowIntensity = 0.3f,
                            isHighlighted = true,
                            accentColor = accentColor,
                            borderWidth = 0.8.dp
                        )
                        .clickable { onTap() }
                        .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        active.label,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 140.dp)
                    )
                    if (canSwipe) {
                        Spacer(Modifier.width(5.dp))
                        // One dot per account, the current one lit.
                        vm.accounts.forEach { acc ->
                            Box(
                                Modifier
                                    .padding(horizontal = 1.5.dp)
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(if (acc.id == vm.activeAccountId) accentColor else TextSecondary.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            }
        }
        menu()
    }
}

@Composable
private fun AccountMenu(vm: MailViewModel, accentColor: Color, expanded: Boolean, onDismiss: () -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = LocalGlassPalette.current.sheet
    ) {
        vm.accounts.forEach { acc ->
            DropdownMenuItem(
                text = {
                    Column {
                        Text(acc.label, color = TextPrimary, maxLines = 1, fontWeight = FontWeight.SemiBold)
                        Text(acc.email, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                leadingIcon = { AccountAvatar(account = acc, accentColor = accentColor, size = 26.dp) },
                trailingIcon = {
                    if (acc.id == vm.activeAccountId) {
                        Icon(Icons.Rounded.Check, contentDescription = "Active", tint = accentColor)
                    }
                },
                onClick = {
                    onDismiss()
                    vm.switchAccount(acc.id)
                }
            )
        }
        if (vm.syncStatusText.isNotBlank()) {
            Text(
                vm.syncStatusText,
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        HorizontalDivider(color = TextPrimary.copy(alpha = 0.08f))
        DropdownMenuItem(
            text = { Text("Add account", color = TextPrimary) },
            leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = accentColor) },
            onClick = {
                onDismiss()
                vm.screen = AppScreen.LOGIN
            }
        )
        DropdownMenuItem(
            text = { Text("Sync & Storage", color = TextPrimary) },
            leadingIcon = { Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = accentColor) },
            onClick = {
                onDismiss()
                vm.openSettings(SettingsSection.SYNC)
            }
        )
        DropdownMenuItem(
            text = { Text("Settings", color = TextPrimary) },
            leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null, tint = accentColor) },
            onClick = {
                onDismiss()
                vm.openSettings()
            }
        )
    }
}

@Composable
private fun InboxEmptyState(vm: MailViewModel, accentColor: Color) {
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
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = OnAccent)
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Connect your email", fontWeight = FontWeight.Bold)
            }
        } else {
            Text(
                text = when {
                    vm.searchQuery.isNotBlank() -> "Nothing matches \"${vm.searchQuery}\""
                    vm.isSyncing -> "Fetching your mail…"
                    else -> "No emails in ${vm.currentDestination.label}"
                },
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(text = "Pull down to refresh.", color = TextSecondary, fontSize = 13.sp)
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
        containerColor = LocalGlassPalette.current.sheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (replyTo != null) "Reply" else "New Email",
                color = TextPrimary,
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
                    contentColor = OnAccent
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Send", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
