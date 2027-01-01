# Architecture Overview

Layers:
- `core/`: Error taxonomy (`AppError`, `AppResult`), `Clock`, `AppConstants`.
- `domain/`: Pure Kotlin models without Android/Compose dependencies.
- `security/`: `LogRedactor`, `UrlSecurityValidator`, `SecureCredentialStore`, `AbiCompatibilityChecker`, `AppCheckConfig`.
- `network/`: Single `HttpClientFactory` (OkHttp) - every client in the app is built by it (`client` for campus hosts, `createPublicHttpsClient` for public APIs); one shared `SecurityPolicyInterceptor` with `HttpPolicy.CAMPUS` (Unimal allowlist + Portal HTTP consent) or `HttpPolicy.PUBLIC_HTTPS` (HTTPS-only, no private IPs/non-standard ports). Redirect cap, cross-host secret stripping, and HTTPS-downgrade blocking apply in both modes. `IsolatedSessionCookieJar`, bounded stream readers.
- `database/`: Room schema (`UnimalDatabase`), parameterized DAOs, FTS5/FTS4 search, redacted `DiagnosticLogger`.
- `rama/`: `SetSpecDecoder`, `RamaNormalizer`, `OaiXmlParser`, `CitationExporter`, `RamaRepository`, `AttachmentDownloadManager`.
- `portal/`: `PortalSelectorEngine` with `UNVERIFIED_DEFAULT` TOML profile and official campus directory.
- `academic/`: `AcademicEngine`, `AcademicRepository`, `ClassReminderWorker`.
- `ai/`: `ResearchAiService` (Firebase AI Logic, public data only).
- `design/` & `navigation/` & `feature/`: Material 3 Quiet Swiss theme (8 token-driven palettes + high-contrast mode), adaptive bottom-bar/rail chrome (`useRail` on wide screens; custom bars, not stock NavigationBar/NavigationRail), 6 screen groups.
