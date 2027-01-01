# LAPORAN AUDIT TOTAL — UNIMAL ONE (ANDROID-RAMA)

### Audit Umum (Kode · Keamanan · Data · Build · Test · Dokumentasi) **+ Audit UI/UX Total 100%**

| Item | Keterangan |
|---|---|
| **Tanggal audit** | 31 Desember 2026 |
| **Repo** | `akunaiku2-ux/ANDROID-RAMA` |
| **Branch** | `arena/86a39b2b-android-rama` |
| **Commit (HEAD)** | `627169b` (base `main` = `627169bf313b0b8175a6b0f5aa7b903a29594ec2`) |
| **Lokasi pengguna saat audit** | Lhokseumawe, Aceh, Indonesia (UTC) |
| **Metode** | Audit statis mendalam atas **seluruh** source tree (baca penuh file inti + pemindaian terprogram atas semua file `.kt`/`.xml`/`.md`/`.toml`/`.kts`), diperiksa dengan bantuan `.agents/skills` di repo. **Sandbox tidak memiliki Java/Android SDK** (`java: command not found`, `ANDROID_HOME` kosong, tidak ada emulator) sehingga **build, unit test, instrumented test, dan uji runtime TalkBack TIDAK dijalankan** dalam audit ini. Semua klaim di laporan ini adalah temuan statis (file:baris dapat diverifikasi langsung di HEAD di atas). Hal-hal yang hanya bisa dibuktikan di perangkat nyata dikumpulkan khusus di **Lampiran 4** sebagai checklist verifikasi runtime — jangan dianggap sudah terbukti lolos. |
| **Status file ini** | Laporan perbaikan bersama. Setiap temuan diberi **ID stabil** (`A-xx` = audit umum, `U-xx` = audit UI/UX, `R-xx` = rekomendasi gabungan terurut) agar bisa dirujuk dalam diskusi/PR berikutnya, misalnya “kerjakan U-03 lalu R-07”. |
| **Checklist perbaikan** | [`CHECKLIST-PERBAIKAN-TOTAL.md`](CHECKLIST-PERBAIKAN-TOTAL.md) — penanda progres resmi per ID (A/U/R), dicentang hanya setelah lolos GitHub Actions. |
| **Aturan repo yang dihormati** | Header lisensi Apache-2.0 `Copyright 2027 Sikik AAAA x CPPxCBBxADB` + catatan dev santai pada `.kt/.java/.xml` di `app/src/` dan 3 file `*.gradle.kts` (`AGENTS.md`) — terverifikasi **100% patuh** (0 file hilang header). Data sintetis hanya di `app/src/main/assets/samples/` total ≤1 MB, berlabel, terisolasi — terverifikasi patuh. Laporan ini sendiri berada di `docs/audit/` dan **tidak** mengubah kode produksi mana pun. |

---

## Cara membaca laporan ini

1. **Mulai dari Ringkasan Eksekutif**, lalu **Bagian C (Daftar Perbaikan Terurut R-01 → R-…)**: itulah urutan kerja yang paling berharga, bukan urutan bab.
2. **Bagian A** adalah hasil audit pertama (umum). **Bagian B** adalah audit UI/UX total yang diminta menyusul. Keduanya **sudah digabung** di Bagian C/D — tidak perlu membaca A lalu B secara berurutan untuk mulai memperbaiki.
3. **Severity**: `P0/Kritis` = bisa hilang data, bocor kredensial, atau crash di tangan pengguna · `P1/Tinggi` = fitur inti rusak/salah di jalur nyata · `P2/Sedang` = UX/a11y/perf terasa berat, workaround ada · `P3/Rendah` = poles, konsistensi, DX.
4. **File:baris** mengacu pada HEAD `627169b`. Jika file sudah berubah sejak laporan ini ditulis, cari nama fungsi/komponennya — ID temuan tetap berlaku selama perilakunya sama.
5. Frasa **“terverifikasi statis”** berarti bukti ada di kode. Frasa **“perlu uji runtime”** berarti sangat mungkin benar tetapi hanya perangkat/emulator yang bisa membuktikan (ukuran piksel akhir, perilaku TalkBack aktual, jank GPU, keyboard di OEM tertentu). Laporan ini sengaja memisahkan keduanya agar tidak ada klaim berlebihan.

---

## Ringkasan Eksekutif

**Vonis singkat: fondasi keamanan/data dan mesin hitungnya kuat di atas rata-rata proyek mahasiswa, tetapi (1) rantai rilis belum aman untuk dibagikan sebagai APK, (2) satu jalur sinkronisasi RAMA diam-diam merusak tautan unduhan pengguna, (3) lapisan UI/UX — yang paling sering disentuh pengguna — adalah lapisan yang paling rapuh: state formulir hilang saat rotasi/pindah tab, keyboard menutupi isian di hampir semua alat, bahasa Inggris hanya bekerja di separuh layar, dan aksesibilitas TalkBack belum digarap sama sekali (0 `semantics`, 0 heading, Canvas tanpa alternatif teks).**

### Penilaian per dimensi (kualitatif, berbasis bukti statis di laporan)

| Dimensi | Nilai | Kalimat bukti terpenting |
|---|---|---|
| Keamanan jaringan jalur utama | **Baik** | `HttpClientFactory` memvalidasi redirect per-hop, anti-downgrade, batas body — tetapi **dibypass 6 klien sampingan** (A-03). |
| Kriptografi vault | **Baik di primitif, rapuh di penanganan gagal** | AES-256-GCM Keystore benar (IV acak), tetapi gagal dekripsi = senyap = “kosong” lalu tertimpa kunci baru (A-05). |
| Integritas data RAMA | **Kurang** | Resync menghapus `localPath` lampiran (A-06); restart token salah alamat (A-06). File di disk jadi yatim. |
| Build & rilis | **Belum siap rilis** | `isMinifyEnabled=false` (A-01), signing fallback berbahaya + tidak ter-`.gitignore` (A-01), tidak ada CI (A-02). |
| Arsitektur (non-UI) | **Cukup, terpusat berlebih** | Satu `UnimalViewModel` 1.389 baris menguasai semua layar (A-09); engine murni justru rapi dan teruji nilai eksternal. |
| Mesin statistik/akademik | **Sangat baik** | OLS/Welch/ICC/Krippendorff + kalender akademik (retake, konflik half-open) diuji terhadap nilai referensi (A-11). |
| **UI visual / design language** | **Berkepribadian, belum konsisten** | “Quiet Swiss” khas dan disengaja (U-16…U-21), tetapi token tema/palet/shape/ikon setengah dipakai, setengahnya didekorasi mati (U-20, U-21). |
| **UX alur inti** | **Kurang** | Formulir panjang tanpa `imePadding`/fokus/keyboard-action (U-03), hapus tanpa konfirmasi/undo di banyak tempat (U-06), error mentah ke snackbar (U-07). |
| **Aksesibilitas (TalkBack)** | **Belum digarap** | 0 `Modifier.semantics`, 0 heading, 0 live-region, kontrol kustom tanpa `Role`/selected (U-09…U-13). Kontras teks mayoritas lolos AA, hairline & status warna-saja tidak (U-10, U-11). |
| **Bahasa (i18n)** | **Paritas resource sempurna, implementasi separuh** | `strings.xml` ID=EN=419 (0 mismatch), tetapi ±397 `Text("literal")` + hanya 16 dari 32 file fitur yang memakai `stringResource` sama sekali (U-14). Mode EN = campur Indonesia. |
| **Adaptif (layar besar/lipat/rotasi)** | **Dasar ada, timpang** | Rail ≥600dp + two-pane ≥840dp hanya RAMA & Tools; lebar konten 520/640/680/760dp tidak konsisten; rotasi menghancurkan state (U-01, U-15). |
| Test otomatis | **Engine kuat, UI/lapisan atas kosong** | 116 `@Test` JVM; 57/99 file produksi tak tersentuh test sama sekali; `androidTest` hanya template (A-11). 187 `testTag` UI terpasang tetapi **tidak ada satu pun test UI yang memakainya** (U-22). |
| Dokumentasi & skills | **Drift** | `docs/` 8 file stub ±88 baris dengan klaim yang dibantah kode; `.agents/skills` tertukar isi & ±84/96 tautan references hilang (A-12). |

### Lima hal yang harus dibereskan sebelum APK dibagikan lebih luas

1. **Rilis**: nyalakan R8, kunci signing, `.gitignore` file kunci, tambah CI minimal (A-01, A-02 → **R-01**).
2. **RAMA**: perbaiki bug `localPath` + restart `badResumptionToken` (A-06 → **R-03**), karena ini merusak data pengguna secara senyap setiap resync.
3. **App Lock jujur**: fail-open saat biometrik tak tersedia membuat saklar “kunci aplikasi” memberi rasa aman palsu (A-04 → **R-04**).
4. **Satu HTTP client**: tutup 6 bypass + key-via-query (A-03 → **R-02**), atau klaim di docs/dokumen harus diturunkan.
5. **State formulir tidak boleh hilang**: rotasi layar saja saat mengisi 14 field Sample Size / data Stats / draf AI sudah menghapus kerja pengguna (U-01 → **R-05**). Ini keluhan pengguna #1 yang paling mudah direproduksi siapa pun.

---

## Peta Cakupan Audit 100% (bukti “bukan parsial”)

### Seluruh repo

| Populasi | Jumlah terverifikasi |
|---|---|
| File tracked (non-`.git`) | 273 file, 75.357 baris |
| File Kotlin produksi | 99 file, 45.694 baris |
| File Kotlin UI (fitur + design + navigation + `MainActivity` + theme template + `MathLatexRenderer`) | **42 file, 25.387 baris** (Lampiran 1) |
| `@Composable` di repo | 143 definisi — **semuanya diinventaris** (Lampiran 1) |
| Rute navigasi | 7 rute: `HOME, RAMA, RAMA_DETAIL, PORTAL, TOOLS, AI_ASSISTANT, SETTINGS` (`navigation/UnimalOneApp.kt:111`) — semuanya dibaca perilakunya |
| Alat di Tab “Alat” | **22 entri** `StudentTool` (JOURNALS … CACHE, `AcademicToolsScreen.kt:146`) — semuanya dipetakan ke view-nya di Bagian B3.12 |
| Test | 20 file JVM (3.245 baris) + 1 file `androidTest` template; 116 anotasi `@Test` |
| Resources bahasa | `values/strings.xml` 419 string = `values-en/strings.xml` 419 string, **0 selisih nama, 0 mismatch format** |
| Skills agen | 15 folder di `.agents/skills/` — semuanya diperiksa frontmatter + isi + tautan references |

### Cara UI diinventaris (agar “100%” dapat diaudit ulang)

Setiap file UI di Bagian B disebut dengan: jumlah baris, jumlah `@Composable`, pola state (`remember` vs `rememberSaveable`), pola scroll (`LazyColumn/LazyRow/verticalScroll/horizontalScroll`), jumlah `TextField` vs `KeyboardOptions`, ada/tidaknya `imePadding`/fokus/`testTag`, ada/tidaknya loading/empty/error, dan penggunaan `stringResource` vs literal. Tabel mentahnya ada di **Lampiran 1–3**. File terbesar: `StudentToolsViews.kt` 1.610, `UnimalViewModel.kt` 1.389, `RamaScreens.kt` 1.212, `PdfViewerDialog.kt` 1.134, `AiAssistantScreen.kt` 1.107, `AcademicToolsScreen.kt` 1.108, `design/Components.kt` 1.100.

### Di luar cakupan (dinyatakan jujur)

Tidak ada perangkat/emulator, tidak ada build APK, tidak ada profil startup terukur, tidak ada walkthrough TalkBack, tidak ada pengujian keyboard OEM, tidak ada screenshot test. **Lampiran 4** adalah daftar persis hal-hal itu. Audit ini juga tidak menilai kebenaran nilai statistik di luar yang sudah diuji test yang ada, tidak menilai server RAMA/Portal pihak ketiga, dan tidak menilai kepatuhan Play Store di luar artefak yang terlihat di repo.

---

# BAGIAN A — AUDIT UMUM (hasil audit pertama, lengkap)

> Bagian ini memuat seluruh hasil audit pertama atas bug, kesalahan, risky code, missing tests, dokumentasi, dan DX — diringkas ulang dengan ID stabil agar dapat ditindaklanjuti bersama. Bukti file:baris di bawah adalah posisi HEAD `627169b` saat audit dilakukan.

## A1. Build & rilis (P0)

### A-01 · Rilis tanpa pengecilan kode + signing rapuh — `P0`
- `app/build.gradle.kts:53` `release { isMinifyEnabled = false }` → `app/proguard-rules.pro` **mati total** (tidak pernah diterapkan). APK rilis membawa seluruh kode + `material-icons-extended` penuh untuk ±99 ikon (A-08).
- Signing: fallback ke `my-upload-key.jks` dari env; `debugConfig` menunjuk `debug.keystore` yang **tidak ada di repo**. `keystore.properties` dibaca tanpa jaminan ada.
- **`.gitignore` tidak men-ignore** hal-hal berikut (terverifikasi `git check-ignore` kosong): `app/google-services.json`, `*.jks` (termasuk `my-upload-key.jks`), `keystore.properties`. Sebaliknya `.env`, `local.properties`, `debug.keystore` sudah ter-ignore. Sekali commit tidak sengaja, kunci upload ikut ter-push.
- Firebase: plugin `googleServices { missingGoogleServicesStrategy = WARN }` (`app/build.gradle.kts:91`) → tanpa `google-services.json`, AI/Firebase **gagal diam-diam** (passthrough), bukan gagal jelas di build.
- `namespace = "com.example"` (`app/build.gradle.kts:19`) vs `applicationId = "com.aistudio.unimalone.kxrqvn"` (:23), `MainActivity` di `com/example/` — identitas template masih menempel (juga U-20).
- Versi `versionCode=2 / versionName=1.1.0` vs `dist/release-notes/v1.0.0.md` yang mengklaim APK/checksum/“19 test lolos” — artefaknya **tidak ada** di `dist/` (hanya file release-notes). Klaim test lolos dari release notes lama **tidak terverifikasi ulang** dalam audit ini (tidak ada SDK).
- `gradlew.bat` tidak ada → contributor Windows tanpa wrapper lengkap.
- MOSHI+KSP dan logging-interceptor terpasang tetapi **0 pemakaian** di kode (dependensi mati menambah permukaan build).

### A-02 · Tidak ada CI, lint, formatter — `P1`
- Tidak ada direktori `.github/` sama sekali (tidak ada GitHub Actions), tidak ada `.editorconfig`, tidak ada detekt/ktlint/Android Lint kustom. Akibatnya: tidak ada yang menjalankan 116 unit test secara otomatis, tidak ada gerbang format header lisensi, tidak ada cek `strings.xml` ID/EN.
- Tidak ada baseline profile / macrobenchmark (juga U-24).

## A2. Keamanan jaringan & HTTP (P0)

### A-03 · Satu HTTP client yang baik, enam bypass yang membatalkannya — `P0`
Jalur utama sangat baik — `network/HttpClientFactory.kt` melakukan:
- redirect **manual tervalidasi tiap hop** (anti open-redirect ke host privat),
- anti-downgrade HTTPS→HTTP,
- batas redirect + batas body via `readBoundedBytes`,
- cookie jar per-domain,
- `security/UrlSecurityValidator.kt` memblokir loopback/link-local/metadata/`*.local`, port hanya 80/443.

Tetapi 6 klien sampingan mem-bypass **semuanya** dengan `OkHttpClient.Builder()` sendiri + `followRedirects(true)` + body tak terbatas:

| Bypass | Lokasi builder | Body tak terbatas |
|---|---|---|
| `tools/MultiSourceJournalClient.kt` | :121 (`followRedirects(true)` :124) | `readBytes()` ±:1025; `api_key` via query :291, :659, :676, :832 |
| `tools/PublicResearchClient.kt` | :172 (`followRedirects(true)` :176) | — |
| `tools/OpenDataExtendedClient.kt` | :94 (`followRedirects(true)` :97) | ±:298 |
| `tools/RssFeedClient.kt` | :59 (`followRedirects(true)` :62) | `.body.string()` :84 |
| `tools/BibliometricsEngine.kt` | :95 | ±:508 |
| `tools/DataDoctorEngine.kt` | :75 | ±:266 |

- Konsekuensi: redirect ke alamat privat/metadata (SSRF klien), downgrade, OOM dari respons raksasa, dan **API key BYOK dikirim sebagai query `api_key=`** → bocor ke log, cache, dan header `Location` saat redirect. `security/LogRedactor.kt:18` regexnya **tidak menangkap** `?api_key=` sehingga redaksi diagnostik ikut membocorkannya.
- Klaim di `docs/architecture/overview.md` + ADR-0001 (“OkHttp single HTTP policy / single HTTP client / host allowlist”) **salah terhadap kode** — drift dokumentasi (A-12).
- Cleartext global `false` kecuali pengecualian `portal.unimal.ac.id` di OS `network_security_config.xml` — consent hanya ditegakkan di interceptor aplikasi, bukan di kebijakan OS untuk semua jalur (termasuk 6 bypass di atas bila mereka memanggil host itu).
- `UrlSecurityValidator`: host lolos juga via `endsWith(".unimal.ac.id")` — **semua subdomain** Unimal lolos, bukan hanya host yang dimaksud.
- `allowPortalHttpCache` dibaca async → ada jendela nilai basi (keputusan consent bisa memakai cache lama).
- `clearPortalSession()` = `clearAll() + evictAll()` → mengganti akun Portal ikut membunuh sesi RAMA (dan sebaliknya tidak terisolasi).

### A-04 · App Lock fail-open (juga U-05) — `P0`
- `com/example/MainActivity.kt:71-90` `promptBiometricUnlock`: jika `canAuthenticate != BIOMETRIC_SUCCESS` langsung `onUnlocked()` (**fail-open**). Callback-only, tanpa `CryptoObject`; vault tidak memakai `setUserAuthenticationRequired`. Artinya App Lock adalah **gerbang UI, bukan proteksi kripto**: data vault tetap terdekripsi oleh kode lain, dan perangkat tanpa biometrik terdaftar justru terbuka otomatis.
- UX pendampingnya di U-05: tidak ada pesan kegagalan/coba-lagi, tidak ada fallback PIN.

### A-05 · Vault: primitif benar, gagal-dekripsi senyap dan merusak — `P0`
Yang sudah benar (jangan dirusak): 3 vault (`SecureCredentialStore`, `ApiKeyVault`, `ParticipantCrypto`) memakai AES-256-GCM Android Keystore, IV acak, tanpa kunci hardcoded; seluruh DAO parameterized; FTS di-sanitize.
Cacatnya:
- Semua jalur gagal dekripsi → catch senyap **return kosong/null**, identik tampilan dengan “vault memang kosong”.
- `upsertAccount` berikutnya **menimpa** data lama; `getOrCreateSecretKey()` **membuat kunci baru** → kehilangan data lama **permanen** tanpa peringatan.
- `ParticipantCrypto.encrypt` gagal → return `""` (tersimpan sebagai nilai kosong yang tampak valid).
- Clipboard password: flag `EXTRA_IS_SENSITIVE` hanya API 33+ (`feature/UnimalViewModel.kt:365-374`), tanpa TTL; username disalin plaintext.

### A-06 · Sinkronisasi RAMA: dua bug data konkret — `P0`
1. **`localPath` hilang setiap resync.** `rama/OaiXmlParser.kt` tidak pernah mengisi `localPath`; `rama/RamaRepository.kt:580,646` `persistPageTransactional` melakukan delete+reinsert attachment dari hasil parser → `localPath=null`. Akibat: setiap sinkron ulang, tautan “sudah terunduh” lenyap di UI. File fisik di disk menjadi **yatim** (tidak terhubung), sementara `DownloadedFileEntity` berbasis URL tetap ada → hitungan cache dan daftar unduhan tidak sinkron, dan pengguna mengunduh ulang file yang sama.
2. **Restart `badResumptionToken` salah alamat.** `RamaRepository.kt:374` menghitung `fromDatestamp` **sekali sebelum loop**; saat token kedaluwarsa dan harus restart, restart tetap memakai `from` yang sama (atau tanpa `from` yang benar) → aplikasi melakukan **full re-list** (boros kuota/waktu, terlihat seperti mulai dari nol) alih-alih melanjutkan dari checkpoint. Lihat juga :374–730.
3. `datestampUtc` adalah string mentah yang dibandingkan **leksikografis** (`OaiXmlParser.kt:415-510`, `Entities.kt:25-190`) — aman hanya jika semua format UTC persis seragam; satu format menyimpang = urutan checkpoint salah.
4. `DownloadedFileEntity` tanpa FK → bisa yatim saat record terhapus.
5. Pencarian offline: hidrasi N+1 (`hydrate()` 4 query/record) + paginasi di memori (`search` :253-267) — lambat di basis data besar (juga U-24).
6. `RamaWebIndexClient`: batas 4 MiB baik, tetapi parsing regex rapuh dan `pageSize = Int.MAX_VALUE/2` berbahaya.

### A-07 · AI & PII (P1)
- Guard `containsBlockedPii` hanya memeriksa **prompt teks** (`UnimalViewModel.kt:1040`). Teks lampiran dari `ai/FileTextExtractor.kt` (DOCX s.d. 40 ribu karakter, PDF s.d. 18 MiB) dan snippet tool (≤3500 karakter) **lolos tanpa pemeriksaan**.
- `ai/AiHistoryRepository.saveTurn` menyimpan `modelText` **termasuk snippet sumber** ke Room plaintext tanpa retensi/pembersihan berkala.
- `LogRedactor` mudah dibypass NIM/nomor berformat manusiawi (“12 34 …”).
- Rantai timeout AI 25/35/55/45 dtk dan `TRANSIENT_PHRASES` memuat `not found`/`invalid argument` → error **permanen** dicoba ulang ±135 detik (UX: spinner sangat lama untuk kesalahan yang pasti).
- Halaman U-08 di Bagian B merinci sisi UI-nya (penyaringan hanya di prompt, sumber di bottom-sheet tidak bisa diklik, dst).

### A-08 · Parsing file & ekspor (P1)
- **XLSX zip-bomb**: `tools/StatisticsStudioEngine.kt:140,144` membaca tiap entry ZIP dengan `readText()` tanpa cap ukuran/dekompresi.
- File picker tak terbatas di `StatisticsStudioView.kt:139 readText()`, `ResearchMapsView.kt:176`, `MobileThesisUtilsView.kt:193` — berbanding pola aman bounded 256 KB yang sudah ada dan benar di `feature/PortalScreen.kt:144-200` (`MAX_TOML_IMPORT_BYTES = 262_144`). Ketimpangan pola ini juga masalah UX (freeze tanpa progres, U-18).
- XXE: risiko rendah karena parser OAI memakai `XmlPullParser` yang diperkeras (depth ≤32, DTD mati, cap teks — **pertahankan**); parser non-OAI tidak diperkeras setara.
- Ekspor: escaping SVG/HTML/BibTeX baik. CSV kutipan peserta di `QualMixedExtensions.csvEsc:463` tanpa mitigasi **formula-injection** (`=`, `+`, `-`, `@` di awal sel); `StudentToolsViews.buildCsv:1029` tanpa escaping sama sekali (risiko rendah karena isinya numerik/API, tetapi tetap pola yang salah untuk ditiru).

## A3. Data, startup, dan arsitektur (P1)

### A-09 · God-object ViewModel + DI manual tanpa ADR — `P1`
- `feature/UnimalViewModel.kt` **1.389 baris, 83 fungsi**, `container.` 104×, cast `Application`. Semua layar menempel padanya (`navigation/UnimalOneApp.kt` mengoleksi **37 flow** di root dan meneruskan puluhan callback satu per satu — lihat Bagian B2). Tidak bisa di-unit-test tanpa `Application` asli; tidak ada `SavedStateHandle` (0) sehingga process-death menghilangkan detail RAMA (U-02).
- DI dilakukan manual lewat `app/AppContainer.kt` tanpa modul/ADR; dua ViewModel nyata: `UnimalViewModel` (root, dibuat manual via `ViewModelProvider` di `MainActivity`) dan `ResearchToolsViewModel` (factory manual di `AcademicToolsScreen`). 0× `viewModel()` Compose, 0× `hiltViewModel()`.
- `catch Exception|Throwable` berjumlah **110**, hanya 3 yang menangani `CancellationException` dengan benar → pembatalan coroutine sering tertelan sebagai “error” palsu. `e.message` mentah diteruskan ke UI di banyak layar (log/URL dapat membocorkan `api_key` — lihat juga U-07).
- `grep TODO|FIXME|HACK|XXX` = nihil (bagus), tetapi `Log./println` masih 7 titik.

### A-10 · Database & startup (P1)
- Room v3, `exportSchema=false`, 24 entitas, WAL, migrasi manual `1_2` + `2_3` ±240 baris SQL. Test migrasi hanya `2_3` dengan skema v2 **buatan** (`UnimalDatabaseV3MigrationTest.kt:41-64`) → jalur upgrade pengguna nyata (v1→v3 dengan data asli) **tidak ter-cover**.
- Startup: `AppContainer.kt:45` + `UnimalDatabase.kt:490 initFtsIfNeeded()` membuka `writableDatabase` **sinkron di `Application.onCreate`**; initializer `UnimalViewModel.kt:116-119,151` mendekripsi vault (`listAccounts()`) + membaca aset di main thread; `SettingsRepository.kt:50` `.data.map` tanpa `.catch` → DataStore korup = crash-loop. `MainActivity.kt:63-65 reportFullyDrawn()` di-post terlalu dini (metrik startup bohong). Detail UX di U-23/U-24.
- `DiagnosticLogger` melakukan query trim di **setiap** log (write amplification); riwayat AI tidak pernah di-trim.
- `ClassReminderWorker` tanpa try/catch di `doWork`, polling 15 menit + Doze dapat melewatkan reminder, hanya `first()` yang dinotifikasi.

## A4. Testing, dokumentasi, skills, DX (P1–P3)

### A-11 · Test: engine kuat, lapisan atas kosong — `P1`
- 116 `@Test` JVM bagus untuk engine murni (statistik dengan nilai referensi eksternal, parser, redaktor/SSRF dasar, kalender akademik).
- **57 dari 99 file produksi tidak disebut sama sekali di test.** Yang kritis nol sentuhan: `UnimalViewModel`, `RamaRepository`, ketiga vault, `HttpClientFactory`, `SettingsRepository`, worker, `ResearchAiService`, **dan semua UI**.
- `androidTest` hanya `ExampleInstrumentedTest` template (31 baris, assert package). Dependensi `ui-test-junit4` ada tetapi tak dipakai; tidak ada MockWebServer/Turbine/MockK. 2 file test masih `runBlocking`.
- 187 `testTag` terpasang rapi di UI produksi (terbaik di kelasnya untuk proyek ini) — tetapi **nol** test yang memakainya (U-22).

### A-12 · Dokumentasi & `.agents/skills` drift — `P2`
- `docs/` = 8 file stub 6–13 baris (total ±88 baris): adr, architecture, data-model, release, security, user-guide. Beberapa klaimnya dibantah kode (single HTTP client A-03; adaptive `NavigationBar/NavigationRail` — kode memakai nav kustom, U-17; checklist rilis `v1.0.0` mencentang hal yang artefaknya tidak ada).
- `README.md:14` mengklaim “Material 3 (Academic Deep Forest Green, adaptive NavigationBar/NavigationRail)” — kode memakai nav kustom dan palet bisa diganti 8 warna + dynamic color (U-16/U-17).
- `.agents/skills/` (15 folder): folder `architecture` ↔ `security-audit` **isinya tertukar** (folder `security-audit` memuat standar arsitektur Clean/Hilt); 6 skill antislop `name:`-nya **terotasi** (mis. folder `antislop-copywriting` berisi skill `antislop-ui`, folder `antislop-human` berisi `antislop-pixel`). ±84 dari 96 tautan `references/*.md` hilang (hanya `android-compose-design` lengkap 3/3). Agen yang memuat skill berdasarkan nama folder dapat menerima arahan yang salah total.
- Duplikasi: `public/assets/aistudio/` memuat 35 file duplikat byte-identical (736 KB) dari `.agents/skills`; `DESIGN.md` ada di 3 tempat; `metadata.json` hasil generator ter-commit. `better-icons/SKILL.md` memuat instruksi `npm install -g`/`npx` di repo Android.
- Yang patut dipertahankan: `README`/`AGENTS` (konvensi header + data sintetis) jelas dan **dipatuhi kode**; `docs/security/privacy.md` + threat-model singkat tetapi jujur soal tidak ada backend/telemetri.

---
---

# BAGIAN B — AUDIT UI/UX TOTAL 100%

> Ruang lingkup: **42 file UI / 25.387 baris / 143 composable** (Lampiran 1), 7 rute, 22 alat, semua dialog/sheet, semua formulir, semua Canvas/gesture, tema-tipografi-warna-bentuk-ikon-motion-bahasa. Standar rujukan: Material Design 3 (token & komponen resmi), WCAG 2.2 AA (kontras 4.5:1 teks normal, 3:1 teks besar/grafis penting, target sentuh ≥48dp (patokan proyek; kami tidak memakai tingkatan 24dp/44dp yang lebih kecil)), dan `DESIGN.md` repo sendiri (“Quiet Swiss Campus Utility”) — temuan selalu menyebut standar mana yang dilanggar: **(M3)**, **(WCAG)**, atau **(DESIGN.md repo)**.

## B1. Fondasi visual: tema, warna, tipografi, bentuk, ikon, motion

### U-16 · Palet 8 warna setengah diterapkan; token primer dipilih-memberat — `P2` · (DESIGN.md/M3)
File: `design/UnimalTheme.kt` (817 baris, 341 literal `Color(0x…)`).
- Ada **8 palet** (`EMERALD, OCEAN, INDIGO, CRIMSON, AMBER, SAGE, PLUM, SLATE` — `domain/DomainModels.kt:299`) × mode `SYSTEM/LIGHT/DARK/AMOLED` × dynamic color. Niatnya kaya, tetapi `buildLightScheme()` **selalu** memakai `primary = QuietLightInk`, `tertiary = Color(0xFF9A6700)` hardcoded; `buildDarkScheme()` sama (`primary = QuietDarkInk`, tertiary `0xFFFBBF24`). Token-token `lightPrimary/darkPrimary/…Container` untuk OCEAN/INDIGO/CRIMSON/AMBER/SAGE/PLUM didefinisikan lengkap lalu **tidak dipakai** untuk primary. Yang benar-benar berganti saat palet diganti hanyalah `secondary` + rona permukaan. Pengguna memilih “Samudra” lalu tombol utama tetap hitam — seperti janjinya sendiri di strip Pratinjau Settings (kotak *Primary* selalu tinta hitam di semua palet).
- Semantic colors (`success/warning/infoBlue`) **selalu emerald/kuning** tanpa peduli palet: palet PLUM + sukses emerald + aksen domain oranye (U-21) = tiga hue bersaing dalam satu layar alat.
- Dynamic color: `dynamicBase.copy(...)` hanya menimpa permukaan untuk AMOLED; pasangan primary/onPrimary/error dari wallpaper **tidak divalidasi kontrasnya** oleh kode — wallpaper terang bisa menghasilkan indicator/progress nyaris tak terbaca di atas kanvas Quiet. Tidak ada uji kontras otomatis untuk 8 palet × 4 mode × dynamic (32+ kombinasi) — lihat R-10.
- Warna jendela awal (`res/values/colors.xml`: `#145C3E`, `#F7F9F7`) tidak sama dengan kanvas Compose (`#0B6E4F`, `#FFFFFF`/#000000) → **kedipan warna terang** saat cold-start mode gelap/AMOLED (U-23).
- Positifnya: pasangan teks utama terverifikasi lolos AA dengan margin (perhitungan di U-10) dan komentar rasio di kode jujur. Masalahnya adalah **konsistensi & validasi**, bukan pilihan warna dasarnya.

### U-17 · Tipografi adaptif berdasarkan lebar saja; override `.sp` liar di layar — `P2` · (M3/WCAG)
File: `design/UnimalTheme.kt` `buildAdaptiveTypography(screenWidthDp)` + override tersebar.
- Skala hanya dibedakan `<360dp` / standar / `≥600dp` (lebar). Tidak ada penyesuaian tinggi/jendela-lipat. `bodyLarge` 14–15sp (di bawah default M3 16sp) terasa padat untuk abstrak skripsi; abstrak RAMA justru dioverride tetap `15.5sp/25sp` dan judul Lora tetap `32sp` di semua lebar (`RamaScreens.kt` RamaDetail) — override membatalkan adaptivitas di layar baca utama.
- **76 literal `.sp` di 7 file** (grafik 10sp untuk label sumbu, Pomodoro 42sp, heading AI 16/14.5/15sp, tabel AI 13/11sp, `TabularNumericStyle` dsb) mem-bypass skala tema. Label sumbu Canvas 10sp berada di bawah ambang baca nyaman dan tidak membesar bersama skala tema (tetap 10sp × fontScale sistem lewat density — di layar kecil tetap terbaca sebagai teks mikro).
- `fontFeatureSettings = "tnum"` (tabular) dipakai baik untuk GPA/angka (kredit). Tetapi banyak angka lain (skor, tanggal `take(10)`, persen) tidak memakai `merge(TabularNumericStyle)` sehingga lebar digit “berlari” saat nilai berubah (mis. tile Beranda tidak, sebagian daftar statistik iya — inkonsisten).
- `ClampedChromeDensity` (fontScale di-clamp 0.85–1.30) hanya membungkus nav bar/rail, `SwissSegmentedControl`, `MinimalFilterPill`, `AiToolChip`, `VerifiedBadge`. Akibatnya pengguna font besar (1.3×+) mendapat kontrol yang **sengaja tidak membesar** lalu terpotong `maxLines=1 + Ellipsis` (nav label, pill, judul alat). Keputusan ini masuk akal untuk chrome sempit, tetapi tidak didokumentasikan di UI dan tidak konsisten: `ToolScaffold` header (judul dua baris) tidak di-clamp, `SwissSegmented` di-clamp — dua kontrol sejenis, dua perilaku font berbeda dalam satu layar.

### U-18 · Radius & elevasi liar; permukaan nyaris tak terlihat di luar ruangan — `P2/P3` · (DESIGN.md/M3)
- `RoundedCornerShape(` muncul **452 kali di 34 file** dengan radius 6/8/9/10/12/14/16/20/24/28dp. Token `UnimalShapes` (6/8/10/12/20) ada tetapi jarang dirujuk (`MaterialTheme.shapes.*` hanya sesekali di dialog/tombol). Radius campuran dengan jejak jelas: dialog 20/22/24dp, sheet 20/28dp, kartu 10/12/14/16/20dp, pill 8/10dp, chip 6/8/9dp — tanpa aturan “kapan 10 vs 12 vs 14”.
- Elevasi memang flat by-design (hanya 1 pemakaian shadow) — sesuai DESIGN.md. Harga yang dibayar: kartu `surfaceContainer #F4F4F5` di atas latar `#FFFFFF` hanya berbeda rasio **1.09:1**; hairline pembatas `#EAEAEF` di atas putih **1.20:1** (gelap 1.27:1, AMOLED 1.33:1). Di bawah sinar matahari Lhokseumawe / layar redup / mata low-vision, pengelompokan visual hilang; pengguna hanya mengandalkan spasi. Ini pilihan “whisper-thin” yang disengaja (`DESIGN.md` prinsip 1 & 4) — laporkan sebagai trade-off sadar, bukan bug tersembunyi, tetapi jangan klaim “aksesibel” tanpa fallback (mis. tambah opsi kontras tinggi, R-10).

### U-19 · Ikon: registry ada, praktiknya bypass + ukuran liar + metafora tertukar — `P3` · (DESIGN.md)
File: `design/IconSystem.kt` (165 baris) vs praktik di 32 file fitur.
- `UnimalIcons` mendaftarkan ±25 pasangan Outlined/Filled dengan benar (AutoMirrored untuk back/send/trending — kredit untuk RTL), dan skala `UnimalIconSize` (Xs14/Sm16/Md20/Lg24/Xl32/Hero48) didefinisikan. Tetapi file fitur memanggil `Icons.Outlined.*` langsung **±150 kali** dan ukuran ikon adalah literal liar: 12/13/14/15/16/17/18/19/20/21/22/24dp. Skala optik yang dijanjikan komentar `IconSystem` tidak ditegakkan.
- Ketidakcocokan metafora: `ToolScaffold` tombol favorit bergambar **bintang** tetapi `contentDescription`-nya “pin/sematkan” (`R.string.tool_pin_add/remove`) — pengguna dengar “sematkan”, lihat bintang. Di hub Alat, ikon bintang yang sama berarti “tampilkan hanya favorit” (filter), bukan “jadikan favorit”. Satu glif, dua arti.
- `UnimalBrandMark` tile selalu emerald `#0B6E4F` (`tileColor` default) mengabaikan palet terpilih — di Settings Tentang dengan palet PLUM, logo tetap hijau. Boleh jadi disengaja sebagai identitas, tetapi tidak dijelaskan.
- Dependensi `material-icons-extended` penuh (A-01) dibayar startup/APK untuk ±150 glif yang sebenarnya bisa subset. Ikon launcher adaptif **bagus** (monogram U-1 + monochrome themed-icon Android 13+, `mipmap-anydpi-v26/`) — pertahankan.

### U-20 · Motion: konsisten durasi, tanpa “kurangi gerak”, transisi prediktif tak terpakai — `P2/P3` · (WCAG/M3)
- Token `UnimalMotion` (enter 190ms, exit 150ms, spring stiffness 500/650) dipakai lumayan konsisten di NavHost & segmented. Tetapi **0 pemeriksaan** animator-duration-scale / reduced-motion di seluruh repo: pengguna yang mematikan animasi sistem tetap mendapat slide navigasi 16% lebar layar, `animateItem()` daftar RAMA, animasi bar GPA (spring stiffness 280), dan `StaggerEntrance` (yang terakhir: 0 pemakaian, U-21).
- `AndroidManifest` menyalakan `enableOnBackInvokedCallback=true` (predictive back sistem), tetapi NavHost memakai transisi tween manual — gestur back prediktif tidak terhubung ke `predictiveBackProgress`, sehingga gerakan jempol dan animasi layar tidak bertemu di tengah.
- `SyncProgressCard` `expandVertically` + daftar `animateItem()` menyebabkan **lompatan layout** saat kartu sync muncul/hilang dan saat filter berubah — posisi baca pengguna meloncat.
- Haptic hanya di 4 titik (`SwissSegmentedControl`, `MinimalFilterPill`, bookmark, buka alat) dengan `TextHandleMove`; tombol utama lain sunyi. Tidak ada saklar haptic di Settings (mengandalkan setelan sistem — dapat diterima, tetapi inkonsistensinya terasa).

### U-21 · Design system: komponen hidup vs komponen pajangan — `P2` · (DX/UX konsistensi)
Dipakai sungguhan: `MinimalFilterPill` (81 panggilan), `SectionHeader` (21), `MetricHeroCard` (11), `GroupedHairlineList` (Beranda/Portal/Tools), `SwissSegmentedControl` (4), `QuietSwitch` (Settings), `AccountMonogram` (4), `ExpressiveBackButton` (Detail/Tool/AI), `ScrollToTopFab` (Beranda/RAMA), `SyncProgressCard`, `ConfirmationDialog` (3), `StatusBadge` (1), `SecureWarningBanner` (5).
**Didefinisikan tetapi 0 pemakaian di fitur** (terverifikasi pencarian panggilan): `PrimaryInkButton`, `StaggeredEntrance`, `FormulaRenderCard`, `AssumptionStrip`, `WorkingsAccordion`, `EmptyToolState`, `ErrorRetryState`, `SwissSpacer/SwissHSpacer`, `groupedCardShape()`, `AiToolChip` & `VerifiedBadge` (hanya internal `ToolDesignSystem`), `SampleDataBanner` (internal scaffold). Akibat UX nyata: alat-alat mengarang keadaan kosong/error/loading sendiri-sendiri (B3), padahal komponen selamat datang sudah ditulis. Ini juga DX: kontributor baru tidak tahu mana pola resmi.
- Tema template mati: `com/example/ui/theme/*` (ungu `Purple80/40`, `MyApplicationTheme`, `Typography` bodyLarge 16sp/0.5sp) masih terkompilasi tetapi tidak dipakai jalur utama (`UnimalOneTheme`). Komentar file-nya jujur (“fallback template”), tetapi risiko salah impor di kode baru tetap ada, dan ekspor `Typography` tabrakan nama mengundang salah impor. Rekomendasi: hapus atau tandai `@Deprecated` + pindahkan ke `androidTest`/preview source set (R-12).

## B2. Kerangka aplikasi: shell, navigasi, onset, kunci, splash

### U-01 · State UI hilang total: rotasi, pindah tab, process-death — `P0` untuk UX (terluas)
Ini temuan UI/UX **paling berdampak** dalam laporan ini.
- Hitungan: **397 `mutableStateOf`-family, 396 `remember {`, 0 `rememberSaveable`, 0 `SavedStateHandle`** di seluruh UI. Satu-satunya state yang selamat dari rotasi adalah yang diangkat ke ViewModel/DB (query RAMA, pesan AI tersimpan, skenario GPA tersimpan, dsb).
- Yang **hilang saat rotasi** (terverifikasi di kode): `activeTool` + filter + query hub Alat (`AcademicToolsScreen.kt:357`), seluruh isian 22 alat (mis. 14 field `SampleSizeToolView.kt:74`, data mentah Stats, draf sitasi 35 state), draf prompt AI (`AiAssistantScreen.kt:125`), tab Portal + mode grid (`PortalScreen.kt:135`), halaman/zoom PDF (23 state, `PdfViewerDialog.kt:312`), posisi gulir `verticalScroll` detail RAMA & onboarding, slider Settings yang belum `onValueChangeFinished` (`SettingsScreen.kt` rate/cache).
- Yang **hilang saat pindah tab di dalam satu alat**: alat yang memakai `when(tab)` (PowerMeta, Qual L1–L8, SamplingExtras, SLR, Stats Studio 6 tab, MobileThesisUtils) melempar komposisi sub-tab sebelumnya → isian sub-tab lain lenyap. Pengguna mengisi “A Priori” lalu pindah ke “Post-Hoc” untuk membandingkan = isian pertama terhapus. Ini bukan sekadar merepotkan; ini mematahkan alur kerja riset yang justru dijual aplikasi.
- Yang **hilang saat process-death** (sistem membunuh proses di background — lazim saat membuka PDF/kamera/Chrome): kembali ke `HOME`; `RAMA_DETAIL` tanpa argumen + `selectedRecord` di VM → `popBackStack()` senyap (`UnimalOneApp.kt` cabang `RAMA_DETAIL` else). Pengguna kembali dari viewer PDF eksternal dan mendapati dirinya di Beranda tanpa penjelasan.
- Manifest tidak mendeklarasikan `configChanges` (benar secara modern), sehingga rotasi memang me-recreate Activity — satu-satunya pertahanan adalah `rememberSaveable`/ViewModel state, dan keduanya tidak dipakai untuk formulir.
- Perbaikan bukan “tambah `rememberSaveable` di 397 tempat”, melainkan **angkat state formulir alat ke ViewModel/registry per-alat** (pola `ResearchToolsViewModel` yang sudah ada sebagian) + `rememberSaveable` untuk state ephemeral murah (tab, gulir, draf pendek). Urutan di R-05.

### U-02 · Navigasi string-route yang mengaku type-safe; detail tanpa argumen; tanpa deep-link — `P1`
- KDoc `UnimalOneApp.kt` mengklaim “rute type-safe Navigation Compose”, tetapi implementasinya adalah **string constants** (`Routes.HOME="home"` dst, :111) + `navController.navigate(Routes.RAMA_DETAIL)` tanpa argumen. Tidak ada `@Serializable` routes, tidak ada deep link (`AndroidManifest` hanya MAIN/LAUNCHER), tidak ada `SavedStateHandle` untuk ID record.
- Akibat UX: tidak bisa berbagi/taut-ke-karya (“buka OAI ID ini”), tidak bisa restore detail setelah process-death (U-01), dan typo rute lolos sampai runtime.
- Pengalihan top-level memakai pola yang benar (`popUpTo(findStartDestination){saveState=true} + launchSingleTop + restoreState=true`) — kredit. Tetapi `LaunchedEffect(Unit){ popBackStack() }` saat `selectedRecord==null` adalah layar kosong sekilas + back-stack meloncat tanpa animasi bermakna.
- Locale: wrapper `ContextWrapper` manual (`UnimalOneApp.kt:219-255`) meneruskan `ActivityResultRegistryOwner`/BackDispatcher — bekerja, tetapi rapuh (owner baru dari library mendatang bisa hilang senyap) dan tidak mengganti locale Activity/resources non-Compose (notifikasi worker, dialog sistem, `getString` di luar Compose tetap locale OS) → campuran bahasa di luar layar Compose (U-14).

### U-03 · Formulir & keyboard: hampir semua alat tidak ramah keyboard — `P1` · (M3/WCAG)
Rincian kuantitatif di Lampiran 1. Inti masalahnya empat:
1. **`imePadding` hanya di satu layar** (`AiAssistantScreen.kt:141`). 159 `TextField` lain tidak memilikinya. Di alat dengan `LazyColumn`, keyboard menutupi field yang sedang diketik dan hasil di bawahnya; pengguna harus menutup keyboard manual untuk melihat hasil hitung. Di dialog (Akun, Jadwal, API key, tambah mata kuliah) kolom memang `verticalScroll`, tetapi tombol konfirmasi AlertDialog tetap berisiko tertutup keyboard di layar pendek/landscape.
2. **Tanpa manajemen fokus**: 0 `FocusRequester`, 0 `onFocusChanged`, 0 `LocalFocusManager` di UI. Tidak ada “field berikutnya otomatis”, tidak ada gulir-ke-field-aktif. Formulir 13–23 field (Citation, Qual, PowerMeta) menjadi lompatan jempol satu per satu.
3. **`KeyboardOptions`/`KeyboardActions` nyaris absen**: hanya `SampleSizeToolView` yang benar (14 field `Number/Decimal` — jadikan pola resmi), password Akun/API-key, dan 2 tempat `ImeAction.Search` (cari PDF `PdfViewerDialog.kt:517`, pencarian jurnal **legacy** `StudentToolsViews.kt:183`). Field tahun/SKS/IPK/nilai/seed/sample-n di alat lain memakai keyboard teks penuh; tidak ada tombol Done/Next/Search di keyboard untuk mengirim.
4. **Validasi senyap**: pola dominan alat adalah `toDoubleOrNull()` → jika null, hasil kosong begitu saja tanpa pesan di dekat field (kecuali Portal jadwal, GPA target, tambah mata kuliah yang memberi teks error — itupun indikator error field dibuat transparan via `fieldColors`, lihat U-06). Pengguna pemula tidak tahu kenapa tombol “hitung” tidak menghasilkan apa-apa.

### U-04 · Shell adaptif: rail kustom, lebar konten tidak konsisten — `P2` · (M3)
File: `navigation/UnimalOneApp.kt:318` (`showChrome`), :342 Scaffold.
- Navigasi bawah/rail adalah **kustom** (`Row`+`selectable(Role.Tab)` 60dp / `Column` 76dp), bukan `NavigationBar`/`NavigationRail` M3 — meskipun `README.md:14` dan `docs/architecture/overview.md` mengklaim sebaliknya. Kustom ini lumayan: ≥48dp, indikator garis 1.5dp/2dp, `testTag` per tujuan, `ClampedChromeDensity`. Yang hilang dibanding komponen M3: animasi indikator standar, dukungan badge (mis. jumlah bookmark), dan perilaku label-switching M3. Ikon nav memakai `contentDescription = label` **di dalam** tab yang juga berlabel teks → TalkBack berpotensi membaca label dua kali (ikon + teks) per tab di beberapa versi.
- Breakpoint buatan sendiri: rail jika `maxWidth ≥600dp || maxHeight <480dp`, two-pane jika `≥840dp` (hanya RAMA & hub Alat). Tidak ada `WindowSizeClass` (0 pemakaian `calculateWindowSizeClass`), tidak ada penanganan postur foldable (dual-screen hinge). Tablet/landscape untuk Portal/AI/Settings tetap satu kolom sempit di tengah — terbaca nyaman (measure ≤680dp) tetapi ruang samping kosong besar tanpa pane kedua (mis. jadwal + detail, daftar riwayat AI + percakapan).
- Lebar maksimum konten berbeda per layar: Beranda/RAMA-list/Portal/Settings **680dp**, RAMA-detail & AI **640dp**, hub Alat **760dp**, Onboarding **520dp**, sheet Akun **560dp**, ToolScaffold **padding 20dp tanpa max-width** (di tablet lebar penuh!). Melintasi tab, lebar teks “melompat” 40–120dp — terasa seperti aplikasi berganti bentuk.
- Bar bawah kustom menambah `windowInsetsPadding(navigationBars)` di dalam `bottomBar` Scaffold: benar di perangkat 3-tombol, tetapi di gesture-nav menyisakan strip kosong tambahan di bawah deret 60dp — ruang vertikal hilang di layar pendek.
- Tidak ada `TopAppBar` M3 di mana pun (semua header adalah `Row` manual) dan tidak ada `nestedScroll` (0) → tidak ada perilaku app-bar menyusut; header ikut tergulung dalam `LazyColumn` sehingga konteks judul hilang saat menggulir daftar panjang (mitigasi parsial: `ScrollToTopFab`).

### U-05 · Splash, onboarding, App Lock: kesan pertama & rasa aman — `P1/P2`
- **Splash**: saat `settings==null`, yang tampil adalah `Surface` + `CircularProgressIndicator` polos **tanpa label, tanpa brand** (`UnimalOneApp.kt` cabang awal), lalu tema/bahasa “menyambar” ketika settings tiba. Ditambah `windowBackground #F7F9F7` terang yang salah di mode gelap (U-16) dan `reportFullyDrawn()` yang di-post segera setelah `setContent` (`MainActivity.kt:63`). Cold-start terasa seperti kedipan acak, dan metrik startup resmi menjadi tidak jujur.
- **Onboarding** (`OnboardingScreen.kt`, 340 baris): alur 3 langkah rapi, indikator bar 28dp/12dp×2dp, `BackHandler` per langkah, tombol Lewat selalu terlihat — termasuk di langkah 3 (sinkron awal). Cacatnya: (a) bar progres 2dp tidak punya semantik “Langkah x dari 3” (teksnya ada dan hardcoded Indonesia `"${step+1} dari 3"`); (b) pilihan sinkron adalah `Row.clickable` tanpa `Role.RadioButton`/state terpilih — TalkBack tidak mengumumkan pilihan; (c) saklar *publishedOnly* adalah `Switch` telanjang tanpa label terasosiasi (teks ada di `Row` terpisah); (d) kartu “Privasi lokal” + dua kalimatnya hardcoded Indonesia; (e) tidak ada gestur geser antar-langkah (hanya tombol — dapat diterima untuk a11y, tetapi lebih lambat). Skip di langkah 3 mengirim `publishedOnly` apa adanya (default `true`) — halus, tetapi pengguna yang melewatkan pilihan sinkron juga tidak diberi tahu apa dampaknya.
- **App Lock** (`UnimalOneApp.kt` cabang lock + `MainActivity.kt:68`): layar kunci berisi brand + ikon gembok dekoratif + tombol Buka. Tidak ada subjudul “kenapa terkunci / apa yang terjadi bila biometrik gagal”, tidak ada umpan balik saat prompt dibatalkan/gagal (kembali ke layar yang sama tanpa pesan), dan — yang terpenting — **fail-open** (A-04): perangkat yang tidak bisa biometrik justru langsung terbuka. Saklar di Settings memberi rasa aman palsu. Ini masalah UX kepercayaan, bukan hanya keamanan.

### U-06 · Aksi destruktif: konfirmasi ada di sebagian, hilang di banyak tempat — `P1`
Pola yang benar sudah ada dan patut diseragamkan: reset GPA & hapus cache lewat `ConfirmationDialog` (`AcademicToolsScreen`, keadaan `showResetConfirm/showClearCacheConfirm`), hapus-semua-riwayat AI lewat dialog (`AiHistorySheet.kt:218`), consent HTTP Portal lewat dialog.
Yang **langsung jalan tanpa konfirmasi dan tanpa undo** (terverifikasi panggilan langsung):
- Hapus akun: `AccountsSheet.kt:332 onDeleteAccount(account.id)` — kredensial hilang seketika.
- Hapus skenario GPA: `CampusUtilitySubViews.kt:315 onDeleteScenario`.
- Hapus mata kuliah GPA: `CampusUtilitySubViews.kt:277 onRemoveCourse`.
- Hapus kode kualitatif / baris joint-display / peserta: `QualExtendedAndMixedViews.kt:284,467`, `QualMixedExtensionsView.kt:160` (semua `IconButton` langsung ke VM).
- Hapus jadwal Portal: ikon hapus di baris jadwal (`PortalScreen.kt:543`) langsung.
- “Hapus semua kredensial” di Settings adalah `Row.clickable` langsung (`SettingsScreen.kt:438`) tanpa dialog — sasaran lintas berisiko: baris merah penuh, sekali ketuk melayang.
- “Kosongkan” data Stats (`StatisticsStudioView` tombol) langsung mengosongkan `rawData`; impor file juga **menimpa** data ketikan tanpa pratinjau/konfirmasi/undo.
- Hapus kunci API (`ApiKeysSettingsDialog` ikon hapus) langsung `vault.saveKey(entry,"")`.
- Bersihkan percakapan di `AiToolBottomSheet` (`messages.clear()`) langsung.
Tidak ada **satu pun** pola undo (snackbar dengan aksi “Urungkan”) di aplikasi — snackbar globalnya bahkan tidak memasang `SnackbarResult.ActionPerformed` (`UnimalOneApp.kt:333` hanya `showSnackbar(msg)` polos). Untuk data riset pengguna (skenario, kode, jadwal), ini adalah UX yang menghukum kesalahan sentuh.

### U-07 · Umpan balik: snackbar tunggal, pesan mentah, tanpa live-region — `P2`
- Satu `SnackbarHostState` global di root; `LaunchedEffect(statusMessage)` menampilkan lalu `clearStatusMessage()` — pesan yang datang beruntun dapat saling menimpa/hilang; durasi default Short (±4 dtk) untuk error yang perlu dibaca pelan; tidak ada aksi (Buka Pengaturan/Urungkan/Coba lagi) di level global.
- Pesan error sering berupa **`e.message` mentah**: impor jadwal/TOML Portal (`PortalScreen.kt:168,195`), impor Stats (`StatisticsStudioView.kt:154 "Gagal membaca file: ${it.message}"`), Research Maps (5 situs `errorMsg = it.message`), ekspor publikasi. Selain tak ramah (“already closed”, path internal, URL ber-`api_key`), ini menggabungkan masalah A-03/A-09 (bocor) dengan masalah UX (tidak bisa ditindaklanjuti).
- Sukses salin: AI layar penuh memberi centang visual 1,8 dtk (`AiAssistantScreen.kt` `copied`); bottom-sheet memberi snackbar; clipboard di tempat lain via `onShowMessage`. Tiga pola untuk aksi yang sama, tak satu pun memakai `liveRegion` — pengguna TalkBack tidak mendengar “tersalin” kecuali fokus kebetulan di tombol itu (U-11).
- Tidak ada `Toast` (bagus — satu kanal), tetapi kanal tunggal itu juga dipakai untuk sukses kecil (data contoh dimuat) sehingga error penting tenggelam di antrean pesan sepele.

## B3. Bedah per layar (100%)

### B3.1 Beranda — `feature/HomeScreen.kt` (621 baris, 3 composable)
Kuat: header tanggal+nama, pemicu cari RAMA, kartu progres sync hanya saat aktif, strip kelas berikutnya, grid ringkasan 2×2, grup layanan, direktori kampus, semua `LazyColumn item(key=…)` stabil, `widthIn(max=680.dp)`, `testTag` kunci. `SummaryTile` (`heightIn(min=96.dp)`) dan `GroupedActionRow` (56dp) patuh target.
Temuan:
- Pemicu cari adalah `Row.clickable` yang **tampak seperti field pencarian** (ikon + hint) tetapi berperilaku pindah tab — tanpa label semantik “Cari di RAMA”, pengguna TalkBack mendengar teks hint sebagai teks biasa.
- Tombol sync header langsung memulai Quick Sync tanpa konteks (mode, Wi-Fi-only, perkiraan) — saklar Wi-Fi-only di Settings tidak terlihat di sini.
- Kartu “kelas berikutnya”: bila tak ada kelas mendatang, fallback `schedules.first()` menampilkan kelas **lampau** seolah berikutnya (menyesatkan).
- Footnote tile hardcoded ID: `"Belum diisi"`, `"Kosong"`, `"Tersimpan"`, `"Belum ada"`, `"… nilai tersimpan lokal"`, `trailingValue "Terhubung"/"Browser"` — mode EN campur (U-14).
- Tile & baris direktori adalah `clickable` tanpa penggabungan semantik: TalkBack menelusuri ikon(null)+nilai+label+footnote satu per satu, aksi tidak terumumkan sebagai satu tombol.
- Tanggal hanya dihitung ulang saat bahasa berubah (`remember(settings.language)`) — berganti hari saat aplikasi terbuka lama menampilkan tanggal basi.

### B3.2 Daftar RAMA — `feature/RamaScreens.kt:115 RamaListScreen` (bagian dari 1.212 baris, 5 composable)
Kuat: `items(key=oaiIdentifier)` + `animateItem()`, muat-lagi dengan hitungan (`records.size/totalCount`), `LoadingStateCard`/`EmptyStateCard` dipakai benar, filter berjenjang fakultas→prodi→tahun dengan reset berantai, sheet pilihan sync (Quick/Incremental/Full) yang jelas, `testTag` lengkap.
Temuan:
- Tumpukan filter sangat tinggi (pencarian + `LazyRow` pill + segmented 5 tingkat + 3 dropdown + baris status + tombol live/offline) **mendorong hasil pertama ke bawah fold** di layar pendek, lalu ikut tergulung bersama daftar (tidak sticky). Mengganti filter setelah membaca jauh ke bawah mengharuskan kembali ke atas (`ScrollToTopFab` membantu, tetapi tetap dua perjalanan).
- Pill urutan adalah **siklus ketuk-untuk-ganti** (Terbaru→Terlama→Judul→Terbaru-diperbarui): label berubah tanpa menu, tanpa petunjuk “ketuk untuk mengubah urutan”, dan `selected` hanya berarti “bukan default”. Tidak dapat ditemukan pengguna baru.
- `DropdownMenu` filter (maks 320dp) untuk daftar fakultas/prodi/tahun panjang: tanpa pencarian di dalam menu, tanpa tanda centang pada pilihan aktif, tanpa pengumuman hasil reset berantai (pilih fakultas → prodi & tahun ter-null-kan senyap).
- Dualisme sumber (cache offline vs tahun/record live web + banner diagnostik + “Simpan offline” + “Muat live”) membutuhkan model mental tiga sumber yang tidak pernah dijelaskan sekali jalan di layar; status tahun satu baris `maxLines=1` terpotong di layar sempit.
- Tidak ada pull-to-refresh (di semua layar; U-18) dan tidak ada muat otomatis saat mendekati ujung daftar (hanya tombol) — upaya tersier untuk tugas tersier, dapat diterima, tetapi posisi gulir + fokus TalkBack setelah “Muat lagi” tidak dikelola (fokus kembali ke atas daftar di beberapa pembaca layar).

### B3.3 Detail RAMA — `RamaScreens.kt:570 RamaDetailScreen`
Kuat: tipografi serif Lora khusus judul (momen baca akademik yang khas), CTA AI primer penuh, ekspor RIS/BibTeX/CSV sejajar, banner sesi RAMA yang jujur, `AttachmentRow` kaya status (progres byte/persen, eror + Coba Lagi, ringkas dokumen yang memenuhi syarat).
Temuan:
- `Column.verticalScroll` **bukan Lazy** — seluruh abstrak, puluhan lampiran, dan metadata dikomposisi sekaligus (jank di perangkat rendah, U-24). Header (kembali/judul/bookmark) ikut tergulung; tidak ada app-bar menempel.
- Abstrak adalah `Text` biasa **tanpa `SelectionContainer`** — pengguna tidak dapat menyalin/memilih teks abstrak dengan tekan-lama (padahal layar AI bisa). Judul OAI mentah (`labelSmall` outline) ikut ditampilkan sebagai noise teknis untuk mahasiswa.
- Tumpukan banner mungkin terjadi (peringatan OCR + ajakan sesi + …) — bertabrakan dengan janji DESIGN.md “no stacked warning boxes”. Pill pembimbing memakai `MinimalFilterPill(selected=false)` padahal aksinya membuka sheet (komponen toggle untuk aksi buka = semantik salah, U-11); chip subjek tampak dapat diklik padahal statis.
- Tiga `CitationPill` berikon Share padahal aksinya ekspor file — ikon menyesatkan (share ≠ export). `contentDescription` bookmark detail hardcoded `"Bookmark"` (tanpa status), berlawanan dengan kartu daftar yang sudah dinamis (“Hapus bookmark/Bookmark karya” di `Components.kt:849`).

### B3.4 Portal + widget jadwal — `feature/PortalScreen.kt` (880 baris), `PortalScheduleWidgets.kt` (321 baris)
Kuat: impor dibatasi 256 KB (pola terbaik di repo), validasi formulir jadwal paling lengkap (format HH:mm, rentang, nama wajib) dengan pesan di bawah field, konflik & jadwal tak lengkap diperingatkan, dua tampilan (daftar/grid), diagnostik TOML jujur tidak memalsukan parser.
Temuan:
- Lima tab bawah-underline kustom (`LazyRow` + `itemsIndexed`) **tanpa `Role.Tab`/selected, tanpa pager/slide**: harus mengetuk tab; `BackHandler` memaksa kembali ke tab 0 sehingga tombol kembali terasa “terjebak” (ketuk sekali tidak keluar). Tiga dari lima tab (KRS/KHS/Transkrip) adalah kartu kosong pengarah browser — pengguna membuka tab yang mati dua kali sebelum belajar. Satu pintu “Buka Portal di browser” + status terverifikasi akan lebih jujur.
- Waktu jadwal adalah **teks bebas** (tanpa pemilih waktu, tanpa `KeyboardType.Number`): sumber utama error format yang kemudian harus dijelaskan ulang. Indikator `isError` dibuat transparan (`errorIndicatorColor = Transparent` dari `fieldColors` bersama) sehingga status error hanya lewat teks kecil di bawah — mudah terlewat.
- Baris akun aktif di bawah header: `Row.clickable` membuka sheet akun, di dalamnya `IconButton` salin + `TextButton` kelola — tiga target bersarang dalam satu strip 1 baris; strip ini juga menduplikasi navigasi akun yang sudah ada di monogram header.
- Grid mingguan adalah `horizontalScroll` 7 kolom di dalam item `LazyColumn` (scroll bersarang tegak-lurus): gestur, petunjuk gulir, dan navigasi TalkBack semuanya berat; tidak ada bayangan/petunjuk “geser” di tepi (berbeda dengan tabel AI yang memberi hint).
- Panel TOML memaparkan **alat uji HTML mentah** kepada mahasiswa umum (textarea HTML + “Rows:/Cols:” hardcoded Inggris) — daya sekaligus kebingungan; tombol sinkron saat terverifikasi hanya memunculkan snackbar “Open the official Portal to sync” (Bahasa Inggris hardcoded di `PortalScheduleWidgets.kt`).

### B3.5 Hub Alat & ToolScaffold — `feature/AcademicToolsScreen.kt` (1.108 baris, 5 composable; enum 22 alat :146)
Kuat: pencarian hub (judul/subjudul/domain), filter domain, favorit persisten (`SharedPreferences unimal_tool_hub_v2`), terakhir-dibuka (maks 5), dua kartu unggulan (Jurnal, Stats) tanpa duplikasi di daftar, two-pane ≥840dp, `BackHandler` ke hub, handoff Jurnal→Sitasi/SLR dan peta→Sitasi yang cerdas.
Temuan:
- Pencarian hanya mencocokkan judul/subjudul/domain terjemahan — kata kunci tugas (“IPK” untuk target, “power” bahasa Inggris, “kuesioner”) bergantung apakah ada di subjudul; tidak ada sinomin/kata kunci tersembunyi per alat.
- Logika featured: saat featured tampil, Jurnal & Stats **disembunyikan dari daftar**; saat pengguna mencari/menyaring, keduanya **muncul kembali** di daftar — peta mental daftar “melompat”.
- Dua scroller horizontal bertumpuk (pill domain + chip terakhir-dibuka): gestur ambigu, keduanya `Row.horizontalScroll` (bukan `LazyRow`) tanpa indikator tepi.
- Bintang favorit di hub = **mode saring favorit** (ikon selalu `Outlined.Star`, aktif hanya dari warna warning — tanpa `toggleable`/state terpilih), sedangkan bintang di `ToolScaffold` = **jadikan favorit** (U-19). Dua arti, satu glif, nol penjelasan di layar.
- `ToolScaffold` (`design/ToolDesignSystem.kt:167`): satu baris menampung kembali + judul 2 baris + badge + chip AI + info + pin (+ overflow bila ada sampel) — di 360dp judul/subjudul terdesak ellipsis. Dialog panduan memakai `AlertDialog` dengan teks `guideText` **tanpa kolom gulir** — panduan panjang berisiko terpotong di layar pendek (berbeda dengan dialog lisensi Settings yang sudah `verticalScroll`). Label badge enum hardcoded Inggris (`VERIFIED/OFFLINE/API/BYOK`) untuk semua bahasa. Chip “Tanya AI”/`AiToolChip` membuka sheet ephemeral (B3.6) tanpa jalan ke Asisten penuh.

### B3.6 AI: layar penuh, sheet alat, riwayat — `AiAssistantScreen.kt` (1.107), `AiToolBottomSheet.kt` (306), `AiHistorySheet.kt` (433)
Kredit (yang terbaik di repo untuk UX kaya-teks): rendering blok (heading/bullet/nomor/tabel native terukur/delimiter math), `SelectionContainer`, sumber sebagai chip terklik (`heightIn 48dp`), tabel dengan hint “Geser tabel…” saat perlu gulir, `imePadding` satu-satunya di repo, mode dengan teks bantuan per mode.
Temuan layar penuh:
- **Auto-scroll paksa**: `LaunchedEffect(messages.size, lastMessageLength)` meng-`animateScrollToItem` setiap potongan streaming tiba — pengguna yang menggulir ke atas untuk membaca jawaban sebelumnya diseret kembali ke bawah. Tidak ada tombol “ke bawah”, tidak ada jeda saat pengguna jauh dari dasar.
- Draf prompt hilang saat rotasi/navigasi pergi (U-01). Tombol kirim/berhenti berganti peran (`isBusy → onNewChat()`): label dengar “Hentikan” tetapi aksi “chat baru” — SOFT-destructive tanpa konfirmasi dan tanpa membedakan berhenti-streaming vs membuang sesi.
- Pill saran di keadaan kosong **langsung mengirim** prompt (termasuk mengubah mode) sekali ketuk — sentuhan tak sengaja = permintaan jaringan/biaya; tidak ada stadium edit-observasi.
- Teks bantuan mode satu baris terpotong ellipsis (penjelasan mode justru yang butuh wrap).
- Blok error kembali lebih awal (`return`) sehingga tak ada tombol Coba Lagi di pesan itu; pengguna menyalin/mengetik ulang.
- Copied hanya visual (U-07). Label mode `Mode ${modelLabel}` mengekspos nama model internal ke mahasiswa (jargon), `contentDescription` hardcoded ID di beberapa ikon (“Riwayat ringkasan dan percakapan”, “Hentikan/Percakapan baru”, “Buka sumber”, “Tersalin/Salin”).
Temuan sheet alat (`AiToolBottomSheet`):
- Di atas alat, `skipPartiallyExpanded=true` membuka penuh; `LazyColumn` dibatasi `120–300dp` di dalam `Column` tak-gulir tanpa `imePadding`/`navigationBarsPadding` — keyboard + gesture-bar mengimpit daftar dan tombol kirim di layar pendek. Pesan disimpan hanya di `remember(toolId)` → ditutup/rotasi = hilang; tidak ada tautan “Buka di Asisten penuh”.
- Jawaban dirender `Text(bodyMedium)` polos (sumber berupa teks `• judul: URL` tak terklik) — kontras tajam dengan layar penuh kaya-format; URL panjang membungkus acak. Daftar mode sheet hanya 3 (General/Fast/Search) tanpa Deep Thinking dan tanpa teks bantuan mode, berbeda dengan layar penuh.
- Tombol sapu (clear) langsung mengosongkan tanpa konfirmasi (U-06).
Temuan riwayat (`AiHistorySheet` + `RecentAiHistoryPreview`):
- Seluruh teks hardcoded Indonesia (judul, filter `HistoryFilter` label enum, dialog hapus, waktu relatif `formatRelativeTimeId`) — 0 `stringResource` di file ini.
- Daftar dibatasi `heightIn(max=460dp)` di dalam sheet (scroll bersarang dengan sheet? sheet `skipPartiallyExpanded` — dapat diterima, tetapi di landscape pendek daftar terpotong tanpa petunjuk). Hapus per item dari ikon di kartu (langsung, U-06) bersebelahan dengan area ketuk buka.
- Filter pill “Semua (n)” dll. adalah `MinimalFilterPill` tanpa state terpilih terumumkan (U-11).

### B3.7 Akun & Kunci API — `AccountsSheet.kt` (660), `ApiKeysSettingsDialog.kt` (270)
Kredit: sheet akun dengan tab Portal/RAMA berhitung, status sesi RAMA dengan spinner, editor dengan dukungan “kosongkan = tetap pakai lama” saat edit, toggle tampil password, dialog kunci dengan masker tersimpan dan tautan daftar.
Temuan akun:
- Baris akun: `Column.clickable` beralih akun (hanya bila belum aktif — **hasil ketukan berubah menurut status**), di dalamnya `IconButton` edit/hapus + `FlowRow` pill Salin-pengguna/Salin-sandi/Beralih. Tiga lapis target bersarang; TalkBack/fokus mudah tersesat; hapus langsung tanpa dialog (U-06).
- Teks status sesi RAMA & tombol Masuk/Keluar hardcoded Indonesia (`"Sesi RAMA aktif"`, `"Masuk"`, `"Keluar"`, dst) — mode EN patah di layar sensitif ini.
- Editor: field pengguna tanpa tipe keyboard username/email, tanpa aksi keyboard Next/Done; tombol tampil-sembunyi password adalah `IconButton` trailing bawaan (target efektif field) dengan `contentDescription` hardcoded ID; tidak ada peringatan “sandi akan ke clipboard” di titik aksi (hanya catatan kaki AES satu baris).
Temuan kunci API:
- Struktur **kartu klik-untuk-edit** berisi di dalamnya ikon hapus **dan** tombol “Daftar” (`Surface.onClick`) — tiga target bersarang; ketukan “Daftar” rawan terinterpretasi edit di TalkBack/aktivasi tak presisi.
- Dialog edit adalah dialog **di atas dialog**; pesan sukses/gagal simpan dikirim ke snackbar root yang berada **di belakang jendela dialog** — umpan balik tak terlihat sampai dialog ditutup.
- Kunci (non-email) selalu `PasswordVisualTransformation` tanpa toggle lihat — kesalahan tempel tak terdeteksi sampai layanan menolak; email justru dipra-isi plaintext dari vault (tidak konsisten, keuntungan vs bahu-lihat). Hapus kunci langsung tanpa konfirmasi (U-06). Tidak ada validasi format/hint per penyedia di dekat field.

### B3.8 Pengaturan — `feature/SettingsScreen.kt` (726 baris, 6 composable)
Kredit: pratinjau tema langsung (strip Primary/Signal/Canvas), saklar dinamis dengan penghambat versi yang jujur, palet dengan cincin seleksi 1.5dp, alasan izin notifikasi ditolak dijelaskan lewat snackbar (bukan diam), dialog lisensi yang bisa digulir, kelompok yang rapi yang rapi.
Temuan:
- **28 cabang `if (isEnglish)` inline** — file ini adalah contoh terburuk pola i18n setengah-jalan (U-14): setiap string “baru” diingat untuk ditulis dua kali manual. Label trailing akun `"$accountCount akun"` hardcoded ID bahkan di mode EN.
- Saklar berisiko tanpa subteks konsekuensi: App Lock (termasuk fail-open U-05), FLAG_SECURE (tangkapan layar/galeri terblokir), Izinkan HTTP Portal (risiko + consent berulang). Pengguna menyalakan tanpa paham harga.
- “Hapus semua kredensial” baris merah langsung tanpa dialog (U-06), dan berwujud abu bila tak ada kredensial tetapi tetap bisa diklik (diam-diam no-op).
- Dua `Slider` (rate-limit 1000–5000 `steps=7`; cache 256–4096 `steps=14`): nilai hanya disimpan saat `onValueChangeFinished`; label di atas slider tidak terasosiasi semantik ke slider (TalkBack membaca teks dan slider sebagai dua berhenti). Langkah cache ±256 MiB kasar untuk penyesuaian halus; satuan “MiB” teknis tanpa konteks “≈ MB foto”.
- Swatch palet saat dynamic aktif diberi `alpha 0.65` tetapi **tetap bisa diklik** (klik mematikan dynamic + snackbar) — tampilan disabled, perilaku aktif = affordance berlawanan. Label palet `maxLines=1` terpotong di font besar.
- Izin notifikasi: rationale hanya **setelah** ditolak (snackbar), tanpa jalan “Buka pengaturan aplikasi” untuk penolakan permanen, dan toggle tetap memperlihatkan keadaan lama sementara dialog sistem muncul (lompatan keadaan).

### B3.9 Utilitas kampus — `feature/CampusUtilitySubViews.kt` (501)
Kredit: GPA menganimasikan bar fraksi, segmen retake, skenario tersimpan; Target GPA memvalidasi rentang 0–4,00 dengan pesan; Direktur & Cache sederhana dan jujur (bookmark dilindungi saat bersih cache).
Temuan: hapus mata kuliah/skenario langsung (U-06); empat field Target GPA tanpa `KeyboardOptions` numerik (U-03); pesan error `bodySmall` merah tanpa indikator field yang terlihat (`fieldColors` transparan); baris skenario & direktori adalah `Clickable` polos (direktory tanpa ikon buka-eksternal pembeda seperti di Beranda — inkonsistensi affordance); hitungan byte cache memakai format US `%.2f MiB` yang tidak terlokalisasi koma-desimal untuk ID (koma vs titik inkonsisten dengan format lain yang memakai `Locale.US` juga — seluruh app perlu satu helper format angka lokal, U-14).

### B3.10 Pembaca PDF & gambar — `feature/PdfViewerDialog.kt` (1.134)
Kredit terbanyak dalam satu file: sesi render dengan cache bitmap, pencarian teks (mengecualikan), mode malam invert, bagikan/cetak/eksternal, zoom cubit + tombol +% + fit, slider halaman, dialog lompat halaman, `contentDescription` halaman (“Halaman X dari Y”), dua `KeyboardActions(Search)` langka yang benar.
Temuan:
- **Gestur bertabrakan maknanya**: cubit-zoom, double-tap zoom ke-titik, single-tap saat ter-zoom = reset, ketuk area bawah = toggle slider bar. Tiga arti satu ketukan tanpa legenda; pengguna yang mengetuk untuk menghilangkan chrome justru keluar dari zoom. Saat `scale > 1.05`, `LazyColumn.userScrollEnabled=false` — gulir vertikal mati tanpa penjelasan (hanya pan di dalam halaman).
- Bar atas 6 `IconButton` (tutup/cari/malam/bagikan/cetak/eksternal) + judul: di 360dp sangat sesak; semua label hardcoded Indonesia. Mode invert membalik **foto/grafik berwarna** di dalam PDF (kerusakan informasi visual, bukan sekadar tema gelap).
- Rotasi = kembali ke halaman 1, zoom 1 (U-01) — untuk skripsi 200 halaman ini terasa seperti kehilangan tempat secara harfiah. Pencarian hanya atas teks tak-terkompresi (`searchUncompressedPdfText`) → PDF modern sering “tidak ditemukan” tanpa penjelasan. Halaman adalah bitmap gambar: TalkBack hanya mendapat “Halaman X dari Y”, isi halaman tak terbaca (PDF hasil scan = tidak aksesibel sama sekali).
- Dialog pratinjau gambar menduplikasi Scaffold/toolbar sendiri (pisahkan komponen chrome viewer bersama, R-09); zoom gambar di-clamp 4× vs PDF 4.5× tanpa alasan terlihat.

### B3.11 Pemindai OCR — `feature/ScannerOcrDialog.kt` (467), `LiveCameraPreview`
Kredit: fallback Photo Picker + input manual bila kamera/Play Services absen (pemula tidak terantuk), izin kamera dengan status teks, hasil dapat diedit sebelum dipakai (field teks), penutupan ML Kit client benar (`DisposableEffect`).
Temuan: dialog `fillWidth(0.94f)` tanpa max-width → di tablet melebar berlebihan; pratinjau kamera `AndroidView` tanpa semantik/penjelasan TalkBack (“arahkan kamera ke barcode” hanya visual); auto-tangkap hasil live pertama yang non-blank lalu mematikan kamera (salah baca pertama dapat terkunci — ada editor manual sebagai peredam, tetapi alur “pindai → periksa → pindai ulang” tidak diberi tombol pindai ulang yang jelas); penolakan izin permanen tidak menawarkan jalan ke Pengaturan aplikasi; pesan eror ML Kit memakai `e.message` mentah berbahasa Inggris/internal di tengah UI Indonesia.

### B3.12 22 alat riset + warisan — per file (semua dibaca polanya)

**Pola bersama (berlaku untuk ±18 alat, diulang sekali di sini agar tidak mengulang 18×):** (i) semua alat masuk lewat `ToolScaffold` yang sama (bagus); (ii) konten adalah `LazyColumn` dengan seksi input→hasil mengalir ke bawah — hasil tidak menempel dan tidak ada tombol “Lihat hasil”, jadi setelah mengisi form panjang pengguna menggulir manual mencari angka yang berubah; (iii) sub-tab dalam alat memakai `Row.horizontalScroll` berisi `MinimalFilterPill` (semua pill dikomposisi, dapat diterima untuk ≤8 tab) dan `when(tab)` yang **menghancurkan state sub-tab lain** (U-01); (iv) validasi dominan `parse-or-null → hasil kosong senyap` (U-03.4); (v) jelas state `remember` — tidak ada satu alat pun yang menyimpan isiannya di ViewModel/DB kecuali yang memang punya persistensi khusus (checklist skripsi, kode kualitatif, SLR, peserta, tersimpan lewat `ResearchToolsViewModel`/`SampleAssetsLoader`); (vi) `testTag` timpang: StatisticsStudio 10, QualExtended 7, MobileThesis 5, ResearchMaps 5 — tetapi **SamplingExtras 0, SlrAndQualitative 0, OpenDataAndNews 0** (alat-alat ini buta uji UI).

| # | Alat (route `StudentTool`) | View (file) | Keadaan sehat yang ditemukan | Temuan UI/UX spesifik |
|---|---|---|---|---|
| 1 | JOURNALS | `JournalMultiSourceView.kt` (850) | loading dengan progress, kartu artikel berkey ID, save toggle 48dp, chip aksi 48dp | 0 `stringResource` (seluruhnya literal ID); field cari tanpa `ImeAction.Search`; kegagalan API key tidak selalu menaut langsung ke dialog Kunci API dari tempat error; dua `AlertDialog` (656/677) berhierarki di dalam scaffold alat. |
| 2 | CITATION | `CitationBuilderEnhancedView` dalam `CitationAndWritingViews.kt` (718) | tarik DOI/ISBN, pindai barcode, mode kutipan/bibliografi, handoff dari Jurnal/Peta | 23 field, 0 `KeyboardOptions`; form panjang tanpa ringkasan/progres; hasil di bawah form tanpa anchor; label field Inggris campur (“Seed”, “DOI”) tanpa petunjuk format. |
| 3 | BOOLEAN | `BooleanTranslatorView` (file sama) | input multiline (minLines 2) masuk akal | 0 keyboard-options; keluaran terjemahan tanpa tombol salin yang konsisten gaya (pola clipboard berbeda beda tempat). |
| 4 | WRITING | `AcademicWritingToolView` (file sama) | KWIC/filter kata kunci untuk analisis teks | Area teks besar `minLines=4` di dalam LazyColumn (gulir bersarang teks-vs-halaman); istilah pakar tanpa glosarium/progressive disclosure. |
| 5 | SAMPLE_SIZE (+ SamplingExtras) | `SampleSizeToolView.kt` (573) memakai `SamplingEnhancedSuiteView` di `SamplingExtrasView.kt` (442) | **Satu-satunya alat dengan `KeyboardType` benar di semua field numerik** — jadikan acuan resmi (R-06) | Cermin justru menunjukkan yang lain: 14 default hardcoded (`"1000"`, `"5"`, `"0.5"`…) hilang saat rotasi; `SamplingExtras` 11 field **0** keyboard-options & 0 testTag; sub-tab menghancurkan state. |
| 6 | POWER_META | `PowerAndMetaSuiteView.kt` (335) | `MetricHeroCard` terpakai, asumsi diberi ikon (semantik ada) | 13 field tanpa keyboard numerik; 3 sub-tab saling menghapus isian; tanpa loading (hitung sinkron di composition — untuk dataset besar terasa menggantung tanpa spinner). |
| 7 | STATS_STUDIO | `StatisticsStudioView.kt` (636) | impor CSV/XLSX/OCR, sampel berlabel dua lapis (banner scaffold + notice kuning), reparse di `Dispatchers.Default` | lihat U-24: reparse per-ketukan + asumsi per-kolom dihitung **di composition**, OLS sampel-besar di jalur UI; `rawData` TextField 5–9 baris bersarang gulir; impor menimpa tanpa konfirmasi; tab 6 pill horizontal. |
| 8 | STATS_QUICK | `DescriptiveStatsToolView` dalam `StudentToolsViews.kt` (1.610) | adalah satu-satunya alat `StudentToolsViews` yang masih terhubung (selain Pomodoro) | 0 `stringResource` pada file warisan ini; `errorMsg` mentah ditampilkan. |
| 9 | QUALITATIVE | `QualitativeToolsContent` dalam `SlrAndQualitativeViews.kt` (772) | panduan desain & pertanyaan | 18 literal ID, 0 `stringResource`, 0 `testTag`; field kode tanpa keyboard-options; canvas denah (4 `Canvas`) tanpa alternatif teks untuk TalkBack. |
| 10 | QUAL_L1_L8 | `QualExtendedAndMixedViews.kt` (547) | saturasi Guest, MMAT dengan checklist tersimpan | 17 field tanpa keyboard-options; hapus kode/baris langsung (U-06); ekspor bagikan via `ACTION_SEND` — satu-satunya pola share selain PDF. |
| 11 | SLR_PRISMA | `SlrScreeningToolView` (file Slr) | antrean dari Jurnal, hitung PRISMA, skor RoB | 0 `testTag`; daftar ringkasan `items(size, key=hashCode)` — key berbasis `hashCode()` pertanyaan (SLR:595) rapuh (tabrakan/pergeseran fokus) walau ada key. |
| 12 | MIXED_METHODS | `MixedMethodsSuiteView` (file QualExtended) | notasi desain, joint display tersimpan | Sama seperti #10; skor MMAT 2018 di `MetricHeroCard` (bagus) tetapi kriteria adalah checklist klik tanpa ringkasan “n dari m” terumumkan ke TalkBack sebagai kemajuan. |
| 13 | OPEN_DATA | `OpenDataExtendedHubView` dalam `OpenDataAndNewsViews.kt` (680) | multi-sumber (World Bank/BPS/WHO/dll) dalam satu hub, loading terpusat | 0 `testTag` di seluruh file; **sub-tab 0 masih memanggil `OpenDataSearchToolView` legacy** (StudentToolsViews) — dua pengalaman Open Data berbeda dalam satu alat; 7 field tanpa keyboard/entri URL validasi. |
| 14 | NEWS_RSS | `ResearchNewsRssView` (file sama) | tambah feed lewat dialog | URL feed adalah `TextField` bebas tanpa `KeyboardType.Uri`, tanpa validasi inline di field (error via snackbar); key daftar `sourceName_link|title` dapat bertabrakan bila dua artikel judul sama (OpenData:625). |
| 15 | RESEARCH_MAPS | `ResearchMapsView.kt` (620) | tab Seed/Topic/Import, ekspor, daftar node sebagai alternatif sebagian | **Canvas pan/zoom tanpa tombol reset** — node bisa ter-pan keluar layar tanpa jalan pulang selain keluar-masuk; label node digambar `nativeCanvas` 22f px tetap (abaikan fontScale); impor VOSviewer `readText()` tak berbatas; `errorMsg = it.message` mentah ×5. Palet Okabe-Ito 5 warna colorblind-aware (kredit). |
| 16 | DATA_DOCTOR | `MobileThesisUtilsView.kt` (539) | laporan isu berkunci, konversi RIS/BibTeX | Impor `readText()` tak berbatas; kunci `items(key="ddi_${hashCode()}")` rapuh; tab awal `remember(initialTab)` membuat dua entri alat berbagi view dengan state awal berbeda (pintu masuk membingungkan). |
| 17 | SKRIPSI_HELPER | `MobileThesisUtilsView.kt` (tab CHECKLIST) | checklist persisten (SharedPref khusus) | Persistensi checklist terpisah formatnya dari DataStore/settings & dari `ResearchToolsViewModel` — tiga rumah persistensi dalam satu aplikasi (DX + risiko tak sinkron). |
| 18 | GPA | `GpaCalculatorSubView` dalam `CampusUtilitySubViews.kt` (501) | bar animasi, retake policy, skenario, sampel GPA berlabel | hapus tanpa urungkan (B3.9); dialog tambah mata kuliah adalah pengelolaan state **di dalam cabang komposisi** `AcademicToolsScreen` (:677) dengan field semester literal `"Semester"`/`"Semester 1"` hardcoded ID. |
| 19 | TARGET_GPA | `TargetGpaSubView` (file sama) | validasi rentang nyata dengan pesan | 4 field numerik tanpa tipe keyboard (U-03). |
| 20 | POMODORO | `PomodoroTimerToolView` dalam `StudentToolsViews.kt:1286` | ring waktu dengan teks `mm:ss` terbaca (canvas didampingi teks — pola baik) | Loop `LaunchedEffect(isRunning, remainingSeconds)` restart tiap detik (bekerja, tetapi boros & rapuh — timer seharusnya berbasis deadline sekarang, bukan ketukan per-detik yang menyimpang saat jank/process); tanpa notifikasi/sebunyi saat fase berganti; tanpa latar (meninggalkan layar = timer berhenti senyap karena state `remember`); semua label ID hardcoded; **bug kecil**: tombol Skip membaca `remainingSeconds = if (isBreak) …` **setelah** `isBreak = !isBreak` — benar karena ia membaca nilai baru, tetapi urutan ini sangat mudah salah-baca pemeliharaan (beri komentar/ekstrak). |
| 21 | DIRECTORY | `CampusDirectorySubView` (file Campus) | daftar resmi | Lihat B3.9 (affordance eksternal inkonsisten vs Beranda). |
| 22 | CACHE | `CacheManagementSubView` (file Campus) | hitungan file/MiB, bookmark dilindungi, konfirmasi dari induk | Batas cache diatur di tempat lain (Settings slider) — halaman cache tidak menautkannya; angka MiB format US. |

**Warisan mati (terverifikasi 0 pemanggil):** `JournalSearchToolView` (`StudentToolsViews.kt:111`) dan `CitationGeneratorToolView` (:1047) tidak dipanggil view mana pun — terkompilasi sebagai UI yatim ±650 baris yang dapat tertukar dengan alat aktif oleh kontributor. `OpenDataSearchToolView` (:465) **masih hidup** sebagai sub-tab Open Data (lihat #13) — jangan hapus membabi-buta; putuskan: pensiunkan atau jadikan satu-satunya jalur. `CompactOptionDropdown`, `StatMiniCard`, `copyToClipboard` di file yang sama sebagian hanya melayani jalur legacy ini.

### B3.13 Math, tabel AI, dan grafik — renderer visual tanpa jalur bunyi
- `ai/MathLatexRenderer.kt` (938 baris; `MathDisplayBlock/MathInlineView/RenderMathNode`): matematika dibangun dari fragmen `Text` per-glyph + `Canvas` aksen/hat/kurung. Secara visual ambisius dan rapi. Untuk TalkBack, fragemen dibaca serpihan (“x”, “2”, “+”, “1” berurutan tanpa struktur pecahan/akar), `MathDisplayBlock` adalah `horizontalScroll` tanpa `contentDescription` — padahal parser sudah menyediakan `toUnicodeFallback()` untuk teks alternatif. `FormulaRenderCard` (0 pemakaian, U-21) yang memberi penjelasan teks adalah mitigasi yang justru tidak dipakai.
- `NativeAiTable` (`AiAssistantScreen.kt:913`): pengukuran kolom cermat + hint gulir (kredit), tetapi sel adalah `RichAiText` tanpa semantik header/row — navigasi tabel TalkBack tidak ada; di fontScale besar, lebar kolom terukur ulang lewat `rememberTextMeasurer` (biaya komposisi per tabel).
- `PublicationCharts.kt` (771): 3 `Canvas` (time-series, power-curve, histogram) dengan crosshair sentuh (`detectTapGestures`/`detectHorizontalDragGestures`) — tooltip hanya visual, sumbu 10sp di Canvas, **tidak ada `semantics`/`contentDescription` ringkasan data**, tidak ada tabel data pendamping di komponennya (data hanya di grafik). `StatisticsStudioView:589` juga menggambar `matchParentSize` Canvas ekspor di atas layar (pratinjau bagus, aksesibilitas nol).

## B4. Aksesibilitas secara terukur (TalkBack, sentuh, kontras, warna-saja, fokus)

### U-09 · Semantik hampir nol; kontrol kustom tanpa peran/state — `P1` (WCAG 4.1.2)
- **`Modifier.semantics(` = 0** di seluruh kode UI. Tidak ada `heading()`, tidak ada `liveRegion`, tidak ada `stateDescription`, tidak ada `mergeDescendants` yang disengaja, tidak ada `customActions`.
- Yang benar: nav memakai `selectableGroup` + `Role.Tab`; `Switch`/`Slider` bawaan M3 memberi semantik dasar; ikon-aksi utama umumnya punya `contentDescription` (99 non-null dari 215 `contentDescription`, 116 `null` — mayoritas `null` adalah ikon dekoratif pendamping teks, yang sah; masalahnya adalah yang **informatif** ikut null, U-12).
- Yang salah secara sistematis: semua kontrol kustom berbasis `clickable/Box/Surface` berikut **tidak mengumumkan terpilih/terbuka**: `SwissSegmentedControl` (`Components.kt:101`, pilihan hanya warna thumb), `MinimalFilterPill` (81 pakai), `ServiceSegmentTab`, tab Portal, pill hari/grade/filter di semua alat, `WorkingsAccordion` (0 pakai), baris radio Onboarding. TalkBack membacanya sebagai teks yang bisa diklik, tanpa “terpilih”. Standar perbaikannya murah: `Modifier.selectable(selected, role=Role.Tab/RadioButton)` seperti yang sudah dilakukan nav bawah — samakan polanya (R-07).
- Struktur fokus: tombol bersarang di dalam klik (Akun, Akademi B3.7, Portal jadwal, ApiKeys) menempatkan 2–3 aksi dalam satu area — pengguna TalkBack harus menebak lapis mana yang aktif. Target visual terpisah secara spasial sudah bagus; yang hilang adalah **urutan & pengelompokan bunyi** (label induk yang menjelaskan anak-anaknya).
- Tidak ada urutan traversal eksplisit maupun pengelolaan fokus setelah dialog/sheet tertutup (fokus kembali ke elemen pemicu adalah perilaku default yang sering hilang setelah recomposition daftar).

### U-10 · Kontras teks lolos AA; hairline & permukaan gagal garis panduan grafis — `P2` (WCAG 1.4.3/1.4.11)
Perhitungan rasio luminansi relatif atas pasangan token yang dipakai (metode WCAG, dibulatkan):
- Teks muted terang `#61616A` di putih **6,13:1**, di `#F4F4F5` 5,58:1, di `#EAEAEF` 5,11:1; gelap `#8E8E98` di `#09090B` 6,13:1, di `#141417` 5,67:1 → **lolos AA teks normal (≥4,5:1)** di semua permukaan yang dijanjikan komentar kode.
- `onSurfaceVariant` 7,0–7,7:1; Ink 18,9:1; error terang 6,57:1, gelap 7,19:1; emerald sekunder 6,25:1; warning terang sebagai teks `#9A6700` di putih **4,87:1** — lolos tipis untuk teks normal, dan bila dipakai sebagai teks kecil (label 11,5) di atas `surfaceContainer` turun ke ±4,6:1 (masih lolos, margin-menipis di AMOLED/hemat daya dengan overlay kecerahan). Peringatan gelap `#FBBF24` 11,9:1 sangat aman.
- **Hairline 1,20:1 (terang) / 1,27:1 (gelap) / 1,33:1 (AMOLED)** dan permukaan kartu 1,09:1 tidak memenuhi panduan grafis penting 3:1 — tetapi apakah hairline adalah “informasi penting” atau dekorasi adalah keputusan desain. Laporan ini menandainya **trade-off sadar berisiko**: pembatas kelompok satu-satunya di banyak daftar (GroupedHairlineList/Linear) tak terlihat bagi low-vision. Jalan keluar yang tidak mengorbankan estetika: opsi **Kontras tinggi** di Settings yang menaikkan outline/hairline (R-10), bukan mengubah tema bawaan.
- Belum terverifikasi (butuh runtime/hitung per palet): kontras pasangan dynamic-color, semua `on*Container` dari 8 palet (beberapa token `onSecondaryContainer` gelap di atas container terang — contoh PLUM/INDIGO — tampak aman dari tabel, tetapi tidak ada test kontras otomatis; satu palet buruk cukup untuk mengunci pengguna di tema patah).

### U-11 · Status hanya-warna & live-region absen — `P2` (WCAG 1.4.1/4.1.3)
- **Titik hijau 6dp pada `RamaRecordCard`** adalah satu-satunya penanda “PDF lengkap” (`AttachmentTier.FULL_PDF`) — baris meta teksnya (penulis·tahun·jenjang·prodi) tidak menyebutkannya dengan kata. Pengguna buta-warna hijau-merah dan pengguna TalkBack sama-sama tidak menerima informasi ini. Perbaikan sebaris: teks aksesibel “PDF lengkap” pada kartu (dan label visual yang halus bila perlu).
- Sejenis: bintang favorit hub (warna warning vs outline), swatch palet terpilih (cincin + centang — ini sudah punya redundansi bentuk, kredit), indikator titik riwayat AI (7dp), deret grafik primary-vs-tertiary. Kebalikannya yang baik: status sync, asumsi `MetricHeroCard`, terverifikasi/browser selalu disertai kata.
- Tidak ada `liveRegion = Polite` untuk: selesainya sync, hasil salin, streaming AI, pindai OCR, hasil hitung alat. Bukan berarti harus mengumumkan semuanya (streaming justru jangan), tetapi **titik akhir** (selesai/gagal/tersalin) perlu satu kanal suara yang konsisten — saat ini hanya snackbar visual (U-07).

### U-12 · `contentDescription = null` — mayoritas sah, minoritas informatif yang hilang — `P2/P3`
116 dari 215 penempatan `contentDescription` bernilai `null`. Audit per konteks menunjukkan mayoritas adalah ikon dekoratif di samping teks terlihat (benar — dobel baca dihindari). Yang informatif-null yang perlu diperbaiki: ikon status di dalam `StatusBadge`/`AssumptionStrip` (strip-nya sendiri yang mati), ikon gembok/dokumen pada `AttachmentRow` (status terkunci/terunduh hanya warna + teks subtitle — teksnya sudah ada, jadi risiko rendah), ikon bertulis di kartu alat (`BentoHeroToolCard`/`GroupedToolRow` — ikon alat murni dekoratif di samping judul, sah), ikon pada baris direktori (OpenInNew dekoratif — sah), serta ikon tanpa teks pendamping pada beberapa titik pra-rilis: perlu daftar titik-per-titik, bukan angka global (R-07 menugaskan audit titik demi titik dengan TalkBack menyala, Lampiran 4).
- Sebaliknya beberapa `contentDescription` hardcoded **terlalu** terikat implementasi: `"Bookmark"` statis di detail, `"Ringkas dokumen ini"`, `"Hapus jadwal"`, label PDF seluruhnya — informasi ada, lokalisasinya tidak (U-14).

### U-13 · Target sentuh: niat 48dp kuat, eksekusi dialog/status belum — `P2` (WCAG 2.5.8 target minimum modern ≥24px CSS≈48dp adalah patokan proyek)
- Bukti niat: 199 token `heightIn(min=48.dp)`/`size(48.dp)`; hampir semua `IconButton` utama 48dp; `SmallActionChip`, `MinimalFilterPill`, `SwissSegmented`, `AccountActionPill`, chip sumber AI semua min-48. Ini **lebih baik dari kebanyakan aplikasi**.
- Celah sistematis: ±77 dari ±149 tombol M3 (`Button/TextButton/OutlinedButton`) **tidak** memasang `heightIn(min=48.dp)` dan mengandalkan default M3 (±40dp tinggi minimum reproduksi). Titik konkret yang terlihat pengguna: `SectionHeader` aksi (`Components.kt` TextButton), tombol `SyncProgressCard` Jeda/Lanjut/Batal, `ErrorStateCard` Coba Lagi, `ConfirmationDialog` kedua tombolnya, tombol dialog panduan alat, tombol lompat PDF, `TextButton` “Hapus semua” riwayat (ini sudah `heightIn 48` — contoh benar), batal/simpan berbagai `AlertDialog`. Perbaikan termurah: **satu modifier bersama** `Modifier.minTouchTarget48()` diterapkan di theme-level via `ButtonDefaults`/`TextButtonDefaults`? (M3 tidak menyediakan tema tinggi global — bungkus komponen tombol proyek sendiri, R-07.)
- Target efektif lain yang perlu runtime: swatch palet visual 44dp (tetapi kolom kliknya mencakup label → aktual ≥~64dp tinggi / 56dp lebar — **lolos**, jangan “perbaiki” membabi-buta); `StatusBadge` (non-interaktif, sah kecil); slider thumb M3 (area sentuh diperluas platform); ikon trailing di dalam `TextField` password (±40dp visual, area field lebih besar — borderline).

## B5. Adaptif & konteks layar

### U-15 · Kecil, besar, lipat, lanskap, font-besar — `P2` (dan U-01 untuk rotasi)
- **Layar sempit (<360dp)**: tipografi menyusut (maks display 27sp) dan measure 680dp tidak relevan; risiko utama adalah baris padat terpotong 1-baris (meta RAMA, judul Portal tab `LazyRow`, pill domain) — berfungsi, tetapi informasi prodi/judul panjang hilang tanpa jalan melihat penuh (judul kartu RAMA 3 baris adalah pengecualian baik).
- **Besar (≥600/≥840dp)**: rail + dua-pane hanya di RAMA & Alat. Portal, AI, Settings, Beranda tetap kolom tengah (bagus untuk dibaca, tetapi tablet terasa seperti ponsel membesar). `ToolScaffold` tanpa max-width adalah inkonsistensi terbalik: di tablet ia melebar penuh sementara induknya 760dp — hasil hitung membentang tak karuan.
- **Landscape ponsel (`maxHeight<480dp`)**: rail dipaksa (bagus), tetapi header + filter RAMA + daftar menjadi sangat sempit vertikalnya; composer AI (bar atas + daftar mode + teks bantuan + field + divider) memakan proporsi besar layar pendek; dialog formulir bergantung pada gulir internal (yang sudah ada di Akun/Jadwal, belum tentu di semua dialog alat).
- **Foldable**: tidak ada kode postur/hinge sama sekali; two-pane ≥840dp dapat tertutup engsel pada postur buku terbuka — konten di bawah engsel dapat tertutup. Tanpa perangkat dalam audit ini, ini ditandai **perlu uji runtime** (Lampiran 4), bukan temuan pasti.
- **FontScale besar (1.3× clamp chrome)**: kontrol yang di-clamp tidak membesar (U-17) sehingga tidak pecah — tetapi teks body membesar tanpa batas atas: formulir `LazyColumn` menjadi sangat panjang, `maxLines=1` di mana-mana memotong label (nav “Pengaturan” di Inggris “Settings” aman; pill domain panjang seperti “Mixed Methods (Integrasi)” akan ellipsis). Tidak ditemukan `verticalScroll` yang hilang untuk konten teks besar di layar utama (semua sudah Lazy/scroll) — titik lemahnya adalah dialog tanpa gulir (panduan alat, beberapa edit) dan `Fixed height` Canvas grafik (area plot tetap, label membesar menutupi data).

## B6. Performa yang terlihat pengguna

### U-24 · Jank UI: hitung di composition, teks terparse tiap ketukan, semua-child terkomposisi — `P1`
(Sisi non-visual counterparts di A-06/A-10; di sini hanya yang terasa di layar.)
- **StatisticsStudio**: `liveSummary` di `remember(table,…)` menghitung Pearson + t-test + **OLS multivariat** secara sinkron saat composition; seksi asumsi menghitung statistik per kolom di dalam `item` LazyColumn; setiap ketukan di field data memicu reparse (`LaunchedEffect(rawData)` → `Dispatchers.Default` untuk parse, tetapi turunannya tetap di UI). Pada dataset tempel besar, pengetikan terasa tersendat/tertunda tanpa indikator sibuk — pengguna mengira aplikasi hang. (Alat lain dengan pola sama: kalkulasi GPA di Beranda di-`remember` dengan benar — contoh baik; bedakan: yang murah boleh di composition, yang OLS tidak.)
- **RAMA detail** `verticalScroll Column`: semua attachment+teks dikomposisi sekaligus; daftar RAMA sudah Lazy (bagus) tetapi kartu melakukan `remember(titleCase)` per judul (murah) + animasi `animateItem`.
- **Kalkulator/Grafik**: Pomodoro recompose tiap detik (wajar), tetapi loop restart-per-detik menyimpang saat jank (U-3.12#20); grafik `Canvas` digambar ulang penuh pada perubahan data/policy (dapat diterima untuk ukuran ini); menyapu `LazyColumn` di dalam `verticalScroll` induk **tidak ditemukan bersarang secara ilegal** di layar utama (pola `HAS BOTH` di AcademicTools/AI/Portal/Rama/Settings terbukti adalah cabang terpisah (empty-state scroll vs list) — dilaporkan sebagai *sudah diperiksa, bukan bug*, agar tim tidak “memperbaiki” yang tidak rusak).
- Startup terlihat: DB+FTS sinkron, vault dekripsi di init, aset dibaca, lalu spinner tanpa brand (A-10/U-05). Tidak ada baseline profile → cold-start pertama dan scrolling awal membayar biaya kompilasi JIT penuh. `testTag` 187 buah tanpa test UI adalah biaya nol runtime yang sayang — manfaatkan atau kurangi (U-22).

## B7. Bahasa & isi (i18n/copy)

### U-14 · Resource paritas sempurna; implementasi UI separuh jalan — `P1`
- `values/strings.xml` = `values-en/strings.xml` = **419 string, selisih nama 0, mismatch placeholder 0** (terverifikasi parser). Ini fondasi yang harus dijaga dengan test/CI (R-11).
- Tetapi di kode: **±397 `Text("…")` literal** di UI (fitur+design+navigasi). Hanya **16 dari 32 file fitur** yang memakai `stringResource` sama sekali. File dengan **0** `stringResource` (seluruhnya literal ID): `CitationAndWritingViews, JournalMultiSourceView, MobileThesisUtilsView, OpenDataAndNewsViews, PowerAndMetaSuiteView, QualExtendedAndMixedViews, QualMixedExtensionsView, ResearchMapsView, SampleSizeToolView, SamplingExtrasView, SlrAndQualitativeViews, StatisticsStudioView, StudentToolsViews, AiHistorySheet` (14 file — alat-alat inilah yang mode Inggrisnya tetap Indonesia). Ditambah pola cabang manual `if (isEnglish) "…" else "…"` di `SettingsScreen` (28 titik), `HomeScreen` (7), `AcademicToolsScreen` (5), `CampusUtilitySubViews` (4).
- Konsekuensi pengguna: saklar bahasa di Settings menjanjikan EN, tetapi membuka Alat mana pun (selain GPA/Cache/Directory yang sebagian) mengembalikan UI Indonesia. Ini defect kepercayaan, bukan sekadar lokalisasi tertunda.
- Format angka/tanggal: campuran `Locale.US` untuk desimal di semua bahasa (titik vs koma ID), `SimpleDateFormat` manual di Beranda/AI-history dengan locale derivasi saklar yang berbeda-beda. Satu helper `formatDecimal/formatDate` mengikuti `settings.language` akan menutup kelas bug ini.
- Copy jargon: badge `VERIFIED/OFFLINE/API/BYOK`, “ROI/RoB/MM A T”, “MiB”, “Rows/Cols”, nama model AI — tanpa glosarium baris-pertama untuk mahasiswa tahun pertama. Bukan kesalahan fatal; tetapi `guideText` per alat (dialog info) adalah tempat seharusnya dan dialognya sendiri berisiko terpotong (B3.5).

## B8. Uji UI & dokumentasi desain

### U-22 · 187 testTag tanpa test; 0 Preview — `P2`
- `testTag` produksi: 187 di 29 file (terbaik: Components & ToolScaffold selalu bertag). Pemakaiannya di test: **0** (`onNodeWithTag` nihil di `app/src`). `androidTest` hanya template package-assert; dependensi `ui-test-junit4` tidak dijalankan.
- `@Preview` = **0 di seluruh repo** meskipun ada 143 composable dan 8 palet × 4 mode. Tema tidak pernah “dilihat” bersama dalam satu layar — kombinasi palet/dark/AMOLED/fontScale besar hanya bisa ditemukan lewat menjalankan aplikasi.
- Rekomendasi bukan “tulis 187 test UI”, melainkan rantai kecil: screenshot/preview matrix untuk design system + smoke test UI untuk 5 alur inti (onboarding→Beranda, cari RAMA→detail, tambah jadwal, hitung GPA, kirim AI) memakai testTag yang sudah ada (R-11).

### U-25 · `DESIGN.md` repo vs kode: janji vs bukti — `P3` (dokumentasi desain)
`DESIGN.md` menjanjikan: kanvas Quiet, ink+emerald signal, Plus Jakarta + Lora terbatas di judul RAMA, tabular numbers, skala adaptif fontScale clamp, anti-slop (tanpa hero slab, tanpa ALL-CAPS spam, tanpa warning bertumpuk, tanpa card-in-card, tanpa pill navigasi M3/underlined tab), target 48dp semua, truncate 1-baris, measure 680dp. Bukti:
- ✅ Kanvas/ink/emerald, Lora terbatas, tabular pada GPA, measure 680 (sebagian), anti hero-slab terbukti.
- ⚠️ “48dp semua” belum (dialog/status, U-13). ⚠️ “tanpa warning bertumpuk” dilanggar potensial di Detail RAMA (OCR+ sesi). ⚠️ “tanpa underline tab” — Portal justru underline kustom (secara semangat berbeda dari `ScrollableTabRow` M3 yang dilarang, tetapi tetap pola yang diklaim dihindari). ⚠️ “tanpa pill nav” terpenuhi (nav flat). ❌ “NavigationBar/Rail adaptif” di README/docs tidak ada di kode (U-04). ❌ Skala tipografi adaptif dibatalkan override `.sp` (U-17).
- Perbarui `DESIGN.md` menjadi spesifikasi yang dapat diuji (token radius resmi, daftar komponen resmi-mati, aturan state formulir) atau turunkan janji yang tidak ditegakkan (R-12).

---
---

# BAGIAN C — DAFTAR PERBAIKAN TERURUT NILAI TERTINGGI (gabungan A + B)

> Urutan ini adalah **urutan kerja yang disarankan**, bukan urutan bab. Setiap item: apa, di mana, kenapa penting, upaya kasar (`S` ≈ <½ hari, `M` ≈ 1–3 hari, `L` ≈ >3 hari untuk satu pengembang yang familier dengan repo).

| ID | Perbaikan | File kunci | Kenapa paling penting | Upaya |
|---|---|---|---|---|
| **R-01** | Kunci rilis: `isMinifyEnabled=true` + uji R8, signing dari `keystore.properties`/env tanpa fallback tak aman, tambah `app/google-services.json`, `*.jks`, `keystore.properties` ke `.gitignore`, tambah GitHub Actions (test JVM + lint + cek paritas strings + cek header lisensi). | `app/build.gradle.kts:53,91`, `.gitignore` | Tanpa ini, APK bocor kode penuh, kunci bisa ter-commit, dan tidak ada gerbang regresi apa pun. | M |
| **R-02** | Satu HTTP client: migrasikan 6 bypass ke `HttpClientFactory` (atau turunkan jadi core client bersama), hapus `followRedirects(true)`, batasi body di semua jalur, pindahkan `api_key` dari query ke header, perbaiki `LogRedactor` untuk `api_key=`. | file-file A-03 | Menutup SSRF/OOM/bocor-kunci sekaligus; menyelaraskan kode dengan klaim docs/ADR. | L |
| **R-03** | Perbaiki bug data RAMA: pertahankan `localPath` saat persist attachment (jangan delete+reinsert buta), hitung ulang `fromDatestamp` dari checkpoint saat restart token, normalisasi `datestampUtc` saat parsing. Tambah test regresi resync. | `rama/RamaRepository.kt:374,580,646`, `database/Entities.kt` | Menghentikan kerusakan senyap atas unduhan pengguna di setiap sinkron ulang. | M |
| **R-04** | Jadikan App Lock jujur: gagal biometrik = **tetap terkunci** dengan pesan + jalan keluar eksplisit (atau nonaktifkan klaim), pertimbangkan `CryptoObject` bila ingin proteksi kripto; tambahkan subteks konsekuensi di Settings (App Lock/FLAG_SECURE/HTTP) dan pesan gagal/coba-lagi di layar kunci. | `com/example/MainActivity.kt:68`, `SettingsScreen.kt`, `UnimalOneApp.kt` lock | Menghapus rasa aman palsu pada fitur kepercayaan tertinggi. | M |
| **R-05** | **State formulir tidak hilang.** Angkat state alat ke registry/ViewModel per-alat yang selamat dari rotasi + pindah sub-tab; tambahkan `rememberSaveable` untuk tab/gulir/draf murah (prompt AI, posisi PDF, query hub, tab Portal); beri RAMA-detail argumen rute (OAI ID) + restore dari DB, bukan hanya VM. Target minimum Fase 1: SampleSize, Stats rawData, AI prompt, PDF page/zoom, Portal tab, `activeTool`. | `AcademicToolsScreen.kt:357`, semua view alat, `UnimalOneApp.kt RAMA_DETAIL` | Keluhan UX #1 yang dapat direproduksi siapa pun (putar layar → kerja lenyap). | L (bertahap, mulai Fase 1 M) |
| **R-06** | Formulir ramah keyboard di semua alat: `imePadding` di permukaan layar/dialog, `KeyboardType` numerik/URL/password mengikuti pola `SampleSizeToolView`, `ImeAction` Next/Done/Search + tindakan, `FocusRequester` untuk field pertama & gulir-ke-field-aktif, pesan validasi **di dekat field** (bukan senyap, bukan hanya warna). | `SampleSizeToolView.kt` (acuan), 159 TextField lain | Mengubah separuh keluhan “bingung mengisi” menjadi perilaku standar Android. | L (pola + bagikan per alat) |
| **R-07** | Samakan semantik kontrol kustom: `selectable(role=Tab/RadioButton)` untuk segmented/pill/tab/radio, `heading()` untuk judul seksi, `liveRegion` untuk selesai/gagal/tersalin, kurangi nested-click (pisahkan baris dari tombol anak dengan label induk), terapkan min-48dp di semua tombol M3 via komponen tombol proyek. Audit `contentDescription` informatif-null titik-per-titik dengan TalkBack. | `design/Components.kt`, `ToolDesignSystem.kt`, `Settings/Portal/Accounts` | TalkBack saat ini tidak bisa menjawab “apa yang terpilih / di mana saya” di separuh kontrol. | L |
| **R-08** | Destruktif yang aman: konfirmasi untuk hapus akun/kredensial/skenario/kode/peserta/jadwal/kunci-API/kosongkan-data; pertimbangkan **undo via snackbar** untuk kelas data riset (skenario, kode, jadwal) alih-alih dialog yang melelahkan. Tambah `SnackbarResult` handling di host global. | situs U-06 | Satu sentuhan keliru tidak lagi menghapus kerja riset. | M |
| **R-09** | Rapikan viewer & canvas yang kini yatim-akses: PDF pertahankan halaman/zoom (termasuk R-05), jelaskan gestur ketuk (legenda sekali jalan), pisahkan chrome PDF/Gambar, beri alternatif teks untuk halaman (minimal ringkasan + pencarian yang jujur soal PDF terkompresi), tombol reset-view untuk ResearchMaps (dan clamp pan), `contentDescription` ringkasan untuk grafik `PublicationCharts`/peta, teks alternatif unicode untuk `MathDisplayBlock`. | `PdfViewerDialog.kt`, `ResearchMapsView.kt:514`, `PublicationCharts.kt`, `MathLatexRenderer.kt:535` | Konten inti (skripsi, grafik, rumus) saat ini hanya bisa dikonsumsi mata sehat. | L |
| **R-10** | Validasi & selesaikan tema: putuskan nasib token primer palet (pakai atau hapus), uji kontras otomatis 8 palet×mode (+dynamic) di CI, samakan `windowBackground` dengan kanvas gelap, tambah opsi Kontras Tinggi, tegakkan token radius/bentuk (kurangi liar), rapikan pemakaian ikon ke `UnimalIcons`+skala, samakan metafora bintang/pin. | `design/UnimalTheme.kt`, `values/colors.xml`, `IconSystem.kt` | Tema adalah janji produk di Settings; saat ini ia setengah bohong dan tidak teruji. | M–L |
| **R-11** | Bahasa selesai & teruji: migrasikan 14 file 0-`stringResource` + cabang manual ke `strings.xml` ID/EN, satu helper format angka/tanggal lokal, tambah CI-check paritas (sudah 419=419 — kunci agar tak regresi), tulis smoke/UI test pertama memakai 187 testTag yang sudah ada + matrix `@Preview` (palet×mode×fontScale) untuk design system. | file U-14, `app/src/androidTest` | Saklar bahasa yang setengah jalan mengikis kepercayaan; testTag tanpa test adalah investasi menggantung. | L (bertahap per file) |
| **R-12** | Bersihkan yang mati & selaraskan docs: hapus UI yatim (`JournalSearchToolView`, `CitationGeneratorToolView`) atau tandai legacy resmi, putuskan `OpenDataSearchToolView`; hidupkan atau hapus komponen design-system 0-pakai; hapus/arsip tema template ungu; tulis ulang `docs/` dari stub menjadi spec yang sesuai kode (hapus klaim single-client/nav-M3), perbaiki `.agents/skills` (tukar-balik architecture/security, luruskan name antislop, pulihkan references yang hilang atau hapus tautannya), deduplikasi `public/assets/aistudio`. | file U-21/B3.12, `docs/`, `.agents/skills/` | Mengurangi kebingungan kontributor berikutnya — termasuk agen AI yang memuat skill. | M |

---

# BAGIAN D — ROADMAP PERBAIKAN BERSAMA (bertahap, dapat dihentikan di setiap fase)

### Fase 0 — Berhenti berdarah (0,5–1 hari kerja tim kecil)
R-01 (`.gitignore` signing + R8 dicoba + CI minimal test/lint/paritas) · R-03 bug `localPath` · matikan `followRedirects(true)` di titik paling terbuka bila migrasi penuh belum sempat (R-02 tahap darurat). **Kriteria selesai:** APK rilis ter-build dengan R8 menyala di perangkat uji; resync RAMA tidak lagi memutus tautan unduhan pada uji manual.

### Fase 1 — Kehilangan data & keyboard (pola dulu, lalu gulung per alat)
R-05 Fase 1 (registry state per-alat untuk SampleSize/Stats/AI/PDF) · R-06 pola (`imePadding` + keyboard type + fokus) diterapkan **pertama di SampleSize/Stats/Portal-jadwal/Akun** sebagai acuan, lalu digulung. R-08 untuk hapus data & “Kosongkan”. **Kriteria selesai:** rotasi di tengah pengisian SampleSize & Stats mempertahankan isi; pindah sub-tab tidak menghapus; keyboard numerik muncul di field numerik yang diuji.

### Fase 2 — A11y yang terukur
R-07 (semantik segmented/pill/tab/radio, heading, live-region titik akhir, min-48 tombol) · titik-hijau-RAMA menjadi kata · konfirmasi/undo (R-08 lengkap). **Kriteria selesai:** walkthrough TalkBack (Lampiran 4) untuk 5 alur inti tanpa berhenti di kontrol bisu.

### Fase 3 — Viewer, grafik, rumus bisa dikonsumsi non-visual
R-09. **Kriteria selesai:** PDF halaman/zoom selamat dari rotasi; ResearchMaps punya reset; grafik utama punya ringkasan teks/TalkBack bisa melewatinya.

### Fase 4 — Tema & bahasa tuntas
R-10 (token primer diputuskan, test kontras CI, kontras-tinggi) · R-11 (14 file ke resources, helper format). **Kriteria selesai:** mode EN penuh di semua 22 alat (uji manual checklist per alat); CI merah bila string ID/EN tak paritas.

### Fase 5 — Test & preview matrix
R-11 tahap dua: 5 smoke UI + preview matrix palet/mode/fontScale; pertahankan 187 testTag (atau pangkas dengan sengaja). **Kriteria selesai:** PR yang mematahkan alur inti tertahan CI.

### Fase 6 — Bersih-bersih
R-02 penuh (satu HTTP client) bila belum Fase 0 · R-12 (docs/skills/duplikat/UI yatim/tema template) · baseline profile + pengukuran startup jujur (A-10). **Kriteria selesai:** `grep followRedirects(true)` kosong; docs tidak lagi mengklaim yang bukan kode.

> Catatan pengerjaan bersama: kerjakan per **satu alat per PR** untuk R-05/R-06/R-11 (pola sama, risiko kecil), tetapi kerjakan R-01/R-02/R-03 sebagai PR terpisah lebih dulu karena menyentuh rilis/data. Setiap PR UI wajib menyertakan: tangkapan sebelum/sesudah, catatan uji TalkBack (atau “belum diuji, lihat Lampiran 4”), dan pembaruan `testTag` bila memindah kontrol.

---

# BAGIAN E — YANG SUDAH BENAR (pertahankan saat memperbaiki)

1. **Jalur utama jaringan & validator** (`HttpClientFactory`, `UrlSecurityValidator`, parser OAI streaming diperkeras, batas body/redirect) — ini fondasi yang membuat R-02 tinggal migrasi, bukan mulai dari nol.
2. **Primitif kripto vault** (Keystore AES-GCM, IV acak) + DAO parameterized + FTS sanitize + `allowBackup=false` + FileProvider sempit + **tanpa WebView** (Custom Tabs) — permukaan web yang kecil adalah keputusan keamanan bagus untuk aplikasi kampus.
3. **Mesin hitung & kalender akademik** beserta test nilai eksternal (OLS/dll, retake, konflik half-open) — jangan refactor tanpa menjalankan test nilai referensi itu.
4. **Identitas Quiet Swiss yang disengaja** (kanvas netral, hairline, Lora untuk judul karya, tabular numbers, flat tanpa hero slab) — masalah laporan ini adalah **penegakan token-nya**, bukan arahnya. Ganti radius/ikon seperlunya, jangan ganti kepribadian.
5. **Paritas strings 419=419** dan **kepatuhan header lisensi 100%** — keduanya langka untuk proyek sebesar ini; kunci dengan CI (R-11/R-01) agar tidak regresi.
6. **testTag UI, pola bounded-import Portal (256 KB), pola bounded-read yang sudah ada di jalur AI/RSS, `KeyboardType` SampleSize, `imePadding`+SelectionContainer+link-sumber AI layar penuh, import Stats dengan pesan hitungan, validasi formulir jadwal Portal** — jadikan pola-pola ini “resmi” di `design/`/theme helpers agar semua layar meniru yang terbaik yang sudah ada di rumah sendiri.
7. **Data contoh sintetis berlabel & terdisclose ke AI** (`isSampleData`, banner, watermark ekspor) + kejujuran Portal `UNVERIFIED_DEFAULT` (tidak mengarang parser KRS) — kejujuran produk yang patut dipertahankan melawan tekanan “tampilkan saja sesuatu”.

---
---

# LAMPIRAN 1 — Inventaris UI 100% (42 file)

Metrik per file fitur (design/navigation/`MainActivity`/template diringkas di bawah tabel). `TextLit` = literal `Text("…")` (tidak termasuk variabel/format); `strRes` = kemunculan `stringResource`; `cdNull/total` = `contentDescription` di UI file itu; `mut` = deklarasi state `mutable*StateOf`; `save` = `rememberSaveable` (**0 di semua file** — kolom ini selalu 0, dipertahankan sebagai bukti); `KB` = `KeyboardOptions`; `ime` = `imePadding` (**hanya AiAssistantScreen** di fitur).

| File | Baris | @Comp | TextLit | strRes | cdNull/tot | mut | Lazy | TF | KB | ime | testTag |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `feature/AcademicToolsScreen.kt` | 1108 | 5 | 1 | 42 | 7/9 | 22 | 2 (+AnimatedContent hub/detail) | 6 | 0 | 0 | banyak |
| `feature/AccountsSheet.kt` | 660 | 4 | 1 | 24 | 6/10 | 9 | 0 (verticalScroll sheet) | 3 | 2 | 0 | banyak |
| `feature/AiAssistantScreen.kt` | 1107 | 7 | 0 | 10 | 2/8 | 4 | 4 | 1 | 0 | **2** | banyak |
| `feature/AiHistorySheet.kt` | 433 | 3 | 4 | **0** | 1/3 | 3 | 2 (1 maks 460dp) | 0 | 0 | 0 | filter/clear |
| `feature/AiToolBottomSheet.kt` | 306 | 1 | 0 | 13 | 1/4 | 5 | 2 (list maks 300dp) | 1 | 0 | 0 | input/send |
| `feature/ApiKeysSettingsDialog.kt` | 270 | 1 | 0 | 15 | 2/4 | 3 (+stateMap) | 0 (verticalScroll) | 1 | 0 | 0 | done |
| `feature/CampusUtilitySubViews.kt` | 501 | 4 | 0 | 17 | 3/6 | 5 | 5 | 4 | 0 | 0 | 5 |
| `feature/CitationAndWritingViews.kt` | 718 | 3 | 28 | **0** | 4/9 | 35 | 4 | 23 | 0 | 0 | 2 |
| `feature/HomeScreen.kt` | 621 | 3 | 0 | 18 | 6/9 | 0 | 2 | 0 | — | 0 (nav inset di shell) | kunci |
| `feature/JournalMultiSourceView.kt` | 850 | 3 | 10 | **0** | 5/7 | 19 | 2 | 3 | 0 | 0 | 2 |
| `feature/MobileThesisUtilsView.kt` | 539 | 1 | 11 | **0** | 5/6 | 15 | 2 | 4 | 0 | 0 | 5 |
| `feature/OnboardingScreen.kt` | 340 | 1 | 0 | 17 | 1/2 | 5 | 0 (verticalScroll) | 0 | — | safeDrawing | 4 |
| `feature/OpenDataAndNewsViews.kt` | 680 | 3 | 21 | **0** | 4/8 | 37 | 8 | 7 | 0 | 0 | **0** |
| `feature/PdfViewerDialog.kt` | 1134 | 3 | 4 | **0** | 0/14 | 23 | 2 | 2 | **3** | 0 | banyak |
| `feature/PortalScheduleWidgets.kt` | 321 | 2 | 0 | 7 | 0/0 | 3 | 0 (hScroll grid) | 1 | 0 | 0 | diagnostik |
| `feature/PortalScreen.kt` | 880 | 1 (+dialog) | 6 | 33 | 4/8 | 13 | 4 | 6 | 0 | 0 | banyak |
| `feature/PowerAndMetaSuiteView.kt` | 335 | 1 | 12 | **0** | 2/2 | 20 | 2 | 13 | 0 | 0 | 3 |
| `feature/PublicationCharts.kt` | 771 | 4 | 0 | **0** | 0/0 | 2 | 0 (Canvas×3) | 0 | — | 0 | 0 |
| `feature/PublicationExportSheet.kt` | 336 | 1 | 0 | 16 | 3/3 | 7 | 0 (v/h scroll) | 0 | — | 0 | ekspor |
| `feature/QualExtendedAndMixedViews.kt` | 547 | 2 | 20 | **0** | 3/5 | 29 | 3 | 17 | 0 | 0 | 7 |
| `feature/QualMixedExtensionsView.kt` | 382 | 3 | 21 | **0** | 4/5 | 18 | 0 | 13 | 0 | 0 | 3 |
| `feature/RamaScreens.kt` | 1212 | 5 | 0 | 64 | 7/14 | 4 | 4 (+detail verticalScroll) | 1 | 0 | 0 | lengkap |
| `feature/ResearchMapsView.kt` | 620 | 3 | 2 | **0** | 3/4 | 14 | 2 | 1 | 0 | 0 | 5 |
| `feature/ResearchToolsViewModel.kt` | 186 | 0 | — | — | — | (VM) | — | — | — | — | — |
| `feature/SampleSizeToolView.kt` | 573 | 1 | 12 | **0** | 1/1 | 17 | 2 | 13 | **14** | 0 | 4 |
| `feature/SamplingExtrasView.kt` | 442 | 1 | 12 | **0** | 2/4 | 20 | 5 | 11 | 0 | 0 | **0** |
| `feature/ScannerOcrDialog.kt` | 467 | 2 | 0 | 11 | 3/4 | 7 | 0 (verticalScroll) | 1 | 0 | 0 | dialog |
| `feature/SettingsScreen.kt` | 726 | 6 | 0 | 28 | 2/3 | 5 | 2 | 0 | — | 0 | banyak |
| `feature/SlrAndQualitativeViews.kt` | 772 | 5 | 18 | **0** | 3/3 | 30 | 9 | 8 | 0 | 0 | **0** |
| `feature/StatisticsStudioView.kt` | 636 | 1 | 9 | **0** | 3/4 | 14 | 6 | 3 | 0 | 0 | 10 |
| `feature/StudentToolsViews.kt` | 1610 | 7 | 20 | **0** | 11/14 | 36 | 10 | 13 | 3 | 0 | 10 |
| `feature/UnimalViewModel.kt` | 1389 | 0 | — | — | — | (VM god-object) | — | — | — | — | — |
| `design/Components.kt` | 1100 | 23 | campur | campur | campur | — | — | — | — | — | sync/kartu/dialog |
| `design/ToolDesignSystem.kt` | 747 | 19 | campur | dominan | dominan | — | — | — | — | — | scaffold lengkap |
| `design/IconSystem.kt` | 165 | 1 | — | — | — | — | — | — | — | — | — |
| `design/UnimalTheme.kt` | 817 | 4 | — | — | — | — | — | — | — | — | — |
| `navigation/UnimalOneApp.kt` | 866 | 1 | 0 | banyak | back/states | lock/sheet | — | — | — | nav/safe | nav_* |
| `com/example/MainActivity.kt` | 94 | 0 | — | — | — | — | — | — | — | edge-to-edge | — |
| `com/example/ui/theme/*` (3 file) | 126 | 1 | template ungu mati | — | — | — | — | — | — | — | — |
| `ai/MathLatexRenderer.kt` (bagian UI) | 938 file | 4 UI | glyph fragments | — | Canvas/Text | — | hScroll display | — | — | — | — |

**Daftar composable (143)** — nama terverifikasi per file sudah tercantum dalam audit (mis. `HomeScreen/SummaryTile/GroupedActionRow`; `RamaListScreen/RamaDetailScreen/CitationPill/CascadingRamaFilters/FilterDropdownBox`; `PortalScreen/WeeklyScheduleGrid/PortalTomlDiagnosticCard`; `AcademicToolsScreen/renderToolDetail/ToolsHubExpressiveView/BentoHeroToolCard/GroupedToolRow`; `AiAssistantScreen/UserMessageBubble/AssistantMessageBlock/SuggestionPill/RichAiText/RichAiSingleLine/NativeAiTable`; `AiHistorySheet/RecentAiHistoryPreview/AiHistoryRowCard`; `AiAssistantBottomSheet`; `AccountsManagerSheet/ServiceSegmentTab/AccountActionPill/AccountEditorDialog`; `ApiKeysSettingsDialog`; `GpaCalculatorSubView/TargetGpaSubView/CampusDirectorySubView/CacheManagementSubView`; `CitationBuilderEnhancedView/BooleanTranslatorView/AcademicWritingToolView`; `JournalMultiSourceView/ArticleMultiCard/SmallActionChip`; `MobileThesisUtilsView`; `OpenDataExtendedHubView/TransparencyCard/ResearchNewsRssView`; `PdfViewerDialog/PdfPageCard/ImagePreviewDialog`; `PowerAndMetaSuiteView`; `PublicationTimeSeriesChart/LegendSwatch/PublicationPowerCurveChart/PublicationHistogramChart`; `PublicationExportDialog`; `QualitativeL1ToL8View/MixedMethodsSuiteView`; `ParticipantAnonymizerSection/FrameworkAndTriangulationSection/AlignmentAndNarrativeSection`; `ResearchMapsView/MetricChip/InteractiveNetworkCanvas`; `SampleSizeToolView`; `SamplingEnhancedSuiteView`; `ScannerOcrDialog/LiveCameraPreview`; `SettingsScreen/SettingsGroup/GroupDivider/SettingsToggleRow/SettingsChevronRow`; `SlrScreeningToolView/QualitativeStudioView/QualitativeToolsContent/StatPill/NumPairRow`; `StatisticsStudioView`; `JournalSearchToolView/OpenDataSearchToolView/CompactOptionDropdown/StatMiniCard/CitationGeneratorToolView/PomodoroTimerToolView/DescriptiveStatsToolView`; design: `SwissSegmentedControl/MinimalFilterPill/PrimaryInkButton/GroupedHairlineList/QuietSwitch/AccountMonogram/StaggeredEntrance/ExpressiveBackButton/ScrollToTopFab/AnimatedBookmarkIconButton/StatusBadge/SectionHeader/SecureWarningBanner/EmptyStateCard/LoadingStateCard/ErrorStateCard/SyncProgressCard/RamaRecordCard/AttachmentRow/ConfirmationDialog/UnimalBrandMark/ToolAccentDomain.accentColor+containerColor/ToolScaffold/AiToolChip/VerifiedBadge/ToolInputCard/MetricHeroCard/FormulaRenderCard/AssumptionStrip/WorkingsAccordion/SampleDataBanner/EmptyToolState/ErrorRetryState/SwissSpacer/SwissHSpacer/SwissSectionLabel/ClampedChromeDensity/UnimalOneTheme`; shell: `UnimalOneApp`; math: `MathDisplayBlock/MathInlineView/RenderMathNode/TallDelimiter`; bridge: `PublishAiContext`; sample: `RegisterSampleHandler`). Tidak ada composable UI di luar daftar ini di HEAD.

# LAMPIRAN 2 — Matriks bahasa per file (ringkas U-14)

- **Patuh resource (dominan `stringResource`)**: `UnimalOneApp, RamaScreens, PortalScreen, PortalScheduleWidgets, HomeScreen, SettingsScreen*, AcademicToolsScreen, AccountsSheet, AiAssistantScreen (parsial), AiToolBottomSheet, ApiKeysSettingsDialog, CampusUtilitySubViews, OnboardingScreen, PublicationExportSheet, ScannerOcrDialog, ToolDesignSystem`. (*Settings memakai 28 cabang manual di samping resource.)
- **0 resource — mode EN tetap ID**: 14 file ditandai **0** di Lampiran 1 (`CitationAndWritingViews` 28 literal, `QualMixedExtensionsView` 21, `OpenDataAndNewsViews` 21, `QualExtendedAndMixedViews` 20, `StudentToolsViews` 20, `SlrAndQualitativeViews` 18, PowerMeta/SampleSize/SamplingExtras ±12, dsb) + `AiHistorySheet` + `PdfViewerDialog` (label viewer) + `PublicationCharts` (sumbu/caption Canvas).
- **Hardcoded ID di file patuh** (sampel): Onboarding (`"dari 3"`, `"Privasi lokal"`), Home (`"Belum diisi"` dst), Settings (`"$count akun"`, lisensi), Accounts (`"Masuk/Keluar"`, status sesi), Portal (`"Waktu belum lengkap"`, `"Belum ada jadwal lokal"`…), AcademicTools (`"Semester"`), AiAssistant (`"Menyusun jawaban…"`, `"Geser tabel…"`).
- **Semua `contentDescription` hardcoded** yang ditemukan: `filter "Pilih $label"` (Rama), password visibility (Akun), riwayat/henti AI, “Buka sumber/Salin”, PDF viewer (14 label), Pomodoro (`"Reset timer"/"Lewat fase"`), scan OCR (`"Scan OCR tabel"`), hapus jadwal/kode.

# LAMPIRAN 3 — Metrik statis UI (dapat direproduksi dengan grep)

| Metrik | Hasil |
|---|---|
| `@Composable` | 143 |
| `mutableStateOf` family / `remember{` / `rememberSaveable` / `SavedStateHandle` | 397 / 396 / **0** / **0** |
| `Text("` literal (fitur+design+nav) | ±397 |
| `stringResource` kemunculan | 343 (16/32 file fitur memilikinya) |
| `contentDescription` (total UI) | 215 total, 116 `null` |
| `Modifier.semantics` / `@Preview` / `PullToRefresh` / `nestedScroll` / `FocusRequester` | **0 / 0 / 0 / 0 / 0** |
| `collectAsStateWithLifecycle` | 50 panggilan nyata (37 di root `UnimalOneApp` — pola yang benar, pertahankan) |
| `LazyColumn` / `LazyRow` / `LazyVerticalGrid` | 73 / 11 / **0** (grid tidak ada — hub memakai daftar berkelompok, bukan grid, meskipun testTag bernama `tools_hub_grid`) |
| `items(` dengan `key` eksplisit | mayoritas daftar utama berkey stabil (RAMA, AI, Jurnal, OpenData); pengecualian rapuh: hashCode keys (MobileThesisUtils, Slr) |
| `verticalScroll` / `horizontalScroll` | 22 / 45 |
| `TextField` / `KeyboardOptions` / `KeyboardActions` | 159 / 46 titik (hanya SampleSize penuh) / 2 titik Search |
| `IconButton` / `Button` family | 59 / ±149 (hanya ±72 memasang min-48 eksplisit berdekatan) |
| `RoundedCornerShape(` / literal `.dp` / `.sp` | 452 / 2.245 / 76 |
| `Color(0x` | 362 (341 di `UnimalTheme.kt`, 12 di `ToolDesignSystem`, 5 ResearchMaps termasuk palet Okabe-Ito, 4 PdfViewer) |
| Animasi (`animate*`/Visibility/tween/spring) | 59 titik; cek reduced-motion **0** |
| Haptic | 16 kemunculan di 4 situs |
| Snackbar/Toast | 1 host global, `showSnackbar` polos; `Toast` 0 |
| `AlertDialog` / `ModalBottomSheet` / `Dialog` | 15 / 13 / 3 |
| `Canvas(` | 9 situs (Charts×3, Maps, Stats preview, Export, Pomodoro, Math accents) |
| `testTag` (produksi) / pemakaian di test | 187 / **0** |
| `BackHandler` | 6 (Onboarding, Portal tab, Tools hub) |

# LAMPIRAN 4 — Checklist verifikasi runtime (wajib dilakukan di perangkat — belum terbukti dalam audit statis ini)

Kerjakan berurutan; tandai `[ ] → [x]` + tanggal/perangkat. Item yang gagal langsung menjadi temuan baru dengan ID di atas bila perilakunya cocok.

**Emulator/perangkat:**
- [ ] Cold-start mode gelap & AMOLED: tidak ada kedipan terang; splash spinner berlabel; ukur waktu sampai Beranda interaktif (bandingkan klaim `reportFullyDrawn`).
- [ ] Rotasi di tengah: SampleSize (isi semua field), Stats (data+tab), AI (draf+gulir), RAMA detail (posisi+zoom tak berlaku), PDF (halaman+zoom+mode malam), Portal (tab+dialog jadwal terbuka), Settings (slider tertahan).
- [ ] Process-death: isi alat → Home → paksa stop/background lama → buka kembali (detail RAMA, posisi PDF).
- [ ] Keyboard: tiap formulir alat + semua dialog — field aktif terlihat? Tombol simpan/kirim terlihat? `Done/Search` bekerja? Gulir otomatis?
- [ ] FontScale 1,3 & 0,85 + bahasa EN: tidak ada label penting terpotong tanpa jalan lain; mode EN tidak menampilkan Indonesia (periksa 14 file Lampiran 2).
- [ ] TalkBack walkthrough 5 alur inti (onboarding→Beranda; cari RAMA→detail→unduh; tambah jadwal→konflik; GPA→target; AI kirim→sumber→salin): umumkan terpilih pada segmen/pill/tab, judul-judul, selesai/gagal/tersalin, grafik/tabel/math ditelusuri bermakna?
- [ ] Sentuh: ukur semua tombol dialog/status (U-13) pada perangkat nyata; uji ikon PDF 6-tombol di 360dp.
- [ ] Kontras luar ruangan: hairline/kartu di bawah sinar terang; tiap palet (8) × mode (4) spot-check teks kecil warning/muted.
- [ ] Landscape pendek & tablet ≥840dp & ( bila ada) foldable: RAMA two-pane di engsel, AI composer, grid Portal, dialog panduan panjang.
- [ ] Jank: ketik di Stats dengan dataset 1.000+ baris; gulir RAMA detail tebal; streaming AI panjang sambil menggulir ke atas; impor XLSX/BibTeX besar (freeze? progres? bisa batal?).
- [ ] Gestur: PDF (ketuk vs double-tap vs cubit), ResearchMaps (pan keluar lalu pulang), tabel AI (geser dalam gulir vertikal), bottom-sheet dengan keyboard.
- [ ] Skenario destruktif: hapus akun/skenario/jadwal/kunci & kosongkan Stats — ada konfirmasi/undo? Snackbar terlihat dari atas dialog?

**Otomatisasi yang disarankan sesudahnya:** matrix Preview (8 palet × {terang,gelap,AMOLED} × fontScale {0,85;1,0;1,3}) sebagai gerbang visual; test kontras token; smoke UI 5 alur memakai testTag existing.

---

## Penutup & cara melanjutkan bersama

Laporan ini sengaja panjang karena diminta **total dan tidak parsial**: audit umum (Bagian A) dan audit UI/UX 100% (Bagian B) digabung menjadi satu dokumen rujukan (`docs/audit/LAPORAN-AUDIT-TOTAL-UNIMAL-ONE.md`) dengan **Bagian C sebagai daftar kerja terurut** dan **Bagian D sebagai roadmap bertahap**. Urutan yang paling disarankan untuk sesi kerja bersama berikutnya adalah **Fase 0 (R-01 + R-03) → R-04 → Fase 1 (R-05/R-06 pola di dua alat acuan)** — berhenti di mana pun di antara itu sudah menaikkan keamanan pengguna secara nyata, tanpa menuntut rewrite.

Tidak ada file kode produksi yang diubah oleh audit ini. Setiap nomor baris dapat diverifikasi di commit `627169b` pada branch `arena/86a39b2b-android-rama`. Bila satu temuan ternyata sudah diperbaiki di commit sesudahnya, tandai ID-nya di dokumen ini (mis. `A-03 — selesai di <sha>`) agar laporan tetap menjadi catatan hidup, bukan fosil.
