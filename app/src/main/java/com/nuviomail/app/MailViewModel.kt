package com.nuviomail.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MailUiState(
    val accounts: List<EmailAccount> = emptyList(),
    val activeAccountIndex: Int = 0,
    val currentFolder: MailFolder = MailFolder.INBOX,
    val messages: List<EmailMessage> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorBanner: String? = null,
    val statusToast: String? = null,
    val selectedMessage: EmailMessage? = null,
    val showComposeSheet: Boolean = false,
    val composeTo: String = "",
    val composeSubject: String = "",
    val composeBody: String = "",
    val showAccountModal: Boolean = false,
    val showAddAccountDialog: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val customization: UiCustomization = UiCustomization()
) {
    val activeAccount: EmailAccount?
        get() = accounts.getOrNull(activeAccountIndex)

    val filteredMessages: List<EmailMessage>
        get() = if (searchQuery.isBlank()) {
            messages
        } else {
            messages.filter {
                it.subject.contains(searchQuery, ignoreCase = true) ||
                    it.senderName.contains(searchQuery, ignoreCase = true) ||
                    it.senderEmail.contains(searchQuery, ignoreCase = true) ||
                    it.snippet.contains(searchQuery, ignoreCase = true)
            }
        }
}

class MailViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = StorageRepository(application)
    private val engine = MailEngine()

    private val _uiState = MutableStateFlow(
        MailUiState(
            accounts = storage.loadAccounts(),
            customization = storage.loadCustomization()
        )
    )
    val uiState: StateFlow<MailUiState> = _uiState.asStateFlow()

    init {
        if (_uiState.value.accounts.isNotEmpty()) {
            refreshInbox()
        }
    }

    fun refreshInbox() {
        val account = _uiState.value.activeAccount ?: return
        val folder = _uiState.value.currentFolder
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            val result = engine.fetchMessages(account, folder)
            result.fold(
                onSuccess = { list ->
                    _uiState.update { it.copy(messages = list, isLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorBanner = err.localizedMessage ?: "Failed to sync ${folder.label}"
                        )
                    }
                }
            )
        }
    }

    fun selectFolder(folder: MailFolder) {
        if (_uiState.value.currentFolder == folder) return
        _uiState.update { it.copy(currentFolder = folder, selectedMessage = null) }
        refreshInbox()
    }

    fun switchAccount(index: Int) {
        val size = _uiState.value.accounts.size
        if (size == 0) return
        val wrapped = ((index % size) + size) % size
        _uiState.update {
            it.copy(
                activeAccountIndex = wrapped,
                showAccountModal = false,
                selectedMessage = null,
                messages = emptyList()
            )
        }
        refreshInbox()
    }

    fun cycleAccount(delta: Int) {
        val size = _uiState.value.accounts.size
        if (size <= 1) return
        switchAccount(_uiState.value.activeAccountIndex + delta)
    }

    fun addAccount(account: EmailAccount, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val check = engine.testConnection(account)
            check.fold(
                onSuccess = {
                    val updated = _uiState.value.accounts + account
                    storage.saveAccounts(updated)
                    _uiState.update {
                        it.copy(
                            accounts = updated,
                            activeAccountIndex = updated.lastIndex,
                            showAddAccountDialog = false,
                            showAccountModal = false,
                            isLoading = false,
                            statusToast = "Connected ${account.email}"
                        )
                    }
                    refreshInbox()
                    onComplete(true, null)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false) }
                    onComplete(false, err.localizedMessage ?: "Connection failed. Check host & App Password.")
                }
            )
        }
    }

    fun removeAccount(id: String) {
        val updated = _uiState.value.accounts.filterNot { it.id == id }
        storage.saveAccounts(updated)
        _uiState.update {
            it.copy(
                accounts = updated,
                activeAccountIndex = 0,
                messages = emptyList()
            )
        }
        if (updated.isNotEmpty()) refreshInbox()
    }

    fun triggerSwipeAction(message: EmailMessage, action: SwipeAction) {
        val account = _uiState.value.activeAccount ?: return
        _uiState.update { state ->
            val updatedList = when (action) {
                SwipeAction.TOGGLE_READ -> state.messages.map {
                    if (it.uid == message.uid) it.copy(isRead = !it.isRead) else it
                }
                SwipeAction.STAR -> state.messages.map {
                    if (it.uid == message.uid) it.copy(isStarred = !it.isStarred) else it
                }
                SwipeAction.DELETE, SwipeAction.SPAM -> state.messages.filterNot { it.uid == message.uid }
            }
            state.copy(messages = updatedList, statusToast = action.label)
        }

        viewModelScope.launch {
            engine.applyMessageAction(account, message, action)
        }
    }

    fun openMessage(message: EmailMessage) {
        _uiState.update { it.copy(selectedMessage = message) }
        if (!message.isRead) {
            val account = _uiState.value.activeAccount ?: return
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map {
                        if (it.uid == message.uid) it.copy(isRead = true) else it
                    }
                )
            }
            viewModelScope.launch {
                engine.applyMessageAction(account, message, SwipeAction.TOGGLE_READ)
            }
        }
    }

    fun closeMessage() = _uiState.update { it.copy(selectedMessage = null) }

    fun openCompose(to: String = "", subject: String = "", body: String = "") {
        _uiState.update {
            it.copy(
                showComposeSheet = true,
                composeTo = to,
                composeSubject = subject,
                composeBody = body
            )
        }
    }

    fun closeCompose() = _uiState.update { it.copy(showComposeSheet = false) }

    fun updateCompose(to: String? = null, subject: String? = null, body: String? = null) {
        _uiState.update {
            it.copy(
                composeTo = to ?: it.composeTo,
                composeSubject = subject ?: it.composeSubject,
                composeBody = body ?: it.composeBody
            )
        }
    }

    fun sendEmail() {
        val state = _uiState.value
        val account = state.activeAccount ?: return
        if (state.composeTo.isBlank()) {
            _uiState.update { it.copy(statusToast = "Enter a recipient email") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = engine.sendEmail(account, state.composeTo, state.composeSubject, state.composeBody)
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showComposeSheet = false,
                            composeTo = "",
                            composeSubject = "",
                            composeBody = "",
                            statusToast = "Email sent"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorBanner = err.localizedMessage ?: "Failed to send email"
                        )
                    }
                }
            )
        }
    }

    fun updateSearch(query: String) = _uiState.update { it.copy(searchQuery = query) }
    fun toggleAccountModal(show: Boolean) = _uiState.update { it.copy(showAccountModal = show) }
    fun toggleAddAccountDialog(show: Boolean) = _uiState.update { it.copy(showAddAccountDialog = show) }
    fun toggleSettingsSheet(show: Boolean) = _uiState.update { it.copy(showSettingsSheet = show) }
    fun clearToast() = _uiState.update { it.copy(statusToast = null) }

    fun updateCustomization(transform: (UiCustomization) -> UiCustomization) {
        val updated = transform(_uiState.value.customization)
        storage.saveCustomization(updated)
        _uiState.update { it.copy(customization = updated) }
    }
}
