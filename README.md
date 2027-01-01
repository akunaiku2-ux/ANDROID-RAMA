<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/hero-light.svg">
    <img src=".github/assets/hero-light.svg" alt="Unimal One, rak skripsi yang ikut pulang saat wifi mati" width="720">
  </picture>
</p>

<p align="center">
  <a href="#malam-yang-belum-selesai">Malam ini</a> · <a href="#isi-rak-ini">Isi rak</a> · <a href="#hal-hal-yang-dijaga">Yang dijaga</a> · <a href="#dari-sini-kamu-bisa-merakitnya">Rakit</a> · <a href="#yang-belum-selesai">Belum selesai</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/lisensi-Apache--2.0-43785D?style=flat-square" alt="Lisensi Apache-2.0" height="20">
  <img src="https://img.shields.io/badge/Android-minSdk%2024%20%7C%20arm64--v8a-544E42?style=flat-square" alt="Android minSdk 24 dan arm64-v8a" height="20">
  <img src="https://img.shields.io/badge/Kotlin-100%25%20%7C%20Compose%20M3-544E42?style=flat-square" alt="100% Kotlin dan Compose Material 3" height="20">
  <img src="https://img.shields.io/badge/versi-1.1.0-43785D?style=flat-square" alt="Versi 1.1.0" height="20">
</p>

## Malam yang belum selesai

Ada malam ketika skripsi belum kelar, wifi kos sudah diam, dan satu-satunya jendela yang tersisa adalah tab Portal yang berputar tanpa ujung. Di malam seperti itu, Unimal One membawa rak RAMA pulang ke dalam kantong HP kamu. Judul, nama pembimbing, dan bookmark duduk di sana, sunyi tapi utuh, bahkan ketika sinyal sudah lama pergi entah ke mana.

Ia punya satu sifat yang agak keras kepala. Sebelum data meninggalkan perangkat, ia berhenti sebentar dan bertanya dulu. Nomor induk mahasiswa itu rahasia, dan ia tidak menyerahkannya begitu saja, termasuk kepada layanan AI yang kelihatannya ramah.

> [!IMPORTANT]
> Unimal One adalah aplikasi tidak resmi pendamping mahasiswa Universitas Malikussaleh. Ia dikembangkan secara independen dan tidak berafiliasi, tidak dikelola, serta tidak mewakili Universitas Malikussaleh atau unit pengelola sistem akademik kampus.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/jendela-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/jendela-light.svg">
    <img src=".github/assets/jendela-light.svg" alt="Jendela kampus di malam hari dengan bulan sabit dan jendela menyala pastel" width="800">
  </picture>
</p>

<p align="center"><sub>Jendela kampus setelah sebagian lorong gelap, satu dua masih menyala untuk bab yang belum selesai.</sub></p>

Rak ini tidak menarik seluruh lemari sekaligus. Ia membaca RAMA halaman demi halaman, dan kalau sinyal putus di tengah jalan, ia ingat titik terakhir ketika ia berhenti. Datestamp dan `resumptionToken` menjaga titik henti itu, jadi kamu tidak perlu mengulang dari halaman pertama.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur vertikal OAI-PMH 2.0 dari atas ke bawah lewat OkHttp TLS, OaiXmlParser, Room FTS5, pencarian offline, hingga ekspor sitasi dan aset lokal" width="660">
  </picture>
</p>

<p align="center"><sub>Diagram ini dibaca dari atas ke bawah, seperti satu kolom halaman yang dibuka tegak. Jalannya memang begitu, dari server kampus sampai ke rak di perangkatmu, dan semua pencarian berakhir di rak itu.</sub></p>

Parser XML membaca metadata sebagai aliran dan tidak mau tenggelam di dalamnya. Kedalaman XML dibatasi 32 level, dan prefix `rdf` ditolak. Hasilnya masuk ke tabel `rama_records` dengan foreign key yang aktif, lalu bisa dicari lewat `rama_records_fts`, indeks FTS5 dengan `unicode61 remove_diacritics 2`. Kalau FTS5 tidak tersedia, FTS4 atau LIKE menggantikannya. Uraian lengkapnya ada di [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), dan [skema RAMA](docs/data-model/rama-schema.md).

## Isi rak ini

Setiap baris di bawah ini bisa kamu cek sendiri di kode atau di [catatan rilis v1.0.0](dist/release-notes/v1.0.0.md). Tidak ada yang dibesar-besarkan supaya daftarnya terlihat lebih panjang.

| Bagian | Yang dikerjakan | Catatan teknis |
| --- | --- | --- |
| RAMA | Menarik metadata OAI-PMH 2.0 dari `uketd_dc`, cadangannya `oai_dc`, lalu merapikan judul, penulis, dan prodi. `setSpec` didekode dengan benar | Prefix `rdf` ditolak; checkpoint memakai datestamp dan `resumptionToken` |
| Pencarian dan sitasi | Pencarian berjalan di perangkat lewat FTS5, dengan FTS4 atau LIKE sebagai cadangan. Bookmark tersimpan, dan sitasi bisa diekspor sebagai RIS, BibTeX, atau CSV | PDF dibuka lewat `PdfRenderer`; DOCX diekstrak dengan batas ukuran |
| Portal Akademik | Portal dibuka lewat HTTPS dulu. HTTP hanya dipakai setelah kamu setujui. Alamat privat dan loopback ditolak, termasuk saat redirect | Selector berstatus `UNVERIFIED_DEFAULT` di `portal_selectors.toml`; impor profil TOML dibatasi 256 KB; Custom Tabs tersedia |
| Alat akademik | IPS dan IPK dihitung sampai skenario what-if, dengan kebijakan retake `HIGHEST` atau `LATEST`. Di rak yang sama duduk 22 alat pendamping, dari pencarian jurnal dan sitasi sampai peta riset dan RSS, dan isian formulirnya bertahan melewati putaran layar dan proses yang dimatikan sistem. Jadwal kuliah wajib punya jam yang valid | Pengingat kelas lewat `WorkManager`; `BootRescheduleReceiver` menjadwalkan ulang setelah ponsel menyala lagi |
| Pemindai | Barcode dan teks dipindai dengan ML Kit, dari kamera atau dari gambar yang kamu pilih sendiri | Kamera ditandai opsional di manifest (`android:required="false"`) |
| Asisten riset | Hanya membaca data akademik publik. Penjaga NIM dan PII berdiri di depan sebelum apa pun dikirim | Firebase AI Logic dengan Google Search Grounding (`gemini-helium`), Deep Thinking (`gemini-4-carbon`, `ThinkingLevel.HIGH`), dan mode cepat (`gemini-3.5-flash-lite`). Tanpa Firestore dan tanpa Firebase Auth |
| Antarmuka | Ditulis seluruhnya dengan Kotlin dan Jetpack Compose Material 3. Tema Light, Dark, dan AMOLED tersedia, dan bahasa Indonesia atau Inggris bisa berganti saat aplikasi berjalan | Token visual ada di [DESIGN.md](DESIGN.md) |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/katalog-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/katalog-light.svg">
    <img src=".github/assets/katalog-light.svg" alt="Enam kartu katalog pastel untuk RAMA, Portal Akademik, pencarian dan sitasi, alat akademik, pemindai, dan asisten riset" width="680">
  </picture>
</p>

<p align="center"><sub>Setiap kartu adalah satu rak dengan warnanya sendiri, supaya mata bisa menunjuk satu per satu tanpa membaca ulang dari awal.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/kompas-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/kompas-light.svg">
    <img src=".github/assets/kompas-light.svg" alt="Kompas riset dengan jarum berayun dan empat arah jurnal, open data, RSS, dan peta riset" width="700">
  </picture>
</p>

<p align="center"><sub>Kompasnya tidak menunjuk utara, ia menunjuk sumber berikutnya yang ingin kamu baca malam ini juga.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/laci-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/laci-light.svg">
    <img src=".github/assets/laci-light.svg" alt="Bingkai ponsel berisi delapan ikon jalan pintas RAMA, Portal, Jadwal, IPK, Pindai, Bookmark, Sitasi, dan Asisten" width="620">
  </picture>
</p>

<p align="center"><sub>Delapan jalan pintas di laci yang sama, berangkat dari bingkai ponsel yang sama setiap hari.</sub></p>

## Hal-hal yang dijaga

Dua jalur boleh keluar dari perangkat, dan keduanya melewati satu pintu. Pintu pertama bertanya soal HTTP, pintu kedua bertanya soal NIM. Tanpa jawabanmu, tidak ada yang berangkat.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Jalur Portal HTTPS-first dengan persetujuan HTTP, dan jalur AI publik dengan gerbang PII sebelum prompt meninggalkan perangkat" width="660">
  </picture>
</p>

Bagian ini sengaja dibuat membosankan, karena angka-angka di bawahnya harus tetap bisa dipercaya.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/zona-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/zona-light.svg">
    <img src=".github/assets/zona-light.svg" alt="Peta tiga zona data, permintaan Portal dan RAMA di atas, penjagaan HTTPS dan PII di tengah, lalu data yang menetap di perangkat di bawah" width="660">
  </picture>
</p>

<p align="center"><sub>Peta zonanya begini, permintaan di atas, penjagaan di tengah, dan semua yang lolos menetap di bawah dalam perangkatmu.</sub></p>

| Hal | Yang tercatat |
| --- | --- |
| Platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, source serta target Java 11 |
| Toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| ABI rilis | `arm64-v8a`, diatur lewat `ndk.abiFilters` pada `buildTypes.release` |
| Identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0`, `versionCode 2` |
| Penyimpanan | Room SQLite dengan FTS5 (FTS4 atau LIKE sebagai cadangan), DataStore Preferences, dan foreign key yang aktif sejak konfigurasi database |
| Jaringan | Cleartext global dimatikan. Satu pengecualian sempit untuk `portal.unimal.ac.id`, allowlist host, dan validasi URL sebelum setiap permintaan |
| Izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, dan `CAMERA` yang bersifat opsional |
| Proteksi perangkat | `allowBackup="false"`. Aturan backup dan transfer mengecualikan database, preferensi, dan folder unduhan. Brankas AES-256-GCM berbasis Android Keystore menyimpan API key opsional. App Lock biometrik, `FLAG_SECURE` dinamis, dan log diagnostik yang diredaksi |
| Telemetri | Tidak ada telemetri atau analitik di kode. Tidak ada penyimpanan cloud untuk catatan akademik |
| Lisensi | Apache-2.0. Dependensi pihak ketiga dan atribusi data RAMA tercantum di [NOTICE](NOTICE) |

Pengecualian cleartext untuk `portal.unimal.ac.id` baru dipakai setelah kamu menyetujuinya saat HTTPS gagal. Aset yang dilindungi dan ancaman yang diperhitungkan ada di [privasi](docs/security/privacy.md) dan [threat model](docs/security/threat-model.md).

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/relwaktu-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/relwaktu-light.svg">
    <img src=".github/assets/relwaktu-light.svg" alt="Rel waktu pengingat dari jam yang tercatat, WorkManager, ponsel menyala lagi, sampai kelas dimulai" width="640">
  </picture>
</p>

<p align="center"><sub>Pengingatnya turun lewat satu rel waktu, dari jam yang tercatat sampai ponsel yang baru menyala lagi.</sub></p>

## Dari sini kamu bisa merakitnya

Kalau kamu ingin merakitnya sendiri, siapkan JDK, Android SDK 37, dan `google-services.json` untuk task Firebase. Dua perintah di bawah ini sudah dicek terhadap build script dan catatan rilis v1.0.0.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Pada validasi v1.0.0, 19 dari 19 unit test lulus dan `:app:lintVitalRelease` hijau. Build rilis butuh keystore lewat `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`. Tanpa itu, `:app:packageRelease` gagal. Catatan rilis menyebut APK debug-signed `unimal-one-android-debug-v1.0.0.apk` (27 MB, SHA-256 `e65abd399aa4c33d53ade8f6d82ac13e8481d579344c40cab2e57b40fce811ef`). File APK itu tidak ada di repositori ini, dan ia bukan APK rilis yang ditandatangani untuk produksi.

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
| `app/src/main/assets/portal_selectors.toml` | Profil selector Portal dengan status bawaan `UNVERIFIED_DEFAULT`. Profil bisa diganti lewat pemilih berkas, dengan batas 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | Penandatanganan build rilis. Nilainya tidak disimpan di repositori |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext global mati, dengan pengecualian sempit untuk `portal.unimal.ac.id` |
| `app/src/main/res/xml/data_extraction_rules.xml` | Mengecualikan database, shared preferences, `no_backup/`, `datastore/`, dan `downloads/` dari backup cloud serta transfer perangkat |

Alasan setiap izin tercatat di `app/src/main/AndroidManifest.xml`. Panduan pemakaian harian ada di [panduan Android](docs/user-guide/android.md).

</details>

<details>
<summary>Menyunting bersama agen</summary>

Aturan header lisensi Apache-2.0, catatan dev santai pada berkas sumber, dan isolasi data contoh sintetis ada di [AGENTS.md](AGENTS.md). Agen yang menyentuh repositori ini membaca [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md) lebih dulu. Kalau fitur atau arsitektur berubah, README dan diagramnya ikut berubah di PR yang sama. Perubahan kecil di dalam kode tidak perlu mengusik surat ini.

Workflow [readme-guard.yml](.github/workflows/readme-guard.yml) memeriksa XML SVG, batas ukuran, `prefers-reduced-motion`, `transform-box`, tautan relatif, dan markup gambar di dalam `<p>`. Peringatan soal suara prosa di sana hanya bersifat saran, begitu juga pengingat sinkronisasinya.

</details>

<details>
<summary>Atribusi, lisensi pihak ketiga, dan notice</summary>

Unimal One dilisensikan di bawah [Apache-2.0](LICENSE). Header sumber mencantumkan Copyright 2027 Sikik AAAA x CPPxCBBxADB.

Dependensinya meliputi Kotlin Standard Library dan kotlinx.coroutines, AndroidX Core, Lifecycle, Activity Compose, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, Browser, dan Biometric, OkHttp beserta Logging Interceptor, Moshi, serta Firebase AI Logic dan App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono berlisensi SIL Open Font License 1.1.

Atribusi data RAMA. Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## Yang belum selesai

Ada tiga hal yang belum rampung di rilis v1.0.0. Lebih baik dibilang jujur sekarang daripada pura-pura di depan tab yang gagal terbuka.

<details>
<summary>Rincian batasan rilis v1.0.0</summary>

1. **Selector Portal belum terverifikasi.** Profil bawaan masih `UNVERIFIED_DEFAULT`, karena sampel HTML setelah login belum pernah tersedia. Aplikasi tidak mengarang data akademik contoh untuk menutupi selector yang belum diuji. Kamu bisa memeriksa HTTPS sendiri, menyetujui HTTP kalau memang perlu, mengimpor profil TOML yang sudah divalidasi, atau memakai Custom Tabs.
2. **Keystore rilis tidak ada di sandbox.** Build rilis yang ditandatangani untuk produksi belum pernah dibuat. Artefak yang tercatat di v1.0.0 adalah APK debug-signed.
3. **Belum diuji di perangkat fisik.** Validasi v1.0.0 meliputi unit test, kompilasi, `lintVitalRelease`, dan verifikasi tanda tangan APK. Uji jaringan langsung dan perangkat ARM64 sungguhan belum dijalankan.

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

Sinyal boleh pergi seperti ombak yang menarik diri dari pantai. Rak ini tetap di pasir, menunggu kamu kembali dengan bab yang belum selesai.

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
