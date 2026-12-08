package com.nuviomail.app

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

class MailViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StorageRepository(application.applicationContext)
    private val mailEngine = MailEngine(repository)

    private val _uiState = MutableStateFlow(MailUiState())
    val uiState: StateFlow<MailUiState> = _uiState.asStateFlow()

    private val pageSize = 25

    init {
        bootstrapFromOfflineStorage()
    }

    private fun bootstrapFromOfflineStorage() {
        runCatching {
            val config = repository.loadConfig()
            val accounts = repository.loadAccounts()
            val activeId = repository.getActiveAccountId()
            val activeAccount = accounts.firstOrNull { it.id == activeId } ?: accounts.firstOrNull()

            if (activeAccount != null) {
                val (cachedMsgs, totalCount) = repository.loadCachedMessages(activeAccount.id, MailFolder.INBOX)
                val processed = applyCategoryRules(cachedMsgs, config)
                _uiState.update {
                    it.copy(
                        config = config,
                        accounts = accounts,
                        activeAccount = activeAccount,
                        messages = processed,
                        catchUpMessages = buildCatchUpList(processed),
                        currentImapOffset = processed.size,
                        hasMoreOlderEmails = totalCount > processed.size
                    )
                }
                refreshCurrentFolder(silent = true)
            } else {
                _uiState.update {
                    it.copy(
                        config = config,
                        accounts = emptyList(),
                        activeAccount = null
                    )
                }
            }
        }
    }

    fun removeSolidBackgroundSmart(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 4 || h < 4) return source

        val argbBitmap = source.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(w * h)
        argbBitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val sampleCoords = listOf(
            0 to 0, (w - 1) to 0, 0 to (h - 1), (w - 1) to (h - 1),
            (w / 2) to 0, (w / 2) to (h - 1), 0 to (h / 2), (w - 1) to (h / 2)
        )

        val opaqueSamples = sampleCoords.mapNotNull { (x, y) ->
            val c = pixels[y * w + x]
            if (Color.alpha(c) > 220) c else null
        }
        if (opaqueSamples.size < 5) return argbBitmap

        val refColor = opaqueSamples.maxByOrNull { candidate ->
            opaqueSamples.count { colorDistance(candidate, it) < 22f }
        } ?: return argbBitmap

        val matchingCorners = opaqueSamples.count { colorDistance(refColor, it) < 28f }
        if (matchingCorners < 5) {
            return argbBitmap
        }

        val visited = BooleanArray(w * h)
        val removed = BooleanArray(w * h)
        val queue = ArrayDeque<Int>()
        val fillThreshold = 36f

        fun enqueueIfMatches(x: Int, y: Int) {
            if (x !in 0 until w || y !in 0 until h) return
            val idx = y * w + x
            if (visited[idx]) return
            visited[idx] = true
            val px = pixels[idx]
            if (Color.alpha(px) == 0 || colorDistance(refColor, px) <= fillThreshold) {
                removed[idx] = true
                pixels[idx] = Color.TRANSPARENT
                queue.add(idx)
            }
        }

        for (x in 0 until w) {
            enqueueIfMatches(x, 0)
            enqueueIfMatches(x, h - 1)
        }
        for (y in 0 until h) {
            enqueueIfMatches(0, y)
            enqueueIfMatches(w - 1, y)
        }

        val dx = intArrayOf(-1, 1, 0, 0)
        val dy = intArrayOf(0, 0, -1, 1)

        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            val cx = curr % w
            val cy = curr / w
            for (dir in 0 until 4) {
                enqueueIfMatches(cx + dx[dir], cy + dy[dir])
            }
        }

        val featherMaxDist = 68f
        for (y in 1 until (h - 1)) {
            for (x in 1 until (w - 1)) {
                val idx = y * w + x
                if (removed[idx]) continue
                val touchesRemoved = removed[idx - 1] || removed[idx + 1] || removed[idx - w] || removed[idx + w]
                if (touchesRemoved) {
                    val px = pixels[idx]
                    val dist = colorDistance(refColor, px)
                    if (dist < featherMaxDist) {
                        val factor = ((dist - fillThreshold) / (featherMaxDist - fillThreshold)).coerceIn(0.15f, 1f)
                        val newAlpha = (Color.alpha(px) * factor).toInt().coerceIn(0, 255)
                        pixels[idx] = Color.argb(newAlpha, Color.red(px), Color.green(px), Color.blue(px))
                    }
                }
            }
        }

        argbBitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        return argbBitmap
    }

    fun extractVibrantBrandColor(bitmap: Bitmap): String {
        val w = bitmap.width
        val h = bitmap.height
        val hsv = FloatArray(3)
        var bestScore = -1f
        var bestColor = Color.parseColor("#38BDF8")

        val stepX = max(1, w / 32)
        val stepY = max(1, h / 32)

        for (y in 0 until h step stepY) {
            for (x in 0 until w step stepX) {
                val px = bitmap.getPixel(x, y)
                if (Color.alpha(px) < 180) continue
                Color.colorToHSV(px, hsv)
                val saturation = hsv[1]
                val value = hsv[2]
                if (value < 0.18f || (saturation < 0.15f && value > 0.85f)) continue
                val score = saturation * 1.4f + (1f - abs(value - 0.65f))
                if (score > bestScore) {
                    bestScore = score
                    bestColor = px
                }
            }
        }
        return String.format("#%06X", 0xFFFFFF and bestColor)
    }

    private fun colorDistance(c1: Int, c2: Int): Float {
        val dr = (Color.red(c1) - Color.red(c2)).toFloat()
        val dg = (Color.green(c1) - Color.green(c2)).toFloat()
        val db = (Color.blue(c1) - Color.blue(c2)).toFloat()
        return sqrt(dr * dr + dg * dg + db * db)
    }

    private suspend fun fetchAndCacheBrandLogos(messages: List<EmailMessage>): List<EmailMessage> =
        withContext(Dispatchers.IO) {
            val updated = messages.toMutableList()
            val domainsToFetch = messages
                .map { it.senderDomain }
                .filter { it.isNotBlank() && it !in setOf("gmail.com", "outlook.com", "hotmail.com", "yahoo.com", "icloud.com") }
                .distinct()

            for (domain in domainsToFetch) {
                var cached = repository.getCachedBrandLogo(domain)
                if (cached == null) {
                    val downloaded = downloadFaviconBitmap(domain)
                    if (downloaded != null) {
                        val cleaned = removeSolidBackgroundSmart(downloaded)
                        val vibrantHex = extractVibrantBrandColor(cleaned)
                        cached = repository.saveProcessedBrandLogo(domain, cleaned, vibrantHex)
                    }
                }
                if (cached != null) {
                    for (i in updated.indices) {
                        if (updated[i].senderDomain == domain) {
                            updated[i] = updated[i].copy(
                                brandColorHex = cached.vibrantColorHex,
                                logoLocalPath = cached.localPngPath
                            )
                        }
                    }
                }
            }
            updated
        }

    private fun downloadFaviconBitmap(domain: String): Bitmap? {
        val urls = listOf(
            "https://logo.clearbit.com/$domain?size=128",
            "https://www.google.com/s2/favicons?domain=$domain&sz=128"
        )
        for (u in urls) {
            val bmp = runCatching {
                val conn = (URL(u).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val stream = conn.inputStream
                val decoded = BitmapFactory.decodeStream(stream)
                conn.disconnect()
                decoded
            }.getOrNull()
            if (bmp != null && bmp.width >= 16 && bmp.height >= 16) return bmp
        }
        return null
    }

    fun buildRenderableHtml(message: EmailMessage): String {
        var html = message.htmlBody ?: "<pre style='white-space:pre-wrap;font-family:sans-serif;'>${
            message.plainBody.replace("<", "&lt;").replace(">", "&gt;")
        }</pre>"

        for (inline in message.inlineImages) {
            val dataUri = "data:${inline.mimeType};base64,${inline.base64Data}"
            html = html.replace("cid:${inline.contentId}", dataUri, ignoreCase = true)
        }

        val wrapperCss = """
            <style>
                html, body {
                    margin: 0;
                    padding: 12px;
                    font-family: -apple-system, Roboto, sans-serif;
                    font-size: 15px;
                    line-height: 1.5;
                    color: #F8FAFC;
                    background-color: transparent !important;
                    word-wrap: break-word;
                    overflow-x: hidden;
                }
                img {
                    max-width: 100% !important;
                    height: auto !important;
                    border-radius: 8px;
                }
                table {
                    max-width: 100% !important;
                    border-collapse: collapse;
                }
                a {
                    color: #38BDF8;
                }
            </style>
        """.trimIndent()

        return if (html.contains("<head>", ignoreCase = true)) {
            html.replaceFirst(Regex("<head>", RegexOption.IGNORE_CASE), "<head>$wrapperCss")
        } else {
            "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width, initial-scale=1.0'>$wrapperCss</head><body>$html</body></html>"
        }
    }

    fun refreshCurrentFolder(silent: Boolean = false) {
        val account = _uiState.value.activeAccount ?: return
        val folder = _uiState.value.activeFolder
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isRefreshing = true, statusBannerMessage = null) }
            }
            val result = runCatching {
                mailEngine.fetchFolderMessages(account, folder, offset = 0, pageSize = pageSize)
            }
            result.onSuccess { batch ->
                val withLogos = fetchAndCacheBrandLogos(batch.messages)
                val finalMessages = applyCategoryRules(withLogos, _uiState.value.config)
                repository.saveCachedMessages(account.id, folder, finalMessages, batch.totalRemoteCount)
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        isOfflineMode = false,
                        messages = finalMessages,
                        catchUpMessages = buildCatchUpList(finalMessages),
                        currentImapOffset = finalMessages.size,
                        hasMoreOlderEmails = batch.hasMoreOlder
                    )
                }
                if (!silent) playGlassSound(GlassSoundType.REFRESH_DONE)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        isOfflineMode = true,
                        statusBannerMessage = "Offline mode: showing cached mail (${err.localizedMessage ?: "No connection"})"
                    )
                }
            }
        }
    }

    fun loadOlderEmails() {
        val state = _uiState.value
        val account = state.activeAccount ?: return
        if (state.isLoadingOlder || !state.hasMoreOlderEmails) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOlder = true) }
            val result = runCatching {
                mailEngine.fetchFolderMessages(
                    account = account,
                    folderType = state.activeFolder,
                    offset = state.currentImapOffset,
                    pageSize = pageSize
                )
            }
            result.onSuccess { batch ->
                val withLogos = fetchAndCacheBrandLogos(batch.messages)
                val merged = (state.messages + applyCategoryRules(withLogos, state.config))
                    .distinctBy { it.uid }
                repository.saveCachedMessages(account.id, state.activeFolder, merged, batch.totalRemoteCount)
                _uiState.update {
                    it.copy(
                        isLoadingOlder = false,
                        messages = merged,
                        catchUpMessages = buildCatchUpList(merged),
                        currentImapOffset = merged.size,
                        hasMoreOlderEmails = batch.hasMoreOlder
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoadingOlder = false,
                        statusBannerMessage = "Could not load older emails"
                    )
                }
            }
        }
    }

    fun cycleAccount(direction: Int) {
        val accounts = _uiState.value.accounts
        if (accounts.size <= 1) return
        val currentIdx = accounts.indexOfFirst { it.id == _uiState.value.activeAccount?.id }.coerceAtLeast(0)
        val nextIdx = (currentIdx + direction + accounts.size) % accounts.size
        selectAccount(accounts[nextIdx])
        triggerHapticTick(0.8f)
        playGlassSound(GlassSoundType.SWITCH_TICK)
    }

    fun selectAccount(account: MailAccount) {
        runCatching { repository.setActiveAccountId(account.id) }
        val folder = _uiState.value.activeFolder
        val (cached, total) = runCatching {
            repository.loadCachedMessages(account.id, folder)
        }.getOrDefault(emptyList<EmailMessage>() to 0)
        val processed = applyCategoryRules(cached, _uiState.value.config)
        _uiState.update {
            it.copy(
                activeAccount = account,
                messages = processed,
                catchUpMessages = buildCatchUpList(processed),
                currentImapOffset = processed.size,
                hasMoreOlderEmails = total > processed.size,
                selectedMessage = null
            )
        }
        refreshCurrentFolder(silent = true)
    }

    fun addOrUpdateAccount(account: MailAccount) {
        viewModelScope.launch {
            runCatching {
                val current = _uiState.value.accounts.toMutableList()
                val existingIdx = current.indexOfFirst {
                    it.id == account.id || it.email.equals(account.email, ignoreCase = true)
                }
                if (existingIdx >= 0) {
                    current[existingIdx] = account
                } else {
                    current.add(account)
                }
                withContext(Dispatchers.IO) {
                    repository.saveAccounts(current)
                    repository.setActiveAccountId(account.id)
                }
                _uiState.update {
                    it.copy(
                        accounts = current,
                        activeAccount = account,
                        isStudioOpen = false,
                        statusBannerMessage = "Connected ${account.email}"
                    )
                }
                refreshCurrentFolder(silent = false)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusBannerMessage = "Account save failed: ${err.localizedMessage ?: "Error"}")
                }
            }
        }
    }

    fun selectFolder(folder: MailFolder) {
        val account = _uiState.value.activeAccount ?: return
        val (cached, total) = repository.loadCachedMessages(account.id, folder)
        val processed = applyCategoryRules(cached, _uiState.value.config)
        _uiState.update {
            it.copy(
                activeFolder = folder,
                messages = processed,
                catchUpMessages = buildCatchUpList(processed),
                currentImapOffset = processed.size,
                hasMoreOlderEmails = total > processed.size,
                selectedMessage = null
            )
        }
        triggerHapticTick(0.5f)
        refreshCurrentFolder(silent = true)
    }

    fun setActiveFilter(filter: FilterChipType) {
        _uiState.update { it.copy(activeFilter = filter) }
        triggerHapticTick(0.4f)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleSearchExpanded(expanded: Boolean? = null) {
        _uiState.update {
            val next = expanded ?: !it.isSearchExpanded
            it.copy(isSearchExpanded = next, searchQuery = if (!next) "" else it.searchQuery)
        }
    }

    fun openMessage(message: EmailMessage) {
        val updatedList = _uiState.value.messages.map {
            if (it.uid == message.uid) it.copy(isRead = true) else it
        }
        _uiState.update {
            it.copy(
                selectedMessage = message.copy(isRead = true),
                showPlainTextInReader = false,
                messages = updatedList,
                catchUpMessages = buildCatchUpList(updatedList)
            )
        }
    }

    fun closeReader() {
        _uiState.update { it.copy(selectedMessage = null) }
    }

    fun togglePlainTextReader() {
        _uiState.update { it.copy(showPlainTextInReader = !it.showPlainTextInReader) }
        triggerHapticTick(0.45f)
    }

    fun toggleStar(message: EmailMessage) {
        val account = _uiState.value.activeAccount ?: return
        val nextStar = !message.isStarred
        val updated = _uiState.value.messages.map {
            if (it.uid == message.uid) it.copy(isStarred = nextStar) else it
        }
        _uiState.update {
            it.copy(
                messages = updated,
                selectedMessage = it.selectedMessage?.takeIf { sel -> sel.uid == message.uid }?.copy(isStarred = nextStar)
            )
        }
        triggerHapticTick(0.6f)
        viewModelScope.launch {
            mailEngine.setMessageStarred(account, _uiState.value.activeFolder, message.uid, nextStar)
        }
    }

    fun markNotSpam(message: EmailMessage) {
        repository.addNotSpamSender(message.senderEmail)
        val updated = _uiState.value.messages.map {
            if (it.senderEmail.equals(message.senderEmail, ignoreCase = true)) {
                it.copy(isSuspectedSpam = false, spamScore = 0, spamReasons = emptyList())
            } else it
        }
        _uiState.update {
            it.copy(
                messages = updated,
                selectedMessage = it.selectedMessage?.copy(isSuspectedSpam = false, spamScore = 0, spamReasons = emptyList()),
                statusBannerMessage = "Marked ${message.senderName} as Not Spam"
            )
        }
        triggerHapticTick(0.7f)
    }

    fun unsubscribeFromMessage(message: EmailMessage, onLaunchMailto: (String) -> Unit) {
        triggerHapticTick(0.7f)
        if (!message.unsubscribeUrl.isNullOrBlank()) {
            viewModelScope.launch {
                val ok = mailEngine.triggerOneClickUnsubscribe(message)
                _uiState.update {
                    it.copy(
                        statusBannerMessage = if (ok) {
                            "Unsubscribed from ${message.senderName}"
                        } else {
                            "Opened unsubscribe request for ${message.senderName}"
                        }
                    )
                }
            }
        } else if (!message.unsubscribeMailto.isNullOrBlank()) {
            onLaunchMailto(message.unsubscribeMailto)
        }
    }

    fun copyKeyInfoToClipboard(info: ExtractedKeyInfo) {
        runCatching {
            val ctx = getApplication<Application>()
            val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(info.label, info.value))
            triggerHapticTick(0.65f)
            playGlassSound(GlassSoundType.COPY_CHIME)
            _uiState.update { it.copy(statusBannerMessage = "Copied ${info.label}: ${info.value}") }
        }
    }

    fun sendEmail(to: String, subject: String, body: String) {
        val account = _uiState.value.activeAccount ?: return
        viewModelScope.launch {
            val res = mailEngine.sendEmail(account, to, subject, body)
            res.onSuccess {
                playGlassSound(GlassSoundType.SEND_WHOOSH)
                triggerHapticTick(0.9f)
                _uiState.update {
                    it.copy(
                        isComposerOpen = false,
                        replyTarget = null,
                        statusBannerMessage = "Sent to $to"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusBannerMessage = "Send failed: ${err.localizedMessage}")
                }
            }
        }
    }

    fun openStudio(initialTab: Int = 0) {
        _uiState.update { it.copy(isStudioOpen = true, studioInitialTab = initialTab) }
        triggerHapticTick(0.5f)
    }

    fun closeStudio() {
        _uiState.update { it.copy(isStudioOpen = false) }
    }

    fun openComposer(replyTo: EmailMessage? = null) {
        _uiState.update { it.copy(isComposerOpen = true, replyTarget = replyTo) }
    }

    fun closeComposer() {
        _uiState.update { it.copy(isComposerOpen = false, replyTarget = null) }
    }

    fun updateConfig(transform: (LiquidGlassConfig) -> LiquidGlassConfig) {
        val updatedConfig = transform(_uiState.value.config)
        repository.saveConfig(updatedConfig)
        _uiState.update {
            it.copy(
                config = updatedConfig,
                messages = applyCategoryRules(it.messages, updatedConfig)
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun loadCachedLogoBitmap(path: String?): Bitmap? = repository.loadLogoBitmap(path)

    fun getFilteredMessages(): List<EmailMessage> {
        val state = _uiState.value
        val q = state.searchQuery.trim().lowercase()
        return state.messages.filter { msg ->
            val matchesFolder = when (state.activeFolder) {
                MailFolder.STARRED -> msg.isStarred
                MailFolder.CATCH_UP -> !msg.isRead || msg.keyInfoList.isNotEmpty()
                else -> true
            }
            val matchesChip = when (state.activeFilter) {
                FilterChipType.ALL -> true
                FilterChipType.UNREAD -> !msg.isRead
                FilterChipType.STARRED -> msg.isStarred
                FilterChipType.VERIFICATION -> msg.keyInfoList.any { it.type == KeyInfoType.VERIFICATION_CODE }
                FilterChipType.PARCELS -> msg.keyInfoList.any { it.type == KeyInfoType.PARCEL_TRACKING }
                FilterChipType.PAYMENTS -> msg.keyInfoList.any { it.type == KeyInfoType.PAYMENT_AMOUNT }
                FilterChipType.BOOKINGS -> msg.keyInfoList.any { it.type == KeyInfoType.BOOKING }
                FilterChipType.ATTACHMENTS -> msg.attachments.isNotEmpty()
            }
            val matchesQuery = q.isEmpty() ||
                msg.subject.lowercase().contains(q) ||
                msg.senderName.lowercase().contains(q) ||
                msg.senderEmail.lowercase().contains(q) ||
                msg.snippet.lowercase().contains(q)
            matchesFolder && matchesChip && matchesQuery
        }
    }

    private fun buildCatchUpList(messages: List<EmailMessage>): List<EmailMessage> =
        messages.filter { !it.isRead || it.keyInfoList.isNotEmpty() }.take(8)

    private fun applyCategoryRules(messages: List<EmailMessage>, config: LiquidGlassConfig): List<EmailMessage> {
        val activeRules = config.categoryRules.filter { it.enabled && it.senderOrKeywordPattern.isNotBlank() }
        if (activeRules.isEmpty()) return messages
        return messages.map { msg ->
            val matchedRule = activeRules.firstOrNull { rule ->
                val pat = rule.senderOrKeywordPattern.lowercase()
                msg.senderEmail.lowercase().contains(pat) ||
                    msg.senderName.lowercase().contains(pat) ||
                    msg.subject.lowercase().contains(pat)
            }
            if (matchedRule != null) msg.copy(folder = matchedRule.targetFolder) else msg
        }
    }

    enum class GlassSoundType {
        PULL_TICK,
        REFRESH_DONE,
        SWITCH_TICK,
        COPY_CHIME,
        SEND_WHOOSH
    }

    fun triggerHapticTick(multiplier: Float = 1f) {
        runCatching {
            val intensity = (_uiState.value.config.vibrationIntensity * multiplier).coerceIn(0f, 1f)
            if (intensity <= 0.02f) return
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            val amplitude = (intensity * 255).toInt().coerceIn(1, 255)
            val durationMs = (12 + intensity * 18).toLong()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }

    fun playGlassSound(type: GlassSoundType) {
        if (!_uiState.value.config.soundEffectsEnabled) return
        runCatching {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            val tone = when (type) {
                GlassSoundType.PULL_TICK -> ToneGenerator.TONE_PROP_BEEP
                GlassSoundType.REFRESH_DONE -> ToneGenerator.TONE_PROP_ACK
                GlassSoundType.SWITCH_TICK -> ToneGenerator.TONE_PROP_BEEP2
                GlassSoundType.COPY_CHIME -> ToneGenerator.TONE_PROP_ACK
                GlassSoundType.SEND_WHOOSH -> ToneGenerator.TONE_PROP_PROMPT
            }
            toneGen.startTone(tone, 55)
        }
    }
}
