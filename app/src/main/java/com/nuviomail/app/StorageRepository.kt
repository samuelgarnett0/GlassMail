package com.nuviomail.app

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class StorageRepository(private val context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val securePrefs = EncryptedSharedPreferences.create(
        context,
        "nuvio_mail_secure_vault",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val uiPrefs = context.getSharedPreferences("nuvio_mail_ui", Context.MODE_PRIVATE)
    private val cacheDir = File(context.filesDir, "mail_cache").apply { mkdirs() }

    fun loadAccounts(): List<EmailAccount> {
        val raw = securePrefs.getString("accounts_json", "[]") ?: "[]"
        val array = JSONArray(raw)
        val list = mutableListOf<EmailAccount>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                EmailAccount(
                    id = obj.getString("id"),
                    displayName = obj.getString("displayName"),
                    email = obj.getString("email"),
                    password = obj.getString("password"),
                    imapHost = obj.getString("imapHost"),
                    imapPort = obj.optInt("imapPort", 993),
                    smtpHost = obj.getString("smtpHost"),
                    smtpPort = obj.optInt("smtpPort", 465),
                    avatarColorHex = obj.optLong("avatarColorHex", 0xFF38BDF8)
                )
            )
        }
        return list
    }

    fun saveAccounts(accounts: List<EmailAccount>) {
        val array = JSONArray()
        accounts.forEach { acc ->
            val obj = JSONObject().apply {
                put("id", acc.id)
                put("displayName", acc.displayName)
                put("email", acc.email)
                put("password", acc.password)
                put("imapHost", acc.imapHost)
                put("imapPort", acc.imapPort)
                put("smtpHost", acc.smtpHost)
                put("smtpPort", acc.smtpPort)
                put("avatarColorHex", acc.avatarColorHex)
            }
            array.put(obj)
        }
        securePrefs.edit().putString("accounts_json", array.toString()).apply()
    }

    fun loadCachedMessages(accountId: String, folder: MailFolder): List<EmailMessage> {
        return runCatching {
            val file = File(cacheDir, "${accountId}_${folder.name}.json")
            if (!file.exists()) return emptyList()
            val array = JSONArray(file.readText())
            val list = mutableListOf<EmailMessage>()
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                list.add(
                    EmailMessage(
                        uid = o.getLong("uid"),
                        messageNumber = o.getInt("messageNumber"),
                        senderName = o.getString("senderName"),
                        senderEmail = o.getString("senderEmail"),
                        subject = o.getString("subject"),
                        snippet = o.getString("snippet"),
                        bodyText = o.optString("bodyText", o.getString("snippet")),
                        bodyHtml = null,
                        dateFormatted = o.getString("dateFormatted"),
                        timestamp = o.getLong("timestamp"),
                        isRead = o.getBoolean("isRead"),
                        isStarred = o.getBoolean("isStarred"),
                        folder = folder,
                        isAutoFlaggedSpam = o.optBoolean("isAutoFlaggedSpam", false),
                        isBodyLoaded = o.optBoolean("isBodyLoaded", false)
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    fun saveCachedMessages(accountId: String, folder: MailFolder, messages: List<EmailMessage>) {
        runCatching {
            val file = File(cacheDir, "${accountId}_${folder.name}.json")
            val array = JSONArray()
            messages.take(120).forEach { m ->
                val o = JSONObject().apply {
                    put("uid", m.uid)
                    put("messageNumber", m.messageNumber)
                    put("senderName", m.senderName)
                    put("senderEmail", m.senderEmail)
                    put("subject", m.subject)
                    put("snippet", m.snippet)
                    put("bodyText", m.bodyText.take(4000))
                    put("dateFormatted", m.dateFormatted)
                    put("timestamp", m.timestamp)
                    put("isRead", m.isRead)
                    put("isStarred", m.isStarred)
                    put("isAutoFlaggedSpam", m.isAutoFlaggedSpam)
                    put("isBodyLoaded", m.isBodyLoaded)
                }
                array.put(o)
            }
            file.writeText(array.toString())
        }
    }

    fun loadCustomization(): UiCustomization {
        val folderNames = uiPrefs.getString("visibleFolders", null)
        val folders = if (folderNames.isNullOrBlank()) {
            listOf(MailFolder.INBOX, MailFolder.DRAFTS, MailFolder.SPAM, MailFolder.BIN)
        } else {
            folderNames.split(",").mapNotNull { runCatching { MailFolder.valueOf(it) }.getOrNull() }
                .ifEmpty { listOf(MailFolder.INBOX) }
        }

        return UiCustomization(
            amoledBlack = uiPrefs.getBoolean("amoledBlack", false),
            glassOpacity = uiPrefs.getFloat("glassOpacity", 0.72f),
            dockOpacity = uiPrefs.getFloat("dockOpacity", 0.84f),
            headerOpacity = uiPrefs.getFloat("headerOpacity", 0.78f),
            cornerRadiusDp = uiPrefs.getInt("cornerRadiusDp", 18),
            density = runCatching {
                CardDensity.valueOf(uiPrefs.getString("density", "COZY") ?: "COZY")
            }.getOrDefault(CardDensity.COZY),
            accentColorHex = uiPrefs.getLong("accentColorHex", 0xFF38BDF8),
            showAvatars = uiPrefs.getBoolean("showAvatars", true),
            showBrandWatermarks = uiPrefs.getBoolean("showBrandWatermarks", true),
            previewLines = uiPrefs.getInt("previewLines", 2),
            autoFilterSpam = uiPrefs.getBoolean("autoFilterSpam", true),
            bundleSendersPerDay = uiPrefs.getBoolean("bundleSendersPerDay", true),
            showQuickCatchUp = uiPrefs.getBoolean("showQuickCatchUp", true),
            catchUpShape = runCatching {
                CatchUpCardShape.valueOf(uiPrefs.getString("catchUpShape", "SQUARE") ?: "SQUARE")
            }.getOrDefault(CatchUpCardShape.SQUARE),
            syncFrequency = runCatching {
                SyncFrequency.valueOf(uiPrefs.getString("syncFrequency", "EVERY_5_MIN") ?: "EVERY_5_MIN")
            }.getOrDefault(SyncFrequency.EVERY_5_MIN),
            backgroundMode = runCatching {
                BackgroundMode.valueOf(uiPrefs.getString("backgroundMode", "AMBIENT") ?: "AMBIENT")
            }.getOrDefault(BackgroundMode.AMBIENT),
            gradientPresetId = uiPrefs.getString("gradientPresetId", "aurora") ?: "aurora",
            onlineWallpaperUrl = uiPrefs.getString(
                "onlineWallpaperUrl",
                "https://images.unsplash.com/photo-1534796636912-3b95b3ab5986?w=1080&q=80"
            ) ?: "https://images.unsplash.com/photo-1534796636912-3b95b3ab5986?w=1080&q=80",
            backgroundDimAlpha = uiPrefs.getFloat("backgroundDimAlpha", 0.45f),
            swipeRightShortAction = runCatching {
                SwipeAction.valueOf(uiPrefs.getString("swipeRightShort", "TOGGLE_READ") ?: "TOGGLE_READ")
            }.getOrDefault(SwipeAction.TOGGLE_READ),
            swipeRightLongAction = runCatching {
                SwipeAction.valueOf(uiPrefs.getString("swipeRightLong", "DELETE") ?: "DELETE")
            }.getOrDefault(SwipeAction.DELETE),
            swipeLeftShortAction = runCatching {
                SwipeAction.valueOf(uiPrefs.getString("swipeLeftShort", "STAR") ?: "STAR")
            }.getOrDefault(SwipeAction.STAR),
            swipeLeftLongAction = runCatching {
                SwipeAction.valueOf(uiPrefs.getString("swipeLeftLong", "SPAM") ?: "SPAM")
            }.getOrDefault(SwipeAction.SPAM),
            visibleFolders = folders
        )
    }

    fun saveCustomization(config: UiCustomization) {
        uiPrefs.edit()
            .putBoolean("amoledBlack", config.amoledBlack)
            .putFloat("glassOpacity", config.glassOpacity)
            .putFloat("dockOpacity", config.dockOpacity)
            .putFloat("headerOpacity", config.headerOpacity)
            .putInt("cornerRadiusDp", config.cornerRadiusDp)
            .putString("density", config.density.name)
            .putLong("accentColorHex", config.accentColorHex)
            .putBoolean("showAvatars", config.showAvatars)
            .putBoolean("showBrandWatermarks", config.showBrandWatermarks)
            .putInt("previewLines", config.previewLines)
            .putBoolean("autoFilterSpam", config.autoFilterSpam)
            .putBoolean("bundleSendersPerDay", config.bundleSendersPerDay)
            .putBoolean("showQuickCatchUp", config.showQuickCatchUp)
            .putString("catchUpShape", config.catchUpShape.name)
            .putString("syncFrequency", config.syncFrequency.name)
            .putString("backgroundMode", config.backgroundMode.name)
            .putString("gradientPresetId", config.gradientPresetId)
            .putString("onlineWallpaperUrl", config.onlineWallpaperUrl)
            .putFloat("backgroundDimAlpha", config.backgroundDimAlpha)
            .putString("swipeRightShort", config.swipeRightShortAction.name)
            .putString("swipeRightLong", config.swipeRightLongAction.name)
            .putString("swipeLeftShort", config.swipeLeftShortAction.name)
            .putString("swipeLeftLong", config.swipeLeftLongAction.name)
            .putString("visibleFolders", config.visibleFolders.joinToString(",") { it.name })
            .apply()
    }
}
