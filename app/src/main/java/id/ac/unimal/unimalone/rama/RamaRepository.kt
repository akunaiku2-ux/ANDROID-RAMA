/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Koordinator sinkronisasi OAI-PMH, caching lokal di Room, fallback web index, dan pencarian record RAMA biar tetap ngebut walau sinyal pas-pasan.
 */

import androidx.room.withTransaction
import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.core.Clock
import id.ac.unimal.unimalone.core.SystemClock
import id.ac.unimal.unimalone.core.formatUtcIso
import id.ac.unimal.unimalone.core.maxUtcDatestamp
import id.ac.unimal.unimalone.core.parseUtcIso
import id.ac.unimal.unimalone.database.DiagnosticLogger
import id.ac.unimal.unimalone.database.RamaAdvisorEntity
import id.ac.unimal.unimalone.database.RamaAttachmentEntity
import id.ac.unimal.unimalone.database.RamaAuthorEntity
import id.ac.unimal.unimalone.database.RamaBookmarkEntity
import id.ac.unimal.unimalone.database.RamaRecordEntity
import id.ac.unimal.unimalone.database.RamaSetEntity
import id.ac.unimal.unimalone.database.RamaSubjectEntity
import id.ac.unimal.unimalone.database.RamaSyncStateEntity
import id.ac.unimal.unimalone.database.UnimalDatabase
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.AttachmentCategory
import id.ac.unimal.unimalone.domain.AttachmentTier
import id.ac.unimal.unimalone.domain.MetadataSource
import id.ac.unimal.unimalone.domain.PersonName
import id.ac.unimal.unimalone.domain.QualificationLevel
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaSearchQuery
import id.ac.unimal.unimalone.domain.RamaSearchResult
import id.ac.unimal.unimalone.domain.RamaStatus
import id.ac.unimal.unimalone.domain.RamaSyncProgress
import id.ac.unimal.unimalone.domain.RamaSyncState
import id.ac.unimal.unimalone.domain.Subject
import id.ac.unimal.unimalone.domain.SyncMode
import id.ac.unimal.unimalone.domain.SyncStatus
import id.ac.unimal.unimalone.network.HttpClientFactory
import id.ac.unimal.unimalone.network.SecurityPolicyException
import id.ac.unimal.unimalone.network.readBoundedBytes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

internal data class RamaSyncStart(
    val resumptionToken: String?,
    val fromDatestamp: String?
)

/**
 * Titik mulai sinkronisasi RAMA (A-11 resync): token resumption hanya dipakai mode
 * INCREMENTAL dan hanya bila belum kedaluwarsa (margin 60 dtk); jendela datestamp
 * dihitung dari mode + watermark tersimpan. Dipakai saat start awal dan saat restart
 * badResumptionToken (dengan token null) agar kedua jalur konsisten.
 */
internal fun resolveRamaSyncStart(
    mode: SyncMode,
    savedToken: String?,
    tokenExpiresAtMs: Long?,
    savedWatermarkUtc: String?,
    nowMs: Long
): RamaSyncStart {
    val tokenKept = savedToken != null && mode == SyncMode.INCREMENTAL &&
        (tokenExpiresAtMs == null || tokenExpiresAtMs > nowMs + 60_000L)
    val ninetyDaysAgoUtc = formatUtcIso(nowMs - 90L * 24L * 3600L * 1000L)
    val fromDatestamp = when {
        tokenKept -> null
        mode == SyncMode.QUICK_90_DAYS -> ninetyDaysAgoUtc
        mode == SyncMode.INCREMENTAL -> savedWatermarkUtc ?: ninetyDaysAgoUtc
        else -> null
    }
    return RamaSyncStart(
        resumptionToken = if (tokenKept) savedToken else null,
        fromDatestamp = fromDatestamp
    )
}

class RamaRepository(
    private val database: UnimalDatabase,
    private val httpFactory: HttpClientFactory,
    private val diagnosticLogger: DiagnosticLogger,
    private val xmlParser: OaiXmlParser = OaiXmlParser(),
    private val clock: Clock = SystemClock(),
    private val webIndexClient: RamaWebIndexClient = RamaWebIndexClient(httpFactory),
    // Test seams (F21): endpoint & client injected only by integration tests.
    // Production always uses AppConstants.RAMA_OAI_ENDPOINT + the factory
    // campus client (allowlist, redirect cap, secret stripping).
    private val oaiEndpoint: String = AppConstants.RAMA_OAI_ENDPOINT,
    private val httpClientOverride: OkHttpClient? = null
) {
    private val dao = database.ramaDao()
    private val syncMutex = Mutex()

    private val _syncProgress = MutableStateFlow(RamaSyncProgress())
    val syncProgress: StateFlow<RamaSyncProgress> = _syncProgress.asStateFlow()

    @Volatile
    private var isPauseRequested = false

    @Volatile
    private var isCancelRequested = false

    val syncStateFlow: Flow<RamaSyncState> = combine(
        dao.observeSyncState(),
        dao.observeTotalCount()
    ) { state, count ->
        RamaSyncState(
            watermarkDatestampUtc = state?.watermarkDatestampUtc,
            resumptionToken = state?.resumptionToken,
            resumptionExpiresAtUtc = state?.resumptionExpiresAtUtc,
            lastSyncAtUtc = state?.lastSyncAtUtc,
            lastSyncMode = state?.lastSyncMode?.let { runCatching { SyncMode.valueOf(it) }.getOrNull() },
            totalLocalRecords = count
        )
    }

    val bookmarkCountFlow: Flow<Int> = dao.observeBookmarkCount()

    suspend fun search(query: RamaSearchQuery): RamaSearchResult = withContext(Dispatchers.IO) {
        val allFacets = dao.getFilterFacets()
        val scopedFacets = if (query.publishedOnly) {
            allFacets.filter { it.status == RamaStatus.PUBLISHED.name }
        } else {
            allFacets
        }

        val facultyOptions = RamaFacultyMapper.sortFaculties(
            scopedFacets.map { facet ->
                RamaFacultyMapper.resolveFaculty(
                    prodiName = facet.prodiName,
                    prodiCode = facet.prodiCode,
                    setSpecs = facet.setSpecsCsv.split(",").filter { it.isNotBlank() }
                )
            }
        )

        val effectiveFaculty = query.facultyName?.takeIf { it in facultyOptions }

        val facetsForFaculty = if (effectiveFaculty != null) {
            scopedFacets.filter { facet ->
                RamaFacultyMapper.resolveFaculty(
                    prodiName = facet.prodiName,
                    prodiCode = facet.prodiCode,
                    setSpecs = facet.setSpecsCsv.split(",").filter { it.isNotBlank() }
                ) == effectiveFaculty
            }
        } else {
            scopedFacets
        }

        val prodiOptions = facetsForFaculty
            .mapNotNull { it.prodiName?.takeIf { name -> name.isNotBlank() } }
            .distinct()
            .sorted()

        val effectiveProdi = query.prodiName?.takeIf { it in prodiOptions }

        val facetsForProdi = if (effectiveProdi != null) {
            facetsForFaculty.filter { it.prodiName == effectiveProdi }
        } else {
            facetsForFaculty
        }

        val yearOptions = facetsForProdi
            .mapNotNull { it.publicationYear }
            .distinct()
            .sortedDescending()

        val effectiveYear = query.year

        val trimmedText = query.text.trim()
        val needsFacultyOrPostFilter = effectiveFaculty != null || query.accessRights != null || query.extensionFilter != null

        val entities: List<RamaRecordEntity>
        val totalCount: Int

        if (trimmedText.isNotEmpty() && database.activeFtsEngine != "LIKE") {
            val ftsIds = database.searchFtsIds(trimmedText, 1000)
            if (ftsIds != null) {
                val allMatches = if (ftsIds.isEmpty()) emptyList() else dao.getRecordsByIds(ftsIds)
                val bookmarkChecked = allMatches.filter { entity ->
                    val entityFaculty = RamaFacultyMapper.resolveFaculty(
                        prodiName = entity.prodiName,
                        prodiCode = entity.prodiCode,
                        setSpecs = entity.setSpecsCsv.split(",").filter { it.isNotBlank() }
                    )
                    !entity.isDeleted &&
                        (!query.publishedOnly || entity.status == RamaStatus.PUBLISHED.name) &&
                        (query.level == null || entity.qualificationLevel == query.level.name) &&
                        (effectiveFaculty == null || entityFaculty == effectiveFaculty) &&
                        (effectiveProdi == null || entity.prodiName == effectiveProdi) &&
                        (effectiveYear == null || entity.publicationYear == effectiveYear) &&
                        (query.tier == null || entity.attachmentTier == query.tier.name) &&
                        (!query.bookmarkedOnly || dao.isBookmarked(entity.id))
                }
                val idOrder = ftsIds.withIndex().associate { it.value to it.index }
                val sorted = bookmarkChecked.sortedBy { idOrder[it.id] ?: Int.MAX_VALUE }
                totalCount = sorted.size
                entities = if (needsFacultyOrPostFilter) sorted else sorted.drop(query.offset).take(query.limit)
            } else {
                val fetchLimit = if (needsFacultyOrPostFilter) 5000 else query.limit
                val fetchOffset = if (needsFacultyOrPostFilter) 0 else query.offset
                val raw = dao.queryRecordsFallback(
                    publishedOnly = if (query.publishedOnly) 1 else 0,
                    level = query.level?.name,
                    prodiName = effectiveProdi,
                    year = effectiveYear,
                    tier = query.tier?.name,
                    bookmarkedOnly = if (query.bookmarkedOnly) 1 else 0,
                    advisorQuery = query.advisorQuery?.takeIf { it.isNotBlank() },
                    likeQuery = trimmedText,
                    sortOrder = query.sort.name,
                    limit = fetchLimit,
                    offset = fetchOffset
                )
                entities = raw
                totalCount = dao.countRecordsFallback(
                    publishedOnly = if (query.publishedOnly) 1 else 0,
                    level = query.level?.name,
                    prodiName = effectiveProdi,
                    year = effectiveYear,
                    tier = query.tier?.name,
                    bookmarkedOnly = if (query.bookmarkedOnly) 1 else 0,
                    advisorQuery = query.advisorQuery?.takeIf { it.isNotBlank() },
                    likeQuery = trimmedText
                )
            }
        } else {
            val fetchLimit = if (needsFacultyOrPostFilter) 5000 else query.limit
            val fetchOffset = if (needsFacultyOrPostFilter) 0 else query.offset
            entities = dao.queryRecordsFallback(
                publishedOnly = if (query.publishedOnly) 1 else 0,
                level = query.level?.name,
                prodiName = effectiveProdi,
                year = effectiveYear,
                tier = query.tier?.name,
                bookmarkedOnly = if (query.bookmarkedOnly) 1 else 0,
                advisorQuery = query.advisorQuery?.takeIf { it.isNotBlank() },
                likeQuery = trimmedText.ifBlank { null },
                sortOrder = query.sort.name,
                limit = fetchLimit,
                offset = fetchOffset
            )
            totalCount = dao.countRecordsFallback(
                publishedOnly = if (query.publishedOnly) 1 else 0,
                level = query.level?.name,
                prodiName = effectiveProdi,
                year = effectiveYear,
                tier = query.tier?.name,
                bookmarkedOnly = if (query.bookmarkedOnly) 1 else 0,
                advisorQuery = query.advisorQuery?.takeIf { it.isNotBlank() },
                likeQuery = trimmedText.ifBlank { null }
            )
        }

        val facultyFilteredEntities = if (effectiveFaculty != null) {
            entities.filter { entity ->
                RamaFacultyMapper.resolveFaculty(
                    prodiName = entity.prodiName,
                    prodiCode = entity.prodiCode,
                    setSpecs = entity.setSpecsCsv.split(",").filter { it.isNotBlank() }
                ) == effectiveFaculty
            }
        } else {
            entities
        }

        val hydrated: List<RamaRecord>
        val effectiveTotal: Int
        if (query.accessRights != null || query.extensionFilter != null) {
            val filtered = facultyFilteredEntities.map { hydrate(it) }.filter { rec ->
                (query.accessRights == null || rec.attachments.any { it.accessRights == query.accessRights }) &&
                    (query.extensionFilter == null || rec.attachments.any { it.extension.equals(query.extensionFilter, true) })
            }
            effectiveTotal = filtered.size
            hydrated = filtered.drop(query.offset).take(query.limit)
        } else if (effectiveFaculty != null) {
            effectiveTotal = facultyFilteredEntities.size
            hydrated = facultyFilteredEntities.drop(query.offset).take(query.limit).map { hydrate(it) }
        } else {
            effectiveTotal = totalCount
            hydrated = facultyFilteredEntities.map { hydrate(it) }
        }

        RamaSearchResult(
            records = hydrated,
            totalCount = effectiveTotal,
            availableFaculties = facultyOptions,
            availableProdi = prodiOptions,
            availableYears = yearOptions,
            ftsEngine = database.activeFtsEngine
        )
    }

    suspend fun getRecordByOaiId(oaiId: String): RamaRecord? = withContext(Dispatchers.IO) {
        dao.getByOaiId(oaiId)?.let { hydrate(it) }
    }

    suspend fun fetchRealtimeYears(
        facultyName: String?,
        prodiName: String?,
        forceRefresh: Boolean = false
    ): RamaWebYearsSnapshot = webIndexClient.fetchYearsForFilter(facultyName, prodiName, forceRefresh)

    suspend fun fetchRealtimeDivisions(forceRefresh: Boolean = false): List<RamaDivisionEntry> =
        webIndexClient.fetchDivisions(forceRefresh)

    suspend fun fetchRealtimeRecordsForYear(
        facultyName: String?,
        prodiName: String?,
        year: Int,
        forceRefresh: Boolean = false
    ): List<RamaRecord> = webIndexClient.fetchLiveRecords(facultyName, prodiName, year, forceRefresh)

    suspend fun fetchRealtimeRecordsPage(
        facultyName: String?,
        prodiName: String?,
        year: Int,
        page: Int,
        pageSize: Int = 25,
        forceRefresh: Boolean = false
    ): RamaLivePageResult = webIndexClient.fetchLiveRecordsPage(
        facultyName = facultyName,
        prodiName = prodiName,
        year = year,
        page = page,
        pageSize = pageSize,
        forceRefresh = forceRefresh
    )

    suspend fun cacheLiveRecordsOffline(records: List<RamaRecord>): Int = withContext(Dispatchers.IO) {
        if (records.isEmpty()) return@withContext 0
        val (inserted, updated, _) = persistPageTransactional(records)
        inserted + updated
    }

    suspend fun fetchRecordDetailLive(oaiIdentifier: String): RamaRecord? = withContext(Dispatchers.IO) {
        val prefixes = listOf("uketd_dc" to MetadataSource.UKETD_DC, "oai_dc" to MetadataSource.OAI_DC)
        for ((prefix, source) in prefixes) {
            val url = oaiEndpoint.toHttpUrl().newBuilder()
                .addQueryParameter("verb", "GetRecord")
                .addQueryParameter("identifier", oaiIdentifier)
                .addQueryParameter("metadataPrefix", prefix)
                .build()
                .toString()
            val response = executeGet(url, AppConstants.MAX_OAI_XML_BYTES)
            if (response is AppResult.Success) {
                val parsed = xmlParser.parseListRecords(ByteArrayInputStream(response.data), source)
                if (parsed is AppResult.Success && parsed.data.records.isNotEmpty()) {
                    val rec = parsed.data.records.first()
                    if (!rec.isDeleted) {
                        persistPageTransactional(listOf(rec))
                        return@withContext dao.getByOaiId(rec.oaiIdentifier)?.let { hydrate(it) } ?: rec
                    }
                }
            }
        }
        dao.getByOaiId(oaiIdentifier)?.let { hydrate(it) }
    }

    fun clearWebIndexCache() {
        webIndexClient.clearCaches()
    }

    suspend fun getRecordsByAdvisor(advisorName: String): List<RamaRecord> = withContext(Dispatchers.IO) {
        dao.getRecordsByAdvisorExact(advisorName).map { hydrate(it) }
    }

    suspend fun toggleBookmark(oaiId: String): Boolean = withContext(Dispatchers.IO) {
        val entity = dao.getByOaiId(oaiId) ?: return@withContext false
        val currently = dao.isBookmarked(entity.id)
        if (currently) {
            dao.deleteBookmark(entity.id)
            false
        } else {
            dao.insertBookmark(RamaBookmarkEntity(entity.id, clock.nowUtcIso()))
            true
        }
    }

    fun requestPause() {
        isPauseRequested = true
    }

    fun requestCancel() {
        isCancelRequested = true
    }

    suspend fun runSync(
        mode: SyncMode,
        delayMs: Long = AppConstants.DEFAULT_SYNC_DELAY_MS
    ): AppResult<RamaSyncProgress> = withContext(Dispatchers.IO) {
        if (!syncMutex.tryLock()) {
            return@withContext AppResult.Failure(AppError.UnexpectedFailure("Sinkronisasi RAMA sedang berjalan."))
        }

        isPauseRequested = false
        isCancelRequested = false
        val enforcedDelay = delayMs.coerceAtLeast(AppConstants.MIN_SYNC_DELAY_MS)
        var metadataPrefix = "uketd_dc"
        var formatFallbackUsed = false

        var added = 0
        var updated = 0
        var deleted = 0
        var pages = 0

        try {
            val savedState = dao.getSyncState()
            val syncStart = resolveRamaSyncStart(
                mode = mode,
                savedToken = savedState?.resumptionToken,
                tokenExpiresAtMs = savedState?.resumptionExpiresAtUtc?.let { parseUtcIso(it) },
                savedWatermarkUtc = savedState?.watermarkDatestampUtc,
                nowMs = clock.nowMillis()
            )
            var resumptionToken: String? = syncStart.resumptionToken
            var fromDatestamp: String? = syncStart.fromDatestamp

            _syncProgress.value = RamaSyncProgress(
                status = SyncStatus.RUNNING,
                mode = mode,
                pagesProcessed = 0,
                activeMetadataPrefix = metadataPrefix
            )

            // Sync sets politely before listing records (ignore noSetHierarchy)
            if (resumptionToken == null && !isCancelRequested && !isPauseRequested) {
                fetchAndSaveSets()
                delay(enforcedDelay)
            }

            var highestDatestamp = savedState?.watermarkDatestampUtc
            var badResumptionRestartCount = 0

            while (true) {
                currentCoroutineContext().ensureActive()
                if (isCancelRequested) {
                    val cancelled = _syncProgress.value.copy(status = SyncStatus.CANCELLED)
                    _syncProgress.value = cancelled
                    return@withContext AppResult.Failure(AppError.OperationCancelled())
                }
                if (isPauseRequested) {
                    val paused = _syncProgress.value.copy(status = SyncStatus.PAUSED)
                    _syncProgress.value = paused
                    return@withContext AppResult.Success(paused)
                }

                val pageUrl = buildListRecordsUrl(resumptionToken, fromDatestamp, metadataPrefix)
                val xmlBytesResult = executeGet(pageUrl, AppConstants.MAX_OAI_XML_BYTES)
                if (xmlBytesResult is AppResult.Failure) {
                    val err = xmlBytesResult.error
                    _syncProgress.value = _syncProgress.value.copy(
                        status = SyncStatus.ERROR,
                        lastErrorMessage = err.userMessage
                    )
                    diagnosticLogger.log("ERROR", "RAMA_SYNC", "Fetch failed: ${err.code}")
                    return@withContext AppResult.Failure(err)
                }

                val bytes = (xmlBytesResult as AppResult.Success).data
                val parseResult = xmlParser.parseListRecords(
                    ByteArrayInputStream(bytes),
                    if (metadataPrefix == "uketd_dc") MetadataSource.UKETD_DC else MetadataSource.OAI_DC
                )

                when (parseResult) {
                    is AppResult.Failure -> {
                        when (val err = parseResult.error) {
                            is AppError.OaiNoRecordsMatch -> {
                                val done = _syncProgress.value.copy(
                                    status = SyncStatus.COMPLETED,
                                    lastSyncedAtUtc = clock.nowUtcIso()
                                )
                                _syncProgress.value = done
                                dao.saveSyncState(
                                    RamaSyncStateEntity(
                                        id = 1,
                                        watermarkDatestampUtc = highestDatestamp ?: clock.nowUtcIso(),
                                        resumptionToken = null,
                                        resumptionExpiresAtUtc = null,
                                        lastSyncAtUtc = clock.nowUtcIso(),
                                        lastSyncMode = mode.name
                                    )
                                )
                                return@withContext AppResult.Success(done)
                            }
                            is AppError.OaiBadResumptionToken -> {
                                if (badResumptionRestartCount >= 1) {
                                    _syncProgress.value = _syncProgress.value.copy(status = SyncStatus.ERROR, lastErrorMessage = err.userMessage)
                                    return@withContext AppResult.Failure(err)
                                }
                                badResumptionRestartCount++
                                // Drop stale token and restart from the correct window for this mode
                                // (recomputed now — the initial fromDatestamp may point at a stale window).
                                val restartStart = resolveRamaSyncStart(
                                    mode = mode,
                                    savedToken = null,
                                    tokenExpiresAtMs = null,
                                    savedWatermarkUtc = savedState?.watermarkDatestampUtc,
                                    nowMs = clock.nowMillis()
                                )
                                resumptionToken = restartStart.resumptionToken
                                fromDatestamp = restartStart.fromDatestamp
                                dao.saveSyncState(
                                    RamaSyncStateEntity(
                                        id = 1,
                                        watermarkDatestampUtc = savedState?.watermarkDatestampUtc,
                                        resumptionToken = null,
                                        resumptionExpiresAtUtc = null,
                                        lastSyncAtUtc = savedState?.lastSyncAtUtc,
                                        lastSyncMode = mode.name
                                    )
                                )
                                diagnosticLogger.log("WARN", "RAMA_SYNC", "badResumptionToken; cleared token and restarting from watermark")
                                delay(enforcedDelay)
                                continue
                            }
                            is AppError.MetadataFormatUnavailable -> {
                                if (!formatFallbackUsed && metadataPrefix == "uketd_dc") {
                                    formatFallbackUsed = true
                                    metadataPrefix = "oai_dc"
                                    diagnosticLogger.log("WARN", "RAMA_SYNC", "uketd_dc unavailable; falling back once to oai_dc")
                                    delay(enforcedDelay)
                                    continue
                                } else {
                                    _syncProgress.value = _syncProgress.value.copy(status = SyncStatus.ERROR, lastErrorMessage = err.userMessage)
                                    return@withContext AppResult.Failure(err)
                                }
                            }
                            else -> {
                                _syncProgress.value = _syncProgress.value.copy(status = SyncStatus.ERROR, lastErrorMessage = err.userMessage)
                                return@withContext AppResult.Failure(err)
                            }
                        }
                    }

                    is AppResult.Success -> {
                        val page = parseResult.data
                        val stats = persistPageTransactional(page.records)
                        added += stats.first
                        updated += stats.second
                        deleted += stats.third
                        pages++

                        page.records.forEach { rec ->
                            highestDatestamp = maxUtcDatestamp(highestDatestamp, rec.datestampUtc)
                        }

                        val nextToken = page.resumptionToken
                        resumptionToken = nextToken?.value
                        val nowIso = clock.nowUtcIso()

                        // Checkpoint strictly AFTER page transaction succeeds
                        dao.saveSyncState(
                            RamaSyncStateEntity(
                                id = 1,
                                watermarkDatestampUtc = if (nextToken == null) highestDatestamp ?: nowIso else savedState?.watermarkDatestampUtc,
                                resumptionToken = nextToken?.value,
                                resumptionExpiresAtUtc = nextToken?.expirationDateUtc,
                                lastSyncAtUtc = nowIso,
                                lastSyncMode = mode.name
                            )
                        )

                        _syncProgress.value = RamaSyncProgress(
                            status = SyncStatus.RUNNING,
                            mode = mode,
                            pagesProcessed = pages,
                            recordsAdded = added,
                            recordsUpdated = updated,
                            recordsDeleted = deleted,
                            lastSyncedAtUtc = nowIso,
                            activeMetadataPrefix = metadataPrefix
                        )

                        if (resumptionToken.isNullOrBlank()) {
                            val completed = _syncProgress.value.copy(status = SyncStatus.COMPLETED)
                            _syncProgress.value = completed
                            diagnosticLogger.log("INFO", "RAMA_SYNC", "Completed pages=$pages added=$added updated=$updated deleted=$deleted")
                            return@withContext AppResult.Success(completed)
                        }

                        delay(enforcedDelay)
                    }
                }
            }
            @Suppress("UNREACHABLE_CODE")
            AppResult.Failure(AppError.UnexpectedFailure())
        } catch (ce: CancellationException) {
            _syncProgress.value = _syncProgress.value.copy(status = SyncStatus.CANCELLED)
            throw ce
        } catch (e: Exception) {
            val err = mapException(e)
            _syncProgress.value = _syncProgress.value.copy(status = SyncStatus.ERROR, lastErrorMessage = err.userMessage)
            AppResult.Failure(err)
        } finally {
            syncMutex.unlock()
        }
    }

    suspend fun persistPageTransactional(records: List<RamaRecord>): Triple<Int, Int, Int> {
        var added = 0
        var updated = 0
        var deleted = 0
        val now = clock.nowUtcIso()

        database.withTransaction {
            for (record in records) {
                val existingId = dao.getIdByOaiId(record.oaiIdentifier)
                val entity = RamaRecordEntity(
                    id = existingId ?: 0,
                    oaiIdentifier = record.oaiIdentifier,
                    eprintId = record.eprintId,
                    datestampUtc = record.datestampUtc,
                    isDeleted = record.isDeleted,
                    status = record.status.name,
                    recordType = record.recordType,
                    qualificationLevel = record.qualificationLevel?.name,
                    qualificationName = record.qualificationName,
                    prodiCode = record.prodiCode,
                    prodiName = record.prodiName,
                    titleRaw = record.titleRaw,
                    titleClean = record.titleClean,
                    titleIsOcrNoisy = record.titleIsOcrNoisy,
                    abstractRaw = record.abstractRaw,
                    abstractClean = record.abstractClean,
                    setSpecsCsv = record.setSpecs.joinToString(","),
                    dateRaw = record.dateRaw,
                    issuedRaw = record.issuedRaw,
                    publicationYear = record.publicationYear,
                    eprintUrl = record.eprintUrl,
                    attachmentTier = record.tier.name,
                    metadataSource = record.source.name,
                    updatedAtUtc = now
                )
                val savedId = dao.upsertRecord(entity)
                val targetId = if (existingId != null && existingId != 0L) existingId else savedId

                val existingAttachments = dao.getAttachments(targetId)
                dao.deleteAuthors(targetId)
                dao.deleteAdvisors(targetId)
                dao.deleteSubjects(targetId)
                dao.deleteAttachments(targetId)

                if (record.isDeleted) {
                    database.deleteFtsEntry(targetId)
                    deleted++
                } else {
                    dao.insertAuthors(record.authors.mapIndexed { idx, p ->
                        RamaAuthorEntity(recordId = targetId, rawName = p.raw, displayName = p.display, position = idx)
                    })
                    dao.insertAdvisors(record.advisors.mapIndexed { idx, p ->
                        RamaAdvisorEntity(recordId = targetId, rawName = p.raw, displayName = p.display, position = idx)
                    })
                    dao.insertSubjects(record.subjects.map { s ->
                        RamaSubjectEntity(recordId = targetId, code = s.code, label = s.label)
                    })
                    dao.insertAttachments(mergePreservedAttachmentState(record.attachments, existingAttachments).map { a ->
                        RamaAttachmentEntity(
                            recordId = targetId,
                            remoteId = a.remoteId,
                            docSlot = a.docSlot,
                            url = a.url,
                            fileName = a.fileName,
                            extension = a.extension,
                            category = a.category.name,
                            accessRights = a.accessRights.name,
                            localPath = a.localPath,
                            localSizeBytes = a.localSizeBytes
                        )
                    })
                    database.updateFtsEntry(
                        recordId = targetId,
                        titleClean = record.titleClean,
                        abstractClean = record.abstractClean,
                        authorsText = record.authors.joinToString(" ") { it.display },
                        advisorsText = record.advisors.joinToString(" ") { it.display },
                        prodiName = record.prodiName,
                        subjectsText = record.subjects.joinToString(" ") { it.label }
                    )
                    if (existingId == null) added++ else updated++
                }
            }
        }
        return Triple(added, updated, deleted)
    }

    private suspend fun fetchAndSaveSets() {
        val url = oaiEndpoint.toHttpUrl().newBuilder()
            .addQueryParameter("verb", "ListSets")
            .build()
            .toString()
        val result = executeGet(url, AppConstants.MAX_OAI_XML_BYTES)
        if (result is AppResult.Success) {
            val sets = xmlParser.parseListSets(ByteArrayInputStream(result.data))
            if (sets is AppResult.Success) {
                dao.upsertSets(sets.data.map { RamaSetEntity(it.setSpecRaw, it.setSpecDecoded, it.setName) })
            }
        }
    }

    private fun buildListRecordsUrl(
        resumptionToken: String?,
        fromDatestamp: String?,
        metadataPrefix: String
    ): String {
        val builder = oaiEndpoint.toHttpUrl().newBuilder()
            .addQueryParameter("verb", "ListRecords")
        if (!resumptionToken.isNullOrBlank()) {
            // OkHttp encodes query parameter exactly once
            builder.addQueryParameter("resumptionToken", resumptionToken)
        } else {
            builder.addQueryParameter("metadataPrefix", metadataPrefix)
            if (!fromDatestamp.isNullOrBlank()) {
                builder.addQueryParameter("from", fromDatestamp)
            }
        }
        return builder.build().toString()
    }

    private fun executeGet(url: String, maxBytes: Long): AppResult<ByteArray> {
        return try {
            val request = Request.Builder().url(url).get().build()
            (httpClientOverride ?: httpFactory.client).newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return AppResult.Failure(AppError.HttpFailure(response.code))
                }
                val body = response.body ?: return AppResult.Failure(AppError.XmlParseFailure("Respons kosong."))
                AppResult.Success(readBoundedBytes(body, maxBytes))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Failure(mapException(e))
        }
    }

    private fun mapException(e: Exception): AppError {
        return when (e) {
            is SecurityPolicyException -> e.appError
            is SSLException -> AppError.TlsFailure()
            is SocketTimeoutException -> AppError.ConnectionTimeout()
            is UnknownHostException -> AppError.NetworkUnavailable()
            else -> AppError.UnexpectedFailure("Koneksi ke RAMA gagal.")
        }
    }

    private suspend fun hydrate(entity: RamaRecordEntity): RamaRecord {
        val authors = dao.getAuthors(entity.id).map { PersonName(it.rawName, it.displayName) }
        val advisors = dao.getAdvisors(entity.id).map { PersonName(it.rawName, it.displayName) }
        val subjects = dao.getSubjects(entity.id).map { Subject(it.code, it.label) }
        val attachments = dao.getAttachments(entity.id).map {
            RamaAttachment(
                remoteId = it.remoteId,
                docSlot = it.docSlot,
                url = it.url,
                fileName = it.fileName,
                extension = it.extension,
                category = runCatching { AttachmentCategory.valueOf(it.category) }.getOrDefault(AttachmentCategory.OTHER),
                accessRights = runCatching { AccessRights.valueOf(it.accessRights) }.getOrDefault(AccessRights.UNKNOWN),
                localPath = it.localPath,
                localSizeBytes = it.localSizeBytes
            )
        }
        val bookmarked = dao.isBookmarked(entity.id)
        return RamaRecord(
            oaiIdentifier = entity.oaiIdentifier,
            eprintId = entity.eprintId,
            datestampUtc = entity.datestampUtc,
            isDeleted = entity.isDeleted,
            status = runCatching { RamaStatus.valueOf(entity.status) }.getOrDefault(RamaStatus.UNKNOWN),
            recordType = entity.recordType,
            qualificationLevel = entity.qualificationLevel?.let { runCatching { QualificationLevel.valueOf(it) }.getOrNull() },
            qualificationName = entity.qualificationName,
            prodiCode = entity.prodiCode,
            prodiName = entity.prodiName,
            titleRaw = entity.titleRaw,
            titleClean = entity.titleClean,
            titleIsOcrNoisy = entity.titleIsOcrNoisy,
            abstractRaw = entity.abstractRaw,
            abstractClean = entity.abstractClean,
            authors = authors,
            advisors = advisors,
            subjects = subjects,
            setSpecs = entity.setSpecsCsv.split(",").filter { it.isNotBlank() },
            dateRaw = entity.dateRaw,
            issuedRaw = entity.issuedRaw,
            publicationYear = entity.publicationYear,
            eprintUrl = entity.eprintUrl,
            attachments = attachments,
            tier = runCatching { AttachmentTier.valueOf(entity.attachmentTier) }.getOrDefault(AttachmentTier.METADATA_ONLY),
            source = runCatching { MetadataSource.valueOf(entity.metadataSource) }.getOrDefault(MetadataSource.UKETD_DC),
            isBookmarked = bookmarked
        )
    }
}

/**
 * Parser OAI tidak pernah mengisi localPath/localSizeBytes, jadi saat halaman
 * tersimpan ulang (delete + reinsert lampiran) status "sudah terunduh" harus
 * diwariskan dari baris lama dengan URL yang sama — kalau tidak, setiap resync
 * diam-diam memutus tautan unduhan pengguna dan file di disk menjadi yatim.
 */
internal fun mergePreservedAttachmentState(
    incoming: List<RamaAttachment>,
    existing: List<RamaAttachmentEntity>
): List<RamaAttachment> {
    val downloadedByUrl = existing
        .filter { !it.localPath.isNullOrBlank() }
        .associateBy { it.url }
    if (downloadedByUrl.isEmpty()) return incoming
    return incoming.map { attachment ->
        val preserved = downloadedByUrl[attachment.url]
        if (attachment.localPath.isNullOrBlank() && preserved != null) {
            attachment.copy(
                localPath = preserved.localPath,
                localSizeBytes = preserved.localSizeBytes
            )
        } else {
            attachment
        }
    }
}
