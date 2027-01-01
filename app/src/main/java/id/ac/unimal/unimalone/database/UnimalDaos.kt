/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.database

/**
 * Semua query DAO buat RAMA, akademik, diagnostik, riwayat AI, dan workspace alat riset dikumpulin rapi biar gampang dipantau dan diuji.
 */

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class RamaFilterFacetRow(
    val prodiName: String?,
    val prodiCode: String?,
    val setSpecsCsv: String,
    val publicationYear: Int?,
    val status: String
)

@Dao
interface RamaDao {
    @Query("SELECT COUNT(*) FROM rama_records WHERE is_deleted = 0")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM rama_records WHERE is_deleted = 0")
    suspend fun getTotalCount(): Int

    @Query("SELECT * FROM rama_records WHERE oai_identifier = :oaiId LIMIT 1")
    suspend fun getByOaiId(oaiId: String): RamaRecordEntity?

    @Query("SELECT * FROM rama_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RamaRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: RamaRecordEntity): Long

    @Query("SELECT id FROM rama_records WHERE oai_identifier = :oaiId LIMIT 1")
    suspend fun getIdByOaiId(oaiId: String): Long?

    @Query("DELETE FROM rama_authors WHERE record_id = :recordId")
    suspend fun deleteAuthors(recordId: Long)

    @Insert
    suspend fun insertAuthors(authors: List<RamaAuthorEntity>)

    @Query("DELETE FROM rama_advisors WHERE record_id = :recordId")
    suspend fun deleteAdvisors(recordId: Long)

    @Insert
    suspend fun insertAdvisors(advisors: List<RamaAdvisorEntity>)

    @Query("DELETE FROM rama_subjects WHERE record_id = :recordId")
    suspend fun deleteSubjects(recordId: Long)

    @Insert
    suspend fun insertSubjects(subjects: List<RamaSubjectEntity>)

    @Query("DELETE FROM rama_attachments WHERE record_id = :recordId")
    suspend fun deleteAttachments(recordId: Long)

    @Insert
    suspend fun insertAttachments(attachments: List<RamaAttachmentEntity>)

    @Query("SELECT * FROM rama_authors WHERE record_id = :recordId ORDER BY position ASC")
    suspend fun getAuthors(recordId: Long): List<RamaAuthorEntity>

    @Query("SELECT * FROM rama_advisors WHERE record_id = :recordId ORDER BY position ASC")
    suspend fun getAdvisors(recordId: Long): List<RamaAdvisorEntity>

    @Query("SELECT * FROM rama_subjects WHERE record_id = :recordId")
    suspend fun getSubjects(recordId: Long): List<RamaSubjectEntity>

    @Query("SELECT * FROM rama_attachments WHERE record_id = :recordId")
    suspend fun getAttachments(recordId: Long): List<RamaAttachmentEntity>

    @Query("UPDATE rama_attachments SET local_path = :localPath, local_size_bytes = :sizeBytes WHERE url = :url")
    suspend fun updateAttachmentLocalPath(url: String, localPath: String?, sizeBytes: Long?)

    @Query("UPDATE rama_attachments SET local_path = NULL, local_size_bytes = NULL")
    suspend fun clearAllAttachmentLocalPaths()

    @Query("SELECT EXISTS(SELECT 1 FROM rama_bookmarks WHERE record_id = :recordId)")
    suspend fun isBookmarked(recordId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: RamaBookmarkEntity)

    @Query("DELETE FROM rama_bookmarks WHERE record_id = :recordId")
    suspend fun deleteBookmark(recordId: Long)

    @Query("SELECT COUNT(*) FROM rama_bookmarks")
    fun observeBookmarkCount(): Flow<Int>

    @Query("SELECT DISTINCT prodi_name FROM rama_records WHERE is_deleted = 0 AND prodi_name IS NOT NULL AND prodi_name != '' ORDER BY prodi_name ASC")
    suspend fun getDistinctProdi(): List<String>

    @Query("SELECT DISTINCT publication_year FROM rama_records WHERE is_deleted = 0 AND publication_year IS NOT NULL ORDER BY publication_year DESC")
    suspend fun getDistinctYears(): List<Int>

    @Query(
        """
        SELECT
            prodi_name AS prodiName,
            prodi_code AS prodiCode,
            set_specs_csv AS setSpecsCsv,
            publication_year AS publicationYear,
            status AS status
        FROM rama_records
        WHERE is_deleted = 0
        """
    )
    suspend fun getFilterFacets(): List<RamaFilterFacetRow>

    @Query("SELECT * FROM rama_sync_state WHERE id = 1 LIMIT 1")
    fun observeSyncState(): Flow<RamaSyncStateEntity?>

    @Query("SELECT * FROM rama_sync_state WHERE id = 1 LIMIT 1")
    suspend fun getSyncState(): RamaSyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSyncState(state: RamaSyncStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSets(sets: List<RamaSetEntity>)

    @Query("SELECT * FROM rama_sets ORDER BY set_name ASC")
    suspend fun getAllSets(): List<RamaSetEntity>

    @Query(
        """
        SELECT r.* FROM rama_records r
        LEFT JOIN rama_bookmarks b ON r.id = b.record_id
        WHERE r.is_deleted = 0
          AND (:publishedOnly = 0 OR r.status = 'PUBLISHED')
          AND (:level IS NULL OR r.qualification_level = :level)
          AND (:prodiName IS NULL OR r.prodi_name = :prodiName)
          AND (:year IS NULL OR r.publication_year = :year)
          AND (:tier IS NULL OR r.attachment_tier = :tier)
          AND (:bookmarkedOnly = 0 OR b.record_id IS NOT NULL)
          AND (:advisorQuery IS NULL OR EXISTS (
              SELECT 1 FROM rama_advisors adv WHERE adv.record_id = r.id AND LOWER(adv.display_name) LIKE '%' || LOWER(:advisorQuery) || '%'
          ))
          AND (:likeQuery IS NULL OR
              LOWER(r.title_clean) LIKE '%' || LOWER(:likeQuery) || '%' OR
              LOWER(COALESCE(r.abstract_clean, '')) LIKE '%' || LOWER(:likeQuery) || '%' OR
              LOWER(COALESCE(r.prodi_name, '')) LIKE '%' || LOWER(:likeQuery) || '%' OR
              EXISTS (SELECT 1 FROM rama_authors a WHERE a.record_id = r.id AND LOWER(a.display_name) LIKE '%' || LOWER(:likeQuery) || '%') OR
              EXISTS (SELECT 1 FROM rama_advisors adv2 WHERE adv2.record_id = r.id AND LOWER(adv2.display_name) LIKE '%' || LOWER(:likeQuery) || '%') OR
              EXISTS (SELECT 1 FROM rama_subjects s WHERE s.record_id = r.id AND LOWER(s.label) LIKE '%' || LOWER(:likeQuery) || '%')
          )
        ORDER BY
          CASE WHEN :sortOrder = 'NEWEST_YEAR' THEN COALESCE(r.publication_year, 0) END DESC,
          CASE WHEN :sortOrder = 'OLDEST_YEAR' THEN COALESCE(r.publication_year, 9999) END ASC,
          CASE WHEN :sortOrder = 'TITLE_ASC' THEN LOWER(r.title_clean) END ASC,
          r.datestamp_utc DESC,
          r.id DESC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun queryRecordsFallback(
        publishedOnly: Int,
        level: String?,
        prodiName: String?,
        year: Int?,
        tier: String?,
        bookmarkedOnly: Int,
        advisorQuery: String?,
        likeQuery: String?,
        sortOrder: String,
        limit: Int,
        offset: Int
    ): List<RamaRecordEntity>

    @Query(
        """
        SELECT COUNT(*) FROM rama_records r
        LEFT JOIN rama_bookmarks b ON r.id = b.record_id
        WHERE r.is_deleted = 0
          AND (:publishedOnly = 0 OR r.status = 'PUBLISHED')
          AND (:level IS NULL OR r.qualification_level = :level)
          AND (:prodiName IS NULL OR r.prodi_name = :prodiName)
          AND (:year IS NULL OR r.publication_year = :year)
          AND (:tier IS NULL OR r.attachment_tier = :tier)
          AND (:bookmarkedOnly = 0 OR b.record_id IS NOT NULL)
          AND (:advisorQuery IS NULL OR EXISTS (
              SELECT 1 FROM rama_advisors adv WHERE adv.record_id = r.id AND LOWER(adv.display_name) LIKE '%' || LOWER(:advisorQuery) || '%'
          ))
          AND (:likeQuery IS NULL OR
              LOWER(r.title_clean) LIKE '%' || LOWER(:likeQuery) || '%' OR
              LOWER(COALESCE(r.abstract_clean, '')) LIKE '%' || LOWER(:likeQuery) || '%' OR
              LOWER(COALESCE(r.prodi_name, '')) LIKE '%' || LOWER(:likeQuery) || '%' OR
              EXISTS (SELECT 1 FROM rama_authors a WHERE a.record_id = r.id AND LOWER(a.display_name) LIKE '%' || LOWER(:likeQuery) || '%') OR
              EXISTS (SELECT 1 FROM rama_advisors adv2 WHERE adv2.record_id = r.id AND LOWER(adv2.display_name) LIKE '%' || LOWER(:likeQuery) || '%') OR
              EXISTS (SELECT 1 FROM rama_subjects s WHERE s.record_id = r.id AND LOWER(s.label) LIKE '%' || LOWER(:likeQuery) || '%')
          )
        """
    )
    suspend fun countRecordsFallback(
        publishedOnly: Int,
        level: String?,
        prodiName: String?,
        year: Int?,
        tier: String?,
        bookmarkedOnly: Int,
        advisorQuery: String?,
        likeQuery: String?
    ): Int

    @Query("SELECT * FROM rama_records WHERE id IN (:ids)")
    suspend fun getRecordsByIds(ids: List<Long>): List<RamaRecordEntity>

    @Query("SELECT * FROM rama_records WHERE is_deleted = 0 AND EXISTS (SELECT 1 FROM rama_advisors adv WHERE adv.record_id = rama_records.id AND LOWER(adv.display_name) = LOWER(:advisorName)) ORDER BY publication_year DESC")
    suspend fun getRecordsByAdvisorExact(advisorName: String): List<RamaRecordEntity>
}

@Dao
interface AcademicDao {
    @Query("SELECT * FROM schedule_entries ORDER BY course_name ASC")
    fun observeSchedules(): Flow<List<ScheduleEntryEntity>>

    @Query("SELECT * FROM schedule_entries")
    suspend fun getAllSchedules(): List<ScheduleEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(entry: ScheduleEntryEntity): Long

    @Query("DELETE FROM schedule_entries WHERE id = :id")
    suspend fun deleteSchedule(id: Long)

    @Query("SELECT * FROM course_entries ORDER BY semester ASC, course_name ASC")
    fun observeCourses(): Flow<List<CourseEntryEntity>>

    @Query("SELECT * FROM grade_entries ORDER BY semester ASC, course_name ASC")
    fun observeGrades(): Flow<List<GradeEntryEntity>>

    @Query("SELECT * FROM portal_snapshots ORDER BY captured_at_utc DESC")
    fun observePortalSnapshots(): Flow<List<PortalSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortalSnapshot(snapshot: PortalSnapshotEntity): Long

    @Query("DELETE FROM portal_snapshots")
    suspend fun clearPortalSnapshots()

    @Query("SELECT * FROM gpa_scenarios ORDER BY updated_at_utc DESC")
    fun observeGpaScenarios(): Flow<List<GpaScenarioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGpaScenario(scenario: GpaScenarioEntity): Long

    @Query("DELETE FROM gpa_scenarios WHERE id = :id")
    suspend fun deleteGpaScenario(id: Long)
}

@Dao
interface StorageAndDiagnosticDao {
    @Query("SELECT * FROM downloaded_files ORDER BY last_accessed_at_utc DESC")
    fun observeDownloadedFiles(): Flow<List<DownloadedFileEntity>>

    @Query("SELECT * FROM downloaded_files WHERE url = :url LIMIT 1")
    suspend fun getDownloadedFileByUrl(url: String): DownloadedFileEntity?

    @Query("SELECT COALESCE(SUM(size_bytes), 0) FROM downloaded_files")
    fun observeTotalDownloadBytes(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedFile(file: DownloadedFileEntity): Long

    @Query("DELETE FROM downloaded_files WHERE id = :id")
    suspend fun deleteDownloadedFile(id: Long)

    @Query("DELETE FROM downloaded_files")
    suspend fun clearAllDownloadedFiles()

    // A-06.4: unduhan yatim = record induk tidak ada atau sudah tombstone (is_deleted).
    @Query(
        "SELECT * FROM downloaded_files WHERE oai_identifier NOT IN " +
            "(SELECT oai_identifier FROM rama_records WHERE is_deleted = 0)"
    )
    suspend fun getOrphanedDownloadedFiles(): List<DownloadedFileEntity>

    @Query("SELECT * FROM diagnostic_events ORDER BY id DESC LIMIT 200")
    fun observeDiagnostics(): Flow<List<DiagnosticEventEntity>>

    @Query("SELECT * FROM diagnostic_events ORDER BY id DESC LIMIT 500")
    suspend fun getDiagnosticsForExport(): List<DiagnosticEventEntity>

    @Insert
    suspend fun insertDiagnostic(event: DiagnosticEventEntity)

    @Query("DELETE FROM diagnostic_events WHERE id NOT IN (SELECT id FROM diagnostic_events ORDER BY id DESC LIMIT :keepCount)")
    suspend fun trimDiagnostics(keepCount: Int = 500)

    @Query("DELETE FROM diagnostic_events")
    suspend fun clearDiagnostics()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordMigration(migration: SchemaMigrationEntity)
}

@Dao
interface AiHistoryDao {
    @Query("SELECT * FROM ai_conversations ORDER BY updated_at_ms DESC LIMIT 100")
    fun observeConversations(): Flow<List<AiConversationEntity>>

    @Query("SELECT * FROM ai_conversations WHERE id = :id LIMIT 1")
    suspend fun getConversationById(id: String): AiConversationEntity?

    @Upsert
    suspend fun upsertConversation(conversation: AiConversationEntity)

    @Query("SELECT * FROM ai_messages WHERE conversation_id = :conversationId ORDER BY sequence_index ASC")
    suspend fun getMessages(conversationId: String): List<AiMessageEntity>

    @Upsert
    suspend fun upsertMessage(message: AiMessageEntity)

    @Query("DELETE FROM ai_conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)

    @Query("DELETE FROM ai_conversations")
    suspend fun clearAllConversations()

    // A-07 retensi: batasi riwayat AI yang disimpan lokal ke percakapan-terbaru terbanyak
    // (FK CASCADE menghapus pesan ikutannya). Query lama LIMIT 100 di observe hanya membatasi tampilan.
    @Query(
        "DELETE FROM ai_conversations WHERE id NOT IN " +
            "(SELECT id FROM ai_conversations ORDER BY updated_at_ms DESC LIMIT :keep)"
    )
    suspend fun pruneConversations(keep: Int)
}

@Dao
interface ResearchToolsDao {
    // Journal bookmarks
    @Query("SELECT * FROM journal_bookmarks ORDER BY saved_at_ms DESC")
    fun observeJournalBookmarks(): Flow<List<SavedJournalBookmarkEntity>>

    @Upsert
    suspend fun upsertJournalBookmark(bookmark: SavedJournalBookmarkEntity)

    @Query("DELETE FROM journal_bookmarks WHERE id = :id")
    suspend fun deleteJournalBookmark(id: String)

    // SLR records
    @Query("SELECT * FROM slr_records ORDER BY updated_at_ms DESC")
    fun observeSlrRecords(): Flow<List<SlrRecordEntity>>

    @Upsert
    suspend fun upsertSlrRecord(record: SlrRecordEntity)

    @Upsert
    suspend fun upsertSlrRecords(records: List<SlrRecordEntity>)

    @Query("DELETE FROM slr_records WHERE id = :id")
    suspend fun deleteSlrRecord(id: String)

    @Query("DELETE FROM slr_records")
    suspend fun clearSlrRecords()

    // Qualitative participants (L7 anonymized mapping)
    @Query("SELECT * FROM qual_participants ORDER BY alias_code ASC")
    fun observeQualParticipants(): Flow<List<QualParticipantEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQualParticipant(participant: QualParticipantEntity): Long

    @Query("DELETE FROM qual_participants WHERE id = :id")
    suspend fun deleteQualParticipant(id: Long)

    // Qualitative codebook
    @Query("SELECT * FROM qual_codes ORDER BY code_name ASC")
    fun observeQualCodes(): Flow<List<QualCodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQualCode(code: QualCodeEntity): Long

    @Query("DELETE FROM qual_codes WHERE id = :id")
    suspend fun deleteQualCode(id: Long)

    // Mixed Methods Joint Display Matrix
    @Query("SELECT * FROM joint_display_rows ORDER BY sort_order ASC, id ASC")
    fun observeJointDisplayRows(): Flow<List<JointDisplayRowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJointDisplayRow(row: JointDisplayRowEntity): Long

    @Query("DELETE FROM joint_display_rows WHERE id = :id")
    suspend fun deleteJointDisplayRow(id: Long)

    // Thesis Checklist Bab I-V
    @Query("SELECT * FROM thesis_checklist_items ORDER BY sort_order ASC, id ASC")
    fun observeThesisChecklist(): Flow<List<ThesisChecklistItemEntity>>

    @Upsert
    suspend fun upsertThesisChecklistItem(item: ThesisChecklistItemEntity)

    @Upsert
    suspend fun upsertThesisChecklistItems(items: List<ThesisChecklistItemEntity>)

    @Query("SELECT COUNT(*) FROM thesis_checklist_items")
    suspend fun countThesisChecklistItems(): Int
}

