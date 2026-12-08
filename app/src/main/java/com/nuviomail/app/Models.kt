package com.nuviomail.app

import java.util.UUID

enum class MailFolder(val label: String, val imapKeywords: List<String>) {
    INBOX("Inbox", listOf("INBOX")),
    DRAFTS("Drafts", listOf("[Gmail]/Drafts", "Drafts", "Draft")),
    SPAM("Spam", listOf("[Gmail]/Spam", "Spam", "Junk", "Bulk Mail")),
    BIN("Bin", listOf("[Gmail]/Trash", "Bin", "Trash", "Deleted", "Deleted Items"))
}

enum class SwipeAction(val label: String) {
    DELETE("Move to Bin"),
    TOGGLE_READ("Toggle Read/Unread"),
    STAR("Star / Flag"),
    SPAM("Mark as Spam")
}

enum class CardDensity(val label: String, val verticalPaddingDp: Int, val spacingDp: Int) {
    COMPACT("Compact", 10, 8),
    COZY("Cozy", 14, 10),
    SPACIOUS("Spacious", 18, 14)
}

data class EmailAccount(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val email: String,
    val password: String,
    val imapHost: String,
    val imapPort: Int = 993,
    val smtpHost: String,
    val smtpPort: Int = 465,
    val avatarColorHex: Long = 0xFF38BDF8
) {
    val initials: String
        get() = displayName.trim().split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { email.take(2).uppercase() }
}

data class EmailMessage(
    val uid: Long,
    val messageNumber: Int,
    val senderName: String,
    val senderEmail: String,
    val subject: String,
    val snippet: String,
    val bodyText: String,
    val bodyHtml: String?,
    val dateFormatted: String,
    val timestamp: Long,
    val isRead: Boolean,
    val isStarred: Boolean,
    val folder: MailFolder,
    val isAutoFlaggedSpam: Boolean = false
)

data class UiCustomization(
    val amoledBlack: Boolean = false,
    val glassOpacity: Float = 0.72f,
    val dockOpacity: Float = 0.84f,
    val headerOpacity: Float = 0.78f,
    val cornerRadiusDp: Int = 18,
    val density: CardDensity = CardDensity.COZY,
    val accentColorHex: Long = 0xFF38BDF8,
    val showAvatars: Boolean = true,
    val previewLines: Int = 2,
    val autoFilterSpam: Boolean = true,
    val swipeLeftAction: SwipeAction = SwipeAction.DELETE,
    val swipeRightAction: SwipeAction = SwipeAction.TOGGLE_READ,
    val visibleFolders: List<MailFolder> = listOf(
        MailFolder.INBOX,
        MailFolder.DRAFTS,
        MailFolder.SPAM,
        MailFolder.BIN
    )
)
