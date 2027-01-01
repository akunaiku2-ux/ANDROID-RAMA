/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Kumpulan view alat klasik mahasiswa kayak pencarian jurnal, open data dasar, generator sitasi simpel, timer Pomodoro, dan statistik deskriptif cepat.
 */

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import id.ac.unimal.unimalone.design.UnimalIconSize
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import android.os.SystemClock
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.LoraFontFamily
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.SectionHeader
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.CitationAndStatsUtils
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import id.ac.unimal.unimalone.tools.CitationDraft
import id.ac.unimal.unimalone.tools.CitationStyle
import id.ac.unimal.unimalone.tools.DataSeriesResult
import id.ac.unimal.unimalone.tools.IndicatorPreset
import id.ac.unimal.unimalone.tools.JournalArticle
import id.ac.unimal.unimalone.tools.JournalSort
import id.ac.unimal.unimalone.tools.PublicResearchClient
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import androidx.compose.ui.focus.FocusRequester

private fun copyToClipboard(context: Context, label: String, text: String, onNotify: (String) -> Unit) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    onNotify("$label disalin ke papan klip.")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalSearchToolView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var fromYear by remember { mutableStateOf<Int?>(null) }
    var openAccessOnly by rememberSaveable { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(JournalSort.RELEVANCE) }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var articles by remember { mutableStateOf<List<JournalArticle>>(emptyList()) }
    var hasSearched by rememberSaveable { mutableStateOf(false) }

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) return
        scope.launch {
            isLoading = true
            errorMsg = null
            hasSearched = true
            when (val res = PublicResearchClient.searchOpenAlexArticles(
                query = q,
                fromYear = fromYear,
                openAccessOnly = openAccessOnly,
                sort = sortOption
            )) {
                is AppResult.Success -> articles = res.data
                is AppResult.Failure -> {
                    articles = emptyList()
                    errorMsg = res.error.userMessage
                }
            }
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "journal_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = "Pencarian Artikel Jurnal (OpenAlex)")
                Text(
                    text = "Akses jurnal ilmiah peer-reviewed secara realtime dengan filter tahun, Open Access, urutan sitasi, dan ekspor APA/BibTeX.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("mis. machine learning rice disease") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("journal_search_input")
                    )
                    Surface(
                        onClick = { runSearch() },
                        enabled = !isLoading && query.isNotBlank(),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("journal_search_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(UnimalIcons.Search, contentDescription = stringResource(R.string.jou_search_article_cd), modifier = Modifier.size(UnimalIconSize.Md))
                            }
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf<Pair<String, Int?>>(
                        "Semua tahun" to null,
                        "2020+" to 2020,
                        "2023+" to 2023
                    ).forEach { (label, yearVal) ->
                        MinimalFilterPill(
                            label = label,
                            selected = fromYear == yearVal,
                            onClick = {
                                fromYear = yearVal
                                if (query.isNotBlank()) runSearch()
                            }
                        )
                    }
                    MinimalFilterPill(
                        label = "Hanya Open Access",
                        selected = openAccessOnly,
                        onClick = {
                            openAccessOnly = !openAccessOnly
                            if (query.isNotBlank()) runSearch()
                        }
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(JournalSort.entries, key = { it.name }) { sort ->
                        MinimalFilterPill(
                            label = sort.label,
                            selected = sortOption == sort,
                            onClick = {
                                sortOption = sort
                                if (query.isNotBlank()) runSearch()
                            }
                        )
                    }
                }
            }
        }

        if (errorMsg != null) {
            item(key = "journal_error") {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        if (hasSearched && !isLoading && errorMsg == null && articles.isEmpty()) {
            item(key = "journal_empty") {
                Text(
                    text = "Tidak ditemukan artikel untuk kata kunci tersebut. Coba istilah dalam bahasa Inggris atau lebih umum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
                )
            }
        }

        if (articles.isNotEmpty()) {
            item(key = "journal_count") {
                Text(
                    text = "${articles.size} artikel ditemukan · ${sortOption.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        items(articles, key = { it.id }) { art ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = art.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                val metaParts = buildList {
                    if (art.authors.isNotEmpty()) {
                        val shown = art.authors.take(3).joinToString(", ")
                        add(if (art.authors.size > 3) "$shown dkk." else shown)
                    }
                    art.year?.let { add(it.toString()) }
                    art.venue?.let { add(it) }
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${art.citedByCount} sitasi",
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (!art.openAccessPdfUrl.isNullOrBlank()) {
                        Surface(
                            color = semantic.successContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Open Access",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.onSuccessContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                art.abstractText?.let { abs ->
                    Text(
                        text = abs,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val targetUrl = art.openAccessPdfUrl ?: art.landingUrl ?: art.doi
                    if (!targetUrl.isNullOrBlank()) {
                        Surface(
                            onClick = {
                                ExternalIntentHelper.openCampusUrl(
                                    context = context,
                                    rawUrl = targetUrl,
                                    allowPortalHttp = false,
                                    allowAnyPublicWebSource = true
                                )
                            },
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (!art.openAccessPdfUrl.isNullOrBlank()) "Buka PDF" else "Buka Artikel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            val draft = CitationDraft(
                                title = art.title,
                                authors = art.authors.joinToString("; "),
                                year = art.year?.toString().orEmpty(),
                                container = art.venue.orEmpty(),
                                doi = art.doi.orEmpty(),
                                url = art.landingUrl.orEmpty()
                            )
                            copyToClipboard(
                                context,
                                "Sitasi APA 7",
                                CitationAndStatsUtils.formatCitation(draft, CitationStyle.APA7),
                                onShowMessage
                            )
                        },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("Salin APA", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Surface(
                        onClick = {
                            val draft = CitationDraft(
                                title = art.title,
                                authors = art.authors.joinToString("; "),
                                year = art.year?.toString().orEmpty(),
                                container = art.venue.orEmpty(),
                                doi = art.doi.orEmpty(),
                                url = art.landingUrl.orEmpty()
                            )
                            copyToClipboard(
                                context,
                                "BibTeX",
                                CitationAndStatsUtils.formatCitation(draft, CitationStyle.BIBTEX),
                                onShowMessage
                            )
                        },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("BibTeX", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenDataSearchToolView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val openDataSearchToolViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val wbIndicatorsLoadedFormat = stringResource(R.string.odx_wb_indicators_loaded_format)
    val csvClipLabel = stringResource(R.string.odx_csv_clip_label)
    val csvCopiedFormat = stringResource(R.string.odx_csv_copied_format)

    val categories = remember {
        listOf("Semua", "Ekonomi", "Sosial", "Pendidikan", "Lingkungan", "Pertanian", "Kesehatan", "Teknologi")
    }
    var selectedCategory by rememberSaveable { mutableStateOf("Ekonomi") }
    var countryCode by rememberSaveable { mutableStateOf("IDN") }
    var compareCountryCode by rememberSaveable { mutableStateOf<String?>("WLD") }
    var selectedIndicatorCode by rememberSaveable { mutableStateOf(PublicResearchClient.indicatorPresets.first().code) }
    var customCode by rememberSaveable { mutableStateOf("") }
    var catalogFilter by rememberSaveable { mutableStateOf("") }
    var chartModeOrdinal by rememberSaveable { mutableIntStateOf(PublicationChartMode.LINE.ordinal) }
    val chartMode = PublicationChartMode.entries.getOrElse(chartModeOrdinal) { PublicationChartMode.LINE }

    var isLoadingSeries by rememberSaveable { mutableStateOf(false) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }
    var primarySeries by remember { mutableStateOf<DataSeriesResult?>(null) }
    var compareSeries by remember { mutableStateOf<DataSeriesResult?>(null) }

    var liveCatalog by remember { mutableStateOf<List<IndicatorPreset>>(emptyList()) }
    val selectedIndicator = remember(selectedIndicatorCode, liveCatalog) {
        liveCatalog.firstOrNull { it.code == selectedIndicatorCode }
            ?: PublicResearchClient.indicatorPresets.firstOrNull { it.code == selectedIndicatorCode }
            ?: IndicatorPreset(selectedIndicatorCode, selectedIndicatorCode, selectedIndicatorCode, "", "Kustom")
    }
    var isLoadingCatalog by rememberSaveable { mutableStateOf(false) }
    var activeTopicId by rememberSaveable { mutableStateOf<String?>(null) }

    fun loadSeries(indicatorCode: String, c1: String, c2: String?) {
        scope.launch {
            isLoadingSeries = true
            errorMsg = null
            val d1 = async { PublicResearchClient.fetchWorldBankIndicator(indicatorCode, c1) }
            val d2 = if (!c2.isNullOrBlank() && c2 != c1) {
                async { PublicResearchClient.fetchWorldBankIndicator(indicatorCode, c2) }
            } else null

            when (val r1 = d1.await()) {
                is AppResult.Success -> primarySeries = r1.data
                is AppResult.Failure -> {
                    primarySeries = null
                    errorMsg = r1.error.userMessage
                }
            }
            compareSeries = when (val r2 = d2?.await()) {
                is AppResult.Success -> r2.data
                else -> null
            }
            isLoadingSeries = false
        }
    }

    LaunchedEffect(selectedIndicator.code, countryCode, compareCountryCode) {
        loadSeries(selectedIndicator.code, countryCode, compareCountryCode)
    }

    val visibleIndicators = remember(selectedCategory, liveCatalog, activeTopicId, catalogFilter) {
        val base = if (activeTopicId != null && liveCatalog.isNotEmpty()) {
            liveCatalog
        } else {
            PublicResearchClient.indicatorPresets.filter {
                selectedCategory == "Semua" || it.category == selectedCategory
            }
        }
        val needle = catalogFilter.trim().lowercase()
        if (needle.isEmpty()) base
        else base.filter {
            it.shortLabel.lowercase().contains(needle) ||
                it.fullName.lowercase().contains(needle) ||
                it.code.lowercase().contains(needle)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "data_controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = stringResource(R.string.odx_wb_realtime_title))

                // Country + Comparison selector row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactOptionDropdown(
                        label = stringResource(R.string.odx_country_primary_label),
                        selectedValue = PublicResearchClient.countryOptions.firstOrNull { it.code == countryCode }?.label ?: countryCode,
                        options = PublicResearchClient.countryOptions.map { it.code to it.label },
                        onSelect = { countryCode = it },
                        modifier = Modifier.weight(1f)
                    )
                    CompactOptionDropdown(
                        label = stringResource(R.string.odx_country_compare_label),
                        selectedValue = compareCountryCode?.let { cc ->
                            PublicResearchClient.countryOptions.firstOrNull { it.code == cc }?.label ?: cc
                        } ?: stringResource(R.string.odx_none_label),
                        options = listOf("" to stringResource(R.string.odx_none_label)) + PublicResearchClient.countryOptions
                            .filter { it.code != countryCode }
                            .map { it.code to it.label },
                        onSelect = { compareCountryCode = it.ifBlank { null } },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Category chips for 32 curated datasets
                Text(
                    text = stringResource(R.string.odx_categories_label_format, PublicResearchClient.indicatorPresets.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it }) { cat ->
                        MinimalFilterPill(
                            label = stringResource(when (cat) {
                                "Semua" -> R.string.odx_cat_all
                                "Ekonomi" -> R.string.odx_cat_economy
                                "Sosial" -> R.string.odx_cat_social
                                "Pendidikan" -> R.string.odx_cat_education
                                "Lingkungan" -> R.string.odx_cat_environment
                                "Pertanian" -> R.string.odx_cat_agriculture
                                "Kesehatan" -> R.string.odx_cat_health
                                "Teknologi" -> R.string.odx_cat_technology
                                else -> R.string.odx_cat_all
                            }),
                            selected = activeTopicId == null && selectedCategory == cat,
                            onClick = {
                                activeTopicId = null
                                selectedCategory = cat
                            }
                        )
                    }
                }

                // Live World Bank Topic Catalog Browser (fetches real indicators directly from api.worldbank.org/v2/topic/<id>/indicator)
                Text(
                    text = stringResource(R.string.odx_browse_catalog_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PublicResearchClient.worldBankTopics, key = { it.id }) { topic ->
                        MinimalFilterPill(
                            label = stringResource(R.string.odx_topic_pill_format, topic.label),
                            selected = activeTopicId == topic.id,
                            onClick = {
                                scope.launch {
                                    isLoadingCatalog = true
                                    activeTopicId = topic.id
                                    when (val res = PublicResearchClient.fetchWorldBankTopicCatalog(topic.id, topic.label)) {
                                        is AppResult.Success -> {
                                            liveCatalog = res.data
                                            onShowMessage(wbIndicatorsLoadedFormat.format(res.data.size))
                                        }
                                        is AppResult.Failure -> {
                                            onShowMessage(res.error.userMessage)
                                        }
                                    }
                                    isLoadingCatalog = false
                                }
                            }
                        )
                    }
                }

                if (isLoadingCatalog) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.odx_loading_catalog_label), style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Filter inside loaded indicators
                TextField(
                    value = catalogFilter,
                    onValueChange = { catalogFilter = it },
                    placeholder = { Text(stringResource(R.string.odx_catalog_filter_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus()
                )

                // Indicator pills
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(visibleIndicators.take(35), key = { it.code }) { preset ->
                        MinimalFilterPill(
                            label = preset.shortLabel,
                            selected = selectedIndicator.code == preset.code,
                            onClick = { selectedIndicatorCode = preset.code }
                        )
                    }
                }

                // Direct custom World Bank indicator code loader
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = customCode,
                        onValueChange = { customCode = it },
                        placeholder = { Text(stringResource(R.string.odx_custom_code_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("data_indicator_input").autoFocusFieldOnShow(openDataSearchToolViewFirstFieldFocus)
                    )
                    Button(
                        onClick = {
                            val code = customCode.trim().uppercase()
                            if (code.isNotEmpty()) {
                                selectedIndicatorCode = code
                            }
                        },
                        enabled = customCode.isNotBlank() && !isLoadingSeries,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("data_fetch_button")
                    ) {
                        Text(stringResource(R.string.odx_load_button))
                    }
                }
            }
        }

        if (isLoadingSeries) {
            item(key = "data_loading") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.odx_loading_series_label), style = MaterialTheme.typography.bodySmall)
                }
            }
        } else if (errorMsg != null) {
            item(key = "data_error") {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else {
            val active = primarySeries
            if (active != null && active.points.isNotEmpty()) {
                item(key = "data_chart_controls") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PublicationChartMode.entries.forEach { mode ->
                                MinimalFilterPill(
                                    label = stringResource(mode.labelRes),
                                    selected = chartMode == mode,
                                    onClick = { chartModeOrdinal = mode.ordinal }
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.odx_data_points_format, active.points.size),
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                item(key = "data_publication_chart") {
                    val comp = compareSeries
                    PublicationTimeSeriesChart(
                        figureNumber = stringResource(R.string.odx_figure_one),
                        title = active.indicatorName,
                        subtitle = if (comp != null) {
                            stringResource(R.string.odx_chart_compare_format, active.countryName, comp.countryName, active.indicatorCode)
                        } else {
                            stringResource(R.string.odx_chart_single_format, active.countryName, active.indicatorCode)
                        },
                        primaryLabel = active.countryName,
                        primaryPoints = active.points,
                        comparisonLabel = comp?.countryName,
                        comparisonPoints = comp?.points.orEmpty(),
                        chartMode = chartMode,
                        sourceText = stringResource(R.string.odx_wb_source_format, active.indicatorCode)
                    )
                }

                item(key = "data_summary_metrics") {
                    val latest = active.points.first()
                    val previous = active.points.getOrNull(1)
                    val delta = if (previous != null) latest.value - previous.value else null
                    val meanVal = active.points.map { it.value }.average()
                    val minPt = active.points.minByOrNull { it.value }
                    val maxPt = active.points.maxByOrNull { it.value }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniCard(
                            label = stringResource(R.string.odx_latest_label_format, latest.year),
                            value = CitationAndStatsUtils.formatCompactNumber(latest.value),
                            sub = if (delta != null) {
                                val sign = if (delta > 0) "+" else ""
                                stringResource(R.string.odx_delta_format, sign, CitationAndStatsUtils.formatCompactNumber(delta), previous!!.year)
                            } else "—",
                            trend = when {
                                delta == null || delta == 0.0 -> 0
                                delta > 0 -> 1
                                else -> -1
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniCard(
                            label = stringResource(R.string.odx_average_label),
                            value = CitationAndStatsUtils.formatCompactNumber(meanVal),
                            sub = stringResource(R.string.odx_range_format, active.points.last().year, latest.year),
                            trend = 0,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        minPt?.let {
                            StatMiniCard(
                                label = stringResource(R.string.odx_lowest_label_format, it.year),
                                value = CitationAndStatsUtils.formatCompactNumber(it.value),
                                sub = active.countryName,
                                trend = -1,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        maxPt?.let {
                            StatMiniCard(
                                label = stringResource(R.string.odx_highest_label_format, it.year),
                                value = CitationAndStatsUtils.formatCompactNumber(it.value),
                                sub = active.countryName,
                                trend = 1,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item(key = "data_export_actions") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                val csv = buildCsv(active, compareSeries)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText(csvClipLabel, csv))
                                onShowMessage(csvCopiedFormat.format(csvClipLabel))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.odx_copy_csv_button))
                        }
                        Button(
                            onClick = {
                                val csv = buildCsv(active, compareSeries)
                                ExternalIntentHelper.shareTextFile(
                                    context,
                                    "worldbank_${active.countryCode}_${active.indicatorCode}.csv",
                                    "text/csv",
                                    csv
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.odx_export_csv_button))
                        }
                    }
                }

                item(key = "data_table") {
                    val compMap = compareSeries?.points?.associateBy { it.year }.orEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SectionHeader(title = stringResource(R.string.odx_yearly_table_title))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.odx_year_header),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(0.9f)
                            )
                            Text(
                                text = active.countryCode,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            if (compareSeries != null) {
                                Text(
                                    text = compareSeries!!.countryCode,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                        active.points.take(20).forEach { pt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pt.year.toString(),
                                    style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = CitationAndStatsUtils.formatCompactNumber(pt.value),
                                    style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle).copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (compareSeries != null) {
                                    Text(
                                        text = compMap[pt.year]?.let { CitationAndStatsUtils.formatCompactNumber(it.value) } ?: "—",
                                        style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactOptionDropdown(
    label: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = selectedValue,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(UnimalIcons.ArrowDropDown, contentDescription = null, modifier = Modifier.size(UnimalIconSize.Md))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(name, style = MaterialTheme.typography.bodySmall) },
                    onClick = {
                        expanded = false
                        onSelect(code)
                    }
                )
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    sub: String,
    trend: Int,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.merge(TabularNumericStyle).copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (trend != 0) {
                Icon(
                    imageVector = when {
                        trend > 0 -> UnimalIcons.TrendingUp
                        trend < 0 -> UnimalIcons.TrendingDown
                        else -> UnimalIcons.TrendingFlat
                    },
                    contentDescription = null,
                    tint = if (trend > 0) semantic.success else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(UnimalIconSize.Sm)
                )
            }
        }
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun buildCsv(primary: DataSeriesResult, compare: DataSeriesResult?): String = buildString {
    if (compare != null) {
        val compMap = compare.points.associateBy { it.year }
        appendLine("indicator_code,year,${primary.countryCode},${compare.countryCode}")
        val allYears = (primary.points.map { it.year } + compare.points.map { it.year }).distinct().sortedDescending()
        val pMap = primary.points.associateBy { it.year }
        allYears.forEach { yr ->
            appendLine("${primary.indicatorCode},$yr,${pMap[yr]?.value ?: ""},${compMap[yr]?.value ?: ""}")
        }
    } else {
        appendLine("country,indicator_code,year,value")
        primary.points.forEach { pt ->
            appendLine("${primary.countryCode},${primary.indicatorCode},${pt.year},${pt.value}")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CitationGeneratorToolView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var doiInput by rememberSaveable { mutableStateOf("") }
    var isFetching by rememberSaveable { mutableStateOf(false) }
    var draft by remember { mutableStateOf(CitationDraft()) }
    var selectedStyle by remember { mutableStateOf(CitationStyle.APA7) }

    val formatted = remember(draft, selectedStyle) {
        if (draft.title.isBlank() && draft.authors.isBlank()) ""
        else CitationAndStatsUtils.formatCitation(draft, selectedStyle)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "citation_doi") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(title = "Generator Sitasi Otomatis (DOI / Manual)")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = doiInput,
                        onValueChange = { doiInput = it },
                        placeholder = { Text("Tempel DOI (mis. 10.1038/s41586-020-2649-2)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("citation_doi_input")
                    )
                    Button(
                        enabled = doiInput.isNotBlank() && !isFetching,
                        shape = RoundedCornerShape(12.dp),
                        onClick = {
                            scope.launch {
                                isFetching = true
                                when (val res = PublicResearchClient.fetchCrossrefByDoi(doiInput)) {
                                    is AppResult.Success -> {
                                        draft = res.data
                                        onShowMessage("Metadata DOI berhasil diambil.")
                                    }
                                    is AppResult.Failure -> onShowMessage(res.error.userMessage)
                                }
                                isFetching = false
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("citation_fetch_doi_button")
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Ambil")
                        }
                    }
                }
            }
        }

        item(key = "citation_form") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    value = draft.title,
                    onValueChange = { draft = draft.copy(title = it) },
                    label = { Text("Judul karya") },
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                TextField(
                    value = draft.authors,
                    onValueChange = { draft = draft.copy(authors = it) },
                    label = { Text("Penulis (pisahkan dengan ;)") },
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = draft.year,
                        onValueChange = { draft = draft.copy(year = it.filter(Char::isDigit).take(4)) },
                        label = { Text("Tahun") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    TextField(
                        value = draft.volume,
                        onValueChange = { draft = draft.copy(volume = it) },
                        label = { Text("Vol") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(0.8f)
                    )
                    TextField(
                        value = draft.issue,
                        onValueChange = { draft = draft.copy(issue = it) },
                        label = { Text("No") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                TextField(
                    value = draft.container,
                    onValueChange = { draft = draft.copy(container = it) },
                    label = { Text("Nama jurnal / prosiding") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = draft.pages,
                        onValueChange = { draft = draft.copy(pages = it) },
                        label = { Text("Halaman") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    TextField(
                        value = draft.doi,
                        onValueChange = { draft = draft.copy(doi = it) },
                        label = { Text("DOI") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }
        }

        item(key = "citation_output") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CitationStyle.entries.forEach { style ->
                        MinimalFilterPill(
                            label = style.label,
                            selected = selectedStyle == style,
                            onClick = { selectedStyle = style }
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatted.ifBlank { "Isi metadata atau ambil lewat DOI untuk melihat hasil sitasi." },
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                        color = if (formatted.isBlank()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = formatted.isNotBlank(),
                        onClick = { copyToClipboard(context, "Sitasi ${selectedStyle.label}", formatted, onShowMessage) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salin")
                    }
                    Button(
                        enabled = formatted.isNotBlank(),
                        onClick = {
                            val ext = when (selectedStyle) {
                                CitationStyle.BIBTEX -> "bib"
                                CitationStyle.RIS -> "ris"
                                else -> "txt"
                            }
                            ExternalIntentHelper.shareTextFile(context, "sitasi.$ext", "text/plain", formatted)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan")
                    }
                }
            }
        }
    }
}

@Composable
fun PomodoroTimerToolView() {
    val presets = listOf(
        Triple("25 / 5", 25 * 60, 5 * 60),
        Triple("50 / 10", 50 * 60, 10 * 60),
        Triple("15 / 3", 15 * 60, 3 * 60)
    )
    var selectedPreset by rememberSaveable { mutableIntStateOf(0) }
    var isBreak by rememberSaveable { mutableStateOf(false) }
    var pausedRemainingSeconds by rememberSaveable { mutableIntStateOf(presets[0].second) }
    var endAtMs by rememberSaveable { mutableLongStateOf(0L) }
    var completedSessions by rememberSaveable { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val totalSeconds = if (isBreak) presets[selectedPreset].third else presets[selectedPreset].second
    val isRunning = endAtMs > 0L
    val remainingSeconds = if (isRunning) {
        (((endAtMs - nowMs + 999L) / 1000L).coerceIn(0L, totalSeconds.toLong())).toInt()
    } else {
        pausedRemainingSeconds
    }
    val progress = (1f - (remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1))).coerceIn(0f, 1f)

    LaunchedEffect(endAtMs) {
        if (endAtMs > 0L) {
            while (true) {
                nowMs = SystemClock.elapsedRealtime()
                if (nowMs >= endAtMs) {
                    endAtMs = 0L
                    if (!isBreak) completedSessions++
                    isBreak = !isBreak
                    pausedRemainingSeconds = if (isBreak) presets[selectedPreset].third else presets[selectedPreset].second
                    break
                }
                delay(200L)
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val ringColor = if (isBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEachIndexed { idx, preset ->
                MinimalFilterPill(
                    label = stringResource(R.string.pomodoro_preset_minutes, preset.first),
                    selected = selectedPreset == idx,
                    onClick = {
                        selectedPreset = idx
                        endAtMs = 0L
                        isBreak = false
                        pausedRemainingSeconds = preset.second
                    }
                )
            }
        }

        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = progress * 360f,
                    useCenter = false,
                    style = stroke
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(if (isBreak) R.string.pomodoro_break else R.string.pomodoro_focus),
                    style = MaterialTheme.typography.labelLarge,
                    color = ringColor
                )
                Text(
                    text = String.format(Locale.US, "%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.displaySmall.merge(TabularNumericStyle).copy(
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.pomodoro_sessions_done, completedSessions),
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    endAtMs = 0L
                    pausedRemainingSeconds = totalSeconds
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    .testTag("pomodoro_reset_button")
            ) {
                Icon(UnimalIcons.Refresh, contentDescription = stringResource(R.string.pomodoro_reset_cd), modifier = Modifier.size(UnimalIconSize.Md))
            }
            Button(
                onClick = {
                    if (isRunning) {
                        pausedRemainingSeconds = remainingSeconds
                        endAtMs = 0L
                    } else {
                        nowMs = SystemClock.elapsedRealtime()
                        endAtMs = if (pausedRemainingSeconds > 0) nowMs + pausedRemainingSeconds * 1000L else 0L
                    }
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("pomodoro_toggle_button").heightIn(min = 48.dp)
            ) {
                Icon(
                    if (isRunning) UnimalIcons.Pause else UnimalIcons.Play,
                    contentDescription = null,
                    modifier = Modifier.size(UnimalIconSize.Md)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (isRunning) R.string.pomodoro_pause else R.string.pomodoro_start))
            }
            IconButton(
                onClick = {
                    endAtMs = 0L
                    if (!isBreak) completedSessions++
                    isBreak = !isBreak
                    pausedRemainingSeconds = if (isBreak) presets[selectedPreset].third else presets[selectedPreset].second
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    .testTag("pomodoro_skip_button")
            ) {
                Icon(UnimalIcons.SkipNext, contentDescription = stringResource(R.string.pomodoro_skip_cd), modifier = Modifier.size(UnimalIconSize.Md))
            }
        }
    }
}

@Composable
fun DescriptiveStatsToolView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val descriptiveStatsToolViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val statsClipLabel = stringResource(R.string.stats_summary_clip_label)
    var inputText by rememberSaveable { mutableStateOf("") }

    val parsedValues = remember(inputText) {
        CitationAndStatsUtils.parseNumericInput(inputText)
    }
    val stats = remember(parsedValues) {
        CitationAndStatsUtils.computeStats(parsedValues)
    }
    val inputInvalid = inputText.isNotBlank() &&
        inputText.split(Regex("""[\s,;]+""")).any { it.isNotBlank() && it.toDoubleOrNull() == null }

    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "STATS_QUICK",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val csv = SampleAssetsLoader.readAsset(context, "stats_survey_120.csv")
            val vals = csv.lineSequence()
                .drop(1)
                .mapNotNull { it.split(',').getOrNull(4)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .joinToString(", ")
            inputText = vals
            isSampleActive = true
        },
        onClearSample = {
            inputText = ""
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "STATS_QUICK",
            toolTitle = "Statistik Deskriptif",
            category = "Kuantitatif & Statistik",
            structuredInputs = "Jumlah data valid n=${parsedValues.size}",
            computedOutputs = stats?.let {
                "Mean=${String.format(Locale.US, "%.3f", it.mean)}, Median=${String.format(Locale.US, "%.3f", it.median)}, SD=${it.sampleStdDev?.let { sd -> String.format(Locale.US, "%.3f", sd) } ?: "-"}, Min=${it.min}, Max=${it.max}, Q1=${String.format(Locale.US, "%.3f", it.q1)}, Q3=${String.format(Locale.US, "%.3f", it.q3)}, IQR=${String.format(Locale.US, "%.3f", it.iqr)}"
            }.orEmpty(),
            rawTextSnippet = inputText.takeIf { it.isNotBlank() }?.take(1500),
            isSampleData = isSampleActive
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "stats_input") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(title = stringResource(R.string.stats_tool_title))
                Text(
                    text = stringResource(R.string.stats_input_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(stringResource(R.string.stats_input_placeholder)) },
                    minLines = 3,
                    maxLines = 6,
                    isError = inputInvalid,
                    supportingText = { if (inputInvalid) Text(stringResource(R.string.field_must_be_number)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_input").autoFocusFieldOnShow(descriptiveStatsToolViewFirstFieldFocus)
                )
            }
        }

        if (stats != null) {
            if (stats.count >= 2) {
                item(key = "stats_histogram") {
                    PublicationHistogramChart(
                        values = stats.sortedValues,
                        mean = stats.mean,
                        median = stats.median
                    )
                }
            }

            item(key = "stats_result") {
                val rows = buildList {
                    add(stringResource(R.string.stats_row_count) to stats.count.toString())
                    add(stringResource(R.string.stats_row_sum) to CitationAndStatsUtils.formatStatNumber(stats.sum))
                    add(stringResource(R.string.stats_row_mean) to CitationAndStatsUtils.formatStatNumber(stats.mean))
                    add(stringResource(R.string.stats_row_median) to CitationAndStatsUtils.formatStatNumber(stats.median))
                    add(
                        stringResource(R.string.stats_row_mode) to if (stats.modes.isEmpty()) stringResource(R.string.stats_mode_none)
                        else stats.modes.joinToString(", ") { CitationAndStatsUtils.formatStatNumber(it) }
                    )
                    add(stringResource(R.string.stats_row_min) to CitationAndStatsUtils.formatStatNumber(stats.min))
                    add(stringResource(R.string.stats_row_max) to CitationAndStatsUtils.formatStatNumber(stats.max))
                    add(stringResource(R.string.stats_row_range) to CitationAndStatsUtils.formatStatNumber(stats.range))
                    add(stringResource(R.string.stats_row_q1) to CitationAndStatsUtils.formatStatNumber(stats.q1))
                    add(stringResource(R.string.stats_row_q3) to CitationAndStatsUtils.formatStatNumber(stats.q3))
                    add(stringResource(R.string.stats_row_iqr) to CitationAndStatsUtils.formatStatNumber(stats.iqr))
                    stats.sampleVariance?.let {
                        add(stringResource(R.string.stats_row_variance) to CitationAndStatsUtils.formatStatNumber(it))
                    }
                    stats.sampleStdDev?.let {
                        add(stringResource(R.string.stats_row_std_sample) to CitationAndStatsUtils.formatStatNumber(it))
                    }
                    add(stringResource(R.string.stats_row_std_pop) to CitationAndStatsUtils.formatStatNumber(stats.populationStdDev))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(title = stringResource(R.string.stats_summary_title))
                    rows.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle).copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                    }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            val summary = rows.joinToString("\n") { "${it.first}: ${it.second}" }
                            copyToClipboard(context, statsClipLabel, summary, onShowMessage)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.stats_copy_summary))
                    }
                }
            }
        }
    }
}
