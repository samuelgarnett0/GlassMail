package com.leumas.glassmail.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leumas.glassmail.data.SampleMailRepository
import com.leumas.glassmail.domain.QuickCatchUpEngine
import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.GlassCustomization
import com.leumas.glassmail.model.MailAccount
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import com.leumas.glassmail.model.QuickFilter
import com.leumas.glassmail.model.SenderDayCardStack
import com.leumas.glassmail.model.SwipeSecondaryAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.UUID

data class CrumpleBinAnimationState(
    val email: EmailMessage,
    val startCenter: Offset,
    val targetBinCenter: Offset
)

class MailViewModel : ViewModel() {

    private val _accounts = mutableStateOf<List<MailAccount>>(
        listOf(
            MailAccount(
                id = "acc_google_1",
                label = "Google",
                email = "samuel.garnett@gmail.com",
                isSignedIn = true
            )
        )
    )
    val accountsState: State<List<MailAccount>> get() = _accounts
    val accounts: List<MailAccount> get() = _accounts.value

    private val _activeAccountId = mutableStateOf("acc_google_1")
    val activeAccountId: String get() = _activeAccountId.value

    val activeAccount: MailAccount
        get() = _accounts.value.firstOrNull { acc -> acc.id == _activeAccountId.value }
            ?: _accounts.value.first()

    var isSigningIn: Boolean by mutableStateOf(false)
        private set

    var authStatusMessage: String? by mutableStateOf(null)
        private set

    private val _emails = mutableStateOf<List<EmailMessage>>(SampleMailRepository.initialEmails())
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

    var showCategorySheet: Boolean by mutableStateOf(false)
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

    fun signInAccount(emailInput: String, passwordInput: String, providerLabel: String = "Google") {
        val cleanEmail = emailInput.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            authStatusMessage = "Enter a valid email address."
            return
        }
        if (passwordInput.length < 4) {
            authStatusMessage = "Enter your account password."
            return
        }
        if (isSigningIn) return

        viewModelScope.launch {
            isSigningIn = true
            authStatusMessage = "Signing in to $cleanEmail..."
            delay(550L)

            val existing = _accounts.value.firstOrNull { acc ->
                acc.email.equals(cleanEmail, ignoreCase = true)
            }
            if (existing != null) {
                _accounts.value = _accounts.value.map { acc ->
                    if (acc.id == existing.id) {
                        acc.copy(label = providerLabel, isSignedIn = true)
                    } else {
                        acc
                    }
                }
                _activeAccountId.value = existing.id
            } else {
                val newAcc = MailAccount(
                    id = UUID.randomUUID().toString(),
                    label = providerLabel,
                    email = cleanEmail,
                    isSignedIn = true
                )
                val currentList: List<MailAccount> = _accounts.value
                _accounts.value = currentList + newAcc
                _activeAccountId.value = newAcc.id
            }

            isSigningIn = false
            authStatusMessage = "Signed in as $cleanEmail"
            showProfileSheet = false
        }
    }

    fun selectAccount(accountId: String) {
        _activeAccountId.value = accountId
        authStatusMessage = null
    }

    fun signOutAccount(accountId: String) {
        val updated: List<MailAccount> = _accounts.value.map { acc: MailAccount ->
            if (acc.id == accountId) acc.copy(isSignedIn = false) else acc
        }
        _accounts.value = updated
        authStatusMessage = "Signed out."
    }

    fun selectDestination(dest: MailDestination) {
        currentDestination = dest
    }

    fun selectCategory(category: MailCategory) {
        selectedCategory = category
        showCategorySheet = false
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

    fun openCategoryPullUp() {
        showCategorySheet = true
    }

    fun closeCategoryPullUp() {
        showCategorySheet = false
    }

    fun openCompose() {
        showComposeSheet = true
    }

    fun closeCompose() {
        showComposeSheet = false
    }

    fun openEmailFullView(email: EmailMessage) {
        val updated: List<EmailMessage> = _emails.value.map { msg: EmailMessage ->
            if (msg.id == email.id) msg.copy(isUnread = false) else msg
        }
        _emails.value = updated
        _summaryEmail.value = null
        _fullEmail.value = email.copy(isUnread = false)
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
        val updated: List<EmailMessage> = _emails.value.map { msg: EmailMessage ->
            if (msg.id == email.id) msg.copy(isStarred = !msg.isStarred) else msg
        }
        _emails.value = updated
    }

    fun updateCustomization(updated: GlassCustomization) {
        customization = updated
    }

    fun quickCatchUpEmails(): List<EmailMessage> {
        return QuickCatchUpEngine.pickImportantEmails(_emails.value)
    }

    fun filteredSenderDayStacks(): List<SenderDayCardStack> {
        val allEmails: List<EmailMessage> = _emails.value
        val visible: List<EmailMessage> = allEmails.filter { email: EmailMessage ->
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

            matchesDest && matchesCat && matchesFilter && matchesSearch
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
            }
            SwipeSecondaryAction.TOGGLE_READ -> {
                _emails.value = _emails.value.map { msg: EmailMessage ->
                    if (msg.id == email.id) msg.copy(isUnread = !msg.isUnread) else msg
                }
            }
            SwipeSecondaryAction.STAR -> {
                _emails.value = _emails.value.map { msg: EmailMessage ->
                    if (msg.id == email.id) msg.copy(isStarred = !msg.isStarred) else msg
                }
            }
        }
    }

    fun startCrumpleToBin(email: EmailMessage, cardCenterInRoot: Offset) {
        _emails.value = _emails.value.map { msg: EmailMessage ->
            if (msg.id == email.id) msg.copy(destination = MailDestination.BIN) else msg
        }
        activeCrumpleAnimation = CrumpleBinAnimationState(
            email = email,
            startCenter = cardCenterInRoot,
            targetBinCenter = binIconCenterInRoot
        )
    }

    fun onCrumpleArrivedAtBin() {
        activeCrumpleAnimation = null
        binLidBounceTrigger += 1
    }

    fun sendNewEmail(to: String, subject: String, body: String) {
        val newMsg = EmailMessage(
            id = UUID.randomUUID().toString(),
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
        val currentList: List<EmailMessage> = _emails.value
        _emails.value = listOf(newMsg) + currentList
        showComposeSheet = false
    }
}
