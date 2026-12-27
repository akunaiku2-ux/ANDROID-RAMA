package id.ac.unimal.unimalone.database

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
        DiagnosticEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class UnimalDatabase : RoomDatabase() {
    abstract fun ramaDao(): RamaDao
    abstract fun academicDao(): AcademicDao
    abstract fun storageDao(): StorageAndDiagnosticDao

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
        try {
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
            activeFtsEngine = "FTS5"
        } catch (_: SQLiteException) {
            try {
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
                activeFtsEngine = "FTS4"
            } catch (_: SQLiteException) {
                activeFtsEngine = "LIKE"
            }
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
                    }
                })
                .build()
            database.initFtsIfNeeded()
            return database
        }
    }
}
