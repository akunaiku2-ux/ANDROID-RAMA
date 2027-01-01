# Privacy Policy (Local-Only Core)

- Unimal One does not operate any backend server, analytics, crash telemetry,
  or advertising SDK. There is no account system and no server-side copy of
  anything the user enters.
- Stored strictly on-device: RAMA metadata cache, bookmarks, GPA scenarios,
  manual schedules/courses/grades, AI chat history (pruned to the newest 100
  conversations), research-tool workspaces, downloaded attachments, and
  redacted diagnostic logs.
- Android cloud backup and device transfer are disabled
  (`android:allowBackup="false"` plus data-extraction rules for databases,
  preferences, vault files, and downloads).
- Secrets at rest: Portal credentials and API keys sit in Keystore-encrypted
  vaults under `noBackupFilesDir`. A corrupted vault is detected, preserved
  (never silently overwritten), and only cleared by an explicit user action.
  Passwords copied to the clipboard use the sensitive-clip flag with a 60 s
  auto-clear.
- Network egress, exhaustive list:
  - Unimal hosts (RAMA OAI-PMH, Portal) over the campus-policy client;
    Portal HTTP only after explicit user consent.
  - User-initiated public scholarly APIs (OpenAlex, Crossref, Semantic
    Scholar, EuropePMC, WorldBank, RSS feeds, ...) over a separate
    HTTPS-only client; API keys stay in the query string only where the
    provider requires it.
  - Firebase AI Logic for the optional AI Research Assistant. Only the
    user's explicit prompt (plus consented raw data snippets) is sent; a
    client-side PII gate blocks NIM/email/password-shaped content on every
    send path, and App Check protects the endpoint. Without a configured
    Firebase project the AI features simply stay offline.
- Text the user picks from files (PDF/DOCX/txt in the statistics studio and
  AI attachments) is parsed locally under size caps and never uploaded
  anywhere except the explicit AI send path above (with consent + PII gate
  for extracted text).
- Diagnostic exports pass through `LogRedactor`: device IDs, NIM-shaped
  numbers, e-mail addresses, tokens, API keys, and password-shaped
  key/value pairs are masked before anything leaves the device.
