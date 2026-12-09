package com.leumas.glassmail.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.domain.ExtractedKeyPill
import com.leumas.glassmail.domain.PillAction
import java.time.ZoneId

/** A key info pill ("Refund £12.50", "Track …4567"). Tapping it runs its smart action. */
@Composable
fun KeyInfoPill(
    pill: ExtractedKeyPill,
    tint: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 11.sp
) {
    val context = LocalContext.current
    val action = pill.action
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(tint.copy(alpha = 0.16f))
            .border(0.8.dp, tint.copy(alpha = 0.45f), shape)
            .then(if (action != null) Modifier.clickable { runPillAction(context, action) } else Modifier)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (action != null) {
            Icon(action.icon(), contentDescription = action.description(), tint = tint, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(pill.label, color = tint, fontSize = fontSize, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun PillAction.icon(): ImageVector = when (this) {
    is PillAction.OpenUrl -> Icons.AutoMirrored.Rounded.OpenInNew
    is PillAction.Copy -> Icons.Rounded.ContentCopy
    is PillAction.Call -> Icons.Rounded.Call
    is PillAction.AddToCalendar -> Icons.Rounded.EventAvailable
}

private fun PillAction.description(): String = when (this) {
    is PillAction.OpenUrl -> "Open tracking"
    is PillAction.Copy -> "Copy"
    is PillAction.Call -> "Call"
    is PillAction.AddToCalendar -> "Add to calendar"
}

fun runPillAction(context: Context, action: PillAction) {
    try {
        when (action) {
            is PillAction.OpenUrl -> context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(action.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            is PillAction.Copy -> {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("GlassMail", action.text))
                Toast.makeText(context, "Copied ${action.text}", Toast.LENGTH_SHORT).show()
            }
            is PillAction.Call -> context.startActivity(
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${action.number}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            is PillAction.AddToCalendar -> {
                val zone = ZoneId.systemDefault()
                val begin = action.start.atZone(zone).toInstant().toEpochMilli()
                val end = action.start.plusMinutes(if (action.allDay) 24L * 60 else action.durationMinutes.toLong())
                    .atZone(zone).toInstant().toEpochMilli()
                context.startActivity(
                    Intent(Intent.ACTION_INSERT)
                        .setData(CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.Events.TITLE, action.title)
                        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
                        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, action.allDay)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app on this phone can do that", Toast.LENGTH_SHORT).show()
    }
}
