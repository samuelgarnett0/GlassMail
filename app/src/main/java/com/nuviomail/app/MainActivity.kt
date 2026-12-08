package com.nuviomail.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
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
    val accent = Color(config.accentColorHex)
    val bgColor = if (config.amoledBlack) NuvioTokens.BgAmoled else NuvioTokens.BgDeep

    BackHandler(
        enabled = state.showAddAccountDialog ||
            state.showAccountModal ||
            state.selectedMessage != null ||
            state.showComposeSheet ||
            state.showSettingsSheet ||
            state.searchQuery.isNotEmpty() ||
            state.currentFolder != MailFolder.INBOX
    ) {
        when {
            state.showAddAccountDialog -> vm.toggleAddAccountDialog(false)
            state.showAccountModal -> vm.toggleAccountModal(false)
            state.selectedMessage != null -> vm.closeMessage()
            state.showComposeSheet -> vm.closeCompose()
            state.showSettingsSheet -> vm.toggleSettingsSheet(false)
            state.searchQuery.isNotEmpty() -> vm.updateSearch("")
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
                .background(
                    if (config.amoledBlack) {
                        Brush.verticalGradient(listOf(Color.Black, Color.Black))
                    } else {
                        Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.11f),
                                NuvioTokens.BgDeep
                            ),
                            radius = 1200f
                        )
                    }
                )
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
                                customization = config,
                                onBack = { vm.closeMessage() },
                                onReply = {
                                    vm.closeMessage()
                                    vm.openCompose(
                                        to = msg.senderEmail,
                                        subject = if (msg.subject.startsWith("Re:", true)) msg.subject else "Re: ${msg.subject}",
                                        body = "

--- On ${msg.dateFormatted}, ${msg.senderName} wrote: ---
${msg.bodyText}"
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
                            onClose = { vm.closeCompose() },
                            onUpdate = { to, sub, body -> vm.updateCompose(to, sub, body) },
                            onSend = { vm.sendEmail() }
                        )
                    }
                    AppScreenState.SETTINGS -> {
                        CustomizationSettingsScreen(
                            customization = config,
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
                        kotlinx.coroutines.delay(2200)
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

@Composable
fun InboxMainScreen(state: MailUiState, vm: MailViewModel) {
    val config = state.customization
    val accent = Color(config.accentColorHex)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridColumns = if (maxWidth >= 600.dp) 2 else 1

        Column(modifier = Modifier.fillMaxSize()) {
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
                    onTap = { vm.toggleAccountModal(true) },
                    onSwipeCycle = { delta -> vm.cycleAccount(delta) }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            LiquidGlassCard(
                customization = config,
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
                            Text(
                                text = "Search ${state.currentFolder.label.lowercase()}...",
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

            AnimatedVisibility(visible = state.errorBanner != null, enter = fadeIn(), exit = fadeOut()) {
                state.errorBanner?.let { err ->
                    Text(
                        text = err,
                        color = NuvioTokens.Danger,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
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
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(config.density.spacingDp.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(6) { ShimmerEmailSkeleton(config) }
                }
            } else if (state.filteredMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No messages in ${state.currentFolder.label}",
                        color = NuvioTokens.TextMuted,
                        fontSize = 14.sp
                    )
                }
            } else {
                AnimatedContent(
                    targetState = state.currentFolder,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically { 18 }) togetherWith
                            (fadeOut(tween(150)))
                    },
                    label = "folderListTransition"
                ) { _ ->
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(config.density.spacingDp.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.filteredMessages, key = { "${it.folder}_${it.uid}" }) { email ->
                            SwipeableEmailCard(
                                email = email,
                                customization = config,
                                onClick = { vm.openMessage(email) },
                                onSwipeLeft = { vm.triggerSwipeAction(email, config.swipeLeftAction) },
                                onSwipeRight = { vm.triggerSwipeAction(email, config.swipeRightAction) }
                            )
                        }
                    }
                }
            }
        }

        FloatingLiquidPillBar(
            visibleFolders = config.visibleFolders,
            currentFolder = state.currentFolder,
            customization = config,
            onSelectFolder = { vm.selectFolder(it) },
            onComposeClick = { vm.openCompose() },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun SwipeableEmailCard(
    email: EmailMessage,
    customization: UiCustomization,
    onClick: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
) {
    val accent = Color(customization.accentColorHex)
    val haptics = LocalHapticFeedback.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "cardSwipeOffset"
    )

    val shortSubject = remember(email.subject) {
        if (email.subject.length > 48) email.subject.take(45).trimEnd() + "…" else email.subject
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
            .pointerInput(email.uid) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (offsetX > 150f) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeRight()
                        } else if (offsetX < -150f) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeLeft()
                        }
                        offsetX = 0f
                    },
                    onDragCancel = { offsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        offsetX = (offsetX + dragAmount).coerceIn(-230f, 230f)
                    }
                )
            }
    ) {
        LiquidGlassCard(
            customization = customization,
            isHighlighted = !email.isRead,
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (!email.isRead) accent.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.08f)
                            )
                            .border(
                                1.2.dp,
                                if (!email.isRead) accent.copy(alpha = 0.65f) else NuvioTokens.BorderSubtle,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = email.senderName.take(1).uppercase(),
                            color = if (!email.isRead) accent else NuvioTokens.TextSecondary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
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
                        color = NuvioTokens.TextMuted.copy(alpha = 0.82f),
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

@Composable
fun EmailReaderScreen(
    message: EmailMessage,
    customization: UiCustomization,
    onBack: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(customization.accentColorHex)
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.22f))
                                .border(1.dp, accent.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = message.senderName.take(1).uppercase(),
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(message.senderName, color = accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(message.senderEmail, color = NuvioTokens.TextMuted, fontSize = 12.sp)
                        }
                    }
                    Text(message.dateFormatted, color = NuvioTokens.TextMuted, fontSize = 12.sp)
                }
                HorizontalDivider(color = NuvioTokens.BorderSubtle)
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
    onClose: () -> Unit,
    onUpdate: (String?, String?, String?) -> Unit,
    onSend: () -> Unit
) {
    val accent = Color(state.customization.accentColorHex)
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
    activeAccount: EmailAccount?,
    onUpdateDisplayName: (String) -> Unit,
    onUpdate: ((UiCustomization) -> UiCustomization) -> Unit,
    onClose: () -> Unit
) {
    val accent = Color(customization.accentColorHex)
    var nameInput by remember(activeAccount?.id) { mutableStateOf(activeAccount?.displayName ?: "") }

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

        if (activeAccount != null) {
            LiquidGlassCard(customization = customization, modifier = Modifier.fillMaxWidth()) {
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

        LiquidGlassCard(customization = customization, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Accent Glow", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NuvioTokens.AccentPresets.forEach { (_, hex) ->
                        val selected = customization.accentColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(36.dp)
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

        LiquidGlassCard(customization = customization, modifier = Modifier.fillMaxWidth()) {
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
            }
        }

        LiquidGlassCard(customization = customization, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Sender Avatars", color = NuvioTokens.TextPrimary)
                    Switch(
                        checked = customization.showAvatars,
                        onCheckedChange = { v -> onUpdate { it.copy(showAvatars = v) } }
                    )
                }

                Text("Preview Lines: ${customization.previewLines}", color = NuvioTokens.TextSecondary, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { lines ->
                        FilterChip(
                            selected = customization.previewLines == lines,
                            onClick = { onUpdate { it.copy(previewLines = lines) } },
                            label = { Text("$lines Line${if (lines > 1) "s" else ""}") }
                        )
                    }
                }
            }
        }

        LiquidGlassCard(customization = customization, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bottom Pill Bar Tabs", color = NuvioTokens.TextPrimary, fontWeight = FontWeight.SemiBold)
                MailFolder.entries.forEach { folder ->
                    val enabled = customization.visibleFolders.contains(folder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(folder.label, color = NuvioTokens.TextSecondary)
                        Checkbox(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                onUpdate { cfg ->
                                    val next = if (checked) {
                                        (cfg.visibleFolders + folder).distinct()
                                    } else if (cfg.visibleFolders.size > 1) {
                                        cfg.visibleFolders - folder
                                    } else {
                                        cfg.visibleFolders
                                    }
                                    cfg.copy(visibleFolders = next)
                                }
                            }
                        )
                    }
                }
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
