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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leumas.glassmail.model.FetchFrequencyOption
import com.leumas.glassmail.model.ImageAutoDownloadThreshold
import com.leumas.glassmail.model.SyncStorageConfig
import com.leumas.glassmail.ui.components.opticalGlass
import com.leumas.glassmail.ui.theme.TextPrimary
import com.leumas.glassmail.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SyncStorageSettingsSheet(
    config: SyncStorageConfig,
    usedStorageMb: Float,
    accentColor: Color,
    onUpdateConfig: (SyncStorageConfig) -> Unit,
    onClearCache: () -> Unit,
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
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Sync & Local Storage",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .opticalGlass(
                        shape = RoundedCornerShape(20.dp),
                        baseColor = Color(0xFF111E2B),
                        glassOpacity = 0.9f,
                        refractionEnabled = true,
                        glowIntensity = 0.14f,
                        accentColor = accentColor
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Background Fetch Frequency",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Checks only for brand-new emails after initial historic sync.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FetchFrequencyOption.entries.forEach { option ->
                        FilterChip(
                            selected = config.fetchFrequency == option,
                            onClick = { onUpdateConfig(config.copy(fetchFrequency = option)) },
                            label = { Text(option.label, fontSize = 12.sp) }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .opticalGlass(
                        shape = RoundedCornerShape(20.dp),
                        baseColor = Color(0xFF111E2B),
                        glassOpacity = 0.9f,
                        refractionEnabled = true,
                        glowIntensity = 0.14f,
                        accentColor = accentColor
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Local Storage Limit",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${"%.1f".format(usedStorageMb)} / ${config.storageLimitMb} MB",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Slider(
                    value = config.storageLimitMb.toFloat(),
                    onValueChange = { onUpdateConfig(config.copy(storageLimitMb = it.toInt())) },
                    valueRange = 50f..2000f
                )

                OutlinedButton(
                    onClick = onClearCache,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Local Mail Cache", fontSize = 12.sp)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .opticalGlass(
                        shape = RoundedCornerShape(20.dp),
                        baseColor = Color(0xFF111E2B),
                        glassOpacity = 0.9f,
                        refractionEnabled = true,
                        glowIntensity = 0.14f,
                        accentColor = accentColor
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Email Image Auto-Download",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Emails newer than this threshold download all images automatically. Older emails skip heavy imagery until opened.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ImageAutoDownloadThreshold.entries.forEach { threshold ->
                        FilterChip(
                            selected = config.imageAgeThreshold == threshold,
                            onClick = { onUpdateConfig(config.copy(imageAgeThreshold = threshold)) },
                            label = { Text(threshold.label, fontSize = 12.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Load older images when opened",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                    Switch(
                        checked = config.downloadOlderImagesOnTap,
                        onCheckedChange = {
                            onUpdateConfig(config.copy(downloadOlderImagesOnTap = it))
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
