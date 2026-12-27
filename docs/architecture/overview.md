# Architecture Overview

Layers:
- `core/`: Error taxonomy (`AppError`, `AppResult`), `Clock`, `AppConstants`.
- `domain/`: Pure Kotlin models without Android/Compose dependencies.
- `security/`: `LogRedactor`, `UrlSecurityValidator`, `SecureCredentialStore`, `AbiCompatibilityChecker`, `AppCheckConfig`.
- `network/`: Single `HttpClientFactory` (OkHttp), `IsolatedSessionCookieJar`, bounded stream readers.
- `database/`: Room schema (`UnimalDatabase`), parameterized DAOs, FTS5/FTS4 search, redacted `DiagnosticLogger`.
- `rama/`: `SetSpecDecoder`, `RamaNormalizer`, `OaiXmlParser`, `CitationExporter`, `RamaRepository`, `AttachmentDownloadManager`.
- `portal/`: `PortalSelectorEngine` with `UNVERIFIED_DEFAULT` TOML profile and official campus directory.
- `academic/`: `AcademicEngine`, `AcademicRepository`, `ClassReminderWorker`.
- `ai/`: `ResearchAiService` (Firebase AI Logic, public data only).
- `design/` & `navigation/` & `feature/`: Material 3 Academic Deep Forest theme, adaptive NavigationBar/NavigationRail, 6 screen groups.
