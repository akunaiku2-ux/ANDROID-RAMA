/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Peta jaringan bibliometrik interaktif di Canvas ala VOSviewer buat visualisasi klaster sitasi dan hubungan topik penelitian langsung di layar HP.
 */

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.annotation.StringRes
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.res.stringResource
import com.example.R
import id.ac.unimal.unimalone.core.readBoundedText
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.BibEdge
import id.ac.unimal.unimalone.tools.BibWorkNode
import id.ac.unimal.unimalone.tools.BibliometricsEngine
import id.ac.unimal.unimalone.tools.CitationDraft
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.ImpactMetricsResult
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import id.ac.unimal.unimalone.tools.SeedPaperMapResult
import id.ac.unimal.unimalone.tools.TopicBubbleItem
import id.ac.unimal.unimalone.tools.VosNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import androidx.compose.ui.focus.FocusRequester

private enum class ResearchMapTab(@StringRes val labelRes: Int) {
    SEED_MAP(R.string.rmx_tab_seed),
    TOPIC_BUBBLES(R.string.rmx_tab_topics),
    IMPACT_METRICS(R.string.rmx_tab_impact),
    VOS_VIEWER(R.string.rmx_tab_vos)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResearchMapsView(
    fieldColors: TextFieldColors,
    onSendToCitation: (CitationDraft) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val researchMapsViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val jsonReadFailedMsg = stringResource(R.string.rmx_json_read_failed_msg)
    val vosInvalidMsg = stringResource(R.string.rmx_vos_invalid_msg)
    val unexpectedErrorDetail = stringResource(R.string.error_unexpected_detail)
    val sentToCitationMsg = stringResource(R.string.rmx_sent_to_citation_msg)
    val exportSeedTitleFormat = stringResource(R.string.rmx_export_seed_title_format)
    val exportSeedSubtitleFormat = stringResource(R.string.rmx_export_seed_subtitle_format)
    val exportSeedFootnote = stringResource(R.string.rmx_export_seed_footnote)
    val exportTopicTitleFormat = stringResource(R.string.rmx_export_topic_title_format)
    val exportTopicSubtitleFormat = stringResource(R.string.rmx_export_topic_subtitle_format)
    val exportTopicFootnote = stringResource(R.string.rmx_export_topic_footnote)
    val exportVosSubtitleFormat = stringResource(R.string.rmx_export_vos_subtitle_format)
    val exportVosFootnote = stringResource(R.string.rmx_export_vos_footnote)
    val worksCountFormat = stringResource(R.string.rmx_works_count_format)

    var activeTabOrdinal by rememberSaveable { mutableIntStateOf(ResearchMapTab.SEED_MAP.ordinal) }
    val activeTab = ResearchMapTab.entries.getOrElse(activeTabOrdinal) { ResearchMapTab.SEED_MAP }
    var query by rememberSaveable { mutableStateOf("") }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    var seedMap by remember { mutableStateOf<SeedPaperMapResult?>(null) }
    var topicBubbles by remember { mutableStateOf<List<TopicBubbleItem>>(emptyList()) }
    var impactResult by remember { mutableStateOf<Pair<ImpactMetricsResult, List<BibWorkNode>>?>(null) }
    var vosNetwork by remember { mutableStateOf<VosNetwork?>(null) }
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "RESEARCH_MAPS",
        isSampleActive = isSampleActive,
        onLoadSample = {
            runCatching {
                val raw = SampleAssetsLoader.readAsset(context, "vos_demo_30nodes.json")
                BibliometricsEngine.parseVosViewerJson(raw).getOrThrow()
            }.onSuccess { net ->
                vosNetwork = net
                activeTabOrdinal = ResearchMapTab.VOS_VIEWER.ordinal
                isSampleActive = true
                errorMsg = null
            }.onFailure { err ->
                errorMsg = vosInvalidMsg
            }
        },
        onClearSample = {
            vosNetwork = null
            seedMap = null
            topicBubbles = emptyList()
            impactResult = null
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "RESEARCH_MAPS",
            toolTitle = "Peta Riset & Metrik",
            category = "Data Terbuka, Berita & Peta Riset",
            structuredInputs = "Tab=${stringResource(activeTab.labelRes)}, Kueri='$query'",
            computedOutputs = buildString {
                seedMap?.let { appendLine("Seed Map: ${it.seed.title}, Node=${it.nodes.size}, Edge=${it.edges.size}") }
                if (topicBubbles.isNotEmpty()) appendLine("Topik Bubble: ${topicBubbles.size} klaster")
                impactResult?.let { (m, works) -> appendLine("Impact Metrics (${works.size} karya): h=${m.hIndex}, g=${m.gIndex}, m=${String.format(java.util.Locale.US, "%.2f", m.mQuotient)}, e=${String.format(java.util.Locale.US, "%.2f", m.eIndex)}, AWCR=${String.format(java.util.Locale.US, "%.1f", m.awcr)}") }
                vosNetwork?.let { appendLine("VOSviewer: ${it.nodes.size} node, ${it.edges.size} tautan") }
            }.trim(),
            isSampleData = isSampleActive,
            warnings = listOfNotNull(errorMsg)
        )
    )

    val vosPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isLoading = true
            errorMsg = null
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val txt = context.contentResolver.openInputStream(uri)?.use { it.readBoundedText(8 * 1024 * 1024) }
                        ?: error(jsonReadFailedMsg)
                    BibliometricsEngine.parseVosViewerJson(txt).getOrThrow()
                }
            }
            res.onSuccess { vosNetwork = it }
                .onFailure { errorMsg = vosInvalidMsg }
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("research_maps_view"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "rm_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ResearchMapTab.entries.forEach { tab ->
                    MinimalFilterPill(
                        label = stringResource(tab.labelRes),
                        selected = activeTab == tab,
                        onClick = { activeTabOrdinal = tab.ordinal; errorMsg = null }
                    )
                }
            }
        }

        if (activeTab != ResearchMapTab.VOS_VIEWER) {
            item(key = "rm_search") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val hint = when (activeTab) {
                        ResearchMapTab.SEED_MAP -> stringResource(R.string.rmx_hint_seed)
                        ResearchMapTab.TOPIC_BUBBLES -> stringResource(R.string.rmx_hint_topics)
                        ResearchMapTab.IMPACT_METRICS -> stringResource(R.string.rmx_hint_impact)
                        ResearchMapTab.VOS_VIEWER -> ""
                    }
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(hint) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("rm_query_input").autoFocusFieldOnShow(researchMapsViewFirstFieldFocus)
                    )
                    Button(
                        enabled = !isLoading && query.isNotBlank(),
                        shape = MaterialTheme.shapes.large,
                        onClick = {
                            scope.launch {
                                isLoading = true
                                errorMsg = null
                                when (activeTab) {
                                    ResearchMapTab.SEED_MAP -> {
                                        BibliometricsEngine.fetchSeedPaperMap(query)
                                            .onSuccess { seedMap = it }
                                            .onFailure { errorMsg = (it as? id.ac.unimal.unimalone.core.AppError)?.userMessage ?: unexpectedErrorDetail }
                                    }
                                    ResearchMapTab.TOPIC_BUBBLES -> {
                                        BibliometricsEngine.fetchTopicBubbles(query)
                                            .onSuccess { topicBubbles = it }
                                            .onFailure { errorMsg = (it as? id.ac.unimal.unimalone.core.AppError)?.userMessage ?: unexpectedErrorDetail }
                                    }
                                    ResearchMapTab.IMPACT_METRICS -> {
                                        BibliometricsEngine.fetchImpactMetricsForQuery(query)
                                            .onSuccess { impactResult = it }
                                            .onFailure { errorMsg = (it as? id.ac.unimal.unimalone.core.AppError)?.userMessage ?: unexpectedErrorDetail }
                                    }
                                    ResearchMapTab.VOS_VIEWER -> Unit
                                }
                                isLoading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rm_search_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (isLoading) R.string.rmx_loading_openalex else R.string.rmx_build_map_button))
                    }
                }
            }
        } else {
            item(key = "rm_vos_picker") {
                OutlinedButton(
                    onClick = { vosPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rm_vos_pick_button")
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.rmx_vos_pick_button))
                }
            }
        }

        if (errorMsg != null) {
            item(key = "rm_error") {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        when (activeTab) {
            ResearchMapTab.SEED_MAP -> {
                val map = seedMap
                if (map != null) {
                    item(key = "seed_canvas") {
                        InteractiveNetworkCanvas(
                            title = stringResource(R.string.rmx_seed_canvas_title),
                            nodes = map.nodes,
                            edges = map.edges,
                            onExport = {
                                exportScene = BibliometricsEngine.buildNetworkScene(
                                    title = exportSeedTitleFormat.format(map.seed.title.take(32)),
                                    subtitle = exportSeedSubtitleFormat.format(map.nodes.size),
                                    nodes = map.nodes,
                                    edges = map.edges,
                                    sourceFootnote = exportSeedFootnote,
                                )
                            }
                        )
                    }
                    items(map.nodes, key = { "sn_${it.id}" }) { node ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, semantic.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.rmx_node_meta_format, node.role, if (node.year > 0) node.year.toString() else stringResource(R.string.rmx_year_unknown), node.citations),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(node.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(node.primaryAuthor, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSendToCitation(
                                            CitationDraft(
                                                title = node.title,
                                                authors = node.primaryAuthor,
                                                year = node.year.takeIf { it > 0 }?.toString().orEmpty(),
                                                container = node.journal.orEmpty(),
                                                doi = node.doi.orEmpty()
                                            )
                                        )
                                        onShowMessage(sentToCitationMsg)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.FormatQuote, contentDescription = stringResource(R.string.rmx_send_to_citation_cd), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            ResearchMapTab.TOPIC_BUBBLES -> {
                if (topicBubbles.isNotEmpty()) {
                    item(key = "topic_canvas") {
                        val bibNodes = remember(topicBubbles) {
                            topicBubbles.map {
                                BibWorkNode(it.id, it.label, 0, it.worksCount, 1, worksCountFormat.format(it.worksCount), role = "Topik", x = it.x, y = it.y, cluster = it.cluster)
                            }
                        }
                        InteractiveNetworkCanvas(
                            title = stringResource(R.string.rmx_topic_canvas_title),
                            nodes = bibNodes,
                            edges = emptyList(),
                            onExport = {
                                exportScene = BibliometricsEngine.buildNetworkScene(
                                    title = exportTopicTitleFormat.format(query.take(28)),
                                    subtitle = exportTopicSubtitleFormat.format(bibNodes.size),
                                    nodes = bibNodes,
                                    edges = emptyList(),
                                    sourceFootnote = exportTopicFootnote,
                                )
                            }
                        )
                    }
                    items(topicBubbles, key = { "tb_${it.id}" }) { t ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 2)
                                Text(
                                    worksCountFormat.format(t.worksCount),
                                    style = MaterialTheme.typography.labelLarge.merge(TabularNumericStyle),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            ResearchMapTab.IMPACT_METRICS -> {
                val res = impactResult
                if (res != null) {
                    val m = res.first
                    item(key = "impact_grid") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = UnimalRadii.card,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(stringResource(R.string.rmx_impact_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricChip(stringResource(R.string.rmx_metric_works), "${m.papersCount}")
                                    MetricChip(stringResource(R.string.rmx_metric_total_citations), "${m.totalCitations}")
                                    MetricChip("h-index", "${m.hIndex}")
                                    MetricChip("g-index", "${m.gIndex}")
                                    MetricChip("m-quotient", BibliometricsEngine.formatDecimal(m.mQuotient))
                                    MetricChip("e-index", BibliometricsEngine.formatDecimal(m.eIndex))
                                    MetricChip("hI,norm", "${m.hINorm}")
                                    MetricChip("AWCR", BibliometricsEngine.formatDecimal(m.awcr))
                                }
                                Text(
                                    stringResource(R.string.rmx_impact_summary_format, m.spanYears, BibliometricsEngine.formatDecimal(m.meanCitations)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(res.second.take(20), key = { "imp_${it.id}" }) { n ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("${n.primaryAuthor} · ${n.year}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${n.citations}", style = MaterialTheme.typography.titleSmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            ResearchMapTab.VOS_VIEWER -> {
                val vn = vosNetwork
                if (vn != null) {
                    item(key = "vos_canvas") {
                        InteractiveNetworkCanvas(
                            title = stringResource(R.string.rmx_vos_canvas_title_format, vn.nodes.size, vn.clusterCount, vn.edges.size),
                            nodes = vn.nodes,
                            edges = vn.edges,
                            onExport = {
                                exportScene = BibliometricsEngine.buildNetworkScene(
                                    title = "VOSviewer Network",
                                    subtitle = exportVosSubtitleFormat.format(vn.nodes.size, vn.clusterCount),
                                    nodes = vn.nodes,
                                    edges = vn.edges,
                                    sourceFootnote = exportVosFootnote,
                                )
                            }
                        )
                    }
                } else {
                    item(key = "vos_hint") {
                        Text(
                            stringResource(R.string.rmx_vos_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    exportScene?.let { scene ->
        PublicationExportDialog(
            scene = scene,
            defaultFileBase = "peta_riset",
            onDismiss = { exportScene = null },
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.merge(TabularNumericStyle).copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun InteractiveNetworkCanvas(
    title: String,
    nodes: List<BibWorkNode>,
    edges: List<BibEdge>,
    onExport: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val canvasSurface = MaterialTheme.colorScheme.surfaceContainerLowest
    val edgeColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurface
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var offsetX by rememberSaveable { mutableFloatStateOf(0f) }
    var offsetY by rememberSaveable { mutableFloatStateOf(0f) }
    val palette = remember {
        listOf(
            Color(0xFF0072B2),
            Color(0xFFE69F00),
            Color(0xFF009E73),
            Color(0xFFD55E00),
            Color(0xFFCC79A7)
        )
    }
    val byId = remember(nodes) { nodes.associateBy { it.id } }
    val maxC = remember(nodes) { max(1, nodes.maxOfOrNull { it.citations } ?: 1) }
    val labelColorArgb = labelColor.toArgb()
    val canvasDensity = LocalDensity.current
    val labelTextSizePx = with(canvasDensity) { (12.dp).toPx() * canvasDensity.fontScale.coerceIn(0.85f, 1.6f) }
    val labelPaint = remember(labelColorArgb, labelTextSizePx) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            color = labelColorArgb
            textSize = labelTextSizePx
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            OutlinedButton(
                onClick = {
                    scale = 1f
                    offsetX = 0f
                    offsetY = 0f
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("rm_reset_view_button")
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.rmx_reset_view))
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onExport,
                modifier = Modifier.heightIn(min = 48.dp).testTag("rm_export_button")
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.rmx_export_button))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(UnimalRadii.dense)
                .background(canvasSurface)
                .border(0.75.dp, semantic.hairline, UnimalRadii.dense)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.8f, 4.0f)
                        offsetX = (offsetX + pan.x).coerceIn(-size.width.toFloat(), size.width.toFloat())
                        offsetY = (offsetY + pan.y).coerceIn(-size.height.toFloat(), size.height.toFloat())
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 28f
                val w = size.width - pad * 2
                val h = size.height - pad * 2

                fun mapPt(nx: Double, ny: Double): Offset {
                    val bx = (pad + nx.toFloat() * w) - size.width / 2f
                    val by = (pad + ny.toFloat() * h) - size.height / 2f
                    return Offset(size.width / 2f + bx * scale + offsetX, size.height / 2f + by * scale + offsetY)
                }

                edges.forEach { e ->
                    val a = byId[e.fromId] ?: return@forEach
                    val b = byId[e.toId] ?: return@forEach
                    drawLine(
                        color = edgeColor,
                        start = mapPt(a.x, a.y),
                        end = mapPt(b.x, b.y),
                        strokeWidth = (1.2f * scale).coerceAtMost(3.5f)
                    )
                }

                nodes.forEach { n ->
                    val p = mapPt(n.x, n.y)
                    val r = ((9f + 16f * sqrt(ln(n.citations + 1.0) / ln(maxC + 2.0)).toFloat()) * scale.coerceAtMost(1.8f))
                    drawCircle(
                        color = palette[n.cluster % palette.size].copy(alpha = 0.88f),
                        radius = r,
                        center = p
                    )
                    val shortLbl = if (n.title.length > 18) n.title.take(17) + "…" else n.title
                    drawContext.canvas.nativeCanvas.drawText(shortLbl, p.x, p.y + r + 20f, labelPaint)
                }
            }
            Text(
                stringResource(R.string.rmx_canvas_hint),
                style = MaterialTheme.typography.labelSmall,
                color = hintColor,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
            )
        }
    }
}
