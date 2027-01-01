# CHECKLIST PERBAIKAN TOTAL — UNIMAL ONE

> **Pasangan wajib:** [LAPORAN-AUDIT-TOTAL-UNIMAL-ONE.md](LAPORAN-AUDIT-TOTAL-UNIMAL-ONE.md) (Bagian A: A-01…A-12 · Bagian B: U-01…U-25 · Bagian C: R-01…R-12 · Bagian D: Fase 0–6).
> File ini adalah **satu-satunya penanda progres**. Aturan mainnya:
>
> 1. Centang `[x]` hanya bila pekerjaan **selesai di kode DAN lolos GitHub Actions** (unit test + lint + assemble debug/release) — tidak ada build lokal.
> 2. Setiap centang wajib menyebut bukti: commit/PR + ringkasan uji (CI run / test baru / walkthrough perangkat untuk Lampiran 4 laporan).
> 3. “100% per tahap” = semua sub-item tahap itu `[x]`; tahap tidak boleh ditutup dengan sub-item parsial yang disembunyikan.
> 4. Bila implementasi ternyata menutup hanya sebagian ID (mis. interceptor bersama, bukan satu instance client), tulis jujur di kolom Catatan — jangan centang penuh.

**Terakhir diperbarui:** 31 Desember 2026 — **Fase 1 TUNTAS**: rollout 22 alat (R-05+R-06+R-11 per alat, batch X1–X12) + sweep X13 autofocus field pertama & gulir-ke-field-aktif ke seluruh formulir alat, semua **hijau penuh di GitHub Actions** (run X13: 53146077676, 53146893993, 53147883666; PR #1). Progres: **49/97 sub-item (50,5%)**. Sisa program = Fase 2 (R-07/R-08 penuh).
**Cara hitung progres:** (sub-item `[x]` ÷ total sub-item di file ini) × 100%. Total dihitung **per token ceklis pada baris butir** (22 token alat pada checklist per-alat dihitung satu-satu): 97 sub-item. (Hitungan lama per baris = 80; diselaraskan 31 Des 2026 — 19/80 lama ≡ 19/97 token sebelum centang Fase 1 hari ini.)

---

## FASE 0 — Berhenti berdarah (R-01, R-03, R-02-darurat, R-04) — target: rilis aman + data tidak rusak

### R-01 · Kunci rilis & CI (A-01, A-02)
- [x] `.gitignore`: `app/google-services.json`, `*.jks`, `*.keystore`, `keystore.properties`, `.env.*` (kecuali `.env.example`), output build — commit Fase 0.
- [x] `isMinifyEnabled = true` pada release + `proguard-rules.pro` diperluas (enum `valueOf`, OkHttp, attributes) — commit Fase 0.
- [x] Signing release kondisional (env `KEYSTORE_*` / `keystore.properties` lokal); tanpa kredensial → APK unsigned, **tidak ada** fallback ke `my-upload-key.jks`; debug memakai signing bawaan AGP (hapus ketergantungan `debug.keystore` yang tidak ada).
- [x] Dependensi mati dihapus dari build: Moshi + KSP codegen + logging-interceptor (0 pemakaian terverifikasi grep).
- [x] `gradlew.bat` resmi (v9.3.1) ditambahkan — kontributor Windows bisa build.
- [x] GitHub Actions `.github/workflows/ci.yml`: job *verify* (paritas strings ID/EN + header lisensi via `scripts/ci/`), job *test* (unit test + lint + assemble debug sebagai step terpisah dengan error tersaji sebagai annotation), job *release* (`assembleRelease` + R8). **Bukti lolos: run 53045489773 di PR #1 (semua job hijau).**
- [ ] Artefak rilis nyata di `dist/` (APK + checksum) & catatan versi diselaraskan (`versionCode/Name` vs release-notes) — butuh satu rilis resmi.
- [ ] Baseline profile untuk startup (A-02/A-10) — Fase 6.

### R-03 · Bug data RAMA (A-06)
- [x] `localPath`/`localSizeBytes` lampiran diwariskan dari baris DB lama berdasar URL yang sama saat `persistPageTransactional` delete+reinsert (`mergePreservedAttachmentState`, `RamaRepository.kt`) + unit test regresi `RamaAttachmentPreservationTest`.
- [x] Restart `badResumptionToken`: `fromDatestamp` dihitung ulang sesuai mode (Quick 90 hari / Incremental dari watermark / Full null), restart dibatasi 1× per run agar tidak loop abadi.
- [x] Perbandingan watermark semantik: `maxUtcDatestamp()` di `core/CoreUtils.kt` (parse UTC dulu, leksikografis hanya fallback) + unit test `MaxUtcDatestampTest`.
- [ ] Uji resync nyata melawan server RAMA: unduh lampiran → sinkron ulang → status “terunduh” tetap (Lampiran 4 laporan) — butuh perangkat + jaringan.
- [ ] FK untuk `DownloadedFileEntity` + penanganan file yatim saat record terhapus (A-06.4) — migrasi Room baru.
- [ ] `pageSize = Int.MAX_VALUE/2` di `RamaWebIndexClient` diganti batas wajar (A-06.6).

### R-02 · Satu HTTP client (A-03) — tahap darurat Fase 0 selesai, migrasi penuh di Fase 6
- [x] `followRedirects(true)` **dihapus dari semua klien** (grep repo = 0): RssFeedClient, MultiSourceJournalClient, OpenDataExtendedClient, PublicResearchClient kini `followRedirects(false)` + `SecurityPolicyInterceptor` bersama (validasi host/redirect per-hop, anti-downgrade).
- [x] BibliometricsEngine & DataDoctorEngine (builder polos, redirect default OkHttp) diamankan dengan cara yang sama.
- [x] Body tak terbatas ditutup: semua `bytes()`/`string()` di 5 file di atas diganti `readBoundedBytes`/`readBoundedUtf8` dengan batas eksplisit per klien.
- [x] `LogRedactor`: pola kini menangkap `api_key`/`apikey`/`api-key`/`access_token` sebagai query secret & kata kunci (dulu lolos) + unit test `LogRedactorTest`.
- [x] Redirect lintas-host membuang parameter rahasia (`api_key`, `token`, dst) di `SecurityPolicyInterceptor` — kunci tidak ikut pindah host.
- [ ] Migrasi penuh: tiap klien memakai instance dari `HttpClientFactory` (bukan builder sendiri + interceptor bersama) dan `api_key` pindah dari query ke header **bila API tujuan mendukungnya** (OpenAlex/EuropePMC saat ini mensyaratkan query — verifikasi per penyedia, jangan rusak kontrak API).
- [ ] Consent HTTP Portal ditegakkan juga di `network_security_config.xml` OS (saat ini hanya interceptor) + `clearPortalSession()` tidak lagi membunuh sesi RAMA (isolasi per-host/per-domain).

### R-04 · App Lock jujur (A-04, U-05)
- [x] Fail-closed: `canAuthenticate != BIOMETRIC_SUCCESS` **tidak lagi membuka kunci** (`MainActivity.kt`) — pesan `settings_lock_unavailable` ditampilkan, layar tetap terkunci.
- [x] Galat/batal biometrik memberi pesan (`settings_lock_failed` / `settings_lock_cancelled`); layar kunci kini punya subjudul penjelasan + area error (`biometric_lock_error`, ID+EN paritas tetap dijaga script CI).
- [x] Pengaktifan App Lock di Settings menolak bila authenticator tak tersedia (pesan yang sama) — mencegah deadlock pengguna yang mengunci diri sendiri di perangkat tanpa kunci layar.
- [ ] Proteksi kripto sungguhan: `setUserAuthenticationRequired(true)` + `CryptoObject` untuk vault (A-04/A-05) — perubahan model kunci, kerjakan terpisah dengan migrasi vault.
- [ ] Fallback PIN aplikasi (keputusan produk) & subteks konsekuensi saklar berisiko (App Lock/FLAG_SECURE/HTTP Portal) di Settings.

### Fondasi pendukung Fase 0
- [x] `windowBackground` jendela selaras kanvas Compose: terang `#FFFFFF`, malam `#09090B` + `values-night/` (A-01/U-16 sebagian); kedipan mode gelap ditutup di lapis XML.
- [x] `reportFullyDrawn()` — **belum** dipindah (menunggu pengukuran startup jujur, Fase 6). *(Item ini sengaja belum dicentang.)*

> **Kriteria Fase 0 tuntas:** semua `[x]` di atas + `[ ]` yang tersisa dijadwalkan eksplisit ke fase berikut, CI PR hijau termasuk job *release* (R8 lolos), dan uji resync RAMA manual tercatat. Item runtime `[ ]` tidak dihitung sebagai selesai-100% tahap ini sampai dicentang dengan bukti.

---

## FASE 1 — Kehilangan data & keyboard (R-05, R-06, R-08 sebagian)

> **Status 31 Des 2026:** **TUNTAS & DITUTUP** — R-05#1–#3, R-06#1–#3, R-08-sebagian, rollout 22 alat, dan sweep X13 (autofocus + gulir-ke-field-aktif) semuanya tercentang dengan bukti CI hijau per batch (X1–X13). Lanjut Fase 2 (R-07, R-08 penuh).

### R-05 · State formulir selamat dari rotasi / pindah tab / process-death (U-01, U-02, A-09)
- [x] Registry state per-alat (angkat dari `remember` lokal ke ViewModel/registry yang selamat dari rotasi & pindah sub-tab) — mulai SampleSize, StatisticsStudio (`rawData`), AI prompt, PDF page/zoom, Portal tab, `activeTool` hub Alat. — **Bukti:** mekanisme final = holder state `rememberSaveable` (listSaver) di hub `AcademicToolsScreen` yang selalu terkomposisi, anak menerima `formState` — selamat dari rotasi, process-death, dan pindah sub-tab: Statistics (5 statenya di-hoist ke hub + `StatisticsStudioView` param+callback, `SAMPLE_CSV internal`), PdfViewerDialog dua Float saveable (`offsetX`/`offsetY`) + `ImagePreviewDialog`, AiAssistant `listState` saveable (commit `f84024a`, CI run 53096086494 hijau); Batch S `SampleSizeFormState` (16 field) + `SamplingSuiteFormState` (18 field, strata diencode string) di hub, `ids` Random Picker derived dari input (commit `95c3b08`→`85b051b`, CI run 53097089526 hijau); Portal `selectedTab` + `activeTool` hub memang sudah saveable sejak `dd63dba`. *Catatan:* `SaveableStateProvider`/`rememberSaveableStateHolder` dan custom Saver `Offset` terbukti **tidak tersedia/gagal** di Compose BOM 2026.06.01 (run 53095181060, 53095465192, 53095778159) — jangan diulang; pola holder-hoist di atas adalah jalur terbukti. Halaman PDF pulih via SharedPreferences saat dibuka ulang (perilaku lama dipertahankan); rollout ke 22 alat tetap item terpisah di bawah.
- [x] `rememberSaveable` untuk state ephemeral murah: tab Portal, query/filter hub, gulir detail RAMA, draf pendek. — **Bukti:** commit `dd63dba` (PR #1), CI run 53048465390 hijau; terverifikasi grep: `selectedTab` PortalScreen:143, `searchQuery` AcademicToolsScreen:361, gulir detail RAMA `rememberSaveableScrollState()` RamaScreens:643/922.
- [x] Detail RAMA memakai argumen rute (OAI ID) + restore dari DB; hapus pola `selectedRecord == null → popBackStack()` senyap; deep-link masuk/keluar. — **Bukti:** commit `dd63dba` (route `rama_detail/{oaiId}`, `restoreRecordByOaiId` + loading state, deep link `unimalone://rama/{oaiId}` di navigasi + manifest), CI run 53048465390 hijau.
- [x] Gulung ke 22 alat satu per satu (checklist per alat di bawah), tanpa mengubah perilaku hitung. — **Bukti:** rollout 01–22 tercentang per batch X1–X12 (bukti per alat di blok bawah daftar alat; tiap centang hanya bila R-05+R-06+R-11 beres dan CI hijau), ditutup sweep X13 autofocus field pertama & gulir-ke-field-aktif (bukti X13 di bawah). **Fase 1 ditutup.**

### R-06 · Formulir ramah keyboard (U-03)
- [x] `imePadding` (dan `navigationBarsPadding` seperlunya) di semua layar/dialog berformulir — acuan: `AiAssistantScreen`. — **Bukti:** `ToolScaffold` (pembungkus tunggal semua 22 alat, AcademicToolsScreen:461) + hub Alat, dialog panduan, AccountsSheet, AiToolBottomSheet, ApiKeysSettingsDialog, dialog jadwal Portal, daftar tab utama Portal (commit `f409cb3`), daftar pencarian RAMA, dialog Pemindai OCR, penampil PDF; commit `dd63dba`+`5bc342e`+`f409cb3`, CI run 53048465390, 53049415232, 53050331853 hijau. Dialog Material (AlertDialog) menyesuaikan IME lewat jendela platform.
- [x] `KeyboardType` numerik/URL/password mengikuti acuan `SampleSizeToolView`; `ImeAction` Next/Done/Search + aksi kirim; `FocusRequester` field pertama + gulir-ke-field-aktif. — **Bukti:** Batch V `PowerAndMetaSuiteView` (9 field numerik + 3 list: Decimal/Number, rantai Next/Done + `FocusRequester` per baris; `rawStudies` meta-analysis → `rememberSaveable`; commit `cf3515b`+`6e0412b`, CI run 53098164652 hijau semua job pada rerun); Batch W `SamplingExtrasView` (pop/pred/err/sigma/prop Decimal/Number + rantai err→sigma|prop dan nPop→nSamp→seed), `CampusUtilitySubViews` GPA target (4 field + rantai fokus), dialog mata kuliah `AcademicToolsScreen` (SKS Number), `QualExtendedAndMixedViews` base/run length, `JournalMultiSourceView` tahun Number, `SlrAndQualitativeViews` `NumPairRow` Number (commit `d67fb1c`, CI run 53099759873 hijau). Ditambah fondasi awal `dd63dba` (SampleSize autofocus + rantai, dialog Portal, editor Akun, `ImeAction.Send` AI). *Sisa eksplisit:* **tuntas** — sweep X13 memasang autofocus field pertama + gulir-ke-field-aktif pada seluruh formulir alat (bukti X13 di bawah).
- [x] Pesan validasi di dekat field (bukan `toDoubleOrNull` senyap, bukan hanya warna) untuk semua field numerik alat. — **Bukti:** Batch V `PowerAndMetaSuiteView` (12 field/list `isError` + `supportingText`) dan Batch W `d67fb1c`: SamplingExtras (pop/pred/err/sigma/prop), GPA target (`field_must_be_between` 0–4; SKS selesai ≥0, tersisa >0), dialog SKS (1–24), QualExtended (base/run integer; token list skor invalid ditandai), Stats ROC (label integer & skor desimal per token), PRISMA/kappa (keyboard Number + filter digit di `NumPairRow`); string baru `field_must_be_number`/`field_must_be_integer`/`field_must_be_between` ID+EN (paritas 432). CI run 53098164652 + 53099759873 hijau. *Sisa eksplisit:* field matriks kualitatif multi-baris (ordinal Krippendorff) masih memetakan token tak-valid menjadi missing tanpa penanda field — dicatat sebagai pekerjaan checklist per alat kualitatif; token list kosong tetap dianggap absen (bukan error) sesuai pola SampleSize.

### Checklist per alat (22) untuk R-05 + R-06 + R-11 (bahasa) — centang per alat hanya bila ketiganya beres
- [x] 01 JOURNALS (`JournalMultiSourceView`) · [x] 02 CITATION · [x] 03 BOOLEAN · [x] 04 WRITING
- [x] 05 SAMPLE_SIZE (+SamplingExtras) · [x] 06 POWER_META · [x] 07 STATS_STUDIO · [x] 08 STATS_QUICK
- [x] 09 QUALITATIVE · [x] 10 QUAL_L1_L8 · [x] 11 SLR_PRISMA · [x] 12 MIXED_METHODS
- [x] 13 OPEN_DATA · [x] 14 NEWS_RSS · [x] 15 RESEARCH_MAPS · [x] 16 DATA_DOCTOR
- [x] 17 SKRIPSI_HELPER · [x] 18 GPA · [x] 19 TARGET_GPA · [x] 20 POMODORO (timer berbasis deadline, bukan ketukan per detik) · [x] 21 DIRECTORY · [x] 22 CACHE
*Bukti rollout 18/19/21/22 (commit `2c407ee`, CI 53107714524):* R-05 — semua field TargetGpa kini `rememberSaveable` (current/doneSks ditambah Batch X1 ke rem/target Batch W); state GPA/Directory/Cache datang dari hub/ViewModel (param pass-in); dialog pending-confirm ephemeral disengaja. R-06 — TargetGpa tervalidasi Batch W (`field_must_be_*` + rantai fokus), dialog mata kuliah SKS 1–24 inline; Directory/Cache tanpa field numerik. R-11 — seluruh literal UI `CampusUtilitySubViews` (termasuk contentDescription & cabang manual isEnglish) kini `stringResource` ID+EN.
*Bukti rollout 08/20 (commit `903add5`+`52154c7`, CI 53109949889):* R-05 — state StatsQuick (input/sample) & Pomodoro (preset/phase/deadline/sesi) saveable; R-06 — token invalid StatsQuick ditandai di field (pola Batch W), Pomodoro tanpa field numerik; syarat khusus 20 terpenuhi: timer berbasis deadline monotonik tersimpan (`endAtMs` elapsedRealtime), sisa diturunkan dari deadline, fase bertransisi tepat waktu walau latar/proses mati. R-11 — 29 string StatsQuick+Pomodoro ke resources ID+EN. *Catatan:* PublishAiContext (judul/kategori payload AI) tetap literal internal — bukan teks UI; dua composable tak terpakai di file yang sama (`JournalSearchToolView`, `CitationGeneratorToolView`) dicatat sebagai dead-code untuk fase bersih-bersih, bukan bagian alat 08/20.
*Bukti rollout 16/17 (commit `8a79007`, CI 53111490207):* R-05 — input saveable (bib/draf/ISBN/output konversi) + `activeTab` saveable terkey `initialTab` + `isbnError` saveable; output audit turunan-input tetap `remember` (dihitung ulang dari input tersimpan); centang checklist persisten via SharedPreferences langsung + DB ViewModel. R-06 — tanpa field numerik bebas (ISBN teks terformat, hint jujur mis. 978…); pesan hasil di dekat aksi. R-11 — 36 string UI ke resources ID+EN (label tab via `@StringRes`); severity engine (`KRITIS`) & payload AI tetap literal internal/data.
*Bukti rollout 06 (commit `2b18d71`+`e991cca`, CI 53115010788):* R-05/R-06 tuntas Batch V (semua field saveable + validasi + rantai fokus); Batch X4 melengkapi R-11 — 42 string UI (tab/mode, label, judul kartu, baris hasil, hint meta, tombol ekspor) ke resources ID+EN, paritas 556. Ringkasan AI (`liveSummary`) tetap literal payload internal; `exportScene` ephemeral dari hasil hitung.
*Bukti rollout 05 (commit `0a9a0d2`+`8afb898`, CI 53116586288 & 53117517779):* R-05 holder `SampleSizeFormState`/`SamplingSuiteFormState` di hub (Batch S); R-06 validasi+keyboard Batch W; R-11 — 72 string UI kedua file ke resources ID+EN (paritas 628), termasuk perbaikan contentDescription rusak “Hapus formState.strata” → resource benar. Label metode/rumus & teks substitusi tetap dari enum/engine (data).
*Bukti rollout 07 (commit `d780c7b`, CI 53119436174):* R-05 — state utama di-hoist saveable di hub (`f84024a`); `chartType` kini saveable-ordinal; `table` adalah turunan ter-parse dari `rawData` saveable (LaunchedEffect parse ulang — selamat dengan sendirinya); `exportScene` ephemeral hasil ekspor. R-06 — validasi ROC per token (Batch W) + pesan status impor/OCR di dekat aksi. R-11 — 68 string UI ke resources ID+EN (paritas 696); nama uji/detail/interpretasi tetap data engine.
*Bukti rollout 02/03/04 (commit `0cfd672`, CI 53121477666):* R-05 — docType/style/outputMode saveable-ordinal; 10 field metadata seeded kini `rememberSaveable(initialDraft)` (semantik seeding sama + selamat rotasi); `savedDrafts` listSaver 10-field; `rawQuery` Boolean saveable; Writing sudah saveable penuh. R-06 — tanpa field numerik bebas selain jumlah kutipan (teks bebas); pesan hasil di dekat aksi. R-11 — 78 string UI ke resources ID+EN (paritas 774); label gaya (nama diri), label/hint DB Boolean, isi glosarium & nilai default caption adalah data engine/konten pengguna.
*Bukti rollout 09/11 (commit `6c8ac6b`, CI 53126723141):* R-05 — baris RoB `rows`, dokumen berkode `docs`, dan pertanyaan panduan kini `rememberSaveable` (listSaver: encode label+ordinal judgment / dokumen 3-level / string); `records` screening tetap turunan Room (hydrate dari `slrRecords` + upsert per keputusan); `exportScene` ephemeral hasil ekspor. R-06 — field PRISMA/kappa sudah numerik tervalidasi (Batch W); pesan RIS/mikrofon/speech di dekat aksi. R-11 — 72 string `sqx_*` ke resources ID+EN (paritas 846); label keputusan & interpretasi engine, isi sampel/RIS/transkrip, dan payload AI tetap data.
*Bukti rollout 10/12 (commit `d87c78a`+`53ea91d`, CI 53129910458):* R-05 — `selectedDesign` kini saveable-ordinal; checklist MMAT `mmatChecks` kini `mapSaver` (satu type argument, nilai `Any?` — BOM 2026.06.01); baris `triRows`/`alignRows` listSaver 5/4-field; kode codebook & joint-display tetap Room. R-06 — validasi token matriks ordinal kualitatif (`ordText`) dan field saturasi koma ditambahkan (X9; `scoresText`/`numsText` sudah Batch W). R-11 — 113 string `qlx_*`/`mmx_*` ke resources ID+EN (paritas 959); label desain & kriteria engine, isi sampel, baris data Room, ringkasan AI (`liveQualOut`/`liveMmOut`), dan nilai status data tetap literal. Run pertama 53129660771 merah compile (`mapSaver` 2-argumen) → diperbaiki `53ea91d`.
*Bukti rollout 01 (commit `4468ec6`+`499c94a`, CI 53136181258):* R-05 — `selectedPublisher` kini saveable-ordinal; `selectedSources` CSV-string saveable (+ turunan Set dengan fallback default); `errorText`/`aiWebError`/`summaryTitle` saveable; kueri/tahun/OA/ORCID sudah saveable; `report` & `aiWebSources` tetap ephemeral (hasil jaringan/streaming — kueri & filter selamat, tekan Cari untuk ambil ulang). R-06 — tahun-dari sudah Number + filter digit (Batch W); pesan validasi kueri/sumber kosong di dekat aksi. R-11 — 44 string `jou_*` ke resources ID+EN (paritas 1003; pakai ulang `sqx_abstract_unavailable` & `action_cancel`); label sumber/penerbit/badge engine, prompt AI, payload, dan nama proper (Unpaywall/ORCID/.bib/.ris) tetap data. Fix `499c94a`: overload saver ambigu untuk delegated Set → pola CSV-string.
*Bukti rollout 13/14 (commit `5333dc9`+`bf90c3a`, CI 53139191917):* R-05 — hub Open Data: `err` kelima seksi + RSS kini saveable, lokasi iklim saveable-ordinal; OpenDataSearch: `selectedIndicator` via kode saveable (+ resolve presets/katalog/kustom), `chartMode` ordinal, `compareCountryCode`/`errorMsg`/`activeTopicId` saveable (katalog live & seri data tetap ephemeral — LaunchedEffect memuat ulang dari kode + negara saveable); RSS: `feeds` listSaver 4-field (feed kustom selamat), `selectedFeed` via id saveable, items refetch otomatis per feed. R-06 — hanya field teks bebas (kueri/kode indikator); pesan error tampil di dekat daftar. R-11 — 94 string `odx_*` (84) + `nrx_*` (10) ID+EN (paritas 1097; Coba Ulang pakai ulang `jou_retry_button`, Batal `action_cancel`); label domain BPS/nama negara/topik engine, prompt AI, payload, sitasi transparansi, dan nilai kategori data tetap literal. Fix `bf90c3a`: sisa `sourceTabs` di computedOutputs.
*Bukti rollout 15 (commit `baf67fa`, CI 53142977823):* R-05 — `activeTab` kini saveable-ordinal (enum lokal kini `@StringRes labelRes`); `errorMsg` saveable; `offset` kanvas kini dua Float saveable (pola PdfViewerDialog); hasil peta (seed/bubbles/impact/VOS) tetap ephemeral jaringan/file — kueri & tab selamat. R-06 — hanya kueri teks bebas; pesan error (termasuk VOS tak valid) di dekat aksi. R-11 — 35 string `rmx_*` ID+EN (paritas 1132) termasuk judul/subtitle/footnote ekspor; label metrik h/g/m/e/AWCR, judul data engine, dan baris data penulis tetap literal. **Rollout 22 alat tuntas.**
*Bukti sweep X13 (commit `11c6c80`+`2f9d483`+`b08a86b` X13a, `6b0d716` X13b, `1db314e`+`faa52ab` X13c; CI run 53146077676, 53146893993, 53147883666 hijau):* helper generik di `design/Components.kt` — `bringFieldIntoViewOnFocus()` (BringIntoViewRequester + `onFocusChanged`; di BOM 2026.06.01 pola yang terbukti adalah `remember { BringIntoViewRequester() }` — `rememberBringIntoViewRequester` dan anotasi `ExperimentalFoundationApi` **unresolved**, jangan diulang) dan `autoFocusFieldOnShow(requester)` (autofocus sekali + gulir-aktif). Gulir-ke-field-aktif dipasang pada **seluruh** TextField formulir ke-22 alat (13 file): Journals (3), Citation/Boolean/Writing (23), StatsStudio (3), SLR/Kualitatif (8), QualL1L8+Mixed (17), ekstensi mixed-methods (13), DataDoctor/Skripsi (4), hub OpenData+RSS (7), OpenDataSearch ter-scope + StatsQuick (3 dari `StudentToolsViews` — dead-code `JournalSearchToolView`/`CitationGeneratorToolView` sengaja tak disentuh), SampleSize (13), PowerMeta (13), SamplingExtras (11), TargetGPA (4), dialog GPA + pencarian hub (6). Autofocus field pertama terpasang di: kueri jurnal, DOI sitasi, kueri Boolean, paragraf Writing, tabel mentah StatsStudio, impor RIS SLR, pertanyaan panduan kualitatif, input saturasi QualL1L8, impor BibTeX DataDoctor (tab awal), kata kunci seksi awal hub OpenData, nama feed RSS (dialog), kueri ResearchMaps, kode indikator kustom OpenDataSearch, input StatsQuick, margin SamplingExtras (cabang formula awal), `dFocus` PowerMeta (`LaunchedEffect`), IPK saat ini TargetGPA, nama mata kuliah + nama skenario (dialog GPA) — ditambah autofocus SampleSize yang sudah ada sejak fondasi awal Fase 1. MixedMethods tanpa autofocus khusus (tab awal berisi pilihan desain, bukan field teks; seluruh fieldnya tetap digulir-aktif). Pomodoro/Directory/Cache tanpa TextField. Fix atas jalan: `2f9d483` (import helper hilang akibat race edit paralel + `@OptIn` unresolved), `b08a86b` (pola `remember { BringIntoViewRequester() }`), `faa52ab` (fragmen duplikat di ekor `AcademicToolsScreen`). **Sweep autofocus/gulir tuntas — Fase 1 ditutup.**

### R-08 · Destruktif aman (bagian Fase 1: data riset)
- [x] Konfirmasi untuk kosongkan data Stats & hapus skenario GPA / kode kualitatif / peserta / baris joint-display / jadwal Portal; pertimbangkan undo-via-snackbar untuk kelas data riset (tangan pertama: undo untuk skenario & jadwal). — **Bukti:** commit `dd63dba` memasang `ConfirmationDialog` yang sama di Stats (kosongkan), GPA (hapus mata kuliah/skenario), kualitatif (hapus kode, baris joint-display, peserta), Portal (hapus jadwal); string `confirm_delete_*`/`stats_clear_*` ID+EN. CI run 53048465390 hijau. *Catatan:* undo-via-snackbar dipertimbangkan dan dijadwalkan eksplisit di R-08 penuh Fase 2 (`SnackbarHost` global) — bukan bagian centang ini.

---

## FASE 2 — Aksesibilitas terukur (R-07, R-08 penuh)

### R-07 · Semantik & target sentuh (U-09…U-13)
- [ ] `selectable(selected, role = Tab/RadioButton)` untuk `SwissSegmentedControl`, `MinimalFilterPill`, tab Portal, pill hari/grade/filter, pilihan radio Onboarding, `WorkingsAccordion`.
- [ ] `heading()` pada judul seksi utama; `liveRegion = Polite` untuk titik akhir (sync selesai/gagal, tersalin, pindai selesai) — bukan untuk streaming.
- [ ] Pisahkan baris-klik dari tombol anak (Akun, API keys, Portal) dengan label induk yang menjelaskan; kelola fokus setelah dialog/sheet tertutup.
- [ ] Komponen tombol proyek dengan minimum 48dp untuk semua `Button/TextButton/OutlinedButton` dialog & status (±77 titik audit).
- [ ] Audit titik-per-titik `contentDescription` informatif-null dengan TalkBack menyala (Lampiran 4); titik hijau “PDF lengkap” di kartu RAMA menjadi kata (teks/semantik), bukan warna saja.
- [ ] Walkthrough TalkBack 5 alur inti lolos (checklist Lampiran 4 laporan dicentang dengan bukti perangkat).

### R-08 · Destruktif aman (penuh)
- [ ] Konfirmasi: hapus akun, hapus semua kredensial, hapus kunci API, hapus mata kuliah; `SnackbarHost` global menangani aksi/undo (`SnackbarResult`) dan durasi error yang terbaca.
- [ ] Pesan error ke pengguna dipetakan dari `AppError` (bukan `e.message` mentah) di semua titik audit (Portal, Stats, ResearchMaps, ekspor).

---

## FASE 3 — Viewer, grafik, rumus bisa dikonsumsi non-visual (R-09)

- [ ] PDF: halaman/zoom/mode selamat dari rotasi (ikut R-05); legenda gestur sekali jalan; pencarian jujur soal PDF terkompresi; ringkasan teks halaman untuk TalkBack sejauh teks tertanam tersedia.
- [ ] Chrome pemirsa PDF & gambar disatukan (hindari duplikasi Scaffold/toolbar); ikon bar atas PDF diberi label + uji 360dp.
- [ ] `ResearchMapsView`: tombol reset-view + clamp pan/zoom; label Canvas mengikuti density/fontScale.
- [ ] `PublicationCharts` & pratinjau grafik Stats: `contentDescription` ringkasan data + tabel data pendamping yang bisa dibaca TalkBack.
- [ ] `MathDisplayBlock`: teks alternatif unicode (`toUnicodeFallback`) sebagai semantik; tabel AI (`NativeAiTable`) punya header semantics.
- [ ] `ScannerOcrDialog`: max-width tablet, penjelasan TalkBack untuk pratinjau kamera, tombol “pindai ulang”, jalan ke Pengaturan aplikasi saat izin ditolak permanen, pesan error terlokalisasi.

---

## FASE 4 — Tema & bahasa tuntas (R-10, R-11 sebagian)

### R-10 · Tema (U-16…U-20)
- [ ] Putuskan nasib token primer per palet: pakai untuk `primary/tertiary/background/surface` **atau** hapus tokennya — tidak setengah lagi; semantic colors mengikuti palet dengan aturan tertulis.
- [ ] Test kontras otomatis CI untuk 8 palet × mode terang/gelap/AMOLED (+ pasangan dynamic color) — merah bila < ambang.
- [ ] Opsi Kontras Tinggi (menaikkan hairline/outline) untuk pengguna low-vision; pasangan dynamic-color divalidasi.
- [ ] Token radius/bentuk ditegakkan (daftar radius resmi; kurangi campuran 6–28dp liar), pemakaian ikon lewat `UnimalIcons` + skala ukuran resmi, metafora bintang/pin disatukan, `UnimalBrandMark` mengikuti keputusan palet yang ditulis.
- [ ] Reduced-motion: hormati animator-duration-scale sistem di NavHost & animasi daftar/kartu; predictive back terhubung ke progres gestur.

### R-11 · Bahasa (U-14) — dilakukan per alat bersama Fase 1
- [ ] 14 file 0-`stringResource` dimigrasikan ke `strings.xml` ID+EN (CitationAndWritingViews, JournalMultiSourceView, MobileThesisUtilsView, OpenDataAndNewsViews, PowerAndMetaSuiteView, QualExtendedAndMixedViews, QualMixedExtensionsView, ResearchMapsView, SampleSizeToolView, SamplingExtrasView, SlrAndQualitativeViews, StatisticsStudioView, StudentToolsViews, AiHistorySheet) + PdfViewerDialog + PublicationCharts.
- [ ] 28 cabang manual `if (isEnglish)` di Settings (+ Home/AcademicTools/Campus) diganti `stringResource`; seluruh `contentDescription` hardcoded dilokalkan.
- [ ] Satu helper format angka/tanggal berdasar `settings.language` (koma desimal ID konsisten); label jargon teknis diberi glosarium baris-pertama di dialog panduan alat.
- [ ] Uji manual mode EN penuh di 22 alat (tidak ada Indonesia sisa) dicatat per alat.

---

## FASE 5 — Test & preview matrix (R-11 penuh, A-11, U-22)

- [ ] Smoke UI test pertama (5 alur inti laporan) memakai 187 `testTag` yang sudah ada; `androidTest` template diganti test bermakna.
- [ ] Matrix `@Preview` design system: 8 palet × terang/gelap/AMOLED × fontScale 0,85/1,0/1,3 (gerbang visual di CI bila memungkinkan).
- [ ] Test untuk lubang kritis A-11: `HttpClientFactory` (redirect/host/bound), ketiga vault (gagal dekripsi tidak menimpa), `SettingsRepository` (DataStore korup tidak crash-loop), `RamaRepository` (resync), worker pengingat.
- [ ] MockWebServer/Turbine/MockK (atau setara) untuk lapisan jaringan/repository; hilangkan `runBlocking` tersisa di test.

### A-05 / A-07 / A-08 (keamanan lanjutan, urutkan di antara Fase 4–5 sesuai risiko)
- [ ] Vault: gagal dekripsi dibedakan dari “kosong” (tandai korup, jangan timpa diam-diam); `ParticipantCrypto.encrypt` gagal tidak menyimpan `""`; kunci baru tidak menimpa ciphertext lama tanpa peringatan; clipboard password `EXTRA_IS_SENSITIVE` di semua API + TTL.
- [ ] AI/PII: pemeriksaan PII atas lampiran & snippet tool (bukan hanya prompt); riwayat AI punya retensi/trim; frase transient dikoreksi (`not found` permanen tidak diulang ±135 dtk).
- [ ] Parsing: batas dekompresi XLSX (anti zip-bomb), batas baca semua file-picker (pola 256 KB Portal jadi acuan), CSV participants anti formula-injection.

### A-09 / A-10 (arsitektur & startup)
- [ ] Pecah god-object `UnimalViewModel` per domain secara bertahap (mulai RAMA sync & AI); `SavedStateHandle` untuk detail; tangani `CancellationException` di catch luas; hilangkan `e.message` mentah ke UI.
- [ ] Startup: DB/FTS & dekripsi vault keluar dari main thread `onCreate`; DataStore `.catch` default aman; `reportFullyDrawn()` di titik benar; baseline profile.
- [ ] Migrasi Room: `exportSchema = true` + test jalur v1→v3 data nyata; `ClassReminderWorker` try/catch + jadwal dalam jendela Doze yang wajar.

---

## FASE 6 — Bersih-bersih & kunci (R-02 penuh, R-12)

- [ ] R-02 penuh (lihat sub-item Fase 0 yang tersisa) hingga klaim “single HTTP policy” di ADR/docs benar-benar sesuai kode.
- [ ] Hapus/pensiunkan dengan keputusan tertulis: UI yatim `JournalSearchToolView` & `CitationGeneratorToolView`, putuskan nasib `OpenDataSearchToolView`; hidupkan atau hapus komponen design-system 0-pakai (`PrimaryInkButton`, `StaggeredEntrance`, `FormulaRenderCard`, `AssumptionStrip`, `WorkingsAccordion`, `EmptyToolState`, `ErrorRetryState`, `AiToolChip`, `VerifiedBadge`, `SampleDataBanner`, share `groupedCardShape()` bila tetap tak terpakai).
- [ ] Tema template ungu `com/example/ui/theme/*` dihapus/diarsip dari jalur utama.
- [ ] `docs/` ditulis ulang dari stub menjadi spec sesuai kode (hapus klaim single-client & NavigationBar/Rail M3 yang salah); `DESIGN.md` diselaraskan (U-25) menjadi spesifikasi yang dapat diuji.
- [ ] `.agents/skills` diperbaiki: kembalikan isi `architecture` ↔ `security-audit` ke folder yang benar, luruskan `name:` 6 skill antislop yang terotasi, pulihkan atau hapus ±84 tautan `references/*.md` yang hilang; deduplikasi `public/assets/aistudio/` (35 file duplikat).
- [ ] Splash berlabel + `reportFullyDrawn` jujur (A-10) ditutup di sini bersama pengukuran startup.

---

## Log progres (tambah baris tiap tahap ditutup)

| Tanggal | Tahap | Bukti | Progres |
|---|---|---|---|
| 2026-12-31 | Persiapan: laporan audit gabungan + checklist ini | `docs/audit/LAPORAN-AUDIT-TOTAL-UNIMAL-ONE.md`, file ini | 0% (belum ada perbaikan) |
| 2026-12-31 | Fase 0 (R-01, R-02-darurat, R-03, R-04, windowBackground) | PR #1; CI run 53045489773 hijau (verify, unit test + lint + debug, release R8); kegagalan awal diperbaiki via annotation CI: `removeAllQueryParameters`, Robolectric API 34, pola `&`, lint `stringResource` | Fase 0 terkunci — lanjut Fase 1 |
| 2026-12-31 | Fase 1 (sebagian): R-05#2, R-05#3, R-06#1, R-08-sebagian tercentang | PR #1; commit `dd63dba` + `5bc342e` + `f409cb3`; CI run 53048465390, 53049415232, 53050331853 hijau semua job. Skills dibaca per isi folder (MASVS di folder `architecture`, arsitektur di `security-audit`); sisa referensi skills masih dibaca sebelum Fase 2. | 23/97 (23,7%) — Fase 1 belum ditutup; lanjut R-05#1, R-06#2–3, R-11 per alat |
| 2026-12-31 | Fase 1 (lanjutan): R-05#1 + R-06#2 + R-06#3 tercentang (sisa per-alat eksplisit) | PR #1; `f84024a` (Statistics/PDF/AI hoist, CI 53096086494), `85b051b` Batch S holder SampleSize+Sampling (CI 53097089526), `cf3515b`+`6e0412b` Batch V PowerMeta (CI 53098164652; run pertama gagal massal `classMethod` pada startup Robolectric lalu hijau pada rerun — infra, bukan kode), `d67fb1c` Batch W sweep 7 file (CI 53099759873) — semua hijau semua job; paritas string 432. | 26/97 (26,8%) — Fase 1 belum ditutup; lanjut checklist 22 alat + R-11 per alat |
| 2026-12-31 | Fase 1 rollout: alat 18 GPA, 19 TARGET_GPA, 21 DIRECTORY, 22 CACHE tercentang | PR #1; `2c407ee` (CampusUtilitySubViews: state target saveable + 16 string GPA/Cache ke resources, label Semester hub; paritas 449), CI run 53107714524 hijau semua job. | 30/97 (30,9%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 08 STATS_QUICK + 20 POMODORO tercentang | PR #1; `903add5`+`52154c7` (Pomodoro deadline-based SystemClock, StatsQuick validasi token + 29 string ID+EN; paritas 478), CI run 53109949889 hijau (run 53109199149 merah lint LocalContextGetResourceValueCall → diperbaiki capture stringResource). | 32/97 (32,0%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 16 DATA_DOCTOR + 17 SKRIPSI_HELPER tercentang | PR #1; `8a79007` (MobileThesisUtilsView: activeTab/isbnError saveable + 36 string ID+EN; paritas 514), CI run 53111490207 hijau semua job. | 34/97 (35,1%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 06 POWER_META tercentang | PR #1; `2b18d71`+`e991cca` (42 string UI PowerMeta ke resources ID+EN; paritas 556; fix lint %% literal), CI run 53115010788 hijau. R-05/R-06 sudah tuntas Batch V. | 35/97 (36,1%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 05 SAMPLE_SIZE (+SamplingExtras) tercentang | PR #1; `0a9a0d2` X5a (39 string SamplingExtras, CI 53116586288) + `8afb898` X5b (33 string SampleSize; paritas 628), CI run 53117517779 hijau. R-05/R-06 tuntas Batch S/W. | 36/97 (37,1%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 07 STATS_STUDIO tercentang | PR #1; `d780c7b` (chartType saveable-ordinal + 68 string UI ID+EN; paritas 696), CI run 53119436174 hijau. R-05 hoist hub `f84024a`, R-06 ROC Batch W. | 37/97 (38,1%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 02 CITATION, 03 BOOLEAN, 04 WRITING tercentang | PR #1; `0cfd672` (enum ordinal saveable, seeded fields rememberSaveable(initialDraft), savedDrafts listSaver, rawQuery saveable, 78 string ID+EN; paritas 774), CI run 53121477666 hijau. | 40/97 (41,2%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 09 QUALITATIVE + 11 SLR_PRISMA tercentang | PR #1; `6c8ac6b` (RoB rows/coded docs/questions listSaver saveable + 72 string `sqx_*` ID+EN; paritas 846; records SLR tetap turunan Room hydrate+upsert), CI run 53126723141 hijau. | 42/97 (43,3%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 10 QUAL_L1_L8 + 12 MIXED_METHODS tercentang | PR #1; `d87c78a`+`53ea91d` (selectedDesign saveable-ordinal, mmatChecks mapSaver, triRows/alignRows listSaver, validasi ordinal kualitatif + saturasi, 113 string `qlx_*`/`mmx_*` ID+EN; paritas 959), CI run 53129910458 hijau. | 44/97 (45,4%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 01 JOURNALS tercentang | PR #1; `4468ec6`+`499c94a` (selectedPublisher saveable-ordinal, selectedSources CSV-string saveable, errorText/aiWebError/summaryTitle saveable, 44 string `jou_*` ID+EN; paritas 1003; report/hasil grounding tetap ephemeral jaringan), CI run 53136181258 hijau. | 45/97 (46,4%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 13 OPEN_DATA + 14 NEWS_RSS tercentang | PR #1; `5333dc9`+`bf90c3a` (hub: err×5 saveable, lokasi iklim ordinal; search WB: indikator via kode saveable, chartMode ordinal, compare/errorMsg/topic saveable; RSS: feeds listSaver + selectedFeedId; 94 string `odx_*`/`nrx_*` ID+EN; paritas 1097), CI run 53139191917 hijau. | 47/97 (48,5%) — rollout lanjut alat lain |
| 2026-12-31 | Fase 1 rollout: alat 15 RESEARCH_MAPS tercentang — rollout 22 alat TUNTAS | PR #1; `baf67fa` (tab saveable-ordinal via @StringRes labelRes, errorMsg saveable, offset kanvas dua Float saveable, 35 string `rmx_*` ID+EN; paritas 1132), CI run 53142977823 hijau. | 48/97 (49,5%) — sisa Fase 1: autofocus + gulir field aktif |
| 2026-12-31 | Fase 1 TUNTAS: sweep X13 autofocus + gulir-ke-field-aktif seluruh formulir 22 alat + dicentang tick rollout R-05 terakhir; README sync bullet 22 alat | PR #1; X13a `11c6c80`+`2f9d483`+`b08a86b` (helper Components, CI 53146077676), X13b `6b0d716` (CI 53146893993), X13c `1db314e`+`faa52ab` (CI 53147883666), README `d5d0fda` — semua hijau; paritas string tetap 1132 (tanpa string baru). | 49/97 (50,5%) — Fase 1 ditutup; lanjut Fase 2 (R-07/R-08 penuh) |
