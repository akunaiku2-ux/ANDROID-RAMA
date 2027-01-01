# Release Checklist — Unimal One v1.0.0 (Android ARM64)

## Code & security

- [x] 100% Kotlin, zero Rust / custom JNI
- [x] Release ABI filter pinned to `arm64-v8a`
- [x] `allowBackup=false` + data extraction exclusions
- [x] Network security config cleartext global `false` (portal-domain exception only, consent-gated)
- [x] Unofficial disclaimer displayed in Onboarding, Home, and Settings/About
- [x] Portal parser honestly marked `UNVERIFIED_DEFAULT`
- [x] Custom adaptive launcher icon (non-default) + labeled splash theme
- [x] Bilingual ID/EN string resources (parity gate in CI)
- [x] JVM unit tests covering core parsers, security validators, academic engine, Room migrations, orphan-download sweep
- [x] All HTTP clients built by `HttpClientFactory` (CAMPUS / PUBLIC_HTTPS policies)
- [x] Room `exportSchema = true` (schema JSON under `app/schemas/`)

## Build & QA

- [ ] Bump `versionCode`/`versionName`; confirm ABI-only `arm64-v8a` release artifacts
- [ ] Device smoke test: onboarding, RAMA sync + offline search, download, Portal consent path, backup exclusion (`bmgr`), App Lock
- [ ] TalkBack pass (headings, tab states, slider values, disambiguated icon buttons)
- [ ] Reduced-motion + predictive-back gesture pass on a real device
- [ ] Confirm first-frame < 2 s on a low-end device (splash + `reportFullyDrawn`)
- [ ] Generate baseline profile (needs device/emulator): add a `benchmark`
  app module, write `BaselineProfileGenerator` (journey: splash -> onboarding/
  home -> RAMA tab -> offline search), run
  `./gradlew :benchmark:generateReleaseBaselineProfile`, commit the result
  under `app/src/release/generated/baselineProfiles/`. Runtime side is ready:
  `androidx.profileinstaller` 1.4.1 is already a dependency.

## Known limitations (accepted, documented)

- Portal KRS/KHS parsing disabled pending a sanitized fixture.
- `PdfBytes` scanned by metadata, not content (product decision).
- Room schema JSON must be committed from a local dev build; CI cannot
  harvest it (artifact upload list comes back empty) — if missing, ship is
  blocked on `app/schemas/…/3.json` existing.
