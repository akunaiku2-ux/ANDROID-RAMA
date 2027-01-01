# Architecture Overview

Unimal One is a single-module (`app`) Kotlin/Jetpack Compose application. Dependency
injection is manual: `UnimalOneApplication.onCreate` builds one `AppContainer`
(`app/AppContainer.kt`) that owns every repository, the HTTP factory, the credential
vault, and the Room database for the life of the process. `UnimalViewModel`
(AndroidViewModel) is the single UI-state orchestrator for all six screen groups.

## Layers

- `core/`: Error taxonomy (`AppError` sealed hierarchy, `AppResult`), injectable
  `Clock`, `AppConstants` (host allowlist, rate limits, size bounds), and bounded
  stream helpers (`readBoundedText`).
- `domain/`: Pure Kotlin models without Android/Compose dependencies
  (`RamaRecord`, `SyncMode`, `ColorPalette`, `AppSettings`, ...). UI labels are
  referenced by `@StringRes` ids so the layer stays Android-resource-light.
- `security/`: `LogRedactor` (PII/secret scrubbing for logs and diagnostics),
  `UrlSecurityValidator` (campus allowlist + public-HTTPS validation),
  `SecureCredentialStore` / `ApiKeyVault` (Keystore-backed encrypted vaults that
  distinguish "corrupted" from "empty" and refuse to overwrite unreadable data),
  `ParticipantCrypto`, `AppCheckConfig` (Firebase App Check bootstrap).
- `network/`: Single `HttpClientFactory` (OkHttp) - every client in the app is
  built by it (`client` for campus hosts, `createPublicHttpsClient` for public
  APIs); one shared `SecurityPolicyInterceptor` with `HttpPolicy.CAMPUS`
  (Unimal allowlist + Portal HTTP consent) or `HttpPolicy.PUBLIC_HTTPS`
  (HTTPS-only, no private IPs/non-standard ports). Redirect cap
  (`MAX_REDIRECTS = 5`), cross-host secret stripping, and HTTPS-downgrade
  blocking apply in both modes. `IsolatedSessionCookieJar`, bounded stream readers.
- `database/`: Room schema v3 (`UnimalDatabase`, `exportSchema = true` with
  schemas under `app/schemas/`), parameterized DAOs, FTS5/FTS4 search, redacted
  `DiagnosticLogger`. Migrations `1→2` (AI history) and `2→3` (research tools)
  are hand-written and covered by unit tests. Foreign keys are enabled at open.
- `rama/`: `RamaRepository` (OAI-PMH sync + offline search), `OaiXmlParser`
  (hardened streaming parser), `RamaNormalizer`, `SetSpecDecoder`,
  `RamaAuthManager`, `AttachmentDownloadManager` (bounded downloads + orphan
  sweep), `RamaWebIndexClient` (live HTML index fallback), `CitationExporter`.
- `portal/`: `PortalSelectorEngine` with `UNVERIFIED_DEFAULT` TOML profile and
  the official campus directory. Native Portal parsing stays disabled until a
  sanitized fixture exists - no fabricated selectors or grades.
- `academic/`: `AcademicEngine` (GPA/IPS calculations, schedule conflict
  detection), `AcademicRepository`, `ClassReminderWorker` (WorkManager periodic
  reminders + boot reschedule).
- `ai/`: `ResearchAiService` (Firebase AI Logic, public data only),
  `AiHistoryRepository` (local chat history, capped at 100 conversations),
  `AiToolBridge` (per-tool context payloads), `FileTextExtractor` (bounded
  PDF/DOCX/text extraction for attachments).
- `tools/`: Research tool engines and clients (statistics studio with bounded
  XLSX parsing, bibliometrics, journal multi-source search, RSS, open data,
  qualitative/mixed-methods helpers). Public-API clients are built by
  `HttpClientFactory.createPublicHttpsClient`.
- `settings/`: `SettingsRepository` (DataStore Preferences; corrupted files
  degrade to defaults instead of crash-looping the app).
- `design/` & `navigation/` & `feature/`: Material 3 Quiet Swiss theme
  (8 token-driven palettes + high-contrast mode, `UnimalShapes`,
  `UnimalMotion`, system reduced-motion support), adaptive bottom-bar/rail
  chrome (`useRail` on wide screens; custom bars, not stock
  NavigationBar/NavigationRail), 6 screen groups.

## Cross-cutting rules

- No backend, analytics, crash telemetry, or advertising SDKs. The only
  network egress is (a) Unimal hosts, (b) user-initiated public scholarly APIs,
  and (c) Firebase AI Logic for explicit user prompts.
- All file-picker and network reads are size-bounded; spreadsheet ZIP entries
  are individually capped; CSV exports neutralize formula injection.
- UI strings live in `values/strings.xml` + `values-en/strings.xml` with a
  CI-enforced parity gate (same key set, same format specifiers).
