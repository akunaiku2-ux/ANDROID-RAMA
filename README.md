<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/hero-light.svg">
    <img src=".github/assets/hero-light.svg" alt="Unimal One, aplikasi pendamping mahasiswa Universitas Malikussaleh" width="100%">
  </picture>
</p>

<p align="center">
  <a href="#arsitektur">Arsitektur</a> · <a href="#kapabilitas">Kapabilitas</a> · <a href="#spesifikasi-dan-privasi">Spesifikasi</a> · <a href="#build-dan-pengujian">Build</a> · <a href="#batasan-yang-diketahui">Batasan</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/lisensi-Apache--2.0-0B6E4F?style=flat-square" alt="Lisensi Apache-2.0" height="20">
  <img src="https://img.shields.io/badge/Android-minSdk%2024%20%7C%20arm64--v8a-111113?style=flat-square" alt="Android minSdk 24 dan arm64-v8a" height="20">
  <img src="https://img.shields.io/badge/Kotlin-100%25%20%7C%20Compose%20M3-111113?style=flat-square" alt="100% Kotlin dan Compose Material 3" height="20">
  <img src="https://img.shields.io/badge/versi-1.1.0-0B6E4F?style=flat-square" alt="Versi 1.1.0" height="20">
</p>

Unimal One menyimpan metadata repositori skripsi RAMA Universitas Malikussaleh di SQLite perangkat, lalu mencarinya lewat FTS5 tanpa koneksi jaringan. Aplikasi ini juga membungkus akses Portal Akademik dengan HTTPS-first, menyediakan kalkulator IPS/IPK dan jadwal kuliah, serta asisten riset untuk data akademik publik. Catatan mahasiswa tidak dikirim ke server pihak ketiga; tidak ada telemetri maupun analitik.

> [!IMPORTANT]
> **Disclaimer Tidak Resmi:** Unimal One — Aplikasi Tidak Resmi Pendamping Mahasiswa Universitas Malikussaleh. Aplikasi ini dikembangkan secara independen dan tidak berafiliasi, tidak dikelola, serta tidak mewakili Universitas Malikussaleh atau unit pengelola sistem akademik kampus.

## Arsitektur

Sinkronisasi RAMA berjalan satu arah dari OAI-PMH 2.0 menuju indeks lokal. Diagram ini memperlihatkan jalur datanya.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur sinkronisasi RAMA dari OAI-PMH 2.0 lewat OkHttp TLS dan OaiXmlParser ke Room FTS5, pencarian offline, dan aset lokal" width="100%">
  </picture>
</p>

Parser `XmlPullParser` streaming memblokir DTD, entitas eksternal, kedalaman berlebih, dan prefix `rdf`. Tabel `rama_records` beserta tabel turunannya ditulis lewat Room dengan `foreign_keys = ON` dan WAL; indeks `rama_records_fts` memakai FTS5 `unicode61 remove_diacritics 2` dengan fallback FTS4 atau LIKE. Pencarian, bookmark, pembukaan lampiran, dan ekspor sitasi membaca database yang sama tanpa permintaan jaringan. Uraian lengkap ada di [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), dan [skema RAMA](docs/data-model/rama-schema.md).

Dua jalur yang keluar dari perangkat melewati gerbang berbeda:

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Gerbang keamanan Portal Akademik lewat HTTPS-first dan Custom Tabs, serta prompt riset lewat PII Guard menuju Firebase AI Logic" width="100%">
  </picture>
</p>

Portal menguji HTTPS terlebih dahulu dan meminta persetujuan eksplisit sebelum HTTP polos diizinkan. Prompt riset melewati pemeriksaan PII/NIM di sisi klien sebelum dikirim ke Firebase AI Logic. Detail ancaman dan kontrolnya ada di [threat model](docs/security/threat-model.md).

## Kapabilitas

| Subsystem | Yang diterapkan | Catatan teknis |
| --- | --- | --- |
| Repositori RAMA | Sinkronisasi OAI-PMH 2.0 `uketd_dc` dengan fallback satu kali ke `oai_dc`, dekode `setSpec` hex/literal, deteksi gangguan OCR | Prefix `rdf` diblokir; checkpoint memakai datestamp dan `resumptionToken` |
| Pencarian & sitasi | Pencarian lokal FTS5 dengan fallback FTS4/LIKE, filter jenjang/prodi/tahun/tier lampiran, bookmark, profil pembimbing dari agregasi kata kunci lokal | Ekspor RIS, BibTeX, dan CSV; pembaca PDF `PdfRenderer`, DOCX via `FileProvider` |
| Portal Akademik | Uji HTTPS-first, peringatan dan persetujuan HTTP, allowlist host, blokir redirect ke host privat atau loopback, mode Custom Tabs | Profil selector TOML berstatus `UNVERIFIED_DEFAULT`; lihat [status pemetaan](docs/data-model/portal-mapping.md) |
| Alat akademik | Kalkulator IPS/IPK dengan kebijakan retake `HIGHEST`/`LATEST`, estimasi target IPK, jadwal manual dengan deteksi bentrok WIB | Pengingat kelas `WorkManager` + `BootRescheduleReceiver`; direktori layanan resmi dan cache manager |
| Pemindai di perangkat | Pindai barcode ISBN/DOI dan OCR tabel/kuesioner memakai ML Kit, lewat kamera atau Photo Picker | Kamera ditandai opsional di manifest (`android:required="false"`) |
| Asisten riset AI | Firebase AI Logic tanpa API key di klien: `gemini-helium` + Google Search Grounding, `gemini-4-carbon` (`ThinkingLevel.HIGH`), `gemini-3.5-flash-lite` | Khusus data akademik publik dengan guard anti-NIM/PII; tanpa Firestore atau Firebase Auth |
| Antarmuka | 100% Kotlin, Jetpack Compose Material 3, tema Light/Dark/AMOLED, bahasa ID/EN yang berganti saat runtime | `NavigationBar`/`NavigationRail` adaptif; token visual di [DESIGN.md](DESIGN.md) |

## Spesifikasi dan Privasi

| Item | Nilai terverifikasi |
| --- | --- |
| Platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, Java 11 |
| Toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| ABI rilis | `arm64-v8a` (`ndk.abiFilters` pada `buildTypes.release`) dengan pemeriksaan `Build.SUPPORTED_ABIS` saat runtime |
| Identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0` / `versionCode 2` |
| Penyimpanan | Room SQLite + FTS5 (fallback FTS4/LIKE), WAL, `PRAGMA foreign_keys = ON`, DataStore Preferences |
| Jaringan | Satu klien OkHttp, cleartext global `false`, allowlist host, validasi redirect, batas ukuran respons |
| Izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, `CAMERA` (opsional) |
| Proteksi perangkat | `allowBackup="false"`, pengecualian backup/transfer untuk database dan preferensi, Android Keystore AES-256-GCM opsional, App Lock biometrik, `FLAG_SECURE` opsional, log diagnostik teredaksi |
| Telemetri | Nol telemetri, nol analitik, nol penyimpanan cloud untuk catatan akademik |
| Lisensi | Apache-2.0; dependensi pihak ketiga dan atribusi data RAMA di [NOTICE](NOTICE) |

Network security config membuka satu pengecualian cleartext sempit untuk `portal.unimal.ac.id`, dan hanya setelah pengguna menyetujuinya di dalam aplikasi saat HTTPS gagal. Kebijakan ini serta daftar aset yang dilindungi tercatat di [privasi](docs/security/privacy.md) dan [threat model](docs/security/threat-model.md).

## Build dan Pengujian

Build lokal memerlukan JDK 11 atau lebih baru untuk Gradle wrapper 9.3.1, Android SDK 37, dan `google-services.json` saat task Firebase diproses. Perintah berikut diverifikasi dari `app/build.gradle.kts` dan [catatan rilis v1.0.0](dist/release-notes/v1.0.0.md):

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Pada validasi v1.0.0, 19/19 unit test lulus dan `:app:lintVitalRelease` lolos. Pengemasan rilis produksi memerlukan upload keystore lewat `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`; bila tidak tersedia, `:app:packageRelease` gagal. Artefak debug-signed `dist/android-arm64/unimal-one-android-debug-v1.0.0.apk` (27 MB, SHA-256 `e65abd399aa4c33d53ade8f6d82ac13e8481d579344c40cab2e57b40fce811ef`) terdokumentasi di [catatan rilis](dist/release-notes/v1.0.0.md), bukan APK rilis bertanda tangan produksi.

<details>
<summary>Struktur repositori</summary>

```text
app/src/main/java/id/ac/unimal/unimalone/
  core, domain, security, network, database, rama, portal,
  academic, ai, design, navigation, feature, settings, tools
app/src/main/java/com/example/MainActivity.kt
app/src/main/res/              strings ID/EN, colors, xml keamanan, font, drawable
app/src/main/assets/           portal_selectors.toml, samples analitik lokal
docs/                          architecture, data-model, security, adr, user-guide, release
dist/release-notes/            catatan rilis
.agents/skills/                skill agen repositori, termasuk repo-readme
.github/assets/                pasangan SVG Light/Dark untuk README
```

</details>

<details>
<summary>Konfigurasi, variabel lingkungan, dan izin</summary>

| Berkas / variabel | Fungsi |
| --- | --- |
| `.env.example` | Contoh konfigurasi via plugin secrets; Firebase AI Logic memakai `google-services.json`, bukan `GEMINI_API_KEY` |
| `app/src/main/assets/portal_selectors.toml` | Profil selector Portal; status bawaan `UNVERIFIED_DEFAULT`, dapat diganti lewat SAF dengan batas impor 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | Penandatanganan build rilis; tidak disimpan di repositori |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext global mati, pengecualian sempit `portal.unimal.ac.id` dengan persetujuan pengguna |
| `app/src/main/res/xml/data_extraction_rules.xml` | Mengecualikan database, shared preferences, `no_backup/`, `datastore/`, dan `downloads/` dari backup cloud serta transfer perangkat |

Panduan pemakaian harian ada di [panduan Android](docs/user-guide/android.md); daftar izin dan alasan masing-masing mengikuti `AndroidManifest.xml`.

</details>

<details>
<summary>Bercontribusi dan pemeliharaan README</summary>

Sebelum mengubah kode, baca [AGENTS.md](AGENTS.md) untuk aturan wajib header lisensi Apache-2.0, catatan dev santai pada berkas sumber, dan isolasi data contoh sintetis. Setiap agen yang menyelesaikan tugas atau PR wajib mengevaluasi [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md) untuk menentukan apakah README dan diagram SVG perlu ikut diperbarui di PR yang sama. Perubahan internal yang tidak mengubah perilaku terdokumentasi tidak perlu memicu pembaruan README.

Workflow [readme-guard.yml](.github/workflows/readme-guard.yml) memvalidasi XML SVG, batas ukuran, `prefers-reduced-motion`, dan tautan relatif; pengingat sinkronisasi bersifat advisori dan tidak menggagalkan refaktor internal.

</details>

<details>
<summary>Atribusi, lisensi pihak ketiga, dan notice</summary>

Unimal One dilisensikan di bawah [Apache-2.0](LICENSE), copyright 2027 Sikik AAAA x CPPxCBBxADB.

Dependensi: Kotlin Standard Library & kotlinx.coroutines, AndroidX Core/Lifecycle/Activity Compose/Compose Material 3/Navigation Compose/Room/DataStore/WorkManager/Browser/Biometric, OkHttp & Logging Interceptor, Moshi, serta Firebase AI Logic & App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono (SIL Open Font License 1.1).

Data Attribution: Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## Batasan yang diketahui

<details>
<summary>Rincian batasan rilis v1.0.0</summary>

1. **Selector Portal belum terverifikasi.** Profil bawaan `UNVERIFIED_DEFAULT` karena sampel HTML pasca-login belum tersedia. Parsing KRS/KHS/Transkrip native sengaja dinonaktifkan dan tidak ada data akademik contoh yang dikarang. Pengguna dapat memverifikasi HTTPS, menyetujui HTTP bila perlu, mengimpor profil TOML tervalidasi, atau memakai Custom Tabs.
2. **Release keystore tidak ada di sandbox.** Build rilis bertanda tangan produksi belum dihasilkan; artefak yang terdokumentasi di v1.0.0 adalah APK debug-signed.
3. **Belum diuji pada perangkat fisik.** Validasi v1.0.0 mencakup unit test, kompilasi, `lintVitalRelease`, dan verifikasi tanda tangan APK, belum uji jaringan live atau perangkat ARM64 fisik.

</details>

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
