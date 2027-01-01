<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/hero-light.svg">
    <img src=".github/assets/hero-light.svg" alt="Unimal One: rak skripsi yang ikut pulang saat wifi mati" width="100%">
  </picture>
</p>

<p align="center">
  <a href="#surat-pembuka">Surat pembuka</a> · <a href="#isi-raknya">Isi rak</a> · <a href="#yang-kujaga">Yang kujaga</a> · <a href="#membangun-dari-sini">Build</a> · <a href="#yang-belum-beres">Batas</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/lisensi-Apache--2.0-0B6E4F?style=flat-square" alt="Lisensi Apache-2.0" height="20">
  <img src="https://img.shields.io/badge/Android-minSdk%2024%20%7C%20arm64--v8a-111113?style=flat-square" alt="Android minSdk 24 dan arm64-v8a" height="20">
  <img src="https://img.shields.io/badge/Kotlin-100%25%20%7C%20Compose%20M3-111113?style=flat-square" alt="100% Kotlin dan Compose Material 3" height="20">
  <img src="https://img.shields.io/badge/versi-1.1.0-0B6E4F?style=flat-square" alt="Versi 1.1.0" height="20">
</p>

## Surat pembuka

Kadang skripsi belum selesai, wifi kos sudah putus, dan yang tersisa cuma satu tab Portal yang tak mau membuka halaman. Aku dibuat untuk malam seperti itu: membawa rak RAMA pulang ke SQLite di HP-mu, menyimpan judul dan bookmark supaya kamu bisa mencarinya lagi tanpa sinyal. Aku juga pelit soal NIM. Sebelum sebuah prompt pergi ke layanan AI atau koneksi turun ke HTTP polos, aku bertanya dulu.

> [!IMPORTANT]
> **Disclaimer Tidak Resmi:** Unimal One — Aplikasi Tidak Resmi Pendamping Mahasiswa Universitas Malikussaleh. Aplikasi ini dikembangkan secara independen dan tidak berafiliasi, tidak dikelola, serta tidak mewakili Universitas Malikussaleh atau unit pengelola sistem akademik kampus.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

Sinkronisasi berjalan satu arah mengikuti cara kamu membaca halaman: dari kiri ke kanan, turun, lalu kembali ke kiri. Kalau jaringan putus di tengah jalan, datestamp dan `resumptionToken` menyimpan titik henti itu supaya kamu tak mengulang dari awal.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur OAI-PMH 2.0 lewat OkHttp TLS, OaiXmlParser, Room FTS5, pencarian offline, hingga ekspor sitasi dan aset lokal" width="100%">
  </picture>
</p>

`XmlPullParser` membaca metadata sebagai aliran, membatasi kedalaman XML sampai 32 level, dan menolak prefix `rdf`. Hasilnya masuk ke tabel `rama_records` dengan foreign key aktif, lalu dicari lewat `rama_records_fts` (FTS5 `unicode61 remove_diacritics 2`, dengan fallback FTS4 atau LIKE). Pencarian, bookmark, dan ekspor sitasi membaca data yang sudah ada di perangkat. Uraian lengkapnya ada di [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), dan [skema RAMA](docs/data-model/rama-schema.md).

## Isi raknya

Yang tercatat di bawah ini semuanya bisa kamu temukan di kode atau di [catatan rilis v1.0.0](dist/release-notes/v1.0.0.md).

| Subsystem | Yang diterapkan | Detail teknis |
| --- | --- | --- |
| Repositori RAMA | Sinkronisasi OAI-PMH 2.0 `uketd_dc` dengan fallback ke `oai_dc`, dekode `setSpec`, normalisasi judul, penulis, dan prodi | Prefix `rdf` ditolak; checkpoint memakai datestamp dan `resumptionToken` |
| Pencarian & sitasi | Pencarian lokal FTS5 dengan fallback FTS4/LIKE, bookmark, ekspor RIS, BibTeX, dan CSV | Pembaca PDF lewat `PdfRenderer`; ekstraksi teks DOCX dengan batas ukuran |
| Portal Akademik | HTTPS-first dengan persetujuan eksplisit sebelum HTTP, validasi URL yang memblokir IP privat dan loopback, Custom Tabs, sesi terisolasi | Selector di `portal_selectors.toml` berstatus `UNVERIFIED_DEFAULT`; impor profil TOML dibatasi 256 KB |
| Alat akademik | Kalkulator IP/IPK dengan kebijakan retake `HIGHEST`/`LATEST` dan skenario what-if, jadwal kuliah dengan validasi jam | Pengingat kelas lewat `WorkManager`; `BootRescheduleReceiver` menjadwalkan ulang setelah boot |
| Pemindai | Pindai barcode dan OCR teks memakai ML Kit, dari kamera atau gambar yang dipilih lewat Photo Picker | Fitur kamera ditandai opsional di manifest (`android:required="false"`) |
| Asisten riset AI | Firebase AI Logic dengan Google Search Grounding (`gemini-helium`), mode Deep Thinking (`gemini-4-carbon`, `ThinkingLevel.HIGH`), dan fallback cepat (`gemini-3.5-flash-lite`) | Khusus data akademik publik dengan guard anti-NIM/PII; tanpa Firestore dan tanpa Firebase Auth |
| Antarmuka | 100% Kotlin, Jetpack Compose Material 3, tema Light, Dark, dan AMOLED, bahasa ID/EN yang berganti saat runtime | Token visual ada di [DESIGN.md](DESIGN.md) |

## Yang kujaga

Ada dua jalur yang boleh keluar dari perangkat. Keduanya berhenti di satu gerbang untuk bertanya: satu soal HTTP, satu soal NIM.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Jalur Portal HTTPS-first dengan persetujuan HTTP, dan jalur AI publik dengan gerbang PII sebelum prompt meninggalkan perangkat" width="100%">
  </picture>
</p>

| Item | Nilai terverifikasi |
| --- | --- |
| Platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, source/target Java 11 |
| Toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| ABI rilis | `arm64-v8a` (`ndk.abiFilters` pada `buildTypes.release`) |
| Identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0` / `versionCode 2` |
| Penyimpanan | Room SQLite + FTS5 (fallback FTS4/LIKE), DataStore Preferences, foreign key aktif saat konfigurasi database |
| Jaringan | Cleartext global `false`, satu pengecualian sempit untuk `portal.unimal.ac.id`, allowlist host, validasi URL sebelum setiap permintaan |
| Izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, `CAMERA` (opsional, `android:required="false"`) |
| Proteksi perangkat | `allowBackup="false"`, aturan ekstraksi backup dan transfer untuk database, preferensi, dan folder unduhan, brankas AES-256-GCM berbasis Android Keystore untuk API key opsional, App Lock biometrik, `FLAG_SECURE` dinamis, log diagnostik teredaksi |
| Telemetri | Tidak ada telemetri atau analitik di kode. Tidak ada penyimpanan cloud untuk catatan akademik |
| Lisensi | Apache-2.0; dependensi pihak ketiga dan atribusi data RAMA ada di [NOTICE](NOTICE) |

Pengecualian cleartext untuk `portal.unimal.ac.id` hanya berlaku setelah kamu menyetujuinya saat HTTPS gagal. Daftar aset yang dilindungi dan ancaman yang dipertimbangkan ada di [privasi](docs/security/privacy.md) dan [threat model](docs/security/threat-model.md).

## Membangun dari sini

Siapkan JDK, Android SDK 37, dan `google-services.json` untuk task Firebase. Dua perintah ini diverifikasi dari `app/build.gradle.kts` dan catatan rilis v1.0.0:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Pada validasi v1.0.0, 19/19 unit test lulus dan `:app:lintVitalRelease` lolos. Build rilis butuh keystore lewat `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`; tanpanya `:app:packageRelease` gagal. Catatan rilis mencatat APK debug-signed `unimal-one-android-debug-v1.0.0.apk` (27 MB, SHA-256 `e65abd399aa4c33d53ade8f6d82ac13e8481d579344c40cab2e57b40fce811ef`). File APK itu tidak ada di repositori ini, dan bukan APK rilis bertanda tangan produksi.

<details>
<summary>Isi direktori</summary>

```text
app/src/main/java/id/ac/unimal/unimalone/
  academic, ai, app, core, database, design, domain, feature,
  navigation, network, portal, rama, security, settings, tools
app/src/main/java/com/example/   MainActivity.kt, ui/
app/src/main/res/                strings ID/EN, colors, xml keamanan, font, drawable
app/src/main/assets/             portal_selectors.toml, samples/ (data contoh lokal)
docs/                            architecture, data-model, security, adr, user-guide, release
dist/release-notes/              catatan rilis
.agents/skills/                  skill agen repositori, termasuk repo-readme
.github/assets/                  pasangan SVG Light/Dark untuk README
```

</details>

<details>
<summary>Konfigurasi, variabel lingkungan, dan izin</summary>

| Berkas / variabel | Fungsi |
| --- | --- |
| `.env.example` | Contoh konfigurasi untuk Secrets Gradle Plugin. Firebase AI Logic memakai `google-services.json`, bukan `GEMINI_API_KEY` |
| `app/src/main/assets/portal_selectors.toml` | Profil selector Portal, status bawaan `UNVERIFIED_DEFAULT`; bisa diganti lewat pemilih berkas dengan batas 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | Penandatanganan build rilis; tidak disimpan di repositori |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext global mati, pengecualian sempit `portal.unimal.ac.id` |
| `app/src/main/res/xml/data_extraction_rules.xml` | Mengecualikan database, shared preferences, `no_backup/`, `datastore/`, dan `downloads/` dari backup cloud serta transfer perangkat |

Alasan tiap izin ada di `app/src/main/AndroidManifest.xml`. Panduan pemakaian harian ada di [panduan Android](docs/user-guide/android.md).

</details>

<details>
<summary>Menyunting bersama agen</summary>

Aturan header lisensi Apache-2.0, catatan dev santai pada berkas sumber, dan isolasi data contoh sintetis ada di [AGENTS.md](AGENTS.md). Agen yang menyelesaikan tugas atau PR wajib membuka [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md) lebih dulu. Perubahan fitur atau arsitektur harus ikut memperbarui surat ini dan diagramnya di PR yang sama. Perubahan kecil di dalam kode tidak perlu mengusiknya.

Workflow [readme-guard.yml](.github/workflows/readme-guard.yml) memeriksa XML SVG, batas ukuran, `prefers-reduced-motion`, tautan relatif, dan markup gambar di dalam `<p>`. Pengingat sinkronisasi di sana hanya advisori.

</details>

<details>
<summary>Atribusi, lisensi pihak ketiga, dan notice</summary>

Unimal One dilisensikan di bawah [Apache-2.0](LICENSE). Header sumber mencantumkan Copyright 2027 Sikik AAAA x CPPxCBBxADB.

Dependensi: Kotlin Standard Library & kotlinx.coroutines, AndroidX Core/Lifecycle/Activity Compose/Compose Material 3/Navigation Compose/Room/DataStore/WorkManager/Browser/Biometric, OkHttp & Logging Interceptor, Moshi, serta Firebase AI Logic & App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono (SIL Open Font License 1.1).

Data Attribution: Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## Yang belum beres

Tiga batas yang masih ada di rilis v1.0.0, ditulis apa adanya:

<details>
<summary>Rincian batasan rilis v1.0.0</summary>

1. **Selector Portal belum terverifikasi.** Profil bawaan `UNVERIFIED_DEFAULT` karena sampel HTML pasca-login belum tersedia. Aplikasi tidak mengarang data akademik contoh untuk menutupi selector yang belum terverifikasi. Kamu bisa memverifikasi HTTPS, menyetujui HTTP bila perlu, mengimpor profil TOML tervalidasi, atau memakai Custom Tabs.
2. **Release keystore tidak ada di sandbox.** Build rilis bertanda tangan produksi belum dihasilkan. Artefak yang tercatat di v1.0.0 adalah APK debug-signed.
3. **Belum diuji pada perangkat fisik.** Validasi v1.0.0 mencakup unit test, kompilasi, `lintVitalRelease`, dan verifikasi tanda tangan APK. Uji jaringan live dan perangkat ARM64 fisik belum dijalankan.

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

Raknya tetap di sini, meski wifi-mu belum kembali.

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
