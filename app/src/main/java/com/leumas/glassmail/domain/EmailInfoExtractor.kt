package com.leumas.glassmail.domain

data class ExtractedKeyPill(
    val label: String,
    val isUrgent: Boolean = false
)

object EmailInfoExtractor {

    private val deliveryWindowRegex = Regex(
        """(?i)\b(?:between|from)\s+(\d{1,2}[:.]\d{2}\s*(?:am|pm)?)\s+(?:and|to|-)\s+(\d{1,2}[:.]\d{2}\s*(?:am|pm)?)\b"""
    )
    private val arrivingRegex = Regex(
        """(?i)\b(out for delivery|arriving today|arriving tomorrow|delivered today|estimated delivery[^.,\n]{0,24})"""
    )
    private val trackingRegex = Regex(
        """(?i)\b(?:tracking(?:\s*(?:no|number|#|:))?|parcel\s*id|ref(?:erence)?[:#]?)\s*[:#-]?\s*([A-Z0-9]{8,22})\b"""
    )
    private val codeRegex = Regex(
        """(?i)\b(?:code|otp|verification|pin)\s*(?:is|:|-)?\s*(\d{4,8})\b"""
    )
    private val currencyRegex = Regex(
        """([£$€]\s?\d+(?:,\d{3})*(?:\.\d{2})?)"""
    )

    fun extractPills(subject: String, body: String, maxPills: Int = 2): List<ExtractedKeyPill> {
        val combined = "$subject\n$body"
        val pills = mutableListOf<ExtractedKeyPill>()

        deliveryWindowRegex.find(combined)?.let { m ->
            val start = m.groupValues[1].trim()
            val end = m.groupValues[2].trim()
            pills.add(ExtractedKeyPill("Slot $start–$end", isUrgent = true))
        }

        if (pills.size < maxPills) {
            arrivingRegex.find(combined)?.let { m ->
                val text = m.groupValues[1].trim().replaceFirstChar { it.uppercase() }
                if (pills.none { it.label.equals(text, ignoreCase = true) }) {
                    pills.add(ExtractedKeyPill(text, isUrgent = true))
                }
            }
        }

        if (pills.size < maxPills) {
            codeRegex.find(combined)?.let { m ->
                pills.add(ExtractedKeyPill("Code ${m.groupValues[1]}", isUrgent = true))
            }
        }

        if (pills.size < maxPills) {
            trackingRegex.find(combined)?.let { m ->
                val ref = m.groupValues[1].uppercase()
                val shortRef = if (ref.length > 10) "…${ref.takeLast(8)}" else ref
                pills.add(ExtractedKeyPill("Track $shortRef", isUrgent = false))
            }
        }

        if (pills.size < maxPills) {
            currencyRegex.find(combined)?.let { m ->
                pills.add(ExtractedKeyPill(m.groupValues[1].replace(" ", ""), isUrgent = false))
            }
        }

        return pills.take(maxPills)
    }
}
