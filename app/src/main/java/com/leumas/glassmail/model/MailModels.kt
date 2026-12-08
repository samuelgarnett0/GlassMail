package com.leumas.glassmail.model

import java.time.LocalDate
import java.time.LocalDateTime

enum class MailDestination(val label: String) {
    INBOX("Inbox"),
    DRAFTS_SENT("Drafts / Sent"),
    SPAM("Spam"),
    BIN("Bin")
}

enum class MailCategory(val label: String, val description: String) {
    ALL("All Mail", "Everything in your inbox"),
    PRIMARY("Primary", "Personal & direct conversations"),
    UPDATES("Updates", "Orders, receipts & account notices"),
    PROMOTIONS("Promotions", "Offers, discounts & newsletters"),
    SOCIAL("Social", "Notifications & community alerts")
}

enum class QuickFilter {
    STARRED,
    READ,
    UNREAD
}

enum class FilterDisplayStyle(val label: String) {
    ICONS("Icons"),
    TEXT("Text"),
    BOTH("Both")
}

enum class SwipeSecondaryAction(val label: String) {
    ARCHIVE("Archive"),
    TOGGLE_READ("Mark Read / Unread"),
    STAR("Toggle Star")
}

enum class AccentPreset(val label: String, val hex: Long) {
    ICE_BLUE("Ice Blue", 0xFF56B4E9),
    FROST_TEAL("Frost Teal", 0xFF4ECDC4),
    SILVER_MIST("Silver Mist", 0xFFB8C7D9),
    WARM_AMBER("Warm Amber", 0xFFE5A93C),
    SOFT_LILAC("Soft Lilac", 0xFFA594F9)
}

enum class BackgroundPreset(val label: String, val hex: Long) {
    DEEP_OBSIDIAN("Deep Obsidian", 0xFF060B10),
    CHARCOAL_SLATE("Charcoal Slate", 0xFF0E1116),
    MIDNIGHT_INK("Midnight Ink", 0xFF05070C),
    GRAPHITE("Graphite", 0xFF14171C)
}

enum class PillScrollStyle(val label: String) {
    GLIDING("Gliding Pill"),
    SPRING_LENS("Spring Lens")
}

data class GlassCustomization(
    val refractionEnabled: Boolean = true,
    val glowIntensity: Float = 0.55f,
    val glassOpacity: Float = 0.80f,
    val cornerRadiusDp: Int = 20,
    val accentHex: Long = AccentPreset.ICE_BLUE.hex,
    val backgroundHex: Long = BackgroundPreset.DEEP_OBSIDIAN.hex,
    val pillScrollStyle: PillScrollStyle = PillScrollStyle.GLIDING,
    val autoHideFiltersOnScroll: Boolean = true,
    val filterDisplayStyle: FilterDisplayStyle = FilterDisplayStyle.ICONS,
    val swipeSecondaryAction: SwipeSecondaryAction = SwipeSecondaryAction.ARCHIVE,
    val forceTwoColumnCards: Boolean = false
)

data class MailAccount(
    val id: String,
    val label: String,
    val email: String,
    val isSignedIn: Boolean
)

data class EmailMessage(
    val id: String,
    val senderName: String,
    val senderEmail: String,
    val subject: String,
    val preview: String,
    val body: String,
    val timestamp: LocalDateTime,
    val isUnread: Boolean,
    val isStarred: Boolean,
    val isDirectPersonal: Boolean = false,
    val destination: MailDestination = MailDestination.INBOX,
    val category: MailCategory = MailCategory.PRIMARY,
    val isDraft: Boolean = false
) {
    val dateGroup: LocalDate get() = timestamp.toLocalDate()
}

/**
 * Stacked ONLY when multiple emails share BOTH the same day AND the same sender!
 */
data class SenderDayCardStack(
    val date: LocalDate,
    val senderKey: String,
    val emails: List<EmailMessage>
)
