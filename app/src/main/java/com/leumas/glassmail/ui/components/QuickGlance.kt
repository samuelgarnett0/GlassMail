package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.domain.DateSection
import com.leumas.glassmail.domain.EmailInfoExtractor
import com.leumas.glassmail.domain.SenderBrandResolver
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

/** "Quick glance": a sideways carousel of the emails that most need you, above the inbox. */
@Composable
fun QuickGlanceCarousel(
    emails: List<EmailMessage>,
    config: GlassThemeConfig,
    accentColor: Color,
    onOpen: (EmailMessage) -> Unit,
    onSummary: (EmailMessage) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 18.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("QUICK GLANCE", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(emails, key = { it.id }) { email ->
                GlanceCard(email, config, accentColor, onOpen, onSummary)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlanceCard(
    email: EmailMessage,
    config: GlassThemeConfig,
    accentColor: Color,
    onOpen: (EmailMessage) -> Unit,
    onSummary: (EmailMessage) -> Unit
) {
    val brand = remember(email.senderName, email.senderEmail) { SenderBrandResolver.resolve(email.senderName, email.senderEmail) }
    val logoUrl = rememberSenderLogo(email.senderEmail)
    var logoFailed by remember(logoUrl) { mutableStateOf(false) }
    val showLogo = logoUrl != null && !logoFailed
    val logoAccent = rememberLogoAccent(if (showLogo) logoUrl else null)
    val daylight = LocalGlassPalette.current.daylight
    val raw = logoAccent ?: brand.brandColor
    val tint = lerp(raw, Color.Black, 0.4f * daylight * raw.luminance())
    val pill = remember(email.id) { EmailInfoExtractor.extractPills(email.subject, email.body, maxPills = 1).firstOrNull() }

    Column(
        modifier = Modifier
            .width(232.dp)
            .height(124.dp)
            .opticalGlass(
                shape = RoundedCornerShape(20.dp),
                baseColor = Color(0xFF142434),
                glassOpacity = config.glassOpacity,
                refractionEnabled = config.refractionEnabled,
                glowIntensity = 0.35f,
                isHighlighted = email.isUnread,
                accentColor = tint
            )
            .background(tint.copy(alpha = 0.07f))
            .combinedClickable(onClick = { onOpen(email) }, onLongClick = { onSummary(email) })
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SenderAvatar(
                logoUrl = if (showLogo) logoUrl else null,
                badge = brand.shortBadge,
                brandColor = tint,
                size = 26.dp,
                onLogoError = { logoFailed = true }
            )
            Spacer(Modifier.width(8.dp))
            Text(
                email.senderName,
                color = tint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (email.isUnread) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(accentColor))
            }
        }
        Text(
            email.subject,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (pill != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(tint.copy(alpha = 0.15f))
                    .border(0.8.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(pill.label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        } else {
            Text(email.preview, color = TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp)
        }
    }
}

/** Tappable date section header ("Today", "Last week", "September", "2024"). */
@Composable
fun DateSectionHeader(
    section: DateSection,
    expanded: Boolean,
    count: Int,
    unread: Int,
    senderPreview: String,
    accentColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(if (expanded) 0f else -90f, label = "section_chevron")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggle() }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = TextSecondary,
            modifier = Modifier.size(20.dp).rotate(rotation)
        )
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(section.label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (!expanded && senderPreview.isNotBlank()) {
                Text(senderPreview, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (unread > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(accentColor.copy(alpha = 0.18f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text("$unread new", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(6.dp))
        }
        Text("$count", color = TextSecondary, fontSize = 12.sp)
    }
}
