/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.database

/**
 * Definisi database Room sekaligus jalur migrasi antar versi termasuk v2 ke v3 supaya data user tetap selamat pas app naik versi.
 */

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import id.ac.unimal.unimalone.core.formatUtcIso

@Database(
    entities = [
        SchemaMigrationEntity::class,
        RamaRecordEntity::class,
        RamaAuthorEntity::class,
        RamaAdvisorEntity::class,
        RamaSubjectEntity::class,
        RamaAttachmentEntity::class,
        RamaSetEntity::class,
        RamaSyncStateEntity::class,
        RamaBookmarkEntity::class,
        DownloadedFileEntity::class,
        PortalSnapshotEntity::class,
        ScheduleEntryEntity::class,
        CourseEntryEntity::class,
        GradeEntryEntity::class,
        GpaScenarioEntity::class,
        DiagnosticEventEntity::class,
        AiConversationEntity::class,
        AiMessageEntity::class,
        SavedJournalBookmarkEntity::class,
        SlrRecordEntity::class,
        QualParticipantEntity::class,
        QualCodeEntity::class,
        JointDisplayRowEntity::class,
        ThesisChecklistItemEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class UnimalDatabase : RoomDatabase() {
    abstract fun ramaDao(): RamaDao
    abstract fun academicDao(): AcademicDao
    abstract fun storageDao(): StorageAndDiagnosticDao
    abstract fun aiHistoryDao(): AiHistoryDao
    abstract fun researchToolsDao(): ResearchToolsDao

    @Volatile
    var activeFtsEngine: String = "LIKE"
        private set

    fun initFtsIfNeeded() {
        val db = openHelper.writableDatabase
        ensureFtsTable(db)
    }

    fun updateFtsEntry(
        recordId: Long,
        titleClean: String,
        abstractClean: String?,
        authorsText: String,
        advisorsText: String,
        prodiName: String?,
        subjectsText: String
    ) {
        if (activeFtsEngine == "LIKE") return
        val db = openHelper.writableDatabase
        try {
            db.execSQL("DELETE FROM rama_records_fts WHERE record_id = ?", arrayOf(recordId))
            db.execSQL(
                """
                INSERT INTO rama_records_fts (
                    record_id, title_clean, abstract_clean, authors, advisors, prodi_name, subjects
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf<Any>(
                    recordId,
                    titleClean,
                    abstractClean.orEmpty(),
                    authorsText,
                    advisorsText,
                    prodiName.orEmpty(),
                    subjectsText
                )
            )
        } catch (_: SQLiteException) {
            activeFtsEngine = "LIKE"
        }
    }

    fun deleteFtsEntry(recordId: Long) {
        if (activeFtsEngine == "LIKE") return
        try {
            openHelper.writableDatabase.execSQL(
                "DELETE FROM rama_records_fts WHERE record_id = ?",
                arrayOf(recordId)
            )
        } catch (_: SQLiteException) {
            // Ignored when FTS unavailable
        }
    }

    fun searchFtsIds(rawQuery: String, limit: Int): List<Long>? {
        if (activeFtsEngine == "LIKE") return null
        val sanitized = sanitizeFtsQuery(rawQuery)
        if (sanitized.isBlank()) return emptyList()
        val sql = if (activeFtsEngine == "FTS5") {
            // Weight title (10.0) higher than abstract (1.0), authors (4.0), advisors (3.5), prodi (3.0), subjects (2.5)
            "SELECT record_id FROM rama_records_fts WHERE rama_records_fts MATCH ? ORDER BY bm25(rama_records_fts, 0.0, 10.0, 1.0, 4.0, 3.5, 3.0, 2.5) LIMIT ?"
        } else {
            "SELECT record_id FROM rama_records_fts WHERE rama_records_fts MATCH ? LIMIT ?"
        }
        return try {
            val ids = mutableListOf<Long>()
            openHelper.readableDatabase.query(sql, arrayOf<Any>(sanitized, limit)).use { cursor ->
                while (cursor.moveToNext()) {
                    ids.add(cursor.getLong(0))
                }
            }
            ids
        } catch (_: SQLiteException) {
            null
        }
    }

    private fun ensureFtsTable(db: SupportSQLiteDatabase) {
        val existingSql = queryExistingFtsSql(db)
        if (existingSql != null) {
            activeFtsEngine = when {
                existingSql.contains("fts5", ignoreCase = true) -> "FTS5"
                existingSql.contains("fts4", ignoreCase = true) -> "FTS4"
                else -> "LIKE"
            }
            return
        }

        val compileOptions = queryCompileOptions(db)
        val supportsFts5 = compileOptions.any { it.contains("FTS5") }
        val supportsFts4 = compileOptions.isEmpty() ||
            compileOptions.any { it.contains("FTS4") || it.contains("FTS3") }

        if (supportsFts5 && tryCreateFts5(db)) {
            activeFtsEngine = "FTS5"
            return
        }
        if (supportsFts4 && tryCreateFts4(db)) {
            activeFtsEngine = "FTS4"
            return
        }
        activeFtsEngine = "LIKE"
    }

    private fun queryExistingFtsSql(db: SupportSQLiteDatabase): String? {
        return try {
            db.query(
                "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'rama_records_fts'"
            ).use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getString(0) else null
            }
        } catch (_: SQLiteException) {
            null
        }
    }

    private fun queryCompileOptions(db: SupportSQLiteDatabase): Set<String> {
        val options = mutableSetOf<String>()
        try {
            db.query("PRAGMA compile_options").use { cursor ->
                while (cursor.moveToNext()) {
                    if (!cursor.isNull(0)) {
                        options.add(cursor.getString(0).uppercase())
                    }
                }
            }
        } catch (_: SQLiteException) {
            // Fall through with empty options
        }
        return options
    }

    private fun tryCreateFts5(db: SupportSQLiteDatabase): Boolean {
        return try {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS rama_records_fts USING fts5(
                    record_id UNINDEXED,
                    title_clean,
                    abstract_clean,
                    authors,
                    advisors,
                    prodi_name,
                    subjects,
                    tokenize = 'unicode61 remove_diacritics 2'
                )
                """.trimIndent()
            )
            true
        } catch (_: SQLiteException) {
            false
        }
    }

    private fun tryCreateFts4(db: SupportSQLiteDatabase): Boolean {
        return try {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS rama_records_fts USING fts4(
                    record_id,
                    title_clean,
                    abstract_clean,
                    authors,
                    advisors,
                    prodi_name,
                    subjects,
                    tokenize=unicode61
                )
                """.trimIndent()
            )
            true
        } catch (_: SQLiteException) {
            false
        }
    }

    companion object {
        private const val DB_NAME = "unimal_one_local.db"

        fun sanitizeFtsQuery(raw: String): String {
            val cleaned = raw.trim()
                .replace(Regex("[^\\p{L}\\p{N}\\s\"]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleaned.isEmpty()) return ""
            // Handle exact quoted phrase or tokenize words as safe prefix matches
            if (cleaned.startsWith("\"") && cleaned.endsWith("\"") && cleaned.length > 2) {
                val inner = cleaned.trim('"').replace("\"", "").trim()
                return if (inner.isNotEmpty()) "\"$inner\"" else ""
            }
            return cleaned.split(" ")
                .map { it.replace("\"", "").trim() }
                .filter { it.isNotEmpty() }
                .take(10)
                .joinToString(" AND ") { "\"$it\"*" }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_conversations` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `oai_identifier` TEXT,
                        `attachment_label` TEXT,
                        `mode_name` TEXT NOT NULL,
                        `preview_text` TEXT NOT NULL,
                        `message_count` INTEGER NOT NULL,
                        `created_at_ms` INTEGER NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_conversations_updated_at_ms` ON `ai_conversations` (`updated_at_ms`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_messages` (
                        `id` TEXT NOT NULL,
                        `conversation_id` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `display_text` TEXT NOT NULL,
                        `model_text` TEXT NOT NULL,
                        `attachment_label` TEXT,
                        `sources_json` TEXT NOT NULL,
                        `mode_name` TEXT,
                        `is_error` INTEGER NOT NULL,
                        `created_at_ms` INTEGER NOT NULL,
                        `sequence_index` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`conversation_id`) REFERENCES `ai_conversations`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_messages_conversation_id` ON `ai_messages` (`conversation_id`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_messages_conversation_id_sequence_index` ON `ai_messages` (`conversation_id`, `sequence_index`)"
                )
                val now = formatUtcIso(System.currentTimeMillis())
                db.execSQL(
                    "INSERT OR IGNORE INTO schema_migrations (version, applied_at_utc, description) VALUES (2, ?, ?)",
                    arrayOf<Any>(now, "Add persistent AI summary and conversation history tables")
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_bookmarks` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `authors_csv` TEXT NOT NULL,
                        `year` INTEGER,
                        `journal` TEXT NOT NULL,
                        `doi` TEXT,
                        `url` TEXT,
                        `pdf_url` TEXT,
                        `abstract_text` TEXT,
                        `source_name` TEXT NOT NULL,
                        `citation_count` INTEGER,
                        `is_open_access` INTEGER NOT NULL,
                        `saved_at_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_bookmarks_saved_at_ms` ON `journal_bookmarks` (`saved_at_ms`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `slr_records` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `authors` TEXT NOT NULL,
                        `year` TEXT NOT NULL,
                        `abstract_text` TEXT NOT NULL,
                        `doi` TEXT NOT NULL,
                        `decision` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_slr_records_decision` ON `slr_records` (`decision`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_slr_records_updated_at_ms` ON `slr_records` (`updated_at_ms`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `qual_participants` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `alias_code` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `interview_date` TEXT NOT NULL,
                        `consent_signed` INTEGER NOT NULL,
                        `real_name_encrypted` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_qual_participants_alias_code` ON `qual_participants` (`alias_code`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `qual_codes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `code_name` TEXT NOT NULL,
                        `definition` TEXT NOT NULL,
                        `inclusion_rule` TEXT NOT NULL,
                        `example` TEXT NOT NULL,
                        `theme` TEXT NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_qual_codes_code_name` ON `qual_codes` (`code_name`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `joint_display_rows` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `construct` TEXT NOT NULL,
                        `quant_result` TEXT NOT NULL,
                        `qual_quote` TEXT NOT NULL,
                        `meta_inference` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `sort_order` INTEGER NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_joint_display_rows_sort_order` ON `joint_display_rows` (`sort_order`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `thesis_checklist_items` (
                        `id` TEXT NOT NULL,
                        `chapter` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `is_done` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `sort_order` INTEGER NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_thesis_checklist_items_chapter` ON `thesis_checklist_items` (`chapter`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_thesis_checklist_items_sort_order` ON `thesis_checklist_items` (`sort_order`)")

                val now = formatUtcIso(System.currentTimeMillis())
                db.execSQL(
                    "INSERT OR IGNORE INTO schema_migrations (version, applied_at_utc, description) VALUES (3, ?, ?)",
                    arrayOf<Any>(now, "Add persistent research tool tables: bookmarks, SLR, qual, joint display, checklist")
                )
            }
        }

        fun build(context: Context): UnimalDatabase {
            val baseFactory = FrameworkSQLiteOpenHelperFactory()
            val fkFactory = SupportSQLiteOpenHelper.Factory { config ->
                val wrappedCallback = object : SupportSQLiteOpenHelper.Callback(config.callback.version) {
                    override fun onConfigure(db: SupportSQLiteDatabase) {
                        db.setForeignKeyConstraintsEnabled(true)
                        config.callback.onConfigure(db)
                    }

                    override fun onCreate(db: SupportSQLiteDatabase) = config.callback.onCreate(db)

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                        config.callback.onUpgrade(db, oldVersion, newVersion)

                    override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                        config.callback.onDowngrade(db, oldVersion, newVersion)

                    override fun onOpen(db: SupportSQLiteDatabase) = config.callback.onOpen(db)

                    override fun onCorruption(db: SupportSQLiteDatabase) = config.callback.onCorruption(db)
                }
                baseFactory.create(
                    SupportSQLiteOpenHelper.Configuration.builder(config.context)
                        .name(config.name)
                        .callback(wrappedCallback)
                        .noBackupDirectory(config.useNoBackupDirectory)
                        .allowDataLossOnRecovery(config.allowDataLossOnRecovery)
                        .build()
                )
            }
            val database = Room.databaseBuilder(
                context.applicationContext,
                UnimalDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(fkFactory)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.query("PRAGMA busy_timeout = 5000").use { }
                    }

                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        val now = formatUtcIso(System.currentTimeMillis())
                        db.execSQL(
                            "INSERT OR IGNORE INTO schema_migrations (version, applied_at_utc, description) VALUES (1, ?, ?)",
                            arrayOf<Any>(now, "Initial Unimal One v1 schema with FTS support")
                        )
                        db.execSQL(
                            "INSERT OR IGNORE INTO schema_migrations (version, applied_at_utc, description) VALUES (2, ?, ?)",
                            arrayOf<Any>(now, "Add persistent AI summary and conversation history tables")
                        )
                        db.execSQL(
                            "INSERT OR IGNORE INTO schema_migrations (version, applied_at_utc, description) VALUES (3, ?, ?)",
                            arrayOf<Any>(now, "Add persistent research tool tables: bookmarks, SLR, qual, joint display, checklist")
                        )
                    }
                })
                .build()
            database.initFtsIfNeeded()
            return database
        }
    }
}
