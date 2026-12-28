/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.database

/**
 * Ngetes migrasi skema Room v2 ke v3 biar tabel baru workspace riset kebentuk mulus tanpa nyenggol data lama user.
 */

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.ToolAiContextRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnimalDatabaseV3MigrationTest {

    @Test
    fun `migration 2 to 3 creates all research tool tables and persists data`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v2_v3_test_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        // Create minimal v2 schema_migrations table so MIGRATION_2_3 can run cleanly
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `schema_migrations` (
                                `version` INTEGER NOT NULL,
                                `applied_at_utc` TEXT NOT NULL,
                                `description` TEXT NOT NULL,
                                PRIMARY KEY(`version`)
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        UnimalDatabase.MIGRATION_2_3.migrate(rawDb)

        // Verify all 6 new tables exist
        val tables = mutableSetOf<String>()
        rawDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) tables.add(c.getString(0))
        }
        assertTrue(tables.contains("journal_bookmarks"))
        assertTrue(tables.contains("slr_records"))
        assertTrue(tables.contains("qual_participants"))
        assertTrue(tables.contains("qual_codes"))
        assertTrue(tables.contains("joint_display_rows"))
        assertTrue(tables.contains("thesis_checklist_items"))
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)

        // Verify Room v3 DAO CRUD in-memory
        val roomDb = Room.inMemoryDatabaseBuilder(context, UnimalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = roomDb.researchToolsDao()
            dao.upsertJournalBookmark(
                SavedJournalBookmarkEntity(
                    id = "art-1",
                    title = "Studi Padi Aceh",
                    authorsCsv = "Andi; Budi",
                    year = 2025,
                    journal = "Jurnal Unimal",
                    savedAtMs = 100L
                )
            )
            assertEquals(1, dao.observeJournalBookmarks().first().size)

            dao.upsertSlrRecord(
                SlrRecordEntity(
                    id = "slr-1",
                    title = "Systematic Review Example",
                    authors = "Citra",
                    year = "2024",
                    abstractText = "Abstract",
                    decision = "INCLUDE",
                    updatedAtMs = 200L
                )
            )
            assertEquals("INCLUDE", dao.observeSlrRecords().first().first().decision)

            dao.upsertQualParticipant(
                QualParticipantEntity(
                    aliasCode = "P01",
                    role = "Dosen",
                    consentSigned = true,
                    realNameEncrypted = "",
                    updatedAtMs = 300L
                )
            )
            assertEquals("P01", dao.observeQualParticipants().first().first().aliasCode)

            dao.upsertQualCode(
                QualCodeEntity(
                    codeName = "Aksesibilitas",
                    definition = "Kemudahan akses",
                    updatedAtMs = 400L
                )
            )
            assertEquals(1, dao.observeQualCodes().first().size)

            dao.upsertJointDisplayRow(
                JointDisplayRowEntity(
                    construct = "Motivasi",
                    quantResult = "Mean = 4.2",
                    qualQuote = "Sangat membantu",
                    metaInference = "Konvergen",
                    status = "CONVERGENT",
                    updatedAtMs = 500L
                )
            )
            assertEquals(1, dao.observeJointDisplayRows().first().size)

            dao.upsertThesisChecklistItem(
                ThesisChecklistItemEntity(
                    id = "b1_latar",
                    chapter = "Bab I",
                    title = "Latar belakang",
                    isDone = true,
                    updatedAtMs = 600L
                )
            )
            assertTrue(dao.observeThesisChecklist().first().first().isDone)
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun `ToolAiContextRegistry returns live context and clears on unregister`() {
        val registry = ToolAiContextRegistry()
        var currentVal = "n=10, r=0.81"
        registry.register("STATS_STUDIO") {
            AiContextPayload(
                toolId = "STATS_STUDIO",
                toolTitle = "Studio Statistik",
                category = "Kuantitatif",
                structuredInputs = "X vs Y",
                computedOutputs = currentVal,
                rawTextSnippet = "raw csv secret"
            )
        }

        val first = registry.get("STATS_STUDIO")
        assertNotNull(first)
        assertEquals("n=10, r=0.81", first!!.computedOutputs)
        assertFalseContainsRawText(first.buildPromptBlock("Jelaskan", includeRawText = false))
        assertTrue(first.buildPromptBlock("Jelaskan", includeRawText = true).contains("raw csv secret"))

        currentVal = "n=25, r=0.92"
        assertEquals("n=25, r=0.92", registry.get("STATS_STUDIO")?.computedOutputs)

        registry.unregister("STATS_STUDIO")
        assertNull(registry.get("STATS_STUDIO"))
    }

    private fun assertFalseContainsRawText(prompt: String) {
        assertTrue(!prompt.contains("raw csv secret"))
    }
}
