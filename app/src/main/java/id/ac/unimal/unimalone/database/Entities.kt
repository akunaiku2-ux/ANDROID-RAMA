package id.ac.unimal.unimalone.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "schema_migrations")
data class SchemaMigrationEntity(
    @PrimaryKey val version: Int,
    @ColumnInfo(name = "applied_at_utc") val appliedAtUtc: String,
    val description: String
)

@Entity(
    tableName = "rama_records",
    indices = [
        Index(value = ["oai_identifier"], unique = true),
        Index(value = ["status"]),
        Index(value = ["publication_year"]),
        Index(value = ["prodi_name"]),
        Index(value = ["qualification_level"]),
        Index(value = ["attachment_tier"]),
        Index(value = ["datestamp_utc"])
    ]
)
data class RamaRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "oai_identifier") val oaiIdentifier: String,
    @ColumnInfo(name = "eprint_id") val eprintId: Long?,
    @ColumnInfo(name = "datestamp_utc") val datestampUtc: String,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    val status: String,
    @ColumnInfo(name = "record_type") val recordType: String = "",
    @ColumnInfo(name = "qualification_level") val qualificationLevel: String?,
    @ColumnInfo(name = "qualification_name") val qualificationName: String?,
    @ColumnInfo(name = "prodi_code") val prodiCode: String?,
    @ColumnInfo(name = "prodi_name") val prodiName: String?,
    @ColumnInfo(name = "title_raw") val titleRaw: String,
    @ColumnInfo(name = "title_clean") val titleClean: String,
    @ColumnInfo(name = "title_is_ocr_noisy") val titleIsOcrNoisy: Boolean = false,
    @ColumnInfo(name = "abstract_raw") val abstractRaw: String?,
    @ColumnInfo(name = "abstract_clean") val abstractClean: String?,
    @ColumnInfo(name = "set_specs_csv") val setSpecsCsv: String = "",
    @ColumnInfo(name = "date_raw") val dateRaw: String?,
    @ColumnInfo(name = "issued_raw") val issuedRaw: String?,
    @ColumnInfo(name = "publication_year") val publicationYear: Int?,
    @ColumnInfo(name = "eprint_url") val eprintUrl: String?,
    @ColumnInfo(name = "attachment_tier") val attachmentTier: String,
    @ColumnInfo(name = "metadata_source") val metadataSource: String,
    @ColumnInfo(name = "updated_at_utc") val updatedAtUtc: String
)

@Entity(
    tableName = "rama_authors",
    foreignKeys = [ForeignKey(
        entity = RamaRecordEntity::class,
        parentColumns = ["id"],
        childColumns = ["record_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("record_id"), Index("display_name")]
)
data class RamaAuthorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "record_id") val recordId: Long,
    @ColumnInfo(name = "raw_name") val rawName: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "position") val position: Int
)

@Entity(
    tableName = "rama_advisors",
    foreignKeys = [ForeignKey(
        entity = RamaRecordEntity::class,
        parentColumns = ["id"],
        childColumns = ["record_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("record_id"), Index("display_name")]
)
data class RamaAdvisorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "record_id") val recordId: Long,
    @ColumnInfo(name = "raw_name") val rawName: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "position") val position: Int
)

@Entity(
    tableName = "rama_subjects",
    foreignKeys = [ForeignKey(
        entity = RamaRecordEntity::class,
        parentColumns = ["id"],
        childColumns = ["record_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("record_id"), Index("label")]
)
data class RamaSubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "record_id") val recordId: Long,
    val code: String,
    val label: String
)

@Entity(
    tableName = "rama_attachments",
    foreignKeys = [ForeignKey(
        entity = RamaRecordEntity::class,
        parentColumns = ["id"],
        childColumns = ["record_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("record_id"), Index("url")]
)
data class RamaAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "record_id") val recordId: Long,
    @ColumnInfo(name = "remote_id") val remoteId: String?,
    @ColumnInfo(name = "doc_slot") val docSlot: Int?,
    val url: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    val extension: String,
    val category: String,
    @ColumnInfo(name = "access_rights") val accessRights: String,
    @ColumnInfo(name = "local_path") val localPath: String? = null,
    @ColumnInfo(name = "local_size_bytes") val localSizeBytes: Long? = null
)

@Entity(tableName = "rama_sets")
data class RamaSetEntity(
    @PrimaryKey @ColumnInfo(name = "set_spec_raw") val setSpecRaw: String,
    @ColumnInfo(name = "set_spec_decoded") val setSpecDecoded: String,
    @ColumnInfo(name = "set_name") val setName: String
)

@Entity(tableName = "rama_sync_state")
data class RamaSyncStateEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "watermark_datestamp_utc") val watermarkDatestampUtc: String? = null,
    @ColumnInfo(name = "resumption_token") val resumptionToken: String? = null,
    @ColumnInfo(name = "resumption_expires_at_utc") val resumptionExpiresAtUtc: String? = null,
    @ColumnInfo(name = "last_sync_at_utc") val lastSyncAtUtc: String? = null,
    @ColumnInfo(name = "last_sync_mode") val lastSyncMode: String? = null
)

@Entity(
    tableName = "rama_bookmarks",
    foreignKeys = [ForeignKey(
        entity = RamaRecordEntity::class,
        parentColumns = ["id"],
        childColumns = ["record_id"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class RamaBookmarkEntity(
    @PrimaryKey @ColumnInfo(name = "record_id") val recordId: Long,
    @ColumnInfo(name = "created_at_utc") val createdAtUtc: String
)

@Entity(
    tableName = "downloaded_files",
    indices = [Index(value = ["url"], unique = true)]
)
data class DownloadedFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    @ColumnInfo(name = "oai_identifier") val oaiIdentifier: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "local_path") val localPath: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    val sha256: String?,
    @ColumnInfo(name = "downloaded_at_utc") val downloadedAtUtc: String,
    @ColumnInfo(name = "last_accessed_at_utc") val lastAccessedAtUtc: String
)

@Entity(tableName = "portal_snapshots")
data class PortalSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "page_type") val pageType: String,
    @ColumnInfo(name = "captured_at_utc") val capturedAtUtc: String,
    @ColumnInfo(name = "parser_status") val parserStatus: String,
    val summary: String,
    @ColumnInfo(name = "payload_json") val payloadJson: String = "{}"
)

@Entity(tableName = "schedule_entries")
data class ScheduleEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "course_code") val courseCode: String,
    @ColumnInfo(name = "course_name") val courseName: String,
    @ColumnInfo(name = "day_of_week") val dayOfWeek: String,
    @ColumnInfo(name = "start_time") val startTime: String?,
    @ColumnInfo(name = "end_time") val endTime: String?,
    val room: String?,
    val lecturer: String?,
    @ColumnInfo(name = "source_label") val sourceLabel: String = "Manual"
)

@Entity(tableName = "course_entries")
data class CourseEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semester: String,
    @ColumnInfo(name = "course_code") val courseCode: String,
    @ColumnInfo(name = "course_name") val courseName: String,
    val credits: Int,
    @ColumnInfo(name = "is_official") val isOfficial: Boolean = false
)

@Entity(tableName = "grade_entries")
data class GradeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semester: String,
    @ColumnInfo(name = "course_code") val courseCode: String,
    @ColumnInfo(name = "course_name") val courseName: String,
    val credits: Int,
    @ColumnInfo(name = "letter_grade") val letterGrade: String,
    @ColumnInfo(name = "numeric_weight") val numericWeight: Double,
    @ColumnInfo(name = "is_official") val isOfficial: Boolean = false
)

@Entity(tableName = "gpa_scenarios")
data class GpaScenarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "retake_policy") val retakePolicy: String,
    @ColumnInfo(name = "courses_json") val coursesJson: String,
    @ColumnInfo(name = "updated_at_utc") val updatedAtUtc: String
)

@Entity(
    tableName = "diagnostic_events",
    indices = [Index("timestamp_utc")]
)
data class DiagnosticEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "timestamp_utc") val timestampUtc: String,
    val severity: String,
    val subsystem: String,
    @ColumnInfo(name = "correlation_id") val correlationId: String,
    @ColumnInfo(name = "message_redacted") val messageRedacted: String
)

@Entity(
    tableName = "ai_conversations",
    indices = [Index("updated_at_ms")]
)
data class AiConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val kind: String,
    @ColumnInfo(name = "oai_identifier") val oaiIdentifier: String? = null,
    @ColumnInfo(name = "attachment_label") val attachmentLabel: String? = null,
    @ColumnInfo(name = "mode_name") val modeName: String,
    @ColumnInfo(name = "preview_text") val previewText: String = "",
    @ColumnInfo(name = "message_count") val messageCount: Int = 0,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long
)

@Entity(
    tableName = "ai_messages",
    foreignKeys = [ForeignKey(
        entity = AiConversationEntity::class,
        parentColumns = ["id"],
        childColumns = ["conversation_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("conversation_id"), Index(value = ["conversation_id", "sequence_index"])]
)
data class AiMessageEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "conversation_id") val conversationId: String,
    val role: String,
    @ColumnInfo(name = "display_text") val displayText: String,
    @ColumnInfo(name = "model_text") val modelText: String,
    @ColumnInfo(name = "attachment_label") val attachmentLabel: String? = null,
    @ColumnInfo(name = "sources_json") val sourcesJson: String = "[]",
    @ColumnInfo(name = "mode_name") val modeName: String? = null,
    @ColumnInfo(name = "is_error") val isError: Boolean = false,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "sequence_index") val sequenceIndex: Int
)
