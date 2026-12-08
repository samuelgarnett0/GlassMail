package com.leumas.glassmail.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class MailDestination(val label: String) {
    INBOX("Inbox"),
    DRAFTS_SENT("Sent"),
    SPAM("Spam"),
    BIN("Bin")
}

enum class MailCategory(val label: String) {
    ALL("All Mail"),
    PRIMARY("Primary"),
    UPDATES("Updates"),
    PROMOTIONS("Promotions"),
    SOCIAL("Social")
}

enum class QuickFilter(val label: String) {
    UNREAD("Unread"),
    STARRED("Starred"),
    READ("Read")
}

enum class SwipeSecondaryAction(val label: String) {
    ARCHIVE("Archive"),
    TOGGLE_READ("Read/Unread"),
    STAR("Star")
}

enum class MailProviderPreset(
    val displayName: String,
    val imapHost: String,
    val imapPort: Int,
    val smtpHost: String,
    val smtpPort: Int
) {
    GOOGLE("Google", "imap.gmail.com", 993, "smtp.gmail.com", 465),
    OUTLOOK("Outlook", "outlook.office365.com", 993, "smtp.office365.com", 587),
    ICLOUD("iCloud", "imap.mail.me.com", 993, "smtp.mail.me.com", 587),
    CUSTOM("Custom IMAP", "", 993, "", 465)
}

data class MailAccount(
    val id: String,
    val label: String,
    val email: String,
    val password: String = "",
    val imapHost: String = "imap.gmail.com",
    val imapPort: Int = 993,
    val smtpHost: String = "smtp.gmail.com",
    val smtpPort: Int = 465,
    val isSignedIn: Boolean = true
)

data class KeyInfoChip(
    val label: String,
    val value: String,
    val type: String
)

data class EmailMessage(
    val id: String,
    val accountEmail: String = "",
    val senderName: String,
    val senderEmail: String,
    val subject: String,
    val preview: String,
    val body: String,
    val htmlBody: String? = null,
    val imageUrls: List<String> = emptyList(),
    val keyInsights: List<KeyInfoChip> = emptyList(),
    val timestamp: LocalDateTime,
    val isUnread: Boolean = true,
    val isStarred: Boolean = false,
    val isDirectPersonal: Boolean = false,
    val category: MailCategory = MailCategory.PRIMARY,
    val destination: MailDestination = MailDestination.INBOX,
    val isDraft: Boolean = false
) {
    val dateGroup: String
        get() {
            val today = LocalDate.now()
            val msgDate = timestamp.toLocalDate()
            return when {
                msgDate == today -> "Today"
                msgDate == today.minusDays(1) -> "Yesterday"
                else -> msgDate.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
            }
        }

    val formattedTime: String
        get() = timestamp.format(DateTimeFormatter.ofPattern("HH:mm"))
}

data class SenderDayCardStack(
    val date: String,
    val senderKey: String,
    val emails: List<EmailMessage>
) {
    val topEmail: EmailMessage get() = emails.first()
    val count: Int get() = emails.size
    val hasUnread: Boolean get() = emails.any { it.isUnread }
}

data class GlassCustomization(
    val glassOpacity: Float = 0.84f,
    val refractionEnabled: Boolean = true,
    val glowIntensity: Float = 0.65f,
    val cornerRadiusDp: Int = 24,
    val accentColorHex: Long = 0xFF4FD1FFL,
    val swipeSecondaryAction: SwipeSecondaryAction = SwipeSecondaryAction.ARCHIVE
)
