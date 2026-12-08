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
    ICONS("Icons Only"),
    TEXT("Text Only"),
    BOTH("Icons & Text")
}

enum class SwipeSecondaryAction(val label: String) {
    ARCHIVE("Archive"),
    TOGGLE_READ("Mark Read / Unread"),
    STAR("Toggle Star")
}

data class GlassCustomization(
    val refractionEnabled: Boolean = true,
    val glowIntensity: Float = 0.55f,
    val glassOpacity: Float = 0.80f,
    val autoHideFiltersOnScroll: Boolean = true,
    val filterDisplayStyle: FilterDisplayStyle = FilterDisplayStyle.ICONS,
    val swipeSecondaryAction: SwipeSecondaryAction = SwipeSecondaryAction.ARCHIVE,
    val forceTwoColumnCards: Boolean = false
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
 * Represents either a single email or a dilated stack of multiple emails on the same day.
 */
data class DayEmailStack(
    val date: LocalDate,
    val emails: List<EmailMessage>
)
