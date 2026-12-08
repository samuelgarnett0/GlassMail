package com.nuviomail.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class StorageRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("nuviomail_prefs_v2", Context.MODE_PRIVATE)
    private val cacheDir = File(context.filesDir, "mail_cache").apply { mkdirs() }
    private val logoDir = File(context.filesDir, "brand_logos").apply { mkdirs() }
    private val logoIndexFile = File(logoDir, "logo_index.json")

    @Volatile
    private var cachedLogoIndex: JSONObject? = null

    // --- Accounts ---

    fun saveAccounts(accounts: List<MailAccount>) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(JSONObject().apply {
                put("id", acc.id)
                put("email", acc.email)
                put("displayName", acc.displayName)
                put("profilePicUrl", acc.profilePicUrl ?: JSONObject.NULL)
                put("imapHost", acc.imapHost)
                put("imapPort", acc.imapPort)
                put("smtpHost", acc.smtpHost)
                put("smtpPort", acc.smtpPort)
                put("password", acc.password)
                put("useSsl", acc.useSsl)
                put("accentColorHex", acc.accentColorHex)
            })
        }
        prefs.edit().putString("accounts_json", arr.toString()).apply()
    }

    fun loadAccounts(): List<MailAccount> {
        val raw = prefs.getString("accounts_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                MailAccount(
                    id = obj.getString("id"),
                    email = obj.getString("email"),
                    displayName = obj.getString("displayName"),
                    profilePicUrl = obj.optString("profilePicUrl", "").takeIf { it.isNotBlank() && it != "null" },
                    imapHost = obj.getString("imapHost"),
                    imapPort = obj.optInt("imapPort", 993),
                    smtpHost = obj.getString("smtpHost"),
                    smtpPort = obj.optInt("smtpPort", 587),
                    password = obj.getString("password"),
                    useSsl = obj.optBoolean("useSsl", true),
                    accentColorHex = obj.optString("accentColorHex", "#38BDF8")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun getActiveAccountId(): String? = prefs.getString("active_account_id", null)

    fun setActiveAccountId(id: String) {
        prefs.edit().putString("active_account_id", id).apply()
    }

    // --- Liquid Glass Configuration ---

    fun saveConfig(config: LiquidGlassConfig) {
        val obj = JSONObject().apply {
            put("userPillStyle", config.userPillStyle.name)
            put("topBarAlignment", config.topBarAlignment.name)
            put("pullToRefreshEnabled", config.pullToRefreshEnabled)
            put("showManualRefreshIcon", config.showManualRefreshIcon)
            put("autoHideBottomPill", config.autoHideBottomPill)
            put("pillLabelMode", config.pillLabelMode.name)
            put("enabledPillFolders", JSONArray(config.enabledPillFolders.map { it.name }))
            put("reflectLogoColorGlow", config.reflectLogoColorGlow)
            put("ambientHeaderGlow", config.ambientHeaderGlow)
            put("pullUpSubcategoriesEnabled", config.pullUpSubcategoriesEnabled)
            put("searchPlacement", config.searchPlacement.name)
            put("enabledFilterChips", JSONArray(config.enabledFilterChips.map { it.name }))
            put("notificationsEnabled", config.notificationsEnabled)
            put("soundEffectsEnabled", config.soundEffectsEnabled)
            put("vibrationIntensity", config.vibrationIntensity.toDouble())
            put("glassOpacity", config.glassOpacity.toDouble())
            put("chromaticDispersion", config.chromaticDispersion.toDouble())

            val rulesArr = JSONArray()
            config.categoryRules.forEach { r ->
                rulesArr.put(JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("senderOrKeywordPattern", r.senderOrKeywordPattern)
                    put("targetFolder", r.targetFolder.name)
                    put("enabled", r.enabled)
                })
            }
            put("categoryRules", rulesArr)
        }
        prefs.edit().putString("liquid_glass_config", obj.toString()).apply()
    }

    fun loadConfig(): LiquidGlassConfig {
        val raw = prefs.getString("liquid_glass_config", null) ?: return LiquidGlassConfig()
        return runCatching {
            val obj = JSONObject(raw)
            val foldersArr = obj.optJSONArray("enabledPillFolders")
            val folders = if (foldersArr != null && foldersArr.length() > 0) {
                (0 until foldersArr.length()).mapNotNull { idx ->
                    runCatching { MailFolder.valueOf(foldersArr.getString(idx)) }.getOrNull()
                }
            } else {
                LiquidGlassConfig().enabledPillFolders
            }

            val chipsArr = obj.optJSONArray("enabledFilterChips")
            val chips = if (chipsArr != null && chipsArr.length() > 0) {
                (0 until chipsArr.length()).mapNotNull { idx ->
                    runCatching { FilterChipType.valueOf(chipsArr.getString(idx)) }.getOrNull()
                }
            } else {
                FilterChipType.entries.toList()
            }

            val rulesArr = obj.optJSONArray("categoryRules") ?: JSONArray()
            val rules = (0 until rulesArr.length()).mapNotNull { idx ->
                runCatching {
                    val r = rulesArr.getJSONObject(idx)
                    CategoryRedirectRule(
                        id = r.getString("id"),
                        name = r.getString("name"),
                        senderOrKeywordPattern = r.getString("senderOrKeywordPattern"),
                        targetFolder = MailFolder.valueOf(r.getString("targetFolder")),
                        enabled = r.optBoolean("enabled", true)
                    )
                }.getOrNull()
            }

            LiquidGlassConfig(
                userPillStyle = runCatching {
                    UserPillStyle.valueOf(obj.optString("userPillStyle", UserPillStyle.PIC_AND_NAME.name))
                }.getOrDefault(UserPillStyle.PIC_AND_NAME),
                topBarAlignment = runCatching {
                    TopBarAlignment.valueOf(obj.optString("topBarAlignment", TopBarAlignment.LEFT.name))
                }.getOrDefault(TopBarAlignment.LEFT),
                pullToRefreshEnabled = obj.optBoolean("pullToRefreshEnabled", true),
                showManualRefreshIcon = obj.optBoolean("showManualRefreshIcon", false),
                autoHideBottomPill = obj.optBoolean("autoHideBottomPill", true),
                pillLabelMode = runCatching {
                    PillLabelMode.valueOf(obj.optString("pillLabelMode", PillLabelMode.ACTIVE_ONLY.name))
                }.getOrDefault(PillLabelMode.ACTIVE_ONLY),
                enabledPillFolders = folders,
                reflectLogoColorGlow = obj.optBoolean("reflectLogoColorGlow", true),
                ambientHeaderGlow = obj.optBoolean("ambientHeaderGlow", true),
                pullUpSubcategoriesEnabled = obj.optBoolean("pullUpSubcategoriesEnabled", true),
                searchPlacement = runCatching {
                    SearchPlacement.valueOf(obj.optString("searchPlacement", SearchPlacement.TOP.name))
                }.getOrDefault(SearchPlacement.TOP),
                enabledFilterChips = chips,
                categoryRules = rules,
                notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
                soundEffectsEnabled = obj.optBoolean("soundEffectsEnabled", true),
                vibrationIntensity = obj.optDouble("vibrationIntensity", 0.75).toFloat(),
                glassOpacity = obj.optDouble("glassOpacity", 0.22).toFloat(),
                chromaticDispersion = obj.optDouble("chromaticDispersion", 0.85).toFloat()
            )
        }.getOrDefault(LiquidGlassConfig())
    }

    // --- Offline Email Storage (Messages, HTML Bodies, Extracted Key Info & Inline Images) ---

    private fun folderCacheFile(accountId: String, folder: MailFolder): File {
        val safeAcc = accountId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(cacheDir, "emails_${safeAcc}_${folder.name}.json")
    }

    fun saveCachedMessages(accountId: String, folder: MailFolder, messages: List<EmailMessage>, totalRemoteCount: Int) {
        val arr = JSONArray()
        messages.forEach { msg ->
            arr.put(serializeMessage(msg))
        }
        val root = JSONObject().apply {
            put("totalRemoteCount", totalRemoteCount)
            put("savedAtMillis", System.currentTimeMillis())
            put("messages", arr)
        }
        folderCacheFile(accountId, folder).writeText(root.toString())
    }

    fun loadCachedMessages(accountId: String, folder: MailFolder): Pair<List<EmailMessage>, Int> {
        val file = folderCacheFile(accountId, folder)
        if (!file.exists()) return emptyList<EmailMessage>() to 0
        return runCatching {
            val root = JSONObject(file.readText())
            val total = root.optInt("totalRemoteCount", 0)
            val arr = root.getJSONArray("messages")
            val list = (0 until arr.length()).map { idx ->
                deserializeMessage(arr.getJSONObject(idx))
            }
            list to total
        }.getOrDefault(emptyList<EmailMessage>() to 0)
    }

    private fun serializeMessage(msg: EmailMessage): JSONObject = JSONObject().apply {
        put("uid", msg.uid)
        put("accountId", msg.accountId)
        put("folder", msg.folder.name)
        put("messageId", msg.messageId)
        put("senderName", msg.senderName)
        put("senderEmail", msg.senderEmail)
        put("senderDomain", msg.senderDomain)
        put("subject", msg.subject)
        put("snippet", msg.snippet)
        put("plainBody", msg.plainBody)
        put("htmlBody", msg.htmlBody ?: JSONObject.NULL)
        put("timestampMillis", msg.timestampMillis)
        put("isRead", msg.isRead)
        put("isStarred", msg.isStarred)
        put("isSuspectedSpam", msg.isSuspectedSpam)
        put("spamScore", msg.spamScore)
        put("spamReasons", JSONArray(msg.spamReasons))
        put("unsubscribeUrl", msg.unsubscribeUrl ?: JSONObject.NULL)
        put("unsubscribeMailto", msg.unsubscribeMailto ?: JSONObject.NULL)
        put("brandColorHex", msg.brandColorHex ?: JSONObject.NULL)
        put("logoLocalPath", msg.logoLocalPath ?: JSONObject.NULL)

        val inlineArr = JSONArray()
        msg.inlineImages.forEach { img ->
            inlineArr.put(JSONObject().apply {
                put("contentId", img.contentId)
                put("mimeType", img.mimeType)
                put("base64Data", img.base64Data)
            })
        }
        put("inlineImages", inlineArr)

        val attArr = JSONArray()
        msg.attachments.forEach { att ->
            attArr.put(JSONObject().apply {
                put("fileName", att.fileName)
                put("mimeType", att.mimeType)
                put("sizeBytes", att.sizeBytes)
                put("partIndex", att.partIndex)
            })
        }
        put("attachments", attArr)

        val infoArr = JSONArray()
        msg.keyInfoList.forEach { info ->
            infoArr.put(JSONObject().apply {
                put("type", info.type.name)
                put("label", info.label)
                put("value", info.value)
                put("secondaryValue", info.secondaryValue ?: JSONObject.NULL)
            })
        }
        put("keyInfoList", infoArr)
    }

    private fun deserializeMessage(obj: JSONObject): EmailMessage {
        val inlineArr = obj.optJSONArray("inlineImages") ?: JSONArray()
        val inlineImages = (0 until inlineArr.length()).map { i ->
            val item = inlineArr.getJSONObject(i)
            InlineAttachment(
                contentId = item.getString("contentId"),
                mimeType = item.getString("mimeType"),
                base64Data = item.getString("base64Data")
            )
        }

        val attArr = obj.optJSONArray("attachments") ?: JSONArray()
        val attachments = (0 until attArr.length()).map { i ->
            val item = attArr.getJSONObject(i)
            EmailAttachment(
                fileName = item.getString("fileName"),
                mimeType = item.getString("mimeType"),
                sizeBytes = item.optLong("sizeBytes", 0L),
                partIndex = item.optInt("partIndex", i)
            )
        }

        val infoArr = obj.optJSONArray("keyInfoList") ?: JSONArray()
        val keyInfoList = (0 until infoArr.length()).mapNotNull { i ->
            runCatching {
                val item = infoArr.getJSONObject(i)
                ExtractedKeyInfo(
                    type = KeyInfoType.valueOf(item.getString("type")),
                    label = item.getString("label"),
                    value = item.getString("value"),
                    secondaryValue = item.optString("secondaryValue", "").takeIf { it.isNotBlank() && it != "null" }
                )
            }.getOrNull()
        }

        val reasonsArr = obj.optJSONArray("spamReasons") ?: JSONArray()
        val spamReasons = (0 until reasonsArr.length()).map { reasonsArr.getString(it) }

        return EmailMessage(
            uid = obj.getLong("uid"),
            accountId = obj.getString("accountId"),
            folder = runCatching { MailFolder.valueOf(obj.getString("folder")) }.getOrDefault(MailFolder.INBOX),
            messageId = obj.optString("messageId", ""),
            senderName = obj.optString("senderName", ""),
            senderEmail = obj.optString("senderEmail", ""),
            senderDomain = obj.optString("senderDomain", ""),
            subject = obj.optString("subject", "(No Subject)"),
            snippet = obj.optString("snippet", ""),
            plainBody = obj.optString("plainBody", ""),
            htmlBody = obj.optString("htmlBody", "").takeIf { it.isNotBlank() && it != "null" },
            inlineImages = inlineImages,
            attachments = attachments,
            timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
            isRead = obj.optBoolean("isRead", false),
            isStarred = obj.optBoolean("isStarred", false),
            isSuspectedSpam = obj.optBoolean("isSuspectedSpam", false),
            spamScore = obj.optInt("spamScore", 0),
            spamReasons = spamReasons,
            unsubscribeUrl = obj.optString("unsubscribeUrl", "").takeIf { it.isNotBlank() && it != "null" },
            unsubscribeMailto = obj.optString("unsubscribeMailto", "").takeIf { it.isNotBlank() && it != "null" },
            keyInfoList = keyInfoList,
            brandColorHex = obj.optString("brandColorHex", "").takeIf { it.isNotBlank() && it != "null" },
            logoLocalPath = obj.optString("logoLocalPath", "").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    // --- Brand Logo Transparent PNG & Vibrant Color Cache ---

    @Synchronized
    fun saveProcessedBrandLogo(domain: String, transparentBitmap: Bitmap, vibrantColorHex: String): CachedBrandLogo {
        val cleanDomain = domain.lowercase().trim()
        val safeName = cleanDomain.replace(Regex("[^a-z0-9.-]"), "_") + ".png"
        val pngFile = File(logoDir, safeName)
        FileOutputStream(pngFile).use { out ->
            transparentBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val entry = CachedBrandLogo(
            domain = cleanDomain,
            localPngPath = pngFile.absolutePath,
            vibrantColorHex = vibrantColorHex,
            updatedAtMillis = System.currentTimeMillis()
        )

        val indexObj = loadLogoIndexJson()
        indexObj.put(cleanDomain, JSONObject().apply {
            put("localPngPath", entry.localPngPath)
            put("vibrantColorHex", entry.vibrantColorHex)
            put("updatedAtMillis", entry.updatedAtMillis)
        })
        cachedLogoIndex = indexObj
        logoIndexFile.writeText(indexObj.toString())
        return entry
    }

    @Synchronized
    fun getCachedBrandLogo(domain: String): CachedBrandLogo? {
        val cleanDomain = domain.lowercase().trim()
        val indexObj = loadLogoIndexJson()
        if (!indexObj.has(cleanDomain)) return null
        val item = indexObj.getJSONObject(cleanDomain)
        val path = item.optString("localPngPath", "")
        if (path.isBlank() || !File(path).exists()) return null
        return CachedBrandLogo(
            domain = cleanDomain,
            localPngPath = path,
            vibrantColorHex = item.optString("vibrantColorHex", "#38BDF8"),
            updatedAtMillis = item.optLong("updatedAtMillis", 0L)
        )
    }

    fun loadLogoBitmap(localPngPath: String?): Bitmap? {
        if (localPngPath.isNullOrBlank()) return null
        val f = File(localPngPath)
        if (!f.exists()) return null
        return BitmapFactory.decodeFile(f.absolutePath)
    }

    private fun loadLogoIndexJson(): JSONObject {
        cachedLogoIndex?.let { return it }
        val loaded = if (!logoIndexFile.exists()) {
            JSONObject()
        } else {
            runCatching { JSONObject(logoIndexFile.readText()) }.getOrDefault(JSONObject())
        }
        cachedLogoIndex = loaded
        return loaded
    }

    // --- Not Spam Override Allowlist ---

    fun addNotSpamSender(senderEmail: String) {
        val set = getNotSpamSenders().toMutableSet()
        set.add(senderEmail.lowercase().trim())
        prefs.edit().putStringSet("not_spam_senders", set).commit()
    }

    fun getNotSpamSenders(): Set<String> =
        prefs.getStringSet("not_spam_senders", emptySet())?.toSet() ?: emptySet()
}
