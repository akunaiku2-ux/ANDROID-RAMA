package id.ac.unimal.unimalone.feature

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.LoraFontFamily
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.SectionHeader
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.CitationAndStatsUtils
import id.ac.unimal.unimalone.tools.CitationDraft
import id.ac.unimal.unimalone.tools.CitationStyle
import id.ac.unimal.unimalone.tools.DataPoint
import id.ac.unimal.unimalone.tools.DataSeriesResult
import id.ac.unimal.unimalone.tools.JournalArticle
import id.ac.unimal.unimalone.tools.PublicResearchClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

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

    var query by remember { mutableStateOf("") }
    var fromYear by remember { mutableStateOf<Int?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var articles by remember { mutableStateOf<List<JournalArticle>>(emptyList()) }
    var hasSearched by remember { mutableStateOf(false) }

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) return
        scope.launch {
            isLoading = true
            errorMsg = null
            hasSearched = true
            when (val res = PublicResearchClient.searchOpenAlexArticles(q, fromYear = fromYear)) {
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
                    text = "Cari jurnal ilmiah peer-reviewed secara langsung beserta jumlah sitasi, tautan DOI, dan PDF akses terbuka.",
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
                        placeholder = { Text("mis. deep learning agriculture indonesia") },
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
                                Icon(Icons.Rounded.Search, contentDescription = "Cari artikel")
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
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()

    var countryCode by remember { mutableStateOf("IDN") }
    var selectedCode by remember { mutableStateOf(PublicResearchClient.indicatorPresets.first().code) }
    var customCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var series by remember { mutableStateOf<DataSeriesResult?>(null) }

    fun loadIndicator(code: String, country: String) {
        scope.launch {
            isLoading = true
            errorMsg = null
            when (val res = PublicResearchClient.fetchWorldBankIndicator(code, country)) {
                is AppResult.Success -> series = res.data
                is AppResult.Failure -> {
                    series = null
                    errorMsg = res.error.userMessage
                }
            }
            isLoading = false
        }
    }

    LaunchedEffect(selectedCode, countryCode) {
        loadIndicator(selectedCode, countryCode)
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
                SectionHeader(title = "Pencarian Data Terbuka (World Bank)")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MinimalFilterPill(
                        label = "Indonesia",
                        selected = countryCode == "IDN",
                        onClick = { countryCode = "IDN" }
                    )
                    MinimalFilterPill(
                        label = "Dunia",
                        selected = countryCode == "WLD",
                        onClick = { countryCode = "WLD" }
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PublicResearchClient.indicatorPresets) { preset ->
                        MinimalFilterPill(
                            label = preset.shortLabel,
                            selected = selectedCode == preset.code,
                            onClick = { selectedCode = preset.code }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = customCode,
                        onValueChange = { customCode = it },
                        placeholder = { Text("Kode indikator (mis. NY.GDP.PCAP.CD)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("data_indicator_input")
                    )
                    Button(
                        onClick = {
                            val code = customCode.trim()
                            if (code.isNotEmpty()) selectedCode = code.uppercase()
                        },
                        enabled = customCode.isNotBlank() && !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("data_fetch_button")
                    ) {
                        Text("Muat")
                    }
                }
            }
        }

        if (isLoading) {
            item(key = "data_loading") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Mengambil data langsung dari World Bank…", style = MaterialTheme.typography.bodySmall)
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
            val active = series
            if (active != null && active.points.isNotEmpty()) {
                item(key = "data_chart") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = active.indicatorName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${active.countryName} (${active.indicatorCode}) · ${active.points.size} tahun",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        val chronological = active.points.take(12).sortedBy { it.year }
                        MiniBarChart(
                            points = chronological,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val csv = buildCsv(active)
                                    copyToClipboard(context, "Data CSV", csv, onShowMessage)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Salin CSV")
                            }
                            Button(
                                onClick = {
                                    val csv = buildCsv(active)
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
                                Text("Ekspor CSV")
                            }
                        }
                    }
                }

                item(key = "data_table") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Tahun",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Nilai",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                        active.points.take(15).forEach { pt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pt.year.toString(),
                                    style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = CitationAndStatsUtils.formatCompactNumber(pt.value),
                                    style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle).copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                        }
                    }
                }
            }
        }
    }
}

private fun buildCsv(series: DataSeriesResult): String = buildString {
    appendLine("country,indicator_code,year,value")
    series.points.forEach { pt ->
        appendLine("${series.countryCode},${series.indicatorCode},${pt.year},${pt.value}")
    }
}

@Composable
private fun MiniBarChart(
    points: List<DataPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val barColor = MaterialTheme.colorScheme.primary
    val negativeColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val minVal = points.minOf { it.value }.coerceAtMost(0.0)
    val maxVal = points.maxOf { it.value }.coerceAtLeast(0.0)
    val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val count = points.size
            val gap = 6.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
            val zeroY = size.height * (maxVal / span).toFloat()

            drawLine(
                color = trackColor,
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.5f
            )

            points.forEachIndexed { idx, pt ->
                val x = idx * (barWidth + gap)
                val valY = size.height * ((maxVal - pt.value) / span).toFloat()
                val top = minOf(zeroY, valY)
                val barHeight = kotlin.math.abs(zeroY - valY).coerceAtLeast(3f)
                drawRoundRect(
                    color = if (pt.value >= 0.0) barColor else negativeColor,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().year.toString(),
                style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                color = MaterialTheme.colorScheme.outline
            )
            Text(
                text = points.last().year.toString(),
                style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                color = MaterialTheme.colorScheme.outline
            )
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

    var doiInput by remember { mutableStateOf("") }
    var isFetching by remember { mutableStateOf(false) }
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
    var selectedPreset by remember { mutableIntStateOf(0) }
    var isBreak by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(presets[0].second) }
    var isRunning by remember { mutableStateOf(false) }
    var completedSessions by remember { mutableIntStateOf(0) }

    val totalSeconds = if (isBreak) presets[selectedPreset].third else presets[selectedPreset].second
    val progress = (1f - (remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1))).coerceIn(0f, 1f)

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning) {
            if (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            } else {
                isRunning = false
                if (!isBreak) {
                    completedSessions++
                    isBreak = true
                    remainingSeconds = presets[selectedPreset].third
                } else {
                    isBreak = false
                    remainingSeconds = presets[selectedPreset].second
                }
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
                    label = "${preset.first} mnt",
                    selected = selectedPreset == idx,
                    onClick = {
                        selectedPreset = idx
                        isRunning = false
                        isBreak = false
                        remainingSeconds = preset.second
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
                    text = if (isBreak) "Istirahat" else "Fokus Belajar",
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
                    text = "$completedSessions sesi selesai",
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
                    isRunning = false
                    remainingSeconds = totalSeconds
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    .testTag("pomodoro_reset_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
            }
            Button(
                onClick = { isRunning = !isRunning },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("pomodoro_toggle_button")
            ) {
                Icon(
                    if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isRunning) "Jeda" else "Mulai")
            }
            IconButton(
                onClick = {
                    isRunning = false
                    if (!isBreak) completedSessions++
                    isBreak = !isBreak
                    remainingSeconds = if (isBreak) presets[selectedPreset].third else presets[selectedPreset].second
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    .testTag("pomodoro_skip_button")
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Lewati fase")
            }
        }
    }
}

@Composable
fun DescriptiveStatsToolView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var inputText by remember { mutableStateOf("") }

    val parsedValues = remember(inputText) {
        CitationAndStatsUtils.parseNumericInput(inputText)
    }
    val stats = remember(parsedValues) {
        CitationAndStatsUtils.computeStats(parsedValues)
    }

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
                SectionHeader(title = "Kalkulator Statistik Deskriptif")
                Text(
                    text = "Masukkan kumpulan angka dipisahkan spasi, koma, titik koma, atau baris baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("mis. 78, 82, 85, 90, 82, 76, 88") },
                    minLines = 3,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_input")
                )
            }
        }

        if (stats != null) {
            item(key = "stats_result") {
                val rows = buildList {
                    add("Jumlah data (n)" to stats.count.toString())
                    add("Total (Σx)" to CitationAndStatsUtils.formatStatNumber(stats.sum))
                    add("Rata-rata (Mean)" to CitationAndStatsUtils.formatStatNumber(stats.mean))
                    add("Nilai tengah (Median)" to CitationAndStatsUtils.formatStatNumber(stats.median))
                    add(
                        "Modus" to if (stats.modes.isEmpty()) "Tidak ada"
                        else stats.modes.joinToString(", ") { CitationAndStatsUtils.formatStatNumber(it) }
                    )
                    add("Minimum" to CitationAndStatsUtils.formatStatNumber(stats.min))
                    add("Maksimum" to CitationAndStatsUtils.formatStatNumber(stats.max))
                    add("Rentang (Range)" to CitationAndStatsUtils.formatStatNumber(stats.range))
                    add("Kuartil 1 (Q1)" to CitationAndStatsUtils.formatStatNumber(stats.q1))
                    add("Kuartil 3 (Q3)" to CitationAndStatsUtils.formatStatNumber(stats.q3))
                    add("IQR (Q3 − Q1)" to CitationAndStatsUtils.formatStatNumber(stats.iqr))
                    stats.sampleVariance?.let {
                        add("Varians sampel (s²)" to CitationAndStatsUtils.formatStatNumber(it))
                    }
                    stats.sampleStdDev?.let {
                        add("Simpangan baku sampel (s)" to CitationAndStatsUtils.formatStatNumber(it))
                    }
                    add("Simpangan baku populasi (σ)" to CitationAndStatsUtils.formatStatNumber(stats.populationStdDev))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                            copyToClipboard(context, "Hasil statistik", summary, onShowMessage)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salin Ringkasan")
                    }
                }
            }
        }
    }
}
