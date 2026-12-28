/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone

/**
 * Kumpulan unit test inti untuk utilitas, keamanan, normalisasi RAMA, dan validasi URL — jaring pengaman biar refactor gak bikin regresi.
 */

import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.database.UnimalDatabase
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.AttachmentCategory
import id.ac.unimal.unimalone.domain.AttachmentTier
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GradeEntry
import id.ac.unimal.unimalone.domain.MetadataSource
import id.ac.unimal.unimalone.domain.PersonName
import id.ac.unimal.unimalone.domain.PortalParseStatus
import id.ac.unimal.unimalone.domain.QualificationLevel
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaStatus
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.ScheduleEntry
import id.ac.unimal.unimalone.rama.CitationExporter
import id.ac.unimal.unimalone.rama.OaiXmlParser
import id.ac.unimal.unimalone.rama.RamaFacultyMapper
import id.ac.unimal.unimalone.rama.RamaNormalizer
import id.ac.unimal.unimalone.rama.SetSpecDecoder
import id.ac.unimal.unimalone.security.AbiCompatibilityChecker
import id.ac.unimal.unimalone.security.LogRedactor
import id.ac.unimal.unimalone.security.UrlSecurityValidator
import id.ac.unimal.unimalone.security.UrlValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class UnimalCoreTests {

    @Test
    fun setSpecDecoder_handlesHexLiteralAndMixedSegments() {
        assertEquals("status=pub", SetSpecDecoder.decode("7374617475733D707562"))
        assertEquals("status=unpub", SetSpecDecoder.decode("7374617475733D756E707562"))
        assertEquals("status=submitted", SetSpecDecoder.decode("7374617475733D7375626D6974746564"))
        assertEquals("status=inpress", SetSpecDecoder.decode("7374617475733D696E7072657373"))
        assertEquals("subjects=T:TK", SetSpecDecoder.decode("7375626A656374733D54:544B"))
        assertEquals("types=thesis", SetSpecDecoder.decode("74797065733D746865736973"))
        assertEquals("driver", SetSpecDecoder.decode("driver"))
        assertEquals(RamaStatus.PUBLISHED, SetSpecDecoder.extractStatus(listOf("driver", "7374617475733D707562")))
        assertEquals(RamaStatus.SUBMITTED, SetSpecDecoder.extractStatus(listOf("7374617475733D7375626D6974746564")))
    }

    @Test
    fun normalizer_handlesDepartmentOcrNimAndPrivateUseDegree() {
        val (code, name) = RamaNormalizer.parseDepartment("KODEPRODI21101#S2_Teknik_Energi_Terbarukan")
        assertEquals("KODEPRODI21101", code)
        assertEquals("S2 Teknik Energi Terbarukan", name)

        val (cleanTitle, noisy) = RamaNormalizer.normalizeTitle("P E N G A R U H Suhu 30\uF0B0C Terhadap Biomassa")
        assertTrue(noisy)
        assertTrue(cleanTitle.contains("30°C"))

        val person = RamaNormalizer.normalizePersonName("Budi Santoso NIM : 200170001")
        assertFalse(person.display.contains("200170001"))
        assertTrue(person.display.contains("Budi Santoso"))

        assertEquals(QualificationLevel.S2, RamaNormalizer.parseQualificationLevel("S2", "Magister"))
        assertEquals(AttachmentCategory.FULL_TEXT, RamaNormalizer.classifyAttachmentCategory("2025_full_text_skripsi.pdf"))
        assertEquals(AttachmentCategory.CHAPTER_1, RamaNormalizer.classifyAttachmentCategory("bab_1_pendahuluan.pdf"))
        assertEquals(AttachmentCategory.COVER, RamaNormalizer.classifyAttachmentCategory("01_cover.pdf"))
        assertEquals(2024, RamaNormalizer.extractYear("2024-07", null, null))
        assertEquals(159L, RamaNormalizer.extractEprintId("oai::159", null))
    }

    @Test
    fun urlValidator_blocksSsrfLocalhostPrivateIpAndUnconsentedPortalHttp() {
        assertTrue(UrlSecurityValidator.validateUrl("https://rama.unimal.ac.id/cgi/oai2") is UrlValidationResult.Allowed)
        assertTrue(UrlSecurityValidator.validateUrl("http://localhost:8080/secret") is UrlValidationResult.Blocked)
        assertTrue(UrlSecurityValidator.validateUrl("http://127.0.0.1/test") is UrlValidationResult.Blocked)
        assertTrue(UrlSecurityValidator.validateUrl("http://169.254.169.254/latest/meta-data") is UrlValidationResult.Blocked)
        assertTrue(UrlSecurityValidator.validateUrl("https://evil.example.com/phish") is UrlValidationResult.Blocked)

        val portalHttpBlocked = UrlSecurityValidator.validateUrl("http://portal.unimal.ac.id/", allowPortalHttp = false)
        assertTrue(portalHttpBlocked is UrlValidationResult.Blocked && portalHttpBlocked.requiresHttpConsent)
        assertTrue(UrlSecurityValidator.validateUrl("http://portal.unimal.ac.id/", allowPortalHttp = true) is UrlValidationResult.Allowed)

        val safeName = UrlSecurityValidator.sanitizeFileName("../../etc/passwd?a=1")
        assertFalse(safeName.contains(".."))
        assertFalse(safeName.contains("/"))
    }

    @Test
    fun logRedactor_scrubsSecretsNimAndEmails() {
        val raw = "password=mySuperSecret123 NIM: 200170123 email=user@unimal.ac.id https://portal.unimal.ac.id/?token=abcdef"
        val redacted = LogRedactor.redact(raw)
        assertFalse(redacted.contains("mySuperSecret123"))
        assertFalse(redacted.contains("200170123"))
        assertFalse(redacted.contains("user@unimal.ac.id"))
        assertFalse(redacted.contains("abcdef"))
        assertTrue(LogRedactor.containsSensitiveData(raw))
    }

    @Test
    fun ftsSanitizer_blocksSqlInjectionOperators() {
        val q = UnimalDatabase.sanitizeFtsQuery("'; DROP TABLE rama_records; --")
        assertFalse(q.contains(";"))
        assertFalse(q.contains("'"))
    }

    @Test
    fun academicEngine_calculatesGpaRetakesTargetAndConflicts() {
        val courses = listOf(
            GpaCourseItem("1", "TIF101", "Algoritma", 3, "C", "Semester 1"),
            GpaCourseItem("2", "TIF101", "Algoritma", 3, "A", "Semester 3"),
            GpaCourseItem("3", "TIF102", "Basis Data", 3, "B+", "Semester 2")
        )
        val highest = AcademicEngine.calculateGpa(courses, RetakePolicy.HIGHEST)
        val latest = AcademicEngine.calculateGpa(courses, RetakePolicy.LATEST)
        assertEquals(6, highest.totalCredits)
        assertEquals(3.75, highest.gpa, 0.001)
        assertEquals(3.75, latest.gpa, 0.001)

        val emptyGpa = AcademicEngine.calculateGpa(emptyList())
        assertEquals(0.0, emptyGpa.gpa, 0.001)

        val targetOk = AcademicEngine.estimateTargetGpa(3.2, 80, 20, 3.3)
        assertTrue(targetOk.isAchievable)

        val targetImpossible = AcademicEngine.estimateTargetGpa(2.0, 100, 10, 3.9)
        assertFalse(targetImpossible.isAchievable)

        val schedules = listOf(
            ScheduleEntry(1, "A", "MK 1", DayOfWeekId.MONDAY, "08:00", "10:00", "R1", null),
            ScheduleEntry(2, "B", "MK 2", DayOfWeekId.MONDAY, "09:30", "11:00", "R2", null),
            ScheduleEntry(3, "C", "MK Incomplete", DayOfWeekId.TUESDAY, null, "12:00", null, null)
        )
        val analysis = AcademicEngine.detectScheduleConflicts(schedules)
        assertEquals(1, analysis.conflicts.size)
        assertEquals(1, analysis.incompleteEntries.size)

        val diffs = AcademicEngine.compareGradeSnapshots(
            listOf(GradeEntry(1, "2025/1", "TIF101", "Algo", 3, "B", 3.0)),
            listOf(GradeEntry(2, "2025/1", "TIF101", "Algo", 3, "A", 4.0))
        )
        assertEquals(1, diffs.size)
        assertEquals("BERUBAH", diffs.first().changeType)
    }

    @Test
    fun abiChecker_detectsArm64Correctly() {
        assertTrue(AbiCompatibilityChecker.isArm64Supported(arrayOf("arm64-v8a", "armeabi-v7a")))
        assertFalse(AbiCompatibilityChecker.isArm64Supported(arrayOf("x86_64")))
    }

    @Test
    fun academicEngine_findNextUpcomingClass_respectsWibAndWrapsWeek() {
        val entries = listOf(
            ScheduleEntry(1, "MK1", "Pagi Senin", DayOfWeekId.MONDAY, "08:00", "09:40", "R1", null),
            ScheduleEntry(2, "MK2", "Siang Senin", DayOfWeekId.MONDAY, "13:00", "14:40", "R2", null),
            ScheduleEntry(3, "MK3", "Rabu", DayOfWeekId.WEDNESDAY, "10:00", "11:40", "R3", null),
            ScheduleEntry(4, "MK4", "Incomplete", DayOfWeekId.TUESDAY, null, null, null, null)
        )
        // Monday 2026-12-28 09:00 WIB (02:00 UTC)
        val mondayMorning = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, java.util.Calendar.DECEMBER, 28, 9, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals("Siang Senin", AcademicEngine.findNextUpcomingClass(entries, mondayMorning)?.courseName)

        // Monday 2026-12-28 15:00 WIB -> next is Wednesday
        val mondayAfternoon = mondayMorning + 6 * 60 * 60 * 1000L
        assertEquals("Rabu", AcademicEngine.findNextUpcomingClass(entries, mondayAfternoon)?.courseName)

        // Thursday -> wraps to Monday 08:00
        val thursday = mondayMorning + 3 * 24 * 60 * 60 * 1000L
        assertEquals("Pagi Senin", AcademicEngine.findNextUpcomingClass(entries, thursday)?.courseName)

        // Only incomplete or empty -> null
        assertEquals(null, AcademicEngine.findNextUpcomingClass(emptyList(), mondayMorning))
    }

    @Test
    fun normalizer_toAcademicTitleCase_formatsAllCapsAndPreservesConjunctionsAndAcronyms() {
        val raw = "ANALISIS PERFORMA JARINGAN IOT DAN AI UNTUK MONITORING ENERGI DI UNIVERSITAS MALIKUSSALEH: STUDI KASUS COVID-19"
        val formatted = RamaNormalizer.toAcademicTitleCase(raw)
        assertTrue(formatted.startsWith("Analisis Performa Jaringan "))
        assertTrue(formatted.contains("IoT") || formatted.contains("IOT"))
        assertTrue(formatted.contains(" dan "))
        assertTrue(formatted.contains(" untuk "))
        assertTrue(formatted.contains(" di "))
        assertTrue(formatted.contains(": Studi Kasus "))
        assertTrue(formatted.contains("COVID-19"))
    }

    @Test
    fun citationExporter_exportsAcademicTitleAndFacultyAcrossFormats() {
        val rec = RamaRecord(
            oaiIdentifier = "oai:rama.unimal.ac.id:999",
            eprintId = 999L,
            datestampUtc = "2025-08-01T00:00:00Z",
            isDeleted = false,
            status = RamaStatus.PUBLISHED,
            recordType = "thesis",
            qualificationLevel = QualificationLevel.S1,
            qualificationName = "Sarjana",
            prodiCode = "55201",
            prodiName = "Teknik Informatika",
            titleRaw = "SISTEM INFORMASI PEMANTAUAN AIR DAN SUHU BERBASIS IOT",
            titleClean = "SISTEM INFORMASI PEMANTAUAN AIR DAN SUHU BERBASIS IOT",
            titleIsOcrNoisy = false,
            abstractRaw = "Abstrak singkat.",
            abstractClean = "Abstrak singkat.",
            authors = listOf(PersonName("Aulia Rahman", "Aulia Rahman")),
            advisors = listOf(PersonName("Dr. Budi", "Dr. Budi")),
            subjects = emptyList(),
            setSpecs = emptyList(),
            dateRaw = "2025",
            issuedRaw = "2025",
            publicationYear = 2025,
            eprintUrl = "https://rama.unimal.ac.id/999/",
            attachments = emptyList(),
            tier = AttachmentTier.METADATA_ONLY,
            source = MetadataSource.UKETD_DC
        )

        val ris = CitationExporter.toRis(listOf(rec))
        assertTrue(ris.contains("TI  - Sistem Informasi Pemantauan Air dan Suhu Berbasis"))
        assertTrue(ris.contains("Fakultas Teknik"))

        val bib = CitationExporter.toBibTex(listOf(rec))
        assertTrue(bib.contains("title = {Sistem Informasi Pemantauan Air dan Suhu Berbasis"))
        assertTrue(bib.contains("{IoT}") || bib.contains("{IOT}"))

        val csv = CitationExporter.toCsv(listOf(rec))
        assertTrue(csv.contains("faculty"))
        assertTrue(csv.contains("Fakultas Teknik"))
        assertTrue(csv.contains("Sistem Informasi Pemantauan Air dan Suhu Berbasis"))
    }

    @Test
    fun facultyMapper_mapsUnimalDepartmentsCorrectly() {
        assertEquals(RamaFacultyMapper.FACULTY_TEKNIK, RamaFacultyMapper.resolveFaculty("Teknik Informatika"))
        assertEquals(RamaFacultyMapper.FACULTY_FEB, RamaFacultyMapper.resolveFaculty("Akuntansi"))
        assertEquals(RamaFacultyMapper.FACULTY_HUKUM, RamaFacultyMapper.resolveFaculty("Ilmu Hukum"))
        assertEquals(RamaFacultyMapper.FACULTY_PERTANIAN, RamaFacultyMapper.resolveFaculty("Agroteknologi"))
        assertEquals(RamaFacultyMapper.FACULTY_KEDOKTERAN, RamaFacultyMapper.resolveFaculty("Kedokteran"))
        assertEquals(RamaFacultyMapper.FACULTY_FISIP, RamaFacultyMapper.resolveFaculty("Ilmu Komunikasi"))
        assertEquals(RamaFacultyMapper.FACULTY_FKIP, RamaFacultyMapper.resolveFaculty("Pendidikan Matematika"))
    }
}
