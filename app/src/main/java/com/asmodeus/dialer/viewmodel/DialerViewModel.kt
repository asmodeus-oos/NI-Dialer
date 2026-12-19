package com.asmodeus.dialer.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.CallLog
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asmodeus.dialer.data.CallLogEntry
import com.asmodeus.dialer.data.ContactAccount
import com.asmodeus.dialer.data.ContactChannels
import com.asmodeus.dialer.data.ContactEditableDetails
import com.asmodeus.dialer.data.ContactEntry
import com.asmodeus.dialer.data.ContactsSnapshotCache
import com.asmodeus.dialer.data.DialerFeatureFlags
import com.asmodeus.dialer.data.DialerRepository
import com.asmodeus.dialer.data.FeatureFlagStore
import com.asmodeus.dialer.data.LabeledPhone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class RecentsFilter { ALL, MISSED }

@Immutable
data class DialerUiState(
    val callLogs: List<CallLogEntry> = emptyList(),
    val filteredLogs: List<CallLogEntry> = emptyList(),
    val contacts: List<ContactEntry> = emptyList(),
    val filteredContacts: List<ContactEntry> = emptyList(),
    val favorites: List<ContactEntry> = emptyList(),
    val t9Matches: List<ContactEntry> = emptyList(),
    val accounts: List<ContactAccount> = emptyList(),
    val recentsFilter: RecentsFilter = RecentsFilter.ALL,
    val contactQuery: String = "",
    val dialpadDigits: String = "",
    val selectedContact: ContactEntry? = null,
    val selectedContactChannels: ContactChannels = ContactChannels(),
    val selectedContactLogs: List<CallLogEntry> = emptyList(),
    val editingContact: ContactEditableDetails? = null,
    val syncStatusMessage: String? = null,
    val themeMode: String = "dark",
    val accentHex: String = "#FF5500",
    val monetEnabled: Boolean = false,
    val fontMode: String = "geist",
    val customFontPath: String? = null,
    val customFontName: String = "None",
    val fontScale: Float = 1.0f,
    val showNavLabels: Boolean = true,
    val liquidGlassMode: String = "full",
    val recFilterMode: String = "all",
    val recUnknownCallers: Boolean = true,
    val recSelectedNumbers: Set<String> = emptySet(),
    val vibrationStrength: Int = 2,
    val soundsEnabled: Boolean = true,
    val dialpadTonesEnabled: Boolean = true,
    val missedCallNotifEnabled: Boolean = true,
    val ongoingCallNotifEnabled: Boolean = true,
    val blockedNumbers: Set<String> = emptySet(),
    val simCount: Int = 1,
    val activeSimIndex: Int = 0,
    val featureFlags: DialerFeatureFlags = DialerFeatureFlags(),
    val isLoading: Boolean = false,
)

@OptIn(FlowPreview::class)
class DialerViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = DialerRepository(app)
    private val flagStore = FeatureFlagStore(app)
    private var lastRefreshMs = 0L

    // ZERO synchronous IPC or ContentResolver queries on the Main Thread in init!
    private val _uiState = MutableStateFlow(
        DialerUiState(
            themeMode = repo.getThemeMode(),
            accentHex = repo.getAccentHex(),
            monetEnabled = repo.isMonetEnabled(),
            fontMode = repo.getFontMode(),
            customFontPath = repo.getCustomFontPath(),
            customFontName = repo.getCustomFontName(),
            fontScale = repo.getFontScale(),
            showNavLabels = repo.isShowNavLabels(),
            liquidGlassMode = repo.getLiquidGlassMode(),
            recFilterMode = repo.getRecFilterMode(),
            recUnknownCallers = repo.isRecUnknownCallers(),
            recSelectedNumbers = repo.getRecSelectedNumbers(),
            vibrationStrength = repo.getVibrationStrength(),
            soundsEnabled = repo.isSoundsEnabled(),
            dialpadTonesEnabled = repo.isDialpadTonesEnabled(),
            missedCallNotifEnabled = repo.isMissedCallNotifEnabled(),
            ongoingCallNotifEnabled = repo.isOngoingCallNotifEnabled(),
            blockedNumbers = repo.getBlockedNumbers(),
            activeSimIndex = repo.getActiveSimIndex(),
            featureFlags = flagStore.load(),
        )
    )
    val uiState: StateFlow<DialerUiState> = _uiState.asStateFlow()

    init {
        // Stage 1 (< 15ms): Immediately paint cached top-40 contacts snapshot from local disk
        viewModelScope.launch {
            val cached = ContactsSnapshotCache.read(app)
            if (cached.isNotEmpty() && _uiState.value.contacts.isEmpty()) {
                val cur = _uiState.value
                val sorted = sortContacts(cached, cur.featureFlags.sortByLastName)
                _uiState.update {
                    it.copy(
                        contacts = sorted,
                        filteredContacts = computeFilteredContacts(sorted, cur.contactQuery),
                        favorites = sorted.filter { c -> c.starred },
                    )
                }
            }
        }
        // Stage 2: Parallel async refresh of Contacts, Call Logs, Accounts & SIMs
        refreshAll(force = true)

        // Stage 3: Lifecycle-safe ContentObserver via callbackFlow (unregistered in viewModelScope cancel)
        viewModelScope.launch {
            repo.observeContactsAndLogs()
                .debounce(350L)
                .collect { refreshAll(force = true) }
        }
    }

    fun refreshAll(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastRefreshMs < 1500L) return
        lastRefreshMs = now

        viewModelScope.launch {
            // Launch ALL I/O in parallel on Dispatchers.IO!
            val contactsDeferred = async(Dispatchers.IO) {
                repo.loadContacts(firstBatchSize = 30) { firstBatch ->
                    if (_uiState.value.contacts.isEmpty()) {
                        val cur = _uiState.value
                        val sorted = sortContacts(firstBatch, cur.featureFlags.sortByLastName)
                        _uiState.update {
                            it.copy(
                                contacts = sorted,
                                filteredContacts = computeFilteredContacts(sorted, cur.contactQuery),
                                favorites = sorted.filter { c -> c.starred },
                            )
                        }
                    }
                }
            }
            val logsDeferred = async(Dispatchers.IO) { repo.loadCallLogs() }
            val accountsDeferred = async(Dispatchers.IO) { repo.getAvailableAccounts() }
            val simsDeferred = async(Dispatchers.IO) { repo.getCallCapablePhoneAccounts().size.coerceAtLeast(1) }

            val rawContacts = contactsDeferred.await()
            val logs = logsDeferred.await()
            val accounts = accountsDeferred.await()
            val sims = simsDeferred.await()
            val cur = _uiState.value

            val derived = withContext(Dispatchers.Default) {
                val sortedContacts = sortContacts(rawContacts, cur.featureFlags.sortByLastName)
                val fLogs = computeFilteredLogs(logs, cur.recentsFilter, cur.featureFlags.groupConsecutiveRecents)
                val fContacts = computeFilteredContacts(sortedContacts, cur.contactQuery)
                val favs = sortedContacts.filter { it.starred }
                val t9 = computeT9(sortedContacts, cur.dialpadDigits)
                val sel = cur.selectedContact?.let { s -> sortedContacts.find { it.id == s.id } ?: s }
                val selLogs = sel?.let { computeLogsForContact(logs, it) } ?: emptyList()
                DerivedLists(sortedContacts, fLogs, fContacts, favs, t9, sel, selLogs)
            }

            val safeSim = cur.activeSimIndex.coerceIn(0, (sims - 1).coerceAtLeast(0))

            _uiState.update {
                it.copy(
                    callLogs = logs,
                    filteredLogs = derived.filteredLogs,
                    contacts = derived.sortedContacts,
                    filteredContacts = derived.filteredContacts,
                    favorites = derived.favorites,
                    t9Matches = derived.t9Matches,
                    accounts = accounts,
                    selectedContact = derived.selectedContact,
                    selectedContactLogs = derived.selectedContactLogs,
                    simCount = sims,
                    activeSimIndex = safeSim,
                    isLoading = false,
                )
            }
        }
    }

    private data class DerivedLists(
        val sortedContacts: List<ContactEntry>,
        val filteredLogs: List<CallLogEntry>,
        val filteredContacts: List<ContactEntry>,
        val favorites: List<ContactEntry>,
        val t9Matches: List<ContactEntry>,
        val selectedContact: ContactEntry?,
        val selectedContactLogs: List<CallLogEntry>,
    )

    private fun sortContacts(contacts: List<ContactEntry>, byLastName: Boolean): List<ContactEntry> {
        if (!byLastName) return contacts
        return contacts.sortedBy { c ->
            val parts = c.name.trim().split(' ')
            (if (parts.size > 1) parts.last() else parts.firstOrNull().orEmpty()).lowercase()
        }
    }

    private fun computeFilteredLogs(logs: List<CallLogEntry>, filter: RecentsFilter, group: Boolean): List<CallLogEntry> {
        val base = when (filter) {
            RecentsFilter.ALL -> logs
            RecentsFilter.MISSED -> logs.filter { it.type == CallLog.Calls.MISSED_TYPE || it.type == CallLog.Calls.REJECTED_TYPE }
        }
        return if (group) DialerRepository.groupConsecutiveLogs(base) else base
    }

    private fun computeFilteredContacts(contacts: List<ContactEntry>, query: String): List<ContactEntry> =
        if (query.isBlank()) contacts else {
            val q = query.trim().lowercase()
            val qDigits = q.filter(Char::isDigit)
            contacts.filter { c ->
                c.sortKey.contains(q) ||
                    c.name.lowercase().contains(q) ||
                    (qDigits.isNotEmpty() && c.numbers.any { it.filter(Char::isDigit).contains(qDigits) })
            }
        }

    private fun computeT9(contacts: List<ContactEntry>, digits: String): List<ContactEntry> =
        if (digits.isBlank()) emptyList()
        else contacts.filter { DialerRepository.matchesT9(it, digits) }.take(5)

    private fun computeLogsForContact(logs: List<CallLogEntry>, contact: ContactEntry): List<CallLogEntry> {
        if (contact.numbers.isEmpty()) return emptyList()
        return logs.filter { log -> contact.numbers.any { DialerRepository.sameNumber(it, log.number) } }.take(10)
    }

    fun updateFeatureFlags(transform: (DialerFeatureFlags) -> DialerFeatureFlags) {
        val next = transform(_uiState.value.featureFlags)
        flagStore.save(next)
        viewModelScope.launch {
            val cur = _uiState.value
            val derived = withContext(Dispatchers.Default) {
                val sorted = sortContacts(cur.contacts, next.sortByLastName)
                val fLogs = computeFilteredLogs(cur.callLogs, cur.recentsFilter, next.groupConsecutiveRecents)
                val fContacts = computeFilteredContacts(sorted, cur.contactQuery)
                Triple(sorted, fLogs, fContacts)
            }
            _uiState.update {
                it.copy(
                    featureFlags = next,
                    contacts = derived.first,
                    filteredLogs = derived.second,
                    filteredContacts = derived.third,
                )
            }
        }
    }

    fun setRecentsFilter(filter: RecentsFilter) {
        viewModelScope.launch {
            val cur = _uiState.value
            val fLogs = withContext(Dispatchers.Default) {
                computeFilteredLogs(cur.callLogs, filter, cur.featureFlags.groupConsecutiveRecents)
            }
            _uiState.update { it.copy(recentsFilter = filter, filteredLogs = fLogs) }
        }
    }

    fun setContactQuery(query: String) {
        _uiState.update { it.copy(contactQuery = query) }
        viewModelScope.launch {
            val fContacts = withContext(Dispatchers.Default) { computeFilteredContacts(_uiState.value.contacts, query) }
            _uiState.update { it.copy(filteredContacts = fContacts) }
        }
    }

    fun appendDigit(digit: String) = setDialpadDigits(_uiState.value.dialpadDigits + digit)
    fun backspaceDigit() = setDialpadDigits(_uiState.value.dialpadDigits.dropLast(1))
    fun clearDigits() = setDialpadDigits("")

    fun setDialpadDigits(digits: String) {
        _uiState.update { it.copy(dialpadDigits = digits) }
        viewModelScope.launch {
            val matches = withContext(Dispatchers.Default) { computeT9(_uiState.value.contacts, digits) }
            _uiState.update { it.copy(t9Matches = matches) }
        }
    }

    fun triggerSpeedDial(digit: String) {
        if (!_uiState.value.featureFlags.dialpadLongPressShortcuts) return
        when (digit) {
            "0" -> appendDigit("+")
            "1" -> repo.placeCall("voicemail:", _uiState.value.activeSimIndex)
            else -> {
                val target = repo.getSpeedDial(digit)
                if (!target.isNullOrBlank()) {
                    placeCall(target)
                } else {
                    // Fallback: call favorite at index (digit - 2) if assigned
                    val idx = digit.toIntOrNull()?.minus(2) ?: -1
                    _uiState.value.favorites.getOrNull(idx)?.numbers?.firstOrNull()?.let { placeCall(it) }
                }
            }
        }
    }

    fun toggleActiveSim() {
        val count = _uiState.value.simCount.coerceAtLeast(1)
        val next = (_uiState.value.activeSimIndex + 1) % count
        repo.setActiveSimIndex(next)
        _uiState.update { it.copy(activeSimIndex = next) }
    }

    fun openContact(contact: ContactEntry?) {
        val logs = if (contact != null) computeLogsForContact(_uiState.value.callLogs, contact) else emptyList()
        _uiState.update { it.copy(selectedContact = contact, selectedContactChannels = ContactChannels(), selectedContactLogs = logs) }
        if (contact != null && contact.id > 0L) {
            viewModelScope.launch {
                val ch = repo.loadContactChannels(contact.id)
                _uiState.update { it.copy(selectedContactChannels = ch) }
            }
        }
    }

    fun openContactByNumber(number: String, displayName: String?) {
        val existing = _uiState.value.contacts.find { c ->
            c.numbers.any { DialerRepository.sameNumber(it, number) }
        }
        if (existing != null) {
            openContact(existing)
        } else {
            openContact(
                ContactEntry(
                    id = -1L,
                    lookupKey = "",
                    name = displayName?.takeIf { it.isNotBlank() } ?: number,
                    numbers = listOf(number),
                    starred = false,
                    photoUri = null,
                )
            )
        }
    }

    fun openAddContact(prefill: String = "") {
        val defaultGoogle = _uiState.value.accounts.firstOrNull { it.isGoogle } ?: _uiState.value.accounts.firstOrNull()
        _uiState.update {
            it.copy(
                editingContact = ContactEditableDetails(
                    accountName = defaultGoogle?.name,
                    accountType = defaultGoogle?.type,
                    selectedAccounts = listOfNotNull(defaultGoogle),
                    phones = listOf(LabeledPhone(prefill)),
                )
            )
        }
    }

    fun openEditContact(contact: ContactEntry) {
        if (contact.id <= 0L) {
            openAddContact(contact.numbers.firstOrNull().orEmpty())
            return
        }
        viewModelScope.launch {
            val editable = repo.loadContactForEditing(contact.id)
            _uiState.update { it.copy(editingContact = editable) }
        }
    }

    fun closeContactEditor() {
        _uiState.update { it.copy(editingContact = null) }
    }

    fun saveContact(details: ContactEditableDetails) {
        viewModelScope.launch {
            val saved = repo.saveContact(details)
            val googleCount = details.selectedAccounts.count { it.isGoogle }
            _uiState.update {
                it.copy(
                    editingContact = null,
                    syncStatusMessage = when {
                        saved && googleCount > 1 -> "Saved & syncing to $googleCount Google accounts"
                        saved && googleCount == 1 -> "Saved & syncing with Google"
                        saved -> "Contact saved"
                        else -> "Save failed (check Contacts permission)"
                    },
                )
            }
            refreshAll(force = true)
            delay(3500)
            _uiState.update { it.copy(syncStatusMessage = null) }
        }
    }

    fun deleteContact(contactId: Long) {
        viewModelScope.launch {
            repo.deleteContact(contactId)
            _uiState.update { it.copy(editingContact = null, selectedContact = null) }
            refreshAll(force = true)
        }
    }

    fun syncGoogleContacts() {
        viewModelScope.launch {
            val count = repo.requestGoogleContactsSync()
            val msg = if (count > 0) "Syncing $count Google account(s)..." else "No Google account found"
            _uiState.update { it.copy(syncStatusMessage = msg) }
            delay(2000)
            refreshAll(force = true)
            delay(2000)
            _uiState.update { it.copy(syncStatusMessage = null) }
        }
    }

    fun toggleFavorite(contact: ContactEntry) {
        if (contact.id <= 0L) return
        val next = !contact.starred
        viewModelScope.launch {
            repo.setContactStarred(contact.id, next)
            refreshAll(force = true)
        }
    }

    fun placeCall(number: String, simIndex: Int? = null) =
        repo.placeCall(number, simIndex ?: _uiState.value.activeSimIndex)

    fun sendSms(number: String) = repo.sendSms(number)
    fun shareContact(contact: ContactEntry) = repo.shareContact(contact)

    fun openWhatsAppVoice(dataId: Long, isBusiness: Boolean) = repo.openWhatsAppDataAction(
        dataId = dataId,
        mimeType = if (isBusiness) DialerRepository.MIME_WABIZ_VOICE else DialerRepository.MIME_WA_VOICE,
        pkg = if (isBusiness) DialerRepository.PKG_WABIZ else DialerRepository.PKG_WA,
    )

    fun openWhatsAppVideo(dataId: Long, isBusiness: Boolean) = repo.openWhatsAppDataAction(
        dataId = dataId,
        mimeType = if (isBusiness) DialerRepository.MIME_WABIZ_VIDEO else DialerRepository.MIME_WA_VIDEO,
        pkg = if (isBusiness) DialerRepository.PKG_WABIZ else DialerRepository.PKG_WA,
    )

    fun openWhatsAppChat(dataId: Long?, fallbackNumber: String, isBusiness: Boolean) {
        val pkg = if (isBusiness) DialerRepository.PKG_WABIZ else DialerRepository.PKG_WA
        if (dataId != null) {
            repo.openWhatsAppDataAction(
                dataId = dataId,
                mimeType = if (isBusiness) DialerRepository.MIME_WABIZ_CHAT else DialerRepository.MIME_WA_CHAT,
                pkg = pkg,
            )
        } else {
            repo.openWhatsAppDirectChat(fallbackNumber, pkg)
        }
    }

    fun toggleBlock(number: String) {
        val updated = repo.toggleBlockNumber(number)
        _uiState.update { it.copy(blockedNumbers = updated) }
    }

    fun setThemeMode(mode: String) {
        repo.setThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun toggleDarkLight() {
        setThemeMode(if (_uiState.value.themeMode == "light") "dark" else "light")
    }

    fun setAccentHex(hex: String) {
        repo.setAccentHex(hex)
        repo.setMonetEnabled(false)
        _uiState.update { it.copy(accentHex = hex, monetEnabled = false) }
    }

    fun setMonetEnabled(enabled: Boolean) {
        repo.setMonetEnabled(enabled)
        _uiState.update { it.copy(monetEnabled = enabled) }
    }

    fun setFontMode(mode: String) {
        repo.setFontMode(mode)
        _uiState.update { it.copy(fontMode = mode) }
    }

    fun importCustomFont(uri: Uri, displayName: String) {
        viewModelScope.launch {
            repo.importCustomFont(uri, displayName)?.let { (path, name) ->
                _uiState.update { it.copy(fontMode = "custom", customFontPath = path, customFontName = name) }
            }
        }
    }

    fun setFontScale(scale: Float) {
        repo.setFontScale(scale)
        _uiState.update { it.copy(fontScale = scale.coerceIn(0.80f, 1.20f)) }
    }

    fun setShowNavLabels(show: Boolean) {
        repo.setShowNavLabels(show)
        _uiState.update { it.copy(showNavLabels = show) }
    }

    fun setLiquidGlassMode(mode: String) {
        repo.setLiquidGlassMode(mode)
        _uiState.update { it.copy(liquidGlassMode = mode) }
    }

    fun setRecFilterMode(mode: String) {
        repo.setRecFilterMode(mode)
        _uiState.update { it.copy(recFilterMode = mode) }
    }

    fun setRecUnknownCallers(enabled: Boolean) {
        repo.setRecUnknownCallers(enabled)
        _uiState.update { it.copy(recUnknownCallers = enabled) }
    }

    fun toggleRecSelectedNumber(number: String) {
        val updated = repo.toggleRecSelectedNumber(number)
        _uiState.update { it.copy(recSelectedNumbers = updated) }
    }

    fun setVibrationStrength(strength: Int) {
        repo.setVibrationStrength(strength)
        _uiState.update { it.copy(vibrationStrength = strength.coerceIn(0, 3)) }
    }

    fun setSoundsEnabled(enabled: Boolean) {
        repo.setSoundsEnabled(enabled)
        _uiState.update { it.copy(soundsEnabled = enabled) }
    }

    fun setDialpadTonesEnabled(enabled: Boolean) {
        repo.setDialpadTonesEnabled(enabled)
        _uiState.update { it.copy(dialpadTonesEnabled = enabled) }
    }

    fun setMissedCallNotifEnabled(enabled: Boolean) {
        repo.setMissedCallNotifEnabled(enabled)
        _uiState.update { it.copy(missedCallNotifEnabled = enabled) }
    }

    fun setOngoingCallNotifEnabled(enabled: Boolean) {
        repo.setOngoingCallNotifEnabled(enabled)
        _uiState.update { it.copy(ongoingCallNotifEnabled = enabled) }
    }
}
