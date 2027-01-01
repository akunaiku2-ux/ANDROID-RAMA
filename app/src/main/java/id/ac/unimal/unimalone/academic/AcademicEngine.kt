/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.academic

/**
 * Mesin hitung IPK, simulasi target nilai, dan utilitas kalender akademik — cocok banget buat ngecek aman gak semester ini sebelum KRS-an.
 */

import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GpaResult
import id.ac.unimal.unimalone.domain.GradeDiff
import id.ac.unimal.unimalone.domain.GradeEntry
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.ScheduleConflict
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.ScheduleEntry
import id.ac.unimal.unimalone.domain.TargetGpaEstimate
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object AcademicEngine {

    val defaultGradeScale: Map<String, Double> = linkedMapOf(
        "A" to 4.00,
        "A-" to 3.75,
        "B+" to 3.50,
        "B" to 3.00,
        "B-" to 2.75,
        "C+" to 2.50,
        "C" to 2.00,
        "D" to 1.00,
        "E" to 0.00
    )

    fun calculateGpa(
        courses: List<GpaCourseItem>,
        retakePolicy: RetakePolicy = RetakePolicy.HIGHEST,
        gradeScale: Map<String, Double> = defaultGradeScale
    ): GpaResult {
        if (courses.isEmpty()) {
            return GpaResult(gpa = 0.0, totalCredits = 0, totalQualityPoints = 0.0, semesterBreakdown = emptyMap())
        }

        // Group semester IPS using all courses in that semester
        val semesterBreakdown = linkedMapOf<String, Double>()
        courses.groupBy { it.semester.ifBlank { "Semester 1" } }.forEach { (sem, items) ->
            var semCredits = 0
            var semPoints = 0.0
            for (c in items) {
                val weight = gradeScale[c.letterGrade.uppercase(Locale.ROOT)] ?: continue
                if (c.credits in 1..24) {
                    semCredits += c.credits
                    semPoints += c.credits * weight
                }
            }
            semesterBreakdown[sem] = if (semCredits > 0) (semPoints / semCredits).coerceFinite() else 0.0
        }

        // Resolve retakes for cumulative GPA when courseCode (or normalized name) repeats
        val effectiveCourses = courses.groupBy { item ->
            val keyCode = item.courseCode.trim().uppercase(Locale.ROOT)
            if (keyCode.isNotEmpty()) keyCode else item.courseName.trim().lowercase(Locale.ROOT)
        }.values.mapNotNull { group ->
            if (group.size == 1) {
                group.first()
            } else {
                when (retakePolicy) {
                    RetakePolicy.LATEST -> group.last()
                    RetakePolicy.HIGHEST -> group.maxByOrNull { gradeScale[it.letterGrade.uppercase(Locale.ROOT)] ?: -1.0 }
                }
            }
        }

        var totalCredits = 0
        var totalPoints = 0.0
        for (c in effectiveCourses) {
            val weight = gradeScale[c.letterGrade.uppercase(Locale.ROOT)] ?: continue
            if (c.credits in 1..24) {
                totalCredits += c.credits
                totalPoints += c.credits * weight
            }
        }

        val gpa = if (totalCredits > 0) (totalPoints / totalCredits).coerceFinite() else 0.0
        return GpaResult(
            gpa = gpa,
            totalCredits = totalCredits,
            totalQualityPoints = totalPoints.coerceFinite(),
            semesterBreakdown = semesterBreakdown
        )
    }

    fun estimateTargetGpa(
        currentGpa: Double,
        completedCredits: Int,
        remainingCredits: Int,
        targetGpa: Double,
        maxGradeWeight: Double = 4.00
    ): TargetGpaEstimate {
        if (completedCredits < 0 || remainingCredits <= 0 || maxGradeWeight <= 0.0) {
            return TargetGpaEstimate(
                requiredAverage = 0.0,
                isAchievable = false,
                maxPossibleGpa = currentGpa.coerceIn(0.0, maxGradeWeight),
                explanation = "SKS tersisa harus lebih dari 0 dan SKS selesai tidak boleh negatif."
            )
        }
        val safeCurrent = currentGpa.coerceIn(0.0, maxGradeWeight)
        val safeTarget = targetGpa.coerceIn(0.0, maxGradeWeight)
        val totalCredits = completedCredits + remainingCredits
        val currentPoints = safeCurrent * completedCredits
        val neededPoints = (safeTarget * totalCredits) - currentPoints
        val requiredAvg = (neededPoints / remainingCredits).coerceFinite()
        val maxPossible = ((currentPoints + (maxGradeWeight * remainingCredits)) / totalCredits).coerceFinite()

        return when {
            requiredAvg <= 0.0 -> TargetGpaEstimate(
                requiredAverage = 0.0,
                isAchievable = true,
                maxPossibleGpa = maxPossible,
                explanation = "Target sudah terlampaui; nilai lulus minimum pun cukup mempertahankan target."
            )
            requiredAvg <= maxGradeWeight -> TargetGpaEstimate(
                requiredAverage = requiredAvg,
                isAchievable = true,
                maxPossibleGpa = maxPossible,
                explanation = "Target dapat dicapai dengan rata-rata bobot minimal %.2f pada %d SKS tersisa.".format(Locale.US, requiredAvg, remainingCredits)
            )
            else -> TargetGpaEstimate(
                requiredAverage = requiredAvg,
                isAchievable = false,
                maxPossibleGpa = maxPossible,
                explanation = "Target secara matematis melampaui skala maksimum (%.2f). IPK tertinggi yang mungkin dicapai adalah %.2f.".format(Locale.US, maxGradeWeight, maxPossible)
            )
        }
    }

    data class ScheduleAnalysis(
        val conflicts: List<ScheduleConflict>,
        val incompleteEntries: List<ScheduleEntry>
    )

    fun detectScheduleConflicts(
        entries: List<ScheduleEntry>,
        dayLabel: (DayOfWeekId) -> String = { it.name }
    ): ScheduleAnalysis {
        val incomplete = mutableListOf<ScheduleEntry>()
        val valid = mutableListOf<Pair<ScheduleEntry, Pair<Int, Int>>>()

        for (entry in entries) {
            val startMin = parseTimeMinutes(entry.startTime)
            val endMin = parseTimeMinutes(entry.endTime)
            if (startMin == null || endMin == null || endMin <= startMin) {
                incomplete.add(entry)
            } else {
                valid.add(entry to (startMin to endMin))
            }
        }

        val conflicts = mutableListOf<ScheduleConflict>()
        for (i in valid.indices) {
            val (first, rangeA) = valid[i]
            for (j in i + 1 until valid.size) {
                val (second, rangeB) = valid[j]
                if (first.dayOfWeek != second.dayOfWeek) continue
                // Overlap rule for half-open intervals [start, end)
                if (rangeA.first < rangeB.second && rangeB.first < rangeA.second) {
                    val reason = "${dayLabel(first.dayOfWeek)}: ${first.startTime}–${first.endTime} WIB bertumpuk dengan ${second.startTime}–${second.endTime} WIB"
                    conflicts.add(ScheduleConflict(first, second, reason))
                }
            }
        }

        return ScheduleAnalysis(conflicts = conflicts, incompleteEntries = incomplete)
    }

    fun compareGradeSnapshots(
        previous: List<GradeEntry>,
        current: List<GradeEntry>
    ): List<GradeDiff> {
        val prevMap = previous.associateBy { "${it.semester.trim()}|${it.courseCode.trim().uppercase(Locale.ROOT)}" }
        val currMap = current.associateBy { "${it.semester.trim()}|${it.courseCode.trim().uppercase(Locale.ROOT)}" }
        val diffs = mutableListOf<GradeDiff>()

        val allKeys = (prevMap.keys + currMap.keys).sorted()
        for (key in allKeys) {
            val p = prevMap[key]
            val c = currMap[key]
            when {
                p == null && c != null -> diffs.add(GradeDiff(c.semester, c.courseCode, c.courseName, null, c.letterGrade, "BARU"))
                p != null && c == null -> diffs.add(GradeDiff(p.semester, p.courseCode, p.courseName, p.letterGrade, null, "HILANG"))
                p != null && c != null && p.letterGrade != c.letterGrade -> diffs.add(GradeDiff(c.semester, c.courseCode, c.courseName, p.letterGrade, c.letterGrade, "BERUBAH"))
            }
        }
        return diffs
    }

    fun parseTimeMinutes(time: String?): Int? {
        if (time.isNullOrBlank()) return null
        val match = Regex("^(\\d{1,2}):(\\d{2})$").find(time.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun findNextUpcomingClass(entries: List<ScheduleEntry>, nowMillis: Long = System.currentTimeMillis()): ScheduleEntry? {
        if (entries.isEmpty()) return null
        val timedEntries = entries.mapNotNull { entry ->
            parseTimeMinutes(entry.startTime)?.let { startMin -> entry to startMin }
        }
        if (timedEntries.isEmpty()) return entries.firstOrNull()

        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            timeInMillis = nowMillis
        }
        val todayOrder = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 7
        }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return timedEntries.minByOrNull { (entry, startMin) ->
            var dayDelta = entry.dayOfWeek.order - todayOrder
            if (dayDelta < 0 || (dayDelta == 0 && startMin < nowMinutes)) {
                dayDelta += 7
            }
            dayDelta * 1440 + startMin
        }?.first
    }

    private fun Double.coerceFinite(): Double = if (this.isNaN() || this.isInfinite()) 0.0 else this
}
