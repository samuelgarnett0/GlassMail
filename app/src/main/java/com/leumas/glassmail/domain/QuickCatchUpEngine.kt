package com.leumas.glassmail.domain

import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.MailDestination
import java.time.Duration
import java.time.LocalDateTime

object QuickCatchUpEngine {

    private val highPriorityKeywords = listOf(
        "urgent", "action required", "invoice", "receipt", "delivery",
        "dispatch", "security", "verification", "booking", "appointment",
        "payment", "statement", "confirm", "reply", "important", "off"
    )

    fun pickImportantEmails(
        emails: List<EmailMessage>,
        now: LocalDateTime = LocalDateTime.now(),
        maxItems: Int = 6
    ): List<EmailMessage> {
        return emails
            .filter { it.destination == MailDestination.INBOX }
            .map { email -> email to scoreEmail(email, now) }
            .filter { (_, score) -> score >= 25 }
            .sortedByDescending { (_, score) -> score }
            .take(maxItems)
            .map { (email, _) -> email }
    }

    fun scoreEmail(email: EmailMessage, now: LocalDateTime = LocalDateTime.now()): Int {
        var score = 0
        if (email.isUnread) score += 35
        if (email.isStarred) score += 30
        if (email.isDirectPersonal) score += 25

        val hoursOld = Duration.between(email.timestamp, now).toHours().coerceAtLeast(0)
        score += when {
            hoursOld <= 6 -> 25
            hoursOld <= 24 -> 18
            hoursOld <= 72 -> 10
            else -> 0
        }

        val combined = "${email.subject} ${email.preview}".lowercase()
        val hits = highPriorityKeywords.count { combined.contains(it) }
        score += (hits * 12).coerceAtMost(36)

        return score
    }
}
