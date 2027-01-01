/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Orkestrator state utama app yang ngurus RAMA, sinkronisasi, AI assistant, portal, akun, sampai preferensi — memang gendut banget filenya tapi semua alur jelas.
 */

import android.app.Application
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PersistableBundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.academic.ClassReminderScheduler
import id.ac.unimal.unimalone.ai.AiAttachmentPayload
import id.ac.unimal.unimalone.ai.AiChatMessage
import id.ac.unimal.unimalone.ai.AiChatRole
import id.ac.unimal.unimalone.ai.AiConversationKind
import id.ac.unimal.unimalone.ai.AiConversationSummary
import id.ac.unimal.unimalone.ai.AiMode
import id.ac.unimal.unimalone.ai.AiUiState
import id.ac.unimal.unimalone.ai.FileTextExtractor
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.app.UnimalOneApplication
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.ColorPalette
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GpaScenario
import id.ac.unimal.unimalone.domain.PortalSelectorProfile
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaSearchQuery
import id.ac.unimal.unimalone.domain.RamaSearchResult
import id.ac.unimal.unimalone.domain.RamaSessionState
import id.ac.unimal.unimalone.domain.RamaSyncProgress
import id.ac.unimal.unimalone.domain.RamaSyncState
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.ScheduleEntry
import id.ac.unimal.unimalone.domain.SyncMode
import id.ac.unimal.unimalone.domain.TargetGpaEstimate
import id.ac.unimal.unimalone.domain.ThemeMode
import id.ac.unimal.unimalone.rama.CitationExporter
import id.ac.unimal.unimalone.rama.RamaNormalizer
import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.AccountSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class UnimalViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as UnimalOneApplication).container

    val settingsOrNull: StateFlow<AppSettings?> = container.settingsRepository.settings
        .map<AppSettings, AppSettings?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val settings: StateFlow<AppSettings> = container.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val syncState: StateFlow<RamaSyncState> = container.ramaRepository.syncStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RamaSyncState())

    val syncProgress: StateFlow<RamaSyncProgress> = container.ramaRepository.syncProgress

    val bookmarkCount: StateFlow<Int> = container.ramaRepository.bookmarkCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val schedules: StateFlow<List<ScheduleEntry>> = container.academicRepository.schedules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gpaScenarios: StateFlow<List<GpaScenario>> = container.academicRepository.gpaScenarios
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val portalSnapshots = container.academicRepository.portalSnapshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val grades = container.academicRepository.grades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diagnostics = container.database.storageDao().observeDiagnostics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedFiles = container.database.storageDao().observeDownloadedFiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalDownloadBytes = container.database.storageDao().observeTotalDownloadBytes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val campusDirectory = container.portalEngine.officialCampusDirectory()
    private val _accounts = MutableStateFlow(container.credentialStore.listAccounts())
    val accounts: StateFlow<List<AccountSummary>> = _accounts.asStateFlow()
    val hasStoredCredential = MutableStateFlow(container.credentialStore.hasStoredCredential())
    val isKeystoreAvailable: Boolean = container.credentialStore.isPlatformKeystoreAvailable
    val ramaSessionState: StateFlow<RamaSessionState> = container.ramaAuthManager.sessionState

    private val _searchQuery = MutableStateFlow(RamaSearchQuery())
    val searchQuery: StateFlow<RamaSearchQuery> = _searchQuery.asStateFlow()

    private val _searchResult = MutableStateFlow(RamaSearchResult(emptyList(), 0, ftsEngine = container.database.activeFtsEngine))
    val searchResult: StateFlow<RamaSearchResult> = _searchResult.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _selectedRecord = MutableStateFlow<RamaRecord?>(null)
    val selectedRecord: StateFlow<RamaRecord?> = _selectedRecord.asStateFlow()

    private val _advisorRecords = MutableStateFlow<List<RamaRecord>>(emptyList())
    val advisorRecords: StateFlow<List<RamaRecord>> = _advisorRecords.asStateFlow()

    private val _downloadingAttachmentUrl = MutableStateFlow<String?>(null)
    val downloadingAttachmentUrl: StateFlow<String?> = _downloadingAttachmentUrl.asStateFlow()

    val downloadProgress: StateFlow<Map<String, id.ac.unimal.unimalone.rama.DownloadProgress>> =
        container.downloadManager.activeDownloads
    val downloadErrors: StateFlow<Map<String, AppError>> =
        container.downloadManager.lastErrors

    private val _pdfFileToView = MutableStateFlow<File?>(null)
    val pdfFileToView: StateFlow<File?> = _pdfFileToView.asStateFlow()

    private val _imageFileToView = MutableStateFlow<File?>(null)
    val imageFileToView: StateFlow<File?> = _imageFileToView.asStateFlow()

    private val _portalProfile = MutableStateFlow(container.portalEngine.loadDefaultProfile())
    val portalProfile: StateFlow<PortalSelectorProfile> = _portalProfile.asStateFlow()

    private val _portalTomlDiagnostic = MutableStateFlow<id.ac.unimal.unimalone.portal.TomlDiagnosticReport?>(null)
    val portalTomlDiagnostic: StateFlow<id.ac.unimal.unimalone.portal.TomlDiagnosticReport?> = _portalTomlDiagnostic.asStateFlow()
    private var lastImportedTomlRaw: String? = null

    private val _portalProbeMessage = MutableStateFlow<String?>(null)
    val portalProbeMessage: StateFlow<String?> = _portalProbeMessage.asStateFlow()

    private val _showHttpConsentDialog = MutableStateFlow(false)
    val showHttpConsentDialog: StateFlow<Boolean> = _showHttpConsentDialog.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Active GPA Calculator state (separate from official Portal records)
    private val _activeGpaCourses = MutableStateFlow<List<GpaCourseItem>>(emptyList())
    val activeGpaCourses: StateFlow<List<GpaCourseItem>> = _activeGpaCourses.asStateFlow()

    private val _retakePolicy = MutableStateFlow(RetakePolicy.HIGHEST)
    val retakePolicy: StateFlow<RetakePolicy> = _retakePolicy.asStateFlow()

    private val _targetEstimate = MutableStateFlow<TargetGpaEstimate?>(null)
    val targetEstimate: StateFlow<TargetGpaEstimate?> = _targetEstimate.asStateFlow()

    // AI Research Assistant state (multi-turn conversation)
    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _aiMode = MutableStateFlow(AiMode.GENERAL)
    val aiMode: StateFlow<AiMode> = _aiMode.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    val aiConversations: StateFlow<List<AiConversationSummary>> = container.aiHistoryRepository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeAiConversationId = MutableStateFlow<String?>(null)
    val activeAiConversationId: StateFlow<String?> = _activeAiConversationId.asStateFlow()

    private val aiHistory = mutableListOf<Content>()
    private var activeConversationTitle: String = ""
    private var activeConversationKind: AiConversationKind = AiConversationKind.CHAT
    private var activeConversationOaiId: String? = null
    private var activeConversationAttachment: String? = null
    private var activeConversationCreatedAtMs: Long = 0L
    private var nextAiSequenceIndex: Int = 0

    private var liveDivisions: List<id.ac.unimal.unimalone.rama.RamaDivisionEntry> = emptyList()
    private var liveYearsForScope: List<Int> = emptyList()
    private var liveYearsFromWeb: Boolean = false
    private var isLoadingLiveYears: Boolean = false
    private var isLoadingLiveRecords: Boolean = false
    private var currentLivePage: Int = 0
    private var lastLiveRecords: List<RamaRecord> = emptyList()

    private var searchJob: Job? = null
    private var liveYearsJob: Job? = null
    private var liveRecordsJob: Job? = null
    private var aiJob: Job? = null
    private var appliedInitialPublishedFilter = false

    init {
        viewModelScope.launch {
            settingsOrNull.collect { loaded ->
                if (loaded != null && !appliedInitialPublishedFilter) {
                    appliedInitialPublishedFilter = true
                    _searchQuery.value = _searchQuery.value.copy(publishedOnly = loaded.publishedOnlyDefault)
                    executeSearch()
                }
            }
        }
        executeSearch()
        refreshRamaLiveFilters(forceRefresh = false)
    }

    fun showMessage(message: String) {
        _statusMessage.value = message
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // ---- Onboarding & Settings ----
    fun completeOnboarding(initialSyncMode: SyncMode?, publishedOnly: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setPublishedOnlyDefault(publishedOnly)
            container.settingsRepository.setOnboardingCompleted(true)
            _searchQuery.value = _searchQuery.value.copy(publishedOnly = publishedOnly, offset = 0)
            executeSearch()
            if (initialSyncMode != null) {
                startRamaSync(initialSyncMode)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { container.settingsRepository.setThemeMode(mode) } }
    fun setColorPalette(palette: ColorPalette) { viewModelScope.launch { container.settingsRepository.setColorPalette(palette) } }
    fun setDynamicColor(enabled: Boolean) { viewModelScope.launch { container.settingsRepository.setDynamicColor(enabled) } }
    fun setHighContrast(enabled: Boolean) { viewModelScope.launch { container.settingsRepository.setHighContrast(enabled) } }
    fun setLanguage(lang: AppLanguage) { viewModelScope.launch { container.settingsRepository.setLanguage(lang) } }
    fun setAppLock(enabled: Boolean) { viewModelScope.launch { container.settingsRepository.setAppLock(enabled) } }
    fun setFlagSecure(enabled: Boolean) { viewModelScope.launch { container.settingsRepository.setFlagSecure(enabled) } }
    fun setAllowPortalHttp(allowed: Boolean) { viewModelScope.launch { container.settingsRepository.setAllowPortalHttp(allowed) } }
    fun setRamaRateLimitMs(delayMs: Long) { viewModelScope.launch { container.settingsRepository.setRamaRateLimitMs(delayMs) } }
    fun setPublishedOnlyDefault(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setPublishedOnlyDefault(enabled)
            updateSearchQuery { it.copy(publishedOnly = enabled, offset = 0) }
        }
    }
    fun setWifiOnlySync(enabled: Boolean) { viewModelScope.launch { container.settingsRepository.setWifiOnlySync(enabled) } }
    fun setCacheLimitMb(mb: Int) { viewModelScope.launch { container.settingsRepository.setCacheLimitMb(mb) } }

    fun setClassReminders(enabled: Boolean, leadMinutes: Int = settings.value.reminderLeadMinutes) {
        viewModelScope.launch {
            container.settingsRepository.setClassRemindersEnabled(enabled)
            container.settingsRepository.setReminderLeadMinutes(leadMinutes)
            if (enabled) {
                ClassReminderScheduler.schedule(getApplication(), leadMinutes)
            } else {
                ClassReminderScheduler.cancel(getApplication())
            }
        }
    }

    private fun refreshAccountsState() {
        val list = container.credentialStore.listAccounts()
        _accounts.value = list
        hasStoredCredential.value = list.isNotEmpty() || container.credentialStore.hasStoredCredential()
    }

    fun upsertAccount(
        id: String?,
        service: AccountService,
        label: String,
        username: String,
        password: String,
        makeActive: Boolean = true
    ) {
        val saved = container.credentialStore.upsertAccount(
            id = id,
            service = service,
            label = label,
            username = username,
            password = password,
            makeActive = makeActive
        )
        if (saved != null) {
            refreshAccountsState()
            if (service == AccountService.PORTAL && makeActive) {
                container.httpClientFactory.clearPortalSession()
            } else if (service == AccountService.RAMA && makeActive) {
                container.ramaAuthManager.signOut()
                signInRama()
            }
            _statusMessage.value = if (id == null) {
                if (service == AccountService.RAMA && makeActive) {
                    "Akun RAMA disimpan. Menghubungkan sesi…"
                } else {
                    "Akun ${service.displayName} disimpan."
                }
            } else {
                if (service == AccountService.RAMA && makeActive) {
                    "Akun RAMA diperbarui. Menghubungkan ulang sesi…"
                } else {
                    "Akun ${service.displayName} diperbarui."
                }
            }
        } else {
            _statusMessage.value = if (!isKeystoreAvailable) {
                "Android Keystore tidak tersedia di perangkat ini."
            } else {
                "Gagal menyimpan akun. Periksa username & password."
            }
        }
    }

    fun switchActiveAccount(service: AccountService, accountId: String) {
        if (container.credentialStore.setActiveAccount(service, accountId)) {
            refreshAccountsState()
            val active = _accounts.value.firstOrNull { it.id == accountId }
            if (service == AccountService.PORTAL) {
                container.httpClientFactory.clearPortalSession()
            } else if (service == AccountService.RAMA) {
                container.ramaAuthManager.signOut()
                signInRama()
            }
            _statusMessage.value = "Akun aktif ${service.displayName}: ${active?.label ?: "terpilih"}."
        }
    }

    fun deleteAccount(accountId: String) {
        val target = _accounts.value.firstOrNull { it.id == accountId }
        if (container.credentialStore.deleteAccount(accountId)) {
            if (target?.service == AccountService.PORTAL) {
                container.httpClientFactory.clearPortalSession()
            } else if (target?.service == AccountService.RAMA && target.isActive) {
                container.ramaAuthManager.signOut()
            }
            refreshAccountsState()
            _statusMessage.value = "Akun dihapus."
        }
    }

    fun copyAccountUsername(accountId: String) {
        val creds = container.credentialStore.getSecretForCopy(accountId) ?: return
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("unimal_username", creds.first))
        _statusMessage.value = "Username disalin ke papan klip."
    }

    fun copyAccountPassword(accountId: String) {
        val creds = container.credentialStore.getSecretForCopy(accountId) ?: return
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText("unimal_password", creds.second)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        cm.setPrimaryClip(clip)
        _statusMessage.value = "Password disalin secara privat ke papan klip."
        // A-05: best-effort clipboard TTL — clear if our password is still the clip content.
        viewModelScope.launch {
            delay(60_000L)
            runCatching {
                val current = cm.primaryClip
                val text = current?.getItemAt(0)?.text?.toString()
                if (text == creds.second) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        cm.clearPrimaryClip()
                    } else {
                        cm.setPrimaryClip(ClipData.newPlainText("", ""))
                    }
                }
            }
        }
    }

    fun filterRamaBookmarked() {
        _searchQuery.value = _searchQuery.value.copy(bookmarkedOnly = true, offset = 0)
        executeSearch(append = false)
    }

    fun signInRama() {
        viewModelScope.launch {
            when (val res = container.ramaAuthManager.signInWithActiveAccount()) {
                is AppResult.Success -> _statusMessage.value = "Berhasil masuk ke RAMA."
                is AppResult.Failure -> _statusMessage.value = res.error.userMessage
            }
        }
    }

    fun signOutRama() {
        container.ramaAuthManager.signOut()
        _statusMessage.value = "Sesi RAMA ditutup."
    }

    fun clearStoredCredentials() {
        container.credentialStore.clearCredentials()
        container.httpClientFactory.clearPortalSession()
        container.ramaAuthManager.signOut()
        refreshAccountsState()
        _statusMessage.value = "Kredensial & sesi lokal telah dihapus."
    }

    // ---- RAMA Search & Sync ----
    fun updateSearchQuery(transform: (RamaSearchQuery) -> RamaSearchQuery) {
        val prev = _searchQuery.value
        var next = transform(prev).copy(offset = 0)
        val scopeChanged = next.facultyName != prev.facultyName || next.prodiName != prev.prodiName
        val yearChanged = next.year != prev.year
        if (next.facultyName != prev.facultyName) {
            next = next.copy(prodiName = null, year = null)
        } else if (next.prodiName != prev.prodiName) {
            next = next.copy(year = null)
        }
        _searchQuery.value = next
        executeSearch(append = false)
        if (scopeChanged) {
            refreshYearsForScope(next.facultyName, next.prodiName, forceRefresh = false)
        } else if (yearChanged && next.year != null) {
            fetchLiveRecordsForCurrentQuery(next)
        }
    }

    fun resetRamaFilters() {
        _searchQuery.value = _searchQuery.value.copy(
            facultyName = null,
            prodiName = null,
            year = null,
            bookmarkedOnly = false,
            offset = 0
        )
        executeSearch(append = false)
        refreshYearsForScope(null, null, forceRefresh = false)
    }

    fun refreshRamaLiveFilters(forceRefresh: Boolean = true) {
        val current = _searchQuery.value
        viewModelScope.launch {
            try {
                if (forceRefresh) container.ramaRepository.clearWebIndexCache()
                val fetched = container.ramaRepository.fetchRealtimeDivisions(forceRefresh)
                if (fetched.isNotEmpty()) {
                    liveDivisions = fetched
                    executeSearch(append = false)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Keep local options silently when offline
            }
        }
        refreshYearsForScope(current.facultyName, current.prodiName, forceRefresh = forceRefresh)
    }

    private fun refreshYearsForScope(facultyName: String?, prodiName: String?, forceRefresh: Boolean) {
        liveYearsJob?.cancel()
        liveYearsJob = viewModelScope.launch {
            isLoadingLiveYears = true
            _searchResult.value = _searchResult.value.copy(isLoadingLiveYears = true)
            try {
                val snapshot = container.ramaRepository.fetchRealtimeYears(
                    facultyName = facultyName,
                    prodiName = prodiName,
                    forceRefresh = forceRefresh
                )
                if (snapshot.years.isNotEmpty()) {
                    liveYearsForScope = snapshot.years
                    liveYearsFromWeb = snapshot.fromWeb
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Retain local fallback years when offline
            } finally {
                isLoadingLiveYears = false
                applyMergedFacetsToCurrentResult()
            }
        }
    }

    private fun applyMergedFacetsToCurrentResult() {
        val current = _searchResult.value
        val q = _searchQuery.value
        val mergedFaculties = mergeFaculties(current.availableFaculties)
        val mergedProdi = mergeProdi(current.availableProdi, q.facultyName)
        val mergedYears = (current.availableYears + liveYearsForScope).distinct().sortedDescending()
        _searchResult.value = current.copy(
            availableFaculties = mergedFaculties,
            availableProdi = mergedProdi,
            availableYears = mergedYears,
            yearsFromWeb = liveYearsFromWeb,
            isLoadingLiveYears = isLoadingLiveYears,
            isLoadingLiveRecords = isLoadingLiveRecords
        )
    }

    private fun mergeFaculties(localFaculties: List<String>): List<String> {
        val webFaculties = liveDivisions.map { it.facultyName }
        return id.ac.unimal.unimalone.rama.RamaFacultyMapper.sortFaculties(localFaculties + webFaculties)
    }

    private fun mergeProdi(localProdi: List<String>, facultyName: String?): List<String> {
        val webProdi = liveDivisions
            .filter { facultyName == null || it.facultyName == facultyName }
            .map { it.name }
            .filter { name ->
                val lower = name.lowercase()
                !lower.startsWith("fakultas ") && name.length >= 3
            }
        return (localProdi + webProdi).distinct().sorted()
    }

    fun loadMoreSearchResults() {
        val currentResult = _searchResult.value
        val currentQuery = _searchQuery.value
        if (_isSearching.value || currentResult.records.size >= currentResult.totalCount) return
        _searchQuery.value = currentQuery.copy(offset = currentResult.records.size)
        executeSearch(append = true)
    }

    fun executeSearch(append: Boolean = false) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            try {
                val query = _searchQuery.value
                val next = container.ramaRepository.search(query)
                val mergedYears = (next.availableYears + liveYearsForScope).distinct().sortedDescending()
                val mergedFaculties = mergeFaculties(next.availableFaculties)
                val mergedProdi = mergeProdi(next.availableProdi, query.facultyName)
                val enriched = next.copy(
                    availableFaculties = mergedFaculties,
                    availableProdi = mergedProdi,
                    availableYears = mergedYears,
                    yearsFromWeb = liveYearsFromWeb,
                    isLoadingLiveYears = isLoadingLiveYears,
                    isLoadingLiveRecords = isLoadingLiveRecords
                )
                if (append) {
                    val existing = _searchResult.value.records
                    val merged = (existing + enriched.records).distinctBy { it.oaiIdentifier }
                    _searchResult.value = enriched.copy(records = merged)
                } else {
                    _searchResult.value = enriched
                }
                if (!append && query.year != null && enriched.records.isEmpty()) {
                    fetchLiveRecordsForCurrentQuery(query)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _statusMessage.value = "Gagal mencari database RAMA lokal."
            } finally {
                _isSearching.value = false
            }
        }
    }

    private fun fetchLiveRecordsForCurrentQuery(query: RamaSearchQuery, page: Int = 0, append: Boolean = false) {
        val targetYear = query.year ?: return
        liveRecordsJob?.cancel()
        liveRecordsJob = viewModelScope.launch {
            isLoadingLiveRecords = true
            _searchResult.value = _searchResult.value.copy(isLoadingLiveRecords = true)
            try {
                val pageResult = container.ramaRepository.fetchRealtimeRecordsPage(
                    facultyName = query.facultyName,
                    prodiName = query.prodiName,
                    year = targetYear,
                    page = page,
                    pageSize = 25,
                    forceRefresh = false
                )
                currentLivePage = page
                val needle = query.text.trim().lowercase()
                val filtered = pageResult.records.filter { rec ->
                    if (needle.isEmpty()) true
                    else rec.titleClean.lowercase().contains(needle) ||
                        rec.authors.any { it.display.lowercase().contains(needle) } ||
                        rec.prodiName.orEmpty().lowercase().contains(needle)
                }
                lastLiveRecords = if (append) {
                    (lastLiveRecords + filtered).distinctBy { it.eprintId?.toString() ?: it.oaiIdentifier }
                } else {
                    filtered
                }
                val current = _searchResult.value
                val currentQ = _searchQuery.value
                if (currentQ.year == targetYear &&
                    currentQ.facultyName == query.facultyName &&
                    currentQ.prodiName == query.prodiName
                ) {
                    val combined = (current.records + filtered)
                        .distinctBy { it.eprintId?.toString() ?: it.oaiIdentifier }
                    _searchResult.value = current.copy(
                        records = combined,
                        totalCount = maxOf(current.totalCount, combined.size, pageResult.totalAvailable),
                        isLoadingLiveRecords = false,
                        liveDiagnostic = pageResult.diagnosticMessage,
                        liveHasMore = pageResult.hasMore,
                        liveTotalCount = pageResult.totalAvailable
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _searchResult.value = _searchResult.value.copy(
                    liveDiagnostic = "Gagal memuat daftar live dari rama.unimal.ac.id. Periksa koneksi internet lalu coba lagi."
                )
            } finally {
                isLoadingLiveRecords = false
                _searchResult.value = _searchResult.value.copy(isLoadingLiveRecords = false)
            }
        }
    }

    fun loadMoreLiveRecords() {
        val currentQ = _searchQuery.value
        if (currentQ.year == null || isLoadingLiveRecords) return
        fetchLiveRecordsForCurrentQuery(currentQ, page = currentLivePage + 1, append = true)
    }

    fun syncLiveRecordsToOfflineCache() {
        val recordsToCache = lastLiveRecords.ifEmpty { _searchResult.value.records }
        if (recordsToCache.isEmpty()) {
            _statusMessage.value = "Tidak ada daftar live untuk disimpan ke cache offline."
            return
        }
        viewModelScope.launch {
            val saved = container.ramaRepository.cacheLiveRecordsOffline(recordsToCache)
            _statusMessage.value = "$saved karya dari daftar live disimpan ke cache offline."
            executeSearch(append = false)
        }
    }

    fun selectRecord(record: RamaRecord?) {
        _selectedRecord.value = record
        if (record == null) return
        if (record.abstractClean.isNullOrBlank() && record.oaiIdentifier.startsWith("oai:")) {
            viewModelScope.launch {
                val detailed = container.ramaRepository.fetchRecordDetailLive(record.oaiIdentifier)
                if (detailed != null && _selectedRecord.value?.oaiIdentifier == record.oaiIdentifier) {
                    _selectedRecord.value = detailed
                }
            }
        }
    }

    fun restoreRecordByOaiId(oaiId: String) {
        if (_selectedRecord.value?.oaiIdentifier == oaiId) return
        viewModelScope.launch {
            _selectedRecord.value = container.ramaRepository.getRecordByOaiId(oaiId)
        }
    }

    fun loadAdvisorProfile(advisorName: String) {
        viewModelScope.launch {
            _advisorRecords.value = container.ramaRepository.getRecordsByAdvisor(advisorName)
        }
    }

    fun toggleBookmark(oaiId: String) {
        viewModelScope.launch {
            container.ramaRepository.toggleBookmark(oaiId)
            executeSearch(append = false)
            if (_selectedRecord.value?.oaiIdentifier == oaiId) {
                _selectedRecord.value = container.ramaRepository.getRecordByOaiId(oaiId)
            }
        }
    }

    private fun isOnUnmeteredWifi(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    fun startRamaSync(mode: SyncMode) {
        val currentSettings = settings.value
        if (currentSettings.wifiOnlySync && !isOnUnmeteredWifi()) {
            _statusMessage.value = "Mode Wi-Fi saja aktif. Hubungkan ke Wi-Fi untuk menyinkronkan RAMA."
            return
        }
        viewModelScope.launch {
            val res = container.ramaRepository.runSync(mode, currentSettings.ramaRateLimitMs)
            // A-06.4: record yang terhapus/tombstone saat sync meninggalkan file yatim.
            runCatching { container.downloadManager.cleanupOrphanedDownloads() }
            executeSearch(append = false)
            if (res is AppResult.Failure) {
                _statusMessage.value = res.error.userMessage
            } else {
                _statusMessage.value = "Sinkronisasi RAMA diperbarui."
            }
        }
    }

    fun pauseRamaSync() = container.ramaRepository.requestPause()
    fun cancelRamaSync() = container.ramaRepository.requestCancel()

    private fun openLocalAttachmentFile(file: File, extension: String) {
        val ext = extension.lowercase()
        when (ext) {
            "pdf" -> _pdfFileToView.value = file
            "jpg", "jpeg", "png" -> _imageFileToView.value = file
            "doc" -> {
                val ok = ExternalIntentHelper.openDocumentViaFileProvider(
                    getApplication(),
                    file,
                    "application/msword"
                )
                if (!ok) _statusMessage.value = "Tidak ada aplikasi pembuka file .doc yang tersedia."
            }
            else -> {
                val mime = if (ext == "docx") {
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                } else {
                    "*/*"
                }
                val ok = ExternalIntentHelper.openDocumentViaFileProvider(
                    getApplication(),
                    file,
                    mime
                )
                if (!ok) _statusMessage.value = "Tidak ada aplikasi pembuka dokumen yang tersedia."
            }
        }
    }

    fun downloadOrOpenAttachment(oaiId: String, attachment: RamaAttachment) {
        val localPath = attachment.localPath
        if (localPath != null && File(localPath).exists()) {
            openLocalAttachmentFile(File(localPath), attachment.extension)
            return
        }

        viewModelScope.launch {
            _downloadingAttachmentUrl.value = attachment.url
            val needsAuth = attachment.accessRights != AccessRights.PUBLIC
            val allowRestricted = if (needsAuth) {
                container.ramaAuthManager.ensureSignedIn()
            } else {
                container.ramaAuthManager.isSignedIn
            }
            val reauthCallback: (suspend () -> Boolean)? = if (container.ramaAuthManager.hasSavedAccount()) {
                { container.ramaAuthManager.forceReauthenticate() }
            } else {
                null
            }
            val res = container.downloadManager.downloadSingleAttachment(
                oaiIdentifier = oaiId,
                attachment = attachment,
                allowRestrictedWithSession = allowRestricted,
                onReauthenticate = reauthCallback
            )
            if (_downloadingAttachmentUrl.value == attachment.url) {
                _downloadingAttachmentUrl.value = null
            }
            when (res) {
                is AppResult.Success -> {
                    val file = res.data
                    _selectedRecord.value = container.ramaRepository.getRecordByOaiId(oaiId)
                    openLocalAttachmentFile(file, attachment.extension)
                }
                is AppResult.Failure -> {
                    _statusMessage.value = res.error.userMessage
                }
            }
        }
    }

    fun cancelAttachmentDownload(url: String) {
        container.downloadManager.cancelDownload(url)
        if (_downloadingAttachmentUrl.value == url) {
            _downloadingAttachmentUrl.value = null
        }
        _statusMessage.value = "Unduhan dibatalkan."
    }

    fun closePdfViewer() {
        _pdfFileToView.value = null
    }

    fun closeImagePreview() {
        _imageFileToView.value = null
    }

    fun exportCitation(record: RamaRecord, format: String) {
        val (fileName, mime, content) = when (format.uppercase()) {
            "RIS" -> Triple("citation_${record.eprintId ?: "rama"}.ris", "application/x-research-info-systems", CitationExporter.toRis(listOf(record)))
            "BIBTEX" -> Triple("citation_${record.eprintId ?: "rama"}.bib", "application/x-bibtex", CitationExporter.toBibTex(listOf(record)))
            else -> Triple("citation_${record.eprintId ?: "rama"}.csv", "text/csv", CitationExporter.toCsv(listOf(record)))
        }
        val ok = ExternalIntentHelper.shareTextFile(getApplication(), fileName, mime, content)
        if (!ok) _statusMessage.value = "Tidak dapat membagikan file sitasi."
    }

    // ---- Portal ----
    fun probePortalHttps() {
        viewModelScope.launch {
            _portalProbeMessage.value = "Memeriksa HTTPS…"
            when (val res = container.portalEngine.probePortalHttps()) {
                is AppResult.Success -> _portalProbeMessage.value = res.data
                is AppResult.Failure -> {
                    _portalProbeMessage.value = res.error.userMessage
                    if (res.error is AppError.InsecureTransportRequiresConsent && !settings.value.allowPortalHttp) {
                        _showHttpConsentDialog.value = true
                    }
                }
            }
        }
    }

    fun dismissHttpConsentDialog() {
        _showHttpConsentDialog.value = false
    }

    fun acceptPortalHttpConsent() {
        _showHttpConsentDialog.value = false
        setAllowPortalHttp(true)
        _portalProbeMessage.value = "HTTP tidak terenkripsi diizinkan atas persetujuan pengguna."
    }

    fun importSelectorToml(tomlContent: String, sampleHtml: String? = null) {
        if (tomlContent.length > 262_144) {
            _statusMessage.value = "File profil selector terlalu besar (maksimal 256 KB)."
            return
        }
        lastImportedTomlRaw = tomlContent
        val report = container.portalEngine.inspectTomlProfile(tomlContent, sampleHtml)
        _portalProfile.value = report.profile
        _portalTomlDiagnostic.value = report
        _statusMessage.value = report.summaryMessage
    }

    fun previewPortalSelectorWithHtml(sampleHtml: String) {
        val raw = lastImportedTomlRaw ?: run {
            _statusMessage.value = "Impor file .toml kustom terlebih dahulu."
            return
        }
        val report = container.portalEngine.inspectTomlProfile(raw, sampleHtml)
        _portalProfile.value = report.profile
        _portalTomlDiagnostic.value = report
        _statusMessage.value = report.summaryMessage
    }

    // ---- Schedule & GPA ----
    fun addScheduleEntry(
        courseCode: String,
        courseName: String,
        day: DayOfWeekId,
        startTime: String,
        endTime: String,
        room: String,
        lecturer: String
    ) {
        if (courseName.isBlank()) return
        viewModelScope.launch {
            container.academicRepository.saveSchedule(
                ScheduleEntry(
                    courseCode = courseCode.trim(),
                    courseName = courseName.trim(),
                    dayOfWeek = day,
                    startTime = startTime.trim().ifBlank { null },
                    endTime = endTime.trim().ifBlank { null },
                    room = room.trim().ifBlank { null },
                    lecturer = lecturer.trim().ifBlank { null }
                )
            )
            _statusMessage.value = "Jadwal disimpan lokal."
        }
    }

    fun updateScheduleEntry(entry: ScheduleEntry) {
        if (entry.courseName.isBlank()) return
        viewModelScope.launch {
            container.academicRepository.saveSchedule(entry)
            _statusMessage.value = "Jadwal diperbarui."
        }
    }

    fun importScheduleRaw(rawContent: String, fileName: String) {
        viewModelScope.launch {
            val result = id.ac.unimal.unimalone.academic.ScheduleImportParser.parseAuto(rawContent, fileName)
            if (result.entries.isEmpty()) {
                _statusMessage.value = result.warnings.firstOrNull() ?: "Tidak ada jadwal valid ditemukan."
                return@launch
            }
            for (entry in result.entries) {
                container.academicRepository.saveSchedule(entry)
            }
            val skipNote = if (result.skippedRows > 0) " (${result.skippedRows} dilewati)" else ""
            val warnNote = if (result.warnings.isNotEmpty()) " · ${result.warnings.first()}" else ""
            _statusMessage.value = "Berhasil impor ${result.entries.size} jadwal ${result.formatDetected}$skipNote$warnNote"
        }
    }

    fun deleteScheduleEntry(id: Long) {
        viewModelScope.launch { container.academicRepository.deleteSchedule(id) }
    }

    fun addGpaCourse(name: String, credits: Int, grade: String, semester: String, code: String = "") {
        if (name.isBlank()) return
        val newItem = GpaCourseItem(
            id = UUID.randomUUID().toString(),
            courseCode = code.trim(),
            courseName = name.trim(),
            credits = credits.coerceIn(1, 24),
            letterGrade = grade,
            semester = semester.trim().ifBlank { "Semester 1" }
        )
        _activeGpaCourses.value = _activeGpaCourses.value + newItem
    }

    fun removeGpaCourse(id: String) {
        _activeGpaCourses.value = _activeGpaCourses.value.filterNot { it.id == id }
    }

    fun setRetakePolicy(policy: RetakePolicy) {
        _retakePolicy.value = policy
    }

    fun resetGpaCalculator() {
        _activeGpaCourses.value = emptyList()
    }

    fun saveActiveGpaScenario(name: String) {
        if (name.isBlank() || _activeGpaCourses.value.isEmpty()) return
        viewModelScope.launch {
            container.academicRepository.saveGpaScenario(
                GpaScenario(
                    name = name.trim(),
                    retakePolicy = _retakePolicy.value,
                    courses = _activeGpaCourses.value
                )
            )
            _statusMessage.value = "Skenario IPS/IPK disimpan."
        }
    }

    fun loadGpaScenario(scenario: GpaScenario) {
        _activeGpaCourses.value = scenario.courses
        _retakePolicy.value = scenario.retakePolicy
        _statusMessage.value = "Skenario '${scenario.name}' dimuat."
    }

    fun deleteGpaScenario(id: Long) {
        viewModelScope.launch { container.academicRepository.deleteGpaScenario(id) }
    }

    fun calculateTargetGpa(currentGpa: Double, completedSks: Int, remainingSks: Int, targetGpa: Double) {
        _targetEstimate.value = AcademicEngine.estimateTargetGpa(currentGpa, completedSks, remainingSks, targetGpa)
    }

    // ---- Cache & Diagnostics ----
    fun clearDownloadedCache() {
        viewModelScope.launch {
            val freed = container.downloadManager.clearAllDownloads()
            _selectedRecord.value?.oaiIdentifier?.let { id ->
                _selectedRecord.value = container.ramaRepository.getRecordByOaiId(id)
            }
            _statusMessage.value = "Cache lampiran dibersihkan (${freed / 1024} KB). Bookmark terlindungi."
        }
    }

    fun clearDiagnostics() {
        viewModelScope.launch {
            container.database.storageDao().clearDiagnostics()
            _statusMessage.value = "Log diagnostik dibersihkan."
        }
    }

    fun exportDiagnosticBundle() {
        viewModelScope.launch {
            val bundle = container.diagnosticLogger.exportBundleText()
            val ok = ExternalIntentHelper.shareTextFile(getApplication(), "unimal_one_diagnostics.txt", "text/plain", bundle)
            if (!ok) _statusMessage.value = "Gagal mengekspor bundle diagnostik."
        }
    }

    // ---- AI Research Assistant (Multi-turn Conversation & File Summarization) ----
    fun setAiMode(mode: AiMode) {
        _aiMode.value = mode
    }

    fun startNewAiChat() {
        aiJob?.cancel()
        aiHistory.clear()
        _aiMessages.value = emptyList()
        _aiState.value = AiUiState.Idle
        _activeAiConversationId.value = null
        activeConversationTitle = ""
        activeConversationKind = AiConversationKind.CHAT
        activeConversationOaiId = null
        activeConversationAttachment = null
        activeConversationCreatedAtMs = 0L
        nextAiSequenceIndex = 0
    }

    fun clearAiResponse() = startNewAiChat()

    fun openAiConversation(conversationId: String) {
        aiJob?.cancel()
        viewModelScope.launch {
            val loaded = container.aiHistoryRepository.loadConversation(conversationId) ?: return@launch
            aiHistory.clear()
            aiHistory.addAll(loaded.modelHistory)
            _activeAiConversationId.value = loaded.summary.id
            activeConversationTitle = loaded.summary.title
            activeConversationKind = loaded.summary.kind
            activeConversationOaiId = loaded.summary.oaiIdentifier
            activeConversationAttachment = loaded.summary.attachmentLabel
            activeConversationCreatedAtMs = loaded.summary.createdAtMs
            nextAiSequenceIndex = loaded.nextSequenceIndex
            _aiMode.value = loaded.summary.mode
            _aiMessages.value = loaded.messages
            val lastOk = loaded.messages.lastOrNull { it.role == AiChatRole.ASSISTANT && !it.isError }
            _aiState.value = if (lastOk != null) {
                AiUiState.Success(lastOk.displayText, lastOk.mode ?: loaded.summary.mode, lastOk.sources)
            } else {
                AiUiState.Idle
            }
        }
    }

    fun deleteAiConversation(conversationId: String) {
        viewModelScope.launch {
            container.aiHistoryRepository.deleteConversation(conversationId)
            if (_activeAiConversationId.value == conversationId) {
                startNewAiChat()
            }
        }
    }

    fun clearAllAiHistory() {
        viewModelScope.launch {
            container.aiHistoryRepository.clearAll()
            startNewAiChat()
        }
    }

    fun sendAiPrompt(rawPrompt: String) {
        // PII mana pun pada prompt TIDAK boleh disimpan (A-07); gate ketat di executeAiRequest + saveTurn.
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        if (container.researchAiService.containsBlockedPii(prompt)) {
            _statusMessage.value = "Hapus data sensitif (NIM, email, atau password) sebelum mengirim."
            return
        }
        val hiddenPrompt = if (aiHistory.isNotEmpty()) {
            "$prompt\n\n[Instruksi tersembunyi: Langsung jawab tanpa pengantar atau basa-basi. Hindari kata klise (konteks, krusial, holistik, komprehensif, tercermin, mencerminkan, dinamika, fundamental). Tabel dan LaTeX hanya dipakai jika benar-benar diperlukan oleh isi pertanyaan atau data, bukan dipaksakan.]"
        } else {
            prompt
        }
        if (_activeAiConversationId.value == null) {
            _activeAiConversationId.value = UUID.randomUUID().toString()
            activeConversationTitle = prompt.take(80)
            activeConversationKind = AiConversationKind.CHAT
            activeConversationOaiId = null
            activeConversationAttachment = null
            activeConversationCreatedAtMs = System.currentTimeMillis()
            nextAiSequenceIndex = 0
        }
        runAiTurn(
            visibleUserText = prompt,
            hiddenModelPrompt = hiddenPrompt,
            attachmentLabel = null,
            attachmentPayload = null
        )
    }

    fun startRamaSummary(record: RamaRecord, requestedAttachment: RamaAttachment? = null) {
        aiJob?.cancel()
        aiHistory.clear()
        _aiMessages.value = emptyList()

        val academicTitle = RamaNormalizer.toAcademicTitleCase(record.titleClean)
        val hasSavedRama = container.ramaAuthManager.hasSavedAccount()
        val initialSignedIn = container.ramaAuthManager.isSignedIn || hasSavedRama

        val candidateAttachment = requestedAttachment ?: pickBestAttachmentForAi(record, initialSignedIn)
        val attachmentLabel = candidateAttachment?.fileName

        val convId = UUID.randomUUID().toString()
        val createdAt = System.currentTimeMillis()
        _activeAiConversationId.value = convId
        activeConversationTitle = academicTitle
        activeConversationKind = AiConversationKind.SUMMARY
        activeConversationOaiId = record.oaiIdentifier
        activeConversationAttachment = attachmentLabel
        activeConversationCreatedAtMs = createdAt
        nextAiSequenceIndex = 0

        val userMsg = AiChatMessage(
            role = AiChatRole.USER,
            displayText = "Ringkas: $academicTitle",
            attachmentLabel = attachmentLabel,
            timestampMs = createdAt
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val pendingAssistant = AiChatMessage(
            id = assistantMsgId,
            role = AiChatRole.ASSISTANT,
            displayText = "",
            mode = _aiMode.value,
            isStreaming = true
        )
        _aiMessages.value = listOf(userMsg, pendingAssistant)
        _aiState.value = AiUiState.Loading

        val activeMode = _aiMode.value
        aiJob = viewModelScope.launch {
            var payload: AiAttachmentPayload? = null
            var lockedNotice: String? = null

            val isSignedIn = if (candidateAttachment != null && candidateAttachment.accessRights != AccessRights.PUBLIC) {
                container.ramaAuthManager.ensureSignedIn()
            } else {
                container.ramaAuthManager.isSignedIn
            }

            if (candidateAttachment != null) {
                val canAttemptDownload = candidateAttachment.accessRights == AccessRights.PUBLIC || isSignedIn || hasSavedRama
                val localFile = candidateAttachment.localPath?.let { File(it) }?.takeIf { it.exists() }
                val fileToRead = if (localFile != null) {
                    localFile
                } else if (canAttemptDownload) {
                    val reauthCallback: (suspend () -> Boolean)? = if (hasSavedRama) {
                        { container.ramaAuthManager.forceReauthenticate() }
                    } else {
                        null
                    }
                    when (val dl = container.downloadManager.downloadSingleAttachment(
                        oaiIdentifier = record.oaiIdentifier,
                        attachment = candidateAttachment,
                        allowRestrictedWithSession = isSignedIn,
                        onReauthenticate = reauthCallback
                    )) {
                        is AppResult.Success -> {
                            _selectedRecord.value = container.ramaRepository.getRecordByOaiId(record.oaiIdentifier)
                            dl.data
                        }
                        is AppResult.Failure -> {
                            lockedNotice = dl.error.userMessage
                            null
                        }
                    }
                } else {
                    lockedNotice = "Lampiran terkunci. Masuk ke akun RAMA untuk membaca isi dokumen lengkap."
                    null
                }

                if (fileToRead != null) {
                    payload = FileTextExtractor.loadForAi(fileToRead, candidateAttachment.extension)
                    if (payload == null) {
                        lockedNotice = "Ukuran file melebihi batas pembacaan langsung atau format tidak didukung; ringkasan disusun dari metadata & abstrak."
                    }
                }
            }

            val hiddenPrompt = buildRamaSummaryPrompt(
                record = record,
                academicTitle = academicTitle,
                hasDocument = payload != null,
                fallbackNotice = lockedNotice
            )

            executeAiRequest(
                conversationId = convId,
                conversationTitle = academicTitle,
                conversationKind = AiConversationKind.SUMMARY,
                conversationOaiId = record.oaiIdentifier,
                conversationAttachment = attachmentLabel,
                conversationCreatedAtMs = createdAt,
                sequenceStart = 0,
                userMessage = userMsg,
                assistantMsgId = assistantMsgId,
                hiddenModelPrompt = hiddenPrompt,
                attachmentPayload = payload,
                activeMode = activeMode
            )
        }
    }

    private fun pickBestAttachmentForAi(record: RamaRecord, isSignedIn: Boolean): RamaAttachment? {
        val readable = record.attachments.filter {
            it.extension.equals("pdf", true) || it.extension.equals("docx", true)
        }
        val localReady = readable.firstOrNull { !it.localPath.isNullOrBlank() && File(it.localPath).exists() }
        if (localReady != null) return localReady

        val accessible = readable.filter { it.accessRights == AccessRights.PUBLIC || isSignedIn }
        val preferred = accessible.sortedByDescending {
            val name = it.fileName.lowercase()
            when {
                "full" in name || "skripsi" in name || "tesis" in name || "artikel" in name -> 3
                "bab" in name || "isi" in name || "abstrak" in name -> 2
                else -> 1
            }
        }
        return preferred.firstOrNull() ?: readable.firstOrNull()
    }

    private fun buildRamaSummaryPrompt(
        record: RamaRecord,
        academicTitle: String,
        hasDocument: Boolean,
        fallbackNotice: String?
    ): String {
        val sb = StringBuilder()
        if (hasDocument) {
            sb.appendLine("Baca dokumen karya ilmiah terlampir lalu tulis ringkasan langsung pada intinya.")
        } else {
            sb.appendLine("Tulis ringkasan berdasarkan metadata dan abstrak di bawah ini tanpa kalimat pembuka.")
            if (!fallbackNotice.isNullOrBlank()) {
                sb.appendLine("Sampaikan singkat di bagian paling akhir: $fallbackNotice")
            }
        }
        sb.appendLine()
        sb.appendLine("Judul: $academicTitle")
        if (record.authors.isNotEmpty()) sb.appendLine("Penulis: ${record.authors.joinToString("; ") { it.display }}")
        if (!record.prodiName.isNullOrBlank()) sb.appendLine("Program Studi: ${record.prodiName}")
        if (record.publicationYear != null) sb.appendLine("Tahun: ${record.publicationYear}")
        if (!record.abstractClean.isNullOrBlank()) {
            sb.appendLine("Abstrak: ${record.abstractClean.take(4000)}")
        }
        sb.appendLine()
        sb.appendLine("Susun langsung dengan bagian berikut (tanpa kalimat pengantar mengenai cara penulisan):")
        sb.appendLine("## Inti Penelitian")
        sb.appendLine("## Masalah & Tujuan")
        sb.appendLine("## Metode")
        sb.appendLine("## Hasil Utama")
        sb.appendLine("## Keterbatasan & Saran")
        sb.appendLine("Gunakan bahasa akademis yang lugas, bukan robotik, tanpa kata klise (konteks, krusial, holistik, komprehensif, tercermin, mencerminkan, dinamika, fundamental). Tebalkan istilah atau angka penting. Gunakan tabel Markdown HANYA jika ada perbandingan data/metrik multi-baris yang benar-benar cocok ditabelkan. Gunakan LaTeX HANYA jika ada rumus/persamaan matematis aktual di sumber; angka biasa seperti persentase, tahun, atau nilai uji sederhana tetap ditulis sebagai teks biasa.")
        return sb.toString()
    }

    private fun runAiTurn(
        visibleUserText: String,
        hiddenModelPrompt: String,
        attachmentLabel: String?,
        attachmentPayload: AiAttachmentPayload?
    ) {
        val convId = _activeAiConversationId.value ?: UUID.randomUUID().toString().also {
            _activeAiConversationId.value = it
            activeConversationTitle = visibleUserText.take(80)
            activeConversationKind = AiConversationKind.CHAT
            activeConversationCreatedAtMs = System.currentTimeMillis()
            nextAiSequenceIndex = 0
        }
        val convTitle = activeConversationTitle.ifBlank { visibleUserText.take(80) }
        val convKind = activeConversationKind
        val convOaiId = activeConversationOaiId
        val convAttach = activeConversationAttachment
        val convCreatedAt = activeConversationCreatedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val seqStart = nextAiSequenceIndex

        val userMsg = AiChatMessage(
            role = AiChatRole.USER,
            displayText = visibleUserText,
            attachmentLabel = attachmentLabel
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val activeMode = _aiMode.value
        val pendingAssistant = AiChatMessage(
            id = assistantMsgId,
            role = AiChatRole.ASSISTANT,
            displayText = "",
            mode = activeMode,
            isStreaming = true
        )
        _aiMessages.value = _aiMessages.value + userMsg + pendingAssistant
        _aiState.value = AiUiState.Loading

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            executeAiRequest(
                conversationId = convId,
                conversationTitle = convTitle,
                conversationKind = convKind,
                conversationOaiId = convOaiId,
                conversationAttachment = convAttach,
                conversationCreatedAtMs = convCreatedAt,
                sequenceStart = seqStart,
                userMessage = userMsg,
                assistantMsgId = assistantMsgId,
                hiddenModelPrompt = hiddenModelPrompt,
                attachmentPayload = attachmentPayload,
                activeMode = activeMode
            )
        }
    }

    private suspend fun executeAiRequest(
        conversationId: String,
        conversationTitle: String,
        conversationKind: AiConversationKind,
        conversationOaiId: String?,
        conversationAttachment: String?,
        conversationCreatedAtMs: Long,
        sequenceStart: Int,
        userMessage: AiChatMessage,
        assistantMsgId: String,
        hiddenModelPrompt: String,
        attachmentPayload: AiAttachmentPayload?,
        activeMode: AiMode
    ) {
        val historySnapshot = aiHistory.toList()
        if (container.researchAiService.containsBlockedPii(hiddenModelPrompt)) {
            val blockedText = "Hapus data sensitif (NIM, email, atau password) sebelum mengirim."
            updateAssistantMessage(assistantMsgId) {
                it.copy(displayText = blockedText, isStreaming = false, isError = true)
            }
            _aiState.value = AiUiState.Error(blockedText)
            return
        }
        // A-07: lampiran teks hasil ekstraksi (file picker) dipindai sebelum dikirim;
        // PdfBytes (PDF biner) tidak dipindai isinya - jalur dokumen pengguna sendiri (mis. ringkasan RAMA).
        val attachmentText = (attachmentPayload as? AiAttachmentPayload.ExtractedText)?.text
        if (attachmentText != null && container.researchAiService.containsBlockedPii(attachmentText)) {
            val blockedText = "Lampiran berisi data sensitif (NIM, email, atau password) dan tidak dikirim."
            updateAssistantMessage(assistantMsgId) {
                it.copy(displayText = blockedText, isStreaming = false, isError = true)
            }
            _aiState.value = AiUiState.Error(blockedText)
            return
        }
        val userContent = container.researchAiService.buildUserContent(hiddenModelPrompt, attachmentPayload)
        try {
            val result = container.researchAiService.generateChatStream(
                history = historySnapshot,
                userPrompt = hiddenModelPrompt,
                attachment = attachmentPayload,
                mode = activeMode
            ) { update ->
                if (update.text.isNotEmpty()) {
                    _aiState.value = AiUiState.Streaming(update.text, update.sources)
                    updateAssistantMessage(assistantMsgId) {
                        it.copy(
                            displayText = update.text,
                            sources = update.sources,
                            isStreaming = true,
                            isError = false
                        )
                    }
                }
            }
            if (result.text.isNotBlank()) {
                val finalAssistant = AiChatMessage(
                    id = assistantMsgId,
                    role = AiChatRole.ASSISTANT,
                    displayText = result.text,
                    sources = result.sources,
                    mode = activeMode,
                    isStreaming = false,
                    isError = false
                )
                aiHistory.add(userContent)
                aiHistory.add(content(role = "model") { text(result.text) })
                nextAiSequenceIndex = sequenceStart + 2
                _aiState.value = AiUiState.Success(result.text, activeMode, result.sources)
                updateAssistantMessage(assistantMsgId) { finalAssistant }

                runCatching {
                    container.aiHistoryRepository.saveTurn(
                        conversationId = conversationId,
                        title = conversationTitle,
                        kind = conversationKind,
                        oaiIdentifier = conversationOaiId,
                        attachmentLabel = conversationAttachment,
                        mode = activeMode,
                        userMessage = userMessage,
                        hiddenUserPrompt = hiddenModelPrompt,
                        assistantMessage = finalAssistant,
                        sequenceStart = sequenceStart,
                        createdAtMs = conversationCreatedAtMs
                    )
                }.onFailure { err ->
                    container.diagnosticLogger.log("WARN", "AI_HISTORY", "Save failed: ${err.javaClass.simpleName}")
                }
            } else {
                val err = "Respons kosong. Silakan coba lagi."
                _aiState.value = AiUiState.Error(err)
                updateAssistantMessage(assistantMsgId) {
                    it.copy(displayText = err, isStreaming = false, isError = true)
                }
            }
        } catch (_: TimeoutCancellationException) {
            val err = "Permintaan habis waktu. Coba lagi atau pilih mode Cepat."
            _aiState.value = AiUiState.Error(err)
            updateAssistantMessage(assistantMsgId) {
                it.copy(displayText = err, isStreaming = false, isError = true)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            container.diagnosticLogger.log("ERROR", "AI", "Inference error type=${e.javaClass.simpleName}")
            val err = e.localizedMessage ?: "Layanan Asisten Riset tidak dapat dihubungi."
            _aiState.value = AiUiState.Error(err)
            updateAssistantMessage(assistantMsgId) {
                it.copy(displayText = err, isStreaming = false, isError = true)
            }
        }
    }

    private fun updateAssistantMessage(
        messageId: String,
        transform: (AiChatMessage) -> AiChatMessage
    ) {
        _aiMessages.value = _aiMessages.value.map { msg ->
            if (msg.id == messageId) transform(msg) else msg
        }
    }
}
