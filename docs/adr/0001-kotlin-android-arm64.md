# ADR-0001: Native Android Kotlin-Only ARM64 Architecture

- **Status:** Accepted
- **Date:** 2026-12-27

## Context
Unimal One targets Android ARM64 (`arm64-v8a`) exclusively, prohibits Rust/custom JNI/NDK, prohibits external cloud databases for student records, and must integrate local offline RAMA search alongside user-requested Firebase AI Logic for public-data research assistance.

## Decision
- 100% Kotlin implementation using Jetpack Compose Material 3, Room SQLite (with FTS5 + FTS4/LIKE fallback), OkHttp via a single `HttpClientFactory` + shared `SecurityPolicyInterceptor` with two explicit modes (campus allowlist for Unimal hosts; HTTPS-only for public scholarly APIs - see `HttpPolicy`), WorkManager, DataStore Preferences, and `org.xmlpull.v1.XmlPullParser`.
- `ndk.abiFilters` restricted to `arm64-v8a` in release builds with runtime `Build.SUPPORTED_ABIS` gate.
- Firebase AI Logic (`ai_logic` only, no Firestore/Auth) strictly scoped to public academic queries with client-side PII redaction warning.
