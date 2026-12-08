package com.nuviomail.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unsubscribe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val viewModel: MailViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = GlassCyanRim,
                    secondary = GlassVioletRim,
                    background = Color(0xFF060A13),
                    surface = Color(0xFF0F172A)
                )
            ) {
                NuvioMailRootScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun NuvioMailRootScreen(viewModel: MailViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val density = LocalDensity.current

    val pullThresholdPx = with(density) { 84.dp.toPx() }
    var pullDragPx by remember { mutableFloatStateOf(0f) }
    var lastHapticStep by remember { mutableIntStateOf(0) }
    var isBottomPillVisible by remember { mutableStateOf(true) }

    val nestedScrollConnection = remember(
        state.config.pullToRefreshEnabled,
        state.config.autoHideBottomPill,
        state.isRefreshing
    ) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (state.config.autoHideBottomPill) {
                    if (available.y < -8f) isBottomPillVisible = false
                    else if (available.y > 8f) isBottomPillVisible = true
                } else {
                    isBottomPillVisible = true
                }

                if (state.config.pullToRefreshEnabled && pullDragPx > 0f && available.y < 0f) {
                    val consumedY = available.y.coerceAtLeast(-pullDragPx)
                    pullDragPx += consumedY
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (state.config.pullToRefreshEnabled && !state.isRefreshing &&
                    source == NestedScrollSource.Drag && available.y > 0f
                ) {
                    pullDragPx = (pullDragPx + available.y * 0.55f).coerceAtMost(pullThresholdPx * 1.45f)
                    val step = ((pullDragPx / pullThresholdPx) * 3).toInt()
                    if (step != lastHapticStep && step > 0) {
                        lastHapticStep = step
                        viewModel.triggerHapticTick(0.35f + step * 0.2f)
                        viewModel.playGlassSound(MailViewModel.GlassSoundType.PULL_TICK)
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (state.config.pullToRefreshEnabled && pullDragPx >= pullThresholdPx && !state.isRefreshing) {
                    viewModel.triggerHapticTick(0.95f)
                    viewModel.refreshCurrentFolder(silent = false)
                }
                pullDragPx = 0f
                lastHapticStep = 0
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF091122),
                        Color(0xFF060A13),
                        Color(0xFF04070E)
                    )
                )
            )
            .nestedScroll(nestedScrollConnection)
    ) {
        val selectedMsg = state.selectedMessage
        if (selectedMsg != null) {
            EmailReaderScreen(
                message = selectedMsg,
                renderedHtml = remember(selectedMsg.uid, selectedMsg.htmlBody) {
                    viewModel.buildRenderableHtml(selectedMsg)
                },
                showPlainText = state.showPlainTextInReader,
                onBack = { viewModel.closeReader() },
                onTogglePlainText = { viewModel.togglePlainTextReader() },
                onToggleStar = { viewModel.toggleStar(selectedMsg) },
                onReply = { viewModel.openComposer(selectedMsg) },
                onCopyKeyInfo = { viewModel.copyKeyInfoToClipboard(it) },
                onUnsubscribe = {
                    viewModel.unsubscribeFromMessage(selectedMsg) { mailto ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(mailto)))
                        }
                    }
                },
                onMarkNotSpam = { viewModel.markNotSpam(selectedMsg) }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                NuvioTopBar(
                    state = state,
                    onTapUserPill = { viewModel.openStudio(initialTab = 0) },
                    onSwipeCycleAccount = { dir -> viewModel.cycleAccount(dir) },
                    onManualRefresh = { viewModel.refreshCurrentFolder(silent = false) },
                    onToggleSearch = { viewModel.toggleSearchExpanded() },
                    onOpenStudio = { viewModel.openStudio(initialTab = 1) }
                )

                state.statusBannerMessage?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GlassCyanRim.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, GlassCyanRim.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .clickable { viewModel.dismissBanner() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(banner, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (state.config.searchPlacement == SearchPlacement.TOP || state.isSearchExpanded) {
                    GlassSearchInput(
                        query = state.searchQuery,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                // Pill-Rounded Filter Chips (CircleShape matching v0.12)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.config.enabledFilterChips) { chip ->
                        val isSelected = state.activeFilter == chip
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setActiveFilter(chip) },
                            label = {
                                Text(
                                    text = chip.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = CircleShape,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = Color.White.copy(alpha = 0.24f),
                                selectedBorderColor = GlassCyanRim,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.2.dp
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0x331E293B),
                                labelColor = Color.White.copy(alpha = 0.85f),
                                selectedContainerColor = GlassCyanRim.copy(alpha = 0.28f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                if (state.config.pullToRefreshEnabled) {
                    PullToRefreshGlassBanner(
                        pullOffsetPx = pullDragPx,
                        thresholdPx = pullThresholdPx,
                        isRefreshing = state.isRefreshing
                    )
                }

                val visibleMessages = remember(
                    state.messages,
                    state.activeFolder,
                    state.activeFilter,
                    state.searchQuery
                ) {
                    viewModel.getFilteredMessages()
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 126.dp, top = 4.dp)
                ) {
                    if (state.activeFolder == MailFolder.INBOX && state.catchUpMessages.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(
                                    text = "Catch Up",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(state.catchUpMessages, key = { "catchup_${it.uid}" }) { msg ->
                                        val logoBmp = remember(msg.logoLocalPath) {
                                            viewModel.loadCachedLogoBitmap(msg.logoLocalPath)
                                        }
                                        CatchUpPortraitCard(
                                            message = msg,
                                            reflectLogoGlow = state.config.reflectLogoColorGlow,
                                            logoBitmap = logoBmp,
                                            onOpen = { viewModel.openMessage(msg) },
                                            onCopyKeyInfo = { viewModel.copyKeyInfoToClipboard(it) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.accounts.isEmpty()) {
                        item {
                            EmptyNoAccountCard(onOpenStudio = { viewModel.openStudio(initialTab = 0) })
                        }
                    } else if (visibleMessages.isEmpty() && !state.isRefreshing) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No messages in ${state.activeFolder.displayName}",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        items(visibleMessages, key = { "${it.accountId}_${it.uid}" }) { msg ->
                            val logoBmp = remember(msg.logoLocalPath) {
                                viewModel.loadCachedLogoBitmap(msg.logoLocalPath)
                            }
                            EmailGlassCard(
                                message = msg,
                                reflectLogoGlow = state.config.reflectLogoColorGlow,
                                logoBitmap = logoBmp,
                                onOpen = { viewModel.openMessage(msg) },
                                onToggleStar = { viewModel.toggleStar(msg) },
                                onCopyKeyInfo = { viewModel.copyKeyInfoToClipboard(it) },
                                onUnsubscribe = {
                                    viewModel.unsubscribeFromMessage(msg) { mailto ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(mailto)))
                                        }
                                    }
                                },
                                onMarkNotSpam = { viewModel.markNotSpam(msg) }
                            )
                        }

                        if (state.hasMoreOlderEmails) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.loadOlderEmails() },
                                        enabled = !state.isLoadingOlder,
                                        border = BorderStroke(1.dp, GlassCyanRim.copy(alpha = 0.6f)),
                                        shape = CircleShape
                                    ) {
                                        if (state.isLoadingOlder) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = GlassCyanRim
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = if (state.isLoadingOlder) "Loading older emails…" else "Load older emails",
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-Width Nuvio Refractive Liquid Glass Dock + Compose FAB (v0.12 Geometry)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.config.searchPlacement == SearchPlacement.BOTTOM) {
                    GlassSearchInput(
                        query = state.searchQuery,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FloatingLiquidPillBar(
                        visible = isBottomPillVisible || !state.config.autoHideBottomPill,
                        folders = state.config.enabledPillFolders,
                        activeFolder = state.activeFolder,
                        labelMode = state.config.pillLabelMode,
                        chromaticDispersion = state.config.chromaticDispersion,
                        onSelectFolder = { viewModel.selectFolder(it) },
                        modifier = Modifier.weight(1f)
                    )

                    FloatingActionButton(
                        onClick = { viewModel.openComposer(null) },
                        containerColor = GlassCyanRim,
                        contentColor = Color.Black,
                        shape = CircleShape,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Compose",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        if (state.isStudioOpen) {
            LiquidGlassStudioSheet(
                state = state,
                onDismiss = { viewModel.closeStudio() },
                onSelectAccount = { viewModel.selectAccount(it) },
                onSaveAccount = { viewModel.addOrUpdateAccount(it) },
                onUpdateConfig = { viewModel.updateConfig(it) }
            )
        }

        if (state.isComposerOpen) {
            ComposeEmailSheet(
                replyTarget = state.replyTarget,
                onDismiss = { viewModel.closeComposer() },
                onSend = { to, subj, body -> viewModel.sendEmail(to, subj, body) }
            )
        }
    }
}

@Composable
private fun NuvioTopBar(
    state: MailUiState,
    onTapUserPill: () -> Unit,
    onSwipeCycleAccount: (Int) -> Unit,
    onManualRefresh: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenStudio: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.config.topBarAlignment == TopBarAlignment.CENTER || state.config.topBarAlignment == TopBarAlignment.RIGHT) {
            Spacer(Modifier.weight(1f))
        }

        UserIdentityGlassPill(
            account = state.activeAccount,
            style = state.config.userPillStyle,
            onTapOpenStudio = onTapUserPill,
            onSwipeCycleAccount = onSwipeCycleAccount
        )

        if (state.config.topBarAlignment == TopBarAlignment.LEFT || state.config.topBarAlignment == TopBarAlignment.CENTER) {
            Spacer(Modifier.weight(1f))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.config.searchPlacement == SearchPlacement.CORNER_ICON) {
                IconButton(onClick = onToggleSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color.White)
                }
            }
            if (state.config.showManualRefreshIcon) {
                IconButton(onClick = onManualRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = GlassCyanRim)
                }
            }
            IconButton(onClick = onOpenStudio) {
                Icon(Icons.Rounded.Tune, contentDescription = "Liquid Glass Studio", tint = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun GlassSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search mail, codes, tracking…", fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GlassCyanRim) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White)
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun EmptyNoAccountCard(onOpenStudio: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xCC0F172A))
            .border(1.dp, GlassCyanRim.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Welcome to NuvioMail", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(
                "Connect an IMAP/SMTP account in Liquid Glass Studio to sync your inbox with refractive glass visuals.",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp
            )
            Button(
                onClick = onOpenStudio,
                colors = ButtonDefaults.buttonColors(containerColor = GlassCyanRim, contentColor = Color.Black),
                shape = CircleShape
            ) {
                Text("Open Liquid Glass Studio", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EmailReaderScreen(
    message: EmailMessage,
    renderedHtml: String,
    showPlainText: Boolean,
    onBack: () -> Unit,
    onTogglePlainText: () -> Unit,
    onToggleStar: () -> Unit,
    onReply: () -> Unit,
    onCopyKeyInfo: (ExtractedKeyInfo) -> Unit,
    onUnsubscribe: () -> Unit,
    onMarkNotSpam: () -> Unit
) {
    val glowColor = if (message.isSuspectedSpam) {
        DangerRedGlow
    } else {
        parseSafeColor(message.brandColorHex, GlassCyanRim)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.clickable { onTogglePlainText() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (showPlainText) Icons.Rounded.Code else Icons.Rounded.Subject,
                            contentDescription = "Toggle HTML / Plain Text",
                            tint = GlassCyanRim,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (showPlainText) "HTML View" else "Plain Text",
                            color = Color.White,
                            fontSize = 11.sp
                        )
                    }
                }

                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (message.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Star",
                        tint = if (message.isStarred) Color(0xFFFACC15) else Color.White
                    )
                }

                IconButton(onClick = onReply) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "Reply", tint = GlassCyanRim)
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Text(
                text = message.subject,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${message.senderName} <${message.senderEmail}>",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (message.hasUnsubscribe) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.clickable { onUnsubscribe() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Unsubscribe, contentDescription = null, tint = GlassCyanRim, modifier = Modifier.size(14.dp))
                            Text("Unsubscribe", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        if (message.isSuspectedSpam) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DangerRedGlow.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, DangerRedGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Suspected Spam", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            message.spamReasons.joinToString(" • ").ifBlank { "Flagged by security heuristics" },
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                    Button(
                        onClick = onMarkNotSpam,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        shape = CircleShape
                    ) {
                        Text("Not Spam", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (message.keyInfoList.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = glowColor.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, glowColor.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Extracted Key Info",
                        color = glowColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    message.keyInfoList.forEach { info ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(info.label, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                Text(info.value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                info.secondaryValue?.let { sub ->
                                    Text(sub, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                }
                            }
                            Button(
                                onClick = { onCopyKeyInfo(info) },
                                colors = ButtonDefaults.buttonColors(containerColor = glowColor, contentColor = Color.Black),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (showPlainText) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = message.plainBody,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }
        } else {
            RichHtmlEmailWebView(
                renderedHtml = renderedHtml,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposeEmailSheet(
    replyTarget: EmailMessage?,
    onDismiss: () -> Unit,
    onSend: (String, String, String) -> Unit
) {
    var to by remember(replyTarget) { mutableStateOf(replyTarget?.senderEmail.orEmpty()) }
    var subject by remember(replyTarget) {
        mutableStateOf(
            if (replyTarget != null) "Re: ${replyTarget.subject.removePrefix("Re: ")}" else ""
        )
    }
    var body by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF50B1120),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (replyTarget != null) "Reply to ${replyTarget.senderName}" else "New Message",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            OutlinedTextField(
                value = to,
                onValueChange = { to = it },
                label = { Text("To") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Message") },
                minLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { if (to.isNotBlank()) onSend(to.trim(), subject, body) },
                colors = ButtonDefaults.buttonColors(containerColor = GlassCyanRim, contentColor = Color.Black),
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Send Email", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
