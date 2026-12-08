package com.nuviomail.app

import java.util.UUID

enum class MailFolder(val label: String, val imapKeywords: List<String>) {
    INBOX("Inbox", listOf("INBOX")),
    DRAFTS("Drafts", listOf("[Gmail]/Drafts", "Drafts", "Draft")),
    SPAM("Spam", listOf("[Gmail]/Spam", "Spam", "Junk", "Bulk Mail")),
    BIN("Bin", listOf("[Gmail]/Trash", "Bin", "Trash", "Deleted", "Deleted Items"))
}

enum class InboxSubBox(val label: String, val keywords: List<String>) {
    ALL("All Inbox", emptyList()),
    FINANCES("Finances", listOf("bank", "statement", "invoice", "receipt", "payment", "zilch", "klarna", "paypal", "monzo", "barclays", "hsbc", "lloyds", "natwest", "amex", "bill", "direct debit", "balance", "tax", "hmrc")),
    ORDERS("Orders", listOf("order", "shipped", "delivery", "dispatch", "tracking", "amazon", "ebay", "dpd", "royal mail", "evri", "hermes", "parcel", "argos", "currys")),
    PERSONAL("Personal", listOf("re:", "fwd:", "hi ", "hello ", "hey ", "thanks", "meeting", "invite"))
}

enum class InboxFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    STARRED("Starred"),
    BUNDLED("Bundled")
}

enum class SwipeAction(val label: String, val colorHex: Long) {
    NONE("Disabled", 0xFF64748B),
    TOGGLE_READ("Read / Unread", 0xFF38BDF8),
    STAR("Star / Flag", 0xFFFBBF24),
    ARCHIVE("Archive", 0xFF34D399),
    DELETE("Move to Bin", 0xFFFB7185),
    SPAM("Mark as Spam", 0xFFF97316)
}

enum class CardDensity(val label: String, val verticalPaddingDp: Int, val spacingDp: Int) {
    COMPACT("Compact", 10, 8),
    COZY("Cozy", 14, 10),
    SPACIOUS("Spacious", 18, 14)
}

enum class CatchUpCardShape(val label: String, val widthDp: Int, val heightDp: Int) {
    SQUARE("Square", 156, 156),
    PORTRAIT("Portrait", 148, 198)
}

enum class BackgroundMode(val label: String) {
    AMBIENT("Ambient Glow"),
    GRADIENT("Custom Gradient"),
    MONET("Monet Wallpaper"),
    ONLINE_IMAGE("Online Wallpaper")
}

enum class SyncFrequency(val label: String, val intervalMinutes: Int) {
    MANUAL("Manual Only", 0),
    EVERY_1_MIN("Every 1 min", 1),
    EVERY_5_MIN("Every 5 mins", 5),
    EVERY_15_MIN("Every 15 mins", 15),
    EVERY_30_MIN("Every 30 mins", 30)
}

data class GradientPreset(
    val id: String,
    val name: String,
    val colors: List<Long>
)

data class OnlineWallpaperPreset(
    val id: String,
    val name: String,
    val url: String
)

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
    val isAutoFlaggedSpam: Boolean = false,
    val isBodyLoaded: Boolean = false
) {
    val senderDomain: String
        get() = senderEmail.substringAfter("@", "").lowercase().trim()
}

data class SenderDayBundle(
    val bundleKey: String,
    val dayKey: String,
    val senderName: String,
    val senderEmail: String,
    val senderDomain: String,
    val messages: List<EmailMessage>
) {
    val latest: EmailMessage get() = messages.first()
    val unreadCount: Int get() = messages.count { !it.isRead }
    val isSingle: Boolean get() = messages.size == 1
}

enum class TimePeriodType {
    MONTH, WEEK, DAY
}

sealed class FeedListItem(val itemKey: String) {
    data class PeriodDivider(
        val key: String,
        val type: TimePeriodType,
        val title: String,
        val subtitle: String,
        val count: Int,
        val isCollapsed: Boolean
    ) : FeedListItem("div_${type.name}_$key")

    data class BundleCard(
        val bundle: SenderDayBundle,
        val isExpanded: Boolean
    ) : FeedListItem("bnd_${bundle.bundleKey}")

    data class SingleMessageCard(
        val message: EmailMessage,
        val isSubItem: Boolean = false
    ) : FeedListItem("msg_${message.folder}_${message.uid}_$isSubItem")
}

data class UiCustomization(
    val amoledBlack: Boolean = false,
    val glassOpacity: Float = 0.72f,
    val dockOpacity: Float = 0.84f,
    val headerOpacity: Float = 0.78f,
    val cornerRadiusDp: Int = 18,
    val density: CardDensity = CardDensity.COZY,
    val accentColorHex: Long = 0xFF38BDF8,
    val showAvatars: Boolean = true,
    val showBrandWatermarks: Boolean = true,
    val previewLines: Int = 2,
    val autoFilterSpam: Boolean = true,
    val bundleSendersPerDay: Boolean = true,
    val showQuickCatchUp: Boolean = true,
    val catchUpShape: CatchUpCardShape = CatchUpCardShape.SQUARE,
    val syncFrequency: SyncFrequency = SyncFrequency.EVERY_5_MIN,
    val backgroundMode: BackgroundMode = BackgroundMode.AMBIENT,
    val gradientPresetId: String = "aurora",
    val onlineWallpaperUrl: String = "https://images.unsplash.com/photo-1534796636912-3b95b3ab5986?w=1080&q=80",
    val backgroundDimAlpha: Float = 0.45f,
    val swipeRightShortAction: SwipeAction = SwipeAction.TOGGLE_READ,
    val swipeRightLongAction: SwipeAction = SwipeAction.DELETE,
    val swipeLeftShortAction: SwipeAction = SwipeAction.STAR,
    val swipeLeftLongAction: SwipeAction = SwipeAction.SPAM,
    val visibleFolders: List<MailFolder> = listOf(
        MailFolder.INBOX,
        MailFolder.DRAFTS,
        MailFolder.SPAM,
        MailFolder.BIN
    )
)
