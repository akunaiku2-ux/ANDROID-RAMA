/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.domain

/**
 * Model domain bersih buat record RAMA, status akses lampiran, nama penulis, dan metadata — bebas embel-embel database biar gampang dipakai lintas layer.
 */

enum class RamaStatus {
    PUBLISHED, UNPUBLISHED, SUBMITTED, IN_PRESS, UNKNOWN
}

enum class QualificationLevel {
    D3, S1, S2, S3, UNKNOWN
}

enum class AttachmentCategory {
    COVER, ABSTRACT, CHAPTER_1, REFERENCES, FULL_TEXT, GUIDE, OTHER
}

enum class AccessRights {
    PUBLIC, RESTRICTED, UNKNOWN
}

enum class AttachmentTier {
    FULL_PDF, PARTIAL, METADATA_ONLY
}

enum class MetadataSource {
    UKETD_DC, OAI_DC
}

data class PersonName(
    val raw: String,
    val display: String
)

data class Subject(
    val code: String,
    val label: String
)

data class RamaAttachment(
    val remoteId: String?,
    val docSlot: Int?,
    val url: String,
    val fileName: String,
    val extension: String,
    val category: AttachmentCategory,
    val accessRights: AccessRights,
    val localPath: String? = null,
    val localSizeBytes: Long? = null
)

data class RamaRecord(
    val oaiIdentifier: String,
    val eprintId: Long?,
    val datestampUtc: String,
    val isDeleted: Boolean,
    val status: RamaStatus,
    val recordType: String,
    val qualificationLevel: QualificationLevel?,
    val qualificationName: String?,
    val prodiCode: String?,
    val prodiName: String?,
    val titleRaw: String,
    val titleClean: String,
    val titleIsOcrNoisy: Boolean,
    val abstractRaw: String?,
    val abstractClean: String?,
    val authors: List<PersonName>,
    val advisors: List<PersonName>,
    val subjects: List<Subject>,
    val setSpecs: List<String>,
    val dateRaw: String?,
    val issuedRaw: String?,
    val publicationYear: Int?,
    val eprintUrl: String?,
    val attachments: List<RamaAttachment>,
    val tier: AttachmentTier,
    val source: MetadataSource,
    val isBookmarked: Boolean = false
)

data class RamaSet(
    val setSpecRaw: String,
    val setSpecDecoded: String,
    val setName: String
)

enum class SyncMode {
    QUICK_90_DAYS, INCREMENTAL, FULL
}

enum class SyncStatus {
    IDLE, RUNNING, PAUSED, COMPLETED, CANCELLED, ERROR
}

data class RamaSyncState(
    val watermarkDatestampUtc: String? = null,
    val resumptionToken: String? = null,
    val resumptionExpiresAtUtc: String? = null,
    val lastSyncAtUtc: String? = null,
    val lastSyncMode: SyncMode? = null,
    val totalLocalRecords: Int = 0
)

data class RamaSyncProgress(
    val status: SyncStatus = SyncStatus.IDLE,
    val mode: SyncMode = SyncMode.QUICK_90_DAYS,
    val pagesProcessed: Int = 0,
    val recordsAdded: Int = 0,
    val recordsUpdated: Int = 0,
    val recordsDeleted: Int = 0,
    val lastSyncedAtUtc: String? = null,
    val lastErrorMessage: String? = null,
    val activeMetadataPrefix: String = "uketd_dc"
)

enum class RamaSortOption {
    NEWEST_YEAR, OLDEST_YEAR, TITLE_ASC, RECENTLY_UPDATED
}

data class RamaSearchQuery(
    val text: String = "",
    val publishedOnly: Boolean = true,
    val level: QualificationLevel? = null,
    val facultyName: String? = null,
    val prodiName: String? = null,
    val year: Int? = null,
    val tier: AttachmentTier? = null,
    val accessRights: AccessRights? = null,
    val extensionFilter: String? = null,
    val bookmarkedOnly: Boolean = false,
    val advisorQuery: String? = null,
    val sort: RamaSortOption = RamaSortOption.NEWEST_YEAR,
    val limit: Int = 50,
    val offset: Int = 0
)

data class RamaSearchResult(
    val records: List<RamaRecord>,
    val totalCount: Int,
    val availableFaculties: List<String> = emptyList(),
    val availableProdi: List<String> = emptyList(),
    val availableYears: List<Int> = emptyList(),
    val ftsEngine: String = "FTS5",
    val yearsFromWeb: Boolean = false,
    val isLoadingLiveYears: Boolean = false,
    val isLoadingLiveRecords: Boolean = false,
    val liveDiagnostic: String? = null,
    val liveHasMore: Boolean = false,
    val liveTotalCount: Int = 0
)

enum class PortalParseStatus {
    UNVERIFIED_DEFAULT, VERIFIED, PROFILE_INVALID, LAYOUT_CHANGED, PARSER_ERROR
}

data class PortalPageSelector(
    val pageName: String,
    val tableSelector: String,
    val headerSelector: String,
    val rowSelector: String,
    val expectedColumnCount: Int,
    val dateFormat: String,
    val numberFormat: String,
    val gradeScale: String,
    val verified: Boolean
)

data class PortalSelectorProfile(
    val profileVersion: String,
    val status: PortalParseStatus,
    val verifiedDate: String,
    val allowedHost: String,
    val allowedUrlPattern: String,
    val notes: String,
    val pages: Map<String, PortalPageSelector>
)

data class PortalSnapshot(
    val id: Long = 0,
    val pageType: String,
    val capturedAtUtc: String,
    val parserStatus: PortalParseStatus,
    val summary: String,
    val isStale: Boolean = false
)

enum class DayOfWeekId(val labelId: String, val labelEn: String, val order: Int) {
    MONDAY("Senin", "Monday", 1),
    TUESDAY("Selasa", "Tuesday", 2),
    WEDNESDAY("Rabu", "Wednesday", 3),
    THURSDAY("Kamis", "Thursday", 4),
    FRIDAY("Jumat", "Friday", 5),
    SATURDAY("Sabtu", "Saturday", 6),
    SUNDAY("Minggu", "Sunday", 7)
}

data class ScheduleEntry(
    val id: Long = 0,
    val courseCode: String,
    val courseName: String,
    val dayOfWeek: DayOfWeekId,
    val startTime: String?, // HH:mm in WIB
    val endTime: String?,   // HH:mm in WIB
    val room: String?,
    val lecturer: String?,
    val sourceLabel: String = "Manual"
)

data class ScheduleConflict(
    val first: ScheduleEntry,
    val second: ScheduleEntry,
    val reason: String
)

data class CourseEntry(
    val id: Long = 0,
    val semester: String,
    val courseCode: String,
    val courseName: String,
    val credits: Int,
    val isOfficial: Boolean = false
)

data class GradeEntry(
    val id: Long = 0,
    val semester: String,
    val courseCode: String,
    val courseName: String,
    val credits: Int,
    val letterGrade: String,
    val numericWeight: Double,
    val isOfficial: Boolean = false
)

data class GradeDiff(
    val semester: String,
    val courseCode: String,
    val courseName: String,
    val oldGrade: String?,
    val newGrade: String?,
    val changeType: String
)

enum class RetakePolicy {
    LATEST, HIGHEST
}

data class GpaCourseItem(
    val id: String,
    val courseCode: String = "",
    val courseName: String,
    val credits: Int,
    val letterGrade: String,
    val semester: String = "Semester 1"
)

data class GpaScenario(
    val id: Long = 0,
    val name: String,
    val retakePolicy: RetakePolicy = RetakePolicy.HIGHEST,
    val courses: List<GpaCourseItem> = emptyList(),
    val updatedAtUtc: String = ""
)

data class GpaResult(
    val gpa: Double,
    val totalCredits: Int,
    val totalQualityPoints: Double,
    val semesterBreakdown: Map<String, Double>
)

data class TargetGpaEstimate(
    val requiredAverage: Double,
    val isAchievable: Boolean,
    val maxPossibleGpa: Double,
    val explanation: String
)

data class CampusLink(
    val id: String,
    val title: String,
    val subtitleId: String,
    val subtitleEn: String,
    val url: String,
    val category: String
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK, AMOLED
}

enum class ColorPalette(val labelId: String, val labelEn: String) {
    EMERALD("Zamrud", "Emerald"),
    OCEAN("Samudra", "Ocean"),
    INDIGO("Nila", "Indigo"),
    CRIMSON("Marun", "Crimson"),
    AMBER("Emas", "Amber"),
    SAGE("Sage", "Sage"),
    PLUM("Ametis", "Plum"),
    SLATE("Monokrom", "Slate")
}

enum class AppLanguage(val code: String) {
    INDONESIAN("id"),
    ENGLISH("en")
}

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: ColorPalette = ColorPalette.EMERALD,
    val dynamicColorEnabled: Boolean = false,
    val highContrastEnabled: Boolean = false,
    val language: AppLanguage = AppLanguage.INDONESIAN,
    val appLockEnabled: Boolean = false,
    val flagSecureEnabled: Boolean = false,
    val allowPortalHttp: Boolean = false,
    val ramaRateLimitMs: Long = 1500L,
    val publishedOnlyDefault: Boolean = true,
    val wifiOnlySync: Boolean = false,
    val classRemindersEnabled: Boolean = false,
    val reminderLeadMinutes: Int = 15,
    val cacheLimitMb: Int = 512
)

enum class RamaSessionStatus {
    SIGNED_OUT, SIGNING_IN, SIGNED_IN, ERROR
}

data class RamaSessionState(
    val status: RamaSessionStatus = RamaSessionStatus.SIGNED_OUT,
    val accountLabel: String? = null,
    val username: String? = null,
    val message: String? = null
) {
    val isSignedIn: Boolean get() = status == RamaSessionStatus.SIGNED_IN
}

data class AppDiagnostic(
    val id: Long = 0,
    val timestampUtc: String,
    val severity: String,
    val subsystem: String,
    val correlationId: String,
    val messageRedacted: String
)
