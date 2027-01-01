<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/hero-light.svg">
    <img src=".github/assets/hero-light.svg" alt="Unimal One, aplikasi Android pendamping mahasiswa Universitas Malikussaleh" width="720">
  </picture>
</p>

<p align="center">
  <a href="#tentang-aplikasi">Tentang</a> · <a href="#fitur">Fitur</a> · <a href="#keamanan-dan-privasi">Keamanan</a> · <a href="#build-dari-kode">Build</a> · <a href="#keterbatasan">Keterbatasan</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/lisensi-Apache--2.0-43785D?style=flat-square" alt="Lisensi Apache-2.0" height="20">
  <img src="https://img.shields.io/badge/Android-minSdk%2024%20%7C%20arm64--v8a-544E42?style=flat-square" alt="Android minSdk 24 dan arm64-v8a" height="20">
  <img src="https://img.shields.io/badge/Kotlin-100%25%20%7C%20Compose%20M3-544E42?style=flat-square" alt="100% Kotlin dan Compose Material 3" height="20">
  <img src="https://img.shields.io/badge/versi-1.1.0-43785D?style=flat-square" alt="Versi 1.1.0" height="20">
</p>

## Tentang aplikasi

Unimal One adalah aplikasi Android pendamping mahasiswa Universitas Malikussaleh. Aplikasi ini mengambil data RAMA dan Portal akademik, menyimpannya di perangkat, lalu menyediakan pencarian offline, bookmark, ekspor sitasi, hitung IPS/IPK, jadwal kuliah, dan pengingat kelas. Data yang sudah tersimpan tetap dapat dibuka tanpa koneksi.

Data pribadi nggak dikirim sembarangan. NIM dan PII ditahan di perangkat, dan cuma data akademik publik yang boleh keluar untuk fitur AI. Konfirmasi selalu diminta sebelum pengiriman apa pun, termasuk ke layanan AI.

> [!IMPORTANT]
> Unimal One adalah aplikasi pendamping mahasiswa Universitas Malikussaleh, tapi tidak resmi. Aplikasi ini dikembangkan secara independen dan tidak berafiliasi, tidak dikelola, serta tidak mewakili Universitas Malikussaleh atau unit pengelola sistem akademik kampus mana pun.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/jendela-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/jendela-light.svg">
    <img src=".github/assets/jendela-light.svg" alt="Jendela kampus di malam hari dengan bulan sabit dan jendela menyala pastel" width="800">
  </picture>
</p>

<p align="center"><sub>Gedung kampus Universitas Malikussaleh.</sub></p>

Pengambilan data RAMA berjalan halaman per halaman. Jika koneksi terputus di tengah jalan, datestamp dan `resumptionToken` mencatat posisi terakhir. Pengambilan dapat dilanjutkan dari posisi itu tanpa mengulang dari halaman pertama.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur vertikal OAI-PMH 2.0 dari atas ke bawah lewat OkHttp TLS, OaiXmlParser, Room FTS5, pencarian offline, hingga ekspor sitasi dan aset lokal" width="660">
  </picture>
</p>

<p align="center"><sub>Alur pengambilan dan penyimpanan data RAMA.</sub></p>

Parser XML membaca metadata sebagai aliran, bukan ditampung sekaligus di memori. Kedalaman XML dibatasi sampai 32 level, dan prefix `rdf` langsung ditolak. Hasilnya masuk ke tabel `rama_records` dengan foreign key yang aktif, lalu dapat dicari lewat `rama_records_fts`, indeks FTS5 dengan `unicode61 remove_diacritics 2`. Jika FTS5 tidak tersedia di perangkat, FTS4 atau LIKE dipakai sebagai cadangan. Detailnya dapat ditengok di [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), dan [skema RAMA](docs/data-model/rama-schema.md).

## Fitur

Tabel berikut merangkum fitur aplikasi. Setiap baris dapat diverifikasi langsung di kode sumber atau di [catatan rilis v1.0.0](dist/release-notes/v1.0.0.md).

| Bagian | Yang dikerjakan | Catatan teknis |
| --- | --- | --- |
| RAMA | Mengambil metadata OAI-PMH 2.0 dari `uketd_dc`, cadangan `oai_dc`. Judul, penulis, dan prodi dirapikan, lalu `setSpec` didekode dengan benar | Prefix `rdf` ditolak. Checkpoint memakai datestamp dan `resumptionToken` |
| Pencarian dan sitasi | Pencarian di perangkat lewat FTS5, dengan FTS4 atau LIKE sebagai cadangan kalau FTS5 tidak tersedia. Bookmark tersimpan lokal, sitasi bisa diekspor ke RIS, BibTeX, atau CSV | PDF dibuka lewat `PdfRenderer`, DOCX diekstrak dengan batas ukuran |
| Portal Akademik | Portal dibuka lewat HTTPS terlebih dahulu. HTTP hanya dipakai setelah persetujuan diberikan. Alamat privat dan loopback ditolak, termasuk saat redirect | Selector masih `UNVERIFIED_DEFAULT` di `portal_selectors.toml`, impor profil TOML dibatasi 256 KB, Custom Tabs tersedia |
| Alat akademik | IPS dan IPK dihitung termasuk skenario what-if. Kebijakan retake dapat berupa `HIGHEST` atau `LATEST`. Jadwal kuliah harus memiliki jam yang valid | Pengingat kelas lewat `WorkManager`. `BootRescheduleReceiver` menjadwalkan ulang pengingat setelah HP menyala lagi |
| Pemindai | Barcode dan teks dipindai dengan ML Kit, dari kamera atau dari gambar yang dipilih pengguna | Kamera ditandai opsional di manifest (`android:required="false"`) |
| Asisten riset | Hanya data akademik publik yang dibaca. NIM dan PII tidak ikut dikirim | Firebase AI Logic dengan Google Search Grounding (`gemini-helium`), Deep Thinking (`gemini-4-carbon`, `ThinkingLevel.HIGH`), dan mode cepat (`gemini-3.5-flash-lite`). Tanpa Firestore dan tanpa Firebase Auth |
| Antarmuka | Dibangun dengan Kotlin dan Jetpack Compose Material 3. Tema Light, Dark, dan AMOLED tersedia, dan bahasa bisa diganti antara Indonesia dan Inggris saat aplikasi berjalan | Token visual ada di [DESIGN.md](DESIGN.md) |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/katalog-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/katalog-light.svg">
    <img src=".github/assets/katalog-light.svg" alt="Enam kartu katalog pastel untuk RAMA, Portal Akademik, pencarian dan sitasi, alat akademik, pemindai, dan asisten riset" width="680">
  </picture>
</p>

<p align="center"><sub>Enam kartu fitur aplikasi.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/kompas-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/kompas-light.svg">
    <img src=".github/assets/kompas-light.svg" alt="Kompas riset dengan jarum berayun dan empat arah jurnal, open data, RSS, dan peta riset" width="700">
  </picture>
</p>

<p align="center"><sub>Empat sumber riset. Jurnal, Open Data, RSS, dan Peta Riset.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/laci-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/laci-light.svg">
    <img src=".github/assets/laci-light.svg" alt="Bingkai HP berisi delapan ikon jalan pintas RAMA, Portal, Jadwal, IPK, Pindai, Bookmark, Sitasi, dan Asisten" width="620">
  </picture>
</p>

<p align="center"><sub>Delapan pintasan di layar utama.</sub></p>

## Keamanan dan privasi

Ada dua jalur yang dapat membawa data keluar dari perangkat. Jalur Portal melewati pemeriksaan HTTP. Jalur AI melewati pemeriksaan NIM dan PII. Keduanya meminta persetujuan sebelum mengirim apa pun.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Jalur Portal HTTPS-first dengan persetujuan HTTP, dan jalur AI publik dengan pemeriksaan PII sebelum prompt meninggalkan perangkat" width="660">
  </picture>
</p>

Tabel berikut mencatat konfigurasi teknis dan batasannya.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/zona-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/zona-light.svg">
    <img src=".github/assets/zona-light.svg" alt="Diagram tiga bagian data, permintaan Portal dan RAMA di atas, pemeriksaan HTTPS dan PII di tengah, dan penyimpanan di perangkat di bawah" width="660">
  </picture>
</p>

<p align="center"><sub>Tiga bagian data dan pemeriksaannya.</sub></p>

| Hal | Yang tercatat |
| --- | --- |
| Platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, source serta target Java 11 |
| Toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| ABI rilis | `arm64-v8a`, diatur lewat `ndk.abiFilters` pada `buildTypes.release` |
| Identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0`, `versionCode 2` |
| Penyimpanan | Room SQLite dengan FTS5, cadangannya FTS4 atau LIKE, DataStore Preferences, dan foreign key aktif sejak database dikonfigurasi |
| Jaringan | Cleartext global dimatikan. Pengecualiannya hanya untuk `portal.unimal.ac.id`, ditambah allowlist host dan validasi URL sebelum setiap permintaan |
| Izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, dan `CAMERA` yang bersifat opsional |
| Proteksi perangkat | `allowBackup="false"`. Aturan backup dan transfer mengecualikan database, preferensi, dan folder unduhan. API key opsional disimpan di brankas AES-256-GCM berbasis Android Keystore. Tersedia App Lock biometrik, `FLAG_SECURE` dinamis, dan log diagnostik yang diredaksi |
| Telemetri | Telemetri tidak ada. Analitik tidak ada di kode. Catatan akademik tetap disimpan di perangkat dan tidak naik ke cloud |
| Lisensi | Apache-2.0. Dependensi pihak ketiga dan atribusi data RAMA tercantum di [NOTICE](NOTICE) |

Pengecualian cleartext untuk `portal.unimal.ac.id` baru berlaku jika HTTPS gagal dan persetujuan telah diberikan. Daftar aset yang dilindungi dan ancaman yang diperhitungkan dapat dibaca di [privasi](docs/security/privacy.md) dan [threat model](docs/security/threat-model.md).

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/relwaktu-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/relwaktu-light.svg">
    <img src=".github/assets/relwaktu-light.svg" alt="Linimasa pengingat kelas dari jam yang tercatat, WorkManager, HP menyala lagi, sampai kelas dimulai" width="640">
  </picture>
</p>

<p align="center"><sub>Alur penjadwalan pengingat kelas.</sub></p>

## Build dari kode

Proyek ini dapat dibangun dari kode sumber. Yang dibutuhkan JDK, Android SDK 37, dan `google-services.json` untuk task Firebase. Dua perintah berikut sudah diverifikasi terhadap build script dan catatan rilis v1.0.0.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Hasil validasi v1.0.0 menunjukkan 19 dari 19 unit test lulus dan `:app:lintVitalRelease` hijau. Build rilis membutuhkan keystore lewat `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`. Tanpa keystore, `:app:packageRelease` akan gagal. Catatan rilis mencantumkan APK debug-signed `unimal-one-android-debug-v1.0.0.apk` (27 MB, SHA-256 `e65abd399aa4c33d53ade8f6d82ac13e8481d579344c40cab2e57b40fce811ef`). APK tersebut tidak tersedia di repo ini dan bukan APK rilis produksi yang ditandatangani.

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
.github/assets/                  pasangan SVG Light dan Dark untuk README
```

</details>

<details>
<summary>Konfigurasi, variabel lingkungan, dan izin</summary>

| Berkas atau variabel | Fungsi |
| --- | --- |
| `.env.example` | Contoh konfigurasi untuk Secrets Gradle Plugin. Firebase AI Logic memakai `google-services.json`, bukan `GEMINI_API_KEY` |
| `app/src/main/assets/portal_selectors.toml` | Profil selector Portal dengan status `UNVERIFIED_DEFAULT`. Profil dapat diganti lewat pemilih berkas, dengan batas impor 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | Tanda tangan build rilis. Nilainya tidak disimpan di repo |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext global mati, satu pengecualian sempit untuk `portal.unimal.ac.id` |
| `app/src/main/res/xml/data_extraction_rules.xml` | Database, shared preferences, `no_backup/`, `datastore/`, dan `downloads/` dikecualikan dari backup cloud dan transfer perangkat |

Alasan setiap izin tercatat di `app/src/main/AndroidManifest.xml`. Panduan pemakaian ada di [panduan Android](docs/user-guide/android.md).

</details>

<details>
<summary>Edit bersama agen</summary>

Aturan header lisensi Apache-2.0, catatan dev di berkas sumber, dan isolasi data contoh sintetis dijelaskan di [AGENTS.md](AGENTS.md). Agen yang mengedit repo ini perlu membaca [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md) lebih dulu. Jika fitur atau arsitektur berubah, README dan diagram terkait diperbarui dalam PR yang sama. Perubahan kecil pada kode tidak memerlukan perubahan README.

Workflow [readme-guard.yml](.github/workflows/readme-guard.yml) memeriksa XML SVG, batas ukuran, `prefers-reduced-motion`, `transform-box`, tautan relatif, dan markup gambar di dalam `<p>`. Peringatan nada di workflow tersebut bersifat saran dan tidak memblokir.

</details>

<details>
<summary>Atribusi, lisensi pihak ketiga, dan notice</summary>

Unimal One berlisensi [Apache-2.0](LICENSE). Header berkas sumber mencantumkan Copyright 2027 Sikik AAAA x CPPxCBBxADB.

Dependensinya antara lain Kotlin Standard Library dan kotlinx.coroutines, AndroidX Core, Lifecycle, Activity Compose, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, Browser, dan Biometric, OkHttp beserta Logging Interceptor, Moshi, serta Firebase AI Logic dan App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono berlisensi SIL Open Font License 1.1.

Atribusi data RAMA. Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## Keterbatasan

Keterbatasan ini sengaja ditulis terbuka. Ada tiga hal yang sampai sekarang nggak beres di v1.0.0.

<details>
<summary>Rincian keterbatasan v1.0.0</summary>

1. **Selector Portal belum terverifikasi.** Profil bawaannya masih `UNVERIFIED_DEFAULT` karena sampel HTML sesudah login belum pernah tersedia. Data akademik contoh tidak dibuat untuk menambal selector yang belum teruji. Pilihan yang tersedia sekarang adalah HTTPS langsung, HTTP dengan persetujuan, impor profil TOML yang sudah divalidasi, atau Custom Tabs.
2. **Keystore rilis belum ada di sandbox.** Build rilis produksi yang ditandatangani belum pernah dibuat. Artefak yang tercatat di v1.0.0 hanya APK debug-signed, bukan rilis produksi.
3. **Belum diuji di perangkat fisik.** Validasi v1.0.0 mencakup unit test, kompilasi, `lintVitalRelease`, dan verifikasi tanda tangan APK. Uji jaringan langsung dan perangkat ARM64 sungguhan belum dijalankan.

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

Selesai. Keterbatasan v1.0.0 sudah ditulis di bagian atas. Data yang sudah tersimpan tetap dapat dibuka tanpa koneksi.

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
