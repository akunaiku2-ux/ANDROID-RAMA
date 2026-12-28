/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.academic

/**
 * Jembatan rapi antara AcademicDao sama layer UI biar CRUD jadwal kuliah, nilai IPK, dan skenario target tersimpan awet di Room.
 */

import id.ac.unimal.unimalone.core.Clock
import id.ac.unimal.unimalone.core.SystemClock
import id.ac.unimal.unimalone.database.GpaScenarioEntity
import id.ac.unimal.unimalone.database.ScheduleEntryEntity
import id.ac.unimal.unimalone.database.UnimalDatabase
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GpaScenario
import id.ac.unimal.unimalone.domain.GradeEntry
import id.ac.unimal.unimalone.domain.PortalParseStatus
import id.ac.unimal.unimalone.domain.PortalSnapshot
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.ScheduleEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class AcademicRepository(
    private val database: UnimalDatabase,
    private val clock: Clock = SystemClock()
) {
    private val dao = database.academicDao()

    val schedules: Flow<List<ScheduleEntry>> = dao.observeSchedules().map { list ->
        list.map { e ->
            ScheduleEntry(
                id = e.id,
                courseCode = e.courseCode,
                courseName = e.courseName,
                dayOfWeek = runCatching { DayOfWeekId.valueOf(e.dayOfWeek) }.getOrDefault(DayOfWeekId.MONDAY),
                startTime = e.startTime,
                endTime = e.endTime,
                room = e.room,
                lecturer = e.lecturer,
                sourceLabel = e.sourceLabel
            )
        }.sortedWith(compareBy({ it.dayOfWeek.order }, { it.startTime ?: "99:99" }))
    }

    val gpaScenarios: Flow<List<GpaScenario>> = dao.observeGpaScenarios().map { list ->
        list.map { e ->
            GpaScenario(
                id = e.id,
                name = e.name,
                retakePolicy = runCatching { RetakePolicy.valueOf(e.retakePolicy) }.getOrDefault(RetakePolicy.HIGHEST),
                courses = decodeCoursesJson(e.coursesJson),
                updatedAtUtc = e.updatedAtUtc
            )
        }
    }

    val portalSnapshots: Flow<List<PortalSnapshot>> = dao.observePortalSnapshots().map { list ->
        list.map {
            PortalSnapshot(
                id = it.id,
                pageType = it.pageType,
                capturedAtUtc = it.capturedAtUtc,
                parserStatus = runCatching { PortalParseStatus.valueOf(it.parserStatus) }.getOrDefault(PortalParseStatus.UNVERIFIED_DEFAULT),
                summary = it.summary
            )
        }
    }

    val grades: Flow<List<GradeEntry>> = dao.observeGrades().map { list ->
        list.map {
            GradeEntry(
                id = it.id,
                semester = it.semester,
                courseCode = it.courseCode,
                courseName = it.courseName,
                credits = it.credits,
                letterGrade = it.letterGrade,
                numericWeight = it.numericWeight,
                isOfficial = it.isOfficial
            )
        }
    }

    suspend fun saveSchedule(entry: ScheduleEntry): Long = withContext(Dispatchers.IO) {
        dao.upsertSchedule(
            ScheduleEntryEntity(
                id = entry.id,
                courseCode = entry.courseCode.trim(),
                courseName = entry.courseName.trim(),
                dayOfWeek = entry.dayOfWeek.name,
                startTime = entry.startTime?.trim()?.ifBlank { null },
                endTime = entry.endTime?.trim()?.ifBlank { null },
                room = entry.room?.trim()?.ifBlank { null },
                lecturer = entry.lecturer?.trim()?.ifBlank { null },
                sourceLabel = entry.sourceLabel
            )
        )
    }

    suspend fun deleteSchedule(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteSchedule(id)
    }

    suspend fun saveGpaScenario(scenario: GpaScenario): Long = withContext(Dispatchers.IO) {
        dao.upsertGpaScenario(
            GpaScenarioEntity(
                id = scenario.id,
                name = scenario.name.trim().ifBlank { "Skenario IPS/IPK" },
                retakePolicy = scenario.retakePolicy.name,
                coursesJson = encodeCoursesJson(scenario.courses),
                updatedAtUtc = clock.nowUtcIso()
            )
        )
    }

    suspend fun deleteGpaScenario(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteGpaScenario(id)
    }

    private fun encodeCoursesJson(courses: List<GpaCourseItem>): String {
        val arr = JSONArray()
        courses.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("code", c.courseCode)
                    .put("name", c.courseName)
                    .put("credits", c.credits)
                    .put("grade", c.letterGrade)
                    .put("semester", c.semester)
            )
        }
        return arr.toString()
    }

    private fun decodeCoursesJson(raw: String): List<GpaCourseItem> {
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                GpaCourseItem(
                    id = obj.optString("id", "c_$i"),
                    courseCode = obj.optString("code", ""),
                    courseName = obj.optString("name", ""),
                    credits = obj.optInt("credits", 3).coerceIn(1, 24),
                    letterGrade = obj.optString("grade", "A"),
                    semester = obj.optString("semester", "Semester 1")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
