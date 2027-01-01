/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Studio statistik komplit di HP dari import CSV, cek asumsi, uji hipotesis, regresi OLS, reliabilitas Likert, sampai deret waktu dalam satu layar.
 */

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.core.readBoundedText
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.CustomChartSceneBuilder
import id.ac.unimal.unimalone.tools.CustomChartType
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.OpenDataExtendedClient
import id.ac.unimal.unimalone.tools.PublicationExportEngine
import id.ac.unimal.unimalone.tools.QuantitativeExtensions
import id.ac.unimal.unimalone.tools.QuantitativeSuiteEngine
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import id.ac.unimal.unimalone.tools.ScientificPalette
import id.ac.unimal.unimalone.tools.StatisticsStudioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import androidx.compose.ui.focus.FocusRequester

internal val SAMPLE_CSV = """
X1,X2,Y
4,5,18
5,4,20
3,3,13
5,5,22
4,3,16
2,2,9
3,4,15
5,4,19
4,4,17
2,3,11
""".trimIndent()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatisticsStudioView(
    rawData: String,
    onRawDataChange: (String) -> Unit,
    isSampleActive: Boolean,
    onIsSampleActiveChange: (Boolean) -> Unit,
    tab: Int,
    onTabChange: (Int) -> Unit,
    xCol: Int,
    onXColChange: (Int) -> Unit,
    yCol: Int,
    onYColChange: (Int) -> Unit,
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val statisticsStudioViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val tabResIds = listOf(R.string.stu_tab_data, R.string.stu_tab_tests, R.string.stu_tab_ols, R.string.stu_tab_likert, R.string.stu_tab_charts, R.string.stu_tab_power)
    val xlsxLoadedFormat = stringResource(R.string.stu_xlsx_loaded)
    val csvLoadedMsg = stringResource(R.string.stu_csv_loaded)
    val fileFailedFormat = stringResource(R.string.stu_file_failed)
    val unexpectedErrorDetail = stringResource(R.string.error_unexpected_detail)
    val dataClearedMsg = stringResource(R.string.stu_data_cleared)
    val sampleWarningText = stringResource(R.string.stu_warn_sample_data)
    val smallSampleWarningFormat = stringResource(R.string.stu_warn_small_sample)
    val ocrLoadedMsg = stringResource(R.string.stu_ocr_loaded)
    val coefPlotTitleFormat = stringResource(R.string.stu_coef_plot_title)
    val coefPlotSource = stringResource(R.string.stu_coef_plot_source)
    val chartDataFallback = stringResource(R.string.stu_chart_data_fallback)
    val chartSourceFootnote = stringResource(R.string.stu_chart_source, OpenDataExtendedClient.todayIso())
    val activeTabLabel = stringResource(tabResIds[tab])

    var table by remember { mutableStateOf(StatisticsStudioEngine.parseTableText(rawData)) }
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    var showOcrDialog by rememberSaveable { mutableStateOf(false) }
    var showClearDataConfirm by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(rawData) {
        val parsed = withContext(Dispatchers.Default) {
            StatisticsStudioEngine.parseTableText(rawData)
        }
        table = parsed
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val loadedTextOrTable = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        if (mime.contains("spreadsheet") || uri.toString().endsWith(".xlsx", true)) {
                            Pair(null, StatisticsStudioEngine.parseXlsxStream(stream))
                        } else {
                            Pair(stream.readBoundedText(8 * 1024 * 1024), null)
                        }
                    }
                }
                val parsedTable = loadedTextOrTable?.second
                val loadedText = loadedTextOrTable?.first
                if (parsedTable != null) {
                    table = parsedTable
                    onIsSampleActiveChange(false)
                    onShowMessage(xlsxLoadedFormat.format(parsedTable.rows.size, parsedTable.headers.size))
                } else if (loadedText != null) {
                    onRawDataChange(loadedText)
                    onIsSampleActiveChange(false)
                    onShowMessage(csvLoadedMsg)
                }
            }.onFailure { onShowMessage(fileFailedFormat.format(unexpectedErrorDetail)) }
        }
    }

    val safeX = xCol.coerceIn(0, (table.headers.size - 1).coerceAtLeast(0))
    val safeY = yCol.coerceIn(0, (table.headers.size - 1).coerceAtLeast(0))

    val liveSummary = remember(table, safeX, safeY, tab, isSampleActive) {
        val xName = table.headers.getOrNull(safeX) ?: "X"
        val yName = table.headers.getOrNull(safeY) ?: "Y"
        val xVals = table.columnValues(safeX)
        val yVals = table.columnValues(safeY)
        val warnings = mutableListOf<String>()
        if (isSampleActive) warnings.add(sampleWarningText)
        if (table.rows.size < 10) warnings.add(smallSampleWarningFormat.format(table.rows.size))
        val pearson = StatisticsStudioEngine.pearsonCorrelation(xVals, yVals)
        val tTest = StatisticsStudioEngine.independentTTest(xVals, yVals)
        val ols = if (table.headers.size >= 2) {
            val yIdx = table.headers.lastIndex
            val predIndices = (0 until yIdx).toList()
            val validRows = table.rows.filter { r -> r[yIdx] != null && predIndices.all { r[it] != null } }
            StatisticsStudioEngine.multipleLinearRegressionOls(
                validRows.map { it[yIdx]!! },
                predIndices.map { ci -> validRows.map { it[ci]!! } }
            )
        } else null
        val out = buildString {
            append("Tab aktif: $activeTabLabel; Baris: ${table.rows.size}; Kolom: ${table.headers.joinToString(", ")}")
            pearson?.let { append("\nPearson r($xName, $yName) = ${fmt(it.primaryStatValue)}, p = ${it.pValue?.let(StatisticsStudioEngine::fmtP) ?: "-"}") }
            tTest?.let { append("\nt-test($xName vs $yName): ${it.primaryStatLabel} = ${fmt(it.primaryStatValue)}, p = ${it.pValue?.let(StatisticsStudioEngine::fmtP) ?: "-"}") }
            ols?.let { append("\nOLS R² = ${fmt(it.rSquared)}, Adj R² = ${fmt(it.adjustedRSquared)}, DW = ${fmt(it.durbinWatson)}, Glejser max |r| = ${fmt(it.glejserMaxAbsCorr)}") }
        }
        AiContextPayload(
            toolId = "STATS_STUDIO",
            toolTitle = "Studio Statistik",
            category = "Kuantitatif & Statistik",
            structuredInputs = "Kolom X=$xName, Kolom Y=$yName, n=${table.rows.size}, k=${table.headers.size}, sumber=${if (isSampleActive) "contoh sintetis" else "data pengguna"}",
            computedOutputs = out,
            warnings = warnings,
            rawTextSnippet = rawData.takeIf { it.isNotBlank() }?.take(2000),
            isSampleData = isSampleActive
        )
    }
    PublishAiContext(liveSummary)

    RegisterSampleHandler(
        toolId = "STATS_STUDIO",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val csv = when (tab) {
                3 -> SampleAssetsLoader.readAsset(context, "likert_100x12.csv")
                4 -> SampleAssetsLoader.readAsset(context, "timeseries_climate_30y.csv")
                5 -> SampleAssetsLoader.readAsset(context, "meta_8_studies.csv")
                else -> SampleAssetsLoader.readAsset(context, "stats_survey_120.csv")
            }
            onRawDataChange(csv)
            onIsSampleActiveChange(true)
            onXColChange(0)
            onYColChange(1)
        },
        onClearSample = {
            onRawDataChange("")
            onIsSampleActiveChange(false)
        }
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberSaveableScrollState())
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabResIds.forEachIndexed { idx, resId ->
                MinimalFilterPill(label = stringResource(resId), selected = tab == idx, onClick = { onTabChange(idx) })
            }
        }

        when (tab) {
            0 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "data_input") {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.stu_input_title), style = MaterialTheme.typography.titleSmall)
                        if (isSampleActive) {
                            Surface(
                                color = semantic.warningContainer,
                                contentColor = semantic.onWarningContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().testTag("stats_sample_notice")
                            ) {
                                Text(
                                    text = stringResource(R.string.stu_sample_notice),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    filePicker.launch(arrayOf("text/csv", "text/comma-separated-values", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("stats_import_file_button")
                            ) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.stu_import_file))
                            }
                            OutlinedButton(
                                onClick = { showOcrDialog = true },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("stats_ocr_button")
                            ) {
                                Icon(Icons.Outlined.DocumentScanner, contentDescription = stringResource(R.string.stu_scan_ocr_cd), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("OCR")
                            }
                            OutlinedButton(
                                onClick = { showClearDataConfirm = true },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("stats_clear_data_button")
                            ) {
                                Text(stringResource(R.string.stu_clear_data))
                            }
                            if (showClearDataConfirm) {
                                ConfirmationDialog(
                                    title = stringResource(R.string.stats_clear_title),
                                    body = stringResource(R.string.stats_clear_body),
                                    confirmLabel = stringResource(R.string.action_clear),
                                    dismissLabel = stringResource(R.string.action_cancel),
                                    onConfirm = {
                                        showClearDataConfirm = false
                                        onRawDataChange("")
                                        onIsSampleActiveChange(false)
                                        onShowMessage(dataClearedMsg)
                                    },
                                    onDismiss = { showClearDataConfirm = false },
                                    isDestructive = true
                                )
                            }
                        }
                        TextField(
                            value = rawData,
                            onValueChange = {
                                onRawDataChange(it)
                                onIsSampleActiveChange(false)
                            },
                            minLines = 5,
                            maxLines = 9,
                            label = { Text(stringResource(R.string.stu_raw_table_label)) },
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("stats_raw_input").autoFocusFieldOnShow(statisticsStudioViewFirstFieldFocus)
                        )
                        Text(stringResource(R.string.stu_detected_line, table.rows.size, table.headers.size, table.headers.joinToString(", ")), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item(key = "assumptions_list") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        table.headers.forEachIndexed { colIdx, name ->
                            val rep = StatisticsStudioEngine.checkAssumptions(name, table.columnValues(colIdx), table.missingCountByCol.getOrElse(colIdx) { 0 })
                            if (rep != null) {
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(stringResource(R.string.stu_assumption_header, rep.columnName, rep.nValid, String.format(Locale.US, "%.1f%%", rep.missingPct)), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                        Text(stringResource(R.string.stu_assumption_stats, fmt(rep.mean), fmt(rep.median), fmt(rep.sd)), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                                        Text(stringResource(R.string.stu_assumption_skew, fmt(rep.skewness), fmt(rep.excessKurtosis), rep.iqrOutliers, rep.zOutliers), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(rep.recommendation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "table_one_q10") {
                    var groupCol by rememberSaveable { mutableIntStateOf(-1) }
                    val t1 = remember(table, groupCol) {
                        QuantitativeExtensions.buildTableOne(table, groupCol.takeIf { it >= 0 })
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("stats_table_one_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.stu_table_one_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MinimalFilterPill(stringResource(R.string.stu_no_group), groupCol == -1, { groupCol = -1 })
                                table.headers.forEachIndexed { idx, h ->
                                    MinimalFilterPill(stringResource(R.string.stu_group_label, h), groupCol == idx, { groupCol = idx })
                                }
                            }
                            if (t1.rows.isEmpty()) {
                                Text(stringResource(R.string.stu_no_numeric_vars), style = MaterialTheme.typography.bodySmall)
                            } else {
                                t1.rows.forEach { r ->
                                    HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                    Text(stringResource(R.string.stu_table_one_row, r.variable, r.nValid, String.format(Locale.US, "%.1f%%", r.missingPct)), style = MaterialTheme.typography.labelMedium)
                                    Text(stringResource(R.string.stu_table_one_stats, r.meanSd, r.medianIqr), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                                    if (r.groupSummaries.isNotEmpty()) {
                                        Text(
                                            t1.groupLabels.zip(r.groupSummaries).joinToString(" | ") { (g, s) -> "$g: $s" } +
                                                (r.pValue?.let { stringResource(R.string.stu_table_one_p_suffix, r.testUsed, StatisticsStudioEngine.fmtP(it)) }.orEmpty()),
                                            style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "col_select") {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.stu_select_x), style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            table.headers.forEachIndexed { i, h -> MinimalFilterPill(h, safeX == i, { onXColChange(i) }) }
                        }
                        Text(stringResource(R.string.stu_select_y), style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            table.headers.forEachIndexed { i, h -> MinimalFilterPill(h, safeY == i, { onYColChange(i) }) }
                        }
                    }
                }
                item(key = "tests_output") {
                    val x = table.columnValues(safeX)
                    val y = table.columnValues(safeY)
                    val allGroups = table.headers.indices.map { table.columnValues(it) }.filter { it.size >= 2 }
                    val allGroupLabels = table.headers.indices.filter { table.columnValues(it).size >= 2 }.map { table.headers[it] }
                    val results = remember(x, y, allGroups) {
                        buildList {
                            StatisticsStudioEngine.pearsonCorrelation(x, y)?.let(::add)
                            StatisticsStudioEngine.spearmanRho(x, y)?.let(::add)
                            StatisticsStudioEngine.independentTTest(x, y)?.let(::add)
                            StatisticsStudioEngine.pairedTTest(x, y)?.let(::add)
                            StatisticsStudioEngine.mannWhitneyU(x, y)?.let(::add)
                            StatisticsStudioEngine.oneWayAnova(allGroups)?.let(::add)
                            StatisticsStudioEngine.kruskalWallis(allGroups)?.let(::add)
                            val completeBin = table.rows.mapNotNull { r ->
                                if (r.any { it == null }) null else r.map { if ((it ?: 0.0) > 0.0) 1 else 0 }
                            }
                            if (table.headers.size >= 3 && completeBin.size >= 2 && table.rows.all { r -> r.all { it == null || it == 0.0 || it == 1.0 } }) {
                                QuantitativeExtensions.cochransQ(completeBin)?.let(::add)
                            }
                        }
                    }
                    val welchPostHoc = remember(allGroups, allGroupLabels) {
                        if (allGroups.size >= 3) QuantitativeExtensions.welchAnovaAndPostHoc(allGroups, allGroupLabels) else null
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        results.forEach { res ->
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(res.testName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(stringResource(R.string.stu_result_line, res.primaryStatLabel, fmt(res.primaryStatValue), res.pValue?.let(StatisticsStudioEngine::fmtP) ?: "-") +
                                        (res.effectSizeLabel?.let { stringResource(R.string.stu_result_effect, it, fmt(res.effectSizeValue ?: 0.0)) }.orEmpty()),
                                        style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(res.details.joinToString(" · ") { "${it.first}: ${it.second}" }, style = MaterialTheme.typography.labelSmall)
                                    Text(res.interpretation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        welchPostHoc?.let { wh ->
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag("stats_welch_posthoc_card")) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stringResource(R.string.stu_welch_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(stringResource(R.string.stu_welch_stats, fmt(wh.df1), fmt(wh.df2), fmt(wh.welchF), StatisticsStudioEngine.fmtP(wh.pValue), fmt(wh.omegaSquaredApprox)), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                                    Text(wh.interpretation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    wh.pairwise.forEach { pw ->
                                        Text(stringResource(R.string.stu_welch_pairwise, pw.groupA, pw.groupB, fmt(pw.meanDiff), StatisticsStudioEngine.fmtP(pw.gamesHowellP), StatisticsStudioEngine.fmtP(pw.tukeyHsdP)), style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle))
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "roc_auc_q7") {
                    var labelsInput by rememberSaveable { mutableStateOf("1,1,1,0,1,0,0,0,1,0") }
                    var scoresInput by rememberSaveable { mutableStateOf("0.92,0.84,0.71,0.60,0.68,0.42,0.35,0.21,0.58,0.18") }
                    val labels = labelsInput.split(',', ' ', ';').mapNotNull { it.trim().toIntOrNull() }
                    val scores = scoresInput.split(',', ' ', ';').mapNotNull { it.trim().toDoubleOrNull() }
                    val roc = remember(labels, scores) { QuantitativeExtensions.computeRocCurve(labels, scores) }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag("stats_roc_card")) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.stu_roc_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            TextField(value = labelsInput, onValueChange = { labelsInput = it }, label = { Text(stringResource(R.string.stu_roc_labels)) }, singleLine = true, isError = labelsInput.isNotBlank() && labelsInput.split(',', ' ', ';').any { it.isNotBlank() && it.trim().toIntOrNull() == null }, supportingText = { if (labelsInput.isNotBlank() && labelsInput.split(',', ' ', ';').any { it.isNotBlank() && it.trim().toIntOrNull() == null }) Text(stringResource(R.string.field_must_be_integer)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                            TextField(value = scoresInput, onValueChange = { scoresInput = it }, label = { Text(stringResource(R.string.stu_roc_scores)) }, singleLine = true, isError = scoresInput.isNotBlank() && scoresInput.split(',', ' ', ';').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }, supportingText = { if (scoresInput.isNotBlank() && scoresInput.split(',', ' ', ';').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }) Text(stringResource(R.string.field_must_be_number)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                            roc?.let { r ->
                                Text(stringResource(R.string.stu_roc_result, fmt(r.auc), fmt(r.bestThreshold), fmt(r.bestTpr), fmt(r.bestFpr), fmt(r.bestYoudenJ)), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                                Button(
                                    onClick = { exportScene = QuantitativeExtensions.buildRocPlotScene(r) },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("stats_export_roc_button")
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.stu_roc_export_button))
                                }
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "ols_output") {
                    if (table.headers.size < 2) {
                        Text(stringResource(R.string.stu_ols_min_cols), style = MaterialTheme.typography.bodySmall)
                    } else {
                        val yIdx = table.headers.lastIndex
                        val predIndices = (0 until yIdx).toList()
                        val validRows = table.rows.filter { r -> r[yIdx] != null && predIndices.all { r[it] != null } }
                        val yVals = validRows.map { it[yIdx]!! }
                        val xCols = predIndices.map { ci -> validRows.map { it[ci]!! } }
                        val ols = StatisticsStudioEngine.multipleLinearRegressionOls(yVals, xCols)

                        if (ols == null) {
                            Text(stringResource(R.string.stu_ols_insufficient), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(stringResource(R.string.stu_ols_title, table.headers[yIdx]), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(stringResource(R.string.stu_ols_r2, fmt(ols.rSquared), fmt(ols.adjustedRSquared), fmt(ols.fStat), StatisticsStudioEngine.fmtP(ols.fPValue)), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                ols.coefficients.forEachIndexed { idx, b ->
                                    val lbl = if (idx == 0) stringResource(R.string.stu_intercept) else table.headers[predIndices[idx - 1]]
                                    val vifText = if (idx == 0) "" else stringResource(R.string.stu_vif_suffix, fmt(ols.vifs[idx - 1]))
                                    Text(stringResource(R.string.stu_coef_row, lbl, fmt(b), fmt(ols.stdErrors[idx]), fmt(ols.tStats[idx]), StatisticsStudioEngine.fmtP(ols.pValues[idx]), vifText), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                Text(stringResource(R.string.stu_classical_title), style = MaterialTheme.typography.labelLarge)
                                Text(stringResource(R.string.stu_dw_line, fmt(ols.durbinWatson)), style = MaterialTheme.typography.bodySmall)
                                Text(stringResource(R.string.stu_glejser_line, fmt(ols.glejserMaxAbsCorr)), style = MaterialTheme.typography.bodySmall)
                                Text(stringResource(R.string.stu_resid_norm_line, StatisticsStudioEngine.fmtP(ols.residualNormalityP)), style = MaterialTheme.typography.bodySmall)
                                if (ols.ramseyResetF != null && ols.ramseyResetP != null) {
                                    Text(
                                        stringResource(R.string.stu_ramsey_line, fmt(ols.ramseyResetF), StatisticsStudioEngine.fmtP(ols.ramseyResetP)),
                                        style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle)
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        exportScene = CustomChartSceneBuilder.build(
                                            type = CustomChartType.COEFFICIENT_PLOT,
                                            table = table,
                                            xCol = safeX,
                                            yCol = yIdx,
                                            title = coefPlotTitleFormat.format(table.headers[yIdx]),
                                            sourceFootnote = coefPlotSource
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("stats_export_coef_plot_button")
                                ) {
                                    Text(stringResource(R.string.stu_coef_plot_button))
                                }
                            }
                        }
                    }
                }
            }

            3 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "likert_alpha") {
                    val completeRows = table.rows.mapNotNull { r -> if (r.any { it == null }) null else r.map { it!! } }
                    val rel = StatisticsStudioEngine.likertReliabilityAndValidity(completeRows)
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.stu_likert_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        if (rel == null) {
                            Text(stringResource(R.string.stu_likert_min), style = MaterialTheme.typography.bodySmall)
                        } else {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(stringResource(R.string.stu_cronbach_line, fmt(rel.cronbachAlpha)), style = MaterialTheme.typography.headlineSmall.merge(TabularNumericStyle).copy(fontWeight = FontWeight.Bold))
                                    Text(stringResource(R.string.stu_likert_sub, rel.interpretation, rel.nRespondents, rel.nItems), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            rel.correctedItemTotalR.forEachIndexed { idx, r ->
                                val colName = table.headers.getOrElse(idx) { stringResource(R.string.stu_item_fallback, idx + 1) }
                                val aDel = rel.alphaIfDeleted[idx]
                                Text(stringResource(R.string.stu_item_total_line, colName, fmt(r), fmt(aDel)), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                            }
                            val extras = remember(completeRows) { QuantitativeSuiteEngine.reliabilityExtras(completeRows) }
                            val icc2Way = remember(completeRows) { QuantitativeExtensions.computeIccTwoWay(completeRows) }
                            HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                            extras?.let { ex ->
                                Text(stringResource(R.string.stu_reliability_extras, fmt(ex.kr20), fmt(ex.kr21), fmt(ex.splitHalfSpearmanBrown), fmt(ex.mcdonaldsOmega)), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                            }
                            icc2Way?.let { icc ->
                                Text(stringResource(R.string.stu_icc_line, fmt(icc.icc21Agreement), fmt(icc.icc31Consistency), icc.interpretation), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            4 -> {
                var chartTypeOrdinal by rememberSaveable { mutableIntStateOf(CustomChartType.RAINCLOUD.ordinal) }
                val chartType = CustomChartType.entries.getOrElse(chartTypeOrdinal) { CustomChartType.RAINCLOUD }
                val scene = remember(chartType, table, safeX, safeY) {
                    CustomChartSceneBuilder.build(
                        type = chartType,
                        table = table,
                        xCol = safeX,
                        yCol = safeY,
                        title = "${chartType.label}: ${table.headers.getOrNull(safeX) ?: chartDataFallback}",
                        sourceFootnote = chartSourceFootnote
                    )
                }
                val chartPreviewSummary = stringResource(
                    R.string.chart_preview_summary,
                    "${chartType.label}: ${table.headers.getOrNull(safeX) ?: chartDataFallback}"
                )

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "chart_picker") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CustomChartType.entries.forEach { t ->
                                MinimalFilterPill(t.label, chartType == t, { chartTypeOrdinal = t.ordinal })
                            }
                        }
                    }
                    item(key = "chart_preview") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.55f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .border(0.75.dp, semantic.hairline, MaterialTheme.shapes.medium)
                                    .semantics { contentDescription = chartPreviewSummary }
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    PublicationExportEngine.drawToCanvas(
                                        drawContext.canvas.nativeCanvas, size.width, size.height,
                                        scene, ScientificPalette.OKABE_ITO
                                    )
                                }
                            }
                            Button(
                                onClick = { exportScene = scene },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.stu_export_charts_button))
                            }
                        }
                    }
                }
            }

            else -> PowerAndMetaSuiteView(
                fieldColors = fieldColors,
                onShowMessage = onShowMessage
            )
        }
    }

    exportScene?.let { sc ->
        PublicationExportDialog(sc, "grafik_statistik", { exportScene = null }, onShowMessage)
    }

    if (showOcrDialog) {
        ScannerOcrDialog(
            mode = ScannerMode.OCR_TABLE_TEXT,
            fieldColors = fieldColors,
            onDismiss = { showOcrDialog = false },
            onConfirmResult = { csvText ->
                onRawDataChange(csvText)
                onIsSampleActiveChange(false)
                onShowMessage(ocrLoadedMsg)
            },
            onShowMessage = onShowMessage
        )
    }
}

private fun fmt(v: Double): String = String.format(Locale.US, "%.3f", v)
