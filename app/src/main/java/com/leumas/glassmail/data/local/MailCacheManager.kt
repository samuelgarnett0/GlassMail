package com.leumas.glassmail.data.local

import android.content.Context
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.SyncStorageConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Fast on-disk local storage for all synced emails and per-account highest UID watermarks.
 * Enforces the user's storage size limit (MB) by pruning oldest cached entries when exceeded.
 */
class MailCacheManager(private val context: Context) {

    private companion object {
        const val CACHE_FORMAT_VERSION = 2
    }

    private val cacheDir: File by lazy {
        File(context.filesDir, "glassmail_cache").apply { mkdirs() }
    }

    private val imageCacheDir: File by lazy {
        File(cacheDir, "inline_images").apply { mkdirs() }
    }

    private val formatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    private fun accountFile(accountId: String): File {
        val safe = accountId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(cacheDir, "emails_$safe.json")
    }

    private fun watermarkFile(accountId: String): File {
        val safe = accountId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(cacheDir, "watermark_$safe.json")
    }

    suspend fun getHighestSyncedUid(accountId: String, folderName: String): Long =
        withContext(Dispatchers.IO) {
            val file = watermarkFile(accountId)
            if (!file.exists()) return@withContext 0L
            runCatching {
                val obj = JSONObject(file.readText())
                obj.optLong(folderName, 0L)
            }.getOrDefault(0L)
        }

    suspend fun setHighestSyncedUid(accountId: String, folderName: String, uid: Long) =
        withContext(Dispatchers.IO) {
            val file = watermarkFile(accountId)
            val obj = if (file.exists()) {
                runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
            } else {
                JSONObject()
            }
            val current = obj.optLong(folderName, 0L)
            if (uid > current) {
                obj.put(folderName, uid)
                file.writeText(obj.toString())
            }
        }

    suspend fun loadCachedEmails(accountId: String): List<EmailMessage> =
        withContext(Dispatchers.IO) {
            val file = accountFile(accountId)
            if (!file.exists()) return@withContext emptyList()
            runCatching {
                val arr = JSONArray(file.readText())
                val list = ArrayList<EmailMessage>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        EmailMessage(
                            id = o.getString("id"),
                            senderName = o.optString("senderName", ""),
                            senderEmail = o.optString("senderEmail", ""),
                            subject = o.optString("subject", "(No Subject)"),
                            preview = o.optString("preview", ""),
                            body = o.optString("body", ""),
                            htmlBody = o.optString("htmlBody", "").ifBlank { null },
                            accountEmail = o.optString("accountEmail", ""),
                            timestamp = runCatching {
                                LocalDateTime.parse(o.getString("timestamp"), formatter)
                            }.getOrElse { LocalDateTime.now() },
                            isUnread = o.optBoolean("isUnread", false),
                            isStarred = o.optBoolean("isStarred", false),
                            isDirectPersonal = o.optBoolean("isDirectPersonal", false),
                            category = runCatching {
                                MailCategory.valueOf(o.optString("category", MailCategory.PRIMARY.name))
                            }.getOrDefault(MailCategory.PRIMARY),
                            destination = runCatching {
                                MailDestination.valueOf(o.optString("destination", MailDestination.INBOX.name))
                            }.getOrDefault(MailDestination.INBOX),
                            isDraft = o.optBoolean("isDraft", false)
                        )
                    )
                }
                list.sortedByDescending { it.timestamp }
            }.getOrDefault(emptyList())
        }

    suspend fun upsertEmails(
        accountId: String,
        incoming: List<EmailMessage>,
        config: SyncStorageConfig
    ): List<EmailMessage> = withContext(Dispatchers.IO) {
        val existing = loadCachedEmails(accountId).associateBy { it.id }.toMutableMap()
        for (msg in incoming) {
            val local = existing[msg.id]
            // Keep what the user did on this device (binned, archived, read, starred) when the server
            // sends the same message again, e.g. during a re-sync.
            existing[msg.id] = if (local == null) {
                msg
            } else {
                msg.copy(
                    destination = local.destination,
                    isUnread = msg.isUnread && local.isUnread,
                    isStarred = msg.isStarred || local.isStarred,
                    isDraft = local.isDraft
                )
            }
        }
        val merged = existing.values.sortedByDescending { it.timestamp }
        saveEmailsWithLimit(accountId, merged, config.storageLimitMb)
    }

    suspend fun saveEmailsWithLimit(
        accountId: String,
        emails: List<EmailMessage>,
        storageLimitMb: Int
    ): List<EmailMessage> = withContext(Dispatchers.IO) {
        val maxBytes = storageLimitMb.coerceAtLeast(25).toLong() * 1024L * 1024L
        var working = emails.sortedByDescending { it.timestamp }

        while (working.size > 50 && currentCacheSizeBytes() > maxBytes) {
            working = working.dropLast(25)
            pruneOldestImages(keepCount = 60)
        }

        val arr = JSONArray()
        for (msg in working) {
            val o = JSONObject().apply {
                put("id", msg.id)
                put("senderName", msg.senderName)
                put("senderEmail", msg.senderEmail)
                put("subject", msg.subject)
                put("preview", msg.preview)
                put("body", msg.body)
                msg.htmlBody?.let { put("htmlBody", it) }
                put("accountEmail", msg.accountEmail)
                put("timestamp", msg.timestamp.format(formatter))
                put("isUnread", msg.isUnread)
                put("isStarred", msg.isStarred)
                put("isDirectPersonal", msg.isDirectPersonal)
                put("category", msg.category.name)
                put("destination", msg.destination.name)
                put("isDraft", msg.isDraft)
            }
            arr.put(o)
        }
        accountFile(accountId).writeText(arr.toString())
        working
    }

    fun currentCacheSizeBytes(): Long {
        fun folderBytes(dir: File): Long =
            dir.listFiles()?.sumOf { if (it.isDirectory) folderBytes(it) else it.length() } ?: 0L
        return folderBytes(cacheDir)
    }

    fun currentCacheSizeMb(): Float {
        return currentCacheSizeBytes() / (1024f * 1024f)
    }

    /**
     * Cache format 2 stores each email's HTML. Caches from older builds only have flattened text,
     * so reset the sync watermarks once: the next sync re-downloads them (keeping local state).
     */
    suspend fun migrateIfNeeded() = withContext(Dispatchers.IO) {
        val marker = File(cacheDir, "format_version")
        val current = runCatching { marker.readText().trim().toInt() }.getOrDefault(1)
        if (current < CACHE_FORMAT_VERSION) {
            cacheDir.listFiles()?.filter { it.name.startsWith("watermark_") }?.forEach { it.delete() }
            marker.writeText(CACHE_FORMAT_VERSION.toString())
        }
    }

    suspend fun deleteAccountCache(accountId: String) = withContext(Dispatchers.IO) {
        accountFile(accountId).delete()
        watermarkFile(accountId).delete()
    }

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        cacheDir.deleteRecursively()
        cacheDir.mkdirs()
        imageCacheDir.mkdirs()
        File(cacheDir, "format_version").writeText(CACHE_FORMAT_VERSION.toString())
    }

    private fun pruneOldestImages(keepCount: Int) {
        val imgs = imageCacheDir.listFiles()?.sortedBy { it.lastModified() } ?: return
        if (imgs.size > keepCount) {
            imgs.take(imgs.size - keepCount).forEach { it.delete() }
        }
    }
}
