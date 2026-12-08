package com.nuviomail.app

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportGmailerrorred
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Unsubscribe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val DangerRedGlow = Color(0xFFFF2E4C)
val GlassCyanRim = Color(0xFF00F0FF)
val GlassVioletRim = Color(0xFFB84DFF)

fun parseSafeColor(hex: String?, fallback: Color = Color(0xFF38BDF8)): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

fun folderIcon(folder: MailFolder): ImageVector = when (folder) {
    MailFolder.INBOX -> Icons.Rounded.Inbox
    MailFolder.CATCH_UP -> Icons.Rounded.AutoAwesome
    MailFolder.STARRED -> Icons.Rounded.Star
    MailFolder.SENT -> Icons.AutoMirrored.Rounded.Send
    MailFolder.DRAFTS -> Icons.Rounded.Drafts
    MailFolder.ARCHIVE -> Icons.Rounded.Archive
    MailFolder.SPAM -> Icons.Rounded.ReportGmailerrorred
    MailFolder.TRASH -> Icons.Rounded.DeleteOutline
}

// --- 1. Fun Pull-Down-to-Refresh Liquid Glass Banner ---

@Composable
fun PullToRefreshGlassBanner(
    pullOffsetPx: Float,
    thresholdPx: Float,
    isRefreshing: Boolean
) {
    val progress = (pullOffsetPx / thresholdPx).coerceIn(0f, 1.4f)
    val visible = isRefreshing || pullOffsetPx > 6f
    if (!visible) return

    val animatedHeight by animateDpAsState(
        targetValue = if (isRefreshing) 54.dp else (progress * 52f).coerceIn(0f, 68f).dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "pullBannerHeight"
    )
    val rotation by animateFloatAsState(
        targetValue = if (isRefreshing) 360f else progress * 240f,
        label = "pullSpinnerRotation"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(animatedHeight),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0x381E293B),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(GlassCyanRim, Color.White.copy(alpha = 0.7f), GlassVioletRim))
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refreshing",
                    tint = GlassCyanRim,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(rotation)
                )
                Text(
                    text = when {
                        isRefreshing -> "Syncing Liquid Inbox…"
                        progress >= 1f -> "Release to Sync"
                        else -> "Pull to Refresh"
                    },
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// --- 2. User Identity Pill (Pic + Name / Name Only / Pic Only, Swipe Account Switch, Tap -> Studio) ---

@Composable
fun UserIdentityGlassPill(
    account: MailAccount?,
    style: UserPillStyle,
    onTapOpenStudio: () -> Unit,
    onSwipeCycleAccount: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val accent = parseSafeColor(account?.accentColorHex)
    val displayName = account?.displayName?.ifBlank { account.email.substringBefore("@") } ?: "Add Account"
    val initial = displayName.firstOrNull()?.uppercase() ?: "+"

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0x451E293B), Color(0x280F172A))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.85f), Color.White.copy(alpha = 0.55f), GlassVioletRim.copy(alpha = 0.7f))
                ),
                shape = CircleShape
            )
            .pointerInput(account?.id) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragAccum <= -28f) {
                            onSwipeCycleAccount(1)
                        } else if (dragAccum >= 28f) {
                            onSwipeCycleAccount(-1)
                        }
                        dragAccum = 0f
                    },
                    onVerticalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                    }
                )
            }
            .clickable { onTapOpenStudio() }
            .padding(
                horizontal = if (style == UserPillStyle.PIC_ONLY) 6.dp else 14.dp,
                vertical = 7.dp
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (style == UserPillStyle.PIC_AND_NAME || style == UserPillStyle.PIC_ONLY) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(accent, accent.copy(alpha = 0.45f)))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            if (style == UserPillStyle.PIC_AND_NAME || style == UserPillStyle.NAME_ONLY) {
                Text(
                    text = displayName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// --- 3. Full-Size Nuvio Refractive Liquid Glass Dock (v0.12 Proportions + Optical Canvas Refraction) ---

@Composable
fun FloatingLiquidPillBar(
    visible: Boolean,
    folders: List<MailFolder>,
    activeFolder: MailFolder,
    labelMode: PillLabelMode,
    chromaticDispersion: Float,
    onSelectFolder: (MailFolder) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f)
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .height(68.dp)
                .shadow(
                    elevation = 22.dp,
                    shape = CircleShape,
                    ambientColor = GlassCyanRim.copy(alpha = 0.35f),
                    spotColor = GlassVioletRim.copy(alpha = 0.35f)
                )
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Custom Canvas Optical Glass Dome with Chromatic Rim Dispersion & Specular Meniscus
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val radius = CornerRadius(h / 2f, h / 2f)

                // Translucent deep-glass base
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0x661E293B),
                            Color(0x4D0F172A),
                            Color(0x601E293B)
                        )
                    ),
                    cornerRadius = radius
                )

                // Top curved specular glass meniscus highlight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.38f),
                        0.42f to Color.White.copy(alpha = 0.06f),
                        1.0f to Color.Transparent
                    ),
                    topLeft = Offset(6f, 2f),
                    size = Size(w - 12f, h * 0.46f),
                    cornerRadius = CornerRadius(h / 2.1f, h / 2.1f)
                )

                // Chromatic rim dispersion (Cyan -> Pure White -> Violet light-bending edge)
                val alphaScale = (0.50f + chromaticDispersion * 0.50f).coerceIn(0.35f, 1f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            GlassCyanRim.copy(alpha = alphaScale),
                            Color.White.copy(alpha = 0.85f),
                            GlassVioletRim.copy(alpha = alphaScale),
                            GlassCyanRim.copy(alpha = alphaScale * 0.9f)
                        )
                    ),
                    cornerRadius = radius,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                folders.forEach { folder ->
                    val isSelected = folder == activeFolder
                    val showLabel = when (labelMode) {
                        PillLabelMode.ALL_LABELS -> true
                        PillLabelMode.ACTIVE_ONLY -> isSelected
                        PillLabelMode.ICONS_ONLY -> false
                    }

                    val lensScale by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.94f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                        label = "dockLensScale"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) {
                                    Brush.verticalGradient(
                                        listOf(
                                            GlassCyanRim.copy(alpha = 0.30f),
                                            GlassVioletRim.copy(alpha = 0.24f)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .border(
                                width = if (isSelected) 1.2.dp else 0.dp,
                                brush = if (isSelected) {
                                    Brush.horizontalGradient(
                                        listOf(GlassCyanRim.copy(alpha = 0.85f), Color.White.copy(alpha = 0.65f))
                                    )
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                },
                                shape = CircleShape
                            )
                            .clickable { onSelectFolder(folder) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = folderIcon(folder),
                            contentDescription = folder.displayName,
                            tint = if (isSelected) GlassCyanRim else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size((23f * lensScale).dp)
                        )
                        if (showLabel) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = folder.displayName,
                                color = if (isSelected) GlassCyanRim else Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 4. Email Glass Card & Catch-Up Portrait Card (Logo-Reflected Glow + Spam Danger Red) ---

@Composable
fun EmailGlassCard(
    message: EmailMessage,
    reflectLogoGlow: Boolean,
    logoBitmap: Bitmap?,
    onOpen: () -> Unit,
    onToggleStar: () -> Unit,
    onCopyKeyInfo: (ExtractedKeyInfo) -> Unit,
    onUnsubscribe: () -> Unit,
    onMarkNotSpam: () -> Unit
) {
    val glowColor = when {
        message.isSuspectedSpam -> DangerRedGlow
        reflectLogoGlow -> parseSafeColor(message.brandColorHex, Color(0xFF38BDF8))
        else -> Color(0xFF38BDF8)
    }

    val timeLabel = remember(message.timestampMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMillis))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .shadow(
                elevation = if (message.isSuspectedSpam || !message.isRead) 12.dp else 4.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = glowColor.copy(alpha = 0.45f),
                spotColor = glowColor.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        glowColor.copy(alpha = if (message.isSuspectedSpam) 0.24f else 0.16f),
                        Color(0xCC0F172A),
                        Color(0xE60B1120)
                    )
                )
            )
            .border(
                width = if (message.isSuspectedSpam) 1.4.dp else 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        glowColor.copy(alpha = 0.78f),
                        Color.White.copy(alpha = 0.22f),
                        glowColor.copy(alpha = 0.42f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable { onOpen() }
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(glowColor.copy(alpha = 0.18f))
                        .border(1.dp, glowColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = message.senderName,
                            modifier = Modifier
                                .size(28.dp)
                                .padding(2.dp)
                        )
                    } else {
                        Text(
                            text = message.senderName.firstOrNull()?.uppercase() ?: "?",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = message.senderName,
                            color = Color.White,
                            fontWeight = if (message.isRead) FontWeight.Medium else FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = timeLabel,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = message.subject,
                        color = if (message.isRead) Color.White.copy(alpha = 0.85f) else Color.White,
                        fontWeight = if (message.isRead) FontWeight.Normal else FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onToggleStar, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = if (message.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Star",
                        tint = if (message.isStarred) Color(0xFFFACC15) else Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (message.snippet.isNotBlank()) {
                Text(
                    text = message.snippet,
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (message.keyInfoList.isNotEmpty() || message.hasUnsubscribe || message.isSuspectedSpam) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.isSuspectedSpam) {
                        item {
                            Surface(
                                shape = CircleShape,
                                color = DangerRedGlow.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, DangerRedGlow),
                                modifier = Modifier.clickable { onMarkNotSpam() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ReportGmailerrorred,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Suspected Spam • Not Spam",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    items(message.keyInfoList) { info ->
                        Surface(
                            shape = CircleShape,
                            color = glowColor.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, glowColor.copy(alpha = 0.65f)),
                            modifier = Modifier.clickable { onCopyKeyInfo(info) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "${info.label}: ${info.value}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    if (message.hasUnsubscribe && !message.isSuspectedSpam) {
                        item {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable { onUnsubscribe() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Unsubscribe,
                                        contentDescription = "Unsubscribe",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Unsubscribe",
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CatchUpPortraitCard(
    message: EmailMessage,
    reflectLogoGlow: Boolean,
    logoBitmap: Bitmap?,
    onOpen: () -> Unit,
    onCopyKeyInfo: (ExtractedKeyInfo) -> Unit
) {
    val glowColor = when {
        message.isSuspectedSpam -> DangerRedGlow
        reflectLogoGlow -> parseSafeColor(message.brandColorHex, Color(0xFF38BDF8))
        else -> Color(0xFF38BDF8)
    }

    Box(
        modifier = Modifier
            .width(156.dp)
            .height(198.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        glowColor.copy(alpha = 0.34f),
                        Color(0xD90F172A),
                        Color(0xF2090D16)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(glowColor.copy(alpha = 0.85f), Color.White.copy(alpha = 0.25f))
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable { onOpen() }
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(glowColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = message.senderName.firstOrNull()?.uppercase() ?: "?",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (!message.isRead) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(GlassCyanRim)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = message.senderName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = message.subject,
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val topInfo = message.keyInfoList.firstOrNull()
            if (topInfo != null) {
                Surface(
                    shape = CircleShape,
                    color = glowColor.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, glowColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopyKeyInfo(topInfo) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = topInfo.value,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = message.snippet,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// --- 5. Rich HTML Email WebView (Renders Full HTML, Tables, Remote & Inline cid: Images, Links in Chrome) ---

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RichHtmlEmailWebView(
    renderedHtml: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.apply {
                    javaScriptEnabled = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    loadsImagesAutomatically = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val uri = request?.url ?: return false
                        val scheme = uri.scheme?.lowercase().orEmpty()
                        if (scheme == "http" || scheme == "https") {
                            val chromeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                                setPackage("com.android.chrome")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching {
                                context.startActivity(chromeIntent)
                            }.onFailure {
                                val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(fallback) }
                            }
                            return true
                        }
                        return false
                    }
                }
                loadDataWithBaseURL("https://nuviomail.local/", renderedHtml, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL("https://nuviomail.local/", renderedHtml, "text/html", "UTF-8", null)
        }
    )
}

// --- 6. Liquid Glass Studio Customization Sheet (Crash-Safe BottomSheet + Pill Chips) ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassStudioSheet(
    state: MailUiState,
    onDismiss: () -> Unit,
    onSelectAccount: (MailAccount) -> Unit,
    onSaveAccount: (MailAccount) -> Unit,
    onUpdateConfig: ((LiquidGlassConfig) -> LiquidGlassConfig) -> Unit
) {
    var selectedTab by remember(state.studioInitialTab) { mutableIntStateOf(state.studioInitialTab) }
    val tabs = listOf("Accounts & Pill", "Layout & Glass", "Rules & Haptics")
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
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Liquid Glass Studio",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = GlassCyanRim
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontSize = 12.sp) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            Text("Connected Accounts", fontWeight = FontWeight.SemiBold, color = GlassCyanRim)
                            Spacer(Modifier.height(6.dp))
                            if (state.accounts.isEmpty()) {
                                Text(
                                    text = "No accounts connected yet. Enter your IMAP/SMTP details below.",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 12.sp
                                )
                            }
                            state.accounts.forEach { acc ->
                                val active = acc.id == state.activeAccount?.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (active) GlassCyanRim.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, if (active) GlassCyanRim else Color.White.copy(alpha = 0.15f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable { onSelectAccount(acc) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(acc.displayName, fontWeight = FontWeight.Bold, color = Color.White)
                                            Text(acc.email, fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                                        }
                                        if (active) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = GlassCyanRim)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            AddAccountMiniForm(onSaveAccount = onSaveAccount)
                        }

                        item {
                            Text("User Identity Pill Style", fontWeight = FontWeight.SemiBold, color = GlassCyanRim)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UserPillStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = state.config.userPillStyle == style,
                                        onClick = { onUpdateConfig { it.copy(userPillStyle = style) } },
                                        label = { Text(style.label, fontSize = 12.sp) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GlassCyanRim.copy(alpha = 0.28f),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        item {
                            Text("Top Bar Alignment", fontWeight = FontWeight.SemiBold, color = GlassCyanRim)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TopBarAlignment.entries.forEach { align ->
                                    FilterChip(
                                        selected = state.config.topBarAlignment == align,
                                        onClick = { onUpdateConfig { it.copy(topBarAlignment = align) } },
                                        label = { Text(align.label, fontSize = 12.sp) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GlassCyanRim.copy(alpha = 0.28f),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            StudioToggleRow(
                                title = "Pull Down to Refresh",
                                checked = state.config.pullToRefreshEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(pullToRefreshEnabled = v) } }
                            )
                            StudioToggleRow(
                                title = "Top Manual Refresh Icon",
                                checked = state.config.showManualRefreshIcon,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(showManualRefreshIcon = v) } }
                            )
                            StudioToggleRow(
                                title = "Auto-Hide Bottom Pill on Scroll",
                                checked = state.config.autoHideBottomPill,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(autoHideBottomPill = v) } }
                            )
                            StudioToggleRow(
                                title = "Reflect Logo Color Glow",
                                checked = state.config.reflectLogoColorGlow,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(reflectLogoColorGlow = v) } }
                            )
                        }

                        item {
                            Text("Bottom Pill Label Mode", fontWeight = FontWeight.SemiBold, color = GlassCyanRim)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillLabelMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = state.config.pillLabelMode == mode,
                                        onClick = { onUpdateConfig { it.copy(pillLabelMode = mode) } },
                                        label = { Text(mode.label, fontSize = 11.sp) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GlassCyanRim.copy(alpha = 0.28f),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        item {
                            Text("Search Bar Placement", fontWeight = FontWeight.SemiBold, color = GlassCyanRim)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SearchPlacement.entries.forEach { place ->
                                    FilterChip(
                                        selected = state.config.searchPlacement == place,
                                        onClick = { onUpdateConfig { it.copy(searchPlacement = place) } },
                                        label = { Text(place.label, fontSize = 12.sp) },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GlassCyanRim.copy(alpha = 0.28f),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        item {
                            Text("Pill Contents & Order (Left / Right)", fontWeight = FontWeight.SemiBold, color = GlassCyanRim)
                            Spacer(Modifier.height(6.dp))
                            val ordered = state.config.enabledPillFolders
                            MailFolder.entries.forEach { folder ->
                                val idx = ordered.indexOf(folder)
                                val isEnabled = idx >= 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = isEnabled,
                                            onCheckedChange = { checked ->
                                                onUpdateConfig { cfg ->
                                                    val next = cfg.enabledPillFolders.toMutableList()
                                                    if (checked && !next.contains(folder)) next.add(folder)
                                                    if (!checked && next.size > 1) next.remove(folder)
                                                    cfg.copy(enabledPillFolders = next)
                                                }
                                            }
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(folder.displayName, color = Color.White, fontSize = 13.sp)
                                    }

                                    if (isEnabled) {
                                        Row {
                                            IconButton(
                                                enabled = idx > 0,
                                                onClick = {
                                                    onUpdateConfig { cfg ->
                                                        val list = cfg.enabledPillFolders.toMutableList()
                                                        val item = list.removeAt(idx)
                                                        list.add(idx - 1, item)
                                                        cfg.copy(enabledPillFolders = list)
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move Left", tint = Color.White)
                                            }
                                            IconButton(
                                                enabled = idx < ordered.lastIndex,
                                                onClick = {
                                                    onUpdateConfig { cfg ->
                                                        val list = cfg.enabledPillFolders.toMutableList()
                                                        val item = list.removeAt(idx)
                                                        list.add(idx + 1, item)
                                                        cfg.copy(enabledPillFolders = list)
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move Right", tint = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            StudioToggleRow(
                                title = "Push Notifications",
                                checked = state.config.notificationsEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(notificationsEnabled = v) } }
                            )
                            StudioToggleRow(
                                title = "Liquid Glass Sound Effects",
                                checked = state.config.soundEffectsEnabled,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(soundEffectsEnabled = v) } }
                            )

                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Vibration Intensity: ${(state.config.vibrationIntensity * 100).toInt()}%",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                            Slider(
                                value = state.config.vibrationIntensity,
                                onValueChange = { v -> onUpdateConfig { it.copy(vibrationIntensity = v) } },
                                valueRange = 0f..1f
                            )
                        }

                        item {
                            CategoryRuleEditor(
                                rules = state.config.categoryRules,
                                onAddRule = { rule ->
                                    onUpdateConfig { it.copy(categoryRules = it.categoryRules + rule) }
                                },
                                onDeleteRule = { id ->
                                    onUpdateConfig { it.copy(categoryRules = it.categoryRules.filterNot { r -> r.id == id }) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AddAccountMiniForm(onSaveAccount: (MailAccount) -> Unit) {
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var imapHost by remember { mutableStateOf("imap.gmail.com") }
    var smtpHost by remember { mutableStateOf("smtp.gmail.com") }
    var formError by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Connect IMAP / SMTP Account", fontWeight = FontWeight.SemiBold, color = Color.White)
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; formError = null },
                label = { Text("Email Address") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; formError = null },
                label = { Text("App Password") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = imapHost,
                    onValueChange = { imapHost = it },
                    label = { Text("IMAP Host") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = smtpHost,
                    onValueChange = { smtpHost = it },
                    label = { Text("SMTP Host") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            if (formError != null) {
                Text(formError!!, color = DangerRedGlow, fontSize = 12.sp)
            }
            Button(
                onClick = {
                    val trimmedEmail = email.trim()
                    if (trimmedEmail.isBlank() || password.isBlank()) {
                        formError = "Please enter both your email address and App Password."
                    } else {
                        runCatching {
                            onSaveAccount(
                                MailAccount(
                                    email = trimmedEmail,
                                    displayName = displayName.trim().ifBlank { trimmedEmail.substringBefore("@") },
                                    imapHost = imapHost.trim().ifBlank { "imap.gmail.com" },
                                    smtpHost = smtpHost.trim().ifBlank { "smtp.gmail.com" },
                                    password = password
                                )
                            )
                            displayName = ""
                            email = ""
                            password = ""
                            formError = null
                        }.onFailure { err ->
                            formError = "Could not save account: ${err.localizedMessage ?: "Unknown error"}"
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GlassCyanRim, contentColor = Color.Black),
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save & Connect", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CategoryRuleEditor(
    rules: List<CategoryRedirectRule>,
    onAddRule: (CategoryRedirectRule) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    var pattern by remember { mutableStateOf("") }
    var targetFolder by remember { mutableStateOf(MailFolder.ARCHIVE) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Category Redirect Rules", fontWeight = FontWeight.SemiBold, color = GlassCyanRim)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = pattern,
                onValueChange = { pattern = it },
                label = { Text("Sender or keyword") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
                val vals = MailFolder.entries
                targetFolder = vals[(vals.indexOf(targetFolder) + 1) % vals.size]
            }) {
                Text("→ ${targetFolder.displayName}", color = GlassCyanRim)
            }
        }
        Button(
            onClick = {
                if (pattern.isNotBlank()) {
                    onAddRule(
                        CategoryRedirectRule(
                            name = pattern.trim(),
                            senderOrKeywordPattern = pattern.trim(),
                            targetFolder = targetFolder
                        )
                    )
                    pattern = ""
                }
            },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Redirect Rule")
        }

        rules.forEach { r ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "\"${r.senderOrKeywordPattern}\" → ${r.targetFolder.displayName}",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
                TextButton(onClick = { onDeleteRule(r.id) }) {
                    Text("Remove", color = DangerRedGlow, fontSize = 12.sp)
                }
            }
        }
    }
}
