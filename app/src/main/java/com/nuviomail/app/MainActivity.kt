package com.nuviomail.app

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.content.ContextWrapper
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class AppScreenState {
    INBOX, READER, COMPOSE, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            NuvioMailApp()
        }
    }
}

@Composable
fun NuvioMailApp(vm: MailViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val config = state.customization
    val effectiveAccentHex = state.effectiveAccentHex
    val accent = Color(effectiveAccentHex)
    val bgColor = if (config.amoledBlack) NuvioTokens.BgAmoled else NuvioTokens.BgDeep
    val context = LocalContext.current
    val lifecycleOwner = remember(context) {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is LifecycleOwner) break
            ctx = ctx.baseContext
        }
        ctx as? LifecycleOwner
    }

    DisposableEffect(lifecycleOwner) {
        val owner = lifecycleOwner
        if (owner == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    vm.onAppResumed()
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
    }

    BackHandler(
        enabled = state.showAddAccountDialog ||
            state.showAccountModal ||
            state.selectedMessage != null ||
            state.showComposeSheet ||
            state.showSettingsSheet ||
            state.searchQuery.isNotEmpty() ||
            state.currentSubBox != InboxSubBox.ALL ||
            state.currentFolder != MailFolder.INBOX
    ) {
        when {
            state.showAddAccountDialog -> vm.toggleAddAccountDialog(false)
            state.showAccountModal -> vm.toggleAccountModal(false)
            state.selectedMessage != null -> vm.closeMessage()
            state.showComposeSheet -> vm.closeCompose()
            state.showSettingsSheet -> vm.toggleSettingsSheet(false)
            state.searchQuery.isNotEmpty() -> vm.updateSearch("")
            state.currentSubBox != InboxSubBox.ALL -> vm.selectSubBox(InboxSubBox.ALL)
            state.currentFolder != MailFolder.INBOX -> vm.selectFolder(MailFolder.INBOX)
        }
    }

    val colorScheme = darkColorScheme(
        primary = accent,
        background = bgColor,
        surface = NuvioTokens.GlassBase,
        onPrimary = Color(0xFF041019),
        onBackground = NuvioTokens.TextPrimary,
        onSurface = NuvioTokens.TextPrimary
    )

    val currentScreen = when {
        state.selectedMessage != null -> AppScreenState.READER
        state.showComposeSheet -> AppScreenState.COMPOSE
        state.showSettingsSheet -> AppScreenState.SETTINGS
        else -> AppScreenState.INBOX
    }

    MaterialTheme(colorScheme = colorScheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NuvioTokens.BgDeep)
        ) {
            // Dynamic Background Layer (Ambient, Custom Gradient, Monet, or Online Wallpaper)
            if (config.amoledBlack) {
                Box(Modifier.fillMaxSize().background(Color.Black))
            } else {
                when (config.backgroundMode) {
                    BackgroundMode.AMBIENT -> {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(accent.copy(alpha = 0.14f), NuvioTokens.BgDeep),
                                        radius = 1200f
                                    )
                                )
                        )
                    }
                    BackgroundMode.GRADIENT -> {
                        val preset = NuvioTokens.GradientPresets.firstOrNull { it.id == config.gradientPresetId }
                            ?: NuvioTokens.GradientPresets.first()
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(colors = preset.colors.map { Color(it) })
                                )
                        )
                    }
                    BackgroundMode.MONET -> {
                        val baseCol = Color(state.monetBackgroundHex ?: 0xFF0F2936)
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            baseCol.copy(alpha = 0.72f),
                                            accent.copy(alpha = 0.25f),
                                            NuvioTokens.BgDeep
                                        )
                                    )
                                )
                        )
                    }
                    BackgroundMode.ONLINE_IMAGE -> {
                        val bmp = state.onlineWallpaperBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = config.backgroundDimAlpha))
                            )
                        } else {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(accent.copy(alpha = 0.14f), NuvioTokens.BgDeep),
                                            radius = 1200f
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        when (targetState) {
                            AppScreenState.READER -> {
                                (slideInHorizontally { it / 3 } + fadeIn(tween(240))) togetherWith
                                    (slideOutHorizontally { -it / 4 } + fadeOut(tween(180)))
                            }
                            AppScreenState.COMPOSE, AppScreenState.SETTINGS -> {
                                (slideInVertically { it / 4 } + fadeIn(tween(240))) togetherWith
                                    (fadeOut(tween(180)))
                            }
                            AppScreenState.INBOX -> {
                                (scaleIn(initialScale = 0.96f, animationSpec = tween(220)) + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally { it / 3 } + fadeOut(tween(180)))
                            }
                        }
                    },
                    label = "screenTransition"
                ) { screen ->
                    when (screen) {
                        AppScreenState.READER -> {
                            state.selectedMessage?.let { msg ->
                                EmailReaderScreen(
                                    message = msg,
                                    isLoadingBody = state.isLoadingBody,
                                    brandBitmap = state.brandLogos[msg.senderDomain],
                                    customization = config,
                                    effectiveAccentHex = effectiveAccentHex,
                                    onBack = { vm.closeMessage() },
                                    onReply = {
                                        vm.closeMessage()
                                        vm.openCompose(
                                            to = msg.senderEmail,
                                            subject = if (msg.subject.startsWith("Re:", true)) msg.subject else "Re: ${msg.subject}",
                                            body = "\n\n--- On ${msg.dateFormatted}, ${msg.senderName} wrote: ---\n${msg.bodyText}"
                                        )
                                    },
                                    onDelete = {
                                        vm.closeMessage()
                                        vm.triggerSwipeAction(msg, SwipeAction.DELETE)
                                    }
                                )
                            }
                        }
                        AppScreenState.COMPOSE -> {
                            ComposeScreen(
                                state = state,
                                effectiveAccentHex = effectiveAccentHex,
                                onClose = { vm.closeCompose() },
                                onUpdate = { to, sub, body -> vm.updateCompose(to, sub, body) },
                                onSend = { vm.sendEmail() }
                            )
                        }
                        AppScreenState.SETTINGS -> {
                            CustomizationSettingsScreen(
                                customization = config,
                                effectiveAccentHex = effectiveAccentHex,
                                activeAccount = state.activeAccount,
                                onUpdateDisplayName = { vm.updateActiveAccountName(it) },
                                onUpdate = { vm.updateCustomization(it) },
                                onClose = { vm.toggleSettingsSheet(false) }
                            )
                        }
                        AppScreenState.INBOX -> {
                            InboxMainScreen(state = state, vm = vm)
                        }
                    }
                }

                if (state.showAccountModal) {
                    AccountSwitcherDialog(
                        accounts = state.accounts,
                        activeIndex = state.activeAccountIndex,
                        accent = accent,
                        onSelect = { vm.switchAccount(it) },
                        onAddAccount = {
                            vm.toggleAccountModal(false)
                            vm.toggleAddAccountDialog(true)
                        },
                        onRemoveAccount = { vm.removeAccount(it) },
                        onDismiss = { vm.toggleAccountModal(false) }
                    )
                }

                if (state.showAddAccountDialog) {
                    AddAccountDialog(
                        accent = accent,
                        isLoading = state.isLoading,
                        onSave = { acc, cb -> vm.addAccount(acc, cb) },
                        onDismiss = { vm.toggleAddAccountDialog(false) }
                    )
                }

                AnimatedVisibility(
                    visible = state.statusToast != null,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 68.dp)
                ) {
                    state.statusToast?.let { msg ->
                        LaunchedEffect(msg) {
                            delay(2000)
                            vm.clearToast()
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NuvioTokens.GlassElevated.copy(alpha = 0.95f))
                                .border(1.dp, accent.copy(alpha = 0.6f), CircleShape)
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(msg, color = NuvioTokens.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InboxMainScreen(state: MailUiState, vm: MailViewModel) {
    val config = state.customization
    val effectiveAccentHex = state.effectiveAccentHex
    val accent = Color(effectiveAccentHex)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                UserIdentityPill(
                    account = state.activeAccount,
                    customization = config,
                    effectiveAccentHex = effectiveAccentHex,
                    onTap = { vm.toggleAccountModal(true) },
                    onSwipeCycle = { delta -> vm.cycleAccount(delta) }
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.isBackgroundSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                    }

                    IconButton(
                        onClick = { vm.refreshInbox() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(NuvioTokens.GlassElevated.copy(alpha = config.headerOpacity))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Sync",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { vm.toggleSettingsSheet(true) },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(NuvioTokens.GlassElevated.copy(alpha = config.headerOpacity))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Glass Settings",
                            tint = NuvioTokens.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Search Pill
            LiquidGlassCard(
                customization = config,
                effectiveAccentHex = effectiveAccentHex,
                opacityOverride = config.headerOpacity,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = NuvioTokens.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { vm.updateSearch(it) },
                        placeholder = {
                            val scopeLabel = if (state.currentFolder == MailFolder.INBOX && state.currentSubBox != InboxSubBox.ALL) {
                                state.currentSubBox.label.lowercase()
                            } else {
                                state.currentFolder.label.lowercase()
                            }
                            Text(
                                text = "Search $scopeLabel...",
                                color = NuvioTokens.TextMuted,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = NuvioTokens.TextPrimary,
                            unfocusedTextColor = NuvioTokens.TextPrimary,
                            cursorColor = accent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { vm.updateSearch("") }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, "Clear", tint = NuvioTokens.TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Filter Chips Row
            if (state.accounts.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(InboxFilter.entries) { filter ->
                        val selected = state.activeFilter == filter
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) accent
                                    else NuvioTokens.GlassElevated.copy(alpha = config.headerOpacity)
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color.White.copy(alpha = 0.45f) else NuvioTokens.BorderSubtle,
                                    CircleShape
                                )
                                .clickable { vm.setFilter(filter) }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = filter.label,
                                color = if (selected) Color(0xFF04121C) else NuvioTokens.TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.errorBanner != null, enter = fadeIn(), exit = fadeOut()) {
                state.errorBanner?.let { err ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = err,
                            color = NuvioTokens.Danger,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { vm.refreshInbox() }) {
                            Text("Retry", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (state.accounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        customization = config,
                        effectiveAccentHex = effectiveAccentHex,
                        isHighlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MarkEmailUnread,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                "Welcome to GlassMail",
                                color = NuvioTokens.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                            Text(
                                "Connect Gmail, Outlook, iCloud, or any custom IMAP account using an App Password.",
                                color = NuvioTokens.TextSecondary,
                                fontSize = 13.sp
                            )
                            Button(
                                onClick = { vm.toggleAddAccountDialog(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                shape = CircleShape
                            ) {
                                Text("Add Email Account", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (state.isLoading && state.messages.isEmpty()) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(config.density.spacingDp.dp)
                ) {
                    items(6) { ShimmerEmailSkeleton(config) }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(config.density.spacingDp.dp)
                ) {
                    if (state.currentFolder == MailFolder.INBOX && state.currentSubBox == InboxSubBox.ALL && state.searchQuery.isBlank()) {
                        item(key = "quick_catch_up") {
                            QuickCatchUpCarousel(
                                messages = state.quickCatchUpMessages,
                                brandLogos = state.brandLogos,
                                customization = config,
                                effectiveAccentHex = effectiveAccentHex,
                                onOpenMessage = { vm.openMessage(it) }
                            )
                        }
                    }

                    if (state.feedItems.isEmpty()) {
                        item(key = "empty_feed") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 64.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No messages in ${state.currentFolder.label}",
                                    color = NuvioTokens.TextMuted,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        items(state.feedItems, key = { it.itemKey }) { feedItem ->
                            when (feedItem) {
                                is FeedListItem.PeriodDivider -> {
                                    PeriodDividerHeader(
                                        divider = feedItem,
                                        accent = accent,
                                        onToggle = { vm.togglePeriodCollapse(feedItem.key) }
                                    )
                                }
                                is FeedListItem.BundleCard -> {
                                    SenderBundleCard(
                                        bundle = feedItem.bundle,
                                        isExpanded = feedItem.isExpanded,
                                        brandBitmap = state.brandLogos[feedItem.bundle.senderDomain],
                                        customization = config,
                                        effectiveAccentHex = effectiveAccentHex,
                                        onToggleExpand = { vm.toggleBundleExpand(feedItem.bundle.bundleKey) }
                                    )
                                }
                                is FeedListItem.SingleMessageCard -> {
                                    Box(
                                        modifier = if (feedItem.isSubItem) Modifier.padding(start = 14.dp) else Modifier
                                    ) {
                                        SwipeableEmailCard(
                                            email = feedItem.message,
                                            brandBitmap = state.brandLogos[feedItem.message.senderDomain],
                                            customization = config,
                                            effectiveAccentHex = effectiveAccentHex,
                                            onClick = { vm.openMessage(feedItem.message) },
                                            onTriggerAction = { action ->
                                                vm.triggerSwipeAction(feedItem.message, action)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (state.hasMoreHistory) {
                            item(key = "load_more_history") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Button(
                                        onClick = { vm.loadMoreHistory() },
                                        enabled = !state.isLoadingMore,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NuvioTokens.GlassElevated.copy(alpha = 0.85f)
                                        ),
                                        shape = CircleShape
                                    ) {
                                        if (state.isLoadingMore) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = accent
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = if (state.isLoadingMore) "Loading older emails..." else "Load older emails",
                                            color = accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingLiquidPillBar(
            visibleFolders = config.visibleFolders,
            currentFolder = state.currentFolder,
            currentSubBox = state.currentSubBox,
            customization = config,
            effectiveAccentHex = effectiveAccentHex,
            onSelectFolder = { vm.selectFolder(it) },
            onSelectSubBox = { vm.selectSubBox(it) },
            onComposeClick = { vm.openCompose() },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

private fun swipeActionIcon(action: SwipeAction): ImageVector = when (action) {
    SwipeAction.NONE -> Icons.Rounded.Close
    SwipeAction.TOGGLE_READ -> Icons.Rounded.MarkEmailRead
    SwipeAction.STAR -> Icons.Rounded.Star
    SwipeAction.ARCHIVE -> Icons.Rounded.AllInbox
    SwipeAction.DELETE -> Icons.Rounded.DeleteOutline
    SwipeAction.SPAM -> Icons.Rounded.ReportGmailerrorred
}

@Composable
fun SwipeableEmailCard(
    email: EmailMessage,
    brandBitmap: Bitmap?,
    customization: UiCustomization,
    effectiveAccentHex: Long,
    onClick: () -> Unit,
    onTriggerAction: (SwipeAction) -> Unit
) {
    val accent = Color(effectiveAccentHex)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var offsetX by remember { mutableFloatStateOf(0f) }
    var isWarpingOut by remember { mutableStateOf(false) }
    var lastStageCrossed by remember { mutableIntStateOf(0) }

    val shortThreshold = 110f
    val longThreshold = 235f

    val activeSwipeAction: SwipeAction = when {
        offsetX >= longThreshold -> customization.swipeRightLongAction
        offsetX >= shortThreshold -> customization.swipeRightShortAction
        offsetX <= -longThreshold -> customization.swipeLeftLongAction
        offsetX <= -shortThreshold -> customization.swipeLeftShortAction
        else -> SwipeAction.NONE
    }

    val animatedOffsetX by animateFloatAsState(
        targetValue = if (isWarpingOut) 520f else offsetX,
        animationSpec = if (isWarpingOut) {
            tween(280, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
        },
        label = "cardSwipeOffset"
    )

    val warpScale by animateFloatAsState(
        targetValue = if (isWarpingOut) 0.14f else 1f,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "warpScale"
    )

    val warpRotation by animateFloatAsState(
        targetValue = if (isWarpingOut) 22f else (offsetX / 45f).coerceIn(-6f, 6f),
        animationSpec = tween(260),
        label = "warpRotation"
    )

    val warpTranslateY by animateFloatAsState(
        targetValue = if (isWarpingOut) 220f else 0f,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "warpY"
    )

    val warpAlpha by animateFloatAsState(
        targetValue = if (isWarpingOut) 0f else 1f,
        animationSpec = tween(250),
        label = "warpAlpha"
    )

    val shortSubject = remember(email.subject) {
        if (email.subject.length > 48) email.subject.take(45).trimEnd() + "…" else email.subject
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Coloured Swipe Reveal Pill Behind Card
        if (abs(offsetX) > 20f && activeSwipeAction != SwipeAction.NONE) {
            val actionColor = Color(activeSwipeAction.colorHex)
            val isRightSwipe = offsetX > 0f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = if (isRightSwipe) Arrangement.Start else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(actionColor.copy(alpha = 0.24f))
                        .border(1.2.dp, actionColor.copy(alpha = 0.8f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = swipeActionIcon(activeSwipeAction),
                        contentDescription = activeSwipeAction.label,
                        tint = actionColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = activeSwipeAction.label,
                        color = actionColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                .graphicsLayer {
                    scaleX = warpScale
                    scaleY = warpScale
                    rotationZ = warpRotation
                    translationY = warpTranslateY
                    alpha = warpAlpha
                }
                .pointerInput(email.uid, customization) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val chosen = activeSwipeAction
                            if (chosen != SwipeAction.NONE) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (chosen == SwipeAction.DELETE || chosen == SwipeAction.SPAM || chosen == SwipeAction.ARCHIVE) {
                                    isWarpingOut = true
                                    scope.launch {
                                        delay(260)
                                        onTriggerAction(chosen)
                                    }
                                } else {
                                    onTriggerAction(chosen)
                                }
                            }
                            offsetX = 0f
                            lastStageCrossed = 0
                        },
                        onDragCancel = {
                            offsetX = 0f
                            lastStageCrossed = 0
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            offsetX = (offsetX + dragAmount).coerceIn(-340f, 340f)
                            val stage = when {
                                abs(offsetX) >= longThreshold -> 2
                                abs(offsetX) >= shortThreshold -> 1
                                else -> 0
                            }
                            if (stage != lastStageCrossed) {
                                lastStageCrossed = stage
                                if (stage > 0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    )
                }
        ) {
            LiquidGlassCard(
                customization = customization,
                effectiveAccentHex = effectiveAccentHex,
                isHighlighted = !email.isRead,
                watermarkBitmap = brandBitmap,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 14.dp,
                            vertical = customization.density.verticalPaddingDp.dp
                        ),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (customization.showAvatars) {
                        SenderAvatarBadge(
                            senderName = email.senderName,
                            brandBitmap = brandBitmap,
                            isUnread = !email.isRead,
                            accent = accent
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (!email.isRead) {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                }
                                Text(
                                    text = email.senderName,
                                    color = if (!email.isRead) accent else NuvioTokens.TextSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (email.isStarred) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "Starred",
                                        tint = NuvioTokens.Warning,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = email.dateFormatted,
                                color = NuvioTokens.TextMuted,
                                fontSize = 11.sp
                            )
                        }

                        Text(
                            text = shortSubject,
                            color = if (!email.isRead) Color.White else NuvioTokens.TextPrimary.copy(alpha = 0.88f),
                            fontWeight = if (!email.isRead) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = email.snippet,
                            color = NuvioTokens.TextMuted.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            maxLines = customization.previewLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmailReaderScreen(
    message: EmailMessage,
    isLoadingBody: Boolean,
    brandBitmap: Bitmap?,
    customization: UiCustomization,
    effectiveAccentHex: Long,
    onBack: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(effectiveAccentHex)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = NuvioTokens.TextPrimary)
            }
            Row {
                IconButton(onClick = onReply) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, "Reply", tint = accent)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = NuvioTokens.Danger)
                }
            }
        }

        LiquidGlassCard(
            customization = customization,
            effectiveAccentHex = effectiveAccentHex,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = message.subject,
                    color = NuvioTokens.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        SenderAvatarBadge(
                            senderName = message.senderName,
                            brandBitmap = brandBitmap,
                            isUnread = false,
                            accent = accent,
                            sizeDp = 38
                        )
                        Column {
                            Text(message.senderName, color = accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(message.senderEmail, color = NuvioTokens.TextMuted, fontSize = 12.sp)
                        }
                    }
                    Text(message.dateFormatted, color = NuvioTokens.TextMuted, fontSize = 12.sp)
                }
                HorizontalDivider(color = NuvioTokens.BorderSubtle)
                if (isLoadingBody) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
                        Text("Loading full message...", color = NuvioTokens.TextMuted, fontSize = 12.sp)
                    }
                }
                Text(
                    text = message.bodyText,
                    color = NuvioTokens.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

@Composable
fun ComposeScreen(
    state: MailUiState,
    effectiveAccentHex: Long,
    onClose: () -> Unit,
    onUpdate: (String?, String?, String?) -> Unit,
    onSend: () -> Unit
) {
    val accent = Color(effectiveAccentHex)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, "Close", tint = NuvioTokens.TextPrimary)
            }
            Text("New Message", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Button(
                onClick = onSend,
                enabled = !state.isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = CircleShape
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Send", fontWeight = FontWeight.Bold)
            }
        }

        LiquidGlassCard(
            customization = state.customization,
            effectiveAccentHex = effectiveAccentHex,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "From: ${state.activeAccount?.displayName ?: "No account"}",
                    color = NuvioTokens.TextMuted,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = state.composeTo,
                    onValueChange = { onUpdate(it, null, null) },
                    label = { Text("To") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.composeSubject,
                    onValueChange = { onUpdate(null, it, null) },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.composeBody,
                    onValueChange = { onUpdate(null, null, it) },
                    label = { Text("Write your message...") },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun CustomizationSettingsScreen(
    customization: UiCustomization,
    effectiveAccentHex: Long,
    activeAccount: EmailAccount?,
    onUpdateDisplayName: (String) -> Unit,
    onUpdate: ((UiCustomization) -> UiCustomization) -> Unit,
    onClose: () -> Unit
) {
    val accent = Color(effectiveAccentHex)
    var nameInput by remember(activeAccount?.id) { mutableStateOf(activeAccount?.displayName ?: "") }
    var urlInput by remember(customization.onlineWallpaperUrl) { mutableStateOf(customization.onlineWallpaperUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Liquid Glass Studio", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Check, "Done", tint = accent)
            }
        }

        // Account Name
        if (activeAccount != null) {
            LiquidGlassCard(customization = customization, effectiveAccentHex = effectiveAccentHex, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Account Display Name", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.SemiBold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onUpdateDisplayName(nameInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = CircleShape
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Background Theme, Gradients, Monet & Online Wallpapers
        LiquidGlassCard(customization = customization, effectiveAccentHex = effectiveAccentHex, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Background & Wallpaper", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.SemiBold)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BackgroundMode.entries) { mode ->
                        FilterChip(
                            selected = customization.backgroundMode == mode,
                            onClick = { onUpdate { it.copy(backgroundMode = mode) } },
                            label = { Text(mode.label, fontSize = 12.sp) }
                        )
                    }
                }

                if (customization.backgroundMode == BackgroundMode.GRADIENT) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(NuvioTokens.GradientPresets) { preset ->
                            val selected = customization.gradientPresetId == preset.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    onUpdate { it.copy(gradientPresetId = preset.id) }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(preset.colors.map { Color(it) }))
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else NuvioTokens.BorderSubtle, CircleShape)
                                )
                                Text(preset.name, color = NuvioTokens.TextMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }

                if (customization.backgroundMode == BackgroundMode.ONLINE_IMAGE) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NuvioTokens.OnlineWallpapers) { wp ->
                            FilterChip(
                                selected = customization.onlineWallpaperUrl == wp.url,
                                onClick = {
                                    urlInput = wp.url
                                    onUpdate { it.copy(onlineWallpaperUrl = wp.url) }
                                },
                                label = { Text(wp.name, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("Image URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onUpdate { it.copy(onlineWallpaperUrl = urlInput.trim()) } },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = CircleShape
                        ) {
                            Text("Apply")
                        }
                    }
                    Text("Wallpaper Dimming: ${(customization.backgroundDimAlpha * 100).toInt()}%", color = NuvioTokens.TextSecondary, fontSize = 12.sp)
                    Slider(
                        value = customization.backgroundDimAlpha,
                        onValueChange = { v -> onUpdate { it.copy(backgroundDimAlpha = v) } },
                        valueRange = 0.15f..0.85f
                    )
                }

                if (customization.backgroundMode != BackgroundMode.MONET) {
                    Text("Accent Glow", color = NuvioTokens.TextSecondary, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NuvioTokens.AccentPresets.forEach { (_, hex) ->
                            val selected = customization.accentColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        if (selected) 3.dp else 1.dp,
                                        if (selected) Color.White else Color.Transparent,
                                        CircleShape
                                    )
                                    .clickable { onUpdate { it.copy(accentColorHex = hex) } }
                            )
                        }
                    }
                }
            }
        }

        // Sync Frequency & Inbox Organization
        LiquidGlassCard(customization = customization, effectiveAccentHex = effectiveAccentHex, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Auto-Sync Frequency", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SyncFrequency.entries) { freq ->
                        FilterChip(
                            selected = customization.syncFrequency == freq,
                            onClick = { onUpdate { it.copy(syncFrequency = freq) } },
                            label = { Text(freq.label, fontSize = 12.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Bundle Senders Per Day", color = NuvioTokens.TextPrimary)
                        Text("Group multiple emails from the same sender on the same day", color = NuvioTokens.TextMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = customization.bundleSendersPerDay,
                        onCheckedChange = { v -> onUpdate { it.copy(bundleSendersPerDay = v) } }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Quick Catch-Up Carousel", color = NuvioTokens.TextPrimary)
                        Text("Smart top carousel with brand logo backdrops", color = NuvioTokens.TextMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = customization.showQuickCatchUp,
                        onCheckedChange = { v -> onUpdate { it.copy(showQuickCatchUp = v) } }
                    )
                }

                if (customization.showQuickCatchUp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatchUpCardShape.entries.forEach { shape ->
                            FilterChip(
                                selected = customization.catchUpShape == shape,
                                onClick = { onUpdate { it.copy(catchUpShape = shape) } },
                                label = { Text("${shape.label} Cards") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Brand Logo Watermarks", color = NuvioTokens.TextPrimary)
                        Text("Show subtle sender logos on email cards", color = NuvioTokens.TextMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = customization.showBrandWatermarks,
                        onCheckedChange = { v -> onUpdate { it.copy(showBrandWatermarks = v) } }
                    )
                }
            }
        }

        // Custom Multi-Stage Swipe Gestures
        LiquidGlassCard(customization = customization, effectiveAccentHex = effectiveAccentHex, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Multi-Stage Swipe Gestures", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.SemiBold)
                SwipeActionSelectorRow(
                    label = "Short Swipe Right",
                    current = customization.swipeRightShortAction,
                    onSelect = { act -> onUpdate { it.copy(swipeRightShortAction = act) } }
                )
                SwipeActionSelectorRow(
                    label = "Deep Swipe Right",
                    current = customization.swipeRightLongAction,
                    onSelect = { act -> onUpdate { it.copy(swipeRightLongAction = act) } }
                )
                SwipeActionSelectorRow(
                    label = "Short Swipe Left",
                    current = customization.swipeLeftShortAction,
                    onSelect = { act -> onUpdate { it.copy(swipeLeftShortAction = act) } }
                )
                SwipeActionSelectorRow(
                    label = "Deep Swipe Left",
                    current = customization.swipeLeftLongAction,
                    onSelect = { act -> onUpdate { it.copy(swipeLeftLongAction = act) } }
                )
            }
        }

        // Glass Opacity & Layout
        LiquidGlassCard(customization = customization, effectiveAccentHex = effectiveAccentHex, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pure Black AMOLED Mode", color = NuvioTokens.TextPrimary)
                    Switch(
                        checked = customization.amoledBlack,
                        onCheckedChange = { checked -> onUpdate { it.copy(amoledBlack = checked) } }
                    )
                }

                Text("Email Card Opacity: ${(customization.glassOpacity * 100).toInt()}%", color = NuvioTokens.TextSecondary, fontSize = 13.sp)
                Slider(
                    value = customization.glassOpacity,
                    onValueChange = { v -> onUpdate { it.copy(glassOpacity = v) } },
                    valueRange = 0.25f..0.96f
                )

                Text("Bottom Lens Dock Opacity: ${(customization.dockOpacity * 100).toInt()}%", color = NuvioTokens.TextSecondary, fontSize = 13.sp)
                Slider(
                    value = customization.dockOpacity,
                    onValueChange = { v -> onUpdate { it.copy(dockOpacity = v) } },
                    valueRange = 0.30f..0.98f
                )

                Text("Top Header & Search Opacity: ${(customization.headerOpacity * 100).toInt()}%", color = NuvioTokens.TextSecondary, fontSize = 13.sp)
                Slider(
                    value = customization.headerOpacity,
                    onValueChange = { v -> onUpdate { it.copy(headerOpacity = v) } },
                    valueRange = 0.30f..0.98f
                )

                Text("Card Corner Radius: ${customization.cornerRadiusDp}dp", color = NuvioTokens.TextSecondary, fontSize = 13.sp)
                Slider(
                    value = customization.cornerRadiusDp.toFloat(),
                    onValueChange = { v -> onUpdate { it.copy(cornerRadiusDp = v.toInt()) } },
                    valueRange = 4f..28f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto-Sort Spam", color = NuvioTokens.TextPrimary)
                        Text("Automatically move junk & phishing out of Inbox", color = NuvioTokens.TextMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = customization.autoFilterSpam,
                        onCheckedChange = { v -> onUpdate { it.copy(autoFilterSpam = v) } }
                    )
                }

                Text("Card Density", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardDensity.entries.forEach { d ->
                        FilterChip(
                            selected = customization.density == d,
                            onClick = { onUpdate { it.copy(density = d) } },
                            label = { Text(d.label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeActionSelectorRow(
    label: String,
    current: SwipeAction,
    onSelect: (SwipeAction) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = NuvioTokens.TextSecondary, fontSize = 12.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SwipeAction.entries) { action ->
                FilterChip(
                    selected = current == action,
                    onClick = { onSelect(action) },
                    label = { Text(action.label, fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
fun AccountSwitcherDialog(
    accounts: List<EmailAccount>,
    activeIndex: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NuvioTokens.GlassElevated,
        title = {
            Text("Accounts (Swipe top pill up/down)", color = NuvioTokens.TextPrimary, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                accounts.forEachIndexed { idx, acc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (idx == activeIndex) accent.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { onSelect(idx) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(acc.displayName, color = NuvioTokens.TextPrimary, fontWeight = FontWeight.Bold)
                            Text(acc.email, color = NuvioTokens.TextMuted, fontSize = 12.sp)
                        }
                        IconButton(onClick = { onRemoveAccount(acc.id) }) {
                            Icon(Icons.Rounded.Close, "Remove", tint = NuvioTokens.TextMuted)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAddAccount) {
                Text("+ Add Account", color = accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = NuvioTokens.TextSecondary)
            }
        }
    )
}

@Composable
fun AddAccountDialog(
    accent: Color,
    isLoading: Boolean,
    onSave: (EmailAccount, (Boolean, String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var imapHost by remember { mutableStateOf("imap.gmail.com") }
    var smtpHost by remember { mutableStateOf("smtp.gmail.com") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun autoFillHosts(addr: String) {
        val domain = addr.substringAfter("@", "").lowercase()
        when {
            domain.contains("gmail") -> {
                imapHost = "imap.gmail.com"
                smtpHost = "smtp.gmail.com"
            }
            domain.contains("outlook") || domain.contains("hotmail") || domain.contains("live") -> {
                imapHost = "outlook.office365.com"
                smtpHost = "smtp-mail.outlook.com"
            }
            domain.contains("icloud") || domain.contains("me.com") -> {
                imapHost = "imap.mail.me.com"
                smtpHost = "smtp.mail.me.com"
            }
            domain.contains("yahoo") -> {
                imapHost = "imap.mail.yahoo.com"
                smtpHost = "smtp.mail.yahoo.com"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NuvioTokens.GlassElevated,
        title = { Text("Connect Email Account", color = NuvioTokens.TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name (Shown in Header)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        autoFillHosts(it)
                    },
                    label = { Text("Email Address") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("App Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = imapHost,
                    onValueChange = { imapHost = it },
                    label = { Text("IMAP Host") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = smtpHost,
                    onValueChange = { smtpHost = it },
                    label = { Text("SMTP Host") },
                    singleLine = true
                )
                errorText?.let {
                    Text(it, color = NuvioTokens.Danger, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading && email.isNotBlank() && password.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                onClick = {
                    errorText = null
                    val acc = EmailAccount(
                        displayName = name.ifBlank { email.substringBefore("@") },
                        email = email.trim(),
                        password = password.trim(),
                        imapHost = imapHost.trim(),
                        smtpHost = smtpHost.trim(),
                        smtpPort = if (smtpHost.contains("outlook", true)) 587 else 465
                    )
                    onSave(acc) { ok, err ->
                        if (!ok) errorText = err
                    }
                }
            ) {
                Text(if (isLoading) "Testing..." else "Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NuvioTokens.TextSecondary)
            }
        }
    )
}
