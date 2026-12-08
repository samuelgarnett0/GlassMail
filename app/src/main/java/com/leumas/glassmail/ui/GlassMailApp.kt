package com.leumas.glassmail.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.MailProviderPreset
import com.leumas.glassmail.model.QuickFilter
import com.leumas.glassmail.model.SwipeSecondaryAction
import com.leumas.glassmail.ui.components.CrumpleToBinOverlay
import com.leumas.glassmail.ui.components.GlassBottomBar
import com.leumas.glassmail.ui.components.SenderDayStackCard
import com.leumas.glassmail.ui.components.opticalGlass
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import com.leumas.glassmail.viewmodel.MailViewModel

private val GlassDarkBgTop = Color(0xFF071019)
private val GlassDarkBgBottom = Color(0xFF03070C)
private val TextTertiary = Color(0xFF7B8FA3)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassMailApp(
    vm: MailViewModel = viewModel()
) {
    val accentColor = Color(vm.customization.accentColorHex)
    val stacks = vm.filteredSenderDayStacks()
    val catchUpEmails = vm.quickCatchUpEmails()

    val showFiltersRow = vm.filtersManuallyVisible ||
        vm.activeFilter != null ||
        vm.searchQuery.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(GlassDarkBgTop, GlassDarkBgBottom)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .opticalGlass(
                                shape = RoundedCornerShape(28.dp),
                                baseColor = Color(0xFF0E1924),
                                glassOpacity = vm.customization.glassOpacity,
                                refractionEnabled = vm.customization.refractionEnabled,
                                glowIntensity = vm.customization.glowIntensity,
                                accentColor = accentColor
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search mail",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        TextField(
                            value = vm.searchQuery,
                            onValueChange = { text: String -> vm.updateSearch(text) },
                            placeholder = {
                                Text(
                                    text = "Search in ${vm.currentDestination.label}",
                                    color = TextTertiary,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = accentColor
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        if (vm.searchQuery.isNotBlank()) {
                            IconButton(onClick = { vm.updateSearch("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (vm.isSyncing) {
                            CircularProgressIndicator(
                                color = accentColor,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 4.dp)
                            )
                        } else {
                            IconButton(onClick = { vm.refreshActiveAccount() }) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Sync mail",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(onClick = { vm.toggleFiltersBarVisibility() }) {
                            Icon(
                                imageVector = Icons.Outlined.FilterList,
                                contentDescription = "Toggle filters",
                                tint = if (showFiltersRow) accentColor else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.22f))
                                .clickable { vm.openProfileSheet() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = vm.activeAccount?.email?.firstOrNull()?.uppercase() ?: "+",
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    if (showFiltersRow) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(QuickFilter.entries) { filter ->
                                val selected = vm.activeFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { vm.toggleFilter(filter) },
                                    label = {
                                        Text(
                                            text = filter.label,
                                            fontSize = 12.sp
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                GlassBottomBar(
                    currentDestination = vm.currentDestination,
                    selectedCategory = vm.selectedCategory,
                    customization = vm.customization,
                    accentColor = accentColor,
                    binLidBounceTrigger = vm.binLidBounceTrigger,
                    onSelectDestination = { dest: MailDestination -> vm.selectDestination(dest) },
                    onSelectCategory = { cat -> vm.selectCategory(cat) },
                    onBinPositioned = { center: Offset -> vm.binIconCenterInRoot = center },
                    onComposeClick = { vm.openCompose() }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (vm.currentDestination == MailDestination.INBOX &&
                    vm.searchQuery.isBlank() &&
                    vm.activeFilter == null &&
                    catchUpEmails.isNotEmpty()
                ) {
                    item(key = "quick_catch_up") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .opticalGlass(
                                    shape = RoundedCornerShape(vm.customization.cornerRadiusDp.dp),
                                    baseColor = Color(0xFF0E1B27),
                                    glassOpacity = vm.customization.glassOpacity,
                                    refractionEnabled = vm.customization.refractionEnabled,
                                    glowIntensity = vm.customization.glowIntensity,
                                    accentColor = accentColor
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "QUICK CATCH-UP",
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(catchUpEmails, key = { msg: EmailMessage -> msg.id }) { email ->
                                    Column(
                                        modifier = Modifier
                                            .width(210.dp)
                                            .opticalGlass(
                                                shape = RoundedCornerShape(18.dp),
                                                baseColor = Color(0xFF142434),
                                                glassOpacity = 0.88f,
                                                refractionEnabled = vm.customization.refractionEnabled,
                                                glowIntensity = vm.customization.glowIntensity,
                                                accentColor = accentColor
                                            )
                                            .clickable { vm.openEmailFullView(email) }
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = email.senderName,
                                            color = accentColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = email.subject,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = email.preview,
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (stacks.isEmpty()) {
                    item(key = "empty_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (vm.activeAccount == null) {
                                    "Sign in to load your real inbox"
                                } else {
                                    "Nothing in ${vm.currentDestination.label}"
                                },
                                color = TextSecondary,
                                fontSize = 15.sp
                            )
                            if (vm.activeAccount == null) {
                                Button(
                                    onClick = { vm.openProfileSheet() },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                                ) {
                                    Text(
                                        text = "Add Mail Account",
                                        color = Color(0xFF04131D),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(stacks, key = { stack -> stack.senderKey }) { stack ->
                        SenderDayStackCard(
                            stack = stack,
                            customization = vm.customization,
                            accentColor = accentColor,
                            onOpenFullEmail = { msg: EmailMessage -> vm.openEmailFullView(msg) },
                            onLongPressSummary = { msg: EmailMessage -> vm.openEmailQuickSummary(msg) },
                            onToggleStar = { msg: EmailMessage -> vm.toggleStar(msg) },
                            onSecondaryAction = { msg: EmailMessage -> vm.triggerSecondaryAction(msg) },
                            onDiscardToBin = { msg: EmailMessage, center: Offset ->
                                vm.startCrumpleToBin(msg, center)
                            }
                        )
                    }
                }
            }
        }

        vm.activeCrumpleAnimation?.let { anim ->
            CrumpleToBinOverlay(
                animationState = anim,
                accentColor = accentColor,
                onFinished = { vm.onCrumpleArrivedAtBin() }
            )
        }

        vm.selectedEmailForFullView?.let { email ->
            FullEmailViewSheet(
                email = email,
                accentColor = accentColor,
                onToggleStar = { vm.toggleStar(email) },
                onDismiss = { vm.closeEmailFullView() }
            )
        }

        vm.selectedEmailForQuickSummary?.let { email ->
            QuickSummarySheet(
                email = email,
                accentColor = accentColor,
                onOpenFull = { vm.openEmailFullView(email) },
                onDismiss = { vm.closeEmailQuickSummary() }
            )
        }

        if (vm.showProfileSheet) {
            AccountSignInSheet(
                vm = vm,
                accentColor = accentColor,
                onDismiss = { vm.closeProfileSheet() }
            )
        }

        if (vm.showSettingsSheet) {
            GlassSettingsSheet(
                vm = vm,
                accentColor = accentColor,
                onDismiss = { vm.closeSettingsSheet() }
            )
        }

        if (vm.showComposeSheet) {
            ComposeEmailSheet(
                accentColor = accentColor,
                onSend = { to: String, subject: String, body: String ->
                    vm.sendNewEmail(to, subject, body)
                },
                onDismiss = { vm.closeCompose() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FullEmailViewSheet(
    email: EmailMessage,
    accentColor: Color,
    onToggleStar: () -> Unit,
    onDismiss: () -> Unit
) {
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = email.senderName,
                        color = accentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = email.senderEmail,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onToggleStar) {
                    Icon(
                        imageVector = if (email.isStarred) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Star",
                        tint = if (email.isStarred) Color(0xFFFFD54F) else TextSecondary
                    )
                }
            }

            Text(
                text = email.subject,
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "${email.dateGroup} • ${email.formattedTime}",
                color = TextTertiary,
                fontSize = 12.sp
            )

            if (email.keyInsights.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    email.keyInsights.forEach { chip ->
                        val chipColor = if (chip.type == "DELIVERY") Color(0xFF7CF5B8) else accentColor
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(chipColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (chip.type == "DELIVERY") Icons.Outlined.LocalShipping else Icons.Outlined.Tag,
                                contentDescription = null,
                                tint = chipColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${chip.label}: ${chip.value}",
                                color = chipColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            Text(
                text = email.body,
                color = TextPrimary,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )

            if (email.imageUrls.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "IMAGES (${email.imageUrls.size})",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                email.imageUrls.forEach { imgSrc ->
                    EmailEmbeddedImage(src = imgSrc)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EmailEmbeddedImage(src: String) {
    if (src.startsWith("data:image/")) {
        val bitmap = remember(src) {
            runCatching {
                val base64Part = src.substringAfter("base64,", "")
                val decoded = Base64.decode(base64Part, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(decoded, 0, decoded.size)?.asImageBitmap()
            }.getOrNull()
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Inline email image",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        }
    } else {
        AsyncImage(
            model = src,
            contentDescription = "Email image",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .clip(RoundedCornerShape(16.dp))
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickSummarySheet(
    email: EmailMessage,
    accentColor: Color,
    onOpenFull: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0E1A26)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "QUICK SUMMARY",
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = email.subject,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "From ${email.senderName} (${email.formattedTime})",
                color = TextSecondary,
                fontSize = 12.sp
            )
            Text(
                text = email.preview,
                color = TextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Button(
                onClick = onOpenFull,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Open Full Email",
                    color = Color(0xFF04131D),
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSignInSheet(
    vm: MailViewModel,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    var newEmail by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(MailProviderPreset.GOOGLE) }
    var customImap by remember { mutableStateOf("") }
    var customSmtp by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0D1722)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = accentColor
                    )
                    Text(
                        text = "Accounts",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(onClick = { vm.openSettingsFromProfile() }) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Glass Settings", color = TextPrimary, fontSize = 12.sp)
                }
            }

            vm.accounts.forEach { acc ->
                val isSelected = acc.id == vm.activeAccountId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .opticalGlass(
                            shape = RoundedCornerShape(16.dp),
                            baseColor = if (isSelected) Color(0xFF14283A) else Color(0xFF101C28),
                            glassOpacity = 0.9f,
                            refractionEnabled = true,
                            glowIntensity = if (isSelected) 0.7f else 0.2f,
                            isHighlighted = isSelected,
                            accentColor = accentColor
                        )
                        .clickable { vm.selectAccount(acc.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = acc.email,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${acc.label} • ${acc.imapHost}",
                            color = if (isSelected) accentColor else TextTertiary,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(onClick = { vm.signOutAccount(acc.id) }) {
                        Text("Remove", fontSize = 11.sp, color = TextSecondary)
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            Text(
                text = "Connect Real Mail Account",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MailProviderPreset.entries) { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { selectedPreset = preset },
                        label = { Text(preset.displayName, fontSize = 12.sp) }
                    )
                }
            }

            Text(
                text = when (selectedPreset) {
                    MailProviderPreset.GOOGLE -> "Use your Gmail address + a 16-character Google App Password."
                    MailProviderPreset.OUTLOOK -> "Connects via outlook.office365.com (enable IMAP in Outlook settings)."
                    MailProviderPreset.ICLOUD -> "Use your Apple ID email + an iCloud App-Specific Password."
                    MailProviderPreset.CUSTOM -> "Enter your email, password, and IMAP/SMTP server hosts."
                },
                color = TextSecondary,
                fontSize = 12.sp
            )

            OutlinedTextField(
                value = newEmail,
                onValueChange = { value: String ->
                    newEmail = value
                    vm.clearAuthStatus()
                },
                placeholder = { Text("Email address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = newPassword,
                onValueChange = { value: String ->
                    newPassword = value
                    vm.clearAuthStatus()
                },
                placeholder = { Text("Password or App Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            if (selectedPreset == MailProviderPreset.CUSTOM) {
                OutlinedTextField(
                    value = customImap,
                    onValueChange = { customImap = it },
                    placeholder = { Text("IMAP host (e.g. imap.yourdomain.com)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customSmtp,
                    onValueChange = { customSmtp = it },
                    placeholder = { Text("SMTP host (e.g. smtp.yourdomain.com)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            vm.authStatusMessage?.let { status ->
                Text(
                    text = status,
                    color = if (status.startsWith("Sign-in failed")) Color(0xFFFF8A9B) else accentColor,
                    fontSize = 12.sp
                )
            }

            Button(
                onClick = {
                    vm.signInAccount(
                        emailInput = newEmail,
                        passwordInput = newPassword,
                        preset = selectedPreset,
                        customImapHost = customImap,
                        customSmtpHost = customSmtp
                    )
                },
                enabled = !vm.isSigningIn,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (vm.isSigningIn) "Connecting..." else "Sign In & Sync",
                    color = Color(0xFF04131D),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlassSettingsSheet(
    vm: MailViewModel,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val c = vm.customization

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0D1722)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Liquid Glass Studio",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edge Refraction", color = TextPrimary, fontSize = 14.sp)
                Switch(
                    checked = c.refractionEnabled,
                    onCheckedChange = { checked: Boolean ->
                        vm.updateCustomization(c.copy(refractionEnabled = checked))
                    }
                )
            }

            Column {
                Text("Glass Opacity: ${(c.glassOpacity * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
                Slider(
                    value = c.glassOpacity,
                    onValueChange = { value: Float ->
                        vm.updateCustomization(c.copy(glassOpacity = value))
                    },
                    valueRange = 0.45f..0.98f
                )
            }

            Column {
                Text("Glow Intensity: ${(c.glowIntensity * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
                Slider(
                    value = c.glowIntensity,
                    onValueChange = { value: Float ->
                        vm.updateCustomization(c.copy(glowIntensity = value))
                    },
                    valueRange = 0f..1f
                )
            }

            Text("Left-Swipe Action", color = TextPrimary, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SwipeSecondaryAction.entries.forEach { action ->
                    FilterChip(
                        selected = c.swipeSecondaryAction == action,
                        onClick = { vm.updateCustomization(c.copy(swipeSecondaryAction = action)) },
                        label = { Text(action.label, fontSize = 12.sp) }
                    )
                }
            }

            Text("Accent Tint", color = TextPrimary, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val tints = listOf(0xFF4FD1FFL, 0xFFE5B869L, 0xFF7CF5B8L, 0xFFB794F6L)
                tints.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .clickable { vm.updateCustomization(c.copy(accentColorHex = hex)) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposeEmailSheet(
    accentColor: Color,
    onSend: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var to by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0D1722)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "New Email",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = to,
                onValueChange = { value: String -> to = value },
                placeholder = { Text("To") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subject,
                onValueChange = { value: String -> subject = value },
                placeholder = { Text("Subject") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = body,
                onValueChange = { value: String -> body = value },
                placeholder = { Text("Write your message...") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSend(to.ifBlank { "recipient@example.com" }, subject, body) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Send,
                    contentDescription = null,
                    tint = Color(0xFF04131D),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Send",
                    color = Color(0xFF04131D),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
