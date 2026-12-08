package com.leumas.glassmail.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

object SenderLogoLookup {

    private val logoCache = ConcurrentHashMap<String, String>()
    private val failedDomains = ConcurrentHashMap.newKeySet<String>()

    private val genericPersonalDomains = setOf(
        "gmail.com", "googlemail.com", "outlook.com", "hotmail.com", "hotmail.co.uk",
        "live.com", "live.co.uk", "yahoo.com", "yahoo.co.uk", "icloud.com",
        "me.com", "mac.com", "aol.com", "proton.me", "protonmail.com"
    )

    fun extractDomain(senderEmail: String): String? {
        val raw = senderEmail.substringAfter("@", "").trim().lowercase()
        if (raw.isBlank() || !raw.contains(".")) return null
        val parts = raw.split(".")
        val domain = if (parts.size >= 3 && parts[parts.size - 2] in setOf("co", "org", "ac", "gov", "net")) {
            parts.takeLast(3).joinToString(".")
        } else if (parts.size >= 2) {
            parts.takeLast(2).joinToString(".")
        } else {
            raw
        }
        return domain.takeIf { it !in genericPersonalDomains }
    }

    fun cachedLogoForEmail(senderEmail: String): String? {
        val domain = extractDomain(senderEmail) ?: return null
        return logoCache[domain]
    }

    suspend fun findFirstGoogleImageLogo(senderEmail: String): String? = withContext(Dispatchers.IO) {
        val domain = extractDomain(senderEmail) ?: return@withContext null
        logoCache[domain]?.let { return@withContext it }
        if (domain in failedDomains) return@withContext null

        val found = runCatching {
            val query = URLEncoder.encode("$domain logo", "UTF-8")
            val url = "https://www.google.com/search?tbm=isch&q=$query"
            val doc = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
                .header("Accept-Language", "en-GB,en;q=0.9")
                .timeout(6000)
                .get()

            val html = doc.html()
            val directRegex = Regex("""\["(https?://[^"\\]+\.(?:png|jpg|jpeg|webp))",\d+,\d+\]""", RegexOption.IGNORE_CASE)
            val directUrl = directRegex.findAll(html)
                .map { it.groupValues[1] }
                .firstOrNull { candidate ->
                    !candidate.contains("google.com") &&
                        !candidate.contains("gstatic.com") &&
                        !candidate.contains("googleapis.com")
                }

            if (!directUrl.isNullOrBlank()) {
                return@runCatching directUrl
            }

            doc.select("img[src^=http]")
                .map { it.attr("src") }
                .firstOrNull { src ->
                    !src.contains("google.com/images") &&
                        !src.contains("gstatic.com/images/branding")
                }
        }.getOrNull()

        if (!found.isNullOrBlank()) {
            logoCache[domain] = found
            found
        } else {
            failedDomains.add(domain)
            null
        }
    }
}
