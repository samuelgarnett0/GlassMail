package com.leumas.glassmail.viewmodel

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leumas.glassmail.data.local.AccountPrefsStore
import com.leumas.glassmail.data.local.CachedEmailEntity
import com.leumas.glassmail.data.local.GlassMailDatabase
import com.leumas.glassmail.data.remote.ImapSmtpMailClient
import com.leumas.glassmail.domain.QuickCatchUpEngine
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.GlassCustomization
import com.leumas.glassmail.model.MailAccount
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.MailProviderPreset
import com.leumas.glassmail.model.QuickFilter
import com.leumas.glassmail.model.SenderDayCardStack
import com.leumas.glassmail.model.SwipeSecondaryAction
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.UUID

data class CrumpleBinAnimationState(
    val email: EmailMessage,
    val startCenter: Offset,
    val targetBinCenter: Offset
)

class MailViewModel(application: Application) : AndroidViewModel(application) {

    private val db = GlassMailDatabase.getInstance(application)
    private val emailDao = db.emailDao()

    private val _accounts = mutableStateOf<List<MailAccount>>(emptyList())
    val accountsState: State<List<MailAccount>> get() = _accounts
    val accounts: List<MailAccount> get() = _accounts.value

    private val _activeAccountId = mutableStateOf<String?>(null)
    val activeAccountId: String? get() = _activeAccountId.value

    val activeAccount: MailAccount?
        get() = _accounts.value.firstOrNull { acc -> acc.id == _activeAccountId.value }
            ?: _accounts.value.firstOrNull()

    var isSigningIn: Boolean by mutableStateOf(false)
        private set

    var isSyncing: Boolean by mutableStateOf(false)
        private set

    var authStatusMessage: String? by mutableStateOf(null)
        private set

    private val _emails = mutableStateOf<List<EmailMessage>>(emptyList())
    val emails: List<EmailMessage> get() = _emails.value

    var currentDestination: MailDestination by mutableStateOf(MailDestination.INBOX)
        private set

    var selectedCategory: MailCategory by mutableStateOf(MailCategory.ALL)
        private set

    var activeFilter: QuickFilter? by mutableStateOf(null)
        private set

    var searchQuery: String by mutableStateOf("")
        private set

    var filtersManuallyVisible: Boolean by mutableStateOf(false)
        private set

    var showProfileSheet: Boolean by mutableStateOf(false)
        private set

    var showSettingsSheet: Boolean by mutableStateOf(false)
        private set

    var showComposeSheet: Boolean by mutableStateOf(false)
        private set

    private val _fullEmail = mutableStateOf<EmailMessage?>(null)
    val selectedEmailForFullView: EmailMessage? get() = _fullEmail.value

    private val _summaryEmail = mutableStateOf<EmailMessage?>(null)
    val selectedEmailForQuickSummary: EmailMessage? get() = _summaryEmail.value

    var customization: GlassCustomization by mutableStateOf(GlassCustomization())
        private set

    var binIconCenterInRoot: Offset by mutableStateOf(Offset(800f, 2100f))

    var binLidBounceTrigger: Int by mutableIntStateOf(0)
        private set

    var activeCrumpleAnimation: CrumpleBinAnimationState? by mutableStateOf(null)
        private set

    init {
        viewModelScope.launch {
            val cached = emailDao.getAll().map { it.toDomain() }
            if (cached.isNotEmpty()) {
                _emails.value = cached
            }

            val (savedAccounts, savedActiveId) = AccountPrefsStore.loadAccounts(getApplication())
            _accounts.value = savedAccounts
            _activeAccountId.value = savedActiveId ?: savedAccounts.firstOrNull()?.id

            val currentAcc = activeAccount
            if (currentAcc != null && currentAcc.isSignedIn && currentAcc.password.isNotBlank()) {
                syncAccount(currentAcc)
            } else if (savedAccounts.isEmpty()) {
                showProfileSheet = true
            }
        }
    }

    fun refreshActiveAccount() {
        val acc = activeAccount ?: return
        if (acc.isSignedIn && acc.password.isNotBlank()) {
            viewModelScope.launch { syncAccount(acc) }
        }
    }

    private suspend fun syncAccount(account: MailAccount) {
        if (isSyncing) return
        isSyncing = true
        val fetchedResult = ImapSmtpMailClient.fetchRecentMessages(account, maxPerFolder = 35)
        fetchedResult.onSuccess { freshEmails ->
            if (freshEmails.isNotEmpty()) {
                val existingById = _emails.value.associateBy { it.id }
                val merged = freshEmails.map { msg ->
                    val prev = existingById[msg.id]
                    if (prev != null) {
                        msg.copy(
                            isStarred = prev.isStarred || msg.isStarred,
                            destination = if (prev.destination == MailDestination.BIN) MailDestination.BIN else msg.destination
                        )
                    } else {
                        msg
                    }
                }
                emailDao.upsertAll(merged.map { CachedEmailEntity.fromDomain(it) })
                _emails.value = emailDao.getAll().map { it.toDomain() }
            }
        }
        isSyncing = false
    }

    fun openProfileSheet() {
        authStatusMessage = null
        showProfileSheet = true
    }

    fun closeProfileSheet() {
        showProfileSheet = false
    }

    fun openSettingsFromProfile() {
        showProfileSheet = false
        showSettingsSheet = true
    }

    fun closeSettingsSheet() {
        showSettingsSheet = false
    }

    fun clearAuthStatus() {
        authStatusMessage = null
    }

    fun signInAccount(
        emailInput: String,
        passwordInput: String,
        preset: MailProviderPreset,
        customImapHost: String = "",
        customSmtpHost: String = ""
    ) {
        val cleanEmail = emailInput.trim()
        val cleanPass = passwordInput.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            authStatusMessage = "Enter a valid email address."
            return
        }
        if (cleanPass.isEmpty()) {
            authStatusMessage = "Enter your password or app password."
            return
        }
        if (isSigningIn) return

        val imapHost = if (preset == MailProviderPreset.CUSTOM) {
            customImapHost.trim().ifBlank { "imap.${cleanEmail.substringAfter("@")}" }
        } else {
            preset.imapHost
        }
        val smtpHost = if (preset == MailProviderPreset.CUSTOM) {
            customSmtpHost.trim().ifBlank { "smtp.${cleanEmail.substringAfter("@")}" }
        } else {
            preset.smtpHost
        }

        val candidate = MailAccount(
            id = UUID.randomUUID().toString(),
            label = preset.displayName,
            email = cleanEmail,
            password = cleanPass,
            imapHost = imapHost,
            imapPort = preset.imapPort,
            smtpHost = smtpHost,
            smtpPort = preset.smtpPort,
            isSignedIn = true
        )

        viewModelScope.launch {
            isSigningIn = true
            authStatusMessage = "Connecting to $imapHost..."

            val verifyResult = ImapSmtpMailClient.verifyCredentials(candidate)
            verifyResult.fold(
                onSuccess = {
                    val existing = _accounts.value.firstOrNull {
                        it.email.equals(cleanEmail, ignoreCase = true)
                    }
                    val activeAcc = if (existing != null) {
                        val updated = candidate.copy(id = existing.id)
                        _accounts.value = _accounts.value.map {
                            if (it.id == existing.id) updated else it
                        }
                        updated
                    } else {
                        _accounts.value = _accounts.value + candidate
                        candidate
                    }
                    _activeAccountId.value = activeAcc.id
                    AccountPrefsStore.saveAccounts(getApplication(), _accounts.value, activeAcc.id)

                    authStatusMessage = "Connected! Syncing inbox..."
                    isSigningIn = false
                    showProfileSheet = false
                    syncAccount(activeAcc)
                },
                onFailure = { err ->
                    isSigningIn = false
                    authStatusMessage = "Sign-in failed: ${err.message ?: "Check email, password/app password & IMAP settings."}"
                }
            )
        }
    }

    fun selectAccount(accountId: String) {
        _activeAccountId.value = accountId
        authStatusMessage = null
        viewModelScope.launch {
            AccountPrefsStore.saveAccounts(getApplication(), _accounts.value, accountId)
            activeAccount?.let { syncAccount(it) }
        }
    }

    fun signOutAccount(accountId: String) {
        val target = _accounts.value.firstOrNull { it.id == accountId }
        _accounts.value = _accounts.value.filterNot { it.id == accountId }
        if (_activeAccountId.value == accountId) {
            _activeAccountId.value = _accounts.value.firstOrNull()?.id
        }
        viewModelScope.launch {
            AccountPrefsStore.saveAccounts(getApplication(), _accounts.value, _activeAccountId.value)
            if (target != null) {
                emailDao.deleteForAccount(target.email)
                _emails.value = emailDao.getAll().map { it.toDomain() }
            }
            authStatusMessage = "Account removed."
        }
    }

    fun selectDestination(dest: MailDestination) {
        currentDestination = dest
    }

    fun selectCategory(category: MailCategory) {
        selectedCategory = category
    }

    fun toggleFilter(filter: QuickFilter) {
        activeFilter = if (activeFilter == filter) null else filter
    }

    fun toggleFiltersBarVisibility() {
        filtersManuallyVisible = !filtersManuallyVisible
    }

    fun updateSearch(query: String) {
        searchQuery = query
    }

    fun openCompose() {
        showComposeSheet = true
    }

    fun closeCompose() {
        showComposeSheet = false
    }

    fun openEmailFullView(email: EmailMessage) {
        val readEmail = email.copy(isUnread = false)
        _emails.value = _emails.value.map { msg: EmailMessage ->
            if (msg.id == email.id) readEmail else msg
        }
        _summaryEmail.value = null
        _fullEmail.value = readEmail
        viewModelScope.launch {
            emailDao.upsert(CachedEmailEntity.fromDomain(readEmail))
        }
    }

    fun closeEmailFullView() {
        _fullEmail.value = null
    }

    fun openEmailQuickSummary(email: EmailMessage) {
        _summaryEmail.value = email
    }

    fun closeEmailQuickSummary() {
        _summaryEmail.value = null
    }

    fun toggleStar(email: EmailMessage) {
        val toggled = email.copy(isStarred = !email.isStarred)
        _emails.value = _emails.value.map { msg: EmailMessage ->
            if (msg.id == email.id) toggled else msg
        }
        if (_fullEmail.value?.id == email.id) {
            _fullEmail.value = toggled
        }
        viewModelScope.launch {
            emailDao.upsert(CachedEmailEntity.fromDomain(toggled))
        }
    }

    fun updateCustomization(updated: GlassCustomization) {
        customization = updated
    }

    fun quickCatchUpEmails(): List<EmailMessage> {
        return QuickCatchUpEngine.pickImportantEmails(_emails.value)
    }

    fun filteredSenderDayStacks(): List<SenderDayCardStack> {
        val currentAccEmail = activeAccount?.email
        val allEmails: List<EmailMessage> = _emails.value
        val visible: List<EmailMessage> = allEmails.filter { email: EmailMessage ->
            val matchesAccount = currentAccEmail.isNullOrBlank() ||
                email.accountEmail.isBlank() ||
                email.accountEmail.equals(currentAccEmail, ignoreCase = true)
            val matchesDest = email.destination == currentDestination
            val matchesCat = currentDestination != MailDestination.INBOX ||
                selectedCategory == MailCategory.ALL ||
                email.category == selectedCategory
            val matchesFilter = when (activeFilter) {
                null -> true
                QuickFilter.STARRED -> email.isStarred
                QuickFilter.READ -> !email.isUnread
                QuickFilter.UNREAD -> email.isUnread
            }
            val matchesSearch = searchQuery.isBlank() ||
                email.senderName.contains(searchQuery, ignoreCase = true) ||
                email.subject.contains(searchQuery, ignoreCase = true) ||
                email.preview.contains(searchQuery, ignoreCase = true)

            matchesAccount && matchesDest && matchesCat && matchesFilter && matchesSearch
        }

        val grouped: Map<String, List<EmailMessage>> = visible.groupBy { msg: EmailMessage ->
            val normSender = msg.senderEmail.lowercase().ifBlank { msg.senderName.lowercase() }
            "${msg.dateGroup}|$normSender"
        }

        val stacks: List<SenderDayCardStack> = grouped.values.map { group: List<EmailMessage> ->
            val sorted: List<EmailMessage> = group.sortedByDescending { m: EmailMessage -> m.timestamp }
            SenderDayCardStack(
                date = sorted.first().dateGroup,
                senderKey = "${sorted.first().dateGroup}|${sorted.first().senderEmail.lowercase()}",
                emails = sorted
            )
        }

        return stacks.sortedByDescending { stack: SenderDayCardStack -> stack.emails.first().timestamp }
    }

    fun triggerSecondaryAction(email: EmailMessage) {
        when (customization.swipeSecondaryAction) {
            SwipeSecondaryAction.ARCHIVE -> {
                _emails.value = _emails.value.filterNot { msg: EmailMessage -> msg.id == email.id }
                viewModelScope.launch { emailDao.deleteById(email.id) }
            }
            SwipeSecondaryAction.TOGGLE_READ -> {
                val toggled = email.copy(isUnread = !email.isUnread)
                _emails.value = _emails.value.map { msg: EmailMessage ->
                    if (msg.id == email.id) toggled else msg
                }
                viewModelScope.launch { emailDao.upsert(CachedEmailEntity.fromDomain(toggled)) }
            }
            SwipeSecondaryAction.STAR -> toggleStar(email)
        }
    }

    fun startCrumpleToBin(email: EmailMessage, cardCenterInRoot: Offset) {
        val binned = email.copy(destination = MailDestination.BIN)
        _emails.value = _emails.value.map { msg: EmailMessage ->
            if (msg.id == email.id) binned else msg
        }
        activeCrumpleAnimation = CrumpleBinAnimationState(
            email = email,
            startCenter = cardCenterInRoot,
            targetBinCenter = binIconCenterInRoot
        )
        viewModelScope.launch { emailDao.upsert(CachedEmailEntity.fromDomain(binned)) }
    }

    fun onCrumpleArrivedAtBin() {
        activeCrumpleAnimation = null
        binLidBounceTrigger += 1
    }

    fun sendNewEmail(to: String, subject: String, body: String) {
        val acc = activeAccount
        val newMsg = EmailMessage(
            id = UUID.randomUUID().toString(),
            accountEmail = acc?.email.orEmpty(),
            senderName = "Sent to $to",
            senderEmail = to,
            subject = subject.ifBlank { "(No Subject)" },
            preview = body.take(80),
            body = body,
            timestamp = LocalDateTime.now(),
            isUnread = false,
            isStarred = false,
            destination = MailDestination.DRAFTS_SENT,
            isDraft = false
        )
        _emails.value = listOf(newMsg) + _emails.value
        showComposeSheet = false

        viewModelScope.launch {
            emailDao.upsert(CachedEmailEntity.fromDomain(newMsg))
            if (acc != null && acc.isSignedIn && acc.password.isNotBlank()) {
                ImapSmtpMailClient.sendEmail(acc, to, subject, body)
            }
        }
    }
}
