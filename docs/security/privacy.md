# Privacy Policy (Local-Only Core)

- Unimal One does not operate any backend server, analytics, crash telemetry, or advertising SDK.
- RAMA metadata, bookmarks, GPA scenarios, manual schedules, downloaded attachments, and redacted diagnostic logs are stored strictly on-device.
- Android cloud backup and device transfer are disabled for database, preferences, and downloads (`android:allowBackup="false"`).
- Optional AI Research Assistant calls send only the user's explicit public-data prompt through Firebase AI Logic (protected by App Check); client-side PII detection warns/blocks NIM, email, and password patterns.
