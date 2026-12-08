package com.leumas.glassmail.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leumas.glassmail.data.local.MailCacheManager
import com.leumas.glassmail.data.remote.HistoricImapSyncEngine
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.GlassCustomization
import com.leumas.glassmail.model.GlassStyleMode
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.SyncStorageConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ConnectedAccount(
    val id: String,
    val displayName: String,
    val email: String,
    val passwordOrToken: String,
    val imapHost: String,
    val imapPort: Int = 993,
    val smtpHost: String = "",
    val smtpPort: Int = 587,
    val useOAuth2: Boolean = false
)

class MailViewModel(application: Application) : AndroidViewModel(application) {

    val cacheManager = MailCacheManager(application.applicationContext)
    private val syncEngine = HistoricImapSyncEngine(cacheManager)

    val emails = mutableStateListOf<EmailMessage>()
    val accounts = mutableStateListOf<ConnectedAccount>()

    var activeAccountId by mutableStateOf("demo_local")
    var currentDestination by mutableStateOf(MailDestination.INBOX)
    var selectedCategory by mutableStateOf(MailCategory.ALL)
    var searchQuery by mutableStateOf("")

    var themeConfig by mutableStateOf(GlassThemeConfig())
    var syncConfig by mutableStateOf(SyncStorageConfig())

    val customization: GlassCustomization
        get() = GlassCustomization(
            accentColorHex = themeConfig.accentColorHex,
            glassOpacity = themeConfig.glassOpacity,
            refractionEnabled = themeConfig.refractionEnabled,
            glowIntensity = if (themeConfig.softGlowEnabled) themeConfig.cardGlowIntensity else 0f,
            cornerRadiusDp = themeConfig.cardCornerRadiusDp
        )

    var isSyncing by mutableStateOf(false)
    var syncStatusText by mutableStateOf("")
    var usedStorageMb by mutableStateOf(0f)

    var selectedFullEmail by mutableStateOf<EmailMessage?>(null)
    var selectedSummaryEmail by mutableStateOf<EmailMessage?>(null)
    var showSettingsSheet by mutableStateOf(false)
    var showSyncStorageSheet by mutableStateOf(false)
    var showComposeSheet by mutableStateOf(false)
    var replyTargetEmail by mutableStateOf<EmailMessage?>(null)
    var showAccountSheet by mutableStateOf(false)

    var binCenterInRoot by mutableStateOf(Offset.Zero)
    var binLidBounceTrigger by mutableIntStateOf(0)

    init {
        viewModelScope.launch {
            val cached = cacheManager.loadCachedEmails(activeAccountId)
            if (cached.isNotEmpty()) {
                emails.clear()
                emails.addAll(cached)
            }
            usedStorageMb = cacheManager.currentCacheSizeMb()
        }

        // Periodic background incremental fetch loop based on user's chosen interval
        viewModelScope.launch {
            while (isActive) {
                val mins = syncConfig.fetchFrequency.intervalMinutes
                if (mins > 0) {
                    delay(mins * 60_000L)
                    if (accounts.isNotEmpty() && !isSyncing) {
                        refreshActiveAccount()
                    }
                } else {
                    delay(30_000L)
                }
            }
        }
    }

    fun updateThemeConfig(updated: GlassThemeConfig) {
        themeConfig = updated
    }

    fun updateSyncConfig(updated: SyncStorageConfig) {
        syncConfig = updated
        viewModelScope.launch {
            val trimmed = cacheManager.saveEmailsWithLimit(
                accountId = activeAccountId,
                emails = emails.toList(),
                storageLimitMb = updated.storageLimitMb
            )
            emails.clear()
            emails.addAll(trimmed)
            usedStorageMb = cacheManager.currentCacheSizeMb()
        }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            cacheManager.clearAllCache()
            emails.clear()
            usedStorageMb = 0f
            syncStatusText = "Local cache cleared"
        }
    }

    fun connectAccount(account: ConnectedAccount) {
        val existingIdx = accounts.indexOfFirst { it.id == account.id }
        if (existingIdx >= 0) {
            accounts[existingIdx] = account
        } else {
            accounts.add(account)
        }
        activeAccountId = account.id
        showAccountSheet = false

        viewModelScope.launch {
            val cached = cacheManager.loadCachedEmails(account.id)
            emails.clear()
            emails.addAll(cached)
            refreshActiveAccount()
        }
    }

    fun switchAccount(accountId: String) {
        activeAccountId = accountId
        viewModelScope.launch {
            val cached = cacheManager.loadCachedEmails(accountId)
            emails.clear()
            emails.addAll(cached)
            usedStorageMb = cacheManager.currentCacheSizeMb()
        }
    }

    fun refreshActiveAccount() {
        val account = accounts.firstOrNull { it.id == activeAccountId } ?: return
        if (isSyncing) return

        viewModelScope.launch {
            isSyncing = true
            syncStatusText = "Syncing ${account.email}…"
            val result = syncEngine.syncAccount(
                accountId = account.id,
                email = account.email,
                passwordOrToken = account.passwordOrToken,
                imapHost = account.imapHost,
                imapPort = account.imapPort,
                useOAuth2 = account.useOAuth2,
                config = syncConfig
            ) { updatedList, progress ->
                emails.clear()
                emails.addAll(updatedList)
                usedStorageMb = cacheManager.currentCacheSizeMb()
                syncStatusText = if (progress.isHistoricBackfillComplete) {
                    "${progress.totalCachedCount} emails cached"
                } else {
                    "Caching history… (${progress.totalCachedCount})"
                }
            }
            isSyncing = false
            result.onFailure { err ->
                syncStatusText = "Sync error: ${err.message ?: "Check connection"}"
            }
        }
    }

    fun visibleMessages(): List<EmailMessage> {
        val q = searchQuery.trim().lowercase()
        return emails.filter { msg ->
            val destMatches = msg.destination == currentDestination
            val catMatches = currentDestination != MailDestination.INBOX ||
                selectedCategory == MailCategory.ALL ||
                msg.category == selectedCategory
            val queryMatches = q.isEmpty() ||
                msg.senderName.lowercase().contains(q) ||
                msg.senderEmail.lowercase().contains(q) ||
                msg.subject.lowercase().contains(q) ||
                msg.preview.lowercase().contains(q)
            destMatches && catMatches && queryMatches
        }.sortedByDescending { it.timestamp }
    }

    fun openFullEmail(email: EmailMessage) {
        markRead(email.id, read = true)
        selectedFullEmail = email.copy(isUnread = false)
    }

    fun openQuickSummary(email: EmailMessage) {
        selectedSummaryEmail = email
    }

    fun markRead(emailId: String, read: Boolean = true) {
        mutateEmail(emailId) { it.copy(isUnread = !read) }
    }

    fun toggleRead(email: EmailMessage) {
        mutateEmail(email.id) { it.copy(isUnread = !it.isUnread) }
    }

    fun toggleStar(email: EmailMessage) {
        mutateEmail(email.id) { it.copy(isStarred = !it.isStarred) }
    }

    fun archiveEmail(email: EmailMessage) {
        mutateEmail(email.id) { it.copy(destination = MailDestination.DRAFTS_SENT, isUnread = false) }
    }

    fun moveToBin(email: EmailMessage) {
        mutateEmail(email.id) { it.copy(destination = MailDestination.BIN, isUnread = false) }
        binLidBounceTrigger += 1
    }

    fun sendDraftOrReply(to: String, subject: String, body: String) {
        val sent = EmailMessage(
            id = "sent_${System.currentTimeMillis()}",
            senderName = "Me",
            senderEmail = to,
            subject = subject.ifBlank { "(No Subject)" },
            preview = body.take(120),
            body = body,
            timestamp = java.time.LocalDateTime.now(),
            isUnread = false,
            destination = MailDestination.DRAFTS_SENT
        )
        emails.add(0, sent)
        persistCurrentEmails()
    }

    private fun mutateEmail(id: String, transform: (EmailMessage) -> EmailMessage) {
        val idx = emails.indexOfFirst { it.id == id }
        if (idx >= 0) {
            emails[idx] = transform(emails[idx])
            persistCurrentEmails()
        }
    }

    private fun persistCurrentEmails() {
        viewModelScope.launch {
            cacheManager.saveEmailsWithLimit(
                accountId = activeAccountId,
                emails = emails.toList(),
                storageLimitMb = syncConfig.storageLimitMb
            )
            usedStorageMb = cacheManager.currentCacheSizeMb()
        }
    }
}
