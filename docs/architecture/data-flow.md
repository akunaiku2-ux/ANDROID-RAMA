# Data Flow

1. **RAMA Sync:** User action -> `RamaRepository.runSync(mode)` -> resume-token /
   datestamp window resolved by `resolveRamaSyncStart` (INCREMENTAL keeps a
   saved resumption token only within a 60s expiry margin; QUICK_90_DAYS uses
   now−90d; FULL starts empty) -> `HttpClientFactory` campus client (OkHttp TLS +
   host allowlist + polite rate limit ≥1000ms, manual redirects capped at 5) ->
   `OaiXmlParser` (streaming `XmlPullParser`, DTD/external entities disabled,
   depth limit 32) -> `persistPageTransactional` (Room transaction over
   `rama_records`, authors, advisors, subjects, attachments; preserved local
   attachment paths are merged back by URL) -> checkpoint `rama_sync_state`
   (watermark + resumption token/expiry). An OAI `badResumptionToken` error
   clears the token and restarts once from the mode window.
   After a sync finishes, `UnimalViewModel` sweeps orphaned downloads (files
   whose parent record was deleted or tombstoned).
2. **Offline Search:** UI query -> `UnimalViewModel` -> `RamaRepository.search`
   -> sanitized FTS5/FTS4/LIKE parameterized query -> hydrated `RamaRecord`
   list. Live year/faculty facets may be enriched from the web index
   (`RamaWebIndexClient`, paged with a hard `MAX_LIVE_PAGE_SIZE` bound).
3. **Portal:** User action -> HTTPS-first probe -> if HTTPS fails, explicit
   consent dialog before any HTTP attempt (interceptor-enforced; OS
   cleartext stays off except the single portal domain) -> Custom Tabs browser
   OR a user-imported, size-validated (256 KB) TOML selector profile. Portal
   parsing remains `UNVERIFIED_DEFAULT` until a sanitized fixture exists.
4. **Downloads:** Record detail -> `AttachmentDownloadManager` validates the
   URL against the RAMA host, streams to a temp file under a byte cap, verifies
   content type (HTML login/embargo pages are rejected), renames into place,
   records SHA-256 in `downloaded_files`. Startup and post-sync orphan sweeps
   delete files whose records disappeared.
5. **Academic Tools:** Local-only IPS/IPK calculator, retake resolution, target
   estimator, WIB schedule conflict detection, statistics studio (XLSX parsed
   with per-entry decompression caps), and `WorkManager` class reminders
   (15-minute periodic checks, transient failures retried).
6. **Public scholarly APIs:** Tool clients (OpenAlex, Crossref, WorldBank, RSS,
   Semantic Scholar, EuropePMC, ...) run on factory-built HTTPS-only clients;
   responses are read through bounded readers and manual redirect handling.
7. **AI Research Assistant:** User enters a prompt -> PII gate
   (`LogRedactor.containsSensitiveData`: NIM, email, password/token patterns,
   long digit runs) on every send path (chat, tool sheet, composed tool
   context incl. consented raw snippets, extracted-text attachments) ->
   Firebase AI Logic (`gemini-helium` / Google Search grounding /
   `gemini-4-carbon` HIGH thinking / `gemini-3.5-flash-lite`) -> streamed
   response + grounding sources. Permanent errors (not found, unsupported,
   invalid argument, 401/403, App Check) are not retried across models;
   transient ones are. Chat history is stored locally and pruned to the
   newest 100 conversations.
