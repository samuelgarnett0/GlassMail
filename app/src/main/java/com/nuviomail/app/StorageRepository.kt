package com.nuviomail.app

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

class StorageRepository(context: Context) {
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
            previewLines = uiPrefs.getInt("previewLines", 2),
            autoFilterSpam = uiPrefs.getBoolean("autoFilterSpam", true),
            swipeLeftAction = runCatching {
                SwipeAction.valueOf(uiPrefs.getString("swipeLeft", "DELETE") ?: "DELETE")
            }.getOrDefault(SwipeAction.DELETE),
            swipeRightAction = runCatching {
                SwipeAction.valueOf(uiPrefs.getString("swipeRight", "TOGGLE_READ") ?: "TOGGLE_READ")
            }.getOrDefault(SwipeAction.TOGGLE_READ),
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
            .putInt("previewLines", config.previewLines)
            .putBoolean("autoFilterSpam", config.autoFilterSpam)
            .putString("swipeLeft", config.swipeLeftAction.name)
            .putString("swipeRight", config.swipeRightAction.name)
            .putString("visibleFolders", config.visibleFolders.joinToString(",") { it.name })
            .apply()
    }
}
