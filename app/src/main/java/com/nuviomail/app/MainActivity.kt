package com.nuviomail.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.AllInbox
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pin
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
    var isSubcategorySheetOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.config.pullToRefreshEnabled) {
        if (!state.config.pullToRefreshEnabled) {
            pullDragPx = 0f
            lastHapticStep = 0
        }
    }

    // Ambient Logo Glow Color derived from selected message, latest unread brand message, or active account accent
    val targetAmbientColor = remember(
        state.selectedMessage,
        state.messages,
        state.activeAccount,
        state.config.reflectLogoColorGlow,
        state.config.ambientHeaderGlow
    ) {
        if (!state.config.reflectLogoColorGlow && !state.config.ambientHeaderGlow) {
            GlassCyanRim
        } else {
            val activeMsgHex = state.selectedMessage?.brandColorHex
                ?: state.messages.firstOrNull { !it.isRead && !it.brandColorHex.isNullOrBlank() }?.brandColorHex
                ?: state.messages.firstOrNull { !it.brandColorHex.isNullOrBlank() }?.brandColorHex
                ?: state.activeAccount?.accentColorHex
            parseSafeColor(activeMsgHex, GlassCyanRim)
        }
    }

    val animatedAmbientColor by animateColorAsState(
        targetValue = targetAmbientColor,
        animationSpec = tween(durationMillis = 550),
        label = "ambientLogoGlow"
    )

    val ambientLogoBitmap: Bitmap? = remember(
        state.selectedMessage?.logoLocalPath,
        state.messages.firstOrNull()?.logoLocalPath
    ) {
        val path = state.selectedMessage?.logoLocalPath
            ?: state.messages.firstOrNull { !it.isRead && !it.logoLocalPath.isNullOrBlank() }?.logoLocalPath
        viewModel.loadCachedLogoBitmap(path)
    }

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
                    if (pullDragPx <= 0f) {
                        pullDragPx = 0f
                        lastHapticStep = 0
                    }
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
                    return Offset(0f, available.y * 0.55f)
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
        // Ambient Brand Logo Aura & Radial Chromatic Glow Layer
        if (state.config.ambientHeaderGlow || state.config.reflectLogoColorGlow) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                animatedAmbientColor.copy(alpha = 0.24f),
                                animatedAmbientColor.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(380f, 90f),
                            radius = 780f
                        )
                    )
            )

            ambientLogoBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    alpha = 0.14f,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 12.dp, end = 24.dp)
                        .size(110.dp)
                        .blur(18.dp)
                )
            }
        }

        val selectedMsg = state.selectedMessage
        if (selectedMsg != null) {
            EmailReaderScreen(
                message = selectedMsg,
                renderedHtml = remember(selectedMsg.uid, selectedMsg.htmlBody) {
                    viewModel.buildRenderableHtml(selectedMsg)
                },
                showPlainText = state.showPlainTextInReader,
                ambientLogoBitmap = remember(selectedMsg.logoLocalPath) {
                    viewModel.loadCachedLogoBitmap(selectedMsg.logoLocalPath)
                },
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
                    ambientAccent = animatedAmbientColor,
                    onTapUserPill = { viewModel.openStudio(initialTab = 0) },
                    onSwipeCycleAccount = { dir -> viewModel.cycleAccount(dir) },
                    onManualRefresh = { viewModel.refreshCurrentFolder(silent = false) },
                    onToggleSearch = { viewModel.toggleSearchExpanded() },
                    onOpenStudio = { viewModel.openStudio(initialTab = 1) }
                )

                state.statusBannerMessage?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = animatedAmbientColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, animatedAmbientColor.copy(alpha = 0.5f)),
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
                        accentColor = animatedAmbientColor,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                // Pill-Rounded Filter Chips + Quick Subcategories Drawer Trigger
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.config.pullUpSubcategoriesEnabled) {
                        item(key = "subcategories_pill_trigger") {
                            FilterChip(
                                selected = state.activeFilter != FilterChipType.ALL,
                                onClick = {
                                    viewModel.triggerHapticTick(0.45f)
                                    isSubcategorySheetOpen = true
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Subcategories",
                                        tint = animatedAmbientColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (state.activeFilter == FilterChipType.ALL) "Categories" else state.activeFilter.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                shape = CircleShape,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = true,
                                    borderColor = animatedAmbientColor.copy(alpha = 0.55f),
                                    selectedBorderColor = animatedAmbientColor,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.2.dp
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = animatedAmbientColor.copy(alpha = 0.16f),
                                    labelColor = Color.White,
                                    selectedContainerColor = animatedAmbientColor.copy(alpha = 0.28f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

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
                                selectedBorderColor = animatedAmbientColor,
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.2.dp
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0x331E293B),
                                labelColor = Color.White.copy(alpha = 0.85f),
                                selectedContainerColor = animatedAmbientColor.copy(alpha = 0.28f),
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
                    contentPadding = PaddingValues(bottom = 134.dp, top = 4.dp)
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
                                    items(
                                        state.catchUpMessages,
                                        key = { "catchup_${it.accountId}_${it.folder.name}_${it.uid}" }
                                    ) { msg ->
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
                        items(visibleMessages, key = { "${it.accountId}_${it.folder.name}_${it.uid}" }) { msg ->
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
                                        border = BorderStroke(1.dp, animatedAmbientColor.copy(alpha = 0.6f)),
                                        shape = CircleShape
                                    ) {
                                        if (state.isLoadingOlder) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = animatedAmbientColor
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

            // Full-Width Nuvio Refractive Liquid Glass Dock + Pull-Up Subcategories Gesture + Compose FAB
            var dockDragAccum by remember { mutableFloatStateOf(0f) }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp)
                    .pointerInput(state.config.pullUpSubcategoriesEnabled) {
                        if (state.config.pullUpSubcategoriesEnabled) {
                            detectVerticalDragGestures(
                                onDragStart = { dockDragAccum = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dockDragAccum += dragAmount
                                    if (dockDragAccum < -42f && !isSubcategorySheetOpen) {
                                        dockDragAccum = 0f
                                        viewModel.triggerHapticTick(0.65f)
                                        isSubcategorySheetOpen = true
                                    }
                                }
                            )
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.config.pullUpSubcategoriesEnabled && (isBottomPillVisible || !state.config.autoHideBottomPill)) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x990F172A),
                        border = BorderStroke(1.dp, animatedAmbientColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .padding(bottom = 6.dp)
                            .clickable {
                                viewModel.triggerHapticTick(0.5f)
                                isSubcategorySheetOpen = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(animatedAmbientColor.copy(alpha = 0.85f))
                            )
                            Text(
                                text = if (state.activeFilter == FilterChipType.ALL) "Subcategories" else state.activeFilter.label,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (state.config.searchPlacement == SearchPlacement.BOTTOM) {
                    GlassSearchInput(
                        query = state.searchQuery,
                        accentColor = animatedAmbientColor,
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
                        onSelectFolder = {
                            if (it == state.activeFolder && state.config.pullUpSubcategoriesEnabled) {
                                viewModel.triggerHapticTick(0.5f)
                                isSubcategorySheetOpen = true
                            } else {
                                viewModel.selectFolder(it)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    FloatingActionButton(
                        onClick = { viewModel.openComposer(null) },
                        containerColor = animatedAmbientColor,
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

        if (isSubcategorySheetOpen) {
            SubcategoriesPullUpSheet(
                messages = state.messages,
                activeFilter = state.activeFilter,
                activeFolder = state.activeFolder,
                categoryRules = state.config.categoryRules,
                accentColor = animatedAmbientColor,
                onDismiss = { isSubcategorySheetOpen = false },
                onSelectFilter = { filter ->
                    viewModel.setActiveFilter(filter)
                    isSubcategorySheetOpen = false
                },
                onSelectRuleFolder = { targetFolder ->
                    viewModel.selectFolder(targetFolder)
                    isSubcategorySheetOpen = false
                },
                onManageRules = {
                    isSubcategorySheetOpen = false
                    viewModel.openStudio(initialTab = 2)
                }
            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubcategoriesPullUpSheet(
    messages: List<EmailMessage>,
    activeFilter: FilterChipType,
    activeFolder: MailFolder,
    categoryRules: List<CategoryRedirectRule>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelectFilter: (FilterChipType) -> Unit,
    onSelectRuleFolder: (MailFolder) -> Unit,
    onManageRules: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    data class SubcategoryCardItem(
        val filter: FilterChipType,
        val title: String,
        val subtitle: String,
        val count: Int,
        val icon: ImageVector,
        val tint: Color
    )

    val subcategoryItems = remember(messages) {
        listOf(
            SubcategoryCardItem(
                filter = FilterChipType.ALL,
                title = "All Mail",
                subtitle = "Everything in folder",
                count = messages.size,
                icon = Icons.Rounded.AllInbox,
                tint = GlassCyanRim
            ),
            SubcategoryCardItem(
                filter = FilterChipType.UNREAD,
                title = "Unread",
                subtitle = "Needs attention",
                count = messages.count { !it.isRead },
                icon = Icons.Rounded.MarkEmailUnread,
                tint = Color(0xFF38BDF8)
            ),
            SubcategoryCardItem(
                filter = FilterChipType.VERIFICATION,
                title = "2FA & Codes",
                subtitle = "OTPs & security pins",
                count = messages.count { msg -> msg.keyInfoList.any { it.type == KeyInfoType.VERIFICATION_CODE } },
                icon = Icons.Rounded.Pin,
                tint = Color(0xFFA78BFA)
            ),
            SubcategoryCardItem(
                filter = FilterChipType.PARCELS,
                title = "Parcels",
                subtitle = "Tracking & deliveries",
                count = messages.count { msg -> msg.keyInfoList.any { it.type == KeyInfoType.PARCEL_TRACKING } },
                icon = Icons.Rounded.LocalShipping,
                tint = Color(0xFF34D399)
            ),
            SubcategoryCardItem(
                filter = FilterChipType.PAYMENTS,
                title = "Payments",
                subtitle = "Receipts & invoices",
                count = messages.count { msg -> msg.keyInfoList.any { it.type == KeyInfoType.PAYMENT_AMOUNT } },
                icon = Icons.Rounded.Payments,
                tint = Color(0xFFFBBF24)
            ),
            SubcategoryCardItem(
                filter = FilterChipType.BOOKINGS,
                title = "Bookings",
                subtitle = "Tickets & reservations",
                count = messages.count { msg -> msg.keyInfoList.any { it.type == KeyInfoType.BOOKING } },
                icon = Icons.Rounded.EventAvailable,
                tint = Color(0xFFF472B6)
            ),
            SubcategoryCardItem(
                filter = FilterChipType.STARRED,
                title = "Starred",
                subtitle = "Pinned messages",
                count = messages.count { it.isStarred },
                icon = Icons.Rounded.Star,
                tint = Color(0xFFFACC15)
            ),
            SubcategoryCardItem(
                filter = FilterChipType.ATTACHMENTS,
                title = "Files",
                subtitle = "With attachments",
                count = messages.count { it.attachments.isNotEmpty() },
                icon = Icons.Rounded.AttachFile,
                tint = Color(0xFF60A5FA)
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF50A101E),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${activeFolder.displayName} Subcategories",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Filter smart categories or jump to custom routing rules",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
                OutlinedButton(
                    onClick = onManageRules,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Rules", color = Color.White, fontSize = 12.sp)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(290.dp)
            ) {
                items(subcategoryItems, key = { it.filter.name }) { item ->
                    val isSelected = activeFilter == item.filter
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) item.tint.copy(alpha = 0.24f) else Color(0x661E293B),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) item.tint else Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectFilter(item.filter) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(item.tint.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = item.tint,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = item.count.toString(),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (categoryRules.any { it.enabled }) {
                Text(
                    text = "Custom Category Rules",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.8f)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categoryRules.filter { it.enabled }, key = { it.id }) { rule ->
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                            modifier = Modifier.clickable { onSelectRuleFolder(rule.targetFolder) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderSpecial,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${rule.name} → ${rule.targetFolder.displayName}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun NuvioTopBar(
    state: MailUiState,
    ambientAccent: Color,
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
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = ambientAccent)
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
    accentColor: Color = GlassCyanRim,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search mail, codes, tracking…", fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = accentColor) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White)
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = accentColor,
            focusedContainerColor = Color(0x660F172A),
            unfocusedContainerColor = Color(0x4D0F172A),
            focusedBorderColor = accentColor.copy(alpha = 0.8f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.22f)
        ),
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
    ambientLogoBitmap: Bitmap?,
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Ambient brand logo watermark & chromatic glow in reader header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            glowColor.copy(alpha = 0.22f),
                            glowColor.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )

        ambientLogoBitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alpha = 0.16f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = 20.dp)
                    .size(92.dp)
                    .blur(12.dp)
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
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
                                tint = glowColor,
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
                        Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "Reply", tint = glowColor)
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
                                Icon(Icons.Rounded.Unsubscribe, contentDescription = null, tint = glowColor, modifier = Modifier.size(14.dp))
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
