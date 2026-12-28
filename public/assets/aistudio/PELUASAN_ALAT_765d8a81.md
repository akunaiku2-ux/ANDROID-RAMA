## 0. AUDIT WAJIB & PEMETAAN AWAL SEBELUM MENULIS KODE

Sebelum mengedit satu baris kode pun:
1. Pindai seluruh isi repositori lokal `ANDROID-RAMA`: `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `AndroidManifest.xml`, serta seluruh file di dalam `app/src/`.
2. Identifikasi:
   - Seluruh **alat, tab, & fitur yang sudah ada** (**DILARANG menghapus atau merusak satu pun** fitur eksisting seperti RAMA Unimal, Portal, AI, dll.!).
   - Cara proyek ini mengonfigurasi **Firebase AI Logic** (nama model aktif, repository/service wrapper, error handling).
   - Database **Room** & versi schema yang aktif (tambahkan migrasi bersih bila menambah tabel baru — **jangan** pakai `fallbackToDestructiveMigration` yang menghapus data user!).
   - Apakah ada **dependency yang bentrok/hilang** (`google-services.json`, Material 3 version, CameraX, ML Kit, dll.) — catat jujur dan tangani tanpa merusak build!
3. Jalankan `./gradlew :app:assembleDebug` sekali sebagai *baseline* agar Anda tahu kondisi kompilasi awal sebelum mulai memodifikasi kode.

---

## 1. HUKUM MUTLAK (ZERO TOLERANCE — TIDAK BOLEH DILANGGAR)

| ID | Aturan Mutlak | Verifikasi Wajib |
| :--- | :--- | :--- |
| **HC-01** | **ZERO DEAD UI / ZERO HIASAN.** Setiap kartu, menu, tab, sub-menu, tombol, chip, toggle, stepper, slider, ikon aksi, dialog, tombol *Export*, dan tombol *Tanya AI* **WAJIB** terhubung ke fungsi nyata yang benar-benar berjalan dan mengubah state / menghasilkan output! **DILARANG** menulis `onClick = {}`, `/* TODO */`, `Toast("Segera hadir")`, atau layar kosong/placeholder! | Audit grep + cek tabel wiring (Bab 9) |
| **HC-02** | **ZERO FAKE / MOCK / HARDCODED OUTPUT.** Dilarang mengarang DOI, judul jurnal, angka BPS/World Bank, isi berita, p-value, koefisien regresi, hasil OCR, atau nomor halaman buku. Bila jaringan putus, API rate-limit (`429`), atau API key belum diisi → tampilkan status error/instruksi jujur + tombol coba lagi! | Audit grep & unit test |
| **HC-03** | **JIKA TIDAK TERUJI, JANGAN DIPASANG SEBAGAI MENU "JADI".** Seluruh uji statistik, rumus sampel, indeks dampak, reliabilitas, meta-analisis, dan diagram PRISMA **wajib** memiliki perhitungan nyata (`Double` IEEE 754) + **lolos *unit test* terhadap nilai referensi baku**. Bila suatu metode ultra-berat benar-benar tidak sanggup diverifikasi dengan jujur pada sesi ini, **jangan** menampilkan tombol hasil palsu! | `./gradlew :app:testDebugUnitTest` hijau |
| **HC-04** | **ASISTEN AI TERHUBUNG DI *SETIAP* ALAT (ANTI-HALUSINASI).** Setiap alat & sub-alat wajib menyediakan tombol **Ringkas / Tanya AI** memakai *shared component* `AiToolBridge` (Firebase AI Logic). AI **hanya menerima data/hasil nyata** yang sudah dihitung/diambil alat tersebut — AI **dilarang** menghitung/mengarang angka statistik, DOI, atau sumber! | Terpasang di `ToolScaffold` (100% alat) |
| **HC-05** | **OFFLINE-FIRST & GRACEFUL AI.** Jika internet mati, kuota AI habis, atau Firebase belum aktif, **seluruh perhitungan lokal & alat offline tetap berfungsi 100%**; hanya panel AI yang menampilkan pesan ramah *"AI tidak tersedia saat ini"*. | Unit test error path |
| **HC-06** | **RINGAN, CEPAT & STABIL (ZERO ANR / ZERO OOM).** Seluruh komputasi berat (matriks statistik, CSV/XLSX parsing, OCR, SVG/PDF/PNG 600 DPI render, HTTP) wajib berjalan di `Dispatchers.Default` / `Dispatchers.IO` dengan *cancellation* saat layar ditutup; nol WebView permanen di list; batas baris data aman untuk RAM HP! | Review coroutines & batas memori |
| **HC-07** | **NO ILLEGAL SCRAPING.** Dilarang *scraping* Google Scholar, paywall penerbit, atau teks penuh berita berhak cipta. Gunakan API resmi (+ *deep-link* Chrome Custom Tabs bila tidak ada API terbuka). | Audit URL endpoint |
| **HC-08** | **NO HARDCODED API KEYS.** API key opsional milik user (BPS, Semantic Scholar, Springer Nature, Elsevier/Scopus, OpenAlex, NCBI) disimpan aman di **Android Keystore / Encrypted storage** — **nol** key rahasia tertanam di kode! | Audit grep |
| **HC-09** | **NO `androidx.compose.material` (Material 2).** Gunakan **Material 3 Expressive (`material3` 1.5.0+ bila kompatibel dengan BOM/AGP repo, atau versi M3 terbaru yang stabil terkompilasi lokal)**. Pastikan *no breaking upgrade* merusak fitur eksisting! | Audit import & Gradle |
| **HC-10** | **JANGAN HAPUS ALAT LAMA.** Seluruh fitur & alat yang sudah ada di `ANDROID-RAMA` wajib tetap utuh dan ditingkatkan tampilannya mengikuti bahasa desain baru. | Audit navigasi |

---

## 2. INTEGRASI **UNIVERSAL AI ASSISTANT (`AiToolBridge`)** DI SETIAP ALAT

Bangun **1 infrastruktur bersih bersama** (tidak duplikasi kode per layar!):

### 2.1 Arsitektur `AiToolBridge`
- **`AiContextPayload`** (dibangun oleh setiap ViewModel alat):
  - `toolId`, `toolTitle`, `category`
  - `structuredInputs`: ringkasan parameter & input utama
  - `computedOutputs`: angka/hasil nyata **sudah terhitung** (mis. `n = 384`, `OLS R² = 0.72`, `VIF`, `p-value`, `PRISMA counts`, `α = 0.87`, `judul + abstrak nyata dari API`!)
  - `warnings`: pelanggaran asumsi / data missing / *retracted* / HTTP error
  - `suggestedActions`: chip pertanyaan konteks cepat khusus alat tersebut (3–4 chip!)
- **Tombol Universal di `ToolScaffold`:** chip/ikon elegan **`Tanya AI`** di Header / Result Panel (muncul pada **100% alat & sub-alat!**).
- **Modal `AiAssistantBottomSheet`:**
  - **Kontrol Privasi Eksplisit (Anti-Bocor Data Penelitian!):** default hanya mengirim **ringkasan agregat/hasil statistik**, dengan toggle sadar *"Sertakan teks kutipan/data mentah"* bila user memang ingin AI membaca abstrak/catatan/ekserp wawancara!
  - **Aksi Konteks Cerdas per Domain:**
    - *Artikel Jurnal / RAMA:* `Ringkas Abstrak`, `Temukan Celah Riset (Gap)`, `Bandingkan Metode`, `Saran Kata Kunci Lanjutan` *(hanya dari abstrak/metadata nyata — jika kosong, jujur bilang kosong!)*.
    - *Pencarian Web Berbantuan AI:* gunakan **Google Search Grounding** Firebase AI Logic + tampilkan **tautan sumber asli dari `groundingMetadata`**!
    - *Generator Sitasi & Penulisan:* `Bantu Parafrase Akademik`, `Cek Nada Ilmiah`, `Contoh Kalimat Sitasi`.
    - *Ukuran Sampel / Power / Sampling:* `Jelaskan Alasan Pemilihan Rumus Ini`, `Bantu Draf Justifikasi Bab III`, `Cek Apakah Populasi Cocok`.
    - *Studio Statistik & Chart Builder:* `Interpretasi Hasil untuk Bab IV`, `Jelaskan Arti Pelanggaran Asumsi`, `Saran Uji Alternatif`, `Bantu Draf Caption Akademik`.
    - *Kualitatif & Mixed Methods:* `Bantu Rapikan Definisi Codebook`, `Cek Kualitas Pertanyaan Wawancara`, `Bantu Sintesis Meta-Inference`, `Cek Kesiapan Saturasi`.
    - *Data Terbuka & Berita:* `Usulkan Kode Indikator BPS/World Bank` *(WAJIB divalidasi ulang via API resmi!)*, `Ringkas Tren Data Aktual`, `Ringkas Cuplikan Berita`.
    - *Utilitas Skripsi:* `Cek Kekuatan Rumusan Masalah`, `Saran Rencana Minggu Ini dari Checklist`.
  - **Chat Lanjutan Ringkas** di dalam sheet (dengan tombol *Salin Jawaban*, *Hapus Percakapan*, dan *Retry* bila gagal) + label kecil jujur: *"Output AI adalah alat bantu — selalu verifikasi angka & rujukan asli."*
- **Hemat Baterai & RAM:** instance prompt/chat AI **lazy-created** saat user mengetuk `Tanya AI` dan dibersihkan saat sheet ditutup (tidak menahan koneksi aktif di belakang layar!).

---

## 3. REDESIGN TOTAL BAHASA DESAIN: **"SWISS ACADEMIC PRECISION × MATERIAL 3 EXPRESSIVE"**

Sebagai standar **perfeksionis**, rombak seluruh tampilan Tab **Alat** dan **setiap sub-menu / sub-alat** agar terlihat seperti suite ilmiah flagship (*setajam Linear + Things 3 + tipografi Nature/MIT Press*):

### 3.1 Sistem Warna, Tipografi, Grid & Motion
- **Palet Induk Tenang & Berwibawa (WCAG AA `>= 4.5:1`, Nol Neon!):**
  - **Light (*Crisp Paper*):** `bg = #F6F7F4`, `surfaceLowest = #FFFFFF`, `surface = #EEF1EC`, `surfaceHigh = #E4E9E2`, `text = #141916`, `muted = #525D56`, `hairline = #CFD6CF`.
  - **Dark (*Ink Slate*):** `bg = #0C0F0E`, `surfaceLowest = #090B0A`, `surface = #141917`, `surfaceHigh = #1E2421`, `text = #E5EAE7`, `muted = #9AA69F`, `hairline = #2A322E`.
  - **Pure AMOLED:** `bg = #000000`, `surface = #0D110F`, `surfaceHigh = #171D1A`.
  - **Aturan:** kedalaman dibentuk oleh **loncatan tonal permukaan + *hairline* `1dp`**, bukan drop shadow tebal dan bukan blur berat!
- **Aksen Mikro Unik per Kategori (Hanya untuk Badge Ikon, Active Pill & Garis Tipis!):**
  - Literatur & Penulisan → *Deep Slate Indigo* (`#2E4775` / dark `#9CB6EC`)
  - Kuantitatif & Statistik → *Forest Petrol Teal* (`#0D5C54` / dark `#7AD4C9`)
  - Kualitatif & Wawancara → *Warm Terracotta Umber* (`#7C4327` / dark `#E9B396`)
  - *Mixed Methods* → *Muted Plum* (`#5B3B6B` / dark `#D2B2E4`)
  - Data Terbuka, Berita & Peta → *Cobalt Steel* (`#1E507B` / dark `#8FC1EE`)
  - Utilitas Mobile Skripsi → *Bronze Olive* (`#5D561F` / dark `#CFC67D`)
- **Tipografi & Angka:**
  - Judul tajam (`tracking -0.02em`), sub-label kategori uppercase kecil (`11sp`, `+0.08em`), **wajib `fontFeatureSettings = "tnum"`** (`tabular-nums`) pada seluruh angka hasil, tabel, p-value, CI, ukuran sampel, & metrik!
  - Monospace bersih khusus DOI, BibTeX, kueri Boolean, & kode indikator.
  - **Nol emoji di seluruh UI/header/navigasi** — gunakan ikon vektor Material Symbols Rounded monoline!
- **Geometri & Motion:**
  - Grid ketat **`4dp`**, margin horizontal **`20dp`**, jarak kartu **`12dp`**, padding dalam **`16dp–20dp`**.
  - Kartu utama radius `20dp` (morph halus `14dp` saat ditekan/dipilih); *grouped expressive list* (`20/20/6/6dp` → `6dp` → `6/6/20/20dp`); bottom sheet `28dp` dengan drag handle `36×4dp`.
  - Motion *spring* cepat (`200–300 ms`), *haptic feedback* halus pada *Hitung*, *Salin*, dan *Swipe Screening*; patuhi *Reduce Motion* OS.

### 3.2 Redesign Halaman Utama Tab "Alat" (*Tools Hub*)
- Header editorial bersih: `"Alat Riset"` + sub-label jumlah alat aktif + tombol `Favorit (★)` & `Pengaturan API Keys`.
- Instant fuzzy search bar (*"Cari alat, uji statistik, rumus, atau sumber…"*) + chip `Terakhir Dipakai`.
- Filter kategori pill (`Semua`, `Literatur`, `Kuantitatif`, `Kualitatif`, `Mixed`, `Data & Peta`, `Utilitas`).
- **2 Kartu Unggulan Bento** (*Artikel Jurnal* & *Studio Statistik*), diikuti **daftar grouped expressive per kategori**: judul **2–4 kata**, subtitle **1 baris pendek**, ikon vektor `20dp` dalam badge tonal `40×40dp` (`12dp` radius) — sangat rapi, cepat dipindai, tanpa dinding teks!

### 3.3 Kontrak **4-Zona Seragam** untuk SETIAP Alat & Sub-Alat (`ToolScaffold`)
**DILARANG membuat styling ad-hoc per layar!** Seluruh alat memakai *shared primitives*: `ToolScaffold`, `ToolInputCard`, `MetricHeroCard`, `FormulaRenderCard`, `AssumptionStrip`, `WorkingsAccordion`, `PublicationExportSheet`, `AiToolChip`, `VerifiedBadge`, `EmptyToolState`, `ErrorRetryState`.
1. **Zona 1 — Header Ringkas:** Back, judul tajam, badge (`Verified` / `Offline` / `API` / `BYOK`), tombol **`Tanya AI`**, **ⓘ Rumus/Panduan**, & **★ Pin**.
2. **Zona 2 — Input & Control Canvas:** field rapi, stepper `+`/`−`, preset pill (`α=0.05`, `Power=80%`, `95% CI`, `84 mm`), validasi inline, opsi lanjutan terlipat rapi di `Pengaturan Lanjutan`.
3. **Zona 3 — Sticky Primary Action Bar:** tepat **1 tombol utama jelas** (`Hitung`, `Jalankan Uji`, `Cari`, `Bangun Diagram`) tanpa *layout shift*.
4. **Zona 4 — Result Studio Panel:**
   - **`MetricHeroCard`** (angka raksasa `tabular-nums` + badge status asumsi ✓/⚠).
   - **`Chart Preview Card`** (bingkai putih *publication frame*, tap fullscreen, **Simulasi Buta Warna**, **Preflight**).
   - **`WorkingsAccordion`** (*"Langkah Hitung & Rumus"*, terlipat default): **LaTeX ter-render asli** + substitusi angka + nilai antara (`SS`, `df`, `SE`, `CI`) + rujukan metodolog!
   - **Bar Aksi:** **`Salin Hasil`** · **`Caption & Metode`** · **`Tanya AI`** · **`Export (SVG / PDF / PNG 300–600 DPI / CSV / XLSX)`**.

---

## 4. STANDAR RINGAN, STABIL & BEBAS CRASH (MOBILE ENGINEERING)

1. **Coroutines & Threading:** semua perhitungan matriks/statistik, parsing CSV/XLSX, render PNG 300–600 DPI, `PdfDocument`, OCR ML Kit, dan network I/O **wajib** di `Dispatchers.Default` / `Dispatchers.IO`; gunakan `viewModelScope` & `collectAsStateWithLifecycle()`.
2. **Batas Aman Memori Mobile:**
   - Batasi impor tabular di HP secara jelas (mis. maks `50.000` baris / `200` kolom atau `15 MiB` file) dengan pesan ramah jika melebihi batas.
   - Jangan pernah memuat 500 PDF atau bitmap 600 DPI sekaligus ke RAM — recycle/close `Bitmap`, `PdfDocument`, dan stream tepat di `use {}` / `finally`!
   - **Cache LRU** terukur untuk hasil API artikel/data terbuka & gambar RSS (`<= 150 MiB` default, bisa dibersihkan dari Pengaturan!).
3. **LaTeX Ringan (Zero Heavy WebView Pool!):** render rumus memakai **library math native / SVG offline ringan** (atau **1** instance KaTeX offline *lazy-loaded* hanya di dalam `FormulaRenderCard` yang sedang dibuka user, langsung di-`destroy()` saat keluar!). **Tidak boleh** merender *raw* `\frac{N}{1+Ne^2}`!
4. **Compose Performance:** `@Immutable`/`@Stable` pada seluruh UI state model, `key = { it.id }` pada setiap `LazyColumn`/`LazyVerticalGrid`, gambar Coil di-*downsample*, *debounce* search `300 ms`.
5. **Numerik Stabil (`Double`):** gunakan **Welford's algorithm** untuk mean/variance, **QR / Householder** untuk OLS (bukan *normal equations* mentah!), cek singularitas matriks, dan **cegah `NaN`/`Infinity` bocor ke UI**!
6. **Ukuran APK Tetap Terjaga:** gunakan *vector drawables* selektif daripada aset raster besar; aktifkan `R8` minify/shrink saat *release*; kelola dependensi ML Kit model *on-demand* atau *bundled* secara bijak (jelaskan pilihan ukuran APK!).
7. **Kualitas Grafik Publikasi Global (Semua Penghasil Grafik):**
   - Wajib ekspor **SVG vektor** (per layer `<g>`), **Vector PDF** (`PdfDocument`), dan **PNG `300 DPI` / `600 DPI`**.
   - Preset lebar fisik kolom jurnal: **`84 mm`**, **`130 mm`**, **`174 mm`**, **`16:9` (338×190 mm)**, & custom.
   - **Preflight otomatis:** peringatan bila teks efektif `< 6 pt` atau DPI `< 300`, nol label terpotong/overlap!
   - Palet **`Journal Crisp Light`**, **`APA Monochrome`**, **`Okabe-Ito`**, **`Viridis`**, **`Plasma`**, **`Dark Preview`**, plus **Simulasi Buta Warna** (*Normal, Grayscale, Protanopia, Deuteranopia, Tritanopia* via transformasi linear-RGB 3×3 Viénot)!

---

## 5. DAFTAR LENGKAP ALAT YANG WAJIB BERFUNGSI 100% (NO OMISSIONS!)

### Kategori 1 — Literatur, Jurnal & Penulisan
1. **Artikel Jurnal Multi-Sumber + Filter Penerbit Besar + AI Grounding:**
   - **Open API (tanpa key):** **OpenAlex** (`api.openalex.org`, + OQL opsional), **Crossref** (`api.crossref.org/works`), **DOAJ v4** (`doaj.org/api/v4/search/articles/...`), **arXiv** (`export.arxiv.org/api/query`, **1 req/3s + atribusi resmi!**), **Europe PMC / PubMed** (NCBI E-utilities), **OpenAIRE Graph API** *(bukan Search API lama!)*, **Unpaywall** (`email` polite opsional), **ORCID Public API**.
   - **Filter Penerbit Besar (legal via Crossref `filter=prefix:...` & OpenAlex — verifikasi lewat `/members`!):** **Elsevier (`10.1016`)**, **Wiley (`10.1002`)**, **Taylor & Francis (`10.1080`)**, **SAGE (`10.1177`)**, **CUP (`10.1017`)**, **OUP (`10.1093`)**, **Springer Nature (`10.1007`)**, **IEEE (`10.1109`)**, **MDPI (`10.3390`)**, + badge status akses (`OA`, `Green OA Unpaywall`, `Subscription — Buka di Penerbit`).
   - **BYOK Opsional (Keystore!):** **Semantic Scholar** (`x-api-key`, 1 RPS, fallback ramah `429`), **Springer Nature Meta API v2** (key gratis 500/hari), **Elsevier/Scopus API** (tangani jujur `401`/`403` entitlement!).
   - **Deep-Link Resmi (tanpa scraping):** **Google Scholar**, **Garuda**, **SINTA**.
   - **Mode Pencarian AI Web Grounding** (Firebase AI Logic `groundingMetadata` → tautan asli + label verifikasi).
   - Deduplikasi DOI/judul, filter tahun/OA/tipe/sort, bookmark offline, ekspor `.ris`/`.bib`, kirim ke Generator Sitasi, *Ringkas dengan AI* (dari abstrak nyata), & tombol *Peta Karya Serupa*.
2. **Generator Sitasi 4-Mode:** input manual / hasil jurnal / DOI lookup Crossref / Barcode ISBN kamera → **APA 7, IEEE, Chicago Author-Date, Harvard, MLA 9, Vancouver, BibTeX, RIS** → 4 output sekaligus: *Daftar Pustaka* (italics benar!), *Tidak Langsung (naratif & parentetik)*, *Langsung Pendek (<40 kata + hlm.)*, *Langsung Blok (≥40 kata + hlm.)*; aturan 1/2/3+ penulis (`dkk.`/`et al.`), tanpa tahun (`t.t.`/`n.d.`), ekspor batch!
3. **Boolean Search String Translator:** 1 kueri AST → **Scopus, WoS, PubMed, Dimensions, OpenAlex OQL, DOAJ, arXiv** + peringatan operator tidak portabel.
4. **Parafrase Akademik, Kamus Istilah ID ↔ EN & KWIC Concordance** (`±N` kata konteks lokal).
5. **Auto-Caption, Alt-Text & Paragraf Metode Deterministik (`ID` & `EN`)** (terhubung ke seluruh alat statistik/SLR/grafik!).

### Kategori 2 — Alat Kuantitatif & Statistik
6. **Ukuran Sampel, Teknik Sampling & Random Number Picker (LaTeX Asli Ringan!):**
   - **Rumus + keterangan simbol + substitusi transparan + rujukan metodolog:** Slovin, Yamane, Cochran (tak hingga & FPC), Lemeshow, Krejcie & Morgan, Isaac & Michael (1%/5%/10%), Estimasi Mean, 2 Proporsi/2 Mean (*power* 80%/90%), Rule of Thumb regresi/SEM (*Hair/Green*).
   - **Alokasi Stratified Sampling** (proporsional & disproporsional).
   - **Ensiklopedia 11 Teknik Sampling** (Probability & Non-Probability + contoh kasus).
   - **Random Number Picker** (deterministik `seed`, simple & systematic `k = N/n`, ekspor CSV).
7. **Power Analysis & Effect Size Suite (`Q1`, `Q2`, `Q3`, `Q11`):**
   - *A priori / Post-hoc / Sensitivity MDE* (*t-test*, *ANOVA*, *r*, *Chi-Square*, regresi $f^2$).
   - *Effect Size Converter* (`d ↔ g ↔ r ↔ R² ↔ OR ↔ log(OR) ↔ η² ↔ ω² ↔ CLES ↔ NNT`).
   - *Multiple Testing Correction* (**Bonferroni, Holm-Bonferroni, Benjamini-Hochberg FDR**).
   - *CI Calculator* (**Wilson Score, Clopper-Pearson eksak, t-CI, Margin of Error**).
8. **Studio Analisis Statistik (`Q4`–`Q10` + Inti):**
   - **Input Data:** Paste Excel/Sheets (tab/koma), impor **CSV** & **Excel `.xlsx` ringan**, **OCR Tabel Kamera**, atau grid editor manual!
   - **Pre-Check Otomatis (`Assumptions`):** `% missing`, *outliers* (`IQR` & `|z|>3`), skewness/kurtosis, **Shapiro-Wilk** (`n<=5000`) / **KS-Lilliefors**, **Levene** homogenitas, + saran uji!
   - **Uji Wajib 100% Jalan & Teruji Numerik:** Deskriptif, **Table-1 Generator (`Q10`)**, Pearson `r`, Spearman `ρ`, Chi-Square (Independensi + *Goodness-of-Fit* + Cramér's V), **Fisher's Exact 2×2**, **McNemar**, **Cochran's Q**, **Friedman** (+ Kendall's W), One-Sample / Independent / Paired / **Welch's t-test**, Mann-Whitney U, Wilcoxon Signed-Rank, One-Way / **Welch's ANOVA** (+ Tukey / Games-Howell), Kruskal-Wallis, **Mann-Kendall & Sen's Slope (`Q8`)**, **Confusion Matrix / Diagnostic Metrics / ROC & AUC (`Q7`)**, **OLS Regresi Linier Berganda** (QR/Householder + `b, SE, t, p, R², Adj R², F`, **VIF, Tolerance, Condition Number, Durbin-Watson, Glejser/BP, Cook's D, Leverage, Ramsey RESET, HC3 Robust SE** — `Q9`!).
   - **Validitas & Reliabilitas Kuesioner (`Q6`):** Corrected Item-Total, **Cronbach's Alpha** (+ *Alpha if Item Deleted*), **KR-20 & KR-21**, **Split-Half Spearman-Brown**, **McDonald's Omega ($\omega$)**, dan **ICC (`1,1`, `2,1`, `3,1`)**.
   - **Meta-Analisis Dasar:** `MD`, `SMD`/Hedges' *g*, `OR`, `RR`, Fisher's *z*, Fixed/Random (`DL`), $Q/I^2/\tau^2$, **Forest Plot & Funnel Plot** vektor!
   - *(Metode ultra-kompleks seperti CB-SEM/PLS-SEM penuh atau Panel FE/RE/Logit: **hanya** tampilkan tombol *Run* bila benar-benar terimplementasi & lolos unit test numerik — jika tidak, tampilkan sebagai panduan pemilihan metode di Ensiklopedia Statistik, **bukan** tombol palsu!)*
9. **Custom Chart Builder (Grafik Publikasi):** Histogram, Density, Box Plot, Violin, **Raincloud**, Scatter + **OLS/LOESS + 95% CI**, **Annotated Correlation Heatmap** (`*`/`**`/`***`), **Divergent Stacked Bar (Likert 3/5/7 poin!)**, Lollipop/Dumbbell, Error Bar (SD/SE/95% CI), Q-Q Plot, ECDF, Coefficient Plot.

### Kategori 3 — Alat Kualitatif & SLR
10. **Penentuan Informan & Desain Kualitatif** (5 desain, 4 teknik, rujukan metodolog tanpa mengarang nomor halaman!).
11. **Saturation Curve Tracker (`L1`, *Guest et al., 2020*)** — *Base Size*, *Run Length*, *New Info Threshold*, kurva saturasi SVG/PDF!
12. **Panduan Wawancara Semi-Terstruktur** + **Voice-to-Memo & Transkrip (`SpeechRecognizer` lokal / timestamp)**.
13. **Coding Tema, Codebook Validator (`L8`), & Visualisasi Kualitatif:** UTF-8 char-index safe, *Code Frequency*, *Code Matrix Browser*, *Document Portrait Strip*, *Code Co-occurrence Mini-Map*.
14. **Inter-Coder Reliability (`L2`):** *% Agreement*, **Cohen's Kappa**, **Fleiss' Kappa** (`>= 3` coder), **Krippendorff's Alpha** (nominal/ordinal, tahan *missing*)!
15. **Trustworthiness & Audit Trail (`L3`, *Lincoln & Guba*)**, **6-Phase Thematic Tracker (`L4`, *Braun & Clarke*)**, **Framework Matrix (`L5`, *Ritchie & Spencer*)**, **Triangulation Matrix (`L6`)**, & **Anonymized Participant Table (`L7`, Keystore-protected mapping)**.
16. **SLR Mobile Suite:** Swipe Screening (`Include`/`Maybe`/`Exclude` + alasan + audit trail), **PRISMA 2020 Flow Diagram SVG/PDF/PNG** (validasi keseimbangan angka!), **RoB 2 / CASP / JBI Appraisal + Traffic-Light Plot**.

### Kategori 4 — *Mixed Methods* (`M1`–`M7`)
17. **Mixed Methods Design Wizard + Diagram Prosedural SVG (`M1`, *Creswell & Plano Clark*)**.
18. **Joint Display Matrix Builder (`M2`)** (kuanti ↔ kuali ↔ *Meta-Inference* → SVG/PDF/HTML/XLSX!).
19. **Data Transformation (`M3`: *Quantitizing* & *Qualitizing*)**.
20. **Extreme / Deviant Case Selector (`M4`)** (tarik outlier/residual tertinggi dari Studio Statistik!).
21. **MMAT 2018 Quality Appraisal + Traffic-Light SVG (`M5`)**.
22. **Instrument ↔ Interview Alignment Matrix / Kisi-Kisi (`M6`)** & **Integration Narrative / Divergence Logger (`M7`)**.

### Kategori 5 — Data Terbuka, Berita & Peta Riset
23. **Data Terbuka Real-Time + AI Indicator Assistant:** **World Bank** (preset diperluas + pencarian katalog `/v2/indicator` langsung!), **BPS WebAPI** (BYOK key di Keystore + pilih `domain`), **WHO GHO**, **data.go.id CKAN**, **Open-Meteo** — lengkap kartu transparansi (sumber, kode indikator, tahun update, tanggal akses, sitasi data, link resmi) + grafik kualitas publikasi!
24. **Berita Ekonomi, Politik & Riset Realtime (RSS/Atom resmi):** baca judul, media, waktu, gambar, & cuplikan langsung di dalam aplikasi + tombol *"Baca Lengkap"* di Chrome Custom Tabs!
25. **Peta Riset Mini:** *Seed-Paper Similarity & Prior/Derivative Mini-Map*, *Instant Topic Bubble Map*, *Publish or Perish Mini* (`h/g/m/e/hI,norm/AWCR`), & **Viewer File VOSviewer `.json`** (*pinch-zoom*, tap node!).

### Kategori 6 (Sub-Area Mobile) — Utilitas Khusus Skripsi & Perkuliahan
26. **Barcode / ISBN & DOI Camera Scanner** (`CameraX` + `ML Kit` → langsung masuk Generator Sitasi!).
27. **Camera Table / Questionnaire OCR** (`ML Kit` on-device offline → preview edit → kirim ke Studio Statistik / Coding Kualitatif!).
28. **Data Doctor Ringan** (cek `.ris`/`.bib`/`.csv`: missing DOI/abstrak, tahun aneh, duplikat, mojibake, *retracted*!).
29. **Kalkulator IPK / Target IPS** *(pertahankan & poles!)*, **Konverter `.ris`/`.bib` ↔ CSV**, **Checklist Progres Skripsi Bab I–V**, **Pomodoro Opsional**, & **Skripsi Formatting Helper** (jumlah kata/halaman, Romawi Bab I–V, penomoran Tabel/Gambar).

---

## 6. STRATEGI EKSEKUSI LOKAL (TANPA PR / TANPA GITHUB ACTIONS)

Kerjakan **bertahap per kelompok**, dan di akhir **SETIAP tahap** jalankan verifikasi lokal:
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```
*(Jangan lanjut ke tahap berikutnya sebelum tahap aktif kompilasi 100% hijau dan semua *unit test*-nya lulus!)*

- **Tahap 1 — Fondasi Desain, `ToolScaffold` & `AiToolBridge`:**
  Design tokens *Swiss Academic Precision* (Light/Dark/AMOLED + aksen mikro 6 kategori + `tnum`), `ToolScaffold` 4-zona, **`AiToolBridge` + `AiAssistantBottomSheet`** (Firebase AI Logic + privacy consent + offline fallback), **Engine Grafik Publikasi** (`SVG` + `PdfDocument` + `PNG 300/600 DPI` + preset `84/130/174 mm` + preflight + Viénot colorblind simulator!), **Tools Hub** baru, & *local Keystore BYOK vault*.
- **Tahap 2 — Kategori Literatur & Penulisan:**
  Artikel Jurnal multi-sumber (**DOAJ v4, arXiv 1 req/3s, Crossref prefix penerbit besar, OpenAlex, Europe PMC/PubMed, OpenAIRE Graph, Unpaywall, ORCID, BYOK, AI Grounding**), Generator Sitasi 4-mode, Boolean Translator, Parafrase/ID↔EN/KWIC, Auto-Caption/Methods.
- **Tahap 3 — Kuantitatif Presisi Tinggi:**
  Ukuran Sampel **LaTeX ringan** + Stratified + 11 teknik + Random Picker, `Q1–Q11` + Studio Statistik (Welford + QR/Householder OLS + Cronbach's Alpha + Meta-Analysis dasar), Custom Chart Builder (Raincloud, Likert, Corr Heatmap, dll.) + **unit test terhadap nilai rujukan baku!**
- **Tahap 4 — Kualitatif, SLR & *Mixed Methods*:**
  Informan, `L1–L8` (Guest Saturation, Fleiss/Krippendorff, Braun & Clarke, Framework, Triangulation, Anonymized P01, Codebook), Voice-to-Memo, SLR Swipe + **PRISMA 2020 SVG/PDF** + RoB 2/CASP/JBI, **`M1–M7` Mixed Methods** (Design Wizard SVG, Joint Display, Quantitizing/Qualitizing, Extreme Case Selector, MMAT 2018, Kisi-Kisi, Integration Logger).
- **Tahap 5 — Data Terbuka, Berita RSS & Peta Riset:**
  World Bank search + BPS BYOK + WHO/data.go.id/Open-Meteo + AI Indicator Assistant, Berita RSS/Atom resmi, Seed-Paper Map, Topic Bubbles, Publish or Perish Mini, VOSviewer `.json` viewer.
- **Tahap 6 — Utilitas Mobile & Final Polish:**
  Camera ISBN/DOI Scanner (`ML Kit`), Camera Table OCR (`ML Kit`), Data Doctor, Formatting Helper, Checklist Bab I–V, IPK/Konverter/Pomodoro, audit i18n `ID`/`EN`, audit anti-mock/dead-UI, & build final!

---

## 7. GATE VERIFIKASI WAJIB "ZERO HIASAN" (JALANKAN SEBELUM LAPOR SELESAI!)

1. **Pindai Otomatis Kode:** pastikan di `app/src/main/` terdapat **0 hasil** untuk:
   - `onClick = {}` / `onClick = { }` kosong
   - `TODO(` / `TODO:` / `FIXME` pada alur alat
   - string `"Segera hadir"` / `"Coming soon"` pada tombol aktif
   - `import androidx.compose.material.` (selain `material3` & `icons`)
   - array dummy hardcoded di layar produksi
   - `api_key` / token rahasia hardcoded!
2. **Kompilasi & Tes Lokal Final:**
   - `./gradlew :app:testDebugUnitTest` → **BUILD SUCCESSFUL** (cantumkan jumlah tes lulus!)
   - `./gradlew :app:lintDebug` → **0 fatal error**
   - `./gradlew :app:assembleDebug` → **APK terbentuk** (laporkan ukuran file APK dalam MB!)
   - *(Opsional bila keystore tersedia: uji `./gradlew :app:assembleRelease`!)*
3. **Wajib Tampilkan *Tabel Wiring Akhir* (Bukti Setiap Alat 100% Hidup!):**
   | # | Kategori | Nama Alat | Route / Screen | ViewModel & Engine Class | `Tanya AI` Terhubung? | Ekspor | Unit Test | Status |
   |---|---|---|---|---|---|---|---|---|
   *(Sertakan **setiap alat** dari #1 sampai #29 — jujur menandai mana yang `100% Teruji` dan mana yang `Perlu Uji Fisik Kamera/Jaringan/Key BPS`!)*

**MULAI SEKARANG DARI BAB 0: Pindai seluruh repo lokal `ANDROID-RAMA`, jalankan build baseline lokal, lalu eksekusi Tahap 1 hingga Tahap 6 secara bersih, ringan, estetik, dan 100% berfungsi nyata!**