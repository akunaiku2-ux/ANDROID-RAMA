# RAMA Local SQLite Schema

Tables:
- `schema_migrations`: version tracking
- `rama_records`: OAI-PMH records (`oai_identifier` unique, raw & normalized titles/abstracts, OCR flag, prodi code/name, qualification level, attachment tier, metadata source, soft delete tombstone)
- `rama_authors`, `rama_advisors`, `rama_subjects`, `rama_attachments`: relational child tables with `ON DELETE CASCADE`
- `rama_sets`: decoded `setSpec` records
- `rama_sync_state`: watermark datestamp + `resumptionToken` + expiration
- `rama_bookmarks`: protected user bookmarks
- `downloaded_files`: downloaded attachment registry with SHA-256 checksum
- `portal_snapshots`, `schedule_entries`, `course_entries`, `grade_entries`, `gpa_scenarios`, `diagnostic_events`
- `rama_records_fts`: virtual FTS5 table (`unicode61 remove_diacritics 2`) with automatic FTS4/LIKE fallback.
