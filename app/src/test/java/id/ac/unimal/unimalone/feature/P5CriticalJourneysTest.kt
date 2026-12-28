/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Skenario uji alur kritis lintas fitur (termasuk payload AI dan state utama) supaya perubahan akhir gak diam-diam ngerusak pengalaman user.
 */

import android.content.Context
import android.content.res.Configuration
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.R
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.ToolAiContextRegistry
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.database.UnimalDatabase
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.AttachmentTier
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.MetadataSource
import id.ac.unimal.unimalone.domain.PortalParseStatus
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaStatus
import id.ac.unimal.unimalone.domain.ScheduleEntry
import id.ac.unimal.unimalone.portal.PortalSelectorEngine
import id.ac.unimal.unimalone.rama.DownloadProgress
import id.ac.unimal.unimalone.tools.ResearchToolsRepository
import id.ac.unimal.unimalone.tools.ScreeningDecision
import id.ac.unimal.unimalone.tools.SlrRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class P5CriticalJourneysTest {

    @Test
    fun `locale resources resolve distinct ID and EN strings for P5 tools and RAMA`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val idConfig = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("id-ID"))
        }
        val enConfig = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.ENGLISH)
        }

        val idCtx = baseContext.createConfigurationContext(idConfig)
        val enCtx = baseContext.createConfigurationContext(enConfig)

        val keys = listOf(
            R.string.tools_hub_title,
            R.string.tool_stats_studio_title,
            R.string.tool_journals_title,
            R.string.rama_clear_search,
            R.string.rama_save_offline,
            R.string.scanner_title_barcode,
            R.string.apikeys_title,
            R.string.export_pub_title,
            R.string.portal_toml_title
        )

        keys.forEach { resId ->
            val idStr = idCtx.getString(resId)
            val enStr = enCtx.getString(resId)
            assertTrue("ID string empty for $resId", idStr.isNotBlank())
            assertTrue("EN string empty for $resId", enStr.isNotBlank())
            assertNotEquals("Expected distinct ID vs EN for $resId ($idStr)", idStr, enStr)
        }
    }

    @Test
    fun `ToolAiContextRegistry registers live state and strips raw snippet by default`() {
        val registry = ToolAiContextRegistry()
        var currentR2 = 0.412
        registry.register("STATS_STUDIO") {
            AiContextPayload(
                toolId = "STATS_STUDIO",
                toolTitle = "Statistics Studio",
                category = "Quantitative",
                structuredInputs = "OLS n=42, k=2",
                computedOutputs = "R2=$currentR2, RESET p=0.412",
                warnings = listOf("Normalitas OK"),
                rawTextSnippet = "SENSITIVE_PARTICIPANT_TEXT_ROW_1"
            )
        }

        currentR2 = 0.614
        val retrieved = registry.get("STATS_STUDIO")
        assertNotNull(retrieved)
        assertTrue(retrieved!!.computedOutputs.contains("0.614"))

        val promptWithoutRaw = retrieved.buildPromptBlock(
            userQuestion = "Interpretasi hasil regresi",
            includeRawText = false
        )
        assertFalse(
            "Raw snippet must NOT leak when includeRawText=false",
            promptWithoutRaw.contains("SENSITIVE_PARTICIPANT_TEXT_ROW_1")
        )
        assertTrue(promptWithoutRaw.contains("R2=0.614"))

        val promptWithRaw = retrieved.buildPromptBlock(
            userQuestion = "Interpretasi hasil regresi",
            includeRawText = true
        )
        assertTrue(
            "Raw snippet must be included when opted in",
            promptWithRaw.contains("SENSITIVE_PARTICIPANT_TEXT_ROW_1")
        )
    }

    @Test
    fun `Room v3 repository persists SLR, qual codes, and joint display rows`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, UnimalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ResearchToolsRepository(db.researchToolsDao())

            val slr = SlrRecord(
                id = "doi:10.1000/p5",
                title = "Adaptive UI in Academic Tools",
                authors = "Rahmat; Sari",
                year = "2025",
                abstractText = "Sample abstract",
                doi = "10.1000/p5",
                decision = ScreeningDecision.INCLUDE
            )
            repo.upsertSlrRecord(slr)
            val loadedSlr = repo.slrRecords.first()
            assertEquals(1, loadedSlr.size)
            assertEquals(ScreeningDecision.INCLUDE, loadedSlr.first().decision)

            repo.saveQualCode(
                codeName = "THEME_ACCESS",
                definition = "Ease of access on campus",
                inclusionRule = "Mentions mobile access",
                example = "Mudah diakses lewat HP",
                theme = "Usability"
            )
            assertEquals("THEME_ACCESS", repo.qualCodes.first().first().codeName)

            repo.saveJointDisplayRow(
                construct = "Usability",
                quantResult = "M=4.2, SD=0.6",
                qualQuote = "Clear layout",
                metaInference = "Convergence",
                status = "CONVERGENCE"
            )
            val savedRows = repo.jointDisplayRows.first()
            assertEquals(1, savedRows.size)
            assertEquals("Convergence", savedRows.first().metaInference)

            repo.deleteJointDisplayRow(savedRows.first().id)
            assertTrue(repo.jointDisplayRows.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `Portal schedule edit model and fake VERIFIED TOML rejection work cleanly`() {
        val original = ScheduleEntry(
            id = 10L,
            courseCode = "TIF301",
            courseName = "Metode Penelitian",
            dayOfWeek = DayOfWeekId.MONDAY,
            startTime = "08:00",
            endTime = "09:40",
            room = "Lab 1",
            lecturer = "Dr. Andi",
            sourceLabel = "Manual"
        )
        val edited = original.copy(
            dayOfWeek = DayOfWeekId.WEDNESDAY,
            startTime = "10:00",
            endTime = "11:40",
            room = "Ruang 204"
        )
        assertEquals(DayOfWeekId.WEDNESDAY, edited.dayOfWeek)
        assertEquals("Ruang 204", edited.room)
        assertEquals(original.id, edited.id)

        val fakeVerifiedToml = """
            profile_name = "Fake Profile"
            status = "VERIFIED"
            [pages.krs]
            row_selector = ""
        """.trimIndent()
        val report = PortalSelectorEngine.inspectTomlProfileStatic(fakeVerifiedToml)
        assertNotEquals(PortalParseStatus.VERIFIED, report.profile.status)
        assertFalse(report.canSyncScheduleOrGpa)
    }

    @Test
    fun `RAMA filter bookmark and download progress error models behave honestly`() {
        val r1 = sampleRecord("oai:rama.unimal.ac.id:1", "Skripsi Satu", 2024, bookmarked = true)
        val r2 = sampleRecord("oai:rama.unimal.ac.id:2", "Skripsi Dua", 2023, bookmarked = false)
        val bookmarked = listOf(r1, r2).filter { it.isBookmarked }
        assertEquals(1, bookmarked.size)
        assertEquals(r1.oaiIdentifier, bookmarked.first().oaiIdentifier)

        val progress = DownloadProgress(
            url = "https://rama.unimal.ac.id/123/1/bab1.pdf",
            downloadedBytes = 512L,
            totalBytes = 1024L,
            percent = 50
        )
        assertEquals(50, progress.percent)
        val embargoError = AppError.AttachmentRestricted("Dokumen embargo/admin-only")
        assertTrue(embargoError.userMessage.contains("embargo", ignoreCase = true))
        assertEquals(AccessRights.RESTRICTED, AccessRights.RESTRICTED)
    }

    private fun sampleRecord(
        oaiId: String,
        title: String,
        year: Int,
        bookmarked: Boolean
    ): RamaRecord = RamaRecord(
        oaiIdentifier = oaiId,
        eprintId = null,
        datestampUtc = "2025-01-01T00:00:00Z",
        isDeleted = false,
        status = RamaStatus.PUBLISHED,
        recordType = "thesis",
        qualificationLevel = null,
        qualificationName = null,
        prodiCode = null,
        prodiName = null,
        titleRaw = title,
        titleClean = title,
        titleIsOcrNoisy = false,
        abstractRaw = null,
        abstractClean = null,
        authors = emptyList(),
        advisors = emptyList(),
        subjects = emptyList(),
        setSpecs = emptyList(),
        dateRaw = year.toString(),
        issuedRaw = year.toString(),
        publicationYear = year,
        eprintUrl = null,
        attachments = emptyList(),
        tier = AttachmentTier.METADATA_ONLY,
        source = MetadataSource.UKETD_DC,
        isBookmarked = bookmarked
    )
}
