# ADR-0001: Native Android Kotlin-Only ARM64 Architecture

- **Status:** Accepted
- **Date:** 2026-12-27
- **Amended:** 2026-12-31 (factored HTTP policy, Room v3 schema + export,
  orphan-download sweep, splash theme; see `docs/audit/`)

## Context

Unimal One targets Android ARM64 (`arm64-v8a`) exclusively, prohibits
Rust/custom JNI/NDK, prohibits external cloud databases for student records,
and must integrate local offline RAMA search alongside user-requested
Firebase AI Logic for public-data research assistance.

## Decision

- 100% Kotlin implementation using Jetpack Compose Material 3, Room SQLite
  (schema v3: FTS5 + FTS4/LIKE fallback, `exportSchema = true`, hand-written
  migrations 1→2→3 covered by unit tests), OkHttp via a single
  `HttpClientFactory` + shared `SecurityPolicyInterceptor` with two explicit
  modes (campus allowlist for Unimal hosts; HTTPS-only for public scholarly
  APIs — see `HttpPolicy.CAMPUS` / `HttpPolicy.PUBLIC_HTTPS`), WorkManager,
  DataStore Preferences, and `org.xmlpull.v1.XmlPullParser`.
- `ndk.abiFilters` restricted to `arm64-v8a` in release builds with runtime
  `Build.SUPPORTED_ABIS` gate.
- Manual DI: `UnimalOneApplication` builds a single `AppContainer` owning all
  repositories, client factory, vaults, and the database. `UnimalViewModel`
  is the single state orchestrator.
- Firebase AI Logic (`ai_logic` only, no Firestore/Auth) strictly scoped to
  public academic queries with a client-side PII gate on every send path.
- Downloads are registry-tracked (`downloaded_files`) and swept for orphans
  at startup and after each sync; an FK to `rama_records` is deliberately
  deferred (live web records may download without a synced row).

## Consequences

- One binary/target to test and release; no JNI surface to audit.
- Every network client inherits identical redirect/secret-stripping policy;
  adding a client means choosing a policy, not writing a builder.
- Room migrations are explicit artifacts: the schema JSON export and the
  chained-migration test must stay green for any schema change.
