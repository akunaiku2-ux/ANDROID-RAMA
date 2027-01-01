<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/hero-light.svg">
    <img src=".github/assets/hero-light.svg" alt="Unimal One, aplikasi pendamping skripsi yang datanya tersimpan di HP dan tetap bisa dibuka saat WiFi mati" width="720">
  </picture>
</p>

<p align="center">
  <a href="#kalau-wifi-mati">WiFi mati</a> · <a href="#isinya">Isinya</a> · <a href="#keamanan-dan-privasi">Keamanan</a> · <a href="#rakit-sendiri">Rakit sendiri</a> · <a href="#yang-belum-beres">Belum beres</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/lisensi-Apache--2.0-43785D?style=flat-square" alt="Lisensi Apache-2.0" height="20">
  <img src="https://img.shields.io/badge/Android-minSdk%2024%20%7C%20arm64--v8a-544E42?style=flat-square" alt="Android minSdk 24 dan arm64-v8a" height="20">
  <img src="https://img.shields.io/badge/Kotlin-100%25%20%7C%20Compose%20M3-544E42?style=flat-square" alt="100% Kotlin dan Compose Material 3" height="20">
  <img src="https://img.shields.io/badge/versi-1.1.0-43785D?style=flat-square" alt="Versi 1.1.0" height="20">
</p>

## Kalau wifi mati

Unimal One ini aplikasi Android pendamping buat mahasiswa Unimal. Isinya data RAMA yang sudah diambil dan disimpan di HP, Portal akademik, pencarian skripsi offline, bookmark, ekspor sitasi, jadwal, sama pengingat kelas. WiFi kos lagi payah-payahnya? Buka aja aplikasinya. Datanya sudah di HP, nggak usah nunggu sinyal balik dulu.

Soal NIM, nggak usah khawatir berlebihan. NIM itu rahasia. Sebelum keluar dari HP, selalu ada konfirmasi dulu. Ke layanan AI juga gitu. Nggak langsung dikirim cuma karena tampilannya meyakinkan.

> [!IMPORTANT]
> Unimal One adalah aplikasi pendamping mahasiswa Universitas Malikussaleh, tapi tidak resmi. Aplikasi ini dikembangkan secara independen dan tidak berafiliasi, tidak dikelola, serta tidak mewakili Universitas Malikussaleh atau unit pengelola sistem akademik kampus mana pun.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/jendela-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/jendela-light.svg">
    <img src=".github/assets/jendela-light.svg" alt="Jendela kampus di malam hari dengan bulan sabit dan jendela menyala pastel" width="800">
  </picture>
</p>

<p align="center"><sub>Gedung kampus malam hari. Sekarang masuk ke RAMA-nya.</sub></p>

Data RAMA diambilnya pelan-pelan, halaman per halaman. Nggak langsung semuanya sekaligus. Terus kalau koneksi putus di tengah jalan cemana? Tenang aja, posisi terakhirnya tetap tercatat lewat datestamp dan `resumptionToken`. Tinggal lanjut dari titik itu, nggak usah ngulang dari halaman pertama.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur vertikal OAI-PMH 2.0 dari atas ke bawah lewat OkHttp TLS, OaiXmlParser, Room FTS5, pencarian offline, hingga ekspor sitasi dan aset lokal" width="660">
  </picture>
</p>

<p align="center"><sub>Baca dari atas ke bawah aja. Di atas itu datanya dari kampus, di bawah yang sudah masuk HP dan bisa dicari offline.</sub></p>

Parser XML-nya membaca metadata sebagai aliran, bukan ditampung sekaligus di memori. Kedalaman XML dibatasi sampai 32 level, dan prefix `rdf` langsung ditolak. Hasilnya masuk ke tabel `rama_records` dengan foreign key yang aktif, lalu bisa dicari lewat `rama_records_fts`, indeks FTS5 dengan `unicode61 remove_diacritics 2`. Kalau FTS5 tidak tersedia di perangkat, FTS4 atau LIKE yang dipakai sebagai cadangan. Detailnya cak tengok di [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), dan [skema RAMA](docs/data-model/rama-schema.md).

## Isinya

Isi aplikasinya ada di tabel ini. Mau ngecek satu-satu? Silakan buka kodenya langsung atau lihat [catatan rilis v1.0.0](dist/release-notes/v1.0.0.md). Nggak ada yang dibesar-besarkan kok.

| Bagian | Yang dikerjakan | Catatan teknis |
| --- | --- | --- |
| RAMA | Mengambil metadata OAI-PMH 2.0 dari `uketd_dc`, cadangan `oai_dc`. Judul, penulis, dan prodi dirapikan, lalu `setSpec` didekode dengan benar | Prefix `rdf` ditolak. Checkpoint memakai datestamp dan `resumptionToken` |
| Pencarian dan sitasi | Pencarian di perangkat lewat FTS5, dengan FTS4 atau LIKE sebagai cadangan kalau FTS5 tidak tersedia. Bookmark tersimpan lokal, sitasi bisa diekspor ke RIS, BibTeX, atau CSV | PDF dibuka lewat `PdfRenderer`, DOCX diekstrak dengan batas ukuran |
| Portal Akademik | Portal dibuka lewat HTTPS dulu. HTTP pulak baru dipakai kalau sudah disetujui. Alamat privat dan loopback ditolak, termasuk pas redirect | Selector masih `UNVERIFIED_DEFAULT` di `portal_selectors.toml`, impor profil TOML dibatasi 256 KB, Custom Tabs tersedia |
| Alat akademik | IPS dan IPK dihitung sampai skenario what-if. Retake-nya bisa pakai `HIGHEST` atau `LATEST`. Jadwal kuliah wajib ada jam yang valid | Pengingat kelas lewat `WorkManager`. `BootRescheduleReceiver` menjadwalkan ulang pengingat setelah HP menyala lagi |
| Pemindai | Barcode sama teks bisa dipindai pakai ML Kit, dari kamera langsung atau dari gambar | Kamera ditandai opsional di manifest (`android:required="false"`) |
| Asisten riset | Yang dibaca AI cuma data akademik publik. NIM dan PII nggak ikut dikirim | Firebase AI Logic dengan Google Search Grounding (`gemini-helium`), Deep Thinking (`gemini-4-carbon`, `ThinkingLevel.HIGH`), dan mode cepat (`gemini-3.5-flash-lite`). Tanpa Firestore dan tanpa Firebase Auth |
| Antarmuka | Dibangun dengan Kotlin dan Jetpack Compose Material 3. Tema Light, Dark, dan AMOLED tersedia, dan bahasa bisa diganti antara Indonesia dan Inggris saat aplikasi berjalan | Token visual ada di [DESIGN.md](DESIGN.md) |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/katalog-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/katalog-light.svg">
    <img src=".github/assets/katalog-light.svg" alt="Enam kartu katalog pastel untuk RAMA, Portal Akademik, pencarian dan sitasi, alat akademik, pemindai, dan asisten riset" width="680">
  </picture>
</p>

<p align="center"><sub>Kartunya ada enam, tiap kartu satu urusan. Lagi nyari yang mana, tinggal tunjuk aja.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/kompas-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/kompas-light.svg">
    <img src=".github/assets/kompas-light.svg" alt="Kompas riset dengan jarum berayun dan empat arah jurnal, open data, RSS, dan peta riset" width="700">
  </picture>
</p>

<p align="center"><sub>Buat yang lagi nyari bahan riset, empat jalan ini pintunya. Jurnal, Open Data, RSS, sama Peta Riset.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/laci-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/laci-light.svg">
    <img src=".github/assets/laci-light.svg" alt="Bingkai HP berisi delapan ikon jalan pintas RAMA, Portal, Jadwal, IPK, Pindai, Bookmark, Sitasi, dan Asisten" width="620">
  </picture>
</p>

<p align="center"><sub>Semua pintasan hariannya di sini. RAMA, Portal, Jadwal, IPK, Pindai, Bookmark, Sitasi, sama Asisten.</sub></p>

## Keamanan dan privasi

Cuma dua jalur yang boleh bawa data keluar dari HP. Portal lewat pemeriksaan HTTP. AI lewat pemeriksaan NIM dan PII. Dua-duanya berhenti dulu, nunggu jawaban. Belum dijawab, ya belum jalan.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Jalur Portal HTTPS-first dengan persetujuan HTTP, dan jalur AI publik dengan gerbang PII sebelum prompt meninggalkan HP" width="660">
  </picture>
</p>

Nah, tabel ini yang isinya angka semua. Ditulis apa adanya, persis yang tercatat di kode.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/zona-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/zona-light.svg">
    <img src=".github/assets/zona-light.svg" alt="Peta tiga zona data, permintaan Portal dan RAMA di atas, pemeriksaan HTTPS dan PII di tengah, lalu data yang tersimpan di HP di bawah" width="660">
  </picture>
</p>

<p align="center"><sub>Datanya lewat tiga lapis. Atas permintaan, tengah pemeriksaan, bawah penyimpanan di HP.</sub></p>

| Hal | Yang tercatat |
| --- | --- |
| Platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, source serta target Java 11 |
| Toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| ABI rilis | `arm64-v8a`, diatur lewat `ndk.abiFilters` pada `buildTypes.release` |
| Identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0`, `versionCode 2` |
| Penyimpanan | Room SQLite dengan FTS5, cadangannya FTS4 atau LIKE, DataStore Preferences, dan foreign key aktif sejak database dikonfigurasi |
| Jaringan | Cleartext global dimatikan total. Pengecualian sempit cuma buat `portal.unimal.ac.id`, ditambah allowlist host dan validasi URL sebelum setiap permintaan |
| Izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, dan `CAMERA` yang bersifat opsional |
| Proteksi perangkat | `allowBackup="false"`. Backup sama transfer perangkat ngecualikan database, preferensi, dan folder unduhan. API key opsional disimpan di brankas AES-256-GCM berbasis Android Keystore. Ada App Lock biometrik, `FLAG_SECURE` dinamis, dan log diagnostik yang sudah diredaksi |
| Telemetri | Telemetri nggak ada. Analitik pun nggak ada di kode. Catatan akademik tetap di HP. Nggak ada yang naik ke cloud |
| Lisensi | Apache-2.0. Dependensi pihak ketiga dan atribusi data RAMA tercantum di [NOTICE](NOTICE) |

Pengecualian cleartext buat `portal.unimal.ac.id` itu baru kepakai kalau HTTPS gagal dan persetujuan sudah dikasih. Daftar aset yang dilindungi dan ancaman yang diperhitungkan bisa dibaca di [privasi](docs/security/privacy.md) dan [threat model](docs/security/threat-model.md).

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/relwaktu-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/relwaktu-light.svg">
    <img src=".github/assets/relwaktu-light.svg" alt="Rel waktu pengingat dari jam yang tercatat, WorkManager, HP menyala lagi, sampai kelas dimulai" width="640">
  </picture>
</p>

<p align="center"><sub>Pengingatnya jalan kayak gini. Jam dicatat dulu, lalu dijadwalkan lewat `WorkManager`. HP-nya baru nyala pun, pengingat dijadwalkan ulang.</sub></p>

## Rakit sendiri

Mau build sendiri? Siapkan aja JDK, Android SDK 37, sama `google-services.json` buat task Firebase. Perintah di bawah ini sudah dicek ke build script dan catatan rilis v1.0.0, tinggal jalanin.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Hasil validasi v1.0.0? 19 dari 19 unit test lulus, `:app:lintVitalRelease` hijau semua! Build rilis membutuhkan keystore lewat `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`. Tanpa keystore, `:app:packageRelease` akan gagal. Catatan rilis mencantumkan APK debug-signed `unimal-one-android-debug-v1.0.0.apk` (27 MB, SHA-256 `e65abd399aa4c33d53ade8f6d82ac13e8481d579344c40cab2e57b40fce811ef`). APK itu tidak ada di repo ini, dan bukan APK rilis produksi yang ditandatangani.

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
| `app/src/main/assets/portal_selectors.toml` | Profil selector Portal dengan status `UNVERIFIED_DEFAULT`. Profilnya bisa tinggal ganti lewat pemilih berkas, batas impor 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | Tanda tangan build rilis. Nilainya nggak pernah disimpan di repo |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext global mati, satu pengecualian sempit untuk `portal.unimal.ac.id` |
| `app/src/main/res/xml/data_extraction_rules.xml` | Database, shared preferences, `no_backup/`, `datastore/`, sama `downloads/` dikecualikan dari backup cloud dan transfer perangkat |

Soal izinnya, alasannya dicatat satu-satu di `app/src/main/AndroidManifest.xml`. Pemakaian hariannya ada di [panduan Android](docs/user-guide/android.md).

</details>

<details>
<summary>Edit bersama agen</summary>

Aturan soal header lisensi Apache-2.0, catatan dev di berkas sumber, sama isolasi data contoh sintetis ada di [AGENTS.md](AGENTS.md). Agen yang ngedit repo ini wajib baca [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md) lebih dulu. Fiturnya berubah? README sama diagramnya ikut berubah di PR yang sama. Perubahan kecil di kode? Nggak usah ngusik README.

Workflow [readme-guard.yml](.github/workflows/readme-guard.yml) ngecek XML SVG, batas ukuran, `prefers-reduced-motion`, `transform-box`, tautan relatif, sama markup gambar di dalam `<p>`. Peringatan nadanya cuma saran kok. Ehe, nggak ngeblokir apa-apa.

</details>

<details>
<summary>Atribusi, lisensi pihak ketiga, dan notice</summary>

Unimal One lisensinya [Apache-2.0](LICENSE). Di header berkas sumber tertulis Copyright 2027 Sikik AAAA x CPPxCBBxADB.

Dependensinya antara lain Kotlin Standard Library dan kotlinx.coroutines, AndroidX Core, Lifecycle, Activity Compose, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, Browser, dan Biometric, OkHttp beserta Logging Interceptor, Moshi, serta Firebase AI Logic dan App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono berlisensi SIL Open Font License 1.1.

Atribusi data RAMA. Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## Yang belum beres

Tiga hal ini belum beres di v1.0.0, dan memang lebih baik ditulis terus terang dari awal. Kalau ditutup-tutupi, payah juga ujungnya.

<details>
<summary>Rincian yang belum beres di v1.0.0</summary>

1. **Selector Portal belum terverifikasi.** Profil bawaannya masih `UNVERIFIED_DEFAULT`. Kenapa? Sampel HTML habis login belum pernah ada. Aplikasi ini nggak mau ngarang data akademik contoh buat nutupin selector yang belum diuji. Yang bisa dipakai sekarang ada empat kok. Cek HTTPS langsung, setujui HTTP kalau memang perlu, impor profil TOML yang sudah divalidasi, atau pakai Custom Tabs.
2. **Keystore rilisnya nggak ada di sandbox.** Build produksi yang ditandatangani pun belum pernah dibuat sama sekali. Yang tercatat di v1.0.0 cuma APK debug-signed. Jangan salah kira itu rilis resmi ya.
3. **Belum diuji di perangkat fisik.** Validasi v1.0.0 isinya unit test, kompilasi, `lintVitalRelease`, sama verifikasi tanda tangan APK. Itu aja dulu yang sudah jalan. Uji jaringan langsung dan HP ARM64 sungguhan belum pernah jalan.

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

Udah, segitu aja isinya, bah. WiFi mati? Datanya tetap di HP.

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
