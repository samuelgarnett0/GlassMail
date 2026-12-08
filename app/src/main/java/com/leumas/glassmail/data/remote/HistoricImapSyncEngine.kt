package com.leumas.glassmail.data.remote

import com.leumas.glassmail.data.local.MailCacheManager
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.ImageAutoDownloadThreshold
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.SyncStorageConfig
import jakarta.mail.FetchProfile
import jakarta.mail.Flags
import jakarta.mail.Folder
import jakarta.mail.Message
import jakarta.mail.Multipart
import jakarta.mail.Part
import jakarta.mail.Session
import jakarta.mail.UIDFolder
import jakarta.mail.internet.InternetAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Properties

data class SyncProgressReport(
    val fetchedNewCount: Int,
    val totalCachedCount: Int,
    val isHistoricBackfillComplete: Boolean
)

/**
 * Full-history + incremental UID sync engine:
 * 1. On first connect, opens [Gmail]/All Mail (or INBOX) and streams all historic messages in chunks
 *    into MailCacheManager so everything is saved locally.
 * 2. On subsequent fetches / pull-to-refresh, checks UIDs > highestSyncedUid so only brand-new
 *    emails are downloaded (sub-second refresh).
 * 3. Respects the user's image age threshold (default: 3 months) before downloading inline/remote images.
 */
class HistoricImapSyncEngine(
    private val cacheManager: MailCacheManager
) {

    suspend fun syncAccount(
        accountId: String,
        email: String,
        passwordOrToken: String,
        imapHost: String,
        imapPort: Int = 993,
        useOAuth2: Boolean = false,
        config: SyncStorageConfig,
        onBatchReady: suspend (List<EmailMessage>, SyncProgressReport) -> Unit
    ): Result<SyncProgressReport> = withContext(Dispatchers.IO) {
        runCatching {
            val props = Properties().apply {
                put("mail.store.protocol", "imaps")
                put("mail.imaps.host", imapHost)
                put("mail.imaps.port", imapPort.toString())
                put("mail.imaps.ssl.enable", "true")
                put("mail.imaps.connectiontimeout", "12000")
                put("mail.imaps.timeout", "20000")
                if (useOAuth2) {
                    put("mail.imaps.auth.mechanisms", "XOAUTH2")
                }
            }

            val session = Session.getInstance(props)
            val store = session.getStore("imaps")
            store.connect(imapHost, imapPort, email, passwordOrToken)

            try {
                val targetFolderName = resolvePrimaryArchiveFolder(store, imapHost)
                val folder = store.getFolder(targetFolderName)
                folder.open(Folder.READ_ONLY)

                try {
                    val uidFolder = folder as? UIDFolder
                    val totalCount = folder.messageCount
                    if (totalCount == 0) {
                        val cached = cacheManager.loadCachedEmails(accountId)
                        return@runCatching SyncProgressReport(0, cached.size, true)
                    }

                    val highestStoredUid = cacheManager.getHighestSyncedUid(accountId, targetFolderName)
                    var totalNewlyFetched = 0

                    if (highestStoredUid > 0L && uidFolder != null) {
                        val newMessages = uidFolder.getMessagesByUID(highestStoredUid + 1L, UIDFolder.LASTUID)
                        if (newMessages.isNotEmpty()) {
                            val parsed = parseMessagesBatch(
                                folder = folder,
                                uidFolder = uidFolder,
                                messages = newMessages,
                                accountId = accountId,
                                config = config
                            )
                            val updatedList = cacheManager.upsertEmails(accountId, parsed.emails, config)
                            if (parsed.maxUid > highestStoredUid) {
                                cacheManager.setHighestSyncedUid(accountId, targetFolderName, parsed.maxUid)
                            }
                            totalNewlyFetched += parsed.emails.size
                            onBatchReady(
                                updatedList,
                                SyncProgressReport(totalNewlyFetched, updatedList.size, true)
                            )
                        }
                    } else {
                        val chunkSize = 75
                        var endIndex = totalCount
                        var maxSeenUid = highestStoredUid

                        while (endIndex >= 1) {
                            val startIndex = (endIndex - chunkSize + 1).coerceAtLeast(1)
                            val slice = folder.getMessages(startIndex, endIndex)
                            val parsed = parseMessagesBatch(
                                folder = folder,
                                uidFolder = uidFolder,
                                messages = slice,
                                accountId = accountId,
                                config = config
                            )
                            if (parsed.maxUid > maxSeenUid) {
                                maxSeenUid = parsed.maxUid
                                cacheManager.setHighestSyncedUid(accountId, targetFolderName, maxSeenUid)
                            }

                            val updatedList = cacheManager.upsertEmails(accountId, parsed.emails, config)
                            totalNewlyFetched += parsed.emails.size
                            val done = startIndex == 1
                            onBatchReady(
                                updatedList,
                                SyncProgressReport(totalNewlyFetched, updatedList.size, done)
                            )

                            val capBytes = config.storageLimitMb.toLong() * 1024L * 1024L
                            if (cacheManager.currentCacheSizeBytes() >= (capBytes * 0.92).toLong()) {
                                break
                            }
                            endIndex = startIndex - 1
                        }
                    }

                    val finalCached = cacheManager.loadCachedEmails(accountId)
                    SyncProgressReport(
                        fetchedNewCount = totalNewlyFetched,
                        totalCachedCount = finalCached.size,
                        isHistoricBackfillComplete = true
                    )
                } finally {
                    if (folder.isOpen) folder.close(false)
                }
            } finally {
                if (store.isConnected) store.close()
            }
        }
    }

    private fun resolvePrimaryArchiveFolder(store: jakarta.mail.Store, host: String): String {
        if (host.contains("gmail", ignoreCase = true)) {
            val allMail = runCatching { store.getFolder("[Gmail]/All Mail") }.getOrNull()
            if (allMail != null && allMail.exists()) {
                return "[Gmail]/All Mail"
            }
        }
        return "INBOX"
    }

    private data class ParsedBatch(
        val emails: List<EmailMessage>,
        val maxUid: Long
    )

    private fun parseMessagesBatch(
        folder: Folder,
        uidFolder: UIDFolder?,
        messages: Array<Message>,
        accountId: String,
        config: SyncStorageConfig
    ): ParsedBatch {
        val profile = FetchProfile().apply {
            add(FetchProfile.Item.ENVELOPE)
            add(FetchProfile.Item.FLAGS)
            add(FetchProfile.Item.CONTENT_INFO)
            if (uidFolder != null) {
                add(UIDFolder.FetchProfileItem.UID)
            }
        }
        folder.fetch(messages, profile)

        val now = LocalDateTime.now()
        val out = ArrayList<EmailMessage>(messages.size)
        var maxUid = 0L

        for (msg in messages) {
            if (msg.isSet(Flags.Flag.DELETED)) continue

            val uid = uidFolder?.getUID(msg) ?: msg.messageNumber.toLong()
            if (uid > maxUid) maxUid = uid

            val fromAddr = msg.from?.firstOrNull() as? InternetAddress
            val senderEmail = fromAddr?.address.orEmpty()
            val senderName = fromAddr?.personal?.takeIf { it.isNotBlank() }
                ?: senderEmail.substringBefore("@").ifBlank { "Unknown Sender" }

            val receivedDate = msg.receivedDate ?: msg.sentDate
            val timestamp = if (receivedDate != null) {
                LocalDateTime.ofInstant(receivedDate.toInstant(), ZoneId.systemDefault())
            } else {
                now
            }

            val ageDays = ChronoUnit.DAYS.between(timestamp, now).coerceAtLeast(0L)
            val shouldDownloadImages = shouldFetchImagesForAge(ageDays, config.imageAgeThreshold)

            val rawText = extractBodyText(msg, includeRemoteImages = shouldDownloadImages)
            val cleanPreview = rawText
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(120)

            val isUnread = !msg.isSet(Flags.Flag.SEEN)
            val isStarred = msg.isSet(Flags.Flag.FLAGGED)

            out.add(
                EmailMessage(
                    id = "${accountId}_uid_$uid",
                    senderName = senderName,
                    senderEmail = senderEmail,
                    subject = msg.subject ?: "(No Subject)",
                    preview = cleanPreview,
                    body = rawText.ifBlank { cleanPreview },
                    timestamp = timestamp,
                    isUnread = isUnread,
                    isStarred = isStarred,
                    category = inferCategory(senderEmail, msg.subject.orEmpty()),
                    destination = MailDestination.INBOX
                )
            )
        }

        return ParsedBatch(emails = out, maxUid = maxUid)
    }

    private fun shouldFetchImagesForAge(
        ageDays: Long,
        threshold: ImageAutoDownloadThreshold
    ): Boolean {
        return when (threshold) {
            ImageAutoDownloadThreshold.ALWAYS -> true
            ImageAutoDownloadThreshold.NEVER -> false
            else -> ageDays <= threshold.maxAgeDays
        }
    }

    private fun extractBodyText(part: Part, includeRemoteImages: Boolean): String {
        return runCatching {
            when {
                part.isMimeType("text/plain") -> {
                    part.content?.toString().orEmpty()
                }
                part.isMimeType("text/html") -> {
                    val html = part.content?.toString().orEmpty()
                    val imageUrls = if (includeRemoteImages) {
                        Regex("<img[^>]+src=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                            .findAll(html)
                            .mapNotNull { it.groupValues.getOrNull(1) }
                            .filter { it.startsWith("http", ignoreCase = true) }
                            .distinct()
                            .toList()
                    } else {
                        emptyList()
                    }

                    val stripped = html
                        .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
                        .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
                        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                        .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
                        .replace(Regex("<[^>]+>"), " ")
                        .replace("&nbsp;", " ")
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace(Regex("[ \\t]+"), " ")
                        .replace(Regex("\\n{3,}"), "\n\n")
                        .trim()

                    if (imageUrls.isNotEmpty()) {
                        stripped + "\n\n[IMAGES]\n" + imageUrls.joinToString("\n")
                    } else {
                        stripped
                    }
                }
                part.isMimeType("multipart/*") -> {
                    val mp = part.content as Multipart
                    var plainFallback = ""
                    for (i in 0 until mp.count) {
                        val bp = mp.getBodyPart(i)
                        if (bp.isMimeType("text/html")) {
                            val htmlRes = extractBodyText(bp, includeRemoteImages)
                            if (htmlRes.isNotBlank()) return htmlRes
                        } else if (bp.isMimeType("text/plain") && plainFallback.isBlank()) {
                            plainFallback = extractBodyText(bp, includeRemoteImages)
                        } else if (bp.isMimeType("multipart/*")) {
                            val nested = extractBodyText(bp, includeRemoteImages)
                            if (nested.isNotBlank()) return nested
                        }
                    }
                    plainFallback
                }
                else -> ""
            }
        }.getOrDefault("")
    }

    private fun inferCategory(senderEmail: String, subject: String): MailCategory {
        val text = "${senderEmail.lowercase()} ${subject.lowercase()}"
        return when {
            listOf("unsubscribe", "sale", "% off", "discount", "voucher", "offer", "deal").any { it in text } ->
                MailCategory.PROMOTIONS
            listOf("facebook", "instagram", "discord", "reddit", "steam", "youtube", "x.com").any { it in text } ->
                MailCategory.SOCIAL
            listOf("tracking", "delivery", "order", "invoice", "receipt", "github", "security", "statement").any { it in text } ->
                MailCategory.UPDATES
            else -> MailCategory.PRIMARY
        }
    }
}
