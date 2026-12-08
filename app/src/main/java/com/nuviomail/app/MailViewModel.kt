package com.nuviomail.app

import android.app.Application
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class MailUiState(
    val accounts: List<EmailAccount> = emptyList(),
    val activeAccountIndex: Int = 0,
    val currentFolder: MailFolder = MailFolder.INBOX,
    val currentSubBox: InboxSubBox = InboxSubBox.ALL,
    val activeFilter: InboxFilter = InboxFilter.ALL,
    val messages: List<EmailMessage> = emptyList(),
    val autoSortedSpam: List<EmailMessage> = emptyList(),
    val hasMoreHistory: Boolean = false,
    val isLoadingMore: Boolean = false,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isBackgroundSyncing: Boolean = false,
    val errorBanner: String? = null,
    val statusToast: String? = null,
    val selectedMessage: EmailMessage? = null,
    val isLoadingBody: Boolean = false,
    val showComposeSheet: Boolean = false,
    val composeTo: String = "",
    val composeSubject: String = "",
    val composeBody: String = "",
    val showAccountModal: Boolean = false,
    val showAddAccountDialog: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val customization: UiCustomization = UiCustomization(),
    val collapsedPeriods: Set<String> = emptySet(),
    val expandedBundles: Set<String> = emptySet(),
    val brandLogos: Map<String, Bitmap> = emptyMap(),
    val onlineWallpaperBitmap: Bitmap? = null,
    val monetPrimaryHex: Long? = null,
    val monetBackgroundHex: Long? = null
) {
    val activeAccount: EmailAccount?
        get() = accounts.getOrNull(activeAccountIndex)

    val effectiveAccentHex: Long
        get() = if (customization.backgroundMode == BackgroundMode.MONET && monetPrimaryHex != null) {
            monetPrimaryHex
        } else {
            customization.accentColorHex
        }

    val quickCatchUpMessages: List<EmailMessage>
        get() {
            if (currentFolder != MailFolder.INBOX) return emptyList()
            val clean = messages.filterNot { it.isAutoFlaggedSpam }
            val prioritized = (clean.filter { !it.isRead } + clean.filter { it.isRead })
                .distinctBy { it.senderDomain.ifEmpty { it.senderEmail } }
            return prioritized.take(5)
        }

    val filteredMessages: List<EmailMessage>
        get() {
            var baseList = when {
                currentFolder == MailFolder.INBOX && customization.autoFilterSpam ->
                    messages.filterNot { it.isAutoFlaggedSpam }
                currentFolder == MailFolder.SPAM ->
                    (autoSortedSpam + messages).distinctBy { it.uid }
                else -> messages
            }

            if (currentFolder == MailFolder.INBOX && currentSubBox != InboxSubBox.ALL) {
                baseList = baseList.filter { msg ->
                    val hay = "${msg.senderName} ${msg.senderEmail} ${msg.subject} ${msg.snippet}".lowercase()
                    currentSubBox.keywords.any { kw -> hay.contains(kw) }
                }
            }

            baseList = when (activeFilter) {
                InboxFilter.ALL -> baseList
                InboxFilter.UNREAD -> baseList.filter { !it.isRead }
                InboxFilter.STARRED -> baseList.filter { it.isStarred }
                InboxFilter.BUNDLED -> baseList
            }

            if (searchQuery.isNotBlank()) {
                baseList = baseList.filter {
                    it.subject.contains(searchQuery, ignoreCase = true) ||
                        it.senderName.contains(searchQuery, ignoreCase = true) ||
                        it.senderEmail.contains(searchQuery, ignoreCase = true) ||
                        it.snippet.contains(searchQuery, ignoreCase = true)
                }
            }

            return baseList
        }

    val feedItems: List<FeedListItem>
        get() {
            val msgs = filteredMessages
            if (msgs.isEmpty()) return emptyList()

            val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            val monthTitleFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            val dayTitleFmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
            val weekTitleFmt = SimpleDateFormat("d MMM", Locale.getDefault())

            val nowCal = Calendar.getInstance()
            val todayKey = dayKeyFmt.format(nowCal.time)
            val yestCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val yesterdayKey = dayKeyFmt.format(yestCal.time)

            data class EnrichedMsg(
                val msg: EmailMessage,
                val monthKey: String,
                val monthTitle: String,
                val weekKey: String,
                val weekTitle: String,
                val dayKey: String,
                val dayTitle: String
            )

            val enriched = msgs.map { m ->
                val d = Date(m.timestamp)
                val cal = Calendar.getInstance().apply { time = d }
                val mKey = monthKeyFmt.format(d)
                val mTitle = monthTitleFmt.format(d)

                val weekCal = (cal.clone() as Calendar).apply {
                    firstDayOfWeek = Calendar.MONDAY
                    set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                }
                val wKey = dayKeyFmt.format(weekCal.time)
                val wTitle = "Week of ${weekTitleFmt.format(weekCal.time)}"

                val dKey = dayKeyFmt.format(d)
                val dTitle = when (dKey) {
                    todayKey -> "Today"
                    yesterdayKey -> "Yesterday"
                    else -> dayTitleFmt.format(d)
                }
                EnrichedMsg(m, mKey, mTitle, wKey, wTitle, dKey, dTitle)
            }

            val result = mutableListOf<FeedListItem>()
            var lastMonthKey: String? = null
            var lastWeekKey: String? = null
            var lastDayKey: String? = null

            val monthCounts = enriched.groupingBy { it.monthKey }.eachCount()
            val weekCounts = enriched.groupingBy { it.weekKey }.eachCount()
            val dayCounts = enriched.groupingBy { it.dayKey }.eachCount()

            val byDay = enriched.groupBy { it.dayKey }

            for ((dKey, dayItems) in byDay) {
                val sample = dayItems.first()

                if (sample.monthKey != lastMonthKey) {
                    lastMonthKey = sample.monthKey
                    val isMCollapsed = collapsedPeriods.contains("M_${sample.monthKey}")
                    result.add(
                        FeedListItem.PeriodDivider(
                            key = "M_${sample.monthKey}",
                            type = TimePeriodType.MONTH,
                            title = sample.monthTitle,
                            subtitle = "Month",
                            count = monthCounts[sample.monthKey] ?: dayItems.size,
                            isCollapsed = isMCollapsed
                        )
                    )
                }
                if (collapsedPeriods.contains("M_${sample.monthKey}")) continue

                if (sample.weekKey != lastWeekKey) {
                    lastWeekKey = sample.weekKey
                    val isWCollapsed = collapsedPeriods.contains("W_${sample.weekKey}")
                    result.add(
                        FeedListItem.PeriodDivider(
                            key = "W_${sample.weekKey}",
                            type = TimePeriodType.WEEK,
                            title = sample.weekTitle,
                            subtitle = "Week",
                            count = weekCounts[sample.weekKey] ?: dayItems.size,
                            isCollapsed = isWCollapsed
                        )
                    )
                }
                if (collapsedPeriods.contains("W_${sample.weekKey}")) continue

                if (dKey != lastDayKey) {
                    lastDayKey = dKey
                    val isDCollapsed = collapsedPeriods.contains("D_$dKey")
                    result.add(
                        FeedListItem.PeriodDivider(
                            key = "D_$dKey",
                            type = TimePeriodType.DAY,
                            title = sample.dayTitle,
                            subtitle = dKey,
                            count = dayCounts[dKey] ?: dayItems.size,
                            isCollapsed = isDCollapsed
                        )
                    )
                }
                if (collapsedPeriods.contains("D_$dKey")) continue

                if (customization.bundleSendersPerDay) {
                    val groupedBySender = dayItems.groupBy {
                        it.msg.senderEmail.lowercase().ifBlank { it.msg.senderName.lowercase() }
                    }
                    for ((senderKey, senderMsgs) in groupedBySender) {
                        val rawMsgs = senderMsgs.map { it.msg }
                        if (activeFilter == InboxFilter.BUNDLED && rawMsgs.size < 2) continue

                        if (rawMsgs.size == 1) {
                            result.add(FeedListItem.SingleMessageCard(rawMsgs.first(), isSubItem = false))
                        } else {
                            val bKey = "${dKey}_$senderKey"
                            val isBExpanded = expandedBundles.contains(bKey)
                            val bundle = SenderDayBundle(
                                bundleKey = bKey,
                                dayKey = dKey,
                                senderName = rawMsgs.first().senderName,
                                senderEmail = rawMsgs.first().senderEmail,
                                senderDomain = rawMsgs.first().senderDomain,
                                messages = rawMsgs
                            )
                            result.add(FeedListItem.BundleCard(bundle, isExpanded = isBExpanded))
                            if (isBExpanded) {
                                rawMsgs.forEach { subMsg ->
                                    result.add(FeedListItem.SingleMessageCard(subMsg, isSubItem = true))
                                }
                            }
                        }
                    }
                } else {
                    dayItems.forEach { item ->
                        result.add(FeedListItem.SingleMessageCard(item.msg, isSubItem = false))
                    }
                }
            }

            return result
        }
}

class MailViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = StorageRepository(application)
    private val engine = MailEngine()
    private val logoDiskDir = File(application.cacheDir, "brand_logos").apply { mkdirs() }
    private val logoMemoryCache = ConcurrentHashMap<String, Bitmap>()
    private val pendingLogoDomains = ConcurrentHashMap.newKeySet<String>()
    private var periodicSyncJob: Job? = null

    private val _uiState = MutableStateFlow(
        MailUiState(
            accounts = storage.loadAccounts(),
            customization = storage.loadCustomization()
        )
    )
    val uiState: StateFlow<MailUiState> = _uiState.asStateFlow()

    init {
        refreshMonetColors()
        loadOnlineWallpaperIfNeeded()
        val initialAcc = _uiState.value.activeAccount
        if (initialAcc != null) {
            val cached = storage.loadCachedMessages(initialAcc.id, MailFolder.INBOX)
            if (cached.isNotEmpty()) {
                _uiState.update { it.copy(messages = cached) }
                prefetchBrandLogos(cached)
            }
            refreshInbox(silentIfCached = cached.isNotEmpty())
        }
        restartAutoSyncTimer()
    }

    fun onAppResumed() {
        refreshMonetColors()
        if (_uiState.value.activeAccount != null) {
            refreshInbox(silentIfCached = _uiState.value.messages.isNotEmpty())
        }
        restartAutoSyncTimer()
    }

    private fun restartAutoSyncTimer() {
        periodicSyncJob?.cancel()
        val minutes = _uiState.value.customization.syncFrequency.intervalMinutes
        if (minutes <= 0) return
        periodicSyncJob = viewModelScope.launch {
            while (isActive) {
                delay(minutes * 60_000L)
                if (_uiState.value.activeAccount != null && !_uiState.value.isLoading) {
                    refreshInbox(silentIfCached = true)
                }
            }
        }
    }

    fun refreshMonetColors() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching {
                val wm = WallpaperManager.getInstance(getApplication())
                val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                if (colors != null) {
                    val primary = colors.primaryColor.toArgb().toLong() and 0xFFFFFFFFL
                    val secondary = (colors.secondaryColor ?: colors.primaryColor).toArgb().toLong() and 0xFFFFFFFFL
                    _uiState.update {
                        it.copy(
                            monetPrimaryHex = primary,
                            monetBackgroundHex = secondary
                        )
                    }
                }
            }
        }
    }

    private fun loadOnlineWallpaperIfNeeded() {
        val cfg = _uiState.value.customization
        if (cfg.backgroundMode != BackgroundMode.ONLINE_IMAGE || cfg.onlineWallpaperUrl.isBlank()) return
        val urlStr = cfg.onlineWallpaperUrl.trim()
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = downloadOrLoadCachedBitmap(urlStr, "wallpaper_${urlStr.hashCode()}.jpg")
            if (bmp != null) {
                _uiState.update { it.copy(onlineWallpaperBitmap = bmp) }
            }
        }
    }

    private fun prefetchBrandLogos(messages: List<EmailMessage>) {
        val domains = messages.map { it.senderDomain }
            .filter { it.isNotBlank() && !isGenericFreeMailDomain(it) }
            .distinct()
            .take(18)

        for (domain in domains) {
            if (logoMemoryCache.containsKey(domain) || !pendingLogoDomains.add(domain)) continue
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val bmp = downloadOrLoadCachedBitmap(
                        "https://logo.clearbit.com/$domain",
                        "logo_${domain}.png"
                    ) ?: downloadOrLoadCachedBitmap(
                        "https://www.google.com/s2/favicons?domain=$domain&sz=128",
                        "fav_${domain}.png"
                    )
                    if (bmp != null) {
                        logoMemoryCache[domain] = bmp
                        _uiState.update { it.copy(brandLogos = logoMemoryCache.toMap()) }
                    }
                } finally {
                    pendingLogoDomains.remove(domain)
                }
            }
        }
    }

    private fun isGenericFreeMailDomain(domain: String): Boolean {
        return domain in setOf(
            "gmail.com", "googlemail.com", "outlook.com", "hotmail.com", "hotmail.co.uk",
            "live.com", "icloud.com", "me.com", "yahoo.com", "yahoo.co.uk", "aol.com"
        )
    }

    private fun downloadOrLoadCachedBitmap(urlString: String, fileName: String): Bitmap? {
        return runCatching {
            val diskFile = File(logoDiskDir, fileName)
            if (diskFile.exists() && diskFile.length() > 100) {
                BitmapFactory.decodeFile(diskFile.absolutePath)?.let { return it }
            }
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 6000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "GlassMail-Android/1.0")
            }
            if (conn.responseCode in 200..299) {
                val bytes = conn.inputStream.use { it.readBytes() }
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (decoded != null) {
                    diskFile.writeBytes(bytes)
                    return decoded
                }
            }
            null
        }.getOrNull()
    }

    fun refreshInbox(silentIfCached: Boolean = false) {
        val account = _uiState.value.activeAccount ?: return
        val folder = _uiState.value.currentFolder
        val autoFilter = _uiState.value.customization.autoFilterSpam

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !silentIfCached && it.messages.isEmpty(),
                    isBackgroundSyncing = true,
                    errorBanner = null
                )
            }
            val result = engine.fetchMessages(account, folder, limit = 25)
            result.fold(
                onSuccess = { (list, hasMore) ->
                    storage.saveCachedMessages(account.id, folder, list)
                    prefetchBrandLogos(list)

                    if (folder == MailFolder.INBOX && autoFilter) {
                        val detectedSpam = list.filter { it.isAutoFlaggedSpam }
                        val cleanInbox = list.filterNot { it.isAutoFlaggedSpam }
                        _uiState.update {
                            it.copy(
                                messages = cleanInbox,
                                autoSortedSpam = detectedSpam,
                                hasMoreHistory = hasMore,
                                isLoading = false,
                                isBackgroundSyncing = false,
                                statusToast = if (detectedSpam.isNotEmpty()) {
                                    "Auto-sorted ${detectedSpam.size} spam email${if (detectedSpam.size > 1) "s" else ""}"
                                } else it.statusToast
                            )
                        }
                        detectedSpam.forEach { spamMsg ->
                            launch { engine.applyMessageAction(account, spamMsg, SwipeAction.SPAM) }
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                messages = list,
                                hasMoreHistory = hasMore,
                                isLoading = false,
                                isBackgroundSyncing = false
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isBackgroundSyncing = false,
                            errorBanner = err.localizedMessage ?: "Failed to sync ${folder.label}"
                        )
                    }
                }
            )
        }
    }

    fun loadMoreHistory() {
        val state = _uiState.value
        val account = state.activeAccount ?: return
        if (state.isLoadingMore || !state.hasMoreHistory) return
        val oldestMsgNum = state.messages.minOfOrNull { it.messageNumber } ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val result = engine.fetchMessages(
                account = account,
                targetFolder = state.currentFolder,
                limit = 25,
                olderThanMessageNumber = oldestMsgNum
            )
            result.fold(
                onSuccess = { (olderList, hasMore) ->
                    val merged = (_uiState.value.messages + olderList).distinctBy { it.uid }
                    storage.saveCachedMessages(account.id, state.currentFolder, merged)
                    prefetchBrandLogos(olderList)
                    _uiState.update {
                        it.copy(
                            messages = merged,
                            hasMoreHistory = hasMore,
                            isLoadingMore = false
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
            )
        }
    }

    fun selectFolder(folder: MailFolder) {
        val account = _uiState.value.activeAccount
        val cached = if (account != null) storage.loadCachedMessages(account.id, folder) else emptyList()
        _uiState.update {
            it.copy(
                currentFolder = folder,
                currentSubBox = InboxSubBox.ALL,
                selectedMessage = null,
                messages = cached,
                errorBanner = null
            )
        }
        if (cached.isNotEmpty()) prefetchBrandLogos(cached)
        refreshInbox(silentIfCached = cached.isNotEmpty())
    }

    fun selectSubBox(subBox: InboxSubBox) {
        val account = _uiState.value.activeAccount
        val cached = if (account != null && _uiState.value.currentFolder != MailFolder.INBOX) {
            storage.loadCachedMessages(account.id, MailFolder.INBOX)
        } else {
            _uiState.value.messages
        }
        _uiState.update {
            it.copy(
                currentFolder = MailFolder.INBOX,
                currentSubBox = subBox,
                selectedMessage = null,
                messages = cached,
                statusToast = if (subBox != InboxSubBox.ALL) "Box: ${subBox.label}" else null
            )
        }
        if (_uiState.value.currentFolder != MailFolder.INBOX) {
            refreshInbox(silentIfCached = cached.isNotEmpty())
        }
    }

    fun setFilter(filter: InboxFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun togglePeriodCollapse(periodKey: String) {
        _uiState.update { state ->
            val next = if (state.collapsedPeriods.contains(periodKey)) {
                state.collapsedPeriods - periodKey
            } else {
                state.collapsedPeriods + periodKey
            }
            state.copy(collapsedPeriods = next)
        }
    }

    fun toggleBundleExpand(bundleKey: String) {
        _uiState.update { state ->
            val next = if (state.expandedBundles.contains(bundleKey)) {
                state.expandedBundles - bundleKey
            } else {
                state.expandedBundles + bundleKey
            }
            state.copy(expandedBundles = next)
        }
    }

    fun switchAccount(index: Int) {
        val size = _uiState.value.accounts.size
        if (size == 0) return
        val wrapped = ((index % size) + size) % size
        engine.closePool()
        val nextAcc = _uiState.value.accounts[wrapped]
        val cached = storage.loadCachedMessages(nextAcc.id, MailFolder.INBOX)
        _uiState.update {
            it.copy(
                activeAccountIndex = wrapped,
                currentFolder = MailFolder.INBOX,
                currentSubBox = InboxSubBox.ALL,
                showAccountModal = false,
                selectedMessage = null,
                messages = cached,
                autoSortedSpam = emptyList()
            )
        }
        if (cached.isNotEmpty()) prefetchBrandLogos(cached)
        refreshInbox(silentIfCached = cached.isNotEmpty())
    }

    fun cycleAccount(delta: Int) {
        val size = _uiState.value.accounts.size
        if (size <= 1) return
        switchAccount(_uiState.value.activeAccountIndex + delta)
    }

    fun updateActiveAccountName(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val idx = _uiState.value.activeAccountIndex
        val updated = _uiState.value.accounts.mapIndexed { index, acc ->
            if (index == idx) acc.copy(displayName = trimmed) else acc
        }
        storage.saveAccounts(updated)
        _uiState.update { it.copy(accounts = updated, statusToast = "Display name updated") }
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
                            statusToast = "Connected ${account.displayName}"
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
        engine.closePool()
        _uiState.update {
            it.copy(
                accounts = updated,
                activeAccountIndex = 0,
                messages = emptyList(),
                autoSortedSpam = emptyList()
            )
        }
        if (updated.isNotEmpty()) refreshInbox()
    }

    fun triggerSwipeAction(message: EmailMessage, action: SwipeAction) {
        if (action == SwipeAction.NONE) return
        val account = _uiState.value.activeAccount ?: return
        _uiState.update { state ->
            val updatedList = when (action) {
                SwipeAction.NONE -> state.messages
                SwipeAction.TOGGLE_READ -> state.messages.map {
                    if (it.uid == message.uid) it.copy(isRead = !it.isRead) else it
                }
                SwipeAction.STAR -> state.messages.map {
                    if (it.uid == message.uid) it.copy(isStarred = !it.isStarred) else it
                }
                SwipeAction.ARCHIVE, SwipeAction.DELETE, SwipeAction.SPAM ->
                    state.messages.filterNot { it.uid == message.uid }
            }
            storage.saveCachedMessages(account.id, state.currentFolder, updatedList)
            state.copy(
                messages = updatedList,
                autoSortedSpam = state.autoSortedSpam.filterNot { it.uid == message.uid },
                statusToast = action.label
            )
        }

        viewModelScope.launch {
            engine.applyMessageAction(account, message, action)
        }
    }

    fun openMessage(message: EmailMessage) {
        val account = _uiState.value.activeAccount
        _uiState.update {
            it.copy(
                selectedMessage = message,
                isLoadingBody = !message.isBodyLoaded
            )
        }

        if (!message.isRead && account != null) {
            _uiState.update { state ->
                val updated = state.messages.map {
                    if (it.uid == message.uid) it.copy(isRead = true) else it
                }
                storage.saveCachedMessages(account.id, state.currentFolder, updated)
                state.copy(messages = updated)
            }
            viewModelScope.launch {
                engine.applyMessageAction(account, message, SwipeAction.TOGGLE_READ)
            }
        }

        if (!message.isBodyLoaded && account != null) {
            viewModelScope.launch {
                val res = engine.fetchFullBody(account, message)
                res.onSuccess { fullText ->
                    _uiState.update { state ->
                        val updatedMsg = message.copy(bodyText = fullText, isBodyLoaded = true)
                        val updatedList = state.messages.map {
                            if (it.uid == message.uid) updatedMsg else it
                        }
                        storage.saveCachedMessages(account.id, state.currentFolder, updatedList)
                        state.copy(
                            selectedMessage = if (state.selectedMessage?.uid == message.uid) updatedMsg else state.selectedMessage,
                            messages = updatedList,
                            isLoadingBody = false
                        )
                    }
                }.onFailure {
                    _uiState.update { it.copy(isLoadingBody = false) }
                }
            }
        }
    }

    fun closeMessage() = _uiState.update { it.copy(selectedMessage = null, isLoadingBody = false) }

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
        val prev = _uiState.value.customization
        val updated = transform(prev)
        storage.saveCustomization(updated)
        _uiState.update { it.copy(customization = updated) }
        if (prev.syncFrequency != updated.syncFrequency) {
            restartAutoSyncTimer()
        }
        if (updated.backgroundMode == BackgroundMode.MONET) {
            refreshMonetColors()
        }
        if (updated.backgroundMode == BackgroundMode.ONLINE_IMAGE &&
            (prev.backgroundMode != BackgroundMode.ONLINE_IMAGE || prev.onlineWallpaperUrl != updated.onlineWallpaperUrl)
        ) {
            loadOnlineWallpaperIfNeeded()
        }
    }
}
