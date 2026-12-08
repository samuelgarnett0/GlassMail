package com.nuviomail.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap
import javax.mail.Authenticator
import javax.mail.FetchProfile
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

    private val connectionMutex = Mutex()
    private var pooledAccountId: String? = null
    private var pooledStore: Store? = null
    private val resolvedFolderCache = ConcurrentHashMap<String, String>()

    private val spamTriggers = listOf(
        "congratulations you won", "claim your prize", "act now", "urgent account verification",
        "your account has been suspended", "bitcoin investment", "crypto giveaway",
        "casino bonus", "free gift card", "100% free", "wire transfer", "lottery winner",
        "click below to verify", "unclaimed funds", "viagra", "cialis", "weight loss miracle"
    )

    private fun isLikelySpam(msg: Message, senderEmail: String, subject: String, snippet: String): Boolean {
        val spamFlag = runCatching { msg.getHeader("X-Spam-Flag")?.firstOrNull() }.getOrNull()
        if (spamFlag != null && spamFlag.equals("YES", ignoreCase = true)) return true

        val spamStatus = runCatching { msg.getHeader("X-Spam-Status")?.firstOrNull() }.getOrNull()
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

    private fun openFreshStore(account: EmailAccount): Store {
        val props = Properties().apply {
            put("mail.store.protocol", "imaps")
            put("mail.imaps.host", account.imapHost)
            put("mail.imaps.port", account.imapPort.toString())
            put("mail.imaps.ssl.enable", "true")
            put("mail.imaps.connectiontimeout", "10000")
            put("mail.imaps.timeout", "12000")
            put("mail.imaps.writetimeout", "10000")
            put("mail.imaps.fetchsize", "65536")
            put("mail.imaps.partialfetch", "true")
        }
        val session = Session.getInstance(props)
        val store = session.getStore("imaps")
        store.connect(account.imapHost, account.imapPort, account.email, account.password)
        return store
    }

    private fun getOrConnectStore(account: EmailAccount, forceFresh: Boolean = false): Store {
        if (!forceFresh && pooledAccountId == account.id) {
            val existing = pooledStore
            if (existing != null && existing.isConnected) {
                return existing
            }
        }
        runCatching { pooledStore?.close() }
        val fresh = openFreshStore(account)
        pooledAccountId = account.id
        pooledStore = fresh
        return fresh
    }

    fun closePool() {
        runCatching { pooledStore?.close() }
        pooledStore = null
        pooledAccountId = null
    }

    private fun resolveFolder(store: Store, accountId: String, target: MailFolder): Folder? {
        val cacheKey = "${accountId}_${target.name}"
        resolvedFolderCache[cacheKey]?.let { cachedFullName ->
            val f = runCatching { store.getFolder(cachedFullName) }.getOrNull()
            if (f != null && f.exists()) return f
            resolvedFolderCache.remove(cacheKey)
        }

        // 1. Exact keyword check first (fast, no full directory scan)
        for (candidate in target.imapKeywords) {
            val f = runCatching { store.getFolder(candidate) }.getOrNull()
            if (f != null && f.exists()) {
                resolvedFolderCache[cacheKey] = f.fullName
                return f
            }
        }

        // 2. Strict case-insensitive match against server folder list
        val allFolders = runCatching { store.defaultFolder.list("*") }.getOrDefault(emptyArray())
        val matched = allFolders.firstOrNull { folder ->
            target.imapKeywords.any { key ->
                folder.fullName.equals(key, ignoreCase = true) ||
                    folder.fullName.endsWith("/$key", ignoreCase = true) ||
                    folder.name.equals(key, ignoreCase = true)
            }
        }
        if (matched != null) {
            resolvedFolderCache[cacheKey] = matched.fullName
        }
        return matched
    }

    suspend fun testConnection(account: EmailAccount): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val store = openFreshStore(account)
            store.close()
        }
    }

    suspend fun fetchMessages(
        account: EmailAccount,
        targetFolder: MailFolder,
        limit: Int = 25,
        olderThanMessageNumber: Int? = null
    ): Result<Pair<List<EmailMessage>, Boolean>> = withContext(Dispatchers.IO) {
        connectionMutex.withLock {
            runCatching {
                executeFetch(account, targetFolder, limit, olderThanMessageNumber, retryOnAbort = true)
            }
        }
    }

    private fun executeFetch(
        account: EmailAccount,
        targetFolder: MailFolder,
        limit: Int,
        olderThanMessageNumber: Int?,
        retryOnAbort: Boolean
    ): Pair<List<EmailMessage>, Boolean> {
        var folder: Folder? = null
        try {
            val store = getOrConnectStore(account, forceFresh = !retryOnAbort)
            folder = resolveFolder(store, account.id, targetFolder)
                ?: throw IllegalStateException("Folder '${targetFolder.label}' not found on server")
            if (!folder.isOpen) {
                folder.open(Folder.READ_ONLY)
            }

            val total = folder.messageCount
            if (total == 0) {
                folder.close(false)
                return Pair(emptyList(), false)
            }

            val end = if (olderThanMessageNumber != null) {
                (olderThanMessageNumber - 1).coerceAtMost(total)
            } else {
                total
            }
            if (end <= 0) {
                folder.close(false)
                return Pair(emptyList(), false)
            }

            val start = maxOf(1, end - limit + 1)
            val hasMoreHistory = start > 1
            val rawMessages = folder.getMessages(start, end)

            // Batch fetch Envelope, Flags, and UID in ONE IMAP round-trip!
            val profile = FetchProfile().apply {
                add(FetchProfile.Item.ENVELOPE)
                add(FetchProfile.Item.FLAGS)
                add(FetchProfile.Item.CONTENT_INFO)
                add(UIDFolder.FetchProfileItem.UID)
                add("X-Spam-Flag")
                add("X-Spam-Status")
            }
            folder.fetch(rawMessages, profile)

            val uidFolder = folder as? UIDFolder
            val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

            val parsed = rawMessages.reversed().map { msg ->
                val fromAddr = (msg.from?.firstOrNull() as? InternetAddress)
                val senderName = fromAddr?.personal?.takeIf { it.isNotBlank() }
                    ?: fromAddr?.address?.substringBefore("@")
                    ?: "Unknown"
                val senderEmail = fromAddr?.address ?: ""
                val sentDate = msg.sentDate ?: msg.receivedDate ?: Date()

                // Fast lightweight snippet extraction (skips giant binary/HTML payloads)
                val fastSnippet = extractFastSnippet(msg)
                    .ifEmpty { "Tap to read message" }

                val cleanSubject = (msg.subject ?: "(No Subject)")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .ifEmpty { "(No Subject)" }

                val flaggedSpam = targetFolder == MailFolder.INBOX &&
                    isLikelySpam(msg, senderEmail, cleanSubject, fastSnippet)

                EmailMessage(
                    uid = uidFolder?.getUID(msg) ?: msg.messageNumber.toLong(),
                    messageNumber = msg.messageNumber,
                    senderName = senderName,
                    senderEmail = senderEmail,
                    subject = cleanSubject,
                    snippet = fastSnippet,
                    bodyText = fastSnippet,
                    bodyHtml = null,
                    dateFormatted = formatter.format(sentDate),
                    timestamp = sentDate.time,
                    isRead = msg.flags.contains(Flags.Flag.SEEN),
                    isStarred = msg.flags.contains(Flags.Flag.FLAGGED),
                    folder = if (flaggedSpam) MailFolder.SPAM else targetFolder,
                    isAutoFlaggedSpam = flaggedSpam,
                    isBodyLoaded = false
                )
            }

            folder.close(false)
            return Pair(parsed, hasMoreHistory)
        } catch (e: Exception) {
            runCatching { folder?.close(false) }
            closePool()
            if (retryOnAbort) {
                return executeFetch(account, targetFolder, limit, olderThanMessageNumber, retryOnAbort = false)
            }
            throw e
        }
    }

    suspend fun fetchFullBody(
        account: EmailAccount,
        email: EmailMessage
    ): Result<String> = withContext(Dispatchers.IO) {
        connectionMutex.withLock {
            runCatching {
                val store = getOrConnectStore(account)
                val sourceFolderType = if (email.isAutoFlaggedSpam) MailFolder.INBOX else email.folder
                val folder = resolveFolder(store, account.id, sourceFolderType)
                    ?: return@runCatching email.bodyText
                folder.open(Folder.READ_ONLY)
                val uidFolder = folder as? UIDFolder
                val msg = uidFolder?.getMessageByUID(email.uid) ?: folder.getMessage(email.messageNumber)
                val (plain, _) = extractFullContent(msg)
                folder.close(false)
                plain.ifBlank { email.snippet }
            }
        }
    }

    suspend fun applyMessageAction(
        account: EmailAccount,
        email: EmailMessage,
        action: SwipeAction
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (action == SwipeAction.NONE) return@withContext Result.success(Unit)
        connectionMutex.withLock {
            runCatching {
                val store = getOrConnectStore(account)
                val sourceFolderType = if (email.isAutoFlaggedSpam) MailFolder.INBOX else email.folder
                val folder = resolveFolder(store, account.id, sourceFolderType) ?: return@runCatching
                folder.open(Folder.READ_WRITE)
                val uidFolder = folder as? UIDFolder
                val msg = uidFolder?.getMessageByUID(email.uid) ?: folder.getMessage(email.messageNumber)

                when (action) {
                    SwipeAction.NONE -> Unit
                    SwipeAction.TOGGLE_READ -> {
                        msg.setFlag(Flags.Flag.SEEN, !email.isRead)
                    }
                    SwipeAction.STAR -> {
                        msg.setFlag(Flags.Flag.FLAGGED, !email.isStarred)
                    }
                    SwipeAction.ARCHIVE -> {
                        // On Gmail IMAP, removing from Inbox archives into All Mail
                        msg.setFlag(Flags.Flag.DELETED, true)
                    }
                    SwipeAction.DELETE -> {
                        val binFolder = resolveFolder(store, account.id, MailFolder.BIN)
                        if (binFolder != null && email.folder != MailFolder.BIN) {
                            folder.copyMessages(arrayOf(msg), binFolder)
                        }
                        msg.setFlag(Flags.Flag.DELETED, true)
                    }
                    SwipeAction.SPAM -> {
                        val spamFolder = resolveFolder(store, account.id, MailFolder.SPAM)
                        if (spamFolder != null) {
                            folder.copyMessages(arrayOf(msg), spamFolder)
                        }
                        msg.setFlag(Flags.Flag.DELETED, true)
                    }
                }

                folder.close(true)
            }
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

    private fun extractFastSnippet(part: Part): String {
        return try {
            if (part.size > 160_000 && !part.isMimeType("multipart/*")) {
                return ""
            }
            when {
                part.isMimeType("text/plain") -> {
                    val raw = part.content?.toString() ?: ""
                    raw.replace(Regex("\\s+"), " ").trim().take(180)
                }
                part.isMimeType("multipart/*") -> {
                    val mp = part.content as Multipart
                    for (i in 0 until mp.count) {
                        val bp = mp.getBodyPart(i)
                        if (bp.isMimeType("text/plain")) {
                            val txt = extractFastSnippet(bp)
                            if (txt.isNotBlank()) return txt
                        }
                    }
                    for (i in 0 until mp.count) {
                        val bp = mp.getBodyPart(i)
                        if (bp.isMimeType("multipart/*")) {
                            val txt = extractFastSnippet(bp)
                            if (txt.isNotBlank()) return txt
                        }
                    }
                    ""
                }
                part.isMimeType("text/html") -> {
                    val html = (part.content?.toString() ?: "").take(8000)
                    html.replace(Regex("<style[^>]*>.*?</style>", RegexOption.DOT_MATCHES_ALL), "")
                        .replace(Regex("<[^>]+>"), " ")
                        .replace("&nbsp;", " ")
                        .replace("&amp;", "&")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                        .take(180)
                }
                else -> ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractFullContent(part: Part): Pair<String, String?> {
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
                        val (p, h) = extractFullContent(mp.getBodyPart(i))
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
