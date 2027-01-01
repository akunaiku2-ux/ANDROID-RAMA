<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/hero-light.svg">
    <img src=".github/assets/hero-light.svg" alt="Unimal One, rak skripsi kau yang ikut pulang walau wifi mati" width="720">
  </picture>
</p>

<p align="center">
  <a href="#malam-malam-yang-belum-kelar">Malam-malam</a> · <a href="#isi-raknya">Isi rak</a> · <a href="#yang-dijaga-ketat">Yang dijaga</a> · <a href="#gas-rakit-sendiri-kalau-mau">Rakit</a> · <a href="#yang-masih-nggantung">Masih nggantung</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/lisensi-Apache--2.0-43785D?style=flat-square" alt="Lisensi Apache-2.0" height="20">
  <img src="https://img.shields.io/badge/Android-minSdk%2024%20%7C%20arm64--v8a-544E42?style=flat-square" alt="Android minSdk 24 dan arm64-v8a" height="20">
  <img src="https://img.shields.io/badge/Kotlin-100%25%20%7C%20Compose%20M3-544E42?style=flat-square" alt="100% Kotlin dan Compose Material 3" height="20">
  <img src="https://img.shields.io/badge/versi-1.1.0-43785D?style=flat-square" alt="Versi 1.1.0" height="20">
</p>

## Malam-malam yang belum kelar

Bah, ada malam-malam skripsi belum kelar, wifi kos sudah mati gaya, dan yang tersisa cuma tab Portal yang muter terus tanpa ujung. Di malam cemana gitu, Unimal One bawa rak RAMA pulang masuk kantong HP kau. Judul, nama pembimbing, sama bookmark semua duduk rapi di situ, utuh, walau sinyal sudah cabut entah ke mana.

Dia ini keras kepala sikit bah. Sebelum data keluar dari HP, dia berhenti dulu, tanya izin kau. NIM itu rahasia, jangan kau serahkan gitu aja, apalagi ke layanan AI yang mukanya ramah kali.

> [!IMPORTANT]
> Unimal One ini aplikasi pendamping mahasiswa Universitas Malikussaleh, tapi TIDAK resmi ya. Dia dibikin mandiri, tidak afiliasi, tidak dikelola, dan tidak mewakili Universitas Malikussaleh atau unit pengelola sistem akademik kampus mana pun.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/jendela-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/jendela-light.svg">
    <img src=".github/assets/jendela-light.svg" alt="Jendela kampus di malam hari dengan bulan sabit dan jendela menyala pastel" width="800">
  </picture>
</p>

<p align="center"><sub>Lorong kampus sudah gelap semua bah, tinggal satu dua jendela masih nyala buat ngejar bab yang belum kelar.</sub></p>

Rak ini memang pelit, tidak narik seluruh lemari sekaligus bah. Dia baca RAMA halaman demi halaman, dan kalau sinyal putus di tengah jalan, dia ingat titik terakhir dia berhenti. Datestamp sama `resumptionToken` jaga titik henti itu, jadi kau tak usah ngulang dari halaman pertama.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/arch-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/arch-light.svg">
    <img src=".github/assets/arch-light.svg" alt="Alur vertikal OAI-PMH 2.0 dari atas ke bawah lewat OkHttp TLS, OaiXmlParser, Room FTS5, pencarian offline, hingga ekspor sitasi dan aset lokal" width="660">
  </picture>
</p>

<p align="center"><sub>Baca diagram ini dari atas ke bawah, selow aja, kayak satu kolom halaman yang dibuka tegak. Jalurnya memang kek gitu, dari server kampus sampai ke rak di HP kau, dan semua pencarian ujung-ujungnya mendarat di rak itu.</sub></p>

Parser XML di aplikasi ini baca metadata secara aliran, dia gak mau tenggelam di dalamnya bah. Kedalaman XML dipatok maksimal 32 level, dan prefix `rdf` langsung ditolak. Hasilnya masuk ke tabel `rama_records` dengan foreign key yang aktif, terus bisa kau cari lewat `rama_records_fts`, indeks FTS5 dengan `unicode61 remove_diacritics 2`. Kalau FTS5 gak tersedia, FTS4 atau LIKE yang gantikan. Uraian lengkapnya cak kau tengok di [overview arsitektur](docs/architecture/overview.md), [alur data](docs/architecture/data-flow.md), dan [skema RAMA](docs/data-model/rama-schema.md).

## Isi raknya

Semua baris di bawah ini bisa kau cek sendiri di kode atau di [catatan rilis v1.0.0](dist/release-notes/v1.0.0.md). Awak gak membesar-besarkan apa pun di sini bah, biar daftarnya kelihatan panjang pun awak gak mau ngarang.

| Bagian | Yang dikerjakan | Catatan teknis |
| --- | --- | --- |
| RAMA | Narik metadata OAI-PMH 2.0 dari `uketd_dc`, cadangannya `oai_dc`, terus ngerapihin judul, penulis, dan prodi. `setSpec` didekode dengan benar | Prefix `rdf` ditolak, checkpoint pakai datestamp dan `resumptionToken` |
| Pencarian dan sitasi | Pencarian jalan di HP kau lewat FTS5, FTS4 atau LIKE jadi cadangan kalau FTS5 gak ada. Bookmark tersimpan rapi, sitasi bisa kau ekspor jadi RIS, BibTeX, atau CSV | PDF dibuka lewat `PdfRenderer`, DOCX diekstrak dengan batas ukuran |
| Portal Akademik | Portal dibuka lewat HTTPS dulu bah. HTTP baru dipakai kalau kau sudah setuju. Alamat privat dan loopback ditolak, pas redirect pun sama | Selector masih `UNVERIFIED_DEFAULT` di `portal_selectors.toml`, impor profil TOML dibatasi 256 KB, Custom Tabs tersedia |
| Alat akademik | IPS dan IPK dihitung sampai skenario what-if, kebijakan retake-nya `HIGHEST` atau `LATEST`. Jadwal kuliah wajib punya jam yang valid, gak bisa ngasal | Pengingat kelas lewat `WorkManager`, `BootRescheduleReceiver` jadwalkan ulang setelah HP kau nyala lagi |
| Pemindai | Barcode dan teks dipindai pakai ML Kit, dari kamera atau gambar yang kau pilih sendiri | Kamera ditandai opsional di manifest (`android:required="false"`) |
| Asisten riset | Cuma baca data akademik publik, titik. Penjaga NIM dan PII sudah berdiri di depan sebelum apa pun dikirim | Firebase AI Logic dengan Google Search Grounding (`gemini-helium`), Deep Thinking (`gemini-4-carbon`, `ThinkingLevel.HIGH`), dan mode cepat (`gemini-3.5-flash-lite`). Tanpa Firestore dan tanpa Firebase Auth |
| Antarmuka | Semua ditulis pakai Kotlin dan Jetpack Compose Material 3. Tema Light, Dark, dan AMOLED ada semua, bahasa Indonesia atau Inggris pun bisa kau ganti-ganti pas aplikasi jalan | Token visual ada di [DESIGN.md](DESIGN.md) |

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/katalog-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/katalog-light.svg">
    <img src=".github/assets/katalog-light.svg" alt="Enam kartu katalog pastel untuk RAMA, Portal Akademik, pencarian dan sitasi, alat akademik, pemindai, dan asisten riset" width="680">
  </picture>
</p>

<p align="center"><sub>Tiap kartu itu satu rak dengan warnanya sendiri bah, jadi mata kau bisa nunjuk satu-satu tanpa baca ulang dari awal. Paten kali, kan?</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/kompas-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/kompas-light.svg">
    <img src=".github/assets/kompas-light.svg" alt="Kompas riset dengan jarum berayun dan empat arah jurnal, open data, RSS, dan peta riset" width="700">
  </picture>
</p>

<p align="center"><sub>Kompas ini gak nunjuk utara bah, dia nunjuk sumber berikutnya yang mau kau baca malam ini juga. Gas lah.</sub></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/laci-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/laci-light.svg">
    <img src=".github/assets/laci-light.svg" alt="Bingkai HP berisi delapan ikon jalan pintas RAMA, Portal, Jadwal, IPK, Pindai, Bookmark, Sitasi, dan Asisten" width="620">
  </picture>
</p>

<p align="center"><sub>Delapan jalan pintas di satu laci yang sama, berangkat dari HP yang sama tiap hari. Tak usah ribet, sikat aja.</sub></p>

## Yang dijaga ketat

Ada dua jalur yang boleh keluar dari HP kau, dan dua-duanya wajib lewat satu pintu. Pintu pertama nanya soal HTTP, pintu kedua nanya soal NIM. Tanpa jawaban kau, satu pun gak ada yang berangkat. Jangan cemen, bilang aja iya atau tidak.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/flow-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/flow-light.svg">
    <img src=".github/assets/flow-light.svg" alt="Jalur Portal HTTPS-first dengan izin HTTP kau, dan jalur AI publik dengan gerbang PII sebelum prompt meninggalkan HP" width="660">
  </picture>
</p>

Bagian ini memang awak bikin membosankan bah, soalnya angka-angka di bawahnya harus tetap bisa kau percaya. Gak kaleng-kaleng urusannya.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/zona-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/zona-light.svg">
    <img src=".github/assets/zona-light.svg" alt="Peta tiga zona data, permintaan Portal dan RAMA di atas, penjagaan HTTPS dan PII di tengah, lalu data yang nempel di HP di bawah" width="660">
  </picture>
</p>

<p align="center"><sub>Peta zonanya kek gini bah, permintaan di atas, penjagaan di tengah, dan yang lolos semua menetap di bawah, di HP kau sendiri.</sub></p>

| Hal | Yang tercatat |
| --- | --- |
| Platform | Android, `minSdk 24`, `compileSdk` dan `targetSdk 37`, source serta target Java 11 |
| Toolchain | Gradle wrapper 9.3.1, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01, Room 2.7.0, OkHttp 4.10.0 |
| ABI rilis | `arm64-v8a`, diatur lewat `ndk.abiFilters` pada `buildTypes.release` |
| Identitas aplikasi | `com.aistudio.unimalone.kxrqvn`, namespace `com.example`, `versionName 1.1.0`, `versionCode 2` |
| Penyimpanan | Room SQLite dengan FTS5, cadangannya FTS4 atau LIKE, DataStore Preferences, dan foreign key aktif sejak database dikonfigurasi |
| Jaringan | Cleartext global dimatikan total bah. Cuma ada satu pengecualian sempit buat `portal.unimal.ac.id`, ditambah allowlist host dan validasi URL sebelum tiap permintaan |
| Izin manifest | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECEIVE_BOOT_COMPLETED`, `RECORD_AUDIO`, dan `CAMERA` yang bersifat opsional |
| Proteksi perangkat | `allowBackup="false"` ya, bukan main-main. Aturan backup dan transfer ngeluarin database, preferensi, dan folder unduhan. Brankas AES-256-GCM berbasis Android Keystore nyimpan API key opsional. App Lock biometrik, `FLAG_SECURE` dinamis, log diagnostik diredaksi semua |
| Telemetri | Telemetri nol bah, analitik pun nol di kode. Catatan akademik kau gak ada yang naik ke cloud sama sekali |
| Lisensi | Apache-2.0. Dependensi pihak ketiga dan atribusi data RAMA tercantum di [NOTICE](NOTICE) |

Pengecualian cleartext buat `portal.unimal.ac.id` itu baru dipakai kalau HTTPS gagal DAN kau yang setuju, gak ada paksaan bah. Aset yang dijaga sama ancaman yang dihitung-hitung ada di [privasi](docs/security/privacy.md) dan [threat model](docs/security/threat-model.md), cak kau baca sendiri kalau penasaran.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/relwaktu-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/relwaktu-light.svg">
    <img src=".github/assets/relwaktu-light.svg" alt="Rel waktu pengingat dari jam yang tercatat, WorkManager, HP kau nyala lagi, sampai kelas dimulai" width="640">
  </picture>
</p>

<p align="center"><sub>Pengingatnya turun lewat satu rel waktu bah, dari jam yang tercatat sampai HP kau baru nyala lagi pas kelas mau mulai.</sub></p>

## Gas, rakit sendiri kalau mau

Kalau kau mau rakit sendiri, siapin JDK, Android SDK 37, sama `google-services.json` buat task Firebase. Dua perintah di bawah ini sudah awak cek ke build script dan catatan rilis v1.0.0, aman lah.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Di validasi v1.0.0, 19 dari 19 unit test lulus dan `:app:lintVitalRelease` hijau bah, paten. Build rilis butuh keystore lewat `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`, tanpa itu `:app:packageRelease` langsung gagal. Catatan rilis nyebut APK debug-signed `unimal-one-android-debug-v1.0.0.apk` (27 MB, SHA-256 `e65abd399aa4c33d53ade8f6d82ac13e8481d579344c40cab2e57b40fce811ef`). File APK itu gak ada di repo ini ya, dan itu bukan APK rilis produksi yang ditandatangani beneran.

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
| `app/src/main/assets/portal_selectors.toml` | Profil selector Portal, status bawaannya `UNVERIFIED_DEFAULT`. Profil bisa kau ganti lewat pemilih berkas, batasnya 256 KB |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` | Buat tanda tangan build rilis. Nilainya gak pernah awak simpan di repo bah |
| `app/src/main/res/xml/network_security_config.xml` | Cleartext global mati total, cuma pengecualian sempit buat `portal.unimal.ac.id` |
| `app/src/main/res/xml/data_extraction_rules.xml` | Ngeluarin database, shared preferences, `no_backup/`, `datastore/`, dan `downloads/` dari backup cloud dan transfer perangkat |

Alasan tiap izin dicatat rapi di `app/src/main/AndroidManifest.xml`. Panduan pakai hariannya ada di [panduan Android](docs/user-guide/android.md), silakan dibaca selow-selow.

</details>

<details>
<summary>Edit-edit bareng agen</summary>

Aturan header lisensi Apache-2.0, catatan dev santai di tiap berkas sumber, sama isolasi data contoh sintetis ada di [AGENTS.md](AGENTS.md). Agen mana pun yang nyentuh repo ini wajib baca [.agents/skills/repo-readme/SKILL.md](.agents/skills/repo-readme/SKILL.md) lebih dulu bah. Kalau fitur atau arsitektur berubah, README dan diagramnya ikut berubah di PR yang sama. Perubahan kecil di kode tak usah ngusik surat ini, selow aja.

Workflow [readme-guard.yml](.github/workflows/readme-guard.yml) ngecek XML SVG, batas ukuran, `prefers-reduced-motion`, `transform-box`, tautan relatif, dan markup gambar di dalam `<p>`. Peringatan soal nada prosa di sana cuma saran bah, pengingat sinkronisasinya pun gitu, gak ngeblokir apa-apa.

</details>

<details>
<summary>Atribusi, lisensi pihak ketiga, dan notice</summary>

Unimal One ini lisensinya [Apache-2.0](LICENSE) bah. Header sumbernya mencantumkan Copyright 2027 Sikik AAAA x CPPxCBBxADB, aman lah.

Dependensinya antara lain Kotlin Standard Library dan kotlinx.coroutines, AndroidX Core, Lifecycle, Activity Compose, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, Browser, dan Biometric, OkHttp beserta Logging Interceptor, Moshi, serta Firebase AI Logic dan App Check (Apache-2.0). Font Lora, Plus Jakarta Sans, dan JetBrains Mono berlisensi SIL Open Font License 1.1.

Atribusi data RAMA. Public metadata fetched directly by the user device from RAMA Repository Universitas Malikussaleh (https://rama.unimal.ac.id/cgi/oai2). All intellectual property remains with the respective authors and institution.

</details>

## Yang masih nggantung

Ada tiga hal yang masih nggantung di rilis v1.0.0 bah. Awak bilang jujur aja dari sekarang, daripada pura-pura paten padahal tab-nya masih gagal kebuka. Palak kali kalau dikibulin terus, kan?

<details>
<summary>Rincian yang masih nggantung di v1.0.0</summary>

1. **Selector Portal belum terverifikasi bah.** Profil bawaannya masih `UNVERIFIED_DEFAULT`, soalnya sampel HTML habis login belum pernah ada. Aplikasi ini gak bakal ngarang data akademik contoh buat nutupin selector yang belum diuji, ribet kali jadinya. Kau bisa cek HTTPS sendiri, setujui HTTP kalau memang perlu, impor profil TOML yang sudah divalidasi, atau pakai Custom Tabs. Aman lah, banyak jalannya.
2. **Keystore rilis gak ada di sandbox bah.** Build rilis produksi yang ditandatangani itu belum pernah dibuat sama sekali. Artefak yang tercatat di v1.0.0 cuma APK debug-signed, jangan kau kira itu rilis resmi.
3. **Belum diuji di perangkat fisik bah.** Validasi v1.0.0 isinya unit test, kompilasi, `lintVitalRelease`, dan verifikasi tanda tangan APK. Uji jaringan langsung dan HP ARM64 sungguhan belum pernah jalan, jadi awak ngaku terus terang aja di sini.

</details>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/divider-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/divider-light.svg">
    <img src=".github/assets/divider-light.svg" alt="" width="100%">
  </picture>
</p>

Sinyal boleh cabut entah ke mana, selow aja bah. Rak ini tetap di sini nungguin kau balik buat ngelarin bab yang belum kelar. Sikik aaaa, gas lah.

[Apache-2.0](LICENSE) · [NOTICE](NOTICE) · [Catatan rilis v1.0.0](dist/release-notes/v1.0.0.md)
