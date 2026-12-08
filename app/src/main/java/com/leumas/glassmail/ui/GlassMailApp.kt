package com.leumas.glassmail.ui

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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.MailDestination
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
                                text = vm.activeAccount.email.firstOrNull()?.uppercase() ?: "G",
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nothing in ${vm.currentDestination.label}",
                                color = TextSecondary,
                                fontSize = 15.sp
                            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullEmailViewSheet(
    email: EmailMessage,
    accentColor: Color,
    onToggleStar: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpan             label = {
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
                    onSelectDestination = { vm.selectDestination(it) },
                    onSelectCategory = { vm.selectCategory(it) },
                    onBinPositioned = { vm.binIconCenterInRoot = it },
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
                // Quick Catch-Up Shelf on Inbox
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
                                items(catchUpEmails, key = { it.id }) { email ->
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nothing in ${vm.currentDestination.label}",
                                color = TextSecondary,
                                fontSize = 15.sp
                            )
                        }
                    }
                } else {
                    items(stacks, key = { it.senderKey }) { stack ->
                        SenderDayStackCard(
                            stack = stack,
                            customization = vm.customization,
                            accentColor = accentColor,
                            onTapEmailFull = { vm.openEmailFullView(it) },
                            onLongPressEmailSummary = { vm.openEmailQuickSummary(it) },
                            onToggleStar = { vm.toggleStar(it) },
                            onSwipeDeleteWithCenter = { email, center ->
                                vm.startCrumpleToBin(email, center)
                            },
                            onSwipeSecondary = { vm.triggerSecondaryAction(it) }
                        )
                    }
                }
            }
        }

        // Crumple-to-Bin Flight Overlay
        vm.activeCrumpleAnimation?.let { anim ->
            CrumpleToBinOverlay(
                email = anim.email,
                startCenter = anim.startCenter,
                targetBinCenter = anim.targetBinCenter,
                accentColor = accentColor,
                onArrivedAtBin = { vm.onCrumpleArrivedAtBin() }
            )
        }

        // Tap Email -> Full Message View Sheet
        vm.selectedEmailForFullView?.let { email ->
            FullEmailViewSheet(
                email = email,
                accentColor = accentColor,
                onToggleStar = { vm.toggleStar(email) },
                onDismiss = { vm.closeEmailFullView() }
            )
        }

        // Long-Press Email -> Quick Summary Sheet
        vm.selectedEmailForQuickSummary?.let { email ->
            QuickSummarySheet(
                email = email,
                accentColor = accentColor,
                onOpenFull = { vm.openEmailFullView(email) },
                onDismiss = { vm.closeEmailQuickSummary() }
            )
        }

        // Profile & Account Sign-In Sheet (Email + Password)
        if (vm.showProfileSheet) {
            AccountSignInSheet(
                vm = vm,
                accentColor = accentColor,
                onDismiss = { vm.closeProfileSheet() }
            )
        }

        // Liquid Glass Customization Settings Sheet
        if (vm.showSettingsSheet) {
            GlassSettingsSheet(
                vm = vm,
                accentColor = accentColor,
                onDismiss = { vm.closeSettingsSheet() }
            )
        }

        // Compose Email Sheet
        if (vm.showComposeSheet) {
            ComposeEmailSheet(
                accentColor = accentColor,
                onSend = { to, subject, body -> vm.sendNewEmail(to, subject, body) },
                onDismiss = { vm.closeCompose() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@CColor(0xFF0E1924),
                                glassOpacity = customization.glassOpacity,
                                refractionEnabled = customization.refractionEnabled,
                                accentColor = accentColor
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (vm.searchQuery.isEmpty()) {
                                Text(
                                    text = "Search ${vm.currentDestination.label.lowercase()}...",
                                    color = TextSecondary,
                                    fontSize = 15.sp
                                )
                            }
                            BasicTextField(
                                value = vm.searchQuery,
                                onValueChange = { vm.updateSearch(it) },
                                singleLine = true,
                                textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (vm.searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { vm.updateSearch("") }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showFiltersRow,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val filterDefs = listOf(
                                Triple(QuickFilter.STARRED, "Starred", Icons.Outlined.StarOutline),
                                Triple(QuickFilter.READ, "Read", Icons.Outlined.MarkEmailRead),
                                Triple(QuickFilter.UNREAD, "Unread", Icons.Outlined.MarkEmailUnread)
                            )
                            filterDefs.forEach { (filter, label, icon) ->
                                val selected = vm.activeFilter == filter
                                MutedFilterChip(
                                    label = label,
                                    icon = icon,
                                    selected = selected,
                                    displayStyle = customization.filterDisplayStyle,
                                    refractionEnabled = customization.refractionEnabled,
                                    accentColor = accentColor,
                                    onClick = { vm.toggleFilter(filter) }
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                GlassBottomBar(
                    currentDestination = vm.currentDestination,
                    customization = customization,
                    accentColor = accentColor,
                    binLidBounceTrigger = vm.binLidBounceTrigger,
                    onSelectDestination = { vm.selectDestination(it) },
                    onPullUpCategories = { vm.openCategoryPullUp() },
                    onBinPositioned = { vm.binIconCenterInRoot = it },
                    onComposeClick = { vm.openCompose() }
                )
            }
        ) { innerPadding ->
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columnCount),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 4.dp,
                    bottom = innerPadding.calculateBottomPadding() + 18.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (vm.currentDestination == MailDestination.INBOX && catchUpItems.isNotEmpty() && vm.searchQuery.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        QuickCatchUpSection(
                            items = catchUpItems,
                            customization = customization,
                            accentColor = accentColor,
                            onOpenEmail = { vm.openEmailFullView(it) }
                        )
                    }
                }

                if (stacks.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No messages in ${vm.currentDestination.label}",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(
                        items = stacks,
                        key = { "${vm.currentDestination.name}_${it.senderKey}" }
                    ) { senderStack ->
                        SenderDayStackCard(
                            stack = senderStack,
                            customization = customization,
                            accentColor = accentColor,
                            onOpenFullEmail = { vm.openEmailFullView(it) },
                            onLongPressSummary = { vm.openEmailQuickSummary(it) },
                            onSecondaryAction = { vm.triggerSecondaryAction(it) },
                            onDiscardToBin = { email, center -> vm.startCrumpleToBin(email, center) }
                        )
                    }
                }
            }
        }

        vm.selectedEmailForFullView?.let { email ->
            FullEmailReaderOverlay(
                email = email,
                bgColor = bgColor,
                accentColor = accentColor,
                refractionEnabled = customization.refractionEnabled,
                onBack = { vm.closeEmailFullView() },
                onToggleStar = { vm.toggleStar(email) },
                onDeleteToBin = {
                    vm.closeEmailFullView()
                    vm.startCrumpleToBin(email, Offset(540f, 900f))
                }
            )
        }

        CrumpleToBinOverlay(
            animationState = vm.activeCrumpleAnimation,
            accentColor = accentColor,
            onFinished = { vm.onCrumpleArrivedAtBin() }
        )

        vm.selectedEmailForQuickSummary?.let { email ->
            val brand = SenderBrandResolver.resolve(email.senderName, email.senderEmail, accentColor)
            val timeFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm") }

            ModalBottomSheet(
                onDismissRequest = { vm.closeEmailQuickSummary() },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF0C151E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Quick Overview",
                            color = brand.accentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = email.timestamp.format(timeFmt),
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = email.subject,
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${email.senderName} (${email.senderEmail})",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Text(
                        text = email.preview,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Row(
                            modifier = Modifier
                                .opticalGlass(
                                    shape = CircleShape,
                                    baseColor = Color(0xFF15293B),
                                    accentColor = brand.accentColor,
                                    isHighlighted = true
                                )
                                .clickable { vm.openEmailFullView(email) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Open full email",
                                tint = brand.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Read Full Email",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }

        if (vm.showProfileSheet) {
            var newEmail by remember { mutableStateOf("") }
            var newProvider by remember { mutableStateOf("Google") }

            ModalBottomSheet(
                onDismissRequest = { vm.closeProfileSheet() },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF0C151E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = vm.activeAccount.email,
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (vm.activeAccount.isSignedIn) "Signed in · ${vm.activeAccount.label}" else "Signed out",
                                color = accentColor,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            modifier = Modifier
                                .opticalGlass(
                                    shape = CircleShape,
                                    baseColor = Color(0xFF142433),
                                    accentColor = accentColor,
                                    isHighlighted = true
                                )
                                .clickable { vm.openSettingsFromProfile() }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Settings", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                    Text("Accounts", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    vm.accounts.forEach { acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .opticalGlass(
                                    shape = RoundedCornerShape(14.dp),
                                    baseColor = if (acc.id == vm.activeAccountId) Color(0xFF142838) else Color(0xFF0E1924),
                                    accentColor = accentColor,
                                    isHighlighted = acc.id == vm.activeAccountId
                                )
                                .clickable { vm.selectAccount(acc.id) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(acc.email, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (acc.isSignedIn) "Active session" else "Signed out",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            if (acc.isSignedIn) {
                                TextButton(onClick = { vm.signOutAccount(acc.id) }) {
                                    Text("Sign out", color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Text("Add / Sign In Account", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Google", "IMAP", "Outlook").forEach { prov ->
                            Box(
                                modifier = Modifier
                                    .opticalGlass(
                                        shape = CircleShape,
                                        baseColor = if (newProvider == prov) Color(0xFF172C3D) else Color(0xFF0E1924),
                                        accentColor = accentColor,
                                        isHighlighted = newProvider == prov
                                    )
                                    .clickable { newProvider = prov }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(prov, color = if (newProvider == prov) accentColor else TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newEmail,
                            onValueChange = { newEmail = it },
                            placeholder = { Text("Enter email address") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(accentColor, CircleShape)
                                .clickable {
                                    if (newEmail.isNotBlank()) {
                                        vm.signInAccount(newEmail, newProvider)
                                        newEmail = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = "Sign in", tint = Color(0xFF04131D))
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }

        if (vm.showCategorySheet) {
            ModalBottomSheet(
                onDismissRequest = { vm.closeCategoryPullUp() },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF0C151E)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text("Categories", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Pulled up from bottom bar", color = TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    MailCategory.entries.forEach { category ->
                        val isSelected = vm.selectedCategory == category
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .opticalGlass(
                                    shape = cardShape,
                                    baseColor = if (isSelected) Color(0xFF142838) else Color(0xFF0E1924),
                                    refractionEnabled = customization.refractionEnabled,
                                    accentColor = accentColor,
                                    isHighlighted = isSelected
                                )
                                .clickable { vm.selectCategory(category) }
                                .padding(14.dp)
                        ) {
                            Column {
                                Text(
                                    text = category.label,
                                    color = if (isSelected) accentColor else TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(category.description, color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        if (vm.showSettingsSheet) {
            ModalBottomSheet(
                onDismissRequest = { vm.closeSettingsSheet() },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF0C151E)
            ) {
                SettingsSheetContent(
                    customization = customization,
                    accentColor = accentColor,
                    onUpdate = { vm.updateCustomization(it) },
                    onClose = { vm.closeSettingsSheet() }
                )
            }
        }

        if (vm.showComposeSheet) {
            var toField by remember { mutableStateOf("") }
            var subjectField by remember { mutableStateOf("") }
            var bodyField by remember { mutableStateOf("") }

            ModalBottomSheet(
                onDismissRequest = { vm.closeCompose() },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF0C151E)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("New Message", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = toField, onValueChange = { toField = it }, label = { Text("To") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subjectField, onValueChange = { subjectField = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bodyField, onValueChange = { bodyField = it }, label = { Text("Message") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { vm.closeCompose() }) { Text("Cancel", color = TextSecondary) }
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { if (toField.isNotBlank()) vm.sendNewEmail(toField, subjectField, bodyField) }) {
                            Text("Send", color = accentColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun FullEmailReaderOverlay(
    email: EmailMessage,
    bgColor: Color,
    accentColor: Color,
    refractionEnabled: Boolean,
    onBack: () -> Unit,
    onToggleStar: () -> Unit,
    onDeleteToBin: () -> Unit
) {
    val brand = SenderBrandResolver.resolve(email.senderName, email.senderEmail, accentColor)
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, dd MMM yyyy · HH:mm") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .opticalGlass(
                        shape = CircleShape,
                        baseColor = Color(0xFF0E1924),
                        refractionEnabled = refractionEnabled,
                        accentColor = brand.accentColor
                    )
                    .clickable { onBack() }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text("Back", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TopCircleButton(
                    icon = Icons.Rounded.Star,
                    contentDescription = "Star",
                    isActive = email.isStarred,
                    refractionEnabled = refractionEnabled,
                    accentColor = Color(0xFFE5C065),
                    onClick = onToggleStar
                )
                TopCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Move to Bin",
                    isActive = false,
                    refractionEnabled = refractionEnabled,
                    accentColor = Color(0xFFFF8A98),
                    onClick = onDeleteToBin
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .opticalGlass(
                    shape = RoundedCornerShape(22.dp),
                    baseColor = Color(0xFF0E1924),
                    glassOpacity = 0.90f,
                    refractionEnabled = refractionEnabled,
                    accentColor = brand.accentColor,
                    isHighlighted = true
                )
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
        ) {
            Text(
                text = email.subject,
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 26.sp
            )

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(brand.badgeBgColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = brand.monogram,
                        color = brand.accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = email.senderName,
                        color = brand.accentColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = email.senderEmail,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = email.timestamp.format(dateFmt),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 16.dp),
                color = Color.White.copy(alpha = 0.1f)
            )

            Text(
                text = email.body,
                color = TextPrimary,
                fontSize = 15.sp,
                lineHeight = 23.sp
            )
        }
    }
}

@Composable
private fun TopCircleButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    refractionEnabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .opticalGlass(
                shape = CircleShape,
                baseColor = if (isActive) Color(0xFF15293B) else Color(0xFF0E1924),
                refractionEnabled = refractionEnabled,
                accentColor = accentColor,
                isHighlighted = isActive
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) accentColor else TextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun MutedFilterChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    displayStyle: FilterDisplayStyle,
    refractionEnabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val baseFill = if (selected) Color(0xFF172C3D) else Color(0xFF0D1721)
    val contentTint = if (selected) accentColor.copy(alpha = 0.9f) else TextSecondary

    Row(
        modifier = Modifier
            .opticalGlass(
                shape = CircleShape,
                baseColor = baseFill,
                glassOpacity = 0.85f,
                refractionEnabled = refractionEnabled,
                glowIntensity = if (selected) 0.35f else 0.1f,
                accentColor = accentColor,
                isHighlighted = selected
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (displayStyle == FilterDisplayStyle.ICONS || displayStyle == FilterDisplayStyle.BOTH) {
            Icon(icon, contentDescription = label, tint = contentTint, modifier = Modifier.size(16.dp))
        }
        if (displayStyle == FilterDisplayStyle.TEXT || displayStyle == FilterDisplayStyle.BOTH) {
            Text(label, color = contentTint, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
private fun QuickCatchUpSection(
    items: List<EmailMessage>,
    customization: com.leumas.glassmail.model.GlassCustomization,
    accentColor: Color,
    onOpenEmail: (EmailMessage) -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("dd MMM, HH:mm") }
    val cardShape = RoundedCornerShape(customization.cornerRadiusDp.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Quick Catch-Up", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("${items.size} picked", color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            items(items, key = { "catchup_${it.id}" }) { email ->
                val brand = SenderBrandResolver.resolve(email.senderName, email.senderEmail, accentColor)
                Column(
                    modifier = Modifier
                        .width(168.dp)
                        .height(172.dp)
                        .opticalGlass(
                            shape = cardShape,
                            baseColor = Color(0xFF0D1722),
                            glassOpacity = customization.glassOpacity,
                            refractionEnabled = customization.refractionEnabled,
                            glowIntensity = 0.35f,
                            accentColor = brand.accentColor,
                            isHighlighted = email.isUnread
                        )
                        .clickable { onOpenEmail(email) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp).background(brand.badgeBgColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(brand.monogram, color = brand.accentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        if (email.isUnread) {
                            Box(modifier = Modifier.size(8.dp).background(brand.accentColor, CircleShape))
                        }
                    }

                    Column {
                        Text(email.senderName, color = brand.accentColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(email.subject, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }

                    Text(email.timestamp.format(formatter), color = TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsSheetContent(
    customization: com.leumas.glassmail.model.GlassCustomization,
    accentColor: Color,
    onUpdate: (com.leumas.glassmail.model.GlassCustomization) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Glass & Layout Settings", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)

        Column {
            Text("Accent colour", color = TextPrimary, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AccentPreset.entries.forEach { preset ->
                    val selected = customization.accentHex == preset.hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(preset.hex), CircleShape)
                            .clickable { onUpdate(customization.copy(accentHex = preset.hex)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Box(modifier = Modifier.size(12.dp).background(Color(0xFF04131D), CircleShape))
                        }
                    }
                }
            }
        }

        Column {
            Text("Background surface", color = TextPrimary, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackgroundPreset.entries.forEach { bg ->
                    val selected = customization.backgroundHex == bg.hex
                    Box(
                        modifier = Modifier
                            .opticalGlass(
                                shape = CircleShape,
                                baseColor = Color(bg.hex),
                                accentColor = accentColor,
                                isHighlighted = selected
                            )
                            .clickable { onUpdate(customization.copy(backgroundHex = bg.hex)) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(bg.label, color = if (selected) accentColor else TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        Column {
            Text("Edge roundness (${customization.cornerRadiusDp}dp)", color = TextPrimary, fontSize = 14.sp)
            Slider(
                value = customization.cornerRadiusDp.toFloat(),
                onValueChange = { onUpdate(customization.copy(cornerRadiusDp = it.toInt())) },
                valueRange = 6f..34f,
                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
            )
        }

        Column {
            Text("Bottom bar highlight glow (${(customization.glowIntensity * 100).toInt()}%)", color = TextPrimary, fontSize = 14.sp)
            Slider(
                value = customization.glowIntensity,
                onValueChange = { onUpdate(customization.copy(glowIntensity = it)) },
                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
            )
        }

        Column {
            Text("Bottom pill scroll style", color = TextPrimary, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillScrollStyle.entries.forEach { style ->
                    val selected = customization.pillScrollStyle == style
                    Box(
                        modifier = Modifier
                            .opticalGlass(
                                shape = CircleShape,
                                baseColor = if (selected) Color(0xFF172C3D) else Color(0xFF0E1924),
                                accentColor = accentColor,
                                isHighlighted = selected
                            )
                            .clickable { onUpdate(customization.copy(pillScrollStyle = style)) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(style.label, color = if (selected) accentColor else TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-hide filters on scroll", color = TextPrimary, fontSize = 14.sp)
                Text("Collapses filter row automatically while scrolling", color = TextSecondary, fontSize = 12.sp)
            }
            Switch(
                checked = customization.autoHideFiltersOnScroll,
                onCheckedChange = { onUpdate(customization.copy(autoHideFiltersOnScroll = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = accentColor)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterDisplayStyle.entries.forEach { style ->
                val selected = customization.filterDisplayStyle == style
                Box(
                    modifier = Modifier
                        .opticalGlass(
                            shape = CircleShape,
                            baseColor = if (selected) Color(0xFF172C3D) else Color(0xFF0E1924),
                            accentColor = accentColor,
                            isHighlighted = selected
                        )
                        .clickable { onUpdate(customization.copy(filterDisplayStyle = style)) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(style.label, color = if (selected) accentColor else TextSecondary, fontSize = 12.sp)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Optical edge refraction", color = TextPrimary, fontSize = 14.sp)
            Switch(
                checked = customization.refractionEnabled,
                onCheckedChange = { onUpdate(customization.copy(refractionEnabled = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = accentColor)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Side-by-side 2-card grid", color = TextPrimary, fontSize = 14.sp)
            Switch(
                checked = customization.forceTwoColumnCards,
                onCheckedChange = { onUpdate(customization.copy(forceTwoColumnCards = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = accentColor)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SwipeSecondaryAction.entries.forEach { action ->
                val selected = customization.swipeSecondaryAction == action
                Box(
                    modifier = Modifier
                        .opticalGlass(
                            shape = CircleShape,
                            baseColor = if (selected) Color(0xFF172C3D) else Color(0xFF0E1924),
                            accentColor = accentColor,
                            isHighlighted = selected
                        )
                        .clickable { onUpdate(customization.copy(swipeSecondaryAction = action)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(action.label, color = if (selected) accentColor else TextSecondary, fontSize = 11.sp)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onClose) {
                Text("Done", color = accentColor, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
