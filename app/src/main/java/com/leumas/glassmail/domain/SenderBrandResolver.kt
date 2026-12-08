package com.leumas.glassmail.domain

import androidx.compose.ui.graphics.Color

data class SenderBrandStyle(
    val monogram: String,
    val accentColor: Color,
    val badgeBgColor: Color,
    val hasRecognizedBrand: Boolean
)

/**
 * Maps known senders to their authentic brand accent colours and badges.
 * Royal Mail uses Royal Mail red (#E31837), Clearpay uses mint (#B2FCE4),
 * Steam uses deep navy/ice (#66C0F4), etc. Unrecognized senders use the user's chosen accent.
 */
object SenderBrandResolver {

    fun resolve(senderName: String, senderEmail: String, fallbackAccent: Color): SenderBrandStyle {
        val key = "${senderName.lowercase()} ${senderEmail.lowercase()}"
        val monogram = senderName.trim().firstOrNull()?.uppercase() ?: "?"

        return when {
            "royal mail" in key || "royalmail" in key -> SenderBrandStyle(
                monogram = "RM",
                accentColor = Color(0xFFE31837),
                badgeBgColor = Color(0xFF361118),
                hasRecognizedBrand = true
            )
            "clearpay" in key -> SenderBrandStyle(
                monogram = "CP",
                accentColor = Color(0xFF7BE8C7),
                badgeBgColor = Color(0xFF102E28),
                hasRecognizedBrand = true
            )
            "vistaprint" in key -> SenderBrandStyle(
                monogram = "VP",
                accentColor = Color(0xFF43C6AC),
                badgeBgColor = Color(0xFF0E2B26),
                hasRecognizedBrand = true
            )
            "github" in key -> SenderBrandStyle(
                monogram = "GH",
                accentColor = Color(0xFFD0D7DE),
                badgeBgColor = Color(0xFF1C2128),
                hasRecognizedBrand = true
            )
            "steam" in key || "steampowered" in key -> SenderBrandStyle(
                monogram = "S",
                accentColor = Color(0xFF66C0F4),
                badgeBgColor = Color(0xFF12263A),
                hasRecognizedBrand = true
            )
            "amazon" in key -> SenderBrandStyle(
                monogram = "A",
                accentColor = Color(0xFFFF9900),
                badgeBgColor = Color(0xFF33220B),
                hasRecognizedBrand = true
            )
            "google" in key || "gmail" in key -> SenderBrandStyle(
                monogram = "G",
                accentColor = Color(0xFF6EA8FE),
                badgeBgColor = Color(0xFF122238),
                hasRecognizedBrand = true
            )
            "woolacotts" in key -> SenderBrandStyle(
                monogram = "HW",
                accentColor = Color(0xFF74B9FF),
                badgeBgColor = Color(0xFF122336),
                hasRecognizedBrand = true
            )
            else -> SenderBrandStyle(
                monogram = monogram,
                accentColor = fallbackAccent,
                badgeBgColor = fallbackAccent.copy(alpha = 0.16f),
                hasRecognizedBrand = false
            )
        }
    }
}
