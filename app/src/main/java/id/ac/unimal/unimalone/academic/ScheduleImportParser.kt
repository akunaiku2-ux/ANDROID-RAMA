/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.academic

/**
 * Parser jadwal kuliah yang tahan banting buat ngubah tempelan teks/CSV berantakan jadi baris jadwal terstruktur, anjay hemat ngetik manual.
 */

import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.ScheduleEntry
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class ScheduleImportResult(
    val entries: List<ScheduleEntry>,
    val skippedRows: Int,
    val warnings: List<String>,
    val formatDetected: String
)

/**
 * Pure Kotlin parser for importing local class schedules from CSV or iCalendar (.ics) files.
 * Zero network calls, zero mock entries, honest per-row warnings for skipped/invalid input.
 */
object ScheduleImportParser {

    fun parseAuto(raw: String, fileName: String = ""): ScheduleImportResult {
        val trimmed = raw.trimStart('\uFEFF').trim()
        if (trimmed.isEmpty()) {
            return ScheduleImportResult(emptyList(), 0, listOf("File jadwal kosong."), "EMPTY")
        }
        val looksIcs = fileName.endsWith(".ics", ignoreCase = true) ||
            trimmed.contains("BEGIN:VCALENDAR", ignoreCase = true) ||
            trimmed.contains("BEGIN:VEVENT", ignoreCase = true)
        return if (looksIcs) parseIcs(trimmed) else parseCsv(trimmed)
    }

    fun parseCsv(raw: String): ScheduleImportResult {
        val lines = raw.trimStart('\uFEFF')
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toList()
        if (lines.isEmpty()) {
            return ScheduleImportResult(emptyList(), 0, listOf("Tidak ada baris CSV."), "CSV")
        }

        val delimiter = detectDelimiter(lines.first())
        val firstCells = splitCsvLine(lines.first(), delimiter).map { it.lowercase(Locale.ROOT) }
        val hasHeader = firstCells.any { cell ->
            cell.contains("hari") || cell.contains("day") || cell.contains("matkul") ||
                cell.contains("mata kuliah") || cell.contains("course") || cell.contains("mulai") ||
                cell.contains("start")
        }

        var dayIdx = 0
        var startIdx = 1
        var endIdx = 2
        var nameIdx = 3
        var codeIdx = 4
        var roomIdx = 5
        var lecturerIdx = 6

        if (hasHeader) {
            dayIdx = firstCells.indexOfFirst { it.contains("hari") || it.contains("day") }.takeIf { it >= 0 } ?: 0
            startIdx = firstCells.indexOfFirst { it.contains("mulai") || it.contains("start") || it == "jam_mulai" }.takeIf { it >= 0 } ?: 1
            endIdx = firstCells.indexOfFirst { it.contains("selesai") || it.contains("end") || it == "jam_selesai" }.takeIf { it >= 0 } ?: 2
            nameIdx = firstCells.indexOfFirst { it.contains("matkul") || it.contains("mata kuliah") || it.contains("course") || it.contains("nama") }.takeIf { it >= 0 } ?: 3
            codeIdx = firstCells.indexOfFirst { it.contains("kode") || it.contains("code") }
            roomIdx = firstCells.indexOfFirst { it.contains("ruang") || it.contains("room") || it.contains("lokasi") }
            lecturerIdx = firstCells.indexOfFirst { it.contains("dosen") || it.contains("lecturer") || it.contains("pengampu") }
        }

        val dataLines = if (hasHeader) lines.drop(1) else lines
        val entries = mutableListOf<ScheduleEntry>()
        val warnings = mutableListOf<String>()
        var skipped = 0

        dataLines.forEachIndexed { i, line ->
            val rowNum = if (hasHeader) i + 2 else i + 1
            val cols = splitCsvLine(line, delimiter)
            val rawDay = cols.getOrNull(dayIdx).orEmpty()
            val day = parseDayOfWeek(rawDay)
            val name = cols.getOrNull(nameIdx).orEmpty().trim()
            val start = normalizeTime(cols.getOrNull(startIdx))
            val end = normalizeTime(cols.getOrNull(endIdx))

            if (day == null || name.isBlank()) {
                skipped++
                warnings.add("Baris $rowNum dilewati: hari='$rawDay' atau nama mata kuliah kosong.")
                return@forEachIndexed
            }
            if ((start != null && end != null) &&
                (AcademicEngine.parseTimeMinutes(end) ?: 0) <= (AcademicEngine.parseTimeMinutes(start) ?: 0)
            ) {
                warnings.add("Baris $rowNum ($name): jam selesai ($end) tidak setelah jam mulai ($start).")
            }

            entries += ScheduleEntry(
                courseCode = if (codeIdx >= 0) cols.getOrNull(codeIdx).orEmpty().trim() else "",
                courseName = name,
                dayOfWeek = day,
                startTime = start,
                endTime = end,
                room = if (roomIdx >= 0) cols.getOrNull(roomIdx)?.trim()?.ifBlank { null } else null,
                lecturer = if (lecturerIdx >= 0) cols.getOrNull(lecturerIdx)?.trim()?.ifBlank { null } else null,
                sourceLabel = "Impor CSV"
            )
        }

        return ScheduleImportResult(entries, skipped, warnings, "CSV")
    }

    fun parseIcs(raw: String): ScheduleImportResult {
        // Unfold RFC 5545 folded lines (CRLF/LF followed by space or tab)
        val unfolded = raw.trimStart('\uFEFF')
            .replace(Regex("""\r?\n[ \t]"""), "")
        val lines = unfolded.split(Regex("""\r?\n"""))

        val entries = mutableListOf<ScheduleEntry>()
        val warnings = mutableListOf<String>()
        var skipped = 0
        var inEvent = false
        val props = linkedMapOf<String, String>()
        var eventIndex = 0

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.equals("BEGIN:VEVENT", ignoreCase = true)) {
                inEvent = true
                props.clear()
                eventIndex++
                continue
            }
            if (line.equals("END:VEVENT", ignoreCase = true)) {
                inEvent = false
                val summary = props["SUMMARY"].orEmpty().trim()
                val dtStart = props["DTSTART"].orEmpty()
                val dtEnd = props["DTEND"].orEmpty()
                val location = props["LOCATION"]?.trim()?.ifBlank { null }
                val desc = props["DESCRIPTION"]?.replace("\\n", " ")?.trim()?.ifBlank { null }
                val rrule = props["RRULE"].orEmpty()

                if (summary.isBlank() || dtStart.isBlank()) {
                    skipped++
                    warnings.add("VEVENT #$eventIndex dilewati: SUMMARY atau DTSTART tidak ada.")
                    continue
                }
                val startParsed = parseIcsDateTime(dtStart)
                val endParsed = if (dtEnd.isNotBlank()) parseIcsDateTime(dtEnd) else null
                if (startParsed == null) {
                    skipped++
                    warnings.add("VEVENT #$eventIndex ($summary): format DTSTART '$dtStart' tidak dikenali.")
                    continue
                }
                val byDays = extractByDays(rrule).ifEmpty { listOf(startParsed.dayOfWeek) }
                for (day in byDays) {
                    entries += ScheduleEntry(
                        courseCode = "",
                        courseName = unescapeIcsText(summary),
                        dayOfWeek = day,
                        startTime = startParsed.timeHHmm,
                        endTime = endParsed?.timeHHmm,
                        room = location?.let(::unescapeIcsText),
                        lecturer = desc?.take(80)?.let(::unescapeIcsText),
                        sourceLabel = "Impor ICS"
                    )
                }
                continue
            }
            if (inEvent) {
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val keyPart = line.substring(0, colon)
                    val valuePart = line.substring(colon + 1)
                    val baseKey = keyPart.substringBefore(';').uppercase(Locale.ROOT)
                    // Keep TZID information for DTSTART/DTEND
                    if (baseKey == "DTSTART" || baseKey == "DTEND") {
                        props[baseKey] = "$keyPart:$valuePart"
                    } else {
                        props[baseKey] = valuePart
                    }
                }
            }
        }

        if (entries.isEmpty() && warnings.isEmpty()) {
            warnings.add("Tidak ditemukan blok VEVENT dalam file .ics.")
        }
        return ScheduleImportResult(entries, skipped, warnings, "ICS")
    }

    private data class ParsedIcsTime(val dayOfWeek: DayOfWeekId, val timeHHmm: String?)

    private fun parseIcsDateTime(rawProp: String): ParsedIcsTime? {
        val value = rawProp.substringAfter(':').trim()
        val isUtc = value.endsWith("Z", ignoreCase = true)
        val digitsOnly = value.removeSuffix("Z").removeSuffix("z")
        val dateTimeMatch = Regex("""^(\d{4})(\d{2})(\d{2})(?:T(\d{2})(\d{2})(\d{2})?)?$""").find(digitsOnly)
            ?: return null
        val y = dateTimeMatch.groupValues[1].toIntOrNull() ?: return null
        val mo = dateTimeMatch.groupValues[2].toIntOrNull() ?: return null
        val d = dateTimeMatch.groupValues[3].toIntOrNull() ?: return null
        val hStr = dateTimeMatch.groupValues[4]
        val mStr = dateTimeMatch.groupValues[5]

        val sourceTz = if (isUtc) TimeZone.getTimeZone("UTC") else TimeZone.getTimeZone("Asia/Jakarta")
        val cal = Calendar.getInstance(sourceTz).apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, (mo - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, d.coerceIn(1, 31))
            if (hStr.isNotEmpty() && mStr.isNotEmpty()) {
                set(Calendar.HOUR_OF_DAY, hStr.toIntOrNull() ?: 0)
                set(Calendar.MINUTE, mStr.toIntOrNull() ?: 0)
            }
        }
        val wibCal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            timeInMillis = cal.timeInMillis
        }
        val day = when (wibCal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> DayOfWeekId.MONDAY
            Calendar.TUESDAY -> DayOfWeekId.TUESDAY
            Calendar.WEDNESDAY -> DayOfWeekId.WEDNESDAY
            Calendar.THURSDAY -> DayOfWeekId.THURSDAY
            Calendar.FRIDAY -> DayOfWeekId.FRIDAY
            Calendar.SATURDAY -> DayOfWeekId.SATURDAY
            else -> DayOfWeekId.SUNDAY
        }
        val time = if (hStr.isNotEmpty() && mStr.isNotEmpty()) {
            String.format(Locale.US, "%02d:%02d", wibCal.get(Calendar.HOUR_OF_DAY), wibCal.get(Calendar.MINUTE))
        } else null
        return ParsedIcsTime(day, time)
    }

    private fun extractByDays(rrule: String): List<DayOfWeekId> {
        val match = Regex("""BYDAY=([A-Z,]+)""", RegexOption.IGNORE_CASE).find(rrule) ?: return emptyList()
        return match.groupValues[1].split(',').mapNotNull { token ->
            when (token.uppercase(Locale.ROOT).takeLast(2)) {
                "MO" -> DayOfWeekId.MONDAY
                "TU" -> DayOfWeekId.TUESDAY
                "WE" -> DayOfWeekId.WEDNESDAY
                "TH" -> DayOfWeekId.THURSDAY
                "FR" -> DayOfWeekId.FRIDAY
                "SA" -> DayOfWeekId.SATURDAY
                "SU" -> DayOfWeekId.SUNDAY
                else -> null
            }
        }.distinct()
    }

    private fun parseDayOfWeek(raw: String): DayOfWeekId? {
        return when (raw.trim().lowercase(Locale.ROOT)) {
            "senin", "sen", "monday", "mon", "mo", "1" -> DayOfWeekId.MONDAY
            "selasa", "sel", "tuesday", "tue", "tu", "2" -> DayOfWeekId.TUESDAY
            "rabu", "rab", "wednesday", "wed", "we", "3" -> DayOfWeekId.WEDNESDAY
            "kamis", "kam", "thursday", "thu", "th", "4" -> DayOfWeekId.THURSDAY
            "jumat", "jum'at", "jum", "friday", "fri", "fr", "5" -> DayOfWeekId.FRIDAY
            "sabtu", "sab", "saturday", "sat", "sa", "6" -> DayOfWeekId.SATURDAY
            "minggu", "ahad", "min", "sunday", "sun", "su", "7" -> DayOfWeekId.SUNDAY
            else -> null
        }
    }

    private fun normalizeTime(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().replace('.', ':')
        val m = Regex("""^(\d{1,2}):(\d{2})$""").find(cleaned) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || min !in 0..59) return null
        return String.format(Locale.US, "%02d:%02d", h, min)
    }

    private fun detectDelimiter(header: String): Char {
        val commas = header.count { it == ',' }
        val semis = header.count { it == ';' }
        val tabs = header.count { it == '\t' }
        return when {
            tabs > commas && tabs > semis -> '\t'
            semis > commas -> ';'
            else -> ','
        }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == delimiter && !inQuotes -> {
                    out.add(sb.toString().trim())
                    sb.setLength(0)
                }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString().trim())
        return out
    }

    private fun unescapeIcsText(s: String): String =
        s.replace("\\,", ",").replace("\\;", ";").replace("\\n", "\n").replace("\\\\", "\\")
}
