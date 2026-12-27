# Threat Model & Privacy Notes

## Protected Assets
NIM, password Portal, cookies, CSRF tokens, KRS/KHS/transkrip/jadwal, downloaded attachments, bookmarks, local SQLite database, redacted diagnostics.

## Controls Implemented
1. HTTPS-first with `network_security_config.xml` global cleartext=false and narrow `portal.unimal.ac.id` exception gated behind explicit user consent.
2. Strict host allowlist & redirect blocking (localhost, loopback, private IP, link-local, metadata endpoints).
3. Streaming hardened `XmlPullParser` (DTD/external entities disabled, depth limit 32, `rdf` prefix blocked).
4. Parameterized Room SQL & FTS query sanitization.
5. `allowBackup="false"` and backup/transfer exclusion rules.
6. Client-side PII detection warning before any public-data AI prompt leaves the device.
7. Zero telemetry, zero analytics, zero cloud storage of student academic records.
