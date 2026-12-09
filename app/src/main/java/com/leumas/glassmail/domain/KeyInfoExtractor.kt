package com.leumas.glassmail.domain

import com.leumas.glassmail.model.KeyInfoChip

/** Key facts stored with each synced email; same rules as the pills shown on cards. */
object KeyInfoExtractor {
    fun extract(subject: String, text: String): List<KeyInfoChip> =
        EmailInfoExtractor.extractPills(subject, text, maxPills = 3).map { pill ->
            val kind = pill.label.substringBefore(' ')
            KeyInfoChip(
                label = kind,
                value = pill.label,
                type = when (kind) {
                    "Code" -> "CODE"
                    "Slot", "Arriving", "Out", "Delivered", "Estimated" -> "DELIVERY"
                    "Track" -> "CODE"
                    else -> if (pill.label.any { it == '£' || it == '$' || it == '€' }) "AMOUNT" else "INFO"
                }
            )
        }
}
