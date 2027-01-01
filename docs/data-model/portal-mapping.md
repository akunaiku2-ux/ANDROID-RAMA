# Portal Mapping Status

- **Current Profile Status:** `UNVERIFIED_DEFAULT`
  (`app/src/main/assets/portal_selectors.toml`).
- Post-login HTML structure of `portal.unimal.ac.id` has not been supplied as a
  sanitized fixture, so native KRS/KHS/Transkrip parsing is intentionally
  disabled. No fabricated selectors or sample student grades are present
  anywhere in the app.
- What works today:
  - HTTPS-first Portal status probe (no credentials leave the app for this).
  - If HTTPS fails, HTTP is attempted only after an explicit in-app consent
    dialog; the shared `SecurityPolicyInterceptor` enforces this on every
    client, and `network_security_config.xml` keeps OS cleartext off for all
    hosts except the single portal domain.
  - Manual schedule entry with WIB conflict detection (offline, no scraping).
  - Opening Portal in the system browser / Custom Tabs via
    `ExternalIntentHelper` after allowlist validation.
  - Importing a user-supplied TOML selector profile through the system file
    picker; imports are capped at 256 KB (`MAX_TOML_IMPORT_BYTES`) and parsed
    defensively. A valid profile still requires a sanitized real-world
    fixture before parsing is enabled.
- Session hygiene: switching/deleting a Portal account clears only the portal
  host's cookies (`clearPortalSession` → `clearHost(PORTAL_HOST)`); the RAMA
  session survives. Portal credentials live in the encrypted
  `SecureCredentialStore` vault and are never written to logs (diagnostic
  logs pass through `LogRedactor`).
