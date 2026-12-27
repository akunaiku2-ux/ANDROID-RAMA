# Data Flow

1. **RAMA Sync:** User action -> `RamaRepository.runSync` -> `HttpClientFactory` (OkHttp TLS + host allowlist + rate limit >=1000ms) -> `OaiXmlParser` (streaming `XmlPullParser`) -> Room transaction (`rama_records`, authors, advisors, subjects, attachments) + FTS index -> checkpoint `rama_sync_state`.
2. **Offline Search:** UI query -> `UnimalViewModel` -> `RamaRepository.search` -> sanitized FTS5/FTS4/LIKE parameterized query -> hydrated `RamaRecord` list.
3. **Portal:** User action -> HTTPS-first probe -> if HTTPS fails, explicit consent dialog before HTTP -> Custom Tabs browser OR validated TOML selector profile.
4. **Academic Tools:** Local-only IPS/IPK calculator, retake resolution, target estimator, WIB schedule conflict detection, and `WorkManager` class reminders.
5. **AI Research Assistant:** User enters public non-personal prompt -> client-side PII guard -> Firebase AI Logic (`gemini-helium` / Google Search / `gemini-4-carbon` HIGH thinking / `gemini-3.5-flash-lite`) -> streamed response + grounding sources.
