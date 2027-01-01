# Threat Model & Privacy Notes

## Protected Assets

NIM, Portal password, Portal/RAMA session cookies, CSRF tokens, API keys,
KRS/KHS/transcript/jadwal data, downloaded attachments, bookmarks, encrypted
credential vaults, the local SQLite database, redacted diagnostics.

## Adversaries in scope

Network attacker (MITM/DNS/redirect tricks), malicious server response
(XML/HTML/JSON bombs, credential-phishing login pages), malicious file the
user imports (oversized spreadsheet, ZIP entries, formula-injection CSVs),
log readers (shared bug reports / exported diagnostics), and a stolen
unlocked device with ADB/backup access.

## Controls implemented

1. **Transport:** HTTPS-first with `network_security_config.xml` global
   cleartext=false and a narrow `portal.unimal.ac.id` exception gated behind
   explicit user consent (again enforced by the shared interceptor, not just
   the UI). Public APIs use a separate HTTPS-only policy: no cleartext, no
   private/loopback/link-local IPs, no non-standard ports, no userinfo.
2. **Redirects & hosts:** Strict host allowlist; manual redirect handling
   capped at 5 hops; HTTPS→HTTP downgrade blocked; cross-host redirects
   strip Cookie/Authorization/X-Api-Key/CSRF headers. Cookie jars are
   isolated per session type (Portal cookies never go to RAMA hosts or
   public APIs).
3. **Parsing:** Streaming hardened `XmlPullParser` (DTD/external entities
   disabled, depth limit 32, `rdf` prefix blocked); bounded readers on every
   network/file path; spreadsheet ZIP entries individually capped (16 MiB);
   CSV exports neutralize leading `= + - @` formula injection.
4. **SQL:** Parameterized Room queries and FTS sanitization
   (quotes/operators stripped before MATCH).
5. **Backup:** `allowBackup="false"` + data-extraction exclusions for the
   database, preferences, shared prefs, vault files, and downloads.
6. **Secrets:** Keystore AES-GCM vaults; corrupted vaults are never silently
   overwritten; clipboard password copies are sensitive-flagged with a 60 s
   TTL; `FLAG_SECURE` is available in settings.
7. **AI egress:** Client-side PII gate (`containsSensitiveData`) on every
   send path; App Check; raw tool data only with explicit consent.
8. **Logging:** Diagnostics pass through `LogRedactor` (device IDs, NIM,
   e-mail, tokens, API keys, passwords masked); zero telemetry/analytics.
9. **Downloads:** RAMA-host validation, byte caps, login/embargo HTML
   rejection, SHA-256 registry, orphan sweep keeps the registry honest.

## Known accepted risks (documented, not hidden)

- Portal credential entry is user-typed; the app never fetches credentials
  from anywhere. If a future Portal fixture enables parsing, the profile
  will be treated as untrusted input and re-audited.
- `PdfBytes` attachments are scanned by URL/type metadata, not by content
  scanning (product decision; content screening reference intentionally
  blank).
- OpenAlex/EuropePMC require the API key in the query string by provider
  design; URLs containing keys are redacted from all logs/exports.
