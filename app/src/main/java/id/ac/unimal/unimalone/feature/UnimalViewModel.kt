package id.ac.unimal.unimalone.feature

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
import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.academic.ClassReminderScheduler
import id.ac.unimal.unimalone.ai.AiMode
import id.ac.unimal.unimalone.ai.AiUiState
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.app.UnimalOneApplication
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GpaScenario
import id.ac.unimal.unimalone.domain.PortalSelectorProfile
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaSearchQuery
import id.ac.unimal.unimalone.domain.RamaSearchResult
import id.ac.unimal.unimalone.domain.RamaSyncProgress
import id.ac.unimal.unimalone.domain.RamaSyncState
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.ScheduleEntry
import id.ac.unimal.unimalone.domain.SyncMode
import id.ac.unimal.unimalone.domain.TargetGpaEstimate
import id.ac.unimal.unimalone.domain.ThemeMode
import id.ac.unimal.unimalone.rama.CitationExporter
import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.AccountSummary
import kotlinx.coroutines.CancellationException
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

    private val _pdfFileToView = MutableStateFlow<File?>(null)
    val pdfFileToView: StateFlow<File?> = _pdfFileToView.asStateFlow()

    private val _portalProfile = MutableStateFlow(container.portalEngine.loadDefaultProfile())
    val portalProfile: StateFlow<PortalSelectorProfile> = _portalProfile.asStateFlow()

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

    // AI Research Assistant state (Public data only)
    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _aiMode = MutableStateFlow(AiMode.GENERAL)
    val aiMode: StateFlow<AiMode> = _aiMode.asStateFlow()

    private var searchJob: Job? = null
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
    fun setDynamicColor(enabled: Boolean) { viewModelScope.launch { container.settingsRepository.setDynamicColor(enabled) } }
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
            if (service == AccountService.PORTAL && makeActive) {
                container.httpClientFactory.clearPortalSession()
            }
            refreshAccountsState()
            _statusMessage.value = if (id == null) {
                "Akun ${service.displayName} disimpan terenkripsi."
            } else {
                "Akun ${service.displayName} diperbarui."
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
            if (service == AccountService.PORTAL) {
                container.httpClientFactory.clearPortalSession()
            }
            refreshAccountsState()
            val active = _accounts.value.firstOrNull { it.id == accountId }
            _statusMessage.value = "Akun aktif ${service.displayName}: ${active?.label ?: "terpilih"}."
        }
    }

    fun deleteAccount(accountId: String) {
        val target = _accounts.value.firstOrNull { it.id == accountId }
        if (container.credentialStore.deleteAccount(accountId)) {
            if (target?.service == AccountService.PORTAL) {
                container.httpClientFactory.clearPortalSession()
            }
            refreshAccountsState()
            _statusMessage.value = "Akun dihapus dari brankas lokal."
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
    }

    fun filterRamaBookmarked() {
        _searchQuery.value = _searchQuery.value.copy(bookmarkedOnly = true, offset = 0)
        executeSearch(append = false)
    }

    fun clearStoredCredentials() {
        container.credentialStore.clearCredentials()
        container.httpClientFactory.clearPortalSession()
        refreshAccountsState()
        _statusMessage.value = "Kredensial & sesi lokal telah dihapus."
    }

    // ---- RAMA Search & Sync ----
    fun updateSearchQuery(transform: (RamaSearchQuery) -> RamaSearchQuery) {
        _searchQuery.value = transform(_searchQuery.value).copy(offset = 0)
        executeSearch(append = false)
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
                if (append) {
                    val existing = _searchResult.value.records
                    val merged = (existing + next.records).distinctBy { it.oaiIdentifier }
                    _searchResult.value = next.copy(records = merged)
                } else {
                    _searchResult.value = next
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

    fun selectRecord(record: RamaRecord) {
        _selectedRecord.value = record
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

    fun downloadOrOpenAttachment(oaiId: String, attachment: RamaAttachment) {
        val localPath = attachment.localPath
        if (localPath != null && File(localPath).exists()) {
            val file = File(localPath)
            if (attachment.extension.equals("pdf", true)) {
                _pdfFileToView.value = file
            } else {
                val ok = ExternalIntentHelper.openDocumentViaFileProvider(
                    getApplication(),
                    file,
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                )
                if (!ok) _statusMessage.value = "Tidak ada aplikasi pembuka dokumen yang tersedia."
            }
            return
        }

        viewModelScope.launch {
            _downloadingAttachmentUrl.value = attachment.url
            val res = container.downloadManager.downloadSingleAttachment(oaiId, attachment)
            _downloadingAttachmentUrl.value = null
            when (res) {
                is AppResult.Success -> {
                    val file = res.data
                    _selectedRecord.value = container.ramaRepository.getRecordByOaiId(oaiId)
                    if (attachment.extension.equals("pdf", true)) {
                        _pdfFileToView.value = file
                    } else {
                        val ok = ExternalIntentHelper.openDocumentViaFileProvider(
                            getApplication(),
                            file,
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        )
                        if (!ok) _statusMessage.value = "Tidak ada aplikasi pembuka dokumen yang tersedia."
                    }
                }
                is AppResult.Failure -> {
                    _statusMessage.value = res.error.userMessage
                }
            }
        }
    }

    fun closePdfViewer() {
        _pdfFileToView.value = null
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

    fun importSelectorToml(tomlContent: String) {
        if (tomlContent.length > 262_144) {
            _statusMessage.value = "File profil selector terlalu besar (maksimal 256 KB)."
            return
        }
        val parsed = container.portalEngine.parseTomlProfile(tomlContent)
        _portalProfile.value = parsed
        _statusMessage.value = "Profil selector dimuat — status: ${parsed.status.name}"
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

    // ---- AI Research Assistant (Public Data Only) ----
    fun setAiMode(mode: AiMode) {
        _aiMode.value = mode
    }

    fun clearAiResponse() {
        aiJob?.cancel()
        _aiState.value = AiUiState.Idle
    }

    fun sendAiPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        if (container.researchAiService.containsBlockedPii(prompt)) {
            _aiState.value = AiUiState.Error("Terdeteksi pola mirip NIM, email, atau kata kunci sensitif. Hapus data pribadi sebelum mengirim.")
            return
        }

        val activeMode = _aiMode.value
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val result = container.researchAiService.generateStream(prompt, activeMode) { update ->
                    if (update.text.isNotEmpty()) {
                        _aiState.value = AiUiState.Streaming(update.text, update.sources)
                    }
                }
                if (result.text.isNotBlank()) {
                    _aiState.value = AiUiState.Success(result.text, activeMode, result.sources)
                } else {
                    _aiState.value = AiUiState.Error("Model mengembalikan respons kosong.")
                }
            } catch (_: TimeoutCancellationException) {
                _aiState.value = AiUiState.Error("Permintaan AI habis waktu. Coba lagi atau gunakan mode Cepat.")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                container.diagnosticLogger.log("ERROR", "AI", "Inference error type=${e.javaClass.simpleName}")
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "Gagal menghubungi layanan Gemini melalui Firebase AI Logic.")
            }
        }
    }
}
