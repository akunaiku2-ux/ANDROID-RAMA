/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Hub utama seluruh tab Alat plus wiring scaffold, menu data contoh, konteks AI, dan routing ke tiap sub-alat riset tanpa bikin navigasi njelimet.
 */

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.LocalToolAiContextRegistry
import id.ac.unimal.unimalone.ai.ToolAiContextRegistry
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.app.UnimalOneApplication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.GroupedHairlineList
import id.ac.unimal.unimalone.design.LocalReducedMotion
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.SwissSectionLabel
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.design.ToolAccentDomain
import id.ac.unimal.unimalone.design.ToolBadgeKind
import id.ac.unimal.unimalone.design.ToolScaffold
import id.ac.unimal.unimalone.design.UnimalMotion
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.CampusLink
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GpaScenario
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.TargetGpaEstimate
import id.ac.unimal.unimalone.security.ApiKeyVault
import id.ac.unimal.unimalone.tools.CitationDraft
import id.ac.unimal.unimalone.tools.LocalIsSampleDataActive
import id.ac.unimal.unimalone.tools.LocalSampleModeRegistry
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import id.ac.unimal.unimalone.tools.SampleModeRegistry
import id.ac.unimal.unimalone.tools.SlrRecord
import java.util.Locale
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import androidx.compose.ui.focus.FocusRequester

private enum class StudentTool(
    val domain: ToolAccentDomain,
    val badge: ToolBadgeKind,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    @StringRes val guideRes: Int,
    val aiSuggestions: List<String>
) {
    // 1. Literatur, Jurnal & Penulisan
    JOURNALS(
        ToolAccentDomain.LITERATURE, ToolBadgeKind.API,
        R.string.tool_journals_title, R.string.tool_journals_sub,
        Icons.AutoMirrored.Outlined.MenuBook,
        R.string.tool_journals_guide,
        listOf("Ringkas temuan utama", "Temukan celah riset", "Bandingkan metode", "Saran kata kunci lanjutan")
    ),
    CITATION(
        ToolAccentDomain.LITERATURE, ToolBadgeKind.VERIFIED,
        R.string.tool_citation_title, R.string.tool_citation_sub,
        Icons.Outlined.FormatQuote,
        R.string.tool_citation_guide,
        listOf("Bantu parafrase akademik", "Cek nada ilmiah", "Contoh kalimat sitasi")
    ),
    BOOLEAN(
        ToolAccentDomain.LITERATURE, ToolBadgeKind.OFFLINE,
        R.string.tool_boolean_title, R.string.tool_boolean_sub,
        Icons.Outlined.FilterAlt,
        R.string.tool_boolean_guide,
        listOf("Optimalkan kueri ini", "Tambahkan sinonim istilah", "Cek risiko hasil terlalu sempit")
    ),
    WRITING(
        ToolAccentDomain.LITERATURE, ToolBadgeKind.OFFLINE,
        R.string.tool_writing_title, R.string.tool_writing_sub,
        Icons.Outlined.EditNote,
        R.string.tool_writing_guide,
        listOf("Perhalus gaya akademik", "Cek kejelasan paragraf", "Saran transisi kalimat")
    ),

    // 2. Kuantitatif & Statistik
    SAMPLE_SIZE(
        ToolAccentDomain.QUANTITATIVE, ToolBadgeKind.VERIFIED,
        R.string.tool_sample_size_title, R.string.tool_sample_size_sub,
        Icons.Outlined.Groups,
        R.string.tool_sample_size_guide,
        listOf("Alasan memilih rumus ini", "Draf justifikasi Bab III", "Cek kecocokan populasi")
    ),
    POWER_META(
        ToolAccentDomain.QUANTITATIVE, ToolBadgeKind.VERIFIED,
        R.string.tool_power_meta_title, R.string.tool_power_meta_sub,
        Icons.Outlined.Speed,
        R.string.tool_power_meta_guide,
        listOf("Interpretasi power & MDE", "Jelaskan heterogenitas I²", "Draf pelaporan efek")
    ),
    STATS_STUDIO(
        ToolAccentDomain.QUANTITATIVE, ToolBadgeKind.VERIFIED,
        R.string.tool_stats_studio_title, R.string.tool_stats_studio_sub,
        Icons.Outlined.QueryStats,
        R.string.tool_stats_studio_guide,
        listOf("Interpretasi hasil untuk Bab IV", "Jelaskan pelanggaran asumsi", "Saran uji alternatif", "Bantu draf caption akademik")
    ),
    STATS_QUICK(
        ToolAccentDomain.QUANTITATIVE, ToolBadgeKind.OFFLINE,
        R.string.tool_stats_quick_title, R.string.tool_stats_quick_sub,
        Icons.Outlined.Analytics,
        R.string.tool_stats_quick_guide,
        listOf("Ringkas sebaran data", "Apakah perlu uji non-parametrik?")
    ),

    // 3. Kualitatif & SLR
    QUALITATIVE(
        ToolAccentDomain.QUALITATIVE, ToolBadgeKind.OFFLINE,
        R.string.tool_qualitative_title, R.string.tool_qualitative_sub,
        Icons.Outlined.RecordVoiceOver,
        R.string.tool_qualitative_guide,
        listOf("Cek kualitas pertanyaan wawancara", "Rapikan definisi codebook")
    ),
    QUAL_L1_L8(
        ToolAccentDomain.QUALITATIVE, ToolBadgeKind.VERIFIED,
        R.string.tool_qual_l1_l8_title, R.string.tool_qual_l1_l8_sub,
        Icons.Outlined.Psychology,
        R.string.tool_qual_l1_l8_guide,
        listOf("Cek kesiapan saturasi", "Interpretasi Krippendorff's α", "Saran audit trail Bab III")
    ),
    SLR_PRISMA(
        ToolAccentDomain.QUALITATIVE, ToolBadgeKind.VERIFIED,
        R.string.tool_slr_prisma_title, R.string.tool_slr_prisma_sub,
        Icons.AutoMirrored.Outlined.FactCheck,
        R.string.tool_slr_prisma_guide,
        listOf("Jelaskan keseimbangan PRISMA", "Bantu narasi alur seleksi", "Interpretasi Cohen's κ")
    ),

    // 4. Mixed Methods
    MIXED_METHODS(
        ToolAccentDomain.MIXED_METHODS, ToolBadgeKind.VERIFIED,
        R.string.tool_mixed_methods_title, R.string.tool_mixed_methods_sub,
        Icons.AutoMirrored.Outlined.CompareArrows,
        R.string.tool_mixed_methods_guide,
        listOf("Sintesis meta-inference", "Tangani temuan divergen", "Justifikasi desain campuran")
    ),

    // 5. Data Terbuka, Berita & Peta Riset
    OPEN_DATA(
        ToolAccentDomain.OPEN_DATA_MAPS, ToolBadgeKind.API,
        R.string.tool_open_data_title, R.string.tool_open_data_sub,
        Icons.Outlined.Assessment,
        R.string.tool_open_data_guide,
        listOf("Usulkan kode indikator BPS/WB", "Ringkas tren data aktual", "Saran narasi latar belakang")
    ),
    NEWS_RSS(
        ToolAccentDomain.OPEN_DATA_MAPS, ToolBadgeKind.API,
        R.string.tool_news_rss_title, R.string.tool_news_rss_sub,
        Icons.Outlined.Newspaper,
        R.string.tool_news_rss_guide,
        listOf("Ringkas cuplikan berita", "Kaitan topik dengan riset")
    ),
    RESEARCH_MAPS(
        ToolAccentDomain.OPEN_DATA_MAPS, ToolBadgeKind.API,
        R.string.tool_research_maps_title, R.string.tool_research_maps_sub,
        Icons.Outlined.Hub,
        R.string.tool_research_maps_guide,
        listOf("Interpretasi metrik dampak", "Saran strategi baca literatur")
    ),

    // 6. Utilitas Skripsi & Perkuliahan
    DATA_DOCTOR(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        R.string.tool_data_doctor_title, R.string.tool_data_doctor_sub,
        Icons.Outlined.MedicalServices,
        R.string.tool_data_doctor_guide,
        listOf("Prioritas perbaikan data", "Dampak duplikat pada SLR")
    ),
    SKRIPSI_HELPER(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        R.string.tool_skripsi_helper_title, R.string.tool_skripsi_helper_sub,
        Icons.Outlined.Checklist,
        R.string.tool_skripsi_helper_guide,
        listOf("Cek kekuatan rumusan masalah", "Saran rencana minggu ini")
    ),
    GPA(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        R.string.tool_gpa_title, R.string.tool_gpa_sub,
        Icons.Outlined.School,
        R.string.tool_gpa_guide,
        listOf("Strategi menaikkan IPK")
    ),
    TARGET_GPA(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        R.string.tool_target_gpa_title, R.string.tool_target_gpa_sub,
        Icons.Outlined.TrackChanges,
        R.string.tool_target_gpa_guide,
        listOf("Apakah target ini realistis?")
    ),
    POMODORO(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        R.string.tool_pomodoro_title, R.string.tool_pomodoro_sub,
        Icons.Outlined.Timer,
        R.string.tool_pomodoro_guide,
        listOf("Saran target 1 sesi 25 menit")
    ),
    DIRECTORY(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        R.string.tool_directory_title, R.string.tool_directory_sub,
        Icons.Outlined.Language,
        R.string.tool_directory_guide,
        listOf("Panduan alur portal akademik")
    ),
    CACHE(
        ToolAccentDomain.MOBILE_THESIS, ToolBadgeKind.OFFLINE,
        R.string.tool_cache_title, R.string.tool_cache_sub,
        Icons.Outlined.Storage,
        R.string.tool_cache_guide,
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
    onShowMessage: (String) -> Unit = {},
    onShowUndoMessage: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isEnglish = settings.language == AppLanguage.ENGLISH
    val apiKeyVault = remember(context) { ApiKeyVault(context) }
    val prefs = remember(context) { context.getSharedPreferences("unimal_tool_hub_v2", Context.MODE_PRIVATE) }
    val aiContextRegistry = remember { ToolAiContextRegistry() }
    val gpaCourseNameFocusRequester = remember { FocusRequester() }
    val gpaScenarioFocusRequester = remember { FocusRequester() }
    val app = context.applicationContext as? UnimalOneApplication
    val toolsViewModel: ResearchToolsViewModel? = if (app != null) {
        viewModel(factory = ResearchToolsViewModel.Factory(app.container.researchToolsRepository))
    } else null

    var activeTool by rememberSaveable { mutableStateOf<StudentTool?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedDomainFilter by rememberSaveable { mutableStateOf<ToolAccentDomain?>(null) }
    var showOnlyFavorites by rememberSaveable { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf(prefs.getStringSet("fav_ids", emptySet()).orEmpty().toSet()) }
    var recentToolNames by remember {
        mutableStateOf(prefs.getString("recent_csv", "").orEmpty().split(',').filter { it.isNotBlank() })
    }
    var showApiKeysDialog by remember { mutableStateOf(false) }
    var aiPayloadForSheet by remember { mutableStateOf<AiContextPayload?>(null) }
    val sampleRegistry = remember { SampleModeRegistry() }
    var sampleGpaCourses by remember { mutableStateOf<List<GpaCourseItem>?>(null) }

    // Cross-tool data handoff state
    var pendingCitationDraft by remember { mutableStateOf<CitationDraft?>(null) }
    val pendingSlrRecords = remember { mutableStateListOf<SlrRecord>() }
    var pendingStatsText by rememberSaveable { mutableStateOf<String?>(null) }
    var statsRawData by rememberSaveable(pendingStatsText) {
        mutableStateOf(pendingStatsText?.takeIf { it.isNotBlank() } ?: SAMPLE_CSV)
    }
    var statsIsSampleActive by rememberSaveable(pendingStatsText) {
        mutableStateOf(pendingStatsText.isNullOrBlank())
    }
    var statsTab by rememberSaveable { mutableIntStateOf(0) }
    var statsXCol by rememberSaveable { mutableIntStateOf(0) }
    var statsYCol by rememberSaveable { mutableIntStateOf(1) }
    val sampleSizeFormState = rememberSaveable(saver = SampleSizeFormState.Saver) { SampleSizeFormState() }
    val samplingSuiteFormState = rememberSaveable(saver = SamplingSuiteFormState.Saver) { SamplingSuiteFormState() }

    var showAddCourseDialog by rememberSaveable { mutableStateOf(false) }
    var showSaveScenarioDialog by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    var showClearCacheConfirm by rememberSaveable { mutableStateOf(false) }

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

    val displayedCourses = sampleGpaCourses ?: activeCourses
    val gpaResult = remember(displayedCourses, retakePolicy) { AcademicEngine.calculateGpa(displayedCourses, retakePolicy) }
    val reducedMotion = LocalReducedMotion.current
    val animatedGpaFraction by animateFloatAsState(
        targetValue = (gpaResult.gpa / 4.0).toFloat().coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = UnimalMotion.SpatialDefaultDamping, stiffness = 280f),
        label = "gpa_bar"
    )
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent
    )

    @Composable
    fun renderToolDetail(currentTool: StudentTool, onBackClick: () -> Unit) {
        val toolTitle = stringResource(currentTool.titleRes)
        val toolSubtitle = stringResource(currentTool.subtitleRes)
        val toolGuide = stringResource(currentTool.guideRes)
        val domainTitle = stringResource(currentTool.domain.titleRes)
        val res = LocalResources.current
        val isLiveSourceTool = currentTool == StudentTool.JOURNALS || currentTool == StudentTool.OPEN_DATA || currentTool == StudentTool.NEWS_RSS
        val isSampleActive = if (currentTool == StudentTool.GPA) {
            sampleGpaCourses != null
        } else {
            sampleRegistry.isSampleActive(currentTool.name)
        }
        val sampleLoadedMsg = stringResource(R.string.sample_loaded_msg)
        val sampleClearedMsg = stringResource(R.string.sample_cleared_msg)
        val loadSampleAction: (() -> Unit)? = when {
            currentTool == StudentTool.GPA -> ({
                val parsed = SampleAssetsLoader.parseGpaDemo(SampleAssetsLoader.readAsset(context, "gpa_sample.json"))
                sampleGpaCourses = parsed.courses
                sampleRegistry.markSample(StudentTool.GPA.name, true)
                onShowMessage(sampleLoadedMsg)
            })
            currentTool == StudentTool.TARGET_GPA -> ({
                val parsed = SampleAssetsLoader.parseGpaDemo(SampleAssetsLoader.readAsset(context, "gpa_sample.json"))
                sampleGpaCourses = parsed.courses
                sampleRegistry.markSample(StudentTool.TARGET_GPA.name, true)
                onShowMessage(sampleLoadedMsg)
            })
            sampleRegistry.hasHandler(currentTool.name) -> ({
                if (sampleRegistry.triggerLoad(currentTool.name)) {
                    if (!isLiveSourceTool) onShowMessage(sampleLoadedMsg)
                }
            })
            else -> null
        }
        val clearSampleAction: (() -> Unit)? = when {
            currentTool == StudentTool.GPA || currentTool == StudentTool.TARGET_GPA -> ({
                sampleGpaCourses = null
                sampleRegistry.markSample(currentTool.name, false)
                onShowMessage(sampleClearedMsg)
            })
            sampleRegistry.hasHandler(currentTool.name) -> ({
                sampleRegistry.triggerClear(currentTool.name)
                onShowMessage(sampleClearedMsg)
            })
            else -> null
        }
        ToolScaffold(
            title = toolTitle,
            subtitle = toolSubtitle,
            domain = currentTool.domain,
            badge = currentTool.badge,
            guideText = toolGuide,
            isFavorite = favoriteIds.contains(currentTool.name),
            onBack = onBackClick,
            onToggleFavorite = { toggleFavorite(currentTool) },
            isSampleActive = isSampleActive && !isLiveSourceTool,
            sampleActionLabel = stringResource(if (isLiveSourceTool) R.string.sample_live_preset_button else R.string.sample_try_button),
            onLoadSample = loadSampleAction,
            onClearSample = clearSampleAction,
            onAskAi = {
                val live = aiContextRegistry.get(currentTool.name)
                val syntheticFlag = isSampleActive && !isLiveSourceTool
                aiPayloadForSheet = live?.copy(
                    toolTitle = toolTitle,
                    category = domainTitle,
                    suggestedActions = live.suggestedActions.ifEmpty { currentTool.aiSuggestions },
                    isSampleData = live.isSampleData || syntheticFlag
                ) ?: AiContextPayload(
                    toolId = currentTool.name,
                    toolTitle = toolTitle,
                    category = domainTitle,
                    structuredInputs = when (currentTool) {
                        StudentTool.GPA -> "Active courses: ${displayedCourses.size}, Policy: $retakePolicy"
                        StudentTool.CACHE -> "Downloaded files: $downloadedFileCount, Bookmarks: $bookmarkCount"
                        StudentTool.SLR_PRISMA -> "SLR queue: ${pendingSlrRecords.size}"
                        else -> toolTitle
                    },
                    computedOutputs = when (currentTool) {
                        StudentTool.GPA -> "GPA = ${String.format(Locale.US, "%.2f", gpaResult.gpa)}, SKS = ${gpaResult.totalCredits}"
                        StudentTool.TARGET_GPA -> targetEstimate?.let { "Achievable=${it.isAchievable}, minAvg=${String.format(Locale.US, "%.2f", it.requiredAverage)}" }.orEmpty()
                        else -> ""
                    },
                    suggestedActions = currentTool.aiSuggestions,
                    isSampleData = syntheticFlag
                )
            }
        ) {
            CompositionLocalProvider(LocalIsSampleDataActive provides (isSampleActive && !isLiveSourceTool)) {
                when (currentTool) {
                    StudentTool.JOURNALS -> JournalMultiSourceView(
                        apiKeyVault = apiKeyVault,
                        fieldColors = fieldColors,
                        onOpenApiKeys = { showApiKeysDialog = true },
                        onSendToCitation = { draft -> pendingCitationDraft = draft; openTool(StudentTool.CITATION) },
                        onSendToSlr = { art ->
                            val rec = SlrRecord(art.id, art.title, art.authors.joinToString("; "), art.year?.toString().orEmpty(), art.abstractText.orEmpty(), art.doi.orEmpty())
                            if (pendingSlrRecords.none { it.id == art.id }) {
                                pendingSlrRecords.add(rec)
                            }
                            toolsViewModel?.upsertSlrRecord(rec)
                            onShowMessage(res.getString(R.string.tools_added_to_slr, pendingSlrRecords.size))
                        },
                        onShowMessage = onShowMessage
                    )
                    StudentTool.CITATION -> CitationBuilderEnhancedView(pendingCitationDraft, fieldColors, { openTool(StudentTool.SKRIPSI_HELPER) }, onShowMessage)
                    StudentTool.BOOLEAN -> BooleanTranslatorView(fieldColors, onShowMessage)
                    StudentTool.WRITING -> AcademicWritingToolView(fieldColors, onShowMessage)
                    StudentTool.SAMPLE_SIZE -> SamplingEnhancedSuiteView(samplingSuiteFormState, sampleSizeFormState, fieldColors, onShowMessage)
                    StudentTool.POWER_META -> PowerAndMetaSuiteView(fieldColors, onShowMessage = onShowMessage)
                    StudentTool.STATS_STUDIO -> StatisticsStudioView(
                        rawData = statsRawData,
                        onRawDataChange = { statsRawData = it },
                        isSampleActive = statsIsSampleActive,
                        onIsSampleActiveChange = { statsIsSampleActive = it },
                        tab = statsTab,
                        onTabChange = { statsTab = it },
                        xCol = statsXCol,
                        onXColChange = { statsXCol = it },
                        yCol = statsYCol,
                        onYColChange = { statsYCol = it },
                        fieldColors = fieldColors,
                        onShowMessage = onShowMessage
                    )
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
                    StudentTool.GPA -> GpaCalculatorSubView(
                        isEnglish = isEnglish,
                        gpaResult = gpaResult,
                        animatedGpaFraction = animatedGpaFraction,
                        activeCourses = displayedCourses,
                        retakePolicy = retakePolicy,
                        savedScenarios = savedScenarios,
                        onSetRetakePolicy = onSetRetakePolicy,
                        onOpenAddCourse = { showAddCourseDialog = true },
                        onOpenSaveScenario = { if (activeCourses.isNotEmpty() && sampleGpaCourses == null) showSaveScenarioDialog = true },
                        onOpenResetConfirm = {
                            if (sampleGpaCourses != null) {
                                sampleGpaCourses = null
                                sampleRegistry.markSample(StudentTool.GPA.name, false)
                            } else if (activeCourses.isNotEmpty()) showResetConfirm = true
                        },
                        onRemoveCourse = { courseId ->
                            val curSample = sampleGpaCourses
                            if (curSample != null) {
                                sampleGpaCourses = curSample.filterNot { it.id == courseId }
                            } else onRemoveCourse(courseId)
                        },
                        onLoadScenario = {
                            sampleGpaCourses = null
                            sampleRegistry.markSample(StudentTool.GPA.name, false)
                            onLoadScenario(it)
                        },
                        onDeleteScenario = onDeleteScenario,
                        onUndoRemoveCourse = { course ->
                            val curSample = sampleGpaCourses
                            if (curSample != null) {
                                sampleGpaCourses = curSample + course
                            } else {
                                onAddCourse(course.courseName, course.credits, course.letterGrade, course.semester, course.courseCode)
                            }
                        },
                        onShowUndoMessage = onShowUndoMessage
                    )
                    StudentTool.TARGET_GPA -> TargetGpaSubView(gpaResult, targetEstimate, fieldColors, onCalculateTarget)
                    StudentTool.POMODORO -> PomodoroTimerToolView()
                    StudentTool.DIRECTORY -> CampusDirectorySubView(isEnglish, campusDirectory) { link -> ExternalIntentHelper.openCampusUrl(context, link.url, settings.allowPortalHttp) }
                    StudentTool.CACHE -> CacheManagementSubView(settings, totalDownloadBytes, downloadedFileCount, bookmarkCount, { showClearCacheConfirm = true }, onClearDiagnostics)
                }
            }
        }
    }

    val semantic = LocalSemanticColors.current
    CompositionLocalProvider(
        LocalToolAiContextRegistry provides aiContextRegistry,
        LocalResearchToolsViewModel provides toolsViewModel,
        LocalSampleModeRegistry provides sampleRegistry
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp
            if (isExpanded) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(0.40f).fillMaxHeight()) {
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
                            onSelectTool = ::openTool,
                            selectedTool = activeTool
                        )
                    }
                    VerticalDivider(thickness = 0.5.dp, color = semantic.hairline)
                    Box(modifier = Modifier.weight(0.60f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        val paneTool = activeTool
                        if (paneTool != null) {
                            renderToolDetail(paneTool) { activeTool = null }
                        } else {
                            Column(
                                modifier = Modifier.padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QueryStats,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = stringResource(R.string.tools_select_empty_pane),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    val reducedMotion = LocalReducedMotion.current
                    AnimatedContent(
                        targetState = activeTool,
                        transitionSpec = {
                            if (reducedMotion) {
                                ContentTransform(EnterTransition.None, ExitTransition.None)
                            } else if (targetState != null && initialState == null) {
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
                                onSelectTool = ::openTool,
                                selectedTool = null
                            )
                        } else {
                            renderToolDetail(currentTool) { activeTool = null }
                        }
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
        ApiKeysSettingsDialog(apiKeyVault, fieldColors, { showApiKeysDialog = false }, onShowMessage, onShowUndoMessage)
    }

    if (showAddCourseDialog) {
        var name by rememberSaveable { mutableStateOf("") }
        var code by rememberSaveable { mutableStateOf("") }
        var sksText by rememberSaveable { mutableStateOf("3") }
        var semester by rememberSaveable { mutableStateOf("Semester 1") }
        var selectedGrade by rememberSaveable { mutableStateOf("A") }
        val parsedSks = sksText.trim().toIntOrNull()
        val canSave = name.isNotBlank() && parsedSks != null && parsedSks in 1..24
        AlertDialog(
            onDismissRequest = { showAddCourseDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = UnimalRadii.dialog,
            title = { Text(stringResource(R.string.gpa_add_course)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberSaveableScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.gpa_course_name)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().autoFocusFieldOnShow(gpaCourseNameFocusRequester))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = sksText, onValueChange = { sksText = it }, label = { Text(stringResource(R.string.gpa_sks)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = parsedSks == null || parsedSks !in 1..24, supportingText = { when { parsedSks == null -> Text(stringResource(R.string.field_must_be_integer)); parsedSks !in 1..24 -> Text(stringResource(R.string.field_must_be_between, 1, 24)) } }, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                        TextField(value = semester, onValueChange = { semester = it }, label = { Text(stringResource(R.string.gpa_semester)) }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1.4f).bringFieldIntoViewOnFocus())
                    }
                    TextField(value = code, onValueChange = { code = it }, label = { Text(stringResource(R.string.gpa_course_code_hint)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        AcademicEngine.defaultGradeScale.keys.forEach { g -> MinimalFilterPill(g, selectedGrade == g, { selectedGrade = g }) }
                    }
                }
            },
            confirmButton = {
                Button(enabled = canSave, onClick = { onAddCourse(name.trim(), parsedSks ?: 3, selectedGrade, semester.trim().ifBlank { "Semester 1" }, code.trim()); showAddCourseDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showAddCourseDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showSaveScenarioDialog) {
        val defaultScenario = stringResource(R.string.gpa_scenario_default)
        var scenarioName by remember { mutableStateOf(defaultScenario) }
        AlertDialog(
            onDismissRequest = { showSaveScenarioDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = UnimalRadii.dialog,
            title = { Text(stringResource(R.string.gpa_save_scenario_title)) },
            text = { TextField(value = scenarioName, onValueChange = { scenarioName = it }, label = { Text(stringResource(R.string.gpa_scenario_name_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().autoFocusFieldOnShow(gpaScenarioFocusRequester)) },
            confirmButton = { Button(enabled = scenarioName.isNotBlank(), onClick = { onSaveScenario(scenarioName.trim()); showSaveScenarioDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton(onClick = { showSaveScenarioDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showResetConfirm) {
        ConfirmationDialog(
            stringResource(R.string.gpa_reset_title),
            stringResource(R.string.gpa_reset_body),
            stringResource(R.string.action_reset),
            stringResource(R.string.action_cancel),
            { showResetConfirm = false; onResetGpa() },
            { showResetConfirm = false },
            isDestructive = true
        )
    }

    if (showClearCacheConfirm) {
        val sizeStr = String.format(Locale.US, "%.2f", totalDownloadBytes / (1024.0 * 1024.0))
        ConfirmationDialog(
            stringResource(R.string.cache_clear_title),
            stringResource(R.string.cache_clear_body, downloadedFileCount, sizeStr),
            stringResource(R.string.action_clear),
            stringResource(R.string.action_cancel),
            { showClearCacheConfirm = false; onClearDownloads() },
            { showClearCacheConfirm = false },
            isDestructive = true
        )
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
    onSelectTool: (StudentTool) -> Unit,
    selectedTool: StudentTool? = null
) {
    val semantic = LocalSemanticColors.current
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current
    val q = searchQuery.trim().lowercase(Locale.ROOT)
    val showFeaturedRow = q.isBlank() && selectedDomain == null && !showOnlyFavorites
    val filtered = remember(q, selectedDomain, showOnlyFavorites, favoriteIds, configuration, resources) {
        StudentTool.entries.filter { t ->
            val title = resources.getString(t.titleRes).lowercase(Locale.ROOT)
            val sub = resources.getString(t.subtitleRes).lowercase(Locale.ROOT)
            val dom = resources.getString(t.domain.shortLabelRes).lowercase(Locale.ROOT)
            val matchQ = q.isBlank() || title.contains(q) || sub.contains(q) || dom.contains(q)
            val matchDomain = selectedDomain == null || t.domain == selectedDomain
            val matchFav = !showOnlyFavorites || favoriteIds.contains(t.name)
            matchQ && matchDomain && matchFav
        }
    }
    // Deduplicate featured top cards strictly at render-layer when featured block is shown.
    val featuredTools = remember(showFeaturedRow) {
        if (showFeaturedRow) setOf(StudentTool.JOURNALS, StudentTool.STATS_STUDIO) else emptySet()
    }
    val grouped = remember(filtered, featuredTools) {
        filtered.filterNot { it in featuredTools }.groupBy { it.domain }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp).testTag("tools_hub_grid"),
        contentPadding = PaddingValues(top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "hub_hdr") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.tools_hub_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.tools_hub_count_fmt, StudentTool.entries.size),
                                style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                                color = MaterialTheme.colorScheme.outline
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(semantic.success)
                                )
                                Text(
                                    text = stringResource(R.string.tools_ai_connected),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleOnlyFavorites,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("tools_fav_filter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Star,
                                contentDescription = stringResource(R.string.tools_filter_favorites),
                                tint = if (showOnlyFavorites) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenApiKeys,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("tools_api_keys_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = stringResource(R.string.apikeys_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                TextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.tools_search_hint),
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("tools_search_input").bringFieldIntoViewOnFocus()
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MinimalFilterPill(stringResource(R.string.tools_filter_all), selectedDomain == null, { onSelectDomain(null) })
                    ToolAccentDomain.entries.forEach { d ->
                        MinimalFilterPill(stringResource(d.shortLabelRes), selectedDomain == d, { onSelectDomain(if (selectedDomain == d) null else d) })
                    }
                }

                if (recentTools.isNotEmpty() && q.isBlank() && selectedDomain == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recentTools.forEach { rt ->
                            Surface(
                                onClick = { onSelectTool(rt) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = rt.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = stringResource(rt.titleRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2 Quiet Featured Tiles (no ALL-CAPS badges, no colored icon boxes, deduplicated below)
        if (showFeaturedRow) {
            item(key = "bento_featured") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoHeroToolCard(
                        tool = StudentTool.JOURNALS,
                        onClick = { onSelectTool(StudentTool.JOURNALS) },
                        modifier = Modifier.weight(1f)
                    )
                    BentoHeroToolCard(
                        tool = StudentTool.STATS_STUDIO,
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
                        SwissSectionLabel(text = stringResource(domain.titleRes), accent = MaterialTheme.colorScheme.onSurfaceVariant)
                        GroupedHairlineList {
                            items.forEachIndexed { idx, tool ->
                                val extraBadge = when (tool) {
                                    StudentTool.GPA -> gpaSummary
                                    StudentTool.CACHE -> cacheSummary
                                    else -> null
                                }
                                GroupedToolRow(
                                    tool = tool,
                                    isFavorite = favoriteIds.contains(tool.name),
                                    isSelected = selectedTool == tool,
                                    extraBadge = extraBadge,
                                    onClick = { onSelectTool(tool) }
                                )
                                if (idx < items.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = semantic.hairline,
                                        modifier = Modifier.padding(start = 48.dp)
                                    )
                                }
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .heightIn(min = 108.dp)
            .testTag("bento_${tool.name.lowercase(Locale.ROOT)}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(tool.titleRes),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(tool.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GroupedToolRow(
    tool: StudentTool,
    isFavorite: Boolean,
    isSelected: Boolean,
    extraBadge: String?,
    onClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("tool_card_${tool.name.lowercase(Locale.ROOT)}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(tool.titleRes),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Outlined.Star,
                        contentDescription = null,
                        tint = semantic.warning,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = stringResource(tool.subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!extraBadge.isNullOrBlank()) {
            Text(
                text = extraBadge,
                style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(18.dp)
        )
    }
}
