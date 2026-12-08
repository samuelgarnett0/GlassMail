package com.leumas.glassmail.data.remote

import android.util.Base64
import com.leumas.glassmail.domain.KeyInfoExtractor
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.MailAccount
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import jakarta.mail.Authenticator
import jakarta.mail.FetchProfile
import jakarta.mail.Flags
import jakarta.mail.Folder
import jakarta.mail.Message
import jakarta.mail.Multipart
import jakarta.mail.Part
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Properties

object ImapSmtpMailClient {

    suspend fun verifyCredentials(account: MailAccount): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = createImapSession(account)
            val store = session.getStore("imaps")
            store.connect(account.imapHost, account.imapPort, account.email, account.password)
            store.close()
        }
    }

    suspend fun fetchRecentMessages(
        account: MailAccount,
        maxPerFolder: Int = 35
    ): Result<List<EmailMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            val session = createImapSession(account)
            val store = session.getStore("imaps")
            store.connect(account.imapHost, account.imapPort, account.email, account.password)

            val allFetched = mutableListOf<EmailMessage>()

            val folderCandidates = listOf(
                "INBOX" to MailDestination.INBOX,
                "[Gmail]/Sent Mail" to MailDestination.DRAFTS_SENT,
                "Sent" to MailDestination.DRAFTS_SENT,
                "Sent Items" to MailDestination.DRAFTS_SENT,
                "[Gmail]/Spam" to MailDestination.SPAM,
                "Junk" to MailDestination.SPAM,
                "[Gmail]/Trash" to MailDestination.BIN,
                "Trash" to MailDestination.BIN,
                "Deleted Items" to MailDestination.BIN
            )

            val seenDestinations = mutableSetOf<MailDestination>()

            for ((folderName, destination) in folderCandidates) {
                if (destination != MailDestination.INBOX && seenDestinations.contains(destination)) continue
                val folder = runCatching { store.getFolder(folderName) }.getOrNull() ?: continue
                if (!runCatching { folder.exists() }.getOrDefault(false)) continue

                seenDestinations.add(destination)
                folder.open(Folder.READ_ONLY)
                val total = folder.messageCount
                if (total > 0) {
                    val start = (total - maxPerFolder + 1).coerceAtLeast(1)
                    val msgs = folder.getMessages(start, total)
                    val fp = FetchProfile().apply {
                        add(FetchProfile.Item.ENVELOPE)
                        add(FetchProfile.Item.FLAGS)
                        add(FetchProfile.Item.CONTENT_INFO)
                    }
                    folder.fetch(msgs, fp)

                    for (m in msgs.reversed()) {
                        runCatching {
                            parseMessage(m, account.email, destination)
                        }.getOrNull()?.let { allFetched.add(it) }
                    }
                }
                folder.close(false)
            }

            store.close()
            allFetched
        }
    }

    suspend fun sendEmail(
        account: MailAccount,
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
                setFrom(InternetAddress(account.email))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(to))
                setSubject(subject, "UTF-8")
                setText(body, "UTF-8")
            }

            Transport.send(message)
        }
    }

    private fun createImapSession(account: MailAccount): Session {
        val props = Properties().apply {
            put("mail.store.protocol", "imaps")
            put("mail.imaps.host", account.imapHost)
            put("mail.imaps.port", account.imapPort.toString())
            put("mail.imaps.ssl.enable", "true")
            put("mail.imaps.connectiontimeout", "10000")
            put("mail.imaps.timeout", "15000")
        }
        return Session.getInstance(props)
    }

    private fun parseMessage(
        msg: Message,
        accountEmail: String,
        destination: MailDestination
    ): EmailMessage {
        val fromAddr = (msg.from?.firstOrNull() as? InternetAddress)
        val senderEmail = fromAddr?.address.orEmpty()
        val senderName = fromAddr?.personal?.takeIf { it.isNotBlank() }
            ?: senderEmail.substringBefore("@").ifBlank { "Unknown Sender" }

        val subject = msg.subject?.takeIf { it.isNotBlank() } ?: "(No Subject)"
        val sentMillis = (msg.sentDate ?: msg.receivedDate)?.time ?: System.currentTimeMillis()
        val timestamp = LocalDateTime.ofInstant(Instant.ofEpochMilli(sentMillis), ZoneId.systemDefault())
        val isUnread = !msg.flags.contains(Flags.Flag.SEEN)
        val isStarred = msg.flags.contains(Flags.Flag.FLAGGED)

        val extracted = ExtractedContent()
        extractParts(msg, extracted)

        val rawHtml = extracted.htmlParts.joinToString("\n").takeIf { it.isNotBlank() }
        val cleanText = if (rawHtml != null) {
            val doc = Jsoup.parse(rawHtml)
            doc.select("img[src]").forEach { img ->
                val src = img.absUrl("src").ifBlank { img.attr("src") }
                if (src.startsWith("http://") || src.startsWith("https://")) {
                    extracted.imageUrls.add(src)
                } else if (src.startsWith("cid:")) {
                    val cid = src.removePrefix("cid:").trim('<', '>')
                    extracted.cidDataUris[cid]?.let { dataUri ->
                        extracted.imageUrls.add(dataUri)
                    }
                }
            }
            doc.body()?.text()?.trim().orEmpty()
        } else {
            extracted.plainParts.joinToString("\n").trim()
        }

        val finalBody = cleanText.ifBlank { "(Empty message body)" }
        val preview = finalBody.replace(Regex("""\s+"""), " ").take(110)
        val insights = KeyInfoExtractor.extract(subject, finalBody)
        val category = classifyCategory(senderEmail, subject, finalBody)
        val stableId = "${accountEmail}_${destination.name}_${sentMillis}_${subject.hashCode()}_${senderEmail.hashCode()}"

        return EmailMessage(
            id = stableId,
            accountEmail = accountEmail,
            senderName = senderName,
            senderEmail = senderEmail,
            subject = subject,
            preview = preview,
            body = finalBody,
            htmlBody = rawHtml,
            imageUrls = extracted.imageUrls.distinct(),
            keyInsights = insights,
            timestamp = timestamp,
            isUnread = isUnread,
            isStarred = isStarred,
            isDirectPersonal = category == MailCategory.PRIMARY,
            category = category,
            destination = destination
        )
    }

    private class ExtractedContent {
        val plainParts = mutableListOf<String>()
        val htmlParts = mutableListOf<String>()
        val imageUrls = mutableListOf<String>()
        val cidDataUris = mutableMapOf<String, String>()
    }

    private fun extractParts(part: Part, out: ExtractedContent) {
        when {
            part.isMimeType("text/plain") && part.disposition != Part.ATTACHMENT -> {
                (part.content as? String)?.let { out.plainParts.add(it) }
            }
            part.isMimeType("text/html") && part.disposition != Part.ATTACHMENT -> {
                (part.content as? String)?.let { out.htmlParts.add(it) }
            }
            part.isMimeType("multipart/*") -> {
                val mp = part.content as? Multipart ?: return
                for (i in 0 until mp.count) {
                    extractParts(mp.getBodyPart(i), out)
                }
            }
            part.isMimeType("image/*") -> {
                val contentType = part.contentType.substringBefore(";").trim()
                val bytes = ByteArrayOutputStream().use { bos ->
                    part.inputStream.copyTo(bos)
                    bos.toByteArray()
                }
                if (bytes.isNotEmpty() && bytes.size <= 1_500_000) {
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val dataUri = "data:$contentType;base64,$b64"
                    out.imageUrls.add(dataUri)
                    val cidHeader = part.getHeader("Content-ID")?.firstOrNull()?.trim('<', '>')
                    if (!cidHeader.isNullOrBlank()) {
                        out.cidDataUris[cidHeader] = dataUri
                    }
                }
            }
        }
    }

    private fun classifyCategory(senderEmail: String, subject: String, body: String): MailCategory {
        val lower = "$senderEmail $subject $body".lowercase()
        return when {
            listOf("unsubscribe", "% off", "voucher", "deal", "promo", "sale", "offer").any { it in lower } ->
                MailCategory.PROMOTIONS
            listOf("delivery", "parcel", "tracking", "order", "invoice", "receipt", "statement", "security", "github").any { it in lower } ->
                MailCategory.UPDATES
            listOf("discord", "reddit", "youtube", "steam", "twitch", "instagram", "facebook").any { it in lower } ->
                MailCategory.SOCIAL
            else -> MailCategory.PRIMARY
        }
    }
}
