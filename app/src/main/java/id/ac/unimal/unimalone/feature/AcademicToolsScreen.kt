package id.ac.unimal.unimalone.feature

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.SwissSectionLabel
import id.ac.unimal.unimalone.design.ToolAccentDomain
import id.ac.unimal.unimalone.design.ToolBadgeKind
import id.ac.unimal.unimalone.design.ToolScaffold
import id.ac.unimal.unimalone.design.UnimalMotion
import id.ac.unimal.unimalone.design.groupedCardShape
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.CampusLink
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GpaScenario
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.TargetGpaEstimate
import id.ac.unimal.unimalone.security.ApiKeyVault
import id.ac.unimal.unimalone.tools.CitationDraft
import id.ac.unimal.unimalone.tools.SlrRecord
import java.util.Locale

private enum class StudentTool(
    val domain: ToolAccentDomain,
    val badge: ToolBadgeKind,
    val titleId: String,
    val subtitleId: String,
    val icon: ImageVector,
    val guideText: String,
    val aiSuggestions: List<String>
) {
    // 1. Literatur, Jurnal & Penulisan
    JOURNALS(
        ToolAccentDomain.LITERATURE, ToolBadgeKind.API,
        "Artikel Jurnal", "OpenAlex, Crossref, DOAJ, arXiv, PubMed & AI Web",
        Icons.AutoMirrored.Outlined.MenuBook,
        "Cari artikel ilmiah lintas sumber terbuka (tanpa scraping). Gunakan filter penerbit besar, cek status retraksi Crossref, dan kirim langsung ke Sitasi atau SLR.",
        listOf("Ringkas temuan utama", "Temukan celah riset", "Bandingkan metode", "Saran kata kunci lanjutan")
    ),
    CITATION(
        ToolAccentDomain.LITERATURE, ToolBadgeKind.VERIFIED,
        "Generator Sitasi", "8 gaya akademik, 4 mode kutipan & ekspor batch",
        Icons.Outlined.FormatQuote,
        "Mendukung APA 7, IEEE, Chicago, Harvard, MLA 9, Vancouver, BibTeX, dan RIS. Penulis institusi & tahun kosong (t.t./n.d.) ditangani otomatis.",
        listOf("Bantu parafrase akademik", "Cek nada ilmiah", "Contoh kalimat sitasi")
    ),
    BOOLEAN(
        ToolAccentDomain.LITERATURE, ToolBadgeKind.OFFLINE,
        "Boolean Translator", "Konversi AST ke 7 database jurnal utama",
        Icons.Outlined.FilterAlt,
        "Tulis satu kueri Boolean (AND, OR, NOT, tanda kutip, wildcard *) lalu salin versi Scopus, WoS, PubMed, Dimensions, OpenAlex OQL, DOAJ, dan arXiv.",
        listOf("Optimalkan kueri ini", "Tambahkan sinonim istilah", "Cek risiko hasil terlalu sempit")
    ),
    WRITING(
        ToolAccentDomain.LITERATURE, ToolBadgeKind.OFFLINE,
        "Penulisan Akademik", "Cek gaya, KWIC, kamus ID↔EN & auto-caption",
        Icons.Outlined.EditNote,
        "Deteksi kalimat pasif/klise, konkordansi KWIC lokal (±N kata), kamus istilah metodologi ID↔EN, dan generator caption & paragraf metode deterministik.",
        listOf("Perhalus gaya akademik", "Cek kejelasan paragraf", "Saran transisi kalimat")
    ),

    // 2. Kuantitatif & Statistik
    SAMPLE_SIZE(
        ToolAccentDomain.QUANTITATIVE, ToolBadgeKind.VERIFIED,
        "Ukuran Sampel", "Slovin, Yamane, Cochran, G*Power & LaTeX",
        Icons.Outlined.Groups,
        "Hitung ukuran sampel dengan rumus LaTeX ter-render asli, substitusi angka, alokasi stratified proporsional, ensiklopedia 11 teknik, dan random picker deterministik.",
        listOf("Alasan memilih rumus ini", "Draf justifikasi Bab III", "Cek kecocokan populasi")
    ),
    POWER_META(
        ToolAccentDomain.QUANTITATIVE, ToolBadgeKind.VERIFIED,
        "Power, Effect & Meta", "A priori/MDE, d↔r↔OR, FDR, Fisher & Forest Plot",
        Icons.Outlined.Speed,
        "Analisis daya statistik (a priori, post-hoc, sensitivity MDE), konverter effect size, koreksi Bonferroni/Holm/BH FDR, Wilson/Clopper-Pearson CI, Fisher/McNemar/Mann-Kendall, dan Meta-Analisis DerSimonian-Laird.",
        listOf("Interpretasi power & MDE", "Jelaskan heterogenitas I²", "Draf pelaporan efek")
    ),
    STATS_STUDIO(
        ToolAccentDomain.QUANTITATIVE, ToolBadgeKind.VERIFIED,
        "Studio Statistik", "CSV/XLSX, Asumsi, Uji t/ANOVA/OLS, α & 12 grafik",
        Icons.Outlined.QueryStats,
        "Uji parametrik & non-parametrik teruji (beta tidak lengkap eksak untuk p-value t/F), OLS + VIF/DW/Glejser, reliabilitas Likert α, serta 12 grafik publikasi vektor.",
        listOf("Interpretasi hasil untuk Bab IV", "Jelaskan pelanggaran asumsi", "Saran uji alternatif", "Bantu draf caption akademik")
    ),
    STATS_QUICK(
        ToolAccentDomain.QUANTITATIVE, ToolBadgeKind.OFFLINE,
        "Statistik Deskriptif", "Mean, median, SD, kuartil, IQR & histogram",
        Icons.Outlined.Analytics,
        "Kalkulator statistik deskriptif cepat & stabil untuk satu kolom angka tanpa perlu impor berkas.",
        listOf("Ringkas sebaran data", "Apakah perlu uji non-parametrik?")
    ),

    // 3. Kualitatif & SLR
    QUALITATIVE(
        ToolAccentDomain.QUALITATIVE, ToolBadgeKind.OFFLINE,
        "Wawancara & Koding", "Informan, panduan, Voice-to-Memo & matriks",
        Icons.Outlined.RecordVoiceOver,
        "Kelola daftar informan, panduan wawancara semi-terstruktur, perekam Voice-to-Memo (izin mikrofon eksplisit), serta matriks kode kualitatif.",
        listOf("Cek kualitas pertanyaan wawancara", "Rapikan definisi codebook")
    ),
    QUAL_L1_L8(
        ToolAccentDomain.QUALITATIVE, ToolBadgeKind.VERIFIED,
        "Saturasi & Reliabilitas", "Guest 2020 (L1), Fleiss/Krippendorff (L2) & L3–L8",
        Icons.Outlined.Psychology,
        "Hitung kurva saturasi tema (Guest et al., 2020) dengan ekspor vektor, reliabilitas multi-koder (Fleiss' κ & Krippendorff's α tahan missing), checklist Lincoln-Guba, 6 fase Braun-Clarke, dan validator codebook.",
        listOf("Cek kesiapan saturasi", "Interpretasi Krippendorff's α", "Saran audit trail Bab III")
    ),
    SLR_PRISMA(
        ToolAccentDomain.QUALITATIVE, ToolBadgeKind.VERIFIED,
        "SLR & PRISMA 2020", "Screening RIS, PRISMA SVG/PDF, κ & RoB Plot",
        Icons.AutoMirrored.Outlined.FactCheck,
        "Saring catatan hasil pencarian (Include/Maybe/Exclude), impor RIS, validasi keseimbangan PRISMA 2020, hitung Cohen's κ, dan buat Traffic-Light RoB Plot vektor.",
        listOf("Jelaskan keseimbangan PRISMA", "Bantu narasi alur seleksi", "Interpretasi Cohen's κ")
    ),

    // 4. Mixed Methods
    MIXED_METHODS(
        ToolAccentDomain.MIXED_METHODS, ToolBadgeKind.VERIFIED,
        "Mixed Methods Suite", "Desain M1 SVG, Joint Display, M3–M5 MMAT",
        Icons.AutoMirrored.Outlined.CompareArrows,
        "Wizard desain Creswell & Plano Clark (diagram prosedural SVG), Joint Display Matrix, quantitizing (M3), selector kasus ekstrem (M4), dan appraisal MMAT 2018 (M5).",
        listOf("Sintesis meta-inference", "Tangani temuan divergen", "Justifikasi desain campuran")
    ),

    // 5. Data Terbuka, Berita & Peta Riset
    OPEN_DATA(
        ToolAccentDomain.OPEN_DATA_MAPS, ToolBadgeKind.API,
        "Data Terbuka", "World Bank, BPS BYOK, WHO, data.go.id & Meteo",
        Icons.Outlined.Assessment,
        "Tarik indikator makro ekonomi, kesehatan, dataset CKAN nasional, serta iklim historis ERA5 Open-Meteo secara langsung dengan kartu transparansi sumber.",
        listOf("Usulkan kode indikator BPS/WB", "Ringkas tren data aktual", "Saran narasi latar belakang")
    ),
    NEWS_RSS(
        ToolAccentDomain.OPEN_DATA_MAPS, ToolBadgeKind.API,
        "Berita & RSS Riset", "Feed RSS/Atom resmi kampus & kebijakan",
        Icons.Outlined.Newspaper,
        "Pantau judul, waktu terbit, dan cuplikan dari feed RSS/Atom resmi. Gunakan Chrome Custom Tabs untuk membaca penuh tanpa scraping.",
        listOf("Ringkas cuplikan berita", "Kaitan topik dengan riset")
    ),
    RESEARCH_MAPS(
        ToolAccentDomain.OPEN_DATA_MAPS, ToolBadgeKind.API,
        "Peta Riset & Metrik", "Seed-Paper, Topik, h/g/m/e/AWCR & VOSviewer",
        Icons.Outlined.Hub,
        "Visualisasi interaktif pinch-zoom karya acuan (Prior/Seed/Derivative), peta topik OpenAlex, metrik dampak gaya Publish or Perish, dan viewer VOSviewer JSON.",
        listOf("Interpretasi metrik dampak", "Saran strategi baca literatur")
    ),

    // 6. Utilitas Skripsi & Perkuliahan
    DATA_DOCTOR(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        "Data Doctor & Konverter", "Audit .ris/.bib/.csv & konversi format",
        Icons.Outlined.MedicalServices,
        "Periksa skor kesehatan berkas bibliografi (duplikat, DOI/abstrak kosong, tahun janggal, mojibake) dan konversi antar RIS, BibTeX, CSV, dan APA 7.",
        listOf("Prioritas perbaikan data", "Dampak duplikat pada SLR")
    ),
    SKRIPSI_HELPER(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        "Skripsi, Checklist & ISBN", "Bab I–V, format kata/tabel & Open Library ISBN",
        Icons.Outlined.Checklist,
        "Pantau checklist skripsi Bab I–V (tersimpan lokal), audit jumlah kata/halaman & urutan Tabel/Gambar, serta tarik metadata buku resmi dari ISBN Open Library.",
        listOf("Cek kekuatan rumusan masalah", "Saran rencana minggu ini")
    ),
    GPA(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        "Kalkulator IPK", "Simulasi SKS, nilai ulang & skenario",
        Icons.Outlined.School,
        "Simulasi IPK/IPS lokal tanpa mengubah data portal resmi.",
        listOf("Strategi menaikkan IPK")
    ),
    TARGET_GPA(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        "Target IPK", "Hitung IPS minimum dari sisa SKS",
        Icons.Outlined.TrackChanges,
        "Estimasi rata-rata nilai minimum untuk mencapai target IPK kelulusan.",
        listOf("Apakah target ini realistis?")
    ),
    POMODORO(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        "Fokus Pomodoro", "Timer 25/5/15 menit untuk sesi skripsi",
        Icons.Outlined.Timer,
        "Timer fokus terstruktur untuk menulis bab, mengolah data, atau membaca jurnal.",
        listOf("Saran target 1 sesi 25 menit")
    ),
    DIRECTORY(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        "Direktori Kampus", "Tautan resmi portal Universitas Malikussaleh",
        Icons.Outlined.Language,
        "Akses cepat seluruh portal akademik resmi Universitas Malikussaleh.",
        listOf("Panduan alur portal akademik")
    ),
    CACHE(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        "Cache & Log", "Kelola unduhan lokal & log diagnostik",
        Icons.Outlined.Storage,
        "Lihat pemakaian memori lokal lampiran PDF tanpa menghapus bookmark tersimpan.",
        listOf("Tips hemat ruang penyimpanan")
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicToolsScreen(
    settings: AppSettings,
    activeCourses: List<GpaCourseItem>,
    retakePolicy: RetakePolicy,
    savedScenarios: List<GpaScenario>,
    targetEstimate: TargetGpaEstimate?,
    campusDirectory: List<CampusLink>,
    totalDownloadBytes: Long,
    downloadedFileCount: Int,
    bookmarkCount: Int,
    onAddCourse: (name: String, credits: Int, grade: String, semester: String, code: String) -> Unit,
    onRemoveCourse: (String) -> Unit,
    onSetRetakePolicy: (RetakePolicy) -> Unit,
    onResetGpa: () -> Unit,
    onSaveScenario: (String) -> Unit,
    onLoadScenario: (GpaScenario) -> Unit,
    onDeleteScenario: (Long) -> Unit,
    onCalculateTarget: (currentGpa: Double, completedSks: Int, remainingSks: Int, targetGpa: Double) -> Unit,
    onClearDownloads: () -> Unit,
    onClearDiagnostics: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isEnglish = settings.language == AppLanguage.ENGLISH
    val apiKeyVault = remember(context) { ApiKeyVault(context) }
    val prefs = remember(context) { context.getSharedPreferences("unimal_tool_hub_v2", Context.MODE_PRIVATE) }

    var activeTool by remember { mutableStateOf<StudentTool?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDomainFilter by remember { mutableStateOf<ToolAccentDomain?>(null) }
    var showOnlyFavorites by remember { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf(prefs.getStringSet("fav_ids", emptySet()).orEmpty().toSet()) }
    var recentToolNames by remember {
        mutableStateOf(prefs.getString("recent_csv", "").orEmpty().split(',').filter { it.isNotBlank() })
    }
    var showApiKeysDialog by remember { mutableStateOf(false) }
    var aiPayloadForSheet by remember { mutableStateOf<AiContextPayload?>(null) }

    // Cross-tool data handoff state
    var pendingCitationDraft by remember { mutableStateOf<CitationDraft?>(null) }
    val pendingSlrRecords = remember { mutableStateListOf<SlrRecord>() }
    var pendingStatsText by remember { mutableStateOf<String?>(null) }

    var showAddCourseDialog by remember { mutableStateOf(false) }
    var showSaveScenarioDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTool != null) { activeTool = null }

    fun openTool(tool: StudentTool) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val nextRecent = (listOf(tool.name) + recentToolNames.filter { it != tool.name }).take(5)
        recentToolNames = nextRecent
        prefs.edit().putString("recent_csv", nextRecent.joinToString(",")).apply()
        activeTool = tool
    }

    fun toggleFavorite(tool: StudentTool) {
        val next = if (favoriteIds.contains(tool.name)) favoriteIds - tool.name else favoriteIds + tool.name
        favoriteIds = next
        prefs.edit().putStringSet("fav_ids", next).apply()
    }

    val gpaResult = remember(activeCourses, retakePolicy) { AcademicEngine.calculateGpa(activeCourses, retakePolicy) }
    val animatedGpaFraction by animateFloatAsState(
        targetValue = (gpaResult.gpa / 4.0).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = UnimalMotion.SpatialDefaultDamping, stiffness = 280f),
        label = "gpa_bar"
    )
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        AnimatedContent(
            targetState = activeTool,
            transitionSpec = {
                if (targetState != null && initialState == null) {
                    (fadeIn(tween(UnimalMotion.EnterDurationMs)) + slideInHorizontally { it / 8 }) togetherWith fadeOut(tween(UnimalMotion.ExitDurationMs))
                } else {
                    fadeIn(tween(UnimalMotion.EnterDurationMs)) togetherWith (fadeOut(tween(UnimalMotion.ExitDurationMs)) + slideOutHorizontally { it / 8 })
                }
            },
            label = "tools_navigation",
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()
        ) { currentTool ->
            if (currentTool == null) {
                ToolsHubExpressiveView(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    selectedDomain = selectedDomainFilter,
                    onSelectDomain = { selectedDomainFilter = it },
                    showOnlyFavorites = showOnlyFavorites,
                    onToggleOnlyFavorites = { showOnlyFavorites = !showOnlyFavorites },
                    favoriteIds = favoriteIds,
                    recentTools = recentToolNames.mapNotNull { n -> StudentTool.entries.find { it.name == n } },
                    onOpenApiKeys = { showApiKeysDialog = true },
                    gpaSummary = if (gpaResult.totalCredits > 0) String.format(Locale.US, "IPK %.2f", gpaResult.gpa) else null,
                    cacheSummary = if (downloadedFileCount > 0) String.format(Locale.US, "%.1f MiB", totalDownloadBytes / (1024.0 * 1024.0)) else null,
                    fieldColors = fieldColors,
                    onSelectTool = ::openTool
                )
            } else {
                ToolScaffold(
                    title = currentTool.titleId,
                    subtitle = currentTool.subtitleId,
                    domain = currentTool.domain,
                    badge = currentTool.badge,
                    guideText = currentTool.guideText,
                    isFavorite = favoriteIds.contains(currentTool.name),
                    onBack = { activeTool = null },
                    onToggleFavorite = { toggleFavorite(currentTool) },
                    onAskAi = {
                        aiPayloadForSheet = AiContextPayload(
                            toolId = currentTool.name,
                            toolTitle = currentTool.titleId,
                            category = currentTool.domain.titleId,
                            structuredInputs = when (currentTool) {
                                StudentTool.GPA -> "Jumlah MK aktif: ${activeCourses.size}, Kebijakan: $retakePolicy"
                                StudentTool.CACHE -> "File unduhan: $downloadedFileCount, Bookmark: $bookmarkCount"
                                StudentTool.SLR_PRISMA -> "Antrean SLR aktif: ${pendingSlrRecords.size} catatan"
                                else -> "Pengguna sedang membuka alat ${currentTool.titleId}."
                            },
                            computedOutputs = when (currentTool) {
                                StudentTool.GPA -> "IPK Simulasi = ${String.format(Locale.US, "%.2f", gpaResult.gpa)}, Total SKS = ${gpaResult.totalCredits}"
                                StudentTool.TARGET_GPA -> targetEstimate?.let { "Target tercapai=${it.isAchievable}, rata-rata min=${String.format(Locale.US, "%.2f", it.requiredAverage)}" }.orEmpty()
                                else -> ""
                            },
                            suggestedActions = currentTool.aiSuggestions
                        )
                    }
                ) {
                    when (currentTool) {
                        StudentTool.JOURNALS -> JournalMultiSourceView(
                            apiKeyVault = apiKeyVault,
                            fieldColors = fieldColors,
                            onOpenApiKeys = { showApiKeysDialog = true },
                            onSendToCitation = { draft -> pendingCitationDraft = draft; openTool(StudentTool.CITATION) },
                            onSendToSlr = { art ->
                                if (pendingSlrRecords.none { it.id == art.id }) {
                                    pendingSlrRecords.add(SlrRecord(art.id, art.title, art.authors.joinToString("; "), art.year?.toString().orEmpty(), art.abstractText.orEmpty(), art.doi.orEmpty()))
                                }
                                onShowMessage("Ditambahkan ke antrean SLR (${pendingSlrRecords.size}).")
                            },
                            onShowMessage = onShowMessage
                        )
                        StudentTool.CITATION -> CitationBuilderEnhancedView(pendingCitationDraft, fieldColors, { openTool(StudentTool.SKRIPSI_HELPER) }, onShowMessage)
                        StudentTool.BOOLEAN -> BooleanTranslatorView(fieldColors, onShowMessage)
                        StudentTool.WRITING -> AcademicWritingToolView(fieldColors, onShowMessage)
                        StudentTool.SAMPLE_SIZE -> SamplingEnhancedSuiteView(fieldColors, onShowMessage)
                        StudentTool.POWER_META -> PowerAndMetaSuiteView(fieldColors, onShowMessage = onShowMessage)
                        StudentTool.STATS_STUDIO -> StatisticsStudioView(pendingStatsText, fieldColors, onShowMessage)
                        StudentTool.STATS_QUICK -> DescriptiveStatsToolView(fieldColors, onShowMessage)
                        StudentTool.QUALITATIVE -> QualitativeToolsContent(fieldColors, onShowMessage)
                        StudentTool.QUAL_L1_L8 -> QualitativeL1ToL8View(fieldColors, onShowMessage)
                        StudentTool.SLR_PRISMA -> SlrScreeningToolView(pendingSlrRecords.toList(), fieldColors, onShowMessage)
                        StudentTool.MIXED_METHODS -> MixedMethodsSuiteView(fieldColors, onShowMessage)
                        StudentTool.OPEN_DATA -> OpenDataExtendedHubView(apiKeyVault, fieldColors, { showApiKeysDialog = true }, onShowMessage)
                        StudentTool.NEWS_RSS -> ResearchNewsRssView(fieldColors, onShowMessage)
                        StudentTool.RESEARCH_MAPS -> ResearchMapsView(fieldColors, { draft -> pendingCitationDraft = draft; openTool(StudentTool.CITATION) }, onShowMessage)
                        StudentTool.DATA_DOCTOR -> MobileThesisUtilsView(ThesisUtilTab.DATA_DOCTOR, fieldColors, { draft -> pendingCitationDraft = draft; openTool(StudentTool.CITATION) }, onShowMessage)
                        StudentTool.SKRIPSI_HELPER -> MobileThesisUtilsView(ThesisUtilTab.CHECKLIST, fieldColors, { draft -> pendingCitationDraft = draft; openTool(StudentTool.CITATION) }, onShowMessage)
                        StudentTool.GPA -> GpaCalculatorSubView(isEnglish, gpaResult, animatedGpaFraction, activeCourses, retakePolicy, savedScenarios, onSetRetakePolicy, { showAddCourseDialog = true }, { if (activeCourses.isNotEmpty()) showSaveScenarioDialog = true }, { if (activeCourses.isNotEmpty()) showResetConfirm = true }, onRemoveCourse, onLoadScenario, onDeleteScenario)
                        StudentTool.TARGET_GPA -> TargetGpaSubView(gpaResult, targetEstimate, fieldColors, onCalculateTarget)
                        StudentTool.POMODORO -> PomodoroTimerToolView()
                        StudentTool.DIRECTORY -> CampusDirectorySubView(isEnglish, campusDirectory) { link -> ExternalIntentHelper.openCampusUrl(context, link.url, settings.allowPortalHttp) }
                        StudentTool.CACHE -> CacheManagementSubView(settings, totalDownloadBytes, downloadedFileCount, bookmarkCount, { showClearCacheConfirm = true }, onClearDiagnostics)
                    }
                }
            }
        }
    }

    aiPayloadForSheet?.let { payload ->
        AiAssistantBottomSheet(
            payload = payload,
            onDismiss = { aiPayloadForSheet = null },
            onShowMessage = onShowMessage
        )
    }

    if (showApiKeysDialog) {
        ApiKeysSettingsDialog(apiKeyVault, fieldColors, { showApiKeysDialog = false }, onShowMessage)
    }

    if (showAddCourseDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var sksText by remember { mutableStateOf("3") }
        var semester by remember { mutableStateOf("Semester 1") }
        var selectedGrade by remember { mutableStateOf("A") }
        val parsedSks = sksText.trim().toIntOrNull()
        val canSave = name.isNotBlank() && parsedSks != null && parsedSks in 1..24
        AlertDialog(
            onDismissRequest = { showAddCourseDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.gpa_add_course)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.gpa_course_name)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = sksText, onValueChange = { sksText = it }, label = { Text(stringResource(R.string.gpa_sks)) }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        TextField(value = semester, onValueChange = { semester = it }, label = { Text("Semester") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1.4f))
                    }
                    TextField(value = code, onValueChange = { code = it }, label = { Text("Kode MK (opsional)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        AcademicEngine.defaultGradeScale.keys.forEach { g -> MinimalFilterPill(g, selectedGrade == g, { selectedGrade = g }) }
                    }
                }
            },
            confirmButton = {
                Button(enabled = canSave, onClick = { onAddCourse(name.trim(), parsedSks ?: 3, selectedGrade, semester.trim().ifBlank { "Semester 1" }, code.trim()); showAddCourseDialog = false }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showAddCourseDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showSaveScenarioDialog) {
        var scenarioName by remember { mutableStateOf("Simulasi Semester") }
        AlertDialog(
            onDismissRequest = { showSaveScenarioDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Simpan skenario IPK") },
            text = { TextField(value = scenarioName, onValueChange = { scenarioName = it }, label = { Text("Nama skenario") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(enabled = scenarioName.isNotBlank(), onClick = { onSaveScenario(scenarioName.trim()); showSaveScenarioDialog = false }) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton(onClick = { showSaveScenarioDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showResetConfirm) {
        ConfirmationDialog("Reset kalkulator?", "Daftar mata kuliah aktif akan dikosongkan. Skenario tersimpan aman.", stringResource(R.string.action_reset), stringResource(R.string.action_cancel), { showResetConfirm = false; onResetGpa() }, { showResetConfirm = false }, isDestructive = true)
    }

    if (showClearCacheConfirm) {
        ConfirmationDialog("Bersihkan unduhan?", "Hapus $downloadedFileCount lampiran lokal (${String.format(Locale.US, "%.2f", totalDownloadBytes / (1024.0 * 1024.0))} MiB)? Bookmark aman.", stringResource(R.string.action_clear), stringResource(R.string.action_cancel), { showClearCacheConfirm = false; onClearDownloads() }, { showClearCacheConfirm = false }, isDestructive = true)
    }
}

@Composable
private fun ToolsHubExpressiveView(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedDomain: ToolAccentDomain?,
    onSelectDomain: (ToolAccentDomain?) -> Unit,
    showOnlyFavorites: Boolean,
    onToggleOnlyFavorites: () -> Unit,
    favoriteIds: Set<String>,
    recentTools: List<StudentTool>,
    onOpenApiKeys: () -> Unit,
    gpaSummary: String?,
    cacheSummary: String?,
    fieldColors: androidx.compose.material3.TextFieldColors,
    onSelectTool: (StudentTool) -> Unit
) {
    val semantic = LocalSemanticColors.current
    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val filtered = remember(q, selectedDomain, showOnlyFavorites, favoriteIds) {
        StudentTool.entries.filter { t ->
            val matchQ = q.isBlank() || t.titleId.lowercase(Locale.ROOT).contains(q) || t.subtitleId.lowercase(Locale.ROOT).contains(q) || t.domain.shortLabel.lowercase(Locale.ROOT).contains(q)
            val matchDomain = selectedDomain == null || t.domain == selectedDomain
            val matchFav = !showOnlyFavorites || favoriteIds.contains(t.name)
            matchQ && matchDomain && matchFav
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.domain } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).testTag("tools_hub_grid"),
        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "hub_hdr") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alat Riset",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.02).sp)
                        )
                        Text(
                            text = "${StudentTool.entries.size} alat aktif · 6 kategori · AI terhubung",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onToggleOnlyFavorites,
                            shape = RoundedCornerShape(12.dp),
                            color = if (showOnlyFavorites) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, semantic.hairline),
                            modifier = Modifier.size(48.dp).testTag("tools_fav_filter_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Star, contentDescription = "Filter favorit", modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(
                            onClick = onOpenApiKeys,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, semantic.hairline),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("tools_api_keys_button")
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Key, contentDescription = "API Key", modifier = Modifier.size(18.dp))
                                Text("Key", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                TextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari alat, uji statistik, rumus, atau sumber...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("tools_search_input")
                )

                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MinimalFilterPill("Semua", selectedDomain == null, { onSelectDomain(null) })
                    ToolAccentDomain.entries.forEach { d ->
                        MinimalFilterPill(d.shortLabel, selectedDomain == d, { onSelectDomain(if (selectedDomain == d) null else d) })
                    }
                }

                if (recentTools.isNotEmpty() && q.isBlank() && selectedDomain == null) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        recentTools.forEach { rt ->
                            Surface(
                                onClick = { onSelectTool(rt) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, semantic.hairline),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(rt.icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = rt.domain.accentColor())
                                    Text(rt.titleId, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2 Bento Hero Featured Cards (when showing unfiltered hub)
        if (q.isBlank() && selectedDomain == null && !showOnlyFavorites) {
            item(key = "bento_featured") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BentoHeroToolCard(
                        tool = StudentTool.JOURNALS,
                        eyebrow = "UNGGULAN",
                        onClick = { onSelectTool(StudentTool.JOURNALS) },
                        modifier = Modifier.weight(1f)
                    )
                    BentoHeroToolCard(
                        tool = StudentTool.STATS_STUDIO,
                        eyebrow = "ANALISIS",
                        onClick = { onSelectTool(StudentTool.STATS_STUDIO) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        ToolAccentDomain.entries.forEach { domain ->
            val items = grouped[domain].orEmpty()
            if (items.isNotEmpty()) {
                item(key = "group_${domain.name}") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SwissSectionLabel(text = domain.titleId, accent = domain.accentColor())
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            items.forEachIndexed { idx, tool ->
                                val extraBadge = when (tool) {
                                    StudentTool.GPA -> gpaSummary
                                    StudentTool.CACHE -> cacheSummary
                                    else -> null
                                }
                                GroupedToolRow(
                                    tool = tool,
                                    shape = groupedCardShape(idx, items.size),
                                    isFavorite = favoriteIds.contains(tool.name),
                                    extraBadge = extraBadge,
                                    onClick = { onSelectTool(tool) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoHeroToolCard(
    tool: StudentTool,
    eyebrow: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = tool.domain.accentColor()
    val semantic = LocalSemanticColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, semantic.hairline),
        modifier = modifier.heightIn(min = 126.dp).testTag("bento_${tool.name.lowercase(Locale.ROOT)}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tool.domain.containerColor()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tool.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.08.sp, fontWeight = FontWeight.SemiBold),
                    color = accent
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tool.titleId, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tool.subtitleId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun GroupedToolRow(
    tool: StudentTool,
    shape: RoundedCornerShape,
    isFavorite: Boolean,
    extraBadge: String?,
    onClick: () -> Unit
) {
    val accent = tool.domain.accentColor()
    val semantic = LocalSemanticColors.current
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, semantic.hairline),
        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp).testTag("tool_card_${tool.name.lowercase(Locale.ROOT)}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tool.domain.containerColor()),
                contentAlignment = Alignment.Center
            ) {
                Icon(tool.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tool.titleId, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (isFavorite) Icon(Icons.Outlined.Star, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                }
                Text(tool.subtitleId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!extraBadge.isNullOrBlank()) {
                Surface(color = tool.domain.containerColor(), shape = RoundedCornerShape(6.dp)) {
                    Text(extraBadge, style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
        }
    }
}
