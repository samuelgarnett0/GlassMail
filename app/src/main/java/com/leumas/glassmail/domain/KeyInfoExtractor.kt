package com.leumas.glassmail.domain

import com.leumas.glassmail.model.KeyInfoChip

object KeyInfoExtractor {

    private val timeWindowRegex = Regex(
        """(?i)(?:between\s+|from\s+)?(\d{1,2}[:.]\d{2}\s*(?:am|pm)?\s*(?:-|to|and|–)\s*\d{1,2}[:.]\d{2}\s*(?:am|pm)?)"""
    )

    private val deliveryPhraseRegex = Regex(
        """(?i)(arriving\s+(?:today|tomorrow|monday|tuesday|wednesday|thursday|friday|saturday|sunday)|out\s+for\s+delivery|delivered\s+today|dispatch(?:ed)?\s+today|estimated\s+delivery[:\s]+[A-Za-z0-9 ,]+)"""
    )

    private val trackingRegex = Regex(
        """\b([A-Z]{2}\d{9}[A-Z]{2}|1Z[0-9A-Z]{16}|[A-Z0-9]{12,18})\b"""
    )

    private val otpRegex = Regex(
        """(?i)(?:code|pin|otp|passcode)[:\s#-]+(\d{4,8})\b"""
    )

    private val amountRegex = Regex(
        """([£$€]\s?\d+(?:,\d{3})*(?:\.\d{2})?)"""
    )

    fun extract(subject: String, text: String): List<KeyInfoChip> {
        val combined = "$subject\n$text"
        val results = mutableListOf<KeyInfoChip>()

        timeWindowRegex.find(combined)?.let { match ->
            val window = match.groupValues[1].replace(Regex("""\s+"""), " ").trim()
            results.add(KeyInfoChip(label = "Window", value = window, type = "DELIVERY"))
        }

        if (results.none { it.type == "DELIVERY" }) {
            deliveryPhraseRegex.find(combined)?.let { match ->
                val phrase = match.value.trim().take(28)
                results.add(KeyInfoChip(label = "Delivery", value = phrase, type = "DELIVERY"))
            }
        }

        otpRegex.find(combined)?.let { match ->
            results.add(KeyInfoChip(label = "Code", value = match.groupValues[1], type = "CODE"))
        }

        if (results.size < 2) {
            trackingRegex.find(combined)?.let { match ->
                val raw = match.groupValues[1]
                if (raw.any { it.isDigit() } && raw.any { it.isLetter() }) {
                    results.add(KeyInfoChip(label = "Track", value = raw, type = "CODE"))
                }
            }
        }

        if (results.size < 2) {
            amountRegex.find(combined)?.let { match ->
                results.add(KeyInfoChip(label = "Total", value = match.groupValues[1].trim(), type = "AMOUNT"))
            }
        }

        return results.take(2)
    }
}
