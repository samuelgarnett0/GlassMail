package com.leumas.glassmail.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.leumas.glassmail.model.BottomBarLabelMode
import com.leumas.glassmail.model.BottomBarStyle
import com.leumas.glassmail.model.ConnectedAccount
import com.leumas.glassmail.model.FetchFrequencyOption
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.model.ImageAutoDownloadThreshold
import com.leumas.glassmail.model.SyncStorageConfig
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.accountDataStore by preferencesDataStore(name = "glassmail_accounts")

/** Everything the app needs to come back exactly as the user left it. */
data class SavedAppState(
    val accounts: List<ConnectedAccount>,
    val activeAccountId: String?,
    val theme: GlassThemeConfig,
    val sync: SyncStorageConfig
)

/**
 * Persists signed-in accounts (passwords encrypted via [SecretCipher]), the active account and all settings.
 * Previously accounts only lived in memory, so Android killing the app in the background "logged you out".
 */
object AccountPrefsStore {
    private val KEY_ACCOUNTS_JSON = stringPreferencesKey("accounts_json_v2")
    private val KEY_ACTIVE_ID = stringPreferencesKey("active_account_id")
    private val KEY_THEME_JSON = stringPreferencesKey("theme_json")
    private val KEY_SYNC_JSON = stringPreferencesKey("sync_json")

    suspend fun load(context: Context): SavedAppState {
        val prefs = context.accountDataStore.data.first()
        val accounts = runCatching { parseAccounts(prefs[KEY_ACCOUNTS_JSON]) }.getOrDefault(emptyList())
        return SavedAppState(
            accounts = accounts,
            activeAccountId = prefs[KEY_ACTIVE_ID]?.takeIf { id -> accounts.any { it.id == id } }
                ?: accounts.firstOrNull()?.id,
            theme = runCatching { parseTheme(prefs[KEY_THEME_JSON]) }.getOrDefault(GlassThemeConfig()),
            sync = runCatching { parseSync(prefs[KEY_SYNC_JSON]) }.getOrDefault(SyncStorageConfig())
        )
    }

    suspend fun saveAccounts(context: Context, accounts: List<ConnectedAccount>, activeId: String?) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("id", acc.id)
                    put("displayName", acc.displayName)
                    put("email", acc.email)
                    put("secret", SecretCipher.encrypt(acc.passwordOrToken))
                    put("imapHost", acc.imapHost)
                    put("imapPort", acc.imapPort)
                    put("smtpHost", acc.smtpHost)
                    put("smtpPort", acc.smtpPort)
                    put("useOAuth2", acc.useOAuth2)
                    acc.avatarPath?.let { put("avatarPath", it) }
                    acc.nickname?.let { put("nickname", it) }
                }
            )
        }
        context.accountDataStore.edit { prefs ->
            prefs[KEY_ACCOUNTS_JSON] = arr.toString()
            if (activeId != null) prefs[KEY_ACTIVE_ID] = activeId else prefs.remove(KEY_ACTIVE_ID)
        }
    }

    suspend fun saveTheme(context: Context, theme: GlassThemeConfig) {
        val o = JSONObject().apply {
            put("styleMode", theme.styleMode.name)
            put("backgroundPreset", theme.backgroundPreset.name)
            put("cardCornerRadiusDp", theme.cardCornerRadiusDp)
            put("pillCornerRadiusDp", theme.pillCornerRadiusDp)
            put("glassOpacity", theme.glassOpacity.toDouble())
            put("refractionEnabled", theme.refractionEnabled)
            put("softGlowEnabled", theme.softGlowEnabled)
            put("cardGlowIntensity", theme.cardGlowIntensity.toDouble())
            put("ambientBackdropGlow", theme.ambientBackdropGlow.toDouble())
            put("slightSwipe", theme.slightSwipeThresholdFraction.toDouble())
            put("fullSwipe", theme.fullSwipeThresholdFraction.toDouble())
            put("haptics", theme.hapticsEnabled)
            put("sounds", theme.soundsEnabled)
            put("notifications", theme.notificationsEnabled)
            put("priorityOnly", theme.priorityOnlyNotifications)
            put("accent", theme.accentColorHex)
            put("bottomBarLabelMode", theme.bottomBarLabelMode.name)
            put("bottomBarStyle", theme.bottomBarStyle.name)
            put("appearanceMode", theme.appearanceMode.name)
            put("navIconSet", theme.navIconSet.name)
            put("searchPlacement", theme.searchPlacement.name)
            put("headerAvatarPosition", theme.headerAvatarPosition.name)
            put("swipeLayout", theme.swipeLayout.name)
            put("verticalStackFlick", theme.verticalStackFlick)
            put("flickSensitivity", theme.flickSensitivity.toDouble())
            put("quickGlanceEnabled", theme.quickGlanceEnabled)
            put("quickGlanceCount", theme.quickGlanceCount)
            put("dateGroupingEnabled", theme.dateGroupingEnabled)
            put("dailySectionDays", theme.dailySectionDays)
            put("weeklySectionWeeks", theme.weeklySectionWeeks)
            put("monthlySectionMonths", theme.monthlySectionMonths)
            put("collapseOlderSections", theme.collapseOlderSections)
            put("gridColumns", theme.gridColumns.name)
            put("cardDensity", theme.cardDensity.name)
            put("showSenderLogo", theme.showSenderLogo)
            put("showLogoWatermark", theme.showLogoWatermark)
            put("watermarkStyle", theme.watermarkStyle.name)
            put("autoCheckUpdates", theme.autoCheckUpdates)
            put("showKeyInfo", theme.showKeyInfo)
            put("binOnRight", theme.binOnRight)
            put("lastSeenChangelog", theme.lastSeenChangelog)
        }
        context.accountDataStore.edit { it[KEY_THEME_JSON] = o.toString() }
    }

    suspend fun saveSync(context: Context, sync: SyncStorageConfig) {
        val o = JSONObject().apply {
            put("fetchFrequency", sync.fetchFrequency.name)
            put("storageLimitMb", sync.storageLimitMb)
            put("imageAgeThreshold", sync.imageAgeThreshold.name)
            put("downloadOlderImagesOnTap", sync.downloadOlderImagesOnTap)
            put("initialHistoricSyncComplete", sync.initialHistoricSyncComplete)
        }
        context.accountDataStore.edit { it[KEY_SYNC_JSON] = o.toString() }
    }

    private fun parseAccounts(raw: String?): List<ConnectedAccount> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val password = SecretCipher.decrypt(o.optString("secret", ""))
            if (password.isEmpty()) return@mapNotNull null // key lost (e.g. restored on a new phone): sign in again
            ConnectedAccount(
                id = o.getString("id"),
                displayName = o.optString("displayName", "Mail"),
                email = o.getString("email"),
                passwordOrToken = password,
                imapHost = o.optString("imapHost", "imap.gmail.com"),
                imapPort = o.optInt("imapPort", 993),
                smtpHost = o.optString("smtpHost", ""),
                smtpPort = o.optInt("smtpPort", 587),
                useOAuth2 = o.optBoolean("useOAuth2", false),
                avatarPath = o.optString("avatarPath", "").ifBlank { null },
                nickname = o.optString("nickname", "").ifBlank { null }
            )
        }
    }

    private inline fun <reified E : Enum<E>> JSONObject.enumOr(key: String, fallback: E): E =
        runCatching { enumValueOf<E>(getString(key)) }.getOrDefault(fallback)

    private fun parseTheme(raw: String?): GlassThemeConfig {
        val d = GlassThemeConfig()
        if (raw.isNullOrBlank()) return d
        val o = JSONObject(raw)
        return GlassThemeConfig(
            styleMode = o.enumOr("styleMode", d.styleMode),
            backgroundPreset = o.enumOr("backgroundPreset", d.backgroundPreset),
            cardCornerRadiusDp = o.optInt("cardCornerRadiusDp", d.cardCornerRadiusDp),
            pillCornerRadiusDp = o.optInt("pillCornerRadiusDp", d.pillCornerRadiusDp),
            glassOpacity = o.optDouble("glassOpacity", d.glassOpacity.toDouble()).toFloat(),
            refractionEnabled = o.optBoolean("refractionEnabled", d.refractionEnabled),
            softGlowEnabled = o.optBoolean("softGlowEnabled", d.softGlowEnabled),
            cardGlowIntensity = o.optDouble("cardGlowIntensity", d.cardGlowIntensity.toDouble()).toFloat(),
            ambientBackdropGlow = o.optDouble("ambientBackdropGlow", d.ambientBackdropGlow.toDouble()).toFloat(),
            slightSwipeThresholdFraction = o.optDouble("slightSwipe", d.slightSwipeThresholdFraction.toDouble()).toFloat(),
            fullSwipeThresholdFraction = o.optDouble("fullSwipe", d.fullSwipeThresholdFraction.toDouble()).toFloat(),
            hapticsEnabled = o.optBoolean("haptics", d.hapticsEnabled),
            soundsEnabled = o.optBoolean("sounds", d.soundsEnabled),
            notificationsEnabled = o.optBoolean("notifications", d.notificationsEnabled),
            priorityOnlyNotifications = o.optBoolean("priorityOnly", d.priorityOnlyNotifications),
            accentColorHex = o.optLong("accent", d.accentColorHex),
            bottomBarLabelMode = o.enumOr<BottomBarLabelMode>("bottomBarLabelMode", d.bottomBarLabelMode),
            bottomBarStyle = o.enumOr<BottomBarStyle>("bottomBarStyle", d.bottomBarStyle),
            appearanceMode = o.enumOr("appearanceMode", d.appearanceMode),
            navIconSet = o.enumOr("navIconSet", d.navIconSet),
            searchPlacement = o.enumOr("searchPlacement", d.searchPlacement),
            headerAvatarPosition = o.enumOr("headerAvatarPosition", d.headerAvatarPosition),
            swipeLayout = o.enumOr("swipeLayout", d.swipeLayout),
            verticalStackFlick = o.optBoolean("verticalStackFlick", d.verticalStackFlick),
            flickSensitivity = o.optDouble("flickSensitivity", d.flickSensitivity.toDouble()).toFloat(),
            quickGlanceEnabled = o.optBoolean("quickGlanceEnabled", d.quickGlanceEnabled),
            quickGlanceCount = o.optInt("quickGlanceCount", d.quickGlanceCount),
            dateGroupingEnabled = o.optBoolean("dateGroupingEnabled", d.dateGroupingEnabled),
            dailySectionDays = o.optInt("dailySectionDays", d.dailySectionDays),
            weeklySectionWeeks = o.optInt("weeklySectionWeeks", d.weeklySectionWeeks),
            monthlySectionMonths = o.optInt("monthlySectionMonths", d.monthlySectionMonths),
            collapseOlderSections = o.optBoolean("collapseOlderSections", d.collapseOlderSections),
            gridColumns = o.enumOr("gridColumns", d.gridColumns),
            cardDensity = o.enumOr("cardDensity", d.cardDensity),
            showSenderLogo = o.optBoolean("showSenderLogo", d.showSenderLogo),
            showLogoWatermark = o.optBoolean("showLogoWatermark", d.showLogoWatermark),
            watermarkStyle = o.enumOr("watermarkStyle", d.watermarkStyle),
            autoCheckUpdates = o.optBoolean("autoCheckUpdates", d.autoCheckUpdates),
            showKeyInfo = o.optBoolean("showKeyInfo", d.showKeyInfo),
            binOnRight = o.optBoolean("binOnRight", d.binOnRight),
            lastSeenChangelog = o.optString("lastSeenChangelog", d.lastSeenChangelog)
        )
    }

    private fun parseSync(raw: String?): SyncStorageConfig {
        val d = SyncStorageConfig()
        if (raw.isNullOrBlank()) return d
        val o = JSONObject(raw)
        return SyncStorageConfig(
            fetchFrequency = o.enumOr<FetchFrequencyOption>("fetchFrequency", d.fetchFrequency),
            storageLimitMb = o.optInt("storageLimitMb", d.storageLimitMb),
            imageAgeThreshold = o.enumOr<ImageAutoDownloadThreshold>("imageAgeThreshold", d.imageAgeThreshold),
            downloadOlderImagesOnTap = o.optBoolean("downloadOlderImagesOnTap", d.downloadOlderImagesOnTap),
            initialHistoricSyncComplete = o.optBoolean("initialHistoricSyncComplete", d.initialHistoricSyncComplete)
        )
    }
}
