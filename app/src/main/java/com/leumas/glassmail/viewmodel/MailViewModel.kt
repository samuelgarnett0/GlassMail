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

    var accounts: List<MailAccount> by mutableStateOf(
        listOf(
            MailAccount(
                id = "acc_google_1",
                label = "Google",
                email = "samuel.garnett@gmail.com",
                isSignedIn = true
            )
        )
    )
        private set

    var activeAccountId: String by mutableStateOf("acc_google_1")
        private set

    val activeAccount: MailAccount
        get() = accounts.firstOrNull { acc -> acc.id == activeAccountId } ?: accounts.first()

    var emails: List<EmailMessage> by mutableStateOf(SampleMailRepository.initialEmails())
        private set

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

    var selectedEmailForFullView: EmailMessage? by mutableStateOf(null)
        private set

    var selectedEmailForQuickSummary: EmailMessage? by mutableStateOf(null)
        private set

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
        accounts = accounts + newAcc
        activeAccountId = newAcc.id
    }

    fun selectAccount(accountId: String) {
        activeAccountId = accountId
    }

    fun signOutAccount(accountId: String) {
        accounts = accounts.map { acc: MailAccount ->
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
        emails = emails.map { msg: EmailMessage ->
            if (msg.id == email.id) msg.copy(isUnread = false) else msg
        }
        selectedEmailForQuickSummary = null
        selectedEmailForFullView = email.copy(isUnread = false)
    }

    fun closeEmailFullView() {
        selectedEmailForFullView = null
    }

    fun openEmailQuickSummary(email: EmailMessage) {
        selectedEmailForQuickSummary = email
    }

    fun closeEmailQuickSummary() {
        selectedEmailForQuickSummary = null
    }

    fun toggleStar(email: EmailMessage) {
        emails = emails.map { msg: EmailMessage ->
            if (msg.id == email.id) msg.copy(isStarred = !msg.isStarred) else msg
        }
    }

    fun updateCustomization(updated: GlassCustomization) {
        customization = updated
    }

    fun quickCatchUpEmails(): List<EmailMessage> {
        return QuickCatchUpEngine.pickImportantEmails(emails)
    }

    fun filteredSenderDayStacks(): List<SenderDayCardStack> {
        val visible = emails.filter { email: EmailMessage ->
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
                emails = emails.filterNot { msg: EmailMessage -> msg.id == email.id }
            }
            SwipeSecondaryAction.TOGGLE_READ -> {
                emails = emails.map { msg: EmailMessage ->
                    if (msg.id == email.id) msg.copy(isUnread = !msg.isUnread) else msg
                }
            }
            SwipeSecondaryAction.STAR -> {
                emails = emails.map { msg: EmailMessage ->
                    if (msg.id == email.id) msg.copy(isStarred = !msg.isStarred) else msg
                }
            }
        }
    }

    fun startCrumpleToBin(email: EmailMessage, cardCenterInRoot: Offset) {
        emails = emails.map { msg: EmailMessage ->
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
        emails = listOf(newMsg) + emails
        showComposeSheet = false
    }
}
