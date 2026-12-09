package com.leumas.glassmail.data.remote

import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Finds a real logo for an email sender without scraping Google Images.
 *
 * Why the old version never worked: it fetched `google.com/search?tbm=isch` with Jsoup. Google serves
 * non-JavaScript clients a consent / "unusual traffic" page, so there were never any image URLs to find,
 * and every domain was marked as failed.
 *
 * This version asks icon services that are built to be called by apps, then checks each answer is a real,
 * decodable image of a useful size (so we never show the grey "globe" placeholder):
 *  1. Google's favicon service (t1.gstatic.com faviconV2) at 256px, which returns 404 instead of a placeholder
 *  2. The brand's own homepage: apple-touch-icon / large <link rel="icon"> (usually a crisp 180px logo)
 *  3. DuckDuckGo's icon service
 *  4. Google's classic s2 favicon endpoint
 * People on personal domains (gmail.com, outlook.com…) are looked up on Gravatar instead.
 *
 * Results (including misses) are cached on disk, so each sender is only looked up once.
 */
object SenderLogoLookup {

    private const val PREFS = "glassmail_sender_logos"
    private const val NONE = "-"
    private const val HIT_TTL_MS = 30L * 24 * 60 * 60 * 1000
    private const val MISS_TTL_MS = 3L * 24 * 60 * 60 * 1000
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private var prefs: SharedPreferences? = null
    private val memory = ConcurrentHashMap<String, String>()
    private val inFlight = ConcurrentHashMap<String, Deferred<String?>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val networkGate = Semaphore(4)

    private val personalDomains = setOf(
        "gmail.com", "googlemail.com", "outlook.com", "hotmail.com", "hotmail.co.uk",
        "live.com", "live.co.uk", "msn.com", "yahoo.com", "yahoo.co.uk", "ymail.com", "icloud.com",
        "me.com", "mac.com", "aol.com", "proton.me", "protonmail.com", "pm.me", "gmx.com", "gmx.co.uk",
        "zoho.com", "mail.com", "btinternet.com", "sky.com", "virginmedia.com"
    )

    /** Second-level labels used by country registries, e.g. amazon.co.uk, gov.au. */
    private val registrySecondLevel = setOf("co", "com", "org", "net", "ac", "gov", "edu", "ltd", "plc", "me")

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    /** `news@email.amazon.co.uk` -> `amazon.co.uk`. Returns null for personal mailbox providers. */
    fun extractDomain(senderEmail: String): String? {
        val raw = senderEmail.substringAfter("@", "").trim().trimEnd('>').lowercase()
        if (raw.isBlank() || !raw.contains(".")) return null
        val parts = raw.split(".").filter { it.isNotBlank() }
        val domain = when {
            parts.size >= 3 && parts[parts.size - 2] in registrySecondLevel && parts.last().length == 2 ->
                parts.takeLast(3).joinToString(".")
            parts.size >= 2 -> parts.takeLast(2).joinToString(".")
            else -> raw
        }
        return domain.takeIf { it !in personalDomains }
    }

    private fun cacheKey(senderEmail: String): String? {
        val email = senderEmail.trim().lowercase()
        if (!email.contains("@")) return null
        return extractDomain(email) ?: "person:$email"
    }

    /** Instant, non-blocking: a logo we already know about, or null. */
    fun cachedLogoForEmail(senderEmail: String): String? {
        val key = cacheKey(senderEmail) ?: return null
        return readCache(key)?.takeIf { it != NONE }
    }

    /** Looks the sender's logo up (once per domain, de-duplicated across cards) and caches the answer. */
    suspend fun logoForEmail(senderEmail: String): String? {
        val key = cacheKey(senderEmail) ?: return null
        readCache(key)?.let { return it.takeIf { v -> v != NONE } }
        val job = inFlight.getOrPut(key) {
            scope.async {
                val found = networkGate.withPermit {
                    runCatching {
                        if (key.startsWith("person:")) gravatarFor(key.removePrefix("person:")) else resolveDomain(key)
                    }.getOrNull()
                }
                writeCache(key, found)
                inFlight.remove(key)
                found
            }
        }
        return job.await()
    }

    /** Gravatar picture for an address (used for people and for the signed-in user's own avatar). */
    fun gravatarUrl(email: String, sizePx: Int = 200): String {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(email.trim().lowercase().toByteArray())
            .joinToString("") { "%02x".format(it) }
        return "https://www.gravatar.com/avatar/$hash?s=$sizePx&d=404"
    }

    private fun gravatarFor(email: String): String? {
        val url = gravatarUrl(email)
        return probe(url)?.takeIf { it.sizePx >= 32 }?.url
    }

    private fun resolveDomain(domain: String): String? {
        val gstatic = probe(
            "https://t1.gstatic.com/faviconV2?client=SOCIAL&type=FAVICON" +
                "&fallback_opts=TYPE,SIZE,URL&url=https://$domain&size=256"
        )
        if (gstatic != null && gstatic.sizePx >= 96) return gstatic.url

        val homepage = homepageIcon(domain)
        val best = listOfNotNull(gstatic, homepage).maxByOrNull { it.sizePx }
        if (best != null && best.sizePx >= 48) return best.url

        val ddg = probe("https://icons.duckduckgo.com/ip3/$domain.ico")
        val s2 = probe("https://www.google.com/s2/favicons?domain=$domain&sz=128")
        // Google's s2 "unknown site" globe is exactly 16px: anything that small is treated as a miss.
        return listOfNotNull(best, ddg, s2).filter { it.sizePx >= 32 }.maxByOrNull { it.sizePx }?.url
    }

    private fun homepageIcon(domain: String): Probe? {
        val candidates = runCatching {
            val doc = Jsoup.connect("https://$domain")
                .userAgent(USER_AGENT)
                .header("Accept-Language", "en-GB,en;q=0.9")
                .followRedirects(true)
                .timeout(6000)
                .get()
            doc.select("link[rel~=(?i)icon][href]")
                .mapNotNull { el ->
                    val href = el.absUrl("href").takeIf { it.startsWith("http") } ?: return@mapNotNull null
                    if (href.endsWith(".svg", ignoreCase = true)) return@mapNotNull null
                    val rel = el.attr("rel").lowercase()
                    val declared = Regex("(\\d+)x\\d+").find(el.attr("sizes"))?.groupValues?.get(1)?.toIntOrNull() ?: 0
                    val score = declared + if ("apple-touch-icon" in rel) 1000 else 0
                    href to score
                }
                .sortedByDescending { it.second }
                .map { it.first }
                .distinct()
                .take(3)
        }.getOrDefault(emptyList()) + "https://$domain/apple-touch-icon.png"

        for (url in candidates.distinct()) {
            val p = probe(url)
            if (p != null && p.sizePx >= 48) return p
        }
        return null
    }

    private data class Probe(val url: String, val sizePx: Int)

    /** Downloads [url] and returns its pixel size if it is a decodable bitmap image, else null. */
    private fun probe(url: String): Probe? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "image/avif,image/webp,image/png,image/*;q=0.8,*/*;q=0.5")
            }
            val c = conn!!
            if (c.responseCode !in 200..299) return@runCatching null
            val type = c.contentType.orEmpty().lowercase()
            if (type.isNotEmpty() && !type.startsWith("image/") && "octet-stream" !in type) return@runCatching null
            if ("svg" in type) return@runCatching null
            val bytes = c.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > 2_000_000) return@runCatching null
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return@runCatching null
            Probe(c.url.toString(), minOf(opts.outWidth, opts.outHeight))
        }.getOrNull().also { conn?.disconnect() }
    }

    private fun readCache(key: String): String? {
        memory[key]?.let { return it }
        val stored = prefs?.getString(key, null) ?: return null
        val value = stored.substringBeforeLast("|")
        val savedAt = stored.substringAfterLast("|").toLongOrNull() ?: 0L
        val ttl = if (value == NONE) MISS_TTL_MS else HIT_TTL_MS
        if (System.currentTimeMillis() - savedAt > ttl) return null
        memory[key] = value
        return value
    }

    private fun writeCache(key: String, url: String?) {
        val value = url ?: NONE
        memory[key] = value
        prefs?.edit()?.putString(key, "$value|${System.currentTimeMillis()}")?.apply()
    }
}
