package com.leumas.glassmail.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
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
import java.time.LocalDateTime
import java.util.UUID

data class CrumpleBinAnimationState(
    val email: EmailMessage,
    val startCenter: Offset,
    val targetBinCenter: Offset
)

class MailViewModel : ViewModel() {

    private val _accountsState = mutableStateOf<List<MailAccount>>(
        listOf(
            MailAccount(
                id = "acc_google_1",
                label = "Google",
                email = "samuel.garnett@gmail.com",
                isSignedIn = true
            )
        )
    )
    val accounts: List<MailAccount> get() = _accountsState.value

    private val _activeAccountIdState = mutableStateOf("acc_google_1")
    val activeAccountId: String get() = _activeAccountIdState.value

    val activeAccount: MailAccount
        get() = _accountsState.value.firstOrNull { acc -> acc.id == _activeAccountIdState.value }
            ?: _accountsState.value.first()

    private val _emailsState = mutableStateOf<List<EmailMessage>>(SampleMailRepository.initialEmails())
    val emails: List<EmailMessage> get() = _emailsState.value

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

    private val _fullEmailState = mutableStateOf<EmailMessage?>(null)
    val selectedEmailForFullView: EmailMessage? get() = _fullEmailState.value

    private val _summaryEmailState = mutableStateOf<EmailMessage?>(null)
    val selectedEmailForQuickSummary: EmailMessage? get() = _summaryEmailState.value

    var customization: GlassCustomization by mutableStateOf(GlassCustomization())
        private set

    var binIconCenterInRoot: Offset by mutableStateOf(Offset(800f, 2100f))

    var binLidBounceTrigger: Int by mutableIntStateOf(0)
        private set

    var activeCrumpleAnimation: CrumpleBinAnimationState? by mutableStateOf(null)
        private set

    fun openProfileSheet() {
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

    fun signInAccount(emailInput: String, providerLabel: String = "Google") {
        val clean = emailInput.trim()
        if (clean.isEmpty()) return
        val newAcc = MailAccount(
            id = UUID.randomUUID().toString(),
            label = providerLabel,
            email = clean,
            isSignedIn = true
        )
        _accountsState.value = _accountsState.value + newAcc
        _activeAccountIdState.value = newAcc.id
    }

    fun selectAccount(accountId: String) {
        _activeAccountIdState.value = accountId
    }

    fun signOutAccount(accountId: String) {
        _accountsState.value = _accountsState.value.map { acc: MailAccount ->
            if (acc.id == accountId) acc.copy(isSignedIn = false) else acc
        }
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
        _emailsState.value = _emailsState.value.map { msg: EmailMessage ->
            if (msg.id == email.id) msg.copy(isUnread = false) else msg
        }
        _summaryEmailState.value = null
        _fullEmailState.value = email.copy(isUnread = false)
    }

    fun closeEmailFullView() {
        _fullEmailState.value = null
    }

    fun openEmailQuickSummary(email: EmailMessage) {
        _summaryEmailState.value = email
    }

    fun closeEmailQuickSummary() {
        _summaryEmailState.value = null
    }

    fun toggleStar(email: EmailMessage) {
        _emailsState.value = _emailsState.value.map { msg: EmailMessage ->
            if (msg.id == email.id) msg.copy(isStarred = !msg.isStarred) else msg
        }
    }

    fun updateCustomization(updated: GlassCustomization) {
        customization = updated
    }

    fun quickCatchUpEmails(): List<EmailMessage> {
        return QuickCatchUpEngine.pickImportantEmails(_emailsState.value)
    }

    fun filteredSenderDayStacks(): List<SenderDayCardStack> {
        val visible = _emailsState.value.filter { email: EmailMessage ->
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

        return visible
            .groupBy { msg: EmailMessage ->
                val normSender = msg.senderEmail.lowercase().ifBlank { msg.senderName.lowercase() }
                "${msg.dateGroup}|$normSender"
            }
            .values
            .map { group: List<EmailMessage> ->
                val sorted = group.sortedByDescending { m: EmailMessage -> m.timestamp }
                SenderDayCardStack(
                    date = sorted.first().dateGroup,
                    senderKey = "${sorted.first().dateGroup}|${sorted.first().senderEmail.lowercase()}",
                    emails = sorted
                )
            }
            .sortedByDescending { stack: SenderDayCardStack -> stack.emails.first().timestamp }
    }

    fun triggerSecondaryAction(email: EmailMessage) {
        when (customization.swipeSecondaryAction) {
            SwipeSecondaryAction.ARCHIVE -> {
                _emailsState.value = _emailsState.value.filterNot { msg: EmailMessage -> msg.id == email.id }
            }
            SwipeSecondaryAction.TOGGLE_READ -> {
                _emailsState.value = _emailsState.value.map { msg: EmailMessage ->
                    if (msg.id == email.id) msg.copy(isUnread = !msg.isUnread) else msg
                }
            }
            SwipeSecondaryAction.STAR -> {
                _emailsState.value = _emailsState.value.map { msg: EmailMessage ->
                    if (msg.id == email.id) msg.copy(isStarred = !msg.isStarred) else msg
                }
            }
        }
    }

    fun startCrumpleToBin(email: EmailMessage, cardCenterInRoot: Offset) {
        _emailsState.value = _emailsState.value.map { msg: EmailMessage ->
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
        _emailsState.value = listOf(newMsg) + _emailsState.value
        showComposeSheet = false
    }
}
