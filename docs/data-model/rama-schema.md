# RAMA Local SQLite Schema

Room database `UnimalDatabase`, **version 3**, `exportSchema = true`
(generated JSON schemas land in `app/schemas/`). Foreign-key constraints are
enabled when the database is opened. Migrations: `1→2` adds AI conversation
history tables; `2→3` adds research-tool tables. Both are hand-written and
covered by `UnimalDatabaseV3MigrationTest` (including a chained 1→2→3
data-preservation test).

## Core RAMA tables

- `schema_migrations`: append-only version trail written by the app itself.
- `rama_records`: OAI-PMH records (`oai_identifier` UNIQUE index, raw &
  normalized titles/abstracts, OCR-noise flag, prodi code/name, qualification
  level/name, publication year, attachment tier, metadata source, soft-delete
  tombstone `is_deleted`, datestamp watermark fields).
- `rama_authors`, `rama_advisors`, `rama_subjects`, `rama_attachments`:
  relational child tables keyed by the record's surrogate id with
  `ON DELETE CASCADE`. Attachments carry `local_path`/`local_size_bytes` that
  survive page re-syncs (`mergePreservedAttachmentState`).
- `rama_sets`: decoded setSpec hierarchy for faculty/prodi filters.
- `rama_sync_state`: singleton checkpoint (watermark datestamp, resumption
  token + expiry, last sync mode/time).
- `rama_bookmarks`: user bookmarks, protected across re-syncs.
- `downloaded_files`: attachment download registry (URL unique, SHA-256,
  size, timestamps). There is deliberately **no FK** to `rama_records` yet:
  live (non-synced) web records can legitimately download attachments, and a
  hard FK would break that flow. Orphans are instead swept at startup and
  after each sync by `AttachmentDownloadManager.cleanupOrphanedDownloads()`
  (deletes both the row and the physical file when the parent record is
  missing or tombstoned). An FK + v4 migration remains possible later; the
  sweep stays necessary either way because FK cascades remove rows, not files.
- `rama_records_fts`: FTS5 virtual table (`unicode61 remove_diacritics 2`)
  with automatic FTS4/LIKE fallback for sanitized offline search.

## User data tables

- `portal_snapshots`, `schedule_entries`, `course_entries`, `grade_entries`,
  `gpa_scenarios`: manual academic data (schedules feed WIB conflict
  detection and class reminders).
- `ai_conversations` / `ai_messages`: local AI chat history (FK CASCADE,
  retention-capped to the newest 100 conversations by
  `AiHistoryRepository`).
- `journal_bookmarks`, `slr_records`, `qual_participants`, `qual_codes`,
  `joint_display_rows`, `thesis_checklist_items`: research-tool workspaces
  (participant real names are stored encrypted via `ParticipantCrypto`;
  a failed encryption aborts the save instead of storing an empty value).
- `diagnostic_events`: redacted diagnostic log (`LogRedactor`), capped by
  query/display windows.
- Vault files (not SQLite): `accounts_vault.enc` and `api_keys_vault.enc`
  under `noBackupFilesDir`, encrypted with Android Keystore keys. An
  undecryptable vault is treated as corrupted - saves refuse to overwrite it
  until the user explicitly clears credentials.
