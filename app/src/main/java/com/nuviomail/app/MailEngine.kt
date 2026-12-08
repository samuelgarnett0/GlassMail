package com.nuviomail.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties
import javax.mail.Authenticator
import javax.mail.Flags
import javax.mail.Folder
import javax.mail.Message
import javax.mail.Multipart
import javax.mail.Part
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Store
import javax.mail.Transport
import javax.mail.UIDFolder
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

class MailEngine {

    private val spamTriggers = listOf(
        "congratulations you won", "claim your prize", "act now", "urgent account verification",
        "your account has been suspended", "bitcoin investment", "crypto giveaway",
        "casino bonus", "free gift card", "100% free", "wire transfer", "lottery winner",
        "click below to verify", "unclaimed funds", "viagra", "cialis", "weight loss miracle"
    )

    private fun isLikelySpam(msg: Message, senderEmail: String, subject: String, snippet: String): Boolean {
        val spamFlag = msg.getHeader("X-Spam-Flag")?.firstOrNull()
        if (spamFlag != null && spamFlag.equals("YES", ignoreCase = true)) return true

        val spamStatus = msg.getHeader("X-Spam-Status")?.firstOrNull()
        if (spamStatus != null && spamStatus.startsWith("Yes", ignoreCase = true)) return true

        val combined = "${subject.lowercase()} ${snippet.lowercase()}"
        val hitCount = spamTriggers.count { combined.contains(it) }
        if (hitCount >= 2) return true

        val domain = senderEmail.substringAfter("@", "").lowercase()
        if (domain.endsWith(".xyz") || domain.endsWith(".top") || domain.endsWith(".click") || domain.endsWith(".loan")) {
            if (hitCount >= 1) return true
        }
        return false
    }

    private fun createImapStore(account: EmailAccount): Store {
        val props = Properties().apply {
            put("mail.store.protocol", "imaps")
            put("mail.imaps.host", account.imapHost)
            put("mail.imaps.port", account.imapPort.toString())
            put("mail.imaps.ssl.enable", "true")
            put("mail.imaps.connectiontimeout", "12000")
            put("mail.imaps.timeout", "15000")
        }
        val session = Session.getInstance(props)
        val store = session.getStore("imaps")
        store.connect(account.imapHost, account.imapPort, account.email, account.password)
        return store
    }

    private fun resolveFolder(store: Store, target: MailFolder): Folder? {
        for (candidate in target.imapKeywords) {
            val f = runCatching { store.getFolder(candidate) }.getOrNull()
            if (f != null && f.exists()) return f
        }
        val allFolders = runCatching { store.defaultFolder.list("*") }.getOrDefault(emptyArray())
        return allFolders.firstOrNull { folder ->
            target.imapKeywords.any { key ->
                folder.fullName.equals(key, ignoreCase = true) ||
                    folder.fullName.endsWith("/$key", ignoreCase = true) ||
                    folder.name.equals(key, ignoreCase = true)
            }
        }
    }

    suspend fun testConnection(account: EmailAccount): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val store = createImapStore(account)
            store.close()
        }
    }

    suspend fun fetchMessages(
        account: EmailAccount,
        targetFolder: MailFolder,
        limit: Int = 35
    ): Result<List<EmailMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            val store = createImapStore(account)
            val folder = resolveFolder(store, targetFolder)
                ?: throw IllegalStateException("Folder '${targetFolder.label}' not found on server")
            folder.open(Folder.READ_ONLY)

            val total = folder.messageCount
            if (total == 0) {
                folder.close(false)
                store.close()
                return@runCatching emptyList()
            }

            val start = maxOf(1, total - limit + 1)
            val rawMessages = folder.getMessages(start, total)
            val uidFolder = folder as? UIDFolder
            val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

            val parsed = rawMessages.reversed().map { msg ->
                val fromAddr = (msg.from?.firstOrNull() as? InternetAddress)
                val senderName = fromAddr?.personal?.takeIf { it.isNotBlank() }
                    ?: fromAddr?.address?.substringBefore("@")
                    ?: "Unknown"
                val senderEmail = fromAddr?.address ?: ""
                val sentDate = msg.sentDate ?: msg.receivedDate ?: Date()
                val (plain, html) = extractContent(msg)
                val cleanSnippet = plain.replace(Regex("\\s+"), " ").trim().take(180)
                    .ifEmpty { "No preview available" }
                val cleanSubject = (msg.subject ?: "(No Subject)")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .ifEmpty { "(No Subject)" }

                val flaggedSpam = targetFolder == MailFolder.INBOX &&
                    isLikelySpam(msg, senderEmail, cleanSubject, cleanSnippet)

                EmailMessage(
                    uid = uidFolder?.getUID(msg) ?: msg.messageNumber.toLong(),
                    messageNumber = msg.messageNumber,
                    senderName = senderName,
                    senderEmail = senderEmail,
                    subject = cleanSubject,
                    snippet = cleanSnippet,
                    bodyText = plain.ifEmpty { "Empty message body" },
                    bodyHtml = html,
                    dateFormatted = formatter.format(sentDate),
                    timestamp = sentDate.time,
                    isRead = msg.flags.contains(Flags.Flag.SEEN),
                    isStarred = msg.flags.contains(Flags.Flag.FLAGGED),
                    folder = if (flaggedSpam) MailFolder.SPAM else targetFolder,
                    isAutoFlaggedSpam = flaggedSpam
                )
            }

            folder.close(false)
            store.close()
            parsed
        }
    }

    suspend fun applyMessageAction(
        account: EmailAccount,
        email: EmailMessage,
        action: SwipeAction
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val store = createImapStore(account)
            val sourceFolderType = if (email.isAutoFlaggedSpam) MailFolder.INBOX else email.folder
            val folder = resolveFolder(store, sourceFolderType) ?: return@runCatching
            folder.open(Folder.READ_WRITE)
            val uidFolder = folder as? UIDFolder
            val msg = uidFolder?.getMessageByUID(email.uid) ?: folder.getMessage(email.messageNumber)

            when (action) {
                SwipeAction.TOGGLE_READ -> {
                    msg.setFlag(Flags.Flag.SEEN, !email.isRead)
                }
                SwipeAction.STAR -> {
                    msg.setFlag(Flags.Flag.FLAGGED, !email.isStarred)
                }
                SwipeAction.DELETE -> {
                    val binFolder = resolveFolder(store, MailFolder.BIN)
                    if (binFolder != null && email.folder != MailFolder.BIN) {
                        folder.copyMessages(arrayOf(msg), binFolder)
                    }
                    msg.setFlag(Flags.Flag.DELETED, true)
                }
                SwipeAction.SPAM -> {
                    val spamFolder = resolveFolder(store, MailFolder.SPAM)
                    if (spamFolder != null) {
                        folder.copyMessages(arrayOf(msg), spamFolder)
                    }
                    msg.setFlag(Flags.Flag.DELETED, true)
                }
            }

            folder.close(true)
            store.close()
        }
    }

    suspend fun sendEmail(
        account: EmailAccount,
        to: String,
        subject: String,
        body: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val props = Properties().apply {
                put("mail.smtp.auth", "true")
                put("mail.smtp.host", account.smtpHost)
                put("mail.smtp.port", account.smtpPort.toString())
                if (account.smtpPort == 465) {
                    put("mail.smtp.socketFactory.port", "465")
                    put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory")
                    put("mail.smtp.ssl.enable", "true")
                } else {
                    put("mail.smtp.starttls.enable", "true")
                }
            }
            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(account.email, account.password)
                }
            })
            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(account.email, account.displayName))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(to))
                setSubject(subject, "UTF-8")
                setText(body, "UTF-8")
            }
            Transport.send(message)
        }
    }

    private fun extractContent(part: Part): Pair<String, String?> {
        return try {
            when {
                part.isMimeType("text/plain") -> {
                    Pair(part.content?.toString() ?: "", null)
                }
                part.isMimeType("text/html") -> {
                    val html = part.content?.toString() ?: ""
                    val stripped = html.replace(Regex("<style[^>]*>.*?</style>", RegexOption.DOT_MATCHES_ALL), "")
                        .replace(Regex("<[^>]+>"), " ")
                        .replace("&nbsp;", " ")
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                    Pair(stripped, html)
                }
                part.isMimeType("multipart/*") -> {
                    val mp = part.content as Multipart
                    var plainText = ""
                    var htmlText: String? = null
                    for (i in 0 until mp.count) {
                        val (p, h) = extractContent(mp.getBodyPart(i))
                        if (p.isNotBlank() && plainText.isBlank()) plainText = p
                        if (!h.isNullOrBlank()) htmlText = h
                    }
                    Pair(plainText, htmlText)
                }
                else -> Pair("", null)
            }
        } catch (_: Exception) {
            Pair("", null)
        }
    }
}
