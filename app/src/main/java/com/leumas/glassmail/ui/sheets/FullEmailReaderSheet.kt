package com.leumas.glassmail.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.leumas.glassmail.domain.SenderBrandResolver
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullEmailReaderSheet(
    email: EmailMessage,
    accentColor: Color,
    allowLoadImagesOnTap: Boolean = true,
    onReply: (EmailMessage) -> Unit,
    onArchive: (EmailMessage) -> Unit,
    onDelete: (EmailMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val brand = remember(email.senderName, email.senderEmail) {
        SenderBrandResolver.resolve(email.senderName, email.senderEmail)
    }

    val parts = remember(email.body) { email.body.split("\n\n[IMAGES]\n", limit = 2) }
    val cleanBody = parts.getOrElse(0) { email.body }
    val imageUrls = remember(parts) {
        parts.getOrNull(1)
            ?.lines()
            ?.map { it.trim() }
            ?.filter { it.startsWith("http", ignoreCase = true) }
            .orEmpty()
    }
    var userRequestedImages by remember(email.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0A141E)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(brand.brandColor.copy(alpha = 0.22f))
                        .border(1.dp, brand.brandColor.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = brand.shortBadge,
                        color = brand.brandColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = email.senderName,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${email.senderEmail} • ${email.timestamp.format(DateTimeFormatter.ofPattern("dd MMM, HH:mm"))}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = { onArchive(email); onDismiss() }) {
                    Icon(Icons.Outlined.Archive, contentDescription = "Archive", tint = TextSecondary)
                }
                IconButton(onClick = { onDelete(email); onDismiss() }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFFF6B81))
                }
            }

            Text(
                text = email.subject,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = cleanBody,
                color = TextPrimary,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )

            if (imageUrls.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Email Imagery (${imageUrls.size})",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    imageUrls.forEach { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = "Email image",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                }
            } else if (allowLoadImagesOnTap && !userRequestedImages && email.body.contains("http", ignoreCase = true)) {
                val inlineUrls = remember(email.body) {
                    Regex("""https?://[^\s"'<>]+\.(?:png|jpe?g|gif|webp)""", RegexOption.IGNORE_CASE)
                        .findAll(email.body)
                        .map { it.value }
                        .distinct()
                        .toList()
                }
                if (inlineUrls.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { userRequestedImages = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Load ${inlineUrls.size} image(s) from older email")
                    }
                }
            }

            if (userRequestedImages) {
                val inlineUrls = remember(email.body) {
                    Regex("""https?://[^\s"'<>]+\.(?:png|jpe?g|gif|webp)""", RegexOption.IGNORE_CASE)
                        .findAll(email.body)
                        .map { it.value }
                        .distinct()
                        .toList()
                }
                inlineUrls.forEach { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = "Loaded image",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }

            Button(
                onClick = { onReply(email) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF04131D)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Reply, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reply", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
