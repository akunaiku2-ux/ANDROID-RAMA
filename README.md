# Unimal One

> **Disclaimer Tidak Resmi:** Unimal One — Aplikasi Tidak Resmi Pendamping Mahasiswa Universitas Malikussaleh. Aplikasi ini dikembangkan secara independen dan tidak berafiliasi, tidak dikelola, serta tidak mewakili Universitas Malikussaleh atau unit pengelola sistem akademik kampus.

## Fitur Utama
- **Repositori RAMA Offline (OAI-PMH 2.0):** Sinkronisasi `uketd_dc` (fallback satu kali ke `oai_dc`, prefix `rdf` diblokir), decoder `setSpec` hex/literal, deteksi gangguan OCR, pencarian lokal SQLite/FTS5 (dengan fallback FTS4/LIKE), filter jenjang/prodi/tahun/tier lampiran, bookmark, profil pembimbing berbasis agregasi kata kunci lokal, pembaca PDF `PdfRenderer`, pembukaan DOCX via `FileProvider`, dan ekspor sitasi RIS/BibTeX/CSV.
- **Portal Akademik (HTTPS-First):** Selalu menguji HTTPS terlebih dahulu, peringatan eksplisit dan persetujuan sebelum HTTP polos diizinkan, profil selector TOML berstatus `UNVERIFIED_DEFAULT` (tidak mengarang data akademik), mode browser eksternal via Custom Tabs, serta jadwal manual dengan deteksi bentrok WIB dan pengingat kelas `WorkManager`.
- **22 Alat Akademik:** pencarian jurnal multi-sumber, generator sitasi, penerjemah Boolean, pembantu penulisan akademik, perhitungan sampel (termasuk formula lanjutan), power & meta-analisis, studio statistik dan statistik cepat, perangkat kualitatif, SLR/PRISMA, mixed methods, data terbuka, berita RSS, peta riset, pemeriksa data skripsi, pembantu format skripsi, kalkulator IPS/IPK dengan kebijakan retake (`HIGHEST`/`LATEST`) dan penyimpanan skenario, estimator target IPK matematis, Pomodoro berbasis deadline monotonik, direktori layanan resmi Universitas Malikussaleh, dan cache manager yang melindungi bookmark. Seluruh alat menyimpan state formulirnya melewati rotasi layar, perpindahan sub-tab, dan process-death; tersedia dalam bahasa Indonesia dan Inggris; serta mengarahkan field aktif ke tampilan secara otomatis saat keyboard tampil.
- **Asisten Riset AI (Data Publik):** Didukung Firebase AI Logic (tanpa API key di klien) dengan `gemini-helium`, Google Search Grounding, `gemini-4-carbon` (`ThinkingLevel.HIGH`), dan `gemini-3.5-flash-lite` — dilindungi guardrail anti-NIM/PII agar data pribadi tidak pernah terkirim.
- **Keamanan & Privasi:** `allowBackup="false"`, data extraction rules mengecualikan database/preferensi, network security config cleartext global `false`, validasi host/redirect/SSRF, Android Keystore AES-256-GCM opsional, `FLAG_SECURE` opsional, App Lock biometrik, dan log diagnostik redacted.

## Arsitektur
- **Bahasa:** 100% Kotlin (tanpa Rust, tanpa NDK/JNI kustom)
- **UI:** Jetpack Compose Material 3 (Academic Deep Forest Green, Light/Dark/AMOLED, adaptive `NavigationBar`/`NavigationRail`)
- **Database:** Room SQLite + FTS5 (fallback FTS4/LIKE), WAL, `PRAGMA foreign_keys = ON`
- **Network:** OkHttp tunggal dengan TLS ketat, host allowlist, redirect validation, dan batas ukuran respons
- **Target ABI Rilis:** Android ARM64 (`arm64-v8a`)

## Build Lokal
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```
