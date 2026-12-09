package com.leumas.glassmail.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.domain.EmailHtmlFormatter
import com.leumas.glassmail.domain.EmailInfoExtractor
import com.leumas.glassmail.ui.components.KeyInfoPill
import com.leumas.glassmail.domain.SenderBrandResolver
import com.leumas.glassmail.model.AppBackgroundPreset
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.ui.components.EmailBodyView
import com.leumas.glassmail.ui.components.SenderAvatar
import com.leumas.glassmail.ui.components.rememberSenderLogo
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import java.time.format.DateTimeFormatter

/** Full-screen email reader: fixed header, the email body scrolls in its own web view. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun EmailReaderScreen(
    email: EmailMessage,
    preset: AppBackgroundPreset,
    accentColor: Color,
    autoLoadImages: Boolean,
    allowLoadImagesOnTap: Boolean,
    onBack: () -> Unit,
    onReply: (EmailMessage) -> Unit,
    onArchive: (EmailMessage) -> Unit,
    onDelete: (EmailMessage) -> Unit,
    onToggleStar: (EmailMessage) -> Unit,
    onToggleSpam: (EmailMessage) -> Unit = {}
) {
    val brand = remember(email.senderName, email.senderEmail) {
        SenderBrandResolver.resolve(email.senderName, email.senderEmail)
    }
    val logoUrl = rememberSenderLogo(email.senderEmail)
    var logoFailed by remember(logoUrl) { mutableStateOf(false) }
    var imagesOn by remember(email.id) { mutableStateOf(autoLoadImages) }
    val hasHtml = !email.htmlBody.isNullOrBlank()
    val hasRemoteImages = remember(email.htmlBody) { EmailHtmlFormatter.hasRemoteImages(email.htmlBody) }

    GlassScreen(
        title = "",
        preset = preset,
        accentColor = accentColor,
        onBack = onBack,
        actions = {
            IconButton(onClick = { onToggleStar(email) }) {
                Icon(
                    if (email.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "Star",
                    tint = if (email.isStarred) Color(0xFFFFD166) else TextSecondary
                )
            }
            val isSpam = email.destination == com.leumas.glassmail.model.MailDestination.SPAM
            IconButton(onClick = { onToggleSpam(email); onBack() }) {
                Icon(
                    if (isSpam) Icons.Outlined.GppGood else Icons.Outlined.Report,
                    contentDescription = if (isSpam) "Not spam" else "Mark as spam",
                    tint = if (isSpam) accentColor else TextSecondary
                )
            }
            IconButton(onClick = { onArchive(email); onBack() }) {
                Icon(Icons.Outlined.Archive, contentDescription = "Archive", tint = TextSecondary)
            }
            IconButton(onClick = { onDelete(email); onBack() }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Move to Bin", tint = Color(0xFFFF6B81))
            }
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = email.subject,
                color = TextPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 26.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            val pills = remember(email.id) {
                EmailInfoExtractor.extractPills(email.subject, email.body, maxPills = 4, html = email.htmlBody, senderEmail = email.senderEmail)
            }
            if (pills.isNotEmpty()) {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pills.forEach { KeyInfoPill(it, tint = accentColor, fontSize = 12.sp) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SenderAvatar(
                    logoUrl = logoUrl.takeIf { !logoFailed },
                    badge = brand.shortBadge,
                    brandColor = brand.brandColor,
                    size = 42.dp,
                    onLogoError = { logoFailed = true }
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        email.senderName,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${email.senderEmail} • ${email.timestamp.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"))}",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (hasRemoteImages && !imagesOn && allowLoadImagesOnTap) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.1f))
                        .clickable { imagesOn = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Images are hidden for older emails. Tap to show them.",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = if (hasHtml) 8.dp else 0.dp)
                .then(
                    if (hasHtml) {
                        Modifier
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                            .background(Color.White)
                    } else {
                        Modifier
                    }
                )
        ) {
            EmailBodyView(
                htmlBody = email.htmlBody,
                plainBody = email.body,
                loadRemoteImages = imagesOn,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = { onReply(email) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF04131D)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reply", fontWeight = FontWeight.Bold)
            }
        }
    }
}
