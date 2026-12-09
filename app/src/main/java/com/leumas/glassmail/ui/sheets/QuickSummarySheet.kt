package com.leumas.glassmail.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.ui.theme.LocalGlassPalette
import com.leumas.glassmail.domain.EmailInfoExtractor
import com.leumas.glassmail.domain.SenderBrandResolver
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickSummarySheet(
    email: EmailMessage,
    accentColor: Color,
    onOpenFull: (EmailMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val brand = remember(email.senderName, email.senderEmail) {
        SenderBrandResolver.resolve(email.senderName, email.senderEmail)
    }
    val pills = remember(email.id, email.subject, email.body) {
        EmailInfoExtractor.extractPills(email.subject, email.body, maxPills = 3)
    }
    val cleanSummary = remember(email.body) {
        email.body.substringBefore("\n\n[IMAGES]\n")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(280)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LocalGlassPalette.current.sheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "QUICK SUMMARY",
                color = brand.brandColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = email.subject,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "From ${email.senderName}",
                color = TextSecondary,
                fontSize = 12.sp
            )

            if (pills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pills.forEach { pill ->
                        Surface(
                            color = brand.brandColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = pill.label,
                                color = brand.brandColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = cleanSummary.ifBlank { email.preview },
                color = TextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenFull(email)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color(0xFF04131D)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Full Email", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
