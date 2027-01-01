/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.academic

/**
 * Logika pengingat kelas (A-11): jendela pengingat (0, lead] menit pada hari yang sama,
 * dan pemetaan hari Calendar ke nama enum jadwal. Murni, tanpa WorkManager.
 */

import id.ac.unimal.unimalone.database.ScheduleEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ClassReminderLogicTest {

    private fun entry(day: String, start: String?) = ScheduleEntryEntity(
        courseCode = "CS101",
        courseName = "Algoritma",
        dayOfWeek = day,
        startTime = start,
        endTime = null,
        room = "A1",
        lecturer = null
    )

    @Test
    fun remindersFireInsideLeadWindowOnly() {
        val schedules = listOf(entry("MONDAY", "09:00"))
        // now 08:50 -> diff 10 <= lead 15: fire
        assertEquals(1, dueReminders(schedules, 8 * 60 + 50, "MONDAY", 15).size)
        // diff == lead exactly: fire
        assertEquals(1, dueReminders(schedules, 8 * 60 + 45, "MONDAY", 15).size)
        // diff == lead + 1: too early
        assertTrue(dueReminders(schedules, 8 * 60 + 44, "MONDAY", 15).isEmpty())
        // diff == 0: class is starting now, not "upcoming"
        assertTrue(dueReminders(schedules, 9 * 60, "MONDAY", 15).isEmpty())
        // already started: no fire
        assertTrue(dueReminders(schedules, 9 * 60 + 5, "MONDAY", 15).isEmpty())
    }

    @Test
    fun remindersOnlyForTodayWithParseableStart() {
        val schedules = listOf(
            entry("TUESDAY", "09:00"),   // wrong day
            entry("MONDAY", null),       // no start time
            entry("MONDAY", "9:00"),     // single-digit hour still parses (1..2 digit hour)
            entry("MONDAY", "09:0x")     // malformed
        )
        val due = dueReminders(schedules, 8 * 60 + 55, "MONDAY", 15)
        assertEquals(1, due.size)
        assertEquals("9:00", due.single().startTime)
    }

    @Test
    fun leadWindowScalesWithSetting() {
        val schedules = listOf(entry("FRIDAY", "10:00"))
        val now = 9 * 60 + 30 // diff 30
        assertTrue(dueReminders(schedules, now, "FRIDAY", 15).isEmpty())
        assertEquals(1, dueReminders(schedules, now, "FRIDAY", 30).size)
        assertEquals(1, dueReminders(schedules, now, "FRIDAY", 60).size)
    }

    @Test
    fun dayNameMappingCoversWholeWeek() {
        assertEquals("MONDAY", todayDayName(Calendar.MONDAY))
        assertEquals("TUESDAY", todayDayName(Calendar.TUESDAY))
        assertEquals("WEDNESDAY", todayDayName(Calendar.WEDNESDAY))
        assertEquals("THURSDAY", todayDayName(Calendar.THURSDAY))
        assertEquals("FRIDAY", todayDayName(Calendar.FRIDAY))
        assertEquals("SATURDAY", todayDayName(Calendar.SATURDAY))
        assertEquals("SUNDAY", todayDayName(Calendar.SUNDAY))
        assertEquals("SUNDAY", todayDayName(0))
    }
}
