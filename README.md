<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/hero-light.svg">
    <img src=".github/assets/hero-light.svg" alt="Unimal One, aplikasi Android pendamping mahasiswa Universitas Malikussaleh" width="720">
  </picture>
</p>

<p align="center">
  <a href="#ini-aplikasi-apa">Aplikasi ini</a> · <a href="#fiturnya-ada-apa-aja">Fiturnya</a> · <a href="#soal-keamanan-dan-privasi">Keamanan</a> · <a href="#rakit-sendiri">Build</a> · <a href="#yang-belum-beres">Yang kurang</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/lisensi-Apache--2.0-43785D?style=flat-square" alt="Lisensi Apache-2.0" height="20">
  <img src="https://img.shields.io/badge/Android-minSdk%2024%20%7C%20arm64--v8a-544E42?style=flat-square" alt="Android minSdk 24 dan arm64-v8a" height="20">
  <img src="https://img.shields.io/badge/Kotlin-100%25%20%7C%20Compose%20M3-544E42?style=flat-square" alt="100% Kotlin dan Compose Material 3" height="20">
  <img src="https://img.shields.io/badge/versi-1.1.0-43785D?style=flat-square" alt="Versi 1.1.0" height="20">
</p>

## Ini aplikasi apa

Unimal One ini aplikasi Android pendamping buat mahasiswa Unimal. Isinya data RAMA sama Portal akademik yang udah ditarik, terus disimpan di HP. Pencarian offline ada, bookmark ada, ekspor sitasi ada, hitung IPS/IPK ada, jadwal kuliah sama pengingat kelas juga ada. Jadi gini. WiFi kos lagi mati pas deadline mepet pun, datanya tetap bisa dibuka. Nggak usah nunggu sinyal. Nggak usah ngulang dari nol. Bukanya ya langsung aja.

Soal NIM, nah ini yang paling awak jaga. NIM itu data pribadi. Tak boleh asal keluar HP. Makanya sebelum apa pun dikirim keluar, konfirmasi dulu. Ke layanan AI pun sama. Nggak langsung meluncur cuma karena tombolnya kelihatan meyakinkan.

> [!IMPORTANT]
> Unimal One ini aplikasi pendamping buat mahasiswa Unimal, tapi bukan aplikasi resmi. Dibuat secara independen. Nggak berafiliasi sama Universitas Malikussaleh atau unit pengelola sistem akademik kampus mana pun. Nggak dikelola mereka, nggak mewakili mereka juga.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/jendela-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/jendela-light.svg">
    <img src=".github/assets/jendela-light.svg" alt="Jendela kampus di malam hari dengan bulan sabit dan jendela menyala pastel" width="800">
  </picture>
</p>

<p align="center"><sub>Gedung kampus Universitas Malikussaleh. Lanjut ke isinya.</sub></p>

Data RAMA ditariknya pelan-pelan. Halaman per halaman. Nggak sekaligus disikat semua. Kalau di tengah jalan koneksinya putus? Santai. Posisinya udah tercatat lewat datestamp sama `resumptionToken`. Tinggal lanjut dari situ. Nggak perlu ngulang dari halaman pertama. Itu yang bikin palak.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur vertikal OAI-PMH 2.0 dari atas ke bawah lewat OkHttp TLS, OaiXmlParser, Room FTS5, pencarian offline, hingga ekspor sitasi dan aset lokal" width="660">
  </picture>
</p>

<p align="center"><sub>Data ditarik satu-satu dari kampus, jatuhnya ke HP. Dicari offline juga bisa.</sub></p>

Parser XML-nya baca metadata bentuk aliran. Nggak ditampung sekaligus di memori. Kedalaman XML dibatasi sampek 32 level. Prefix `rdf` langsung ditolak, nggak pakai nego. Hasilnya masuk ke tabel `rama_records`, foreign key-nya aktif. Nyarinya lewat `rama_records_fts`, indeks FTS5 `unicode61 remove_diacritics 2`. FTS5 tak ada di HP? FTS4 atau LIKE yang naik jadi cadangan. Detailnya cak tengok di [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), sama [skema RAMA](docs/data-model/rama-schema.md).

## Fiturnya ada apa aja

Tabel ini isinya ringkasan fitur, satu baris satu urusan. Kalau kau mau ngecek satu-satu, kodenya ada, tinggal buka. [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md) juga ada. Nggak ada yang dilebih-lebihkan di sini.

| Bagian | Yang dikerjakan | Catatan teknis |
| --- | --- | --- |
| RAMA | Metadata OAI-PMH 2.0 diambil dari `uketd_dc`, cadangannya `oai_dc`. Judul, penulis, prodinya dirapikan. `setSpec` didekode dengan benar | Prefix `rdf` ditolak. Checkpointnya pakai datestamp sama `resumptionToken` |
| Pencarian dan sitasi | Nyarinya di HP pakai FTS5. FTS5 tak tersedia, FTS4 atau LIKE yang jalan. Bookmark disimpan lokal. Sitasi diekspor ke RIS, BibTeX, atau CSV | PDF dibuka pakai `PdfRenderer`. DOCX diekstrak pakai batas ukuran |
| Portal Akademik | Dibuka lewat HTTPS dulu. HTTP baru jalan kalau udah disetujui. Alamat privat sama loopback ditolak, redirect juga diperiksa | Selector masih `UNVERIFIED_DEFAULT` di `portal_selectors.toml`, impor profil TOML dibatasi 256 KB, Custom Tabs tersedia |
| Alat akademik | IPS sama IPK dihitung, skenario what-if ada juga. Retake-nya bisa `HIGHEST`, bisa `LATEST`. Jadwal kuliah harus punya jam yang valid, tak bisa ngarang | Pengingat kelas lewat `WorkManager`. HP nyala lagi, `BootRescheduleReceiver` yang ngejadwalin ulang |
| Pemindai | Barcode sama teks dipindai pakai ML Kit. Motret langsung bisa, dari gambar yang dipilih juga bisa | Kamera ditandai opsional di manifest (`android:required="false"`) |
| Asisten riset | AI-nya cuma baca data akademik publik. NIM sama PII tak ikut dikirim. Titik. | Firebase AI Logic dengan Google Search Grounding (`gemini-helium`), Deep Thinking (`gemini-4-carbon`, `ThinkingLevel.HIGH`), dan mode cepat (`gemini-3.5-flash-lite`). Tanpa Firestore dan tanpa Firebase Auth |
| Antarmuka | Dibangun pakai Kotlin sama Jetpack Compose Material 3. Tema Light, Dark, AMOLED ada semua. Bahasa bisa diganti Indonesia Inggris pas aplikasi berjalan | Token visual ada di [DESIGN.md](DESIGN.md) |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/katalog-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/katalog-light.svg">
    <img src=".github/assets/katalog-light.svg" alt="Enam kartu katalog pastel untuk RAMA, Portal Akademik, pencarian dan sitasi, alat akademik, pemindai, dan asisten riset" width="680">
  </picture>
</p>

<p align="center"><sub>Enam kartu, enam urusan. Lagi nyari yang mana, tunjuk aja.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/kompas-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/kompas-light.svg">
    <img src=".github/assets/kompas-light.svg" alt="Kompas riset dengan jarum berayun dan empat arah jurnal, open data, RSS, dan peta riset" width="700">
  </picture>
</p>

<p align="center"><sub>Empat jalan buat mulai riset. Jurnal, Open Data, RSS, sama Peta Riset.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/laci-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/laci-light.svg">
    <img src=".github/assets/laci-light.svg" alt="Bingkai HP berisi delapan ikon jalan pintas RAMA, Portal, Jadwal, IPK, Pindai, Bookmark, Sitasi, dan Asisten" width="620">
  </picture>
</p>

<p align="center"><sub>Layar utamanya gini. Delapan pintasan buat urusan harian.</sub></p>

## Soal keamanan dan privasi

Ada dua jalan yang bisa bawa data keluar dari HP. Portal satu. AI satu. Dua-duanya tak bisa langsung jalan. Ada pemeriksaan dulu, ada persetujuan dulu. Belum dijawab, ya belum ngirim apa-apa.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Jalur Portal HTTPS-first dengan persetujuan HTTP, dan jalur AI publik dengan pemeriksaan PII sebelum prompt meninggalkan perangkat" width="660">
  </picture>
</p>

Tabel ini nyatet konfigurasi teknisnya sama batas-batasnya. Apa adanya. Nggak ada yang ditambahi.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/zona-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/zona-light.svg">
    <img src=".github/assets/zona-light.svg" alt="Diagram tiga bagian data, permintaan Portal dan RAMA di atas, pemeriksaan HTTPS dan PII di tengah, dan penyimpanan di perangkat di bawah" width="660">
  </picture>
</p>

<p align="center"><sub>Datanya lewat tiga lapis. Atas permintaan, tengah pemeriksaan, bawah disimpan di HP.</sub></p>

| Hal | Yang tercatat |
| --- | --- |
| Platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, source serta target Java 11 |
| Toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| ABI rilis | `arm64-v8a`, diatur lewat `ndk.abiFilters` pada `buildTypes.release` |
| Identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0`, `versionCode 2` |
| Penyimpanan | Room SQLite, FTS5 di depan. FTS5 tak ada, FTS4 atau LIKE yang naik jadi cadangan. DataStore Preferences buat data yang kecil-kecil. Foreign key aktif dari database pertama dibuat |
| Jaringan | Cleartext global dimatikan total. Pengecualiannya cuma buat `portal.unimal.ac.id`, itu pun sempit. Host-nya pakai allowlist. URL divalidasi sebelum tiap request |
| Izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, dan `CAMERA` yang bersifat opsional |
| Proteksi perangkat | `allowBackup="false"`. Database, preferensi, folder unduhan dikecualikan dari backup sama transfer perangkat. API key opsional disimpan di brankas AES-256-GCM pakai Android Keystore. App Lock biometrik ada, `FLAG_SECURE` dinamis ada, log diagnostiknya diredaksi juga |
| Telemetri | Nggak ada. Telemetri nggak dipasang, analitik pun nggak ada di kode. Catatan akademik tetap di HP. Tak naik ke cloud sama sekali |
| Lisensi | Apache-2.0. Dependensi pihak ketiga dan atribusi data RAMA tercantum di [NOTICE](NOTICE) |

Pengecualian buat `portal.unimal.ac.id` itu pun baru jalan kalau HTTPS gagal dan kau udah ngasih izin. Bukan jalan pintas yang selalu kebuka. Aset yang dilindungi sama ancaman yang dihitung itu udah awak tulis di [privasi](docs/security/privacy.md) sama [threat model](docs/security/threat-model.md).

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/relwaktu-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/relwaktu-light.svg">
    <img src=".github/assets/relwaktu-light.svg" alt="Linimasa pengingat kelas dari jam yang tercatat, WorkManager, HP menyala lagi, sampai kelas dimulai" width="640">
  </picture>
</p>

<p align="center"><sub>Pengingatnya jalan gini. Jam dicatat dulu, HP nyala lagi, dibenerin ulang.</sub></p>

## Rakit sendiri

Mau rakit sendiri? Silakan. Yang dibutuhin JDK, Android SDK 37, sama `google-services.json` buat task Firebase. Dua perintah di bawah ini udah dicek ke build script sama catatan rilis v1.0.0. Tinggal jalanin aja.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Cemana hasilnya pas validasi v1.0.0? 19 dari 19 unit test lulus. `:app:lintVitalRelease` hijau semua. Build rilis butuh keystore, lewat `KEYSTORE_PATH`, `STORE_PASSWORD`, sama `KEY_PASSWORD`. Tak ada keystore, `:app:packageRelease` langsung gagal. Catatan rilis nyatet APK debug-signed `unimal-one-android-debug-v1.0.0.apk` (27 MB, SHA-256 `e65abd399aa4c33d53ade8f6d82ac13e8481d579344c40cab2e57b40fce811ef`). APK itu tak ada di repo ini. Dan itu bukan rilis produksi yang ditandatangani. Jangan salah kira ya.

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
| `app/src/main/assets/portal_selectors.toml` | Profil selector Portal, statusnya `UNVERIFIED_DEFAULT`. Gantinya lewat pemilih berkas. Batas impornya 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | Buat tanda tangan build rilis. Nilainya tak pernah disimpan di repo |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext global mati, satu pengecualian sempit untuk `portal.unimal.ac.id` |
| `app/src/main/res/xml/data_extraction_rules.xml` | Database, shared preferences, `no_backup/`, `datastore/`, dan `downloads/` dikecualikan dari backup cloud dan transfer perangkat |

Alasan tiap izin ditulis satu-satu di `app/src/main/AndroidManifest.xml`. Pemakaian hariannya ada di [panduan Android](docs/user-guide/android.md).

</details>

<details>
<summary>Edit bersama agen</summary>

Aturan header lisensi Apache-2.0, catatan dev di berkas sumber, sama isolasi data contoh sintetis itu ada di [AGENTS.md](AGENTS.md). Kalau kau agen yang mau ngedit repo ini, baca dulu [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md). Fitur berubah atau arsitektur berubah? README sama diagramnya ikut berubah di PR yang sama. Perubahan kecil di kode? Tak usah ngusik README.

Workflow [readme-guard.yml](.github/workflows/readme-guard.yml) ngecek XML SVG, batas ukuran, `prefers-reduced-motion`, `transform-box`, tautan relatif, sama markup gambar di dalam `<p>`. Peringatan nadanya cuma saran kok. Nggak ngeblokir apa-apa.

</details>

<details>
<summary>Atribusi, lisensi pihak ketiga, dan notice</summary>

Unimal One berlisensi [Apache-2.0](LICENSE). Header berkas sumber mencantumkan Copyright 2027 Sikik AAAA x CPPxCBBxADB.

Dependensinya antara lain Kotlin Standard Library dan kotlinx.coroutines, AndroidX Core, Lifecycle, Activity Compose, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, Browser, dan Biometric, OkHttp beserta Logging Interceptor, Moshi, serta Firebase AI Logic dan App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono berlisensi SIL Open Font License 1.1.

Atribusi data RAMA. Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## Yang belum beres

Tiga hal ini sampek sekarang masih tak beres di v1.0.0. Awak tulis terbuka aja dari awal. Kalau ditutup-tutupin, payah kali ujungnya, bah.

<details>
<summary>Rincian yang belum beres</summary>

1. **Selector Portal belum terverifikasi.** Profil bawaannya masih `UNVERIFIED_DEFAULT`. Soalnya sampel HTML habis login belum pernah ada. Bikin data akademik contoh buat nutupin selector yang belum diuji? Nggak. Awak tak mau ngarang data. Yang bisa dipakai sekarang ada empat kok. HTTPS langsung. HTTP dengan persetujuan. Impor profil TOML yang udah divalidasi. Atau Custom Tabs.
2. **Keystore rilis tak ada di sandbox.** Build produksi yang ditandatangani pun belum pernah dibuat. Yang tercatat di v1.0.0 cuma APK debug-signed. Jangan salah kira itu rilis resmi ya.
3. **Belum diuji di perangkat fisik.** Validasi v1.0.0 isinya unit test, kompilasi, `lintVitalRelease`, sama verifikasi tanda tangan APK. Segitu aja dulu yang udah jalan. Uji jaringan langsung sama HP ARM64 beneran belum pernah jalan.

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

Udah. Segitu aja isinya. Yang belum beres udah ditulis di atas, tak ada yang disembunyiin. Data yang udah tersimpan tetap bisa dibuka. WiFi mati? Tak masalah.

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
