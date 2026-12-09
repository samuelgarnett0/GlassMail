package com.leumas.glassmail.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.leumas.glassmail.data.remote.AppUpdate
import com.leumas.glassmail.data.remote.AppUpdater
import com.leumas.glassmail.data.remote.UpdateStatus
import com.leumas.glassmail.domain.Release
import com.leumas.glassmail.ui.screens.ReleaseNotes
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.ui.theme.OnAccent
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

/** Small glass pill at the top of the Inbox: "Update available · v0.7.0". Tap to see what's new. */
@Composable
fun UpdatePill(
    update: AppUpdate,
    status: UpdateStatus,
    accentColor: Color,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "update_pulse").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "update_dot"
    )
    val label = when (status) {
        is UpdateStatus.Downloading -> "Downloading update… ${(status.progress * 100).toInt()}%"
        is UpdateStatus.Ready -> "Update ready to install"
        is UpdateStatus.NeedsPermission -> "Allow installs to finish updating"
        else -> "Update available · v${update.versionName}"
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.18f).compositeOverSheet())
            .border(1.dp, accentColor.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .graphicsLayer { alpha = pulse }
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(2.dp))
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Hide", tint = TextSecondary, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun Color.compositeOverSheet(): Color {
    val sheet = LocalGlassPalette.current.sheet
    return androidx.compose.ui.graphics.Color(
        red = red * alpha + sheet.red * (1 - alpha),
        green = green * alpha + sheet.green * (1 - alpha),
        blue = blue * alpha + sheet.blue * (1 - alpha),
        alpha = maxOf(sheet.alpha, 0.92f)
    )
}

/** What's in the update, with the button that downloads and installs it. */
@Composable
fun UpdateSheet(
    update: AppUpdate,
    status: UpdateStatus,
    currentVersion: String,
    accentColor: Color,
    onUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(LocalGlassPalette.current.sheet)
                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Update available", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "v$currentVersion → v${update.versionName}" +
                            if (update.sizeBytes > 0) " · ${"%.1f".format(update.sizeBytes / 1_048_576f)} MB" else "",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                ReleaseNotes(Release(update.versionName, update.date, update.title, update.notes), accentColor)
            }
            Spacer(Modifier.height(14.dp))

            when (status) {
                is UpdateStatus.Downloading -> {
                    LinearProgressIndicator(
                        progress = { status.progress },
                        color = accentColor,
                        trackColor = accentColor.copy(alpha = 0.18f),
                        modifier = Modifier.fillMaxWidth().clip(CircleShape)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Downloading… ${(status.progress * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
                }
                is UpdateStatus.NeedsPermission -> StatusNote(
                    "Android needs you to allow GlassMail to install apps. Switch it on in the screen that opened, " +
                        "come back, then tap Install."
                )
                is UpdateStatus.SignatureMismatch -> StatusNote(
                    "This version is signed with GlassMail's new update key, and the copy on your phone isn't. " +
                        "Android won't update across keys, so uninstall GlassMail and install this version once from GitHub. " +
                        "From then on, updates install right here."
                )
                is UpdateStatus.Failed -> StatusNote(status.message)
                else -> Unit
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (status is UpdateStatus.Downloading) {
                    TextButton(onClick = onCancelDownload) { Text("Cancel", color = TextSecondary) }
                } else {
                    TextButton(onClick = onDismiss) { Text("Later", color = TextSecondary) }
                }
                Spacer(Modifier.width(6.dp))
                when (status) {
                    is UpdateStatus.SignatureMismatch -> Button(
                        onClick = { AppUpdater.releasesPage(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = OnAccent)
                    ) { Text("Open GitHub", fontWeight = FontWeight.SemiBold) }
                    is UpdateStatus.Downloading -> Unit
                    else -> Button(
                        onClick = onUpdate,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = OnAccent)
                    ) {
                        Text(
                            when (status) {
                                is UpdateStatus.Ready, is UpdateStatus.NeedsPermission -> "Install"
                                is UpdateStatus.Failed -> "Try again"
                                else -> "Update now"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusNote(text: String) {
    Text(
        text,
        color = TextPrimary.copy(alpha = 0.85f),
        fontSize = 12.sp,
        lineHeight = 17.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x22FFB74D))
            .padding(10.dp)
    )
}
