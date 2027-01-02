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

WiFi kos mati pas deadline? Santai. Datanya udah di HP.

Unimal One ini aplikasi Android pendamping buat mahasiswa Unimal. Isinya RAMA sama Portal akademik. Ada pencarian offline, bookmark, ekspor sitasi, hitung IPS/IPK, jadwal kuliah, pengingat kelas.

Semua jalan dari data di HP.

Nggak usah nunggu sinyal. Nggak usah ngulang dari nol.

Soal NIM, ini yang paling dijaga di sini tuh.

NIM itu data pribadi. Emang tak boleh asal keluar HP.

Makanya, sebelum apa pun dikirim keluar, konfirmasi dulu. Ke AI pun sama.

Nggak langsung meluncur cuma gara-gara tombolnya kelihatan meyakinkan.

> [!IMPORTANT]
> Unimal One ini aplikasi pendamping buat mahasiswa Unimal. Bukan resmi.
> Dibuat independen. Nggak berafiliasi sama Universitas Malikussaleh atau unit pengelola sistem akademik kampus mana pun.
> Nggak dikelola mereka. Nggak mewakili mereka juga.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/jendela-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/jendela-light.svg">
    <img src=".github/assets/jendela-light.svg" alt="Jendela kampus di malam hari dengan bulan sabit dan jendela menyala pastel" width="800">
  </picture>
</p>

<p align="center"><sub>Gedung kampusnya. Isi RAMA-nya di bawah.</sub></p>

Data RAMA ditariknya pelan-pelan. Satu-satu, halaman per halaman.

Nggak disikat sekaligus.

Koneksi putus di tengah? Santai aja. Posisinya tercatat lewat datestamp sama `resumptionToken`.

Tinggal lanjut dari situ. Nggak perlu ngulang dari halaman pertama.

Palak kali rasanya!

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur vertikal OAI-PMH 2.0 dari atas ke bawah lewat OkHttp TLS, OaiXmlParser, Room FTS5, pencarian offline, hingga ekspor sitasi dan aset lokal" width="660">
  </picture>
</p>

<p align="center"><sub>Ditarik pelan-pelan dari kampus, jatuhnya ke HP. Dicari offline? Bisa kali.</sub></p>

Parser XML-nya baca metadata bentuk aliran. Nggak ditampung semua, nanti meledak.

Kedalamannya dibatasi sampek 32 level.

Prefix `rdf`? Langsung ditolak. Nggak pakai nego.

Hasilnya masuk ke `rama_records`. Foreign key-nya aktif.

Nyarinya lewat `rama_records_fts`. Indeks FTS5 `unicode61 remove_diacritics 2`.

Rupanya FTS5 tak ada di semua HP. FTS4 atau LIKE yang naik jadi cadangan.

Detailnya cak tengok di [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), sama [skema RAMA](docs/data-model/rama-schema.md).

## Fiturnya ada apa aja

Tabel ini ringkasan fiturnya. Satu baris satu urusan.

Ko mau ngecek satu-satu? Kodenya ada. Tinggal buka aja.

[Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md) juga ada. Nggak ada yang dilebih-lebihkan di sini, kan?

| Bagian | Yang dikerjakan | Catatan teknis |
| --- | --- | --- |
| RAMA | `uketd_dc` ditarik, `oai_dc` cadangan. Judul, penulis, prodi dirapiin. `setSpec` didekode beneran | `rdf` ditolak. Checkpoint pakai datestamp sama `resumptionToken` |
| Pencarian dan sitasi | Dari HP aja, pakai FTS5. Tak ada FTS5? FTS4 atau LIKE. Bookmark lokal. Ekspor ke RIS, BibTeX, CSV | PDF pakai `PdfRenderer`. DOCX diekstrak, ada batas ukurannya |
| Portal Akademik | HTTPS dulu. HTTP belakangan, kalau udah setuju. Alamat privat sama loopback ditolak. Redirect juga diperiksa | Selector masih `UNVERIFIED_DEFAULT` di `portal_selectors.toml`. Impor TOML maks 256 KB. Custom Tabs ada |
| Alat akademik | IPS IPK dihitung. What-if ada, buat ngintip skenario. Retake `HIGHEST` atau `LATEST`. Jadwal wajib jam valid. Tak bisa ngarang. | Pengingat lewat `WorkManager`. HP nyala lagi? `BootRescheduleReceiver` ngejadwalin ulang. |
| Pemindai | Barcode sama teks pakai ML Kit. Motret langsung oke. Pilih gambar juga oke | Kamera opsional di manifest (`android:required="false"`) |
| Asisten riset | AI cuma baca data akademik publik. NIM sama PII? Tak ikut. Titik. | Firebase AI Logic, Google Search Grounding (`gemini-helium`). Deep Thinking `gemini-4-carbon` (`ThinkingLevel.HIGH`). Mode cepat `gemini-3.5-flash-lite`. Tanpa Firestore, tanpa Auth |
| Antarmuka | Kotlin sama Jetpack Compose Material 3. Tema terang, gelap, AMOLED ada. Bahasa ganti pas lagi jalan, Indonesia Inggris | Token visual ada di [DESIGN.md](DESIGN.md) |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/katalog-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/katalog-light.svg">
    <img src=".github/assets/katalog-light.svg" alt="Enam kartu katalog pastel untuk RAMA, Portal Akademik, pencarian dan sitasi, alat akademik, pemindai, dan asisten riset" width="680">
  </picture>
</p>

<p align="center"><sub>Enam kartu. Enam urusan. Lagi nyari yang mana? Tunjuk aja.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/kompas-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/kompas-light.svg">
    <img src=".github/assets/kompas-light.svg" alt="Kompas riset dengan jarum berayun dan empat arah jurnal, open data, RSS, dan peta riset" width="700">
  </picture>
</p>

<p align="center"><sub>Empat jalan masuknya di sini. Jurnal, Open Data, RSS, sama Peta Riset.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/laci-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/laci-light.svg">
    <img src=".github/assets/laci-light.svg" alt="Bingkai HP berisi delapan ikon jalan pintas RAMA, Portal, Jadwal, IPK, Pindai, Bookmark, Sitasi, dan Asisten" width="620">
  </picture>
</p>

<p align="center"><sub>Layar depannya gini, wak. Delapan pintasan. Semua yang harian.</sub></p>

## Soal keamanan dan privasi

Ada dua jalan data bisa keluar dari HP.

Portal satu.

AI satu.

Kok bisa langsung jalan? Nggak bisa.

Ada pemeriksaannya dulu. Ada persetujuannya dulu.

Belum dijawab? Ya belum ngirim apa-apa.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Jalur Portal HTTPS-first dengan persetujuan HTTP, dan jalur AI publik dengan pemeriksaan PII sebelum prompt meninggalkan perangkat" width="660">
  </picture>
</p>

Tabel ini nyatet semuanya.

Konfigurasi teknis. Batas-batasnya sekalian.

Apa adanya. Nggak ditambahi.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/zona-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/zona-light.svg">
    <img src=".github/assets/zona-light.svg" alt="Diagram tiga bagian data, permintaan Portal dan RAMA di atas, pemeriksaan HTTPS dan PII di tengah, dan penyimpanan di perangkat di bawah" width="660">
  </picture>
</p>

<p align="center"><sub>Tiga lapis. Atas narik data, tengah ngecek izin, bawah nyimpen di HP.</sub></p>

| Hal | Yang tercatat |
| --- | --- |
| Platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, source serta target Java 11 |
| Toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| ABI rilis | `arm64-v8a`, diatur lewat `ndk.abiFilters` pada `buildTypes.release` |
| Identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0`, `versionCode 2` |
| Penyimpanan | Room SQLite. FTS5 di depan. Tak ada? FTS4 atau LIKE naik. DataStore Preferences buat yang kecil-kecil. Foreign key aktif dari awal |
| Jaringan | Cleartext global mati total. Kecualiannya cuma `portal.unimal.ac.id`. Itu pun sempit banget. Host pakai allowlist. URL dicek sebelum request |
| Izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, dan `CAMERA` yang bersifat opsional |
| Proteksi perangkat | `allowBackup="false"`. Database, preferensi, folder unduhan nggak ikut backup dan transfer. API key opsional di brankas AES-256-GCM pakai Android Keystore. App Lock biometrik ada. `FLAG_SECURE` dinamis ada. Log diagnostik diredaksi juga |
| Telemetri | Kosong. Telemetri nggak dipasang. Analitik nggak ada. Data akademik di HP aja. Nggak naik cloud |
| Lisensi | Apache-2.0. Dependensi pihak ketiga dan atribusi data RAMA tercantum di [NOTICE](NOTICE) |

Pengecualian buat `portal.unimal.ac.id` itu pun baru jalan kalau HTTPS gagal dan udah dikasih izin.

Bukan jalan pintas yang selalu kebuka.

Aset yang dilindungi sama ancaman yang dihitung udah ditulis di [privasi](docs/security/privacy.md) sama [threat model](docs/security/threat-model.md).

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/relwaktu-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/relwaktu-light.svg">
    <img src=".github/assets/relwaktu-light.svg" alt="Linimasa pengingat kelas dari jam yang tercatat, WorkManager, HP menyala lagi, sampai kelas dimulai" width="640">
  </picture>
</p>

<p align="center"><sub>Jalannya gini. Jam dicatat, terus dijadwalkan. HP mati nyala lagi pun, dibenerin.</sub></p>

## Rakit sendiri

Mau rakit sendiri? Silakan banget.

Yang dibutuhin JDK, Android SDK 37, sama `google-services.json` buat task Firebase.

Dua perintah di bawah udah dicek ke build script sama catatan rilis v1.0.0. Tinggal jalanin aja.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Cemana hasilnya? Pas validasi v1.0.0, 19 dari 19 unit test lulus!

`:app:lintVitalRelease` hijau semua.

Build rilis butuh keystore. Lewat `KEYSTORE_PATH`, `STORE_PASSWORD`, sama `KEY_PASSWORD`.

Keystore tak ada? `packageRelease` langsung gagal.

Catatan rilis nyatet APK debug-signed `unimal-one-android-debug-v1.0.0.apk` (27 MB, SHA-256 `e65abd399aa4c33d53ade8f6d82ac13e8481d579344c40cab2e57b40fce811ef`).

APK itu tak ada di repo ini. Bukan rilis produksi yang ditandatangani. Jangan salah kira ya.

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
| `app/src/main/assets/portal_selectors.toml` | Profil selector Portal. Statusnya `UNVERIFIED_DEFAULT`. Gantinya lewat pemilih berkas. Mau impor? Batasnya 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | Buat tanda tangan build rilis. Nilainya nggak pernah disimpan di repo |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext global mati. Satu pengecualian sempit buat `portal.unimal.ac.id` |
| `app/src/main/res/xml/data_extraction_rules.xml` | Database, shared preferences, `no_backup/`, `datastore/`, dan `downloads/` dikecualikan dari backup cloud dan transfer perangkat |

Alasan tiap izin ditulis satu-satu di `app/src/main/AndroidManifest.xml`.

Yang harian-harian boleh tengok [panduan Android](docs/user-guide/android.md).

</details>

<details>
<summary>Edit bersama agen</summary>

Aturan header lisensi Apache-2.0, catatan dev di berkas sumber, sama isolasi data contoh sintetis ada di [AGENTS.md](AGENTS.md).

Ada agen yang mau ngedit repo ini? Baca dulu [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md).

Fitur berubah atau arsitektur berubah? README sama diagramnya ikut berubah di PR yang sama.

Perubahan kecil di kode? Tak usah ngusik README.

Workflow [readme-guard.yml](.github/workflows/readme-guard.yml) ngecek XML SVG sama batas ukurannya.

`prefers-reduced-motion`, `transform-box`, tautan relatif, sama markup gambar di dalam `<p>` juga dicek.

Peringatan nadanya cuma saran aja. Nggak ngeblokir apa-apa.

</details>

<details>
<summary>Atribusi, lisensi pihak ketiga, dan notice</summary>

Unimal One berlisensi [Apache-2.0](LICENSE). Header berkas sumber mencantumkan Copyright 2027 Sikik AAAA x CPPxCBBxADB.

Dependensinya antara lain Kotlin Standard Library dan kotlinx.coroutines, AndroidX Core, Lifecycle, Activity Compose, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, Browser, dan Biometric, OkHttp beserta Logging Interceptor, Moshi, serta Firebase AI Logic dan App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono berlisensi SIL Open Font License 1.1.

Atribusi data RAMA. Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## Yang belum beres

Tiga hal ini sampek sekarang masih tak beres di v1.0.0.

Ditulis terbuka aja dari awal. Nggak usah ditutup-tutupin.

Payah kali ujungnya, bah.

<details>
<summary>Rincian yang belum beres</summary>

1. **Selector Portal belum terverifikasi.** Profil bawaannya masih `UNVERIFIED_DEFAULT`. Soalnya sampel HTML habis login belum pernah ada. Bikin data contoh buat nutupinnya, terus ngarang selektornya? Nggak lah. Yang bisa dipakai sekarang ada empat kok. HTTPS langsung. HTTP kalau memang perlu dan udah setuju. Impor profil TOML yang udah divalidasi. Atau Custom Tabs.
2. **Keystore rilis tak ada di sandbox.** Build produksi yang ditandatangani pun belum pernah dibuat. Yang tercatat di v1.0.0 cuma APK debug-signed. Itu bukan rilis resmi ya. Jangan salah kira.
3. **Belum diuji di perangkat fisik.** Validasi v1.0.0 isinya unit test, kompilasi, `lintVitalRelease`, sama verifikasi tanda tangan APK. Segitu dulu yang udah jalan. Uji jaringan langsung? Belum. HP ARM64 beneran? Belum pernah.

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

Udah, segitu aja.

Yang belum beres udah ditulis di atas. Gada yang disembunyiin.

Datanya udah di HP. WiFi mati? Tak masalah.

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
