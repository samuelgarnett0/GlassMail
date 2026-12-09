package com.leumas.glassmail.data.remote

import com.leumas.glassmail.data.local.MailCacheManager
import com.leumas.glassmail.model.EmailMessage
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
import jakarta.mail.internet.MimePart
import com.leumas.glassmail.domain.EmailHtmlFormatter
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId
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
 * 3. Keeps each email's HTML (with inline images embedded) so the reader shows it as designed.
 *    Remote images are only loaded by the reader according to the user's image age threshold.
 */
class HistoricImapSyncEngine(
    private val cacheManager: MailCacheManager
) {

    /** Logs in and out again so the sign-in screen can report bad passwords before saving anything. */
    suspend fun testLogin(
        email: String,
        passwordOrToken: String,
        imapHost: String,
        imapPort: Int = 993
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val store = Session.getInstance(imapProps(imapHost, imapPort, useOAuth2 = false)).getStore("imaps")
            store.connect(imapHost, imapPort, email, passwordOrToken)
            store.close()
        }
    }

    private fun imapProps(imapHost: String, imapPort: Int, useOAuth2: Boolean) = Properties().apply {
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
            val session = Session.getInstance(imapProps(imapHost, imapPort, useOAuth2))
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
                                accountEmail = email,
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
                                accountEmail = email,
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
        accountEmail: String,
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

            val content = runCatching { extractContent(msg) }.getOrDefault(BodyContent(null, null))
            val html = content.html?.takeIf { it.isNotBlank() }
            val text = when {
                !content.plain.isNullOrBlank() -> EmailHtmlFormatter.cleanText(content.plain)
                html != null -> EmailHtmlFormatter.htmlToText(html)
                else -> ""
            }
            val previewSource = if (html != null) EmailHtmlFormatter.htmlToText(html) else text
            val cleanPreview = previewSource
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(140)

            val isUnread = !msg.isSet(Flags.Flag.SEEN)
            val isStarred = msg.isSet(Flags.Flag.FLAGGED)

            out.add(
                EmailMessage(
                    id = "${accountId}_uid_$uid",
                    senderName = senderName,
                    senderEmail = senderEmail,
                    subject = msg.subject ?: "(No Subject)",
                    accountEmail = accountEmail,
                    preview = cleanPreview,
                    body = text.ifBlank { cleanPreview },
                    htmlBody = html,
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

    private data class BodyContent(val plain: String?, val html: String?)

    /**
     * Walks the MIME tree and keeps the best plain-text and HTML alternatives.
     * Inline images (`cid:` references) are embedded as data URIs so they display offline.
     */
    private fun extractContent(part: Part): BodyContent {
        var plain: String? = null
        var html: String? = null
        val inlineImages = HashMap<String, String>()

        fun walk(p: Part) {
            when {
                p.isMimeType("text/html") && !isAttachment(p) -> {
                    if (html == null) html = p.content?.toString()
                }
                p.isMimeType("text/plain") && !isAttachment(p) -> {
                    if (plain == null) plain = p.content?.toString()
                }
                p.isMimeType("multipart/*") -> {
                    val mp = p.content as Multipart
                    for (i in 0 until mp.count) walk(mp.getBodyPart(i))
                }
                p.isMimeType("message/rfc822") -> Unit
                p.isMimeType("image/*") && p is MimePart -> {
                    val cid = p.contentID?.trim()?.removePrefix("<")?.removeSuffix(">")
                    if (cid != null && p.size in 1..400_000) {
                        runCatching {
                            val bytes = p.inputStream.use { it.readBytes() }
                            val type = p.contentType.substringBefore(";").trim().lowercase()
                            inlineImages[cid] = "data:$type;base64," + Base64.getEncoder().encodeToString(bytes)
                        }
                    }
                }
            }
        }
        walk(part)

        var finalHtml = html
        if (finalHtml != null && inlineImages.isNotEmpty()) {
            for ((cid, dataUri) in inlineImages) {
                finalHtml = finalHtml!!.replace("cid:$cid", dataUri, ignoreCase = true)
            }
        }
        return BodyContent(plain, finalHtml)
    }

    private fun isAttachment(p: Part): Boolean =
        Part.ATTACHMENT.equals(p.disposition, ignoreCase = true)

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
