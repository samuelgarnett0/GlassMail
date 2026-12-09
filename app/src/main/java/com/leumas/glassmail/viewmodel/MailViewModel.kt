package com.leumas.glassmail.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leumas.glassmail.domain.DateSection
import com.leumas.glassmail.domain.QuickCatchUpEngine
import com.leumas.glassmail.domain.SectionKind
import com.leumas.glassmail.data.local.AccountPrefsStore
import com.leumas.glassmail.data.local.MailCacheManager
import com.leumas.glassmail.data.remote.HistoricImapSyncEngine
import com.leumas.glassmail.data.remote.SenderLogoLookup
import com.leumas.glassmail.model.ConnectedAccount
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.GlassCustomization
import com.leumas.glassmail.model.GlassThemeConfig
import com.leumas.glassmail.model.ImageAutoDownloadThreshold
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.SyncStorageConfig
import com.leumas.glassmail.ui.components.CrumpleBinAnimationState
import com.leumas.glassmail.ui.screens.SettingsSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Which full-screen page (if any) sits on top of the inbox. */
enum class AppScreen { WELCOME, LOGIN, INBOX }

class MailViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val cacheManager = MailCacheManager(appContext)
    private val syncEngine = HistoricImapSyncEngine(cacheManager)

    val emails = mutableStateListOf<EmailMessage>()
    val accounts = mutableStateListOf<ConnectedAccount>()

    /** False until saved accounts/settings have been read, so we never flash the login page by mistake. */
    var isReady by mutableStateOf(false)
        private set

    // In-app updates (GitHub releases)
    var availableUpdate by mutableStateOf<com.leumas.glassmail.data.remote.AppUpdate?>(null)
        private set
    var updateStatus by mutableStateOf<com.leumas.glassmail.data.remote.UpdateStatus>(com.leumas.glassmail.data.remote.UpdateStatus.Idle)
        private set
    var updatePillDismissed by mutableStateOf(false)
    var showUpdateSheet by mutableStateOf(false)
    private var updateJob: kotlinx.coroutines.Job? = null
    val installedVersionName: String by lazy {
        runCatching { com.leumas.glassmail.data.remote.AppUpdater.currentVersionName(appContext) }.getOrDefault("?")
    }
    var screen by mutableStateOf(AppScreen.WELCOME)

    var activeAccountId by mutableStateOf("")
    var currentDestination by mutableStateOf(MailDestination.INBOX)
    var selectedCategory by mutableStateOf(MailCategory.ALL)
    var searchQuery by mutableStateOf("")

    var themeConfig by mutableStateOf(GlassThemeConfig())
        private set
    var syncConfig by mutableStateOf(SyncStorageConfig())
        private set

    val customization: GlassCustomization
        get() = GlassCustomization(
            accentColorHex = themeConfig.accentColorHex,
            glassOpacity = themeConfig.glassOpacity,
            refractionEnabled = themeConfig.refractionEnabled,
            glowIntensity = if (themeConfig.softGlowEnabled) themeConfig.cardGlowIntensity else 0f,
            cornerRadiusDp = themeConfig.cardCornerRadiusDp
        )

    val activeAccount: ConnectedAccount?
        get() = accounts.firstOrNull { it.id == activeAccountId }

    var isSyncing by mutableStateOf(false)
    var syncStatusText by mutableStateOf("")
    var usedStorageMb by mutableStateOf(0f)

    var selectedFullEmail by mutableStateOf<EmailMessage?>(null)
    var selectedSummaryEmail by mutableStateOf<EmailMessage?>(null)
    /** Non-null while the full-screen settings page is open, holding the section it opened on. */
    var settingsSection by mutableStateOf<SettingsSection?>(null)
    var showComposeSheet by mutableStateOf(false)
    var replyTargetEmail by mutableStateOf<EmailMessage?>(null)

    var binCenterInRoot by mutableStateOf(Offset.Zero)
    var binLidBounceTrigger by mutableIntStateOf(0)

    /** A card currently crumpling its way into the Bin; its email is hidden from the list meanwhile. */
    var activeCrumple by mutableStateOf<CrumpleBinAnimationState?>(null)
        private set
    private val pendingBinIds = mutableStateListOf<String>()

    private var syncJob: Job? = null

    init {
        SenderLogoLookup.init(appContext)
        viewModelScope.launch {
            cacheManager.migrateIfNeeded()
            val saved = AccountPrefsStore.load(appContext)
            themeConfig = saved.theme
            if (themeConfig.lastSeenChangelog.isBlank()) {
                // Fresh installs skip the "What's new" popup; existing users see what changed in this update.
                val seen = if (saved.accounts.isEmpty()) com.leumas.glassmail.domain.Changelog.latest.version else "0.5.1"
                themeConfig = themeConfig.copy(lastSeenChangelog = seen)
                AccountPrefsStore.saveTheme(appContext, themeConfig)
            }
            syncConfig = saved.sync
            accounts.clear()
            accounts.addAll(saved.accounts)
            activeAccountId = saved.activeAccountId.orEmpty()
            screen = if (accounts.isEmpty()) AppScreen.WELCOME else AppScreen.INBOX
            if (activeAccountId.isNotEmpty()) {
                emails.clear()
                emails.addAll(cacheManager.loadCachedEmails(activeAccountId))
            }
            usedStorageMb = cacheManager.currentCacheSizeMb()
            isReady = true
            if (themeConfig.autoCheckUpdates) checkForUpdates()
            if (accounts.isNotEmpty()) refreshActiveAccount()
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

    // ---- Settings ---------------------------------------------------------------------------

    /** Looks for a newer GlassMail on GitHub. [manual] checks report "up to date" / errors in Settings. */
    fun checkForUpdates(manual: Boolean = false) {
        val busy = updateStatus is com.leumas.glassmail.data.remote.UpdateStatus.Downloading ||
            updateStatus == com.leumas.glassmail.data.remote.UpdateStatus.Checking
        if (busy) return
        viewModelScope.launch {
            if (manual) updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Checking
            val result = runCatching {
                com.leumas.glassmail.data.remote.AppUpdater.check(
                    com.leumas.glassmail.data.remote.AppUpdater.currentVersionCode(appContext)
                )
            }
            result.onSuccess { update ->
                if (update != null && update.versionCode != availableUpdate?.versionCode) {
                    availableUpdate = update
                    updatePillDismissed = false
                    updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Idle
                } else if (update == null && manual) {
                    updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.UpToDate
                } else if (manual) {
                    updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Idle
                }
            }.onFailure {
                if (manual) updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Failed("Couldn't reach GitHub. Check your connection.")
            }
        }
    }

    /** Downloads the update (if needed) and opens Android's installer. */
    fun startUpdate() {
        val update = availableUpdate ?: return
        when (val status = updateStatus) {
            is com.leumas.glassmail.data.remote.UpdateStatus.Downloading -> return
            is com.leumas.glassmail.data.remote.UpdateStatus.Ready -> { installDownloaded(status.apk); return }
            is com.leumas.glassmail.data.remote.UpdateStatus.NeedsPermission -> { installDownloaded(status.apk); return }
            else -> Unit
        }
        updateJob = viewModelScope.launch {
            updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Downloading(0f)
            runCatching {
                com.leumas.glassmail.data.remote.AppUpdater.download(appContext, update) { p ->
                    updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Downloading(p)
                }
            }.onSuccess { apk ->
                if (com.leumas.glassmail.data.remote.AppUpdater.signatureMatches(appContext, apk) == false) {
                    updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.SignatureMismatch
                } else {
                    installDownloaded(apk)
                }
            }.onFailure { e ->
                if (e is kotlinx.coroutines.CancellationException) throw e
                updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Failed(e.message ?: "Download failed")
            }
        }
    }

    private fun installDownloaded(apk: java.io.File) {
        if (!com.leumas.glassmail.data.remote.AppUpdater.canInstall(appContext)) {
            updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.NeedsPermission(apk)
            com.leumas.glassmail.data.remote.AppUpdater.openInstallPermissionSettings(appContext)
            return
        }
        updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Ready(apk)
        runCatching { com.leumas.glassmail.data.remote.AppUpdater.install(appContext, apk) }
            .onFailure { updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Failed("Couldn't open the installer") }
    }

    fun cancelUpdateDownload() {
        updateJob?.cancel()
        updateStatus = com.leumas.glassmail.data.remote.UpdateStatus.Idle
    }

    fun updateThemeConfig(updated: GlassThemeConfig) {
        themeConfig = updated
        viewModelScope.launch { AccountPrefsStore.saveTheme(appContext, updated) }
    }

    fun updateSyncConfig(updated: SyncStorageConfig) {
        val limitChanged = updated.storageLimitMb != syncConfig.storageLimitMb
        syncConfig = updated
        viewModelScope.launch {
            AccountPrefsStore.saveSync(appContext, updated)
            if (limitChanged && activeAccountId.isNotEmpty()) {
                val trimmed = cacheManager.saveEmailsWithLimit(
                    accountId = activeAccountId,
                    emails = emails.toList(),
                    storageLimitMb = updated.storageLimitMb
                )
                emails.clear()
                emails.addAll(trimmed)
            }
            usedStorageMb = cacheManager.currentCacheSizeMb()
        }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            cacheManager.clearAllCache()
            emails.clear()
            usedStorageMb = 0f
            syncStatusText = "Local cache cleared"
            refreshActiveAccount()
        }
    }

    fun openSettings(section: SettingsSection = SettingsSection.HOME) {
        settingsSection = section
    }

    // ---- Accounts ---------------------------------------------------------------------------

    /**
     * Tests the IMAP login, then saves the account and starts syncing.
     * Returns a human-readable error, or null when signed in.
     */
    suspend fun signIn(account: ConnectedAccount): String? {
        val result = syncEngine.testLogin(account.email, account.passwordOrToken, account.imapHost, account.imapPort)
        result.exceptionOrNull()?.let { return friendlyLoginError(it, account) }

        val existingIdx = accounts.indexOfFirst { it.id == account.id }
        val merged = if (existingIdx >= 0) account.copy(avatarPath = accounts[existingIdx].avatarPath) else account
        if (existingIdx >= 0) accounts[existingIdx] = merged else accounts.add(merged)
        activeAccountId = merged.id
        AccountPrefsStore.saveAccounts(appContext, accounts.toList(), activeAccountId)

        emails.clear()
        emails.addAll(cacheManager.loadCachedEmails(merged.id))
        screen = AppScreen.INBOX
        settingsSection = null
        refreshActiveAccount()
        return null
    }

    private fun friendlyLoginError(error: Throwable, account: ConnectedAccount): String {
        val msg = (error.message ?: "").lowercase()
        return when {
            "authenticat" in msg || "invalid credentials" in msg || "login failed" in msg ||
                error is jakarta.mail.AuthenticationFailedException -> when {
                account.imapHost.contains("gmail") ->
                    "Google rejected that login. Gmail needs a 16-letter App Password (not your normal password), " +
                        "and IMAP must be allowed for your account."
                else -> "That email or password wasn't accepted by ${account.imapHost}."
            }
            "unknownhost" in msg || "unable to resolve" in msg || error is java.net.UnknownHostException ->
                "Couldn't reach ${account.imapHost}. Check the server name and your internet connection."
            "timed out" in msg || "timeout" in msg -> "The mail server took too long to answer. Try again."
            else -> "Couldn't sign in: ${error.message ?: error.javaClass.simpleName}"
        }
    }

    fun switchAccount(accountId: String) {
        if (accountId == activeAccountId) return
        activeAccountId = accountId
        syncStatusText = ""
        viewModelScope.launch {
            AccountPrefsStore.saveAccounts(appContext, accounts.toList(), activeAccountId)
            emails.clear()
            emails.addAll(cacheManager.loadCachedEmails(accountId))
            usedStorageMb = cacheManager.currentCacheSizeMb()
            refreshActiveAccount()
        }
    }

    /** Switches to the next (+1) or previous (-1) account, wrapping round. Used by swiping the avatar. */
    fun cycleAccount(direction: Int) {
        if (accounts.size < 2) return
        val i = accounts.indexOfFirst { it.id == activeAccountId }.coerceAtLeast(0)
        val next = ((i + direction) % accounts.size + accounts.size) % accounts.size
        switchAccount(accounts[next].id)
    }

    fun setAccountNickname(accountId: String, nickname: String) {
        val i = accounts.indexOfFirst { it.id == accountId }
        if (i < 0) return
        accounts[i] = accounts[i].copy(nickname = nickname.trim().take(24).ifBlank { null })
        viewModelScope.launch {
            AccountPrefsStore.saveAccounts(appContext, accounts.toList(), activeAccountId.ifEmpty { null })
        }
    }

    fun signOut(accountId: String) {
        val acc = accounts.firstOrNull { it.id == accountId } ?: return
        accounts.remove(acc)
        if (activeAccountId == accountId) {
            syncJob?.cancel()
            isSyncing = false
            activeAccountId = accounts.firstOrNull()?.id.orEmpty()
            emails.clear()
            syncStatusText = ""
        }
        viewModelScope.launch {
            acc.avatarPath?.let { File(it).delete() }
            cacheManager.deleteAccountCache(accountId)
            AccountPrefsStore.saveAccounts(appContext, accounts.toList(), activeAccountId.ifEmpty { null })
            if (activeAccountId.isNotEmpty()) {
                emails.clear()
                emails.addAll(cacheManager.loadCachedEmails(activeAccountId))
            }
            usedStorageMb = cacheManager.currentCacheSizeMb()
            if (accounts.isEmpty()) {
                settingsSection = null
                screen = AppScreen.WELCOME
            }
        }
    }

    /** Copies the picked photo into app storage (or clears it when [uri] is null). */
    fun setAccountPhoto(accountId: String, uri: Uri?) {
        val idx = accounts.indexOfFirst { it.id == accountId }
        if (idx < 0) return
        viewModelScope.launch {
            val current = accounts[idx]
            val newPath = withContext(Dispatchers.IO) {
                current.avatarPath?.let { File(it).delete() }
                if (uri == null) return@withContext null
                runCatching {
                    val dir = File(appContext.filesDir, "avatars").apply { mkdirs() }
                    val safe = accountId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    val out = File(dir, "${safe}_${System.currentTimeMillis()}.img")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { input.copyTo(it) }
                    }
                    out.absolutePath
                }.getOrNull()
            }
            val i = accounts.indexOfFirst { it.id == accountId }
            if (i >= 0) {
                accounts[i] = accounts[i].copy(avatarPath = newPath)
                AccountPrefsStore.saveAccounts(appContext, accounts.toList(), activeAccountId.ifEmpty { null })
            }
        }
    }

    // ---- Sync -------------------------------------------------------------------------------

    fun refreshActiveAccount() {
        val account = activeAccount ?: return
        if (isSyncing) return

        syncJob = viewModelScope.launch {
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
                if (account.id != activeAccountId) return@syncAccount
                emails.clear()
                emails.addAll(updatedList)
                usedStorageMb = cacheManager.currentCacheSizeMb()
                syncStatusText = if (progress.isHistoricBackfillComplete) {
                    ""
                } else {
                    "Caching history… (${progress.totalCachedCount})"
                }
            }
            isSyncing = false
            result.onSuccess { if (syncStatusText.startsWith("Syncing")) syncStatusText = "" }
            result.onFailure { err ->
                syncStatusText = "Sync error: ${err.message ?: "Check connection"}"
            }
        }
    }

    // ---- Inbox ------------------------------------------------------------------------------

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
            destMatches && catMatches && queryMatches && msg.id !in pendingBinIds
        }.sortedByDescending { it.timestamp }
    }

    /** Whether the reader should show remote images straight away, per the user's age threshold. */
    fun shouldAutoLoadImages(email: EmailMessage): Boolean {
        val threshold = syncConfig.imageAgeThreshold
        return when (threshold) {
            ImageAutoDownloadThreshold.ALWAYS -> true
            ImageAutoDownloadThreshold.NEVER -> false
            else -> ChronoUnit.DAYS.between(email.timestamp, LocalDateTime.now()) <= threshold.maxAgeDays
        }
    }

    fun openFullEmail(email: EmailMessage) {
        markRead(email.id, read = true)
        selectedSummaryEmail = null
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

    // ---- Quick glance & date sections ------------------------------------------------------

    /** Important inbox mail for the carousel at the top. */
    fun quickGlanceEmails(): List<EmailMessage> =
        QuickCatchUpEngine.pickImportantEmails(
            emails.filter { it.id !in pendingBinIds },
            maxItems = themeConfig.quickGlanceCount.coerceIn(3, 12)
        )

    /** Sections the user opened or closed by hand; everything else follows the default. */
    private val sectionOverrides = mutableStateMapOf<String, Boolean>()

    fun isSectionExpanded(section: DateSection): Boolean =
        sectionOverrides[section.key]
            ?: !(themeConfig.collapseOlderSections && section.kind != SectionKind.DAY)

    fun toggleSection(section: DateSection) {
        sectionOverrides[section.key] = !isSectionExpanded(section)
    }

    fun toggleStar(email: EmailMessage) {
        mutateEmail(email.id) { it.copy(isStarred = !it.isStarred) }
        selectedFullEmail?.let { open ->
            if (open.id == email.id) selectedFullEmail = open.copy(isStarred = !open.isStarred)
        }
    }

    fun archiveEmail(email: EmailMessage) {
        mutateEmail(email.id) { it.copy(destination = MailDestination.DRAFTS_SENT, isUnread = false) }
    }

    /** Mark as spam (or, if it's already in Spam, "Not spam" back to the Inbox). */
    fun toggleSpam(email: EmailMessage) {
        val toSpam = email.destination != MailDestination.SPAM
        mutateEmail(email.id) {
            it.copy(destination = if (toSpam) MailDestination.SPAM else MailDestination.INBOX, isUnread = false)
        }
        if (selectedFullEmail?.id == email.id) selectedFullEmail = null
        if (selectedSummaryEmail?.id == email.id) selectedSummaryEmail = null
    }

    fun moveToBin(email: EmailMessage) {
        mutateEmail(email.id) { it.copy(destination = MailDestination.BIN, isUnread = false) }
        binLidBounceTrigger += 1
    }

    /** Starts the crumple-into-the-Bin animation; the email moves to the Bin when it lands. */
    fun throwToBin(state: CrumpleBinAnimationState) {
        activeCrumple?.let { finishCrumple() }
        if (currentDestination == MailDestination.BIN) {
            // Already in the Bin: nothing to throw it into.
            moveToBin(state.email)
            return
        }
        pendingBinIds.add(state.email.id)
        activeCrumple = state
    }

    fun finishCrumple() {
        val state = activeCrumple ?: return
        activeCrumple = null
        moveToBin(state.email)
        pendingBinIds.remove(state.email.id)
    }

    fun sendDraftOrReply(to: String, subject: String, body: String) {
        val sent = EmailMessage(
            id = "sent_${System.currentTimeMillis()}",
            senderName = "Me",
            senderEmail = to,
            subject = subject.ifBlank { "(No Subject)" },
            preview = body.take(120),
            body = body,
            timestamp = LocalDateTime.now(),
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
        val accountId = activeAccountId
        if (accountId.isEmpty()) return
        val snapshot = emails.toList()
        viewModelScope.launch {
            cacheManager.saveEmailsWithLimit(
                accountId = accountId,
                emails = snapshot,
                storageLimitMb = syncConfig.storageLimitMb
            )
            usedStorageMb = cacheManager.currentCacheSizeMb()
        }
    }
}
