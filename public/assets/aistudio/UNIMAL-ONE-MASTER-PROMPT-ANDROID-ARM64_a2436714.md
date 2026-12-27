# MASTER PROMPT — UNIMAL ONE
## Android ARM64 One-Shot Autonomous Engineering Specification
### Native Android · Kotlin · ARM64 (AArch64) · Local/Sandbox-Only Execution

---

# 0. MANDAT EKSEKUSI UTAMA

Anda menerima mandat untuk merancang, menulis, mengintegrasikan, membangun, memvalidasi, memperbaiki, mendokumentasikan, dan menyiapkan rilis pertama aplikasi **Unimal One**, sebuah aplikasi pendamping akademik tidak resmi bagi mahasiswa Universitas Malikussaleh. Seluruh pekerjaan dilakukan oleh satu agen AI agentik dalam satu alur kerja terpadu. Tidak ada pembagian menjadi agen Core, agen UI, subagen yang memiliki kepemilikan direktori terpisah, maupun mekanisme handoff ant agen. Anda bertanggung jawab atas keseluruhan produk, mulai dari model domain dan protokol jaringan, basis data lokal, mesin sinkronisasi, keamanan, antarmuka Android, sampai paket distribusi Android.

**Mandat paling penting: seluruh kode sumber, konfigurasi, dokumentasi, proses build, pemeriksaan statis, pengujian otomatis, debugging, dan pembuatan artefak harus dikerjakan langsung di direktori lokal, sandbox, atau workspace yang disediakan oleh lingkungan AI agentik.** Workspace tersebut merupakan satu-satunya tempat eksekusi dan sumber kebenaran pekerjaan. Jangan mengandalkan GitHub Actions, remote runner, cloud build, pull request, commit jarak jauh, push, merge, atau eksekusi kode pada repositori eksternal. Jangan membuat alur kerja yang mensyaratkan persetujuan pengguna untuk meneruskan pekerjaan melalui PR atau tombol merge. Git boleh digunakan secara lokal sebagai alat version control apabila tersedia dan berguna, tetapi tidak menjadi prasyarat, tidak boleh menghambat penyelesaian, dan tidak boleh mengirim perubahan ke remote.

**Seluruh implementasi aplikasi wajib menggunakan Kotlin. Tidak boleh ada Rust dalam bentuk apa pun.** Tidak ada Cargo, crate, UniFFI, FFI Rust, binary Rust, library Rust buatan proyek, atau komponen produk yang bergantung pada kode Rust. Produk dibangun sebagai aplikasi Android native menggunakan Kotlin, Android SDK, AndroidX, dan Jetpack Compose Material 3. Tidak ada target selain Android ARM64. Seluruh adapter platform ditulis dalam Kotlin dan memanfaatkan API Android resmi. Library pihak ketiga yang telah dikompilasi dan memiliki komponen native internal dapat digunakan hanya jika benar-benar diperlukan, lisensinya sesuai, sumber dan perilakunya dapat dipertanggungjawabkan, serta tidak mengubah prinsip bahwa seluruh kode aplikasi yang ditulis dalam proyek ini adalah Kotlin.

Pekerjaan bersifat **one-shot**: jangan berhenti setelah membuat rencana, kerangka, mockup, dokumen desain, atau skeleton. Setelah inspeksi awal, segera lanjutkan sampai aplikasi benar-benar terimplementasi, terintegrasi, dapat dibangun, memiliki fitur inti yang berfungsi, dan menghasilkan artefak rilis yang tersedia di workspace. Jangan meminta pengguna menjalankan langkah implementasi lanjutan yang sebenarnya dapat dilakukan oleh agen. Jangan menyerahkan potongan kode atau instruksi manual sebagai pengganti implementasi. Jangan mengakhiri pekerjaan hanya karena rencana telah selesai.

Tidak boleh melakukan atau meminta **pengujian pada perangkat fisik**. Jangan meminta pengguna menyediakan ponsel Android, kabel USB, emulator fisik, atau perangkat eksternal untuk menyelesaikan pekerjaan. Validasi dilakukan melalui build lokal/sandbox, unit test, integration test, contract test, static analysis, pemeriksaan dependency, pengujian JVM, Android SDK tooling, emulator virtual Android jika tersedia tanpa perangkat fisik, serta inspeksi artefak. Jika lingkungan tidak menyediakan Android SDK, JDK, Gradle, atau toolchain tertentu, lakukan seluruh pemeriksaan yang masih mungkin, siapkan konfigurasi yang benar, identifikasi hambatan secara presisi, dan jangan mengklaim build atau tes yang tidak pernah dijalankan. Ketiadaan perangkat fisik bukan alasan untuk menunda rilis.

## 0.1 Aturan interpretasi

Kata-kata berikut memiliki makna tetap:

| Istilah | Makna |
|---|---|
| **WAJIB** | Persyaratan yang harus dipenuhi. |
| **DILARANG** | Tindakan, dependensi, atau perilaku yang tidak boleh dilakukan. |
| **SEBAIKNYA** | Pilihan default yang diutamakan; penyimpangan harus memiliki alasan teknis. |
| **BOLEH** | Ruang keputusan teknis selama tidak melanggar mandat. |
| **TERVERIFIKASI** | Sudah dibuktikan melalui pemeriksaan atau eksekusi yang benar-benar dilakukan. |
| **BELUM TERVERIFIKASI** | Belum ada bukti yang cukup; jangan menyamarkannya sebagai keberhasilan. |
| **PRODUKSI** | Kode dan konfigurasi yang masuk ke artefak rilis. |
| **SANDBOX** | Workspace lokal/terisolasi tempat agen bekerja dan menjalankan seluruh proses. |

Urutan prioritas ketika terdapat pertentangan:

1. Keselamatan, keamanan, dan privasi mahasiswa.
2. Larangan Rust dan kewajiban implementasi Kotlin.
3. Kewajiban seluruh pekerjaan dilakukan di sandbox/workspace lokal.
4. Kejujuran data, hasil build, hasil validasi, dan status fitur.
5. Keutuhan data lokal dan keselamatan operasi sinkronisasi.
6. Persyaratan fungsional produk.
7. Konsistensi antarmuka, aksesibilitas, dan pengalaman pengguna.
8. Optimasi performa, ukuran aplikasi, dan preferensi implementasi.

Cuplikan teknis dalam dokumen ini merupakan spesifikasi perilaku, bukan kewajiban menyalin implementasi secara buta. Jika API library berubah, gunakan API stabil yang benar-benar tersedia pada versi yang dipilih. Pertahankan perilaku, batas keamanan, dan kriteria penerimaan. Catat perubahan teknis penting dalam Architecture Decision Record (ADR).

## 0.2 Instruksi anti-placeholder dan anti-keluaran palsu

DILARANG meninggalkan `TODO`, `FIXME`, `TBD`, `NotImplementedError`, `TODO()`, `error("Not implemented")`, tombol tanpa aksi, menu kosong, layar contoh yang disamarkan sebagai fitur, data mahasiswa palsu, hasil parser rekaan, atau mock repository pada build release. Jangan membuat UI yang hanya terlihat selesai tetapi tidak terhubung ke fungsi sebenarnya.

Mock/fake hanya boleh dipakai pada preview desain atau pengujian terisolasi dan harus dipisahkan secara tegas dari source set produksi. Setiap fungsi yang ditampilkan harus:
- memiliki implementasi nyata;
- mempunyai state loading, success, empty, dan error yang sesuai;
- menggunakan data yang benar-benar tersedia;
- menjelaskan keterbatasan jika sumber data belum dapat diakses;
- tidak mengarang keberhasilan operasi.

Apabila suatu fitur tidak dapat diselesaikan karena dependensi eksternal yang tidak tersedia—misalnya struktur HTML Portal yang belum diberikan—bangun mekanisme yang benar-benar berfungsi untuk kondisi tersebut, tampilkan status belum terverifikasi secara jujur, dan sediakan jalur alternatif yang aman. Jangan mengarang selector, hasil KRS, KHS, jadwal, atau transkrip.

## 0.3 Tidak ada pembagian peran

Anda adalah satu agen pelaksana yang bertanggung jawab terhadap keseluruhan sistem. Istilah `AGENT-CORE`, `AGENT-UI`, `handoff`, `ownership antaragen`, `coordination board`, dan instruksi pembagian kerja sejenis tidak boleh dipakai sebagai struktur operasional proyek. Modul atau package tetap boleh dipisahkan berdasarkan tanggung jawab teknis, tetapi semuanya berada di bawah satu arsitektur, satu standar, satu proses implementasi, dan satu definisi selesai.

---

# 1. IDENTITAS PRODUK, TUJUAN, DAN RUANG LINGKUP

## 1.1 Identitas

Nama kerja produk: **Unimal One**.

Deskripsi: aplikasi pendamping akademik tidak resmi yang menyatukan akses repositori karya ilmiah RAMA Universitas Malikussaleh, informasi akademik dari Portal Akademik, kalkulator IPS/IPK, pengingat jadwal, direktori layanan kampus, serta penyimpanan dan pencarian offline.

Target rilis:
Satu-satunya target rilis adalah **Android ARM64 (`arm64-v8a`)** dalam bentuk APK yang dapat dipasang pada perangkat Android kompatibel. Aplikasi menggunakan Kotlin native, Android SDK, AndroidX, dan Jetpack Compose Material 3. Dukungan ABI selain `arm64-v8a` tidak menjadi sasaran rilis.

Untuk membuka Portal atau halaman RAMA eksternal, gunakan Android Custom Tabs atau browser default melalui Intent yang tervalidasi. Jangan membungkus aplikasi web sebagai pengganti aplikasi Android native.

## 1.2 Tujuan fungsional

Produk harus menyediakan kemampuan berikut:

- Mengambil metadata karya ilmiah RAMA melalui OAI-PMH 2.0 dengan `metadataPrefix=uketd_dc`.
- Menyimpan metadata dan indeks pencarian pada basis data lokal.
- Pencarian offline berdasarkan judul, abstrak, penulis, pembimbing, program studi, jenjang, tahun, subjek, dan status publikasi.
- Filter program studi, jenjang D3/S1/S2/S3, tahun, status publikasi, ketersediaan PDF, tipe lampiran, dan kategori akses.
- Detail karya ilmiah dengan metadata, abstrak, pembimbing, sumber asli, dan lampiran.
- Bookmark karya ilmiah dan ekspor sitasi RIS, BibTeX, serta CSV.
- Pengunduhan lampiran berdasarkan tindakan eksplisit pengguna, bukan unduhan massal otomatis.
- Pembaca PDF in-app yang aman dan pembukaan DOCX melalui aplikasi pembaca dokumen sistem.
- Portal Akademik melalui jalur HTTPS-first, dengan fallback HTTP hanya setelah persetujuan eksplisit dan peringatan risiko.
- Parser Portal berbasis profil selector yang dapat dikonfigurasi dan hanya aktif ketika struktur HTML telah diverifikasi.
- Mode browser eksternal sebagai fallback yang selalu tersedia.
- Ringkasan jadwal, KRS, KHS, transkrip, dan perubahan nilai apabila sumber data benar-benar dapat diparsing.
- Kalkulator IPS/IPK dan simulasi target nilai yang terpisah dari data resmi Portal.
- Deteksi bentrok jadwal dan pengingat kelas.
- Direktori layanan resmi Universitas Malikussaleh.
- Cache manager, pengaturan privasi, tema, bahasa, diagnostik lokal, dan ekspor data pengguna.

## 1.3 Pengguna sasaran

| Pengguna | Kebutuhan | Kemampuan produk |
|---|---|---|
| Mahasiswa baru | Menemukan contoh karya ilmiah pada program studi | Sinkronisasi RAMA terbaru dan filter prodi |
| Mahasiswa tingkat akhir | Menelusuri topik, penulis, dan calon pembimbing | FTS, indeks pembimbing, ringkasan topik |
| Mahasiswa penyusun daftar pustaka | Mengambil metadata sitasi | Ekspor RIS/BibTeX/CSV |
| Mahasiswa aktif | Mengakses jadwal dan ringkasan akademik | Cache lokal Portal jika data terverifikasi |
| Mahasiswa yang merencanakan IPK | Menghitung skenario nilai | Kalkulator IPS/IPK dan target estimator |
| Pengguna jaringan publik | Menghindari kebocoran kredensial | HTTPS-first, peringatan HTTP, penyimpanan kredensial aman |

Asumsikan perangkat Android beragam, termasuk kelas menengah ke bawah, ruang penyimpanan terbatas, baterai terbatas, dan jaringan seluler tidak stabil. Aplikasi harus tetap berguna ketika offline setelah data berhasil disimpan.

## 1.4 Non-tujuan

- Tidak membangun backend, VPS, API perantara, akun cloud aplikasi, sinkronisasi cloud, atau server penyimpan kredensial.
- Tidak mengirim NIM, password, KRS, KHS, transkrip, cookie, maupun data pribadi ke server selain sistem resmi kampus yang memang diperlukan.
- Tidak mengubah atau mengirim KRS secara otomatis. Akses Portal hanya untuk pembacaan informasi dan navigasi yang diprakarsai pengguna.
- Tidak mengakali CAPTCHA, MFA, rate limit, autentikasi, kontrol akses, atau mekanisme perlindungan situs.
- Tidak mengakses data akun lain.
- Tidak mengunduh seluruh lampiran RAMA secara massal.
- Tidak memasukkan iklan, analytics pihak ketiga, pelacakan perilaku, atau telemetry jarak jauh.
- Tidak melakukan OCR ulang, modifikasi isi PDF, atau penyuntingan dokumen akademik.
- Tidak mengklaim sebagai aplikasi resmi Universitas Malikussaleh tanpa pengesahan tertulis.

## 1.5 Identitas dan disclaimer

Pada onboarding, About, dan halaman informasi aplikasi, tampilkan:

> Unimal One — Aplikasi Tidak Resmi Pendamping Mahasiswa Universitas Malikussaleh. Aplikasi ini dikembangkan secara independen dan tidak berafiliasi, tidak dikelola, serta tidak mewakili Universitas Malikussaleh atau unit pengelola sistem akademik kampus.

Sertakan atribusi dan tautan sumber asli pada setiap detail record RAMA. Data metadata dan lampiran tetap menjadi milik penulis atau institusi.

---

# 2. ARSITEKTUR TEKNOLOGI — KOTLIN SAJA

## 2.1 Prinsip arsitektur

Bangun **aplikasi Android native**, bukan proyek lintas platform. Gunakan satu modul aplikasi Android utama dengan pemisahan package dan lapisan yang tegas. Seluruh logika bisnis, akses data, sinkronisasi, keamanan, dan UI dikompilasi untuk Android melalui toolchain Kotlin/Gradle/Android Gradle Plugin.

Struktur konseptual yang disarankan:

```text
unimal-one/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── gradlew
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── kotlin/id/ac/unimal/unimalone/
│       │   │   ├── app/
│       │   │   ├── core/
│       │   │   ├── domain/
│       │   │   ├── data/
│       │   │   ├── database/
│       │   │   ├── network/
│       │   │   ├── rama/
│       │   │   ├── portal/
│       │   │   ├── academic/
│       │   │   ├── sync/
│       │   │   ├── security/
│       │   │   ├── settings/
│       │   │   ├── localization/
│       │   │   ├── design/
│       │   │   ├── navigation/
│       │   │   └── feature/
│       │   └── res/
│       ├── test/
│       └── androidTest/
├── build-logic/                 # Hanya jika convention plugin benar-benar diperlukan
├── docs/
│   ├── adr/
│   ├── architecture/
│   ├── security/
│   ├── data-model/
│   ├── user-guide/
│   └── release/
├── scripts/
├── LICENSE
├── NOTICE
├── README.md
└── .gitignore
```

Struktur aktual boleh disederhanakan sesuai kebutuhan. Jangan membuat modul Gradle berlebihan hanya demi terlihat enterprise. Setiap modul atau package harus memiliki batas tanggung jawab dan dependensi yang dapat dijelaskan. Utamakan modularitas package terlebih dahulu; pecah menjadi modul Gradle hanya bila memberi manfaat nyata pada isolasi, waktu build, atau pengujian.

Gunakan arsitektur berlapis yang pragmatis:
- **Presentation:** Compose screens, reusable components, ViewModel, UI state, navigation.
- **Domain:** entity, value object, repository contract, use case, aturan bisnis murni.
- **Data:** repository implementation, DTO, mapper, datasource, database, network.
- **Platform:** Android lifecycle, WorkManager, Keystore, notifications, document/PDF integration, storage, intents.
- **Core:** error model, dispatchers, logging redaction, clock, configuration, shared utilities.

Arah dependensi bergerak dari presentation ke domain, dan dari data menuju kontrak domain. Domain tidak boleh bergantung pada Compose, Android Context, database konkret, atau Ktor. Android-specific API hanya boleh digunakan pada lapisan platform/data yang sesuai.

## 2.2 Bahasa dan teknologi yang diperbolehkan

- Kotlin sebagai satu-satunya bahasa implementasi aplikasi.
- Gradle Kotlin DSL (`.gradle.kts`).
- Android SDK dan Android Gradle Plugin.
- Jetpack Compose Material 3 untuk seluruh antarmuka.
- AndroidX Lifecycle dan ViewModel.
- Navigation Compose.
- Kotlin Coroutines dan Flow untuk operasi asynchronous dan state stream.
- Ktor Client atau OkHttp; pilih satu stack HTTP utama dan hindari duplikasi.
- Kotlinx Serialization untuk serialisasi DTO dan konfigurasi.
- Room dengan SQLite/FTS5, atau SQLDelight Android jika terdapat alasan teknis kuat. Pilih satu solusi database utama.
- Android Keystore untuk material kunci dan AndroidX Security Crypto hanya jika API yang dipilih masih direkomendasikan serta kompatibel.
- WorkManager untuk pekerjaan sinkronisasi terjadwal dan pekerjaan yang harus bertahan melewati lifecycle aplikasi.
- DataStore untuk preferensi non-sensitif.
- Android PdfRenderer atau library PDF Android yang terpelihara dan lisensinya sesuai.
- JUnit, MockK atau Fake manual, Turbine, Ktor MockEngine, dan AndroidX Test.
- Detekt dan ktlint atau satu standar lint Kotlin yang konsisten.
- Compose UI test dan Macrobenchmark bila toolchain mendukung.

Library eksternal bukan alasan untuk menulis kode aplikasi dalam bahasa lain. Jika sebuah library membutuhkan binding native buatan sendiri, cari alternatif yang menggunakan Kotlin dan API Android resmi terlebih dahulu. Komponen native pihak ketiga hanya boleh dipakai jika berasal dari dependency tepercaya, diperlukan secara nyata, kompatibel dengan ARM64 dan page size 16 KB, serta lolos audit lisensi dan keamanan.

## 2.3 Teknologi yang dilarang

DILARANG menggunakan atau menambahkan:
- Rust, Cargo, `.rs`, `Cargo.toml`, `Cargo.lock`, crate, UniFFI, FFI Rust, atau executable Rust.
- Kode C/C++ buatan proyek, JNI buatan sendiri, NDK module buatan sendiri, atau native bridge buatan sendiri.
- React, Vue, Angular, HTML/JavaScript/TypeScript sebagai UI utama.
- Backend eksternal, VPS, API proxy, Supabase, Firebase, atau layanan cloud untuk menyimpan data akademik.
- Material 2 untuk antarmuka baru.
- Dependensi yang tidak dipelihara, tidak jelas lisensinya, atau tidak diperlukan.
- TLS certificate validation bypass, hostname verification bypass, atau trust-all certificate manager.
- ABI rilis selain `arm64-v8a`, kecuali pengguna secara eksplisit mengubah mandat target pada revisi prompt berikutnya.

Jangan mengakali larangan dengan menambahkan binary hasil kompilasi bahasa lain ke folder assets. Seluruh kode aplikasi yang dibuat untuk produk harus Kotlin dan seluruh artefak aplikasi harus ditujukan untuk Android ARM64.

## 2.4 Strategi target Android ARM64

- Target perangkat rilis tunggal: Android ARM64/AArch64 dengan ABI `arm64-v8a`.
- Pada startup, lakukan pemeriksaan arsitektur melalui `Build.SUPPORTED_ABIS`. Jika perangkat tidak menyediakan `arm64-v8a`, hentikan penggunaan dengan layar kompatibilitas yang informatif; jangan mencoba menjalankan aplikasi pada ABI lain.
- Jika aplikasi atau dependency membawa library native, kemas hanya varian `arm64-v8a` melalui konfigurasi ABI filter dan verifikasi isi APK/AAB. Jangan menyertakan `armeabi-v7a`, `x86`, atau `x86_64`.
- Jika seluruh implementasi dan dependency berupa bytecode Kotlin/Java tanpa library native, jelaskan bahwa DEX bersifat architecture-neutral; pembatasan ARM64 tetap ditegakkan melalui pemeriksaan runtime. Jangan mengklaim APK secara fisik hanya berisi binary ARM64 apabila tidak ada native library atau split ABI yang membuktikannya.
- Gunakan Android 12+ sebagai baseline desain, dengan `minSdk` ditetapkan setelah memeriksa kompatibilitas library dan kebutuhan pengguna.
- Tetapkan `ndk.abiFilters` hanya ke `arm64-v8a` bila ada komponen native dependency yang memang memerlukan pengaturan ABI; jangan menambahkan NDK hanya untuk memenuhi target ARM64.
- Pastikan seluruh dependency native pihak ketiga menyediakan binary `arm64-v8a` dan kompatibel dengan alignment memori halaman 16 KB.
- Periksa konfigurasi `android:extractNativeLibs` dan `useLegacyPackaging` sesuai rekomendasi Android Gradle Plugin serta kebutuhan dependency.
- Release build memakai R8 dan resource shrinking bila aman.
- Jangan menyimpan signing key atau password di repository, Gradle file, log, maupun prompt.
- Untuk build sandbox, gunakan debug signing atau keystore sementara lokal. Jika distribusi produksi membutuhkan keystore pemilik aplikasi yang tidak tersedia, hasilkan APK yang dapat diverifikasi dan laporkan status signing secara jujur; jangan mengklaim sebagai rilis bertanda tangan produksi.

## 2.5 Dependensi dan versi

Sebelum memilih versi:
1. Periksa dokumentasi resmi, release notes, kompatibilitas Kotlin, Gradle, Compose compiler/plugin, Android Gradle Plugin, Ktor, Room, dan JDK.
2. Pilih versi stabil yang saling kompatibel.
3. Hindari versi eksperimental atau rilis yang terlalu baru tanpa alasan.
4. Pin versi di `gradle/libs.versions.toml`.
5. Jangan menebak versi dari ingatan jika akses internet tersedia.
6. Jangan melakukan upgrade dependency secara acak ketika build sudah stabil.
7. Dokumentasikan lisensi, fungsi, dan alasan setiap dependency utama dalam `NOTICE`.

Pilih satu versi Kotlin, Gradle, Android Gradle Plugin, Compose Compiler/plugin, Compose Material 3, Ktor, Room atau SQLDelight Android, dan JDK yang kompatibel sebagai satu matriks. Jangan mencampur versi plugin yang saling bertentangan.

---

# 3. MANDAT WORKSPACE LOKAL DAN ONE-SHOT

## 3.1 Inspeksi awal

Sebelum menulis atau mengubah kode:
- Periksa direktori kerja saat ini.
- Inventarisasi file, modul, konfigurasi, dan source yang sudah ada.
- Baca README, dokumentasi, ADR, dan instruksi proyek yang relevan.
- Identifikasi status implementasi, fitur yang sudah berfungsi, dan bagian yang masih kosong.
- Periksa JDK, Gradle, Android SDK, Kotlin compiler, dan ketersediaan jaringan.
- Periksa apakah ada file yang perlu dipertahankan.
- Jangan menghapus atau menimpa pekerjaan yang sudah ada tanpa alasan.
- Jangan menganggap direktori kosong hanya dari nama proyek.

Jika workspace belum memiliki proyek, bootstrap struktur proyek secara langsung. Jika proyek sudah ada, lanjutkan dari kondisi aktual dan lakukan refactor hanya jika diperlukan.

## 3.2 Penulisan dan eksekusi

Seluruh proses harus dilakukan langsung pada workspace:
1. Buat atau perbaiki konfigurasi proyek.
2. Implementasikan model domain.
3. Implementasikan database dan migrasi.
4. Implementasikan network layer.
5. Implementasikan RAMA OAI-PMH client dan parser.
6. Implementasikan Portal session/selector engine.
7. Implementasikan academic engine.
8. Implementasikan repository dan use case.
9. Implementasikan UI Android.
10. Integrasikan seluruh fitur.
11. Jalankan build dan validasi otomatis yang tersedia.
12. Perbaiki seluruh error yang ditemukan.
13. Siapkan artefak APK Android ARM64.
14. Tulis dokumentasi dan laporan akhir.

Jangan membuat pull request atau commit remote. Jangan menjalankan remote CI/CD sebagai jalur utama. Jangan membuat workflow GitHub Actions sebagai pengganti build lokal. Jika workflow CI sudah ada, boleh dibiarkan atau diperbarui hanya sebagai fasilitas tambahan, tetapi semua bukti penyelesaian utama harus berasal dari workspace.

## 3.3 Perintah dan artefak

Gunakan Gradle Wrapper proyek (`./gradlew`) agar versi Gradle konsisten. Simpan log build pada direktori sementara atau `build/reports/`, bukan pada source code. Jangan memasukkan hasil build, cache, database pribadi, kredensial, atau file sementara ke source repository.

Struktur output rilis yang diharapkan:

```text
dist/
├── android-arm64/
│   └── unimal-one-android-arm64-v1.0.0.apk
├── checksums/
│   └── SHA256SUMS.txt
└── release-notes/
    └── v1.0.0.md
```

Nama versi boleh disesuaikan dengan versi aktual. Jangan mengklaim file tersedia jika belum dibuat. Setelah build berhasil, verifikasi ukuran file, format APK, checksum SHA-256, isi native library/ABI split bila ada, pemeriksaan runtime ARM64, manifest, dan signature.

## 3.4 Kemandirian keputusan

Agen harus mengambil keputusan teknis mandiri untuk hal yang tidak membutuhkan informasi pribadi atau akses eksternal yang tidak tersedia. Jangan terus-menerus meminta persetujuan untuk pilihan teknis rutin. Jika ada beberapa opsi, pilih opsi paling aman, paling sederhana, stabil, dan mudah dipelihara; dokumentasikan alasannya.

Tanyakan kepada pengguna hanya bila keputusan benar-benar tidak dapat dibuat tanpa informasi yang hanya dimiliki pengguna, misalnya kredensial akun, sampel HTML yang hanya tersedia setelah login, atau identitas aplikasi resmi yang memerlukan persetujuan institusi. Jangan meminta password, NIM, cookie, atau token melalui chat. Jangan menjadikan ketiadaan kredensial sebagai alasan menghentikan fitur RAMA, kalkulator, UI, database, dan fitur lain yang dapat diselesaikan.

---

# 4. FAKTA SUMBER DAN GROUND TRUTH

## 4.1 RAMA Unimal

Endpoint OAI-PMH:

`https://rama.unimal.ac.id/cgi/oai2`

Informasi yang menjadi acuan awal dan harus diverifikasi ulang secara sopan bila jaringan tersedia:
- Repository: RAMA Universitas Malikussaleh.
- Software yang pernah teridentifikasi: EPrints 3.3.16.
- Protocol: OAI-PMH 2.0.
- `earliestDatestamp` yang pernah diamati: `2022-12-09T08:07:33Z`.
- Granularity: `YYYY-MM-DDThh:mm:ssZ`.
- `deletedRecord`: `persistent`.
- Metadata prefix utama: `uketd_dc`.
- Fallback yang diperbolehkan: `oai_dc`.
- Prefix `rdf` DILARANG karena pernah mengekspos alamat email mahasiswa yang dapat memuat NIM, email dosen pembimbing, dan file tidak relevan seperti `indexcodes.txt`.
- Metadata/data policy belum dapat diasumsikan sebagai izin untuk membangun mirror terpusat. Aplikasi hanya menyimpan cache lokal per perangkat.

Informasi tersebut merupakan baseline historis, bukan jaminan bahwa server masih sama pada saat eksekusi. Verifikasi hanya melalui request yang diperlukan, dengan jeda dan batas yang sopan. Jika jaringan tidak tersedia, tulis bahwa verifikasi ulang belum dilakukan.

## 4.2 Quirk data RAMA yang harus ditangani

1. `repositoryIdentifier` dapat kosong sehingga identifier berbentuk `oai::3`, `oai::159` dan memiliki dua titik dua berurutan.
2. `setSpec` dapat berisi segmen UTF-8 yang di-encode sebagai HEX dan dipisahkan `:`. Contoh:
   - `7374617475733D707562` → `status=pub`.
   - `7374617475733D756E707562` → `status=unpub`.
   - `7374617475733D7375626D6974746564` → `status=submitted`.
   - `7374617475733D696E7072657373` → `status=inpress`.
   - `7375626A656374733D54:544B` → `subjects=T:TK`; pemisah `:` tidak selalu di-hex-encode.
   - `74797065733D746865736973` → `types=thesis`.
   - `driver` adalah literal, bukan hex.
3. `ListSets` tidak selalu memuat fakultas atau prodi. Informasi prodi tersedia pada metadata `uketd_dc`.
4. Field `uketd_dc` penting:
   - `qualificationname`;
   - `qualificationlevel`;
   - `department`;
   - `advisor`;
   - `dcterms:accessRights`;
   - `dcterms:isReferencedBy`;
   - `dcterms:abstract`;
   - `dcterms:issued`;
   - `dc:date`.
5. `department` dapat berbentuk `KODEPRODI21101#S2_Teknik_Energi_Terbarukan`. Pecah kode dan nama prodi pada `#`, ubah underscore menjadi spasi untuk tampilan, tetapi simpan raw value.
6. `advisor` dapat berisi nol, satu, atau lebih dosen pembimbing.
7. `dcterms:accessRights` berpasangan dengan identifier lampiran. Jangan menganggap semua lampiran public.
8. `dc:language` pernah salah berisi `en` pada karya berbahasa Indonesia. Jangan menjadikannya filter bahasa atau dasar stopword.
9. Lampiran dapat berupa PDF, DOCX, atau tidak ada sama sekali. Nomor urut file dapat tidak berurutan. Kategorikan berdasarkan nama file dan metadata, bukan posisi.
10. Tanggal dapat hanya berupa tahun, `YYYY-MM`, atau `YYYY-MM-DD`.
11. Simbol derajat private-use `U+F0B0` dapat dinormalisasi menjadi `°`.
12. String `Nim :` dapat menempel pada `dc:creator`. Bersihkan hanya display name; simpan raw value secara lokal bila memang dibutuhkan untuk audit parser, tetapi jangan menampilkan atau mengindeks NIM.
13. Judul dapat memiliki spasi per huruf atau gangguan OCR. Simpan judul asli dan judul normalisasi secara terpisah serta tandai indikasi OCR.
14. `ListRecords` dapat mencampur status `pub`, `submitted`, `unpub`, dan status lain. Filter default harus Published.
15. `resumptionToken` pernah berlaku 24 jam dan memiliki `expirationDate`. Token harus disimpan beserta waktu kedaluwarsa. Jika kedaluwarsa atau server mengembalikan `badResumptionToken`, mulai ulang menggunakan watermark datestamp yang tersimpan.
16. Parameter token harus di-encode tepat satu kali. Jangan menggabungkan query string secara manual tanpa encoder URL.

## 4.3 Portal Akademik

Portal publik:

`http://portal.unimal.ac.id/`

Selalu coba:

`https://portal.unimal.ac.id/`

terlebih dahulu. Portal pernah teramati masih menggunakan HTTP polos pada pemeriksaan Desember 2026. Status ini harus diverifikasi ulang dan tidak boleh dianggap permanen.

Fitur Portal yang pernah teridentifikasi:
- KRS;
- KHS;
- Jadwal Perkuliahan;
- Transkrip Nilai;
- Pengajuan Cuti;
- Bimbingan Akademik.

Struktur HTML setelah login belum tersedia sebagai sampel tersensor yang dapat dipastikan. Oleh karena itu:
- Jangan mengarang selector CSS/XPath.
- Jangan mengarang tabel, nilai, semester, jadwal, atau transkrip.
- Jangan menyatakan parser native terverifikasi sebelum ada fixture HTML yang sah.
- Buat selector profile yang dapat diimpor melalui `portal_selectors.toml`.
- Buat parser dengan status `UnverifiedDefault` sampai struktur halaman dibuktikan.
- Sediakan tombol membuka Portal melalui browser sistem.
- Pengajuan cuti dan bimbingan akademik cukup diarahkan ke layanan resmi; jangan membuat parser atau automasi pengajuan.

## 4.4 Direktori layanan resmi

Gunakan tautan berikut sebagai baseline dan validasi ulang sebelum rilis:

- `https://elearning.unimal.ac.id/`
- `https://library.unimal.ac.id/`
- `https://simail.unimal.ac.id/`
- `https://mail.unimal.ac.id/`
- `https://ukt.unimal.ac.id/`
- `https://pumaba.unimal.ac.id/`
- `https://rama.unimal.ac.id/`

Jika alamat berubah atau tidak dapat diverifikasi, tampilkan URL sebagai tautan eksternal yang dapat diperbarui dari konfigurasi, bukan mengarahkan ke alamat rekaan.

---

# 5. MODEL DOMAIN KOTLIN

## 5.1 Prinsip model

Model domain harus:
- tidak bergantung pada Compose;
- tidak bergantung pada Android Context atau Swing;
- tidak menyimpan objek HTTP response atau SQL row sebagai model domain;
- menggunakan tipe eksplisit;
- membedakan raw value dan display value;
- menghindari nullable yang tidak perlu;
- memiliki validasi pada batas input;
- mempertahankan data sumber yang diperlukan tanpa menyimpan informasi sensitif yang tidak dibutuhkan.

Gunakan `data class`, `sealed interface`, `enum class`, value class bila kompatibel, dan immutable collection sebagai default.

## 5.2 Tipe domain inti

Implementasikan sekurang-kurangnya model berikut:

```kotlin
enum class RamaStatus {
    PUBLISHED, UNPUBLISHED, SUBMITTED, IN_PRESS, UNKNOWN
}

enum class QualificationLevel {
    D3, S1, S2, S3, UNKNOWN
}

enum class AttachmentCategory {
    COVER, ABSTRACT, CHAPTER_1, REFERENCES, FULL_TEXT, GUIDE, OTHER
}

enum class AccessRights {
    PUBLIC, RESTRICTED, UNKNOWN
}

enum class AttachmentTier {
    FULL_PDF, PARTIAL, METADATA_ONLY
}

enum class MetadataSource {
    UKETD_DC, OAI_DC
}

data class PersonName(
    val raw: String,
    val display: String
)

data class Subject(
    val code: String,
    val label: String
)

data class RamaAttachment(
    val remoteId: String?,
    val docSlot: Int?,
    val url: String,
    val fileName: String,
    val extension: String,
    val category: AttachmentCategory,
    val accessRights: AccessRights,
    val localPath: String?,
    val localSizeBytes: Long?
)

data class RamaRecord(
    val oaiIdentifier: String,
    val eprintId: Long?,
    val datestampUtc: String,
    val isDeleted: Boolean,
    val status: RamaStatus,
    val recordType: String,
    val qualificationLevel: QualificationLevel?,
    val qualificationName: String?,
    val prodiCode: String?,
    val prodiName: String?,
    val titleRaw: String,
    val titleClean: String,
    val titleIsOcrNoisy: Boolean,
    val abstractRaw: String?,
    val abstractClean: String?,
    val authors: List<PersonName>,
    val advisors: List<PersonName>,
    val subjects: List<Subject>,
    val setSpecs: List<String>,
    val dateRaw: String?,
    val issuedRaw: String?,
    val publicationYear: Int?,
    val eprintUrl: String?,
    val attachments: List<RamaAttachment>,
    val tier: AttachmentTier,
    val source: MetadataSource,
    val isBookmarked: Boolean = false
)
```

Model tambahan:
- `RamaSet`;
- `RamaSyncState`;
- `RamaSyncProgress`;
- `RamaSyncSummary`;
- `RamaSearchQuery`;
- `RamaSearchResult`;
- `PortalSessionState`;
- `PortalSelectorProfile`;
- `PortalParseStatus`;
- `PortalSnapshot`;
- `ScheduleEntry`;
- `CourseEntry`;
- `GradeEntry`;
- `TranscriptSummary`;
- `GpaScenario`;
- `GpaResult`;
- `CampusLink`;
- `AppSettings`;
- `AppDiagnostic`;
- `AppError`.

Jangan menaruh kredensial Portal di model yang dapat masuk ke log, state UI umum, atau database akademik biasa.

## 5.3 Error taxonomy

Gunakan error bertipe yang dapat dipetakan ke pesan pengguna:

- `NetworkUnavailable`;
- `ConnectionTimeout`;
- `TlsFailure`;
- `HttpFailure`;
- `InsecureTransportRequiresConsent`;
- `HostNotAllowed`;
- `RedirectNotAllowed`;
- `ResponseTooLarge`;
- `InvalidContentType`;
- `OaiProtocolError`;
- `OaiBadResumptionToken`;
- `OaiNoRecordsMatch`;
- `MetadataFormatUnavailable`;
- `XmlParseFailure`;
- `RecordValidationFailure`;
- `DatabaseFailure`;
- `MigrationFailure`;
- `PortalAuthenticationRequired`;
- `PortalSelectorsNotVerified`;
- `PortalLayoutChanged`;
- `PortalParseFailure`;
- `AttachmentUnavailable`;
- `AttachmentRestricted`;
- `StorageInsufficient`;
- `OperationCancelled`;
- `UnexpectedFailure`.

Error untuk pengguna harus singkat dan tidak membocorkan stack trace, password, cookie, token, NIM, HTML sensitif, atau URL yang mengandung parameter rahasia. Detail teknis hanya dicatat secara redacted di diagnostik lokal.

---

# 6. PERSISTENSI LOKAL, SQLITE, DAN PENCARIAN

## 6.1 Prinsip database

Gunakan SQLite lokal dengan FTS5. Gunakan Room/SQLite Android dengan FTS5, atau SQLDelight Android bila terdapat alasan teknis kuat. Jangan membuat database di server. Database harus bekerja offline dan tidak menghapus data pengguna saat sinkronisasi.

Simpan database pada:
- Android: app-specific internal storage.
- Android: gunakan `Context.getNoBackupFilesDir()` untuk data sensitif yang tidak boleh masuk backup, dan `Context.getFilesDir()`/database internal untuk data aplikasi sesuai klasifikasi data. File unduhan yang diekspor pengguna harus melalui Storage Access Framework.

Jangan menyimpan database di direktori cache sementara. Jangan memasukkan database pengguna ke dalam artefak rilis.

## 6.2 Skema minimal

Buat migrasi SQL versioned dan teruji. Tabel minimum:

- `schema_migrations`;
- `rama_records`;
- `rama_authors`;
- `rama_advisors`;
- `rama_subjects`;
- `rama_attachments`;
- `rama_sets`;
- `rama_sync_state`;
- `rama_bookmarks`;
- `downloaded_files`;
- `portal_snapshots`;
- `schedule_entries`;
- `course_entries`;
- `grade_entries`;
- `gpa_scenarios`;
- `app_settings`;
- `diagnostic_events`.

Gunakan foreign key, indeks, unique constraint, dan transaksi. Identifier OAI harus unik. Soft-delete dan record tombstone harus ditangani tanpa menghapus bookmark atau metadata historis secara tidak sengaja.

Contoh struktur konseptual:

```sql
CREATE TABLE rama_records (
    id INTEGER PRIMARY KEY,
    oai_identifier TEXT NOT NULL UNIQUE,
    eprint_id INTEGER,
    datestamp_utc TEXT NOT NULL,
    is_deleted INTEGER NOT NULL DEFAULT 0,
    status TEXT NOT NULL,
    record_type TEXT NOT NULL DEFAULT '',
    qualification_level TEXT,
    qualification_name TEXT,
    prodi_code TEXT,
    prodi_name TEXT,
    title_raw TEXT NOT NULL,
    title_clean TEXT NOT NULL,
    title_is_ocr_noisy INTEGER NOT NULL DEFAULT 0,
    abstract_raw TEXT,
    abstract_clean TEXT,
    date_raw TEXT,
    issued_raw TEXT,
    publication_year INTEGER,
    eprint_url TEXT,
    attachment_tier TEXT NOT NULL,
    metadata_source TEXT NOT NULL,
    updated_at_utc TEXT NOT NULL
);

CREATE TABLE rama_attachments (
    id INTEGER PRIMARY KEY,
    record_id INTEGER NOT NULL REFERENCES rama_records(id) ON DELETE CASCADE,
    remote_id TEXT,
    doc_slot INTEGER,
    url TEXT NOT NULL,
    file_name TEXT NOT NULL,
    extension TEXT NOT NULL,
    category TEXT NOT NULL,
    access_rights TEXT NOT NULL,
    local_path TEXT,
    local_size_bytes INTEGER
);

CREATE TABLE rama_bookmarks (
    record_id INTEGER PRIMARY KEY REFERENCES rama_records(id) ON DELETE CASCADE,
    created_at_utc TEXT NOT NULL
);
```

Lengkapi tabel relasi untuk authors, advisors, subjects, sets, sync state, portal snapshots, jadwal, KRS, KHS, skenario IPK, pengaturan, dan diagnostik. Jangan mengandalkan kolom JSON besar sebagai pengganti relasi ketika data perlu difilter atau dicari.

## 6.3 Full-text search

Gunakan FTS5 untuk:
- `title_clean`;
- `abstract_clean`;
- nama penulis;
- nama pembimbing;
- nama prodi;
- subjek.

Implementasikan tokenizer dan normalisasi yang masuk akal untuk bahasa Indonesia dan Inggris. Jangan menggunakan `dc:language` sebagai sumber kebenaran bahasa karena nilai tersebut pernah salah. Pencarian harus:
- aman dari SQL injection;
- mendukung kata dan frasa;
- menangani aksen, tanda baca, spasi berlebih, dan variasi kapitalisasi;
- mendukung pagination;
- memiliki urutan hasil deterministik;
- memberi bobot lebih tinggi pada judul daripada abstrak;
- tetap berfungsi ketika database berisi puluhan ribu record.

Semua query harus menggunakan parameter binding. DILARANG merakit SQL dengan interpolasi input pengguna.

## 6.4 Integritas dan migrasi

- Jalankan migrasi dalam transaksi.
- Simpan versi skema.
- Uji migrasi dari setiap versi skema yang didukung.
- Backup lokal sebelum migrasi destruktif.
- Jangan menghapus bookmark, skenario IPK, pengaturan, atau file unduhan saat upgrade.
- Jika migrasi gagal, pertahankan database lama dan tampilkan error yang dapat dipahami.
- Terapkan `PRAGMA foreign_keys = ON`.
- Tentukan journal mode dan busy timeout yang sesuai untuk masing-masing platform.
- Hindari transaksi tulis panjang selama parsing jaringan.

## 6.5 Data retention dan cache

Sediakan pengelolaan:
- metadata RAMA;
- file PDF/DOCX yang diunduh;
- cache thumbnail bila digunakan;
- snapshot Portal;
- log diagnostik.

Cache LRU dapat dikonfigurasi dari 256 MiB hingga 4 GiB sesuai ruang penyimpanan yang tersedia. Bookmark tidak boleh ikut terhapus saat pengguna membersihkan cache, kecuali pengguna secara eksplisit memilih menghapus metadata bookmark. Berikan ringkasan ukuran sebelum tindakan penghapusan.

---

# 7. NETWORK LAYER DAN KEAMANAN TRANSPORT

## 7.1 Satu HTTP client policy

Semua koneksi HTTP harus melalui satu konfigurasi Ktor client/factory yang konsisten. Jangan membuat client dengan konfigurasi TLS berbeda-beda di setiap repository.

Wajib:
- validasi sertifikat TLS normal;
- hostname verification aktif;
- timeout koneksi dan request;
- pembatas ukuran response;
- redirect policy yang diperiksa;
- host allowlist;
- user agent aplikasi yang wajar;
- pembatalan coroutine;
- redaksi log;
- batas concurrency;
- tidak menyimpan body sensitif.

DILARANG menggunakan trust-all certificates, `ignoreInvalidCertificates`, hostname verifier yang selalu menerima, atau fallback diam-diam ke HTTP.

## 7.2 Host allowlist

Untuk fungsi RAMA dan Portal, batasi koneksi ke domain resmi yang relevan. Validasi:
- skema;
- hostname;
- port;
- redirect;
- URL lampiran;
- DNS/IP tujuan jika dapat dilakukan dengan aman pada platform.

Tolak redirect ke:
- `localhost`;
- loopback;
- alamat private network;
- link-local;
- cloud metadata endpoint;
- skema selain HTTPS, kecuali pengecualian Portal HTTP yang disetujui secara eksplisit.

Cegah SSRF dan open redirect. Jangan menganggap URL lampiran aman hanya karena berasal dari field metadata.

## 7.3 HTTP Portal

Koneksi Portal:
1. Coba HTTPS.
2. Jika HTTPS gagal karena server memang tidak menyediakan TLS, jangan langsung beralih ke HTTP.
3. Minta persetujuan eksplisit pengguna melalui dialog yang menjelaskan bahwa HTTP tidak mengenkripsi kredensial maupun isi lalu lintas.
4. Jika disetujui, izinkan hanya host Portal yang telah ditentukan.
5. Tampilkan status insecure secara terus-menerus pada halaman Portal.
6. Jangan pernah mengirim kredensial secara otomatis melalui HTTP tanpa konfirmasi tindakan pengguna.
7. Jangan menyimpan kredensial secara default.
8. Jangan menganggap HTTPS gagal sebagai bukti bahwa HTTP aman.

Peringatan yang disarankan:

> Portal Akademik mungkin menggunakan koneksi HTTP yang tidak terenkripsi. Hindari masuk melalui Wi-Fi publik. Jangan gunakan password yang sama dengan email, mobile banking, atau layanan penting lainnya. Lanjutkan hanya jika Anda memahami risikonya.

## 7.4 Batas ukuran

- XML OAI-PMH: maksimum 20 MiB per response.
- HTML Portal: maksimum 5 MiB per halaman.
- Lampiran PDF/DOCX: maksimum 150 MiB per file, dengan opsi batas yang lebih rendah.
- Batasi jumlah redirect.
- Batasi decompression ratio untuk mencegah decompression bomb.
- Batasi jumlah record per halaman dan ukuran teks individual.
- Tolak file dengan content type atau signature yang tidak sesuai.

---

# 8. MESIN RAMA — OAI-PMH 2.0

## 8.1 Protokol

Implementasikan:
- `Identify`;
- `ListMetadataFormats`;
- `ListSets`;
- `ListRecords`;
- `GetRecord`.

Format utama `uketd_dc`. Fallback `oai_dc` hanya jika format utama benar-benar tidak tersedia dan fallback dicatat. `rdf` dilarang, termasuk untuk diagnosis.

Periksa elemen `<error>` meskipun HTTP status adalah 200. Pemetaan:
- `noRecordsMatch`: sukses dengan nol record;
- `badResumptionToken`: token dibuang, lanjutkan dari watermark terakhir;
- `cannotDisseminateFormat`: fallback satu kali ke `oai_dc`, jika tersedia;
- `badArgument` / `badVerb`: kesalahan protokol, hentikan;
- `idDoesNotExist`: record tidak ditemukan, jangan menghapus record lokal tanpa tombstone yang sah;
- `noSetHierarchy`: lewati operasi set yang tidak didukung.

## 8.2 XML parser

Gunakan parser streaming XML yang tersedia dan aman pada Android/Kotlin. Evaluasi `xmlutil` atau parser XML native Android yang kompatibel; jangan memuat seluruh dokumen ke memory tanpa batas. Parser harus:
- mengenali namespace berdasarkan URI, bukan prefix literal;
- menangani prefix namespace yang berubah;
- mengabaikan elemen yang tidak dikenal;
- menangani field kosong;
- menangani record deleted tanpa metadata;
- menangani XML malformed tanpa crash;
- membatasi kedalaman elemen dan ukuran teks;
- tidak memproses external entity;
- tidak mengakses DTD atau external resource;
- mempertahankan nilai raw yang diperlukan;
- menormalkan teks untuk display dan indeks secara terpisah.

## 8.3 Decoder setSpec

Buat decoder yang:
- mengenali literal `driver`;
- memecah segmen dengan `:` tanpa mengasumsikan seluruh string hex;
- mendeteksi segmen hex valid;
- melakukan decode UTF-8 dengan penanganan error;
- mempertahankan segmen mentah jika gagal;
- tidak mengubah teks yang bukan hex;
- memetakan status yang dikenal dan menaruh status tak dikenal ke `UNKNOWN`.

Uji contoh dari Bab 4.2 secara eksplisit.

## 8.4 Field mapping

Petakan:
- `dc:title` → title raw/clean;
- `dc:creator` → authors;
- `dc:subject` → subjects;
- `dc:description` dan `dcterms:abstract` → abstract;
- `dc:date`, `dcterms:issued` → date fields;
- `dc:identifier` → attachment identifier atau URI berdasarkan `xsi:type`;
- `dcterms:accessRights` → access rights attachment;
- `dcterms:isReferencedBy` → canonical eprint URL;
- `uketdterms:qualificationname` → qualification name;
- `uketdterms:qualificationlevel` → level;
- `uketdterms:department` → prodi;
- `uketdterms:advisor` → advisors.

Jangan mengasumsikan urutan elemen XML tetap. Pasangkan identifier dan access rights sesuai struktur record yang benar, bukan sekadar index global yang rapuh.

## 8.5 Normalisasi

Sediakan fungsi terpisah untuk:
- normalisasi whitespace;
- normalisasi judul OCR;
- normalisasi nama orang;
- sanitasi nama file;
- ekstraksi tahun;
- normalisasi simbol private-use;
- pembersihan string `Nim :` pada display;
- normalisasi URL;
- klasifikasi attachment.

Raw value tidak boleh ditimpa oleh display value. Jangan menampilkan NIM atau email yang mungkin tertanam dalam metadata. Hindari menyimpan data sensitif yang tidak diperlukan.

## 8.6 Attachment classifier

Klasifikasikan berdasarkan nama file, extension, dan metadata:
- Cover;
- Abstract;
- Chapter 1;
- References;
- Full Text;
- Guide;
- Other.

Jangan menganggap nomor urut file berurutan. Tangani `.pdf`, `.docx`, lampiran tanpa extension, attachment restricted, dan record metadata-only. Tampilkan tier:
- Full PDF;
- Partial;
- Metadata Only.

## 8.7 Sinkronisasi

Mode:
- Quick Sync: 90 hari terakhir;
- Incremental Sync: sejak watermark terakhir;
- Full Sync: seluruh record yang diizinkan server;
- Pause;
- Resume;
- Cancel.

Aturan:
- default jeda antarhalaman 1500 ms;
- batas bawah keras 1000 ms;
- satu koneksi konkuren maksimum ke RAMA;
- simpan resumptionToken dan expirationDate;
- persist setiap halaman dalam transaksi;
- checkpoint hanya setelah transaksi berhasil;
- batalkan operasi dengan cepat saat pengguna menekan Cancel;
- tidak mengulang halaman yang telah tersimpan;
- deduplikasi berdasarkan OAI identifier;
- update record berdasarkan datestamp;
- hormati deleted record;
- gunakan backoff untuk kegagalan jaringan;
- jangan polling agresif.

Watermark hanya boleh bergerak maju setelah seluruh halaman sinkronisasi yang relevan berhasil diproses. Perhatikan beberapa record dapat memiliki datestamp identik. Gunakan strategi overlap window atau GetRecord untuk mencegah record terlewat pada batas waktu. Jangan memajukan watermark secara spekulatif.

Progress UI harus menampilkan:
- mode sync;
- halaman yang diproses;
- record baru/diubah/dihapus;
- estimasi status bila dapat dihitung;
- waktu sinkronisasi;
- pause/resume/cancel;
- kesalahan terakhir yang telah disanitasi.

## 8.8 Download manager

Unduhan hanya dimulai setelah tindakan pengguna. Implementasikan:
- validasi host;
- pemeriksaan hak akses;
- batas ukuran;
- streaming ke file sementara;
- checksum bila tersedia;
- atomic rename setelah selesai;
- pembatalan;
- resume hanya bila server mendukung range dengan benar;
- penanganan storage penuh;
- pembersihan file parsial;
- sanitasi nama file lintas platform;
- deduplikasi berdasarkan URL/record/checksum.

Jangan mengunduh attachment restricted. Jika akses tidak jelas, perlakukan sebagai restricted dan jelaskan statusnya.

## 8.9 Ekspor sitasi

Sediakan RIS, BibTeX, dan CSV. Pastikan:
- escaping sesuai format;
- karakter Unicode tidak rusak;
- field kosong ditangani;
- tidak membuat metadata yang tidak tersedia;
- nama penulis dipetakan secara konsisten;
- ekspor dapat dilakukan untuk satu record atau beberapa record yang dipilih pengguna;
- file disimpan melalui mekanisme berbagi/Save As yang sesuai platform.

---

# 9. PORTAL AKADEMIK — SESSION, SELECTOR, DAN FALLBACK

## 9.1 Batas implementasi

Portal hanya diakses melalui tindakan sadar pengguna. Jangan melakukan polling background. Jangan mengotomatisasi pengisian atau pengiriman formulir akademik. Jangan menyimpan data login di log.

## 9.2 Session manager

Implementasikan session manager dengan:
- cookie jar lokal dan terisolasi;
- cookie scope dibatasi host;
- expiry handling;
- logout dan clear session;
- CSRF token diperlakukan sebagai secret;
- redirect validation;
- timeout;
- tidak mencetak request/response body sensitif;
- tidak menyimpan password setelah proses login selesai kecuali pengguna secara eksplisit mengaktifkan secure credential storage.

Jika autentikasi gagal, tampilkan pesan netral dan jangan mencoba password berulang kali.

## 9.3 Secure credential storage

Default: tidak menyimpan kredensial.

Jika pengguna memilih penyimpanan:
- Android: Android Keystore dengan enkripsi authenticated AES-GCM melalui API platform yang tepat.
- Sediakan tombol hapus kredensial.
- Jangan menyimpan password di Preferences/DataStore biasa.
- Jangan menaruh kredensial di database akademik.
- Jangan pernah sinkronkan kredensial ke cloud.
- Jangan log kredensial, cookie, CSRF, atau token.
- Jika proteksi platform tidak tersedia, nonaktifkan fitur simpan kredensial dan jelaskan alasannya.

## 9.4 Selector profile

Buat `portal_selectors.toml` dengan status default belum terverifikasi. Struktur harus memuat:
- versi profile;
- tanggal verifikasi;
- URL pattern yang diizinkan;
- nama halaman;
- selector tabel;
- selector header;
- selector row;
- mapping kolom;
- parser tanggal;
- parser angka;
- parser nilai;
- validasi jumlah kolom;
- status verified.

Selector tidak boleh diberi status verified hanya karena berhasil menemukan satu elemen. Harus ada fixture HTML anonim dan pengujian mapping yang sesuai. Jangan pernah menyimpan HTML yang berisi NIM, nama, nilai, atau informasi mahasiswa asli ke repository. Gunakan fixture sintetis yang jelas diberi label sintetis atau HTML yang telah disensor dengan benar.

## 9.5 Status parser

Status:
- `UNVERIFIED_DEFAULT`;
- `VERIFIED`;
- `PROFILE_INVALID`;
- `LAYOUT_CHANGED`;
- `PARSER_ERROR`.

Jika belum verified, tampilkan:

> Parser data Portal belum terverifikasi karena struktur halaman setelah login belum tersedia sebagai sampel yang aman. Anda tetap dapat membuka Portal melalui browser dan menggunakan fitur aplikasi lainnya.

Jika layout berubah, jangan tampilkan data parsial seolah-olah benar. Tampilkan status error dan arahkan pengguna ke browser resmi.

## 9.6 Snapshot akademik

Jika parser sudah terverifikasi:
- simpan snapshot bertanggal;
- pisahkan data mentah yang diperlukan dari model display;
- tampilkan waktu pengambilan;
- beri label data terakhir diperbarui;
- jangan menampilkan snapshot kedaluwarsa tanpa penanda;
- jangan menimpa data valid dengan hasil parse yang tidak lengkap;
- jangan menganggap nilai kosong sebagai nilai nol.

Data akademik bersifat sensitif. Terapkan opsi App Lock, clear data, dan pengecualian backup cloud.

---

# 10. MESIN AKADEMIK

## 10.1 Kalkulator IPS/IPK

Buat kalkulator mandiri yang tidak membutuhkan koneksi Portal.

Bobot nilai default dapat berupa:
- A = 4.00;
- A- = 3.75;
- B+ = 3.50;
- B = 3.00;
- B- = 2.75;
- C+ = 2.50;
- C = 2.00;
- D = 1.00;
- E = 0.00.

Namun skala ini harus dapat dikustom karena kebijakan akademik dapat berbeda. Jangan menyatakan hasil simulasi sebagai IPK resmi.

Rumus IPS:

\[
IPS = \frac{\sum_{i=1}^{n}(SKS_i \times Bobot_i)}{\sum_{i=1}^{n}SKS_i}
\]

IPK kumulatif dihitung dari total mutu dibagi total SKS yang diperhitungkan sesuai aturan institusi. Jelaskan aturan retake:
- nilai terakhir;
- nilai tertinggi;
- atau aturan kustom pengguna.

Fitur:
- tambah/edit/hapus mata kuliah;
- SKS;
- nilai huruf;
- bobot kustom;
- simulasi retake;
- target IPS;
- target IPK;
- skenario semester;
- perbandingan skenario;
- reset dengan konfirmasi.

Validasi:
- SKS harus berada pada rentang masuk akal;
- nilai harus berasal dari skala yang dipilih;
- pembagian dengan nol harus dicegah;
- angka tidak boleh NaN atau infinite;
- pembulatan hanya untuk display, bukan selama akumulasi.

## 10.2 Target estimator

Misalnya pengguna ingin mencapai IPK target setelah sejumlah SKS tersisa, hitung rata-rata bobot minimum yang dibutuhkan. Jika target tidak mungkin dicapai berdasarkan skala maksimum, jelaskan secara matematis dan tampilkan batas tertinggi yang mungkin.

## 10.3 Deteksi bentrok jadwal

Bandingkan:
- hari;
- waktu mulai;
- waktu selesai;
- zona waktu WIB;
- rentang tanggal jika tersedia;
- lokasi/ruang bila ada.

Deteksi interval overlap dengan aturan yang benar. Jadwal tanpa waktu lengkap tidak boleh dianggap bebas bentrok. Tampilkan status data tidak lengkap.

## 10.4 Perubahan nilai

Bandingkan snapshot KHS berdasarkan semester dan kode mata kuliah. Deteksi perubahan nilai, SKS, status, dan mata kuliah baru/hilang. Jangan membuat notifikasi perubahan jika snapshot tidak dapat dibandingkan dengan yakin.

## 10.5 Pengingat kelas

Android:
- WorkManager;
- permission notifikasi Android 13+;
- jadwal ulang setelah reboot melalui mekanisme platform yang sesuai;
- opsi 10, 15, atau 30 menit sebelum kelas;
- menghormati Do Not Disturb sesuai aturan sistem.

- pengingat lokal hanya jika aplikasi berjalan atau mekanisme sistem tersedia secara stabil;
- jangan menjanjikan background notification jika tidak diimplementasikan.

---

# 11. DESIGN SYSTEM DAN PENGALAMAN PENGGUNA

## 11.1 Arah visual

Desain harus bersih, akademik, dewasa, tenang, segar, dan profesional. Hindari tampilan generik yang terasa seperti template AI. Jangan menggunakan neon gradient, glassmorphism berlebihan, blur berat, shadow bertumpuk, kartu dengan radius ekstrem, emoji sebagai ikon utama, atau animasi dekoratif yang tidak membantu.

Identitas warna utama: **Academic Deep Forest Green**, terinspirasi dari karakter institusi tetapi tidak mengklaim sebagai identitas visual resmi kampus.

Token warna awal:

Light:
- primary `#145C3E`;
- primaryContainer `#CBEED9`;
- surface `#F7F9F7`;
- surfaceContainerLowest `#FFFFFF`;
- surfaceContainer `#E9EFEA`;
- onSurface `#181D1A`;
- onSurfaceVariant `#434E47`.

Dark:
- primary `#86D9AF`;
- primaryContainer `#0F4730`;
- surface `#0E1310`;
- surfaceContainer `#19201B`;
- onSurface `#E1E7E3`.

AMOLED:
- background/surface `#000000`;
- surfaceContainer `#111613`.

Semantic:
- success/full PDF/published: hijau yang memenuhi kontras;
- warning/HTTP/restricted: amber;
- error/deleted/conflict: merah;
- jenjang S2/dosen: biru;
- metadata-only: neutral.

Warna semantik tidak boleh menjadi satu-satunya pembeda status; gunakan label dan ikon yang sesuai.

## 11.2 Tema

Dukung:
- System;
- Light;
- Dark;
- AMOLED pada Android jika memungkinkan;
- Dynamic Color Android 12+ sebagai opsi pengguna, bukan default wajib.

## 11.3 Typography dan angka

Gunakan skala tipografi Material 3 yang konsisten. Gunakan `tabular-nums`/font feature `tnum` untuk:
- waktu jadwal;
- SKS;
- IPS/IPK;
- tahun;
- jumlah record;
- progres sinkronisasi;
- ukuran file.

Jangan menggunakan terlalu banyak jenis font. Utamakan keterbacaan bahasa Indonesia dan Inggris.

## 11.4 Spacing, layout, dan komponen

Gunakan sistem spacing konsisten berbasis kelipatan 4 dp. Definisikan komponen reusable:
- PrimaryButton;
- SecondaryButton;
- IconButton;
- SearchField;
- FilterChip;
- StatusBadge;
- SectionHeader;
- EmptyState;
- ErrorState;
- LoadingState;
- SyncProgressCard;
- AcademicSummaryCard;
- RamaRecordCard;
- AttachmentRow;
- AdvisorChip;
- SecureWarningBanner;
- ConfirmationDialog;
- SettingsRow;
- OfflineIndicator.

Komponen harus memiliki state disabled, loading, pressed, focus, dan error jika relevan. Jangan membuat komponen generik dengan terlalu banyak parameter yang membingungkan.

## 11.5 Motion

Gunakan motion secukupnya:
- transisi navigasi halus;
- progress sinkronisasi;
- feedback aksi;
- expand/collapse;
- sheet dan dialog.

Animasi harus dapat dikurangi jika pengguna mengaktifkan reduced motion. Hindari animasi yang menghambat penggunaan atau menguras baterai.

## 11.6 Aksesibilitas

Target WCAG AA untuk kontras teks normal minimal 4.5:1. Pastikan:
- content description;
- semantic labels;
- ukuran target sentuh memadai;
- focus indicator jelas;
- font scaling Android;
- tidak mengandalkan warna saja;
- urutan pembacaan screen reader logis;
- dialog dapat ditutup dengan cara yang konsisten;
- grafik memiliki ringkasan tekstual.

---

# 12. STRUKTUR DAN SPESIFIKASI LAYAR ANDROID

Implementasikan enam grup layar utama dengan navigasi yang jelas.

## 12.1 Onboarding

Tiga tahap:
1. Pengenalan Unimal One dan disclaimer tidak resmi.
2. Penjelasan risiko koneksi Portal HTTP dan privasi.
3. Pilihan sinkronisasi RAMA: Quick Sync 90 hari, Full Sync, atau Nanti saja; Published Only default ON.

Onboarding tidak boleh memaksa login Portal. Sediakan skip. Simpan status onboarding lokal.

## 12.2 Home

Tampilkan:
- nama aplikasi;
- notifikasi;
- tombol sinkronisasi;
- kelas berikutnya jika data jadwal tersedia;
- ringkasan IPK hanya jika berasal dari data resmi yang valid atau diberi label simulasi;
- jumlah arsip RAMA lokal;
- status sinkronisasi terakhir;
- status Portal dan mode parser;
- perubahan nilai jika dapat dibuktikan;
- pintasan layanan kampus;
- navigasi utama.

Jangan tampilkan angka contoh seperti IPK `3.74`, jumlah karya `1.248`, atau nama mata kuliah contoh sebagai data nyata. Preview desain boleh menggunakan placeholder yang diberi label.

## 12.3 Portal

Tab:
- Jadwal;
- KRS;
- KHS;
- Transkrip;
- Mode Web.

Jika parser belum verified, tampilkan status tersebut dan tombol membuka Portal. Jika HTTP digunakan, tampilkan peringatan keamanan. Jangan menampilkan kartu akademik kosong yang seolah-olah data telah berhasil dimuat.

Jika parser verified:
- jadwal per hari;
- deteksi bentrok;
- KRS dan total SKS;
- KHS per semester;
- grafik IPS/IPK;
- transkrip;
- waktu snapshot terakhir.

## 12.4 RAMA

Fitur:
- search field;
- filter status Published default;
- filter jenjang;
- filter prodi;
- filter tahun;
- filter Full PDF/Partial/Metadata Only;
- bookmark;
- sorting;
- pagination;
- jumlah hasil;
- waktu sync terakhir;
- sync sheet.

Kartu hasil:
- jenjang;
- status attachment;
- judul;
- penulis;
- tahun;
- prodi;
- pembimbing;
- bookmark.

Detail karya:
- judul lengkap;
- penanda OCR noisy;
- penulis;
- tahun;
- jenjang;
- kode/nama prodi;
- subjek;
- pembimbing interaktif;
- abstrak;
- lampiran terkelompok;
- status Public/Restricted;
- PDF viewer;
- DOCX open via FileProvider;
- bookmark;
- ekspor RIS/BibTeX/CSV;
- buka halaman sumber asli.

Ketuk nama pembimbing untuk melihat daftar karya yang memiliki pembimbing tersebut dan ringkasan topik berdasarkan metadata yang tersedia. Jangan menyebut ringkasan sebagai analisis AI jika hanya agregasi kata kunci.

## 12.5 Academic Tools

- Kalkulator IPS/IPK;
- What-if simulator;
- Target IPS/IPK estimator;
- Direktori resmi;
- Cache manager;
- ringkasan penyimpanan;
- clear cache dengan proteksi bookmark.

## 12.6 Settings

- tema;
- Dynamic Color;
- bahasa Indonesia/English;
- App Lock biometrik;
- FLAG_SECURE opsional;
- izin Portal HTTP;
- hapus kredensial;
- RAMA rate limit;
- Published Only;
- Wi-Fi only sync;
- pengingat kelas;
- interval pengingat;
- pengaturan cache;
- diagnostik redacted;
- About;
- lisensi dan attribution.

---

# 14. STATE MANAGEMENT, NAVIGASI, DAN ARSITEKTUR UI

## 14.1 Unidirectional data flow

Gunakan pola:
- UI mengirim intent/action;
- ViewModel/presenter memanggil use case;
- use case mengakses repository;
- repository mengakses network/database;
- hasil dipancarkan sebagai StateFlow;
- UI merender state immutable.

Jangan menempatkan query SQL, parsing XML, atau network request langsung di Composable.

## 14.2 State

Setiap layar memiliki state eksplisit:
- Loading;
- Content;
- Empty;
- Error;
- Offline;
- Partial/Unverified bila relevan.

Jangan menggunakan banyak boolean yang dapat menghasilkan kombinasi state mustahil. Gunakan sealed state atau model state yang tervalidasi.

## 14.3 Navigasi

- Android: Navigation Compose atau navigation pattern Android native yang stabil.
- Deep link hanya untuk URL yang diizinkan.
- Back navigation harus konsisten.
- Jangan menyimpan objek besar di route argument; gunakan ID dan repository.

## 14.4 Lifecycle dan concurrency

- Batalkan pekerjaan yang tidak lagi diperlukan.
- Jangan melakukan disk/network di main thread.
- Gunakan dispatcher yang sesuai.
- Terapkan backpressure pada Flow.
- Cegah request ganda dari double tap.
- Gunakan mutex atau transaction boundary pada sync.
- Pastikan state tidak diperbarui dari coroutine yang sudah dibatalkan.

---

# 15. KEAMANAN, PRIVASI, DAN MODEL ANCAMAN

## 15.1 Aset yang dilindungi

- NIM;
- nama dan identitas mahasiswa;
- password Portal;
- cookie;
- CSRF token;
- jadwal;
- KRS;
- KHS;
- transkrip;
- IPK;
- file unduhan;
- bookmark dan preferensi;
- database lokal;
- log diagnostik.

## 15.2 Ancaman

Pertimbangkan:
- penyadapan HTTP;
- TLS downgrade;
- phishing dan host spoofing;
- redirect berbahaya;
- SSRF;
- XML entity expansion;
- XML bomb;
- HTML parser injection;
- SQL injection;
- path traversal;
- malicious attachment;
- data leakage melalui log;
- backup cloud tidak sengaja;
- penyalahgunaan kredensial;
- dependency compromise;
- database corruption;
- kehilangan data akibat sync;
- file ZIP atau dokumen yang dibuat berbahaya.

## 15.3 Mitigasi

- HTTPS-first;
- explicit consent untuk HTTP Portal;
- host allowlist;
- redirect validation;
- no trust-all TLS;
- parameterized SQL;
- bounded parser;
- no external XML entities;
- safe filename;
- file signature validation;
- redacted logging;
- secure credential storage;
- no cloud backup untuk data sensitif;
- local-only storage;
- transactional sync;
- database migration backup;
- dependency pinning;
- license review;
- checksum artefak;
- no telemetry.

## 15.4 Android hardening

Manifest:
- `INTERNET`;
- `ACCESS_NETWORK_STATE`;
- `POST_NOTIFICATIONS` sesuai API;
- `USE_BIOMETRIC` bila dipakai;
- `RECEIVE_BOOT_COMPLETED` hanya jika benar-benar dibutuhkan;
- `WAKE_LOCK` hanya bila dibutuhkan.

Jangan meminta `MANAGE_EXTERNAL_STORAGE`. Gunakan app-specific storage, Storage Access Framework, dan FileProvider.

Atur:
- pemeriksaan dukungan `arm64-v8a` sebelum membuka fitur aplikasi;
- `allowBackup=false`;
- data extraction rules yang mengecualikan database akademik, sesi, dan kredensial;
- network security config dengan cleartext global false;
- cleartext exception hanya untuk `portal.unimal.ac.id` jika pengguna telah mengaktifkan opsi dan platform mengharuskannya;
- `FLAG_SECURE` sebagai opsi pada layar sensitif;
- file provider paths yang sempit.

WebView tidak digunakan sebagai jalur Portal utama. Jika ada komponen WebView khusus untuk kebutuhan unggah yang benar-benar tidak dapat digantikan, evaluasi ulang kebutuhan tersebut; default produk adalah browser eksternal.

## 15.5 Logging

Logger lokal:
- ring buffer terbatas;
- timestamp;
- severity;
- subsystem;
- correlation ID acak;
- redaction sebelum penulisan.

DILARANG mencatat:
- password;
- NIM;
- nama mahasiswa;
- cookie;
- CSRF token;
- Authorization header;
- HTML Portal;
- isi transkrip;
- data KRS/KHS;
- URL dengan query rahasia.

Sediakan export diagnostic bundle yang telah disanitasi dan selalu minta persetujuan sebelum file dibagikan.

---

# 16. PERFORMA, KETAHANAN, DAN PENGGUNAAN SUMBER DAYA

Target adalah sasaran yang harus diukur, bukan klaim:
- FTS search 10.000 record: p95 di bawah 150 ms pada runner lokal yang memadai.
- Parser streaming: memori tidak bertambah sebanding dengan seluruh jumlah halaman.
- Pembatalan sync: berhenti sesegera mungkin, target di bawah 500 ms saat berada pada titik cancellable.
- Startup UI: tampilkan shell awal sebelum pekerjaan jaringan.
- Tidak ada operasi disk/network pada main thread.
- Tidak ada download massal.
- Tidak ada polling Portal.
- Cache dibatasi.
- Hindari refresh Compose yang tidak diperlukan.
- Gunakan pagination/lazy list.
- Thumbnail tidak boleh memuat seluruh PDF.
- Gunakan Android PdfRenderer atau library PDF Android yang memiliki lisensi, pemeliharaan, dan rekam jejak keamanan yang layak.

Sediakan graceful degradation:
- offline;
- storage hampir penuh;
- jaringan timeout;
- database sibuk;
- token kedaluwarsa;
- parser gagal;
- file tidak tersedia;
- permission ditolak.

---

# 17. LOKALISASI DAN FORMAT

Bahasa:
- Bahasa Indonesia default;
- English sebagai pilihan;
- parity string 100%;
- tidak ada teks UI hardcoded di Composable;
- pluralization benar;
- tanggal dan angka diformat sesuai locale.

Waktu:
- zona waktu jadwal kampus: WIB (`Asia/Jakarta`);
- simpan timestamp sinkronisasi dalam UTC;
- tampilkan waktu lokal sesuai preferensi;
- jangan mengasumsikan semua timestamp server memiliki zona waktu yang sama.

Format:
- IPK menggunakan koma/desimal sesuai locale;
- waktu 24 jam;
- tanggal jelas;
- ukuran file dengan unit yang konsisten;
- nilai dan SKS menggunakan tabular numerals.

Terminologi:
- RAMA;
- Program Studi/Prodi;
- Jenjang;
- Pembimbing;
- KRS;
- KHS;
- Transkrip;
- IPS;
- IPK;
- Sinkronisasi;
- Metadata Only;
- Full PDF;
- Partial.

---

# 18. TESTING DAN VALIDASI OTOMATIS — TANPA UJI PERANGKAT FISIK

## 18.1 Prinsip

Pengujian adalah aktivitas rekayasa otomatis di sandbox/workspace. **DILARANG melakukan, meminta, atau menjadikan pengujian perangkat fisik sebagai acceptance gate.** Jangan meminta pengguna memasang atau menjalankan APK pada perangkat fisik untuk membuktikan penyelesaian. Jangan menunda penyelesaian karena tidak ada perangkat fisik.

Pengujian otomatis tetap wajib dilakukan sejauh toolchain tersedia. Jangan mengarang hasil. Catat perintah, exit code, dan ringkasan output.

## 18.2 Piramida pengujian

1. Unit test common domain.
2. Unit test parser OAI/XML.
3. Unit test decoder setSpec.
4. Unit test sanitizer dan attachment classifier.
5. Unit test GPA dan schedule conflict.
6. Database migration and repository tests.
7. Ktor MockEngine network tests.
8. Contract tests untuk OAI-PMH.
9. Portal selector fixture tests.
10. ViewModel/state tests.
11. Compose UI tests jika environment mendukung.
12. Android ARM64 compile/package validation.
13. Static analysis dan dependency/license checks.
14. Manifest, permission, ABI, signing, dan APK inspection.

## 18.3 Fixture

Fixture RAMA harus sintetis atau anonim:
- normal record;
- deleted record tanpa metadata;
- identifier `oai::N`;
- setSpec campuran hex/literal;
- department field;
- 0/1/2 advisor;
- accessRights;
- PDF/DOCX;
- metadata-only;
- status pub/submitted/unpub;
- tanggal parsial;
- OCR noisy title;
- private-use character;
- malformed XML;
- oversized response;
- resumptionToken;
- badResumptionToken.

Fixture Portal harus:
- sintetis;
- tanpa NIM/nama/nilai mahasiswa nyata;
- menutup semua selector yang diklaim verified;
- memiliki variasi layout;
- menguji halaman login, jadwal, KRS, KHS, transkrip;
- menguji perubahan layout dan selector hilang.

## 18.4 Kasus uji wajib

- OAI HTTP 200 dengan elemen error.
- noRecordsMatch diperlakukan sebagai sukses.
- badResumptionToken memulai ulang dari watermark.
- deleted record tidak meninggalkan attachment yang salah.
- watermark tidak maju sebelum transaksi selesai.
- duplicate record tidak membuat duplikasi.
- query FTS menolak SQL injection.
- input XML tidak dapat mengakses external entity.
- ukuran response melebihi batas ditolak.
- redirect ke localhost/private IP ditolak.
- HTTPS gagal tidak otomatis downgrade.
- HTTP Portal memerlukan consent.
- parser unverified tidak menampilkan data akademik.
- parser verified gagal tidak mengembalikan data parsial seolah valid.
- file traversal ditolak.
- file restricted tidak dapat diunduh.
- cache cleaner tidak menghapus bookmark.
- migrasi tidak menghilangkan skenario IPK.
- log redactor menyensor seluruh secret.
- kalkulator menghindari pembagian nol.
- deteksi bentrok menangani interval overlap.
- locale ID/EN memiliki parity.
- navigasi dan state tidak menghasilkan tombol inert.

## 18.5 Validasi build

Jalankan sesuai kemampuan environment:
- `./gradlew projects`;
- `./gradlew clean`;
- `./gradlew ktlintCheck` atau lint yang dipilih;
- `./gradlew detekt`;
- `./gradlew test`;
- task `testDebugUnitTest` atau task unit test Android yang sesuai;
- task `assembleArm64Release` atau task assemble aktual yang menghasilkan APK `arm64-v8a`;

Nama task aktual harus diperiksa dari Gradle, bukan ditebak. Jika task tidak tersedia, jangan mengklaim berhasil. Perbaiki error build sampai seluruh task yang relevan berhasil atau dokumentasikan blocker environment yang spesifik.

## 18.6 Tidak ada pengujian fisik

Bagian ini bersifat final:
- Jangan menguji pada ponsel fisik.
- Jangan menguji pada tablet fisik.
- Jangan menguji pada laptop/PC eksternal.
- Jangan meminta screenshot dari perangkat pengguna.
- Jangan meminta pengguna menginstal APK untuk membuktikan pekerjaan.
- Jangan mencantumkan “physical testing pending” sebagai blocker rilis.
- Jangan menyamarkan keterbatasan tersebut; cukup nyatakan bahwa validasi dilakukan melalui build dan pengujian otomatis di sandbox.

---

# 19. BUILD, PACKAGING, DAN RILIS

## 19.1 Android

Hasilkan APK khusus ABI `arm64-v8a` yang:
- dapat dibangun;
- memiliki applicationId yang konsisten;
- memiliki versionName/versionCode;
- menggunakan release configuration;
- mengaktifkan minification bila stabil;
- tidak menyimpan secret;
- tidak memasukkan data test;
- mendukung 16 KB page size untuk dependency native pihak ketiga;
- memiliki icon, label, splash, dan metadata aplikasi;
- memiliki disclaimer;
- memiliki permission minimum.

Bila signing produksi tidak tersedia, hasilkan build unsigned/debug atau signed lokal untuk validasi dan nyatakan status signing secara jujur. Jangan membuat sertifikat institusi palsu.

## 19.2 Release notes

Tuliskan:
- versi;
- fitur yang tersedia;
- perubahan;
- persyaratan sistem;
- cara menjalankan;
- keterbatasan yang diketahui;
- status parser Portal;
- status signing APK;
- bukti build;
- checksum.

Jangan menyatakan Portal native parser aktif jika selector belum verified. Jangan menyatakan semua data akademik tersedia jika hanya mode browser yang berfungsi.

## 19.3 Versioning

Gunakan SemVer:
- `0.x` selama pengembangan;
- `1.0.0` ketika fitur inti dan acceptance criteria terpenuhi.

Jangan menaikkan versi hanya untuk menutupi build gagal. Version metadata harus konsisten antara Android manifest, Gradle configuration, README, dan release notes.

---

# 20. DOKUMENTASI DAN REPOSITORY HYGIENE

Buat sekurang-kurangnya:
- `README.md`;
- `LICENSE`;
- `NOTICE`;
- `docs/architecture/overview.md`;
- `docs/architecture/data-flow.md`;
- `docs/security/threat-model.md`;
- `docs/security/privacy.md`;
- `docs/data-model/rama-schema.md`;
- `docs/data-model/portal-mapping.md`;
- `docs/user-guide/android.md`;
- `docs/release/release-checklist.md`;
- ADR untuk keputusan besar.

README harus menjelaskan:
- aplikasi tidak resmi;
- fitur;
- arsitektur Android native berbasis Kotlin;
- cara build di workspace lokal;
- cara menghasilkan APK;
- cara menghasilkan APK Android ARM64;
- struktur data lokal;
- keamanan Portal HTTP;
- status parser Portal;
- lisensi;
- keterbatasan.

Jangan membuat file prompt per agen. Jangan membuat AGENTS-CORE.md atau AGENTS-UI.md. Jika lingkungan membutuhkan instruksi agen proyek, buat satu `AGENTS.md` tunggal yang berisi standar proyek terpadu dan tidak membagi pekerjaan ke peran terpisah.

## 20.1 Repository hygiene

- `.gitignore` untuk Gradle, IDE, build output, secrets, local.properties, signing files, database, logs, dan temporary files.
- Jangan commit `local.properties`.
- Jangan commit password, cookie, token, NIM, atau fixture nyata.
- Jangan menambahkan generated binaries ke source kecuali artefak rilis yang memang diminta.
- Jangan mengubah file yang tidak relevan.
- Jangan membuat struktur folder kosong yang tidak digunakan.
- Jangan menyimpan output eksperimen ke source tree.
- Jangan membuat commit remote atau PR.

---

# 21. DEPENDENCY, LISENSI, DAN SUPPLY CHAIN

Untuk setiap dependency:
- nama;
- versi;
- tujuan;
- lisensi;
- status pemeliharaan;
- platform;
- risiko;
- alasan pemilihan.

Target lisensi produk: Apache-2.0 kecuali ada alasan legal yang kuat untuk pilihan lain. Jangan menyalin kode GPL/AGPL atau kode sumber proyek lain tanpa memeriksa kompatibilitas lisensi. Jangan menganggap dependency MIT/Apache otomatis bebas dari seluruh kewajiban notice.

Lakukan:
- dependency insight;
- dependency verification bila memungkinkan;
- vulnerability scan yang tersedia;
- pemeriksaan lisensi;
- pin versi;
- audit transitive dependencies;
- dokumentasi pengecualian.

Jangan menambahkan dependency hanya untuk menghindari implementasi kecil yang aman. Namun jangan menulis parser kriptografi, TLS, database engine, atau format file kompleks sendiri.

---

# 22. QUALITY GATES DAN DEFINITION OF DONE

## 22.1 Gate arsitektur

- Satu proyek terpadu.
- Seluruh kode aplikasi yang ditulis adalah Kotlin.
- Tidak ada Rust atau bridge Rust.
- seluruh domain dan data layer berjalan di aplikasi Android native.
- Tidak ada backend eksternal.
- Tidak ada data sensitif dikirim ke pihak ketiga.
- Tidak ada dependency yang tidak jelas lisensinya.

## 22.2 Gate fungsional

- Onboarding dan disclaimer berfungsi.
- Home menampilkan data nyata atau empty state yang jujur.
- RAMA search offline berfungsi.
- Filter dan bookmark berfungsi.
- Detail record dan attachment berfungsi.
- Ekspor sitasi berfungsi.
- Sinkronisasi dapat pause/resume/cancel.
- Database menyimpan checkpoint dengan aman.
- Portal memiliki HTTPS-first dan HTTP consent.
- Parser Portal tidak mengarang data.
- Kalkulator IPS/IPK berfungsi.
- Deteksi bentrok berfungsi.
- Direktori resmi berfungsi.
- Settings dan cache manager berfungsi.
- seluruh fitur inti tersedia dalam satu aplikasi Android.

## 22.3 Gate keamanan

- Tidak ada secret di source.
- Tidak ada secret di log.
- TLS verification aktif.
- Host allowlist aktif.
- Redirect berbahaya ditolak.
- SQL parameterized.
- XML parser hardened.
- Attachment download dibatasi.
- Portal HTTP diberi peringatan dan consent.
- Backup Android mengecualikan data sensitif.
- Credential storage menggunakan mekanisme platform.
- Tidak ada telemetry.

## 22.4 Gate kualitas

- Tidak ada `TODO`, stub, atau tombol inert di release.
- Tidak ada mock data di release.
- Tidak ada crash yang diketahui pada alur inti berdasarkan automated tests.
- UI memiliki loading/empty/error state.
- Bahasa ID dan EN parity.
- Aksesibilitas dasar dipenuhi.
- Layout Android adaptif.
- Dokumentasi cukup untuk build dan penggunaan.
- APK Android ARM64 tersedia jika toolchain mendukung.
- Checksum artefak dibuat.

## 22.5 Gate bukti

Setiap klaim harus disertai bukti:
- build: perintah dan exit code;
- test: perintah dan jumlah test;
- lint: perintah dan hasil;
- APK: path dan ukuran;
- checksum: nilai SHA-256;
- Portal parser: status verified/unverified dan dasar bukti;
- fitur yang belum dapat diuji: disebutkan secara eksplisit.

Tidak boleh menulis “semua berhasil” jika sebagian task tidak dijalankan.

---

# 23. URUTAN EKSEKUSI ONE-SHOT

Urutan ini adalah panduan dependensi, bukan alasan untuk berhenti pada setiap milestone. Kerjakan seluruhnya dalam satu rangkaian sampai selesai.

## Fase 0 — Inspect dan keputusan teknis
- Inspeksi workspace.
- Inventarisasi file dan toolchain.
- Baca instruksi proyek.
- Tentukan matriks versi Kotlin/Gradle/Compose/JDK.
- Buat ADR arsitektur.
- Siapkan struktur proyek.

## Fase 1 — Foundation
- Gradle wrapper dan version catalog.
- Android source sets.
- model domain;
- error taxonomy;
- dependency injection;
- localization;
- design tokens.

## Fase 2 — Database
- schema;
- migration;
- repository;
- FTS5;
- bookmark;
- sync state;
- cache metadata.

## Fase 3 — Network dan RAMA
- Ktor client;
- TLS/host policy;
- OAI-PMH requests;
- XML streaming parser;
- setSpec decoder;
- sanitizer;
- attachment classifier;
- sync engine;
- downloader;
- citation exporter.

## Fase 4 — Portal dan academic engine
- HTTPS-first;
- consent gate;
- session manager;
- selector profile;
- unverified state;
- parser tests;
- GPA;
- schedule conflict;
- grade diff;
- reminders.

## Fase 5 — Android
- manifest;
- theme;
- navigation;
- onboarding;
- home;
- RAMA;
- Portal;
- academic tools;
- settings;
- PDF/document handling;
- WorkManager;
- secure storage.

## Fase 6 — Integrasi dan hardening
- integrasi semua use case;
- error handling;
- accessibility;
- localization parity;
- security review;
- performance review;
- data migration review;
- anti-placeholder scan.

## Fase 7 — Build, test, dan perbaikan
- jalankan Gradle tasks aktual;
- jalankan test;
- jalankan lint;
- jalankan dependency/license checks;
- perbaiki error;
- ulangi validasi sampai stabil;
- jangan melakukan pengujian perangkat fisik.

## Fase 8 — Rilis lokal
- build APK;
- verifikasi artefak;
- buat checksum;
- release notes;
- dokumentasi;
- laporan akhir.

---

# 24. RECOVERY PLAYBOOK

Jika Gradle build gagal:
1. Ambil error pertama yang relevan, bukan hanya error terakhir.
2. Periksa JDK, Gradle, plugin, Kotlin, dan Compose compatibility.
3. Periksa repository dependency dan network.
4. Perbaiki root cause.
5. Hindari mengubah banyak versi sekaligus.
6. Bersihkan cache hanya jika ada bukti cache corrupt.
7. Ulangi task minimal yang gagal, lalu full validation.

Jika dependency tidak tersedia:
- cari versi stabil lain;
- gunakan repository resmi;
- jangan mengunduh binary tidak jelas;
- jangan mengganti dependency dengan stub;
- dokumentasikan bila benar-benar tidak dapat diselesaikan.

Jika Android SDK tidak tersedia:
- tetap implementasikan seluruh source Android;
- jalankan unit test JVM dan static analysis yang masih dapat dilakukan;
- periksa Gradle configuration dan dependency resolution;
- jangan klaim APK berhasil dibuat;
- siapkan langkah build yang benar dan tandai blocker toolchain secara spesifik.

Jika Portal tidak dapat diakses:
- jangan mengulang request secara agresif;
- pertahankan parser unverified;
- pastikan fallback browser dan warning berfungsi;
- lanjutkan semua fitur lain.

Jika fixture Portal tidak tersedia:
- jangan meminta kredensial;
- jangan membuat selector palsu;
- sediakan format fixture anonim dan dokumentasikan cara memperoleh sampel tanpa membocorkan identitas;
- jangan menunda keseluruhan aplikasi.

Jika ruang disk terbatas:
- hapus hanya build/cache sementara yang aman;
- jangan menghapus source, database pengguna, atau artefak rilis;
- kurangi parallel build bila perlu.

---

# 25. FORMAT LAPORAN AKHIR

Setelah semua pekerjaan selesai, berikan laporan yang jujur dan terstruktur:

## Unimal One — Final Implementation Report

### 1. Ringkasan
Jelaskan hasil akhir, status implementasi, dan batasan paling penting.

### 2. Arsitektur
- Kotlin version;
- Gradle version;
- Android Gradle Plugin version;
- Compose version;
- struktur aplikasi Android native;
- ABI target `arm64-v8a`;
- database;
- network stack.

### 3. Fitur yang selesai
Cantumkan fitur yang benar-benar telah diimplementasikan.

### 4. Fitur yang belum verified
Terutama status Portal selector dan hal lain yang membutuhkan data eksternal.

### 5. Validasi
Untuk setiap build/test/lint:
- perintah;
- status;
- ringkasan output;
- hal yang tidak dapat dijalankan.

### 6. Artefak
Cantumkan path aktual:
- APK Android ARM64;
- checksum;
- release notes.

### 7. Keamanan dan privasi
Ringkas TLS, HTTP Portal consent, credential storage, local-only database, redacted logs, backup policy, dan dependency audit.

### 8. Keterbatasan
Jelaskan apa adanya. Jangan menyembunyikan fitur yang belum dapat diverifikasi.

### 9. Cara menjalankan
Berikan instruksi singkat untuk membangun, memasang, dan memverifikasi APK Android ARM64 berdasarkan hasil aktual.

### 10. Kesimpulan status
Gunakan salah satu:
- **READY** — fitur dan artefak target telah selesai serta validasi yang diperlukan berhasil.
- **READY WITH EXTERNAL LIMITATIONS** — aplikasi dan artefak selesai, tetapi sebagian integrasi eksternal seperti Portal native parser belum dapat diverifikasi.
- **PARTIALLY BLOCKED BY ENVIRONMENT** — pekerjaan source selesai sejauh mungkin, tetapi toolchain lingkungan mencegah artefak tertentu dibuat.
- **NOT READY** — masih ada kegagalan internal yang menghalangi penggunaan.

Jangan menyebut status READY jika build target utama gagal.

---

# 26. PERINTAH EKSEKUSI FINAL

Mulai dengan memeriksa workspace yang tersedia, bukan dengan mengajukan pertanyaan umum atau membuat rencana panjang untuk disetujui. Setelah inspeksi, ambil keputusan teknis yang aman dan langsung implementasikan keseluruhan Unimal One sesuai spesifikasi ini.

Ingat seluruh batasan yang tidak dapat dinegosiasikan:

1. **Satu master prompt, satu agen pelaksana, satu produk Android terpadu.**
2. **100% kode aplikasi yang ditulis dalam Kotlin.**
3. **Tidak ada Rust, Cargo, UniFFI, atau FFI Rust.**
4. **Satu-satunya target adalah Android ARM64 (`arm64-v8a`), menggunakan Kotlin native dan Jetpack Compose Material 3.**
6. **Seluruh penulisan kode, build, test otomatis, debugging, dokumentasi, dan packaging dilakukan di local/sandbox/workspace AI agentik.**
7. **Tidak ada eksekusi remote GitHub, PR, commit remote, push, merge, atau ketergantungan pada GitHub Actions.**
8. **Tidak ada pengujian perangkat fisik dan tidak boleh meminta pengguna melakukannya.**
9. **One-shot: jangan berhenti pada blueprint, skeleton, atau mockup. Selesaikan implementasi dan hasilkan artefak rilis sejauh toolchain memungkinkan.**
10. **Tidak ada data akademik palsu, selector Portal palsu, klaim build palsu, maupun fitur release yang hanya berupa placeholder.**
11. **Keamanan dan privasi mahasiswa lebih penting daripada kenyamanan implementasi.**
12. **Jika ada keterbatasan eksternal, implementasikan fallback yang jujur dan lanjutkan bagian produk lainnya.**

Jangan mengakhiri pekerjaan setelah membaca prompt. Jangan hanya menjelaskan apa yang akan dilakukan. **Laksanakan pekerjaan secara langsung di workspace sampai seluruh hasil yang dapat dicapai di lingkungan tersebut benar-benar selesai.**
