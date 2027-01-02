<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/hero-light.svg">
    <img src=".github/assets/hero-light.svg" alt="Unimal One, aplikasi Android pendamping mahasiswa Universitas Malikussaleh" width="720">
  </picture>
</p>

<p align="center">
  <a href="#ini-aplikasi-apa">aplikasi ini</a> · <a href="#soal-keamanan-dan-privasi">keamanan</a> · <a href="#rakit-sendiri">build</a> · <a href="#yang-belum-beres">yang kurang</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/lisensi-Apache--2.0-43785D?style=flat-square" alt="Lisensi Apache-2.0" height="20">
  <img src="https://img.shields.io/badge/Android-minSdk%2024%20%7C%20arm64--v8a-544E42?style=flat-square" alt="Android minSdk 24 dan arm64-v8a" height="20">
  <img src="https://img.shields.io/badge/Kotlin-100%25%20%7C%20Compose%20M3-544E42?style=flat-square" alt="100% Kotlin dan Compose Material 3" height="20">
  <img src="https://img.shields.io/badge/versi-1.1.0-43785D?style=flat-square" alt="Versi 1.1.0" height="20">
</p>

## ini aplikasi apa

woi bujang, cak lah ko tengok ini. wifi kos mati lagi, bapakmu, sialan kali, deadline mepet-mepetnya. santai aja, datanya udah di hp semua, tetap kubuka. bukan kuiklanin ini loh, memang gitu keadaannya. gausa nunggu sinyal, gausa ngulang dari nol.

soal NIM awas ya. itu yang paling kujaga, jan sampek bocor, bodat lah nanti, kampret kali kalo sampek keluar. mau ngirim apa pun keluar, izin dulu, ke AI pun sama.

> [!IMPORTANT]
> unimal one ini aplikasi pendamping buat mahasiswa Unimal, tapi bukan resmi. kubangun sendiri, independen, nggak berafiliasi sama Universitas Malikussaleh atau unit pengelola kampus mana pun. nggak dikelola mereka, nggak mewakili mereka juga.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/jendela-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/jendela-light.svg">
    <img src=".github/assets/jendela-light.svg" alt="Jendela kampus di malam hari dengan bulan sabit dan jendela menyala pastel" width="800">
  </picture>
</p>

<p align="center"><sub>gedung kampusnya. udah, itu aja.</sub></p>

ditariknya pelan-pelan, satu-satu, halaman per halaman. putus di tengah? bangsat kali rasanya, lanjut aja dari situ, gausa ngulang dari pertama. palak kali rasanya!

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur vertikal OAI-PMH 2.0 dari atas ke bawah lewat OkHttp TLS, OaiXmlParser, Room FTS5, pencarian offline, hingga ekspor sitasi dan aset lokal" width="660">
  </picture>
</p>

<p align="center"><sub>ditarik pelan-pelan dari kampus, jatuhnya ke hp. dicari offline? bisa kali.</sub></p>

soal parsernya cak tengok aja [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), sama [skema RAMA](docs/data-model/rama-schema.md). lengkapnya di sana. gausa kubahas di sini, semak kali kalo dijelasin panjang-panjang.

## soal keamanan dan privasi

soal data keluar, bujang, itu yang paling kubikin ribet sendiri. izin dulu, jan asal ngirim. selebihnya kutulis di tabel sama dokumen di bawah, gausa dibahas di sini.

<p align="center">
  <p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Jalur Portal HTTPS-first dengan persetujuan HTTP, dan jalur AI publik dengan pemeriksaan PII sebelum prompt meninggalkan perangkat" width="660">
  </picture>
</p>

tabel ini nyatet semuanya, apa adanya.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/zona-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/zona-light.svg">
    <img src=".github/assets/zona-light.svg" alt="Diagram tiga bagian data, permintaan Portal dan RAMA di atas, pemeriksaan HTTPS dan PII di tengah, dan penyimpanan di perangkat di bawah" width="660">
  </picture>
</p>

<p align="center"><sub>tiga lapis. atas narik data, tengah ngecek izin, bawah nyimpen di hp.</sub></p>

| hal | yang tercatat |
| --- | --- |
| platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, source serta target Java 11 |
| toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| abi rilis | `arm64-v8a`, diatur lewat `ndk.abiFilters` pada `buildTypes.release` |
| identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0`, `versionCode 2` |
| penyimpanan | Room SQLite. FTS5 di depan. tak ada? FTS4 atau LIKE naik. DataStore Preferences buat yang kecil-kecil. foreign key aktif dari awal |
| jaringan | cleartext global mati total. kecualiannya cuma `portal.unimal.ac.id`. itu pun sempit banget. host pakai allowlist. URL dicek sebelum request |
| izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, dan `CAMERA` yang bersifat opsional |
| proteksi perangkat | `allowBackup="false"`. database, preferensi, folder unduhan nggak ikut backup dan transfer. API key opsional di brankas AES-256-GCM pakai Android Keystore. app lock biometrik ada. `FLAG_SECURE` dinamis ada. log diagnostik diredaksi juga |
| telemetri | kosong. telemetri nggak dipasang. analitik nggak ada. data akademik di HP aja. nggak naik cloud |
| lisensi | Apache-2.0. dependensi pihak ketiga dan atribusi data RAMA tercantum di [NOTICE](NOTICE) |

pengecualian portalnya pun baru jalan kalau HTTPS gagal dan udah dikasih izin, selebihnya kubahas di [privasi](docs/security/privacy.md) sama [threat model](docs/security/threat-model.md).

## rakit sendiri

ko mau rakit sendiri, bujang? silakan banget, yang dibutuhin cuma JDK, Android SDK 37, sama `google-services.json`. tinggal jalanin aja.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

cemana hasilnya? 19 dari 19 unit test lulus, lint pun hijau. keystore tak ada? keparat, gagal build rilisnya. apk yang kecatet cuma debug-signed, bukan rilis resmi. jan salah kira ya.

<details>
<summary>isi direktori</summary>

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
<summary>konfigurasi, variabel lingkungan, dan izin</summary>

| berkas atau variabel | fungsi |
| --- | --- |
| `.env.example` | contoh konfigurasi buat Secrets Gradle Plugin. Firebase AI Logic pakai `google-services.json`, bukan `GEMINI_API_KEY` |
| `app/src/main/assets/portal_selectors.toml` | profil selector Portal. statusnya `UNVERIFIED_DEFAULT`. gantinya lewat pemilih berkas. mau impor? batasnya 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | buat tanda tangan build rilis. nilainya nggak pernah disimpan di repo |
| `app/src/main/res/xml/network_security_config.xml` | cleartext global mati. satu pengecualian sempit buat `portal.unimal.ac.id` |
| `app/src/main/res/xml/data_extraction_rules.xml` | database, shared preferences, `no_backup/`, `datastore/`, dan `downloads/` dikecualikan dari backup cloud dan transfer perangkat |

alasan tiap izin kutulis satu-satu di `app/src/main/AndroidManifest.xml`, yang harian-harian boleh tengok [panduan Android](docs/user-guide/android.md).

</details>

<details>
<summary>edit bersama agen</summary>

aturan mainnya ada di [AGENTS.md](AGENTS.md). ada agen yang mau ngedit repo ini? baca dulu [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md). fitur berubah? panduan pengguna sama catatan rilisnya ikut berubah di PR yang sama. perubahan kecil di kode? tak usah ngusik README.

workflow [readme-guard.yml](.github/workflows/readme-guard.yml) ngecek svg sama tautan di readme ini. peringatan nadanya cuma saran aja, nggak ngeblokir apa-apa.

</details>

<details>
<summary>atribusi, lisensi pihak ketiga, dan notice</summary>

lisensinya Apache-2.0. di header berkas tertulis Copyright 2027 Sikik AAAA x CPPxCBBxADB.

dependensinya antara lain Kotlin Standard Library dan kotlinx.coroutines, AndroidX Core, Lifecycle, Activity Compose, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, Browser, dan Biometric, OkHttp beserta Logging Interceptor, Moshi, serta Firebase AI Logic dan App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono berlisensi SIL Open Font License 1.1.

Atribusi data RAMA. Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## yang belum beres

bodatnya, paok kali, ada tiga hal, bujang, yang sampek sekarang masih tak beres di v1.0.0. kubilang dari awal aja ya biar nggak kaget, kutulis terbuka, nggak usah ditutup-tutupin. payah kali ujungnya, bah.

<details>
<summary>rincian yang belum beres</summary>

1. **selector portal belum terverifikasi.** profil bawaannya masih `UNVERIFIED_DEFAULT`. soalnya sampel HTML habis login belum pernah ada. kubikin data contoh buat nutupinnya, terus ngarang selektornya? nggak lah. jalannya sekarang biar panduan yang cerita, di sini gausa kubahas.
2. **keystore rilis tak ada di sandbox.** build produksi yang ditandatangani pun belum pernah dibuat. yang kecatet di v1.0.0 cuma APK debug-signed. itu bukan rilis resmi ya. jangan salah kira.
3. **belum diuji di perangkat fisik.** validasi v1.0.0 isinya unit test, kompilasi, `lintVitalRelease`, sama verifikasi tanda tangan APK. segitu dulu yang udah jalan. uji jaringan langsung? belum. HP ARM64 beneran? belum pernah.

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

udah lah, segitu aja. yang belum beres udah kutulis di atas, gada yang kusembunyiin. datanya udah di hp, wifi mati? tak masalah.

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
