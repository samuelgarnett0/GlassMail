package com.leumas.glassmail.domain

import androidx.compose.ui.graphics.Color
import kotlin.math.absoluteValue

data class SenderBrandSpec(
    val shortBadge: String,
    val brandColor: Color,
    val watermarkAlpha: Float = 0.08f
)

object SenderBrandResolver {

    fun resolve(senderName: String, senderEmail: String): SenderBrandSpec {
        val key = "${senderName.lowercase()} ${senderEmail.lowercase()}"

        return when {
            "royalmail" in key || "royal mail" in key -> SenderBrandSpec(
                shortBadge = "RM",
                brandColor = Color(0xFFE53935)
            )
            "clearpay" in key -> SenderBrandSpec(
                shortBadge = "CP",
                brandColor = Color(0xFFB2FCE4)
            )
            "vistaprint" in key -> SenderBrandSpec(
                shortBadge = "VP",
                brandColor = Color(0xFF00A69C)
            )
            "steampowered" in key || "steam" in key -> SenderBrandSpec(
                shortBadge = "ST",
                brandColor = Color(0xFF66C0F4)
            )
            "amazon" in key -> SenderBrandSpec(
                shortBadge = "AZ",
                brandColor = Color(0xFFFF9900)
            )
            "github" in key -> SenderBrandSpec(
                shortBadge = "GH",
                brandColor = Color(0xFFC9D1D9)
            )
            "google" in key -> SenderBrandSpec(
                shortBadge = "G",
                brandColor = Color(0xFF4285F4)
            )
            "outlook" in key || "microsoft" in key -> SenderBrandSpec(
                shortBadge = "OL",
                brandColor = Color(0xFF0078D4)
            )
            else -> {
                val palette = listOf(
                    Color(0xFF4FD1FF),
                    Color(0xFFE5B869),
                    Color(0xFF7CF5B8),
                    Color(0xFFB794F6),
                    Color(0xFFFF7B9C)
                )
                val idx = key.hashCode().absoluteValue % palette.size
                val initials = senderName
                    .trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .map { it.first().uppercaseChar() }
                    .joinToString("")
                    .ifBlank { "?" }

                SenderBrandSpec(
                    shortBadge = initials,
                    brandColor = palette[idx]
                )
            }
        }
    }
}
