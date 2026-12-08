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

    var accounts by mutableStateOf(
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

    var activeAccountId by mutableStateOf("acc_google_1")
        private set

    val activeAccount: MailAccount
        get() = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.first()

    var emails by mutableStateOf(SampleMailRepository.initialEmails())
        private set

    var currentDestination by mutableStateOf(MailDestination.INBOX)
        private set

    var selectedCategory by mutableStateOf(MailCategory.ALL)
        private set

    var activeFilter by mutableStateOf<QuickFilter?>(null)
        private set

    var searchQuery by mutableStateOf("")
        private set

    var filtersManuallyVisible by mutableStateOf(false)
        private set

    var showProfileSheet by mutableStateOf(false)
        private set

    var showSettingsSheet by mutableStateOf(false)
        private set

    var showCategorySheet by mutableStateOf(false)
        private set

    var showComposeSheet by mutableStateOf(false)
        private set

    var selectedEmailForReading by mutableStateOf<EmailMessage?>(null)
        private set

    var customization by mutableStateOf(GlassCustomization())
        private set

    var binIconCenterInRoot by mutableStateOf(Offset(800f, 2100f))

    var binLidBounceTrigger by mutableIntStateOf(0)
        private set

    var activeCrumpleAnimation by mutableStateOf<CrumpleBinAnimationState?>(null)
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
        accounts = accounts.map {
            if (it.id == accountId) it.copy(isSignedIn = false) else it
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

    fun openEmail(email: EmailMessage) {
        emails = emails.map {
            if (it.id == email.id) it.copy(isUnread = false) else it
        }
        selectedEmailForReading = email.copy(isUnread = false)
    }

    fun closeEmailReader() {
        selectedEmailForReading = null
    }

    fun updateCustomization(updated: GlassCustomization) {
        customization = updated
    }

    fun quickCatchUpEmails(): List<EmailMessage> {
        return QuickCatchUpEngine.pickImportantEmails(emails)
    }

    /**
     * Groups emails by BOTH calendar day AND sender (senderEmail/senderName).
     * Multiple emails from the SAME sender on the SAME day form a stack;
     * different senders on the same day stay separate cards.
     */
    fun filteredSenderDayStacks(): List<SenderDayCardStack> {
        val visible = emails.filter { email ->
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
            .groupBy { msg ->
                val normSender = msg.senderEmail.lowercase().ifBlank { msg.senderName.lowercase() }
                "${msg.dateGroup}|$normSender"
            }
            .values
            .map { group ->
                val sorted = group.sortedByDescending { it.timestamp }
                SenderDayCardStack(
                    date = sorted.first().dateGroup,
                    senderKey = "${sorted.first().dateGroup}|${sorted.first().senderEmail.lowercase()}",
                    emails = sorted
                )
            }
            .sortedByDescending { it.emails.first().timestamp }
    }

    fun triggerSecondaryAction(email: EmailMessage) {
        when (customization.swipeSecondaryAction) {
            SwipeSecondaryAction.ARCHIVE -> {
                emails = emails.filterNot { it.id == email.id }
            }
            SwipeSecondaryAction.TOGGLE_READ -> {
                emails = emails.map {
                    if (it.id == email.id) it.copy(isUnread = !it.isUnread) else it
                }
            }
            SwipeSecondaryAction.STAR -> {
                emails = emails.map {
                    if (it.id == email.id) it.copy(isStarred = !it.isStarred) else it
                }
            }
        }
    }

    fun startCrumpleToBin(email: EmailMessage, cardCenterInRoot: Offset) {
        emails = emails.map {
            if (it.id == email.id) it.copy(destination = MailDestination.BIN) else it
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
