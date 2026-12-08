package com.nuviomail.app

import java.util.UUID

enum class UserPillStyle(val label: String) {
    PIC_AND_NAME("Pic + Name"),
    NAME_ONLY("Name Only"),
    PIC_ONLY("Pic Only")
}

enum class TopBarAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class PillLabelMode(val label: String) {
    ACTIVE_ONLY("Active Only"),
    ALL_LABELS("All Labels"),
    ICONS_ONLY("Icons Only")
}

enum class SearchPlacement(val label: String) {
    TOP("Top"),
    BOTTOM("Bottom"),
    CORNER_ICON("Corner Icon")
}

enum class MailFolder(val displayName: String, val imapName: String) {
    INBOX("Inbox", "INBOX"),
    CATCH_UP("Catch Up", "INBOX"),
    STARRED("Starred", "INBOX"),
    SENT("Sent", "[Gmail]/Sent Mail"),
    DRAFTS("Drafts", "[Gmail]/Drafts"),
    ARCHIVE("Archive", "[Gmail]/All Mail"),
    SPAM("Spam", "[Gmail]/Spam"),
    TRASH("Trash", "[Gmail]/Trash")
}

enum class FilterChipType(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    STARRED("Starred"),
    VERIFICATION("Codes"),
    PARCELS("Parcels"),
    PAYMENTS("Payments"),
    BOOKINGS("Bookings"),
    ATTACHMENTS("Files")
}

enum class KeyInfoType(val label: String) {
    VERIFICATION_CODE("Verification Code"),
    PARCEL_TRACKING("Parcel Tracking"),
    PAYMENT_AMOUNT("Payment"),
    BOOKING("Booking")
}

data class ExtractedKeyInfo(
    val type: KeyInfoType,
    val label: String,
    val value: String,
    val secondaryValue: String? = null
)

data class InlineAttachment(
    val contentId: String,
    val mimeType: String,
    val base64Data: String
)

data class EmailAttachment(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val partIndex: Int
)

data class EmailMessage(
    val uid: Long,
    val accountId: String,
    val folder: MailFolder,
    val messageId: String,
    val senderName: String,
    val senderEmail: String,
    val senderDomain: String,
    val subject: String,
    val snippet: String,
    val plainBody: String,
    val htmlBody: String? = null,
    val inlineImages: List<InlineAttachment> = emptyList(),
    val attachments: List<EmailAttachment> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
    val isSuspectedSpam: Boolean = false,
    val spamScore: Int = 0,
    val spamReasons: List<String> = emptyList(),
    val unsubscribeUrl: String? = null,
    val unsubscribeMailto: String? = null,
    val keyInfoList: List<ExtractedKeyInfo> = emptyList(),
    val brandColorHex: String? = null,
    val logoLocalPath: String? = null
) {
    val hasUnsubscribe: Boolean
        get() = !unsubscribeUrl.isNullOrBlank() || !unsubscribeMailto.isNullOrBlank()
}

data class MailAccount(
    val id: String = UUID.randomUUID().toString(),
    val email: String,
    val displayName: String,
    val profilePicUrl: String? = null,
    val imapHost: String,
    val imapPort: Int = 993,
    val smtpHost: String,
    val smtpPort: Int = 587,
    val password: String,
    val useSsl: Boolean = true,
    val accentColorHex: String = "#38BDF8"
)

data class CategoryRedirectRule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val senderOrKeywordPattern: String,
    val targetFolder: MailFolder,
    val enabled: Boolean = true
)

data class CachedBrandLogo(
    val domain: String,
    val localPngPath: String,
    val vibrantColorHex: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class LiquidGlassConfig(
    val userPillStyle: UserPillStyle = UserPillStyle.PIC_AND_NAME,
    val topBarAlignment: TopBarAlignment = TopBarAlignment.LEFT,
    val pullToRefreshEnabled: Boolean = true,
    val showManualRefreshIcon: Boolean = false,
    val autoHideBottomPill: Boolean = true,
    val pillLabelMode: PillLabelMode = PillLabelMode.ACTIVE_ONLY,
    val enabledPillFolders: List<MailFolder> = listOf(
        MailFolder.INBOX,
        MailFolder.CATCH_UP,
        MailFolder.STARRED,
        MailFolder.SENT,
        MailFolder.ARCHIVE
    ),
    val reflectLogoColorGlow: Boolean = true,
    val ambientHeaderGlow: Boolean = true,
    val pullUpSubcategoriesEnabled: Boolean = true,
    val searchPlacement: SearchPlacement = SearchPlacement.TOP,
    val enabledFilterChips: List<FilterChipType> = FilterChipType.entries.toList(),
    val categoryRules: List<CategoryRedirectRule> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val vibrationIntensity: Float = 0.75f,
    val glassOpacity: Float = 0.22f,
    val chromaticDispersion: Float = 0.85f
)

data class MailUiState(
    val accounts: List<MailAccount> = emptyList(),
    val activeAccount: MailAccount? = null,
    val activeFolder: MailFolder = MailFolder.INBOX,
    val messages: List<EmailMessage> = emptyList(),
    val catchUpMessages: List<EmailMessage> = emptyList(),
    val selectedMessage: EmailMessage? = null,
    val showPlainTextInReader: Boolean = false,
    val activeFilter: FilterChipType = FilterChipType.ALL,
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingOlder: Boolean = false,
    val hasMoreOlderEmails: Boolean = true,
    val currentImapOffset: Int = 0,
    val config: LiquidGlassConfig = LiquidGlassConfig(),
    val isStudioOpen: Boolean = false,
    val studioInitialTab: Int = 0,
    val isComposerOpen: Boolean = false,
    val replyTarget: EmailMessage? = null,
    val statusBannerMessage: String? = null,
    val isOfflineMode: Boolean = false
)
