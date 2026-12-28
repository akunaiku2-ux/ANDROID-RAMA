/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.portal

/**
 * Ngecek mesin selector TOML Portal Akademik sama parser impor jadwal kuliah biar gak salah baca jam, ruang, atau nama mata kuliah.
 */

import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.academic.ScheduleImportParser
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.PortalParseStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortalAndScheduleP2Test {

    @Test
    fun inspectTomlProfile_validTomlPassesWithMatchingSampleHtml() {
        val toml = """
            [meta]
            profile_version = "2.0.0"
            status = "VERIFIED"
            verified_date = "2026-12-01"
            allowed_host = "portal.unimal.ac.id"
            notes = "Fixture verified"

            [pages.jadwal]
            page_name = "Jadwal Kuliah"
            table_selector = "table#jadwal_tbl.data"
            header_selector = "thead th"
            row_selector = "tbody tr"
            expected_column_count = 4
            verified = true
        """.trimIndent()

        val sampleHtml = """
            <html><body>
              <table id="jadwal_tbl" class="table data">
                <tbody>
                  <tr><td>Senin</td><td>08:00</td><td>Algoritma</td><td>Lab A</td></tr>
                  <tr><td>Selasa</td><td>10:00</td><td>Basis Data</td><td>R. 201</td></tr>
                </tbody>
              </table>
            </body></html>
        """.trimIndent()

        val report = PortalSelectorEngine.inspectTomlProfileStatic(toml, sampleHtml)
        assertEquals(PortalParseStatus.VERIFIED, report.profile.status)
        assertTrue(report.canSyncScheduleOrGpa)
        assertEquals(1, report.validPageCount)
        assertEquals(2, report.pageDiagnostics.first().detectedRows)
        assertEquals(4, report.pageDiagnostics.first().detectedColumns)

        // Wrong column count in HTML must block sync
        val badHtml = """<table id="jadwal_tbl" class="data"><tr><td>A</td><td>B</td></tr></table>"""
        val badReport = PortalSelectorEngine.inspectTomlProfileStatic(toml, badHtml)
        assertFalse(badReport.canSyncScheduleOrGpa)
        assertEquals(0, badReport.validPageCount)
    }

    @Test
    fun inspectTomlProfile_rejectsFakeVerifiedWithoutSelectors() {
        val fakeToml = """
            [meta]
            profile_version = "9.9.9"
            status = "VERIFIED"

            [pages.krs]
            page_name = "KRS"
            table_selector = ""
            expected_column_count = 0
            verified = true
        """.trimIndent()

        val report = PortalSelectorEngine.inspectTomlProfileStatic(fakeToml)
        assertEquals(PortalParseStatus.PROFILE_INVALID, report.profile.status)
        assertFalse(report.canSyncScheduleOrGpa)
    }

    @Test
    fun scheduleImportParser_parsesCsvWithWarningsAndDetectsConflicts() {
        val csv = """
            Hari,Mulai,Selesai,Mata Kuliah,Kode,Ruang,Dosen
            Senin,08:00,09:40,Algoritma & Struktur Data,IF101,Lab 1,Dr. A
            Monday,09:00,10:40,Matematika Diskrit,IF102,R.202,Dr. B
            InvalidDay,10:00,11:40,Matkul Batal,IF999,,
            Rabu,13.00,14.40,Jaringan Komputer,IF201,Lab Jarkom,Dr. C
        """.trimIndent()

        val res = ScheduleImportParser.parseAuto(csv, "jadwal.csv")
        assertEquals("CSV", res.formatDetected)
        assertEquals(3, res.entries.size)
        assertEquals(1, res.skippedRows)
        assertEquals(DayOfWeekId.MONDAY, res.entries[0].dayOfWeek)
        assertEquals(DayOfWeekId.WEDNESDAY, res.entries[2].dayOfWeek)
        assertEquals("13:00", res.entries[2].startTime)

        val analysis = AcademicEngine.detectScheduleConflicts(res.entries)
        assertEquals(1, analysis.conflicts.size)
    }

    @Test
    fun scheduleImportParser_parsesIcsWithUtcToWibAndByDay() {
        val ics = """
            BEGIN:VCALENDAR
            VERSION:2.0
            BEGIN:VEVENT
            SUMMARY:Rekayasa Perangkat Lunak
            DTSTART:20260907T010000Z
            DTEND:20260907T024000Z
            RRULE:FREQ=WEEKLY;BYDAY=MO,TH
            LOCATION:Gedung Teknik B2
            DESCRIPTION:Dr. Budi Santoso
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val res = ScheduleImportParser.parseAuto(ics, "kuliah.ics")
        assertEquals("ICS", res.formatDetected)
        assertEquals(2, res.entries.size)
        assertEquals("08:00", res.entries[0].startTime) // 01:00 UTC == 08:00 WIB
        assertEquals("09:40", res.entries[0].endTime)
        assertEquals(DayOfWeekId.MONDAY, res.entries[0].dayOfWeek)
        assertEquals(DayOfWeekId.THURSDAY, res.entries[1].dayOfWeek)
        assertEquals("Gedung Teknik B2", res.entries[0].room)
    }
}
