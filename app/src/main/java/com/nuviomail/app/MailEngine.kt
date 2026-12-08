package com.nuviomail.app

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Properties
import javax.mail.Address
import javax.mail.FetchProfile
import javax.mail.Flags
import javax.mail.Folder
import javax.mail.Message
import javax.mail.Multipart
import javax.mail.Part
import javax.mail.Session
import javax.mail.Transport
import javax.mail.UIDFolder
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimePart
import javax.mail.internet.MimeUtility

/**
 * IMAP/SMTP Mail Engine supporting:
 * - Index-range offset pagination for reliable "Load older emails"
 * - Full HTML + inline cid: image extraction in DOM order
 * - Smart key-info extraction (OTP codes, parcel tracking, payments, bookings)
 * - List-Unsubscribe header extraction & One-Click unsubscribe execution
 * - Heuristic spam scoring with user allowlist override
 */
class MailEngine(private val repository: StorageRepository) {

    data class FetchBatchResult(
        val messages: List<EmailMessage>,
        val totalRemoteCount: Int,
        val hasMoreOlder: Boolean
    )

    private fun buildMailSession(account: MailAccount): Session {
        val props = Properties().apply {
            put("mail.store.protocol", "imaps")
            put("mail.imaps.host", account.imapHost)
            put("mail.imaps.port", account.imapPort.toString())
            put("mail.imaps.ssl.enable", account.useSsl.toString())
            put("mail.imaps.connectiontimeout", "12000")
            put("mail.imaps.timeout", "15000")

            put("mail.transport.protocol", "smtp")
            put("mail.smtp.host", account.smtpHost)
            put("mail.smtp.port", account.smtpPort.toString())
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
            put("mail.smtp.connectiontimeout", "12000")
            put("mail.smtp.timeout", "15000")
        }
        return Session.getInstance(props)
    }

    suspend fun fetchFolderMessages(
        account: MailAccount,
        folderType: MailFolder,
        offset: Int = 0,
        pageSize: Int = 25
    ): FetchBatchResult = withContext(Dispatchers.IO) {
        val session = buildMailSession(account)
        val store = session.getStore("imaps")
        try {
            store.connect(account.imapHost, account.imapPort, account.email, account.password)
            val imapFolder = resolveImapFolder(store, folderType)
            imapFolder.open(Folder.READ_ONLY)

            val totalMessages = imapFolder.messageCount
            if (totalMessages <= 0) {
                imapFolder.close(false)
                return@withContext FetchBatchResult(emptyList(), 0, false)
            }

            // IMAP messages are 1-indexed from oldest (1) to newest (totalMessages).
            // Offset 0 fetches [totalMessages - pageSize + 1 .. totalMessages].
            val endIndex = (totalMessages - offset).coerceAtLeast(0)
            if (endIndex <= 0) {
                imapFolder.close(false)
                return@withContext FetchBatchResult(emptyList(), totalMessages, false)
            }
            val startIndex = (endIndex - pageSize + 1).coerceAtLeast(1)

            val rawMessages = imapFolder.getMessages(startIndex, endIndex)
            val fetchProfile = FetchProfile().apply {
                add(FetchProfile.Item.ENVELOPE)
                add(FetchProfile.Item.FLAGS)
                add(FetchProfile.Item.CONTENT_INFO)
                if (imapFolder is UIDFolder) {
                    add(UIDFolder.FetchProfileItem.UID)
                }
            }
            imapFolder.fetch(rawMessages, fetchProfile)

            val allowlistedSenders = repository.getNotSpamSenders()
            val parsedList = ArrayList<EmailMessage>(rawMessages.size)

            // Iterate newest-first
            for (i in rawMessages.indices.reversed()) {
                val mimeMsg = rawMessages[i] as? MimeMessage ?: continue
                val uid = if (imapFolder is UIDFolder) {
                    imapFolder.getUID(mimeMsg)
                } else {
                    (startIndex + i).toLong()
                }
                parsedList.add(
                    parseMimeMessage(
                        mimeMessage = mimeMsg,
                        uid = uid,
                        accountId = account.id,
                        folder = folderType,
                        allowlistedSenders = allowlistedSenders
                    )
                )
            }

            imapFolder.close(false)
            val hasMore = startIndex > 1
            FetchBatchResult(
                messages = parsedList,
                totalRemoteCount = totalMessages,
                hasMoreOlder = hasMore
            )
        } finally {
            if (store.isConnected) {
                runCatching { store.close() }
            }
        }
    }

    private fun resolveImapFolder(store: javax.mail.Store, folderType: MailFolder): Folder {
        val primary = store.getFolder(folderType.imapName)
        if (primary.exists()) return primary

        val fallbacks = when (folderType) {
            MailFolder.SENT -> listOf("Sent", "Sent Items", "Sent Messages")
            MailFolder.DRAFTS -> listOf("Drafts", "Draft")
            MailFolder.ARCHIVE -> listOf("Archive", "All Mail")
            MailFolder.SPAM -> listOf("Spam", "Junk", "Junk E-mail")
            MailFolder.TRASH -> listOf("Trash", "Deleted", "Deleted Items", "Bin")
            else -> listOf("INBOX")
        }
        for (name in fallbacks) {
            val candidate = store.getFolder(name)
            if (candidate.exists()) return candidate
        }
        return store.getFolder("INBOX")
    }

    private fun parseMimeMessage(
        mimeMessage: MimeMessage,
        uid: Long,
        accountId: String,
        folder: MailFolder,
        allowlistedSenders: Set<String>
    ): EmailMessage {
        val fromAddress = mimeMessage.from?.firstOrNull() as? InternetAddress
        val senderEmail = fromAddress?.address?.trim().orEmpty()
        val senderName = fromAddress?.personal?.let { decodeHeader(it) }
            ?.takeIf { it.isNotBlank() }
            ?: senderEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
        val senderDomain = senderEmail.substringAfter("@", "").lowercase()

        val subject = mimeMessage.subject?.let { decodeHeader(it) }?.ifBlank { "(No Subject)" } ?: "(No Subject)"
        val messageId = mimeMessage.messageID ?: "uid-$uid-$accountId"
        val timestampMillis = mimeMessage.sentDate?.time ?: mimeMessage.receivedDate?.time ?: System.currentTimeMillis()
        val isRead = mimeMessage.isSet(Flags.Flag.SEEN)
        val isStarred = mimeMessage.isSet(Flags.Flag.FLAGGED)

        val contentAccumulator = MimeContentAccumulator()
        extractPartsRecursive(mimeMessage, contentAccumulator)

        val plainText = contentAccumulator.plainBuilder.toString().trim().ifBlank {
            stripHtmlTags(contentAccumulator.htmlBuilder.toString())
        }
        val htmlBody = contentAccumulator.htmlBuilder.toString().trim().takeIf { it.isNotBlank() }
        val snippet = plainText
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(160)

        val (unsubUrl, unsubMailto) = parseUnsubscribeHeaders(mimeMessage)
        val keyInfo = extractKeyInfo(subject, plainText, senderName)
        val (spamScore, spamReasons) = evaluateSpamRisk(
            mimeMessage = mimeMessage,
            senderEmail = senderEmail,
            senderName = senderName,
            subject = subject,
            plainText = plainText,
            folder = folder,
            allowlistedSenders = allowlistedSenders
        )

        val cachedLogo = repository.getCachedBrandLogo(senderDomain)

        return EmailMessage(
            uid = uid,
            accountId = accountId,
            folder = folder,
            messageId = messageId,
            senderName = senderName,
            senderEmail = senderEmail,
            senderDomain = senderDomain,
            subject = subject,
            snippet = snippet,
            plainBody = plainText,
            htmlBody = htmlBody,
            inlineImages = contentAccumulator.inlineImages,
            attachments = contentAccumulator.attachments,
            timestampMillis = timestampMillis,
            isRead = isRead,
            isStarred = isStarred,
            isSuspectedSpam = spamScore >= 60,
            spamScore = spamScore,
            spamReasons = spamReasons,
            unsubscribeUrl = unsubUrl,
            unsubscribeMailto = unsubMailto,
            keyInfoList = keyInfo,
            brandColorHex = cachedLogo?.vibrantColorHex,
            logoLocalPath = cachedLogo?.localPngPath
        )
    }

    private class MimeContentAccumulator {
        val plainBuilder = StringBuilder()
        val htmlBuilder = StringBuilder()
        val inlineImages = mutableListOf<InlineAttachment>()
        val attachments = mutableListOf<EmailAttachment>()
        var attachmentCounter = 0
    }

    private fun extractPartsRecursive(part: Part, acc: MimeContentAccumulator) {
        when {
            part.isMimeType("text/plain") && !Part.ATTACHMENT.equals(part.disposition, ignoreCase = true) -> {
                val text = part.content?.toString().orEmpty()
                if (text.isNotBlank()) {
                    if (acc.plainBuilder.isNotEmpty()) acc.plainBuilder.append("\n")
                    acc.plainBuilder.append(text)
                }
            }

            part.isMimeType("text/html") && !Part.ATTACHMENT.equals(part.disposition, ignoreCase = true) -> {
                val html = part.content?.toString().orEmpty()
                if (html.isNotBlank()) {
                    if (acc.htmlBuilder.isNotEmpty()) acc.htmlBuilder.append("\n")
                    acc.htmlBuilder.append(html)
                }
            }

            part.isMimeType("multipart/*") -> {
                val multipart = part.content as? Multipart ?: return
                for (i in 0 until multipart.count) {
                    extractPartsRecursive(multipart.getBodyPart(i), acc)
                }
            }

            else -> {
                val contentIdHeader = (part as? MimePart)?.contentID
                    ?.trim()
                    ?.removePrefix("<")
                    ?.removeSuffix(">")
                val mimeType = part.contentType?.substringBefore(";")?.trim()?.lowercase() ?: "application/octet-stream"

                if (!contentIdHeader.isNullOrBlank() && mimeType.startsWith("image/")) {
                    val bytes = readStreamBytes(part.inputStream)
                    if (bytes.isNotEmpty()) {
                        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        acc.inlineImages.add(
                            InlineAttachment(
                                contentId = contentIdHeader,
                                mimeType = mimeType,
                                base64Data = b64
                            )
                        )
                    }
                } else {
                    val fileName = part.fileName?.let { decodeHeader(it) } ?: "attachment_${acc.attachmentCounter + 1}"
                    acc.attachments.add(
                        EmailAttachment(
                            fileName = fileName,
                            mimeType = mimeType,
                            sizeBytes = part.size.toLong().coerceAtLeast(0L),
                            partIndex = acc.attachmentCounter++
                        )
                    )
                }
            }
        }
    }

    private fun parseUnsubscribeHeaders(mimeMessage: MimeMessage): Pair<String?, String?> {
        val headers = mimeMessage.getHeader("List-Unsubscribe") ?: return null to null
        val combined = headers.joinToString(", ")
        val urlMatch = Regex("""<(https?://[^>]+)>""").find(combined)
        val mailtoMatch = Regex("""<(mailto:[^>]+)>""").find(combined)
        return urlMatch?.groupValues?.getOrNull(1) to mailtoMatch?.groupValues?.getOrNull(1)
    }

    fun extractKeyInfo(subject: String, body: String, senderName: String): List<ExtractedKeyInfo> {
        val results = mutableListOf<ExtractedKeyInfo>()
        val combined = "$subject\n$body"

        // 1. Verification / OTP / 2FA codes
        val otpRegex = Regex(
            pattern = """(?i)(?:verification|security|login|one[- ]time|2fa|otp|passcode|confirm(?:ation)?)[^\n]{0,45}?\b(\d{4,8})\b|\b(\d{6})\b(?=[^\n]{0,35}?(?:code|otp|verify|pin))"""
        )
        otpRegex.find(combined)?.let { match ->
            val code = match.groupValues[1].ifBlank { match.groupValues[2] }
            if (code.isNotBlank()) {
                results.add(
                    ExtractedKeyInfo(
                        type = KeyInfoType.VERIFICATION_CODE,
                        label = "Security Code",
                        value = code,
                        secondaryValue = senderName
                    )
                )
            }
        }

        // 2. Parcel Tracking Numbers (Royal Mail, UPS, Amazon, Evri/DPD/DHL)
        val trackingPatterns = listOf(
            "Royal Mail" to Regex("""\b([A-Z]{2}\d{9}GB)\b"""),
            "UPS" to Regex("""\b(1Z[0-9A-Z]{16})\b"""),
            "Amazon Logistics" to Regex("""\b(TBA\d{12,15})\b"""),
            "Parcel Tracking" to Regex("""(?i)(?:tracking(?:\s+(?:number|code|id|ref))?[:\s#]+)([A-Z0-9]{10,24})\b""")
        )
        for ((carrier, regex) in trackingPatterns) {
            val m = regex.find(combined)
            if (m != null) {
                results.add(
                    ExtractedKeyInfo(
                        type = KeyInfoType.PARCEL_TRACKING,
                        label = "Tracking",
                        value = m.groupValues[1],
                        secondaryValue = carrier
                    )
                )
                break
            }
        }

        // 3. Payment Amounts
        val paymentRegex = Regex(
            """(?i)(?:total|amount|paid|charged|payment|receipt|invoice|direct debit)[^\n£$€]{0,30}([£$€]\s?\d{1,3}(?:,\d{3})*(?:\.\d{2}))"""
        )
        paymentRegex.find(combined)?.let { match ->
            val amount = match.groupValues[1].replace(" ", "")
            results.add(
                ExtractedKeyInfo(
                    type = KeyInfoType.PAYMENT_AMOUNT,
                    label = "Payment",
                    value = amount,
                    secondaryValue = senderName
                )
            )
        }

        // 4. Booking References
        val bookingRegex = Regex(
            """(?i)(?:booking|reservation|itinerary|pnr|confirmation)\s*(?:ref(?:erence)?|code|no\.?|number|#)[:\s#-]+([A-Z0-9]{5,12})\b"""
        )
        bookingRegex.find(combined)?.let { match ->
            results.add(
                ExtractedKeyInfo(
                    type = KeyInfoType.BOOKING,
                    label = "Booking Ref",
                    value = match.groupValues[1].uppercase(),
                    secondaryValue = senderName
                )
            )
        }

        return results.distinctBy { it.type to it.value }
    }

    private fun evaluateSpamRisk(
        mimeMessage: MimeMessage,
        senderEmail: String,
        senderName: String,
        subject: String,
        plainText: String,
        folder: MailFolder,
        allowlistedSenders: Set<String>
    ): Pair<Int, List<String>> {
        if (allowlistedSenders.contains(senderEmail.lowercase())) {
            return 0 to emptyList()
        }
        if (folder == MailFolder.SPAM) {
            return 90 to listOf("Flagged in Spam folder")
        }

        var score = 0
        val reasons = mutableListOf<String>()
        val authHeader = mimeMessage.getHeader("Authentication-Results")?.joinToString(" ").orEmpty().lowercase()

        if (authHeader.contains("spf=fail") || authHeader.contains("spf=softfail")) {
            score += 35
            reasons.add("SPF authentication failed")
        }
        if (authHeader.contains("dkim=fail")) {
            score += 35
            reasons.add("DKIM signature invalid")
        }

        val suspiciousTlds = listOf(".xyz", ".top", ".click", ".loan", ".gq", ".tk", ".work", ".zip")
        if (suspiciousTlds.any { senderEmail.lowercase().endsWith(it) }) {
            score += 30
            reasons.add("High-risk sender domain TLD")
        }

        val phishingPhrases = listOf(
            "act immediately", "account suspended", "verify your wallet",
            "claim your prize", "urgent wire transfer", "unclaimed inheritance"
        )
        val lowerContent = "$subject $plainText".lowercase()
        if (phishingPhrases.any { lowerContent.contains(it) }) {
            score += 35
            reasons.add("Urgent phishing language detected")
        }

        if (senderName.contains("@") && !senderName.lowercase().contains(senderEmail.substringAfter("@").lowercase())) {
            score += 30
            reasons.add("Display name spoofs another address")
        }

        return score.coerceAtMost(100) to reasons
    }

    suspend fun triggerOneClickUnsubscribe(message: EmailMessage): Boolean = withContext(Dispatchers.IO) {
        val urlStr = message.unsubscribeUrl ?: return@withContext false
        runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
            conn.outputStream.use { it.write("List-Unsubscribe=One-Click".toByteArray()) }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        }.getOrDefault(false)
    }

    suspend fun sendEmail(
        account: MailAccount,
        toAddress: String,
        subject: String,
        bodyText: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = buildMailSession(account)
            val mime = MimeMessage(session).apply {
                setFrom(InternetAddress(account.email, account.displayName))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(toAddress))
                setSubject(subject, "UTF-8")
                setText(bodyText, "UTF-8")
            }
            val transport = session.getTransport("smtp")
            transport.connect(account.smtpHost, account.smtpPort, account.email, account.password)
            transport.sendMessage(mime, mime.allRecipients)
            transport.close()
        }
    }

    suspend fun setMessageStarred(account: MailAccount, folder: MailFolder, uid: Long, starred: Boolean) =
        withContext(Dispatchers.IO) {
            runCatching {
                val session = buildMailSession(account)
                val store = session.getStore("imaps")
                store.connect(account.imapHost, account.imapPort, account.email, account.password)
                val imapFolder = resolveImapFolder(store, folder)
                imapFolder.open(Folder.READ_WRITE)
                if (imapFolder is UIDFolder) {
                    imapFolder.getMessageByUID(uid)?.setFlag(Flags.Flag.FLAGGED, starred)
                }
                imapFolder.close(false)
                store.close()
            }
        }

    private fun decodeHeader(raw: String): String =
        runCatching { MimeUtility.decodeText(raw) }.getOrDefault(raw)

    private fun stripHtmlTags(html: String): String =
        html.replace(Regex("""<style[^>]*>[\s\S]*?</style>""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""<script[^>]*>[\s\S]*?</script>""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""<[^>]+>"""), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun readStreamBytes(input: InputStream): ByteArray {
        val buffer = ByteArrayOutputStream()
        val data = ByteArray(4096)
        var nRead: Int
        while (input.read(data, 0, data.size).also { nRead = it } != -1) {
            buffer.write(data, 0, nRead)
        }
        return buffer.toByteArray()
    }
}
