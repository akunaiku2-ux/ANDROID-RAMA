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
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val tabs = listOf("Data & Asumsi", "Uji Statistik", "Regresi OLS", "Likert α", "Grafik Kustom", "Power & Meta")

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
                            Pair(stream.bufferedReader(Charsets.UTF_8).readText(), null)
                        }
                    }
                }
                val parsedTable = loadedTextOrTable?.second
                val loadedText = loadedTextOrTable?.first
                if (parsedTable != null) {
                    table = parsedTable
                    onIsSampleActiveChange(false)
                    onShowMessage("XLSX dimuat: ${parsedTable.rows.size} baris × ${parsedTable.headers.size} kolom.")
                } else if (loadedText != null) {
                    onRawDataChange(loadedText)
                    onIsSampleActiveChange(false)
                    onShowMessage("CSV/TSV dimuat.")
                }
            }.onFailure { onShowMessage("Gagal membaca file: ${it.message}") }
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
        if (isSampleActive) warnings.add("Data aktif masih merupakan contoh awal (SAMPLE_CSV).")
        if (table.rows.size < 10) warnings.add("Ukuran sampel sangat kecil (n=${table.rows.size}).")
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
            append("Tab aktif: ${tabs[tab]}; Baris: ${table.rows.size}; Kolom: ${table.headers.joinToString(", ")}")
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
            tabs.forEachIndexed { idx, label ->
                MinimalFilterPill(label = label, selected = tab == idx, onClick = { onTabChange(idx) })
            }
        }

        when (tab) {
            0 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "data_input") {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Input Data Mentah (Paste Excel/Sheets, CSV, atau .xlsx)", style = MaterialTheme.typography.titleSmall)
                        if (isSampleActive) {
                            Surface(
                                color = semantic.warningContainer,
                                contentColor = semantic.onWarningContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("stats_sample_notice")
                            ) {
                                Text(
                                    text = "Contoh awal saja (dapat diedit atau dihapus). Ganti dengan data penelitian Anda sendiri sebelum dipakai untuk Bab IV.",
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
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("stats_import_file_button")
                            ) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Impor CSV/XLSX")
                            }
                            OutlinedButton(
                                onClick = { showOcrDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("stats_ocr_button")
                            ) {
                                Icon(Icons.Outlined.DocumentScanner, contentDescription = "Scan OCR tabel", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("OCR")
                            }
                            OutlinedButton(
                                onClick = { showClearDataConfirm = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("stats_clear_data_button")
                            ) {
                                Text("Kosongkan")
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
                                        onShowMessage("Data dikosongkan. Tempel atau impor dataset Anda.")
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
                            label = { Text("Tabel data (koma / tab / titik koma)") },
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("stats_raw_input")
                        )
                        Text("Terdeteksi: ${table.rows.size} baris × ${table.headers.size} kolom (${table.headers.joinToString(", ")})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item(key = "assumptions_list") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        table.headers.forEachIndexed { colIdx, name ->
                            val rep = StatisticsStudioEngine.checkAssumptions(name, table.columnValues(colIdx), table.missingCountByCol.getOrElse(colIdx) { 0 })
                            if (rep != null) {
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("${rep.columnName} (n = ${rep.nValid}, missing ${String.format(Locale.US, "%.1f%%", rep.missingPct)})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                        Text("Mean ${fmt(rep.mean)} · Median ${fmt(rep.median)} · SD ${fmt(rep.sd)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                                        Text("Skew ${fmt(rep.skewness)} · Kurt ${fmt(rep.excessKurtosis)} · Outlier IQR ${rep.iqrOutliers} / |z|>3 ${rep.zOutliers}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Text("Table-1 Generator (Karakteristik Data)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MinimalFilterPill("Tanpa Grup", groupCol == -1, { groupCol = -1 })
                                table.headers.forEachIndexed { idx, h ->
                                    MinimalFilterPill("Grup: $h", groupCol == idx, { groupCol = idx })
                                }
                            }
                            if (t1.rows.isEmpty()) {
                                Text("Belum ada variabel numerik valid.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                t1.rows.forEach { r ->
                                    HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                    Text("${r.variable} (n=${r.nValid}, miss ${String.format(Locale.US, "%.1f%%", r.missingPct)})", style = MaterialTheme.typography.labelMedium)
                                    Text("Mean±SD: ${r.meanSd} · Median[IQR]: ${r.medianIqr}", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                                    if (r.groupSummaries.isNotEmpty()) {
                                        Text(
                                            t1.groupLabels.zip(r.groupSummaries).joinToString(" | ") { (g, s) -> "$g: $s" } +
                                                (r.pValue?.let { " · ${r.testUsed} p=${StatisticsStudioEngine.fmtP(it)}" }.orEmpty()),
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
                        Text("Pilih Kolom X / Kelompok 1", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            table.headers.forEachIndexed { i, h -> MinimalFilterPill(h, safeX == i, { onXColChange(i) }) }
                        }
                        Text("Pilih Kolom Y / Kelompok 2", style = MaterialTheme.typography.labelMedium)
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
                                    Text("${res.primaryStatLabel} = ${fmt(res.primaryStatValue)} · p = ${res.pValue?.let(StatisticsStudioEngine::fmtP) ?: "-"}" +
                                        (res.effectSizeLabel?.let { " · $it = ${fmt(res.effectSizeValue ?: 0.0)}" }.orEmpty()),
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
                                    Text("Welch's ANOVA + Post-Hoc (Games-Howell & Tukey HSD)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text("F(${fmt(wh.df1)}, ${fmt(wh.df2)}) = ${fmt(wh.welchF)} · p = ${StatisticsStudioEngine.fmtP(wh.pValue)} · ω²≈${fmt(wh.omegaSquaredApprox)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                                    Text(wh.interpretation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    wh.pairwise.forEach { pw ->
                                        Text("${pw.groupA} vs ${pw.groupB}: Δ=${fmt(pw.meanDiff)} · GH p=${StatisticsStudioEngine.fmtP(pw.gamesHowellP)} · Tukey p=${StatisticsStudioEngine.fmtP(pw.tukeyHsdP)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle))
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
                            Text("Kurva ROC & AUC (Q7)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            TextField(value = labelsInput, onValueChange = { labelsInput = it }, label = { Text("Label biner 0/1 (pisah koma)") }, singleLine = true, isError = labelsInput.isNotBlank() && labelsInput.split(',', ' ', ';').any { it.isNotBlank() && it.trim().toIntOrNull() == null }, supportingText = { if (labelsInput.isNotBlank() && labelsInput.split(',', ' ', ';').any { it.isNotBlank() && it.trim().toIntOrNull() == null }) Text(stringResource(R.string.field_must_be_integer)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                            TextField(value = scoresInput, onValueChange = { scoresInput = it }, label = { Text("Skor / probabilitas (pisah koma)") }, singleLine = true, isError = scoresInput.isNotBlank() && scoresInput.split(',', ' ', ';').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }, supportingText = { if (scoresInput.isNotBlank() && scoresInput.split(',', ' ', ';').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }) Text(stringResource(R.string.field_must_be_number)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                            roc?.let { r ->
                                Text("AUC = ${fmt(r.auc)} · Optimal cutoff = ${fmt(r.bestThreshold)} (TPR=${fmt(r.bestTpr)}, FPR=${fmt(r.bestFpr)}, J=${fmt(r.bestYoudenJ)})", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                                Button(
                                    onClick = { exportScene = QuantitativeExtensions.buildRocPlotScene(r) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("stats_export_roc_button")
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pratinjau & Ekspor Kurva ROC")
                                }
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "ols_output") {
                    if (table.headers.size < 2) {
                        Text("Minimal diperlukan 2 kolom (prediktor X dan variabel terikat Y = kolom terakhir).", style = MaterialTheme.typography.bodySmall)
                    } else {
                        val yIdx = table.headers.lastIndex
                        val predIndices = (0 until yIdx).toList()
                        val validRows = table.rows.filter { r -> r[yIdx] != null && predIndices.all { r[it] != null } }
                        val yVals = validRows.map { it[yIdx]!! }
                        val xCols = predIndices.map { ci -> validRows.map { it[ci]!! } }
                        val ols = StatisticsStudioEngine.multipleLinearRegressionOls(yVals, xCols)

                        if (ols == null) {
                            Text("Data tidak mencukupi atau kolinear sempurna untuk regresi OLS.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("OLS Berganda: Y = ${table.headers[yIdx]}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("R² = ${fmt(ols.rSquared)} · Adj R² = ${fmt(ols.adjustedRSquared)} · F = ${fmt(ols.fStat)} (p = ${StatisticsStudioEngine.fmtP(ols.fPValue)})", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                ols.coefficients.forEachIndexed { idx, b ->
                                    val lbl = if (idx == 0) "(Intercept)" else table.headers[predIndices[idx - 1]]
                                    val vifText = if (idx == 0) "" else " · VIF ${fmt(ols.vifs[idx - 1])}"
                                    Text("$lbl: b=${fmt(b)}, SE=${fmt(ols.stdErrors[idx])}, t=${fmt(ols.tStats[idx])}, p=${StatisticsStudioEngine.fmtP(ols.pValues[idx])}$vifText", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                Text("Asumsi Klasik:", style = MaterialTheme.typography.labelLarge)
                                Text("• Durbin-Watson: ${fmt(ols.durbinWatson)} (ideal mendekati 2,0)", style = MaterialTheme.typography.bodySmall)
                                Text("• Glejser |r| maks: ${fmt(ols.glejserMaxAbsCorr)}", style = MaterialTheme.typography.bodySmall)
                                Text("• Normalitas Residual: p = ${StatisticsStudioEngine.fmtP(ols.residualNormalityP)}", style = MaterialTheme.typography.bodySmall)
                                if (ols.ramseyResetF != null && ols.ramseyResetP != null) {
                                    Text(
                                        "• Ramsey RESET (ŷ², ŷ³): F = ${fmt(ols.ramseyResetF)}, p = ${StatisticsStudioEngine.fmtP(ols.ramseyResetP)}",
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
                                            title = "Coefficient Plot (OLS): ${table.headers[yIdx]}",
                                            sourceFootnote = "OLS QR Householder · β ± 95% CI"
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("stats_export_coef_plot_button")
                                ) {
                                    Text("Pratinjau & Ekspor Coefficient Plot (β ± 95% CI)")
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
                        Text("Validitas & Reliabilitas Kuesioner Likert", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        if (rel == null) {
                            Text("Dibutuhkan minimal 3 responden lengkap dan 2 kolom item.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Cronbach's Alpha (α) = ${fmt(rel.cronbachAlpha)}", style = MaterialTheme.typography.headlineSmall.merge(TabularNumericStyle).copy(fontWeight = FontWeight.Bold))
                                    Text("${rel.interpretation} · n=${rel.nRespondents}, k=${rel.nItems} item", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            rel.correctedItemTotalR.forEachIndexed { idx, r ->
                                val colName = table.headers.getOrElse(idx) { "Item ${idx + 1}" }
                                val aDel = rel.alphaIfDeleted[idx]
                                Text("$colName: r_item-total = ${fmt(r)} · α jika dihapus = ${fmt(aDel)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                            }
                            val extras = remember(completeRows) { QuantitativeSuiteEngine.reliabilityExtras(completeRows) }
                            val icc2Way = remember(completeRows) { QuantitativeExtensions.computeIccTwoWay(completeRows) }
                            HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                            extras?.let { ex ->
                                Text("KR-20: ${fmt(ex.kr20)} · KR-21: ${fmt(ex.kr21)} · Split-Half SB: ${fmt(ex.splitHalfSpearmanBrown)} · McDonald's ω: ${fmt(ex.mcdonaldsOmega)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                            }
                            icc2Way?.let { icc ->
                                Text("ICC(2,1) Agreement: ${fmt(icc.icc21Agreement)} · ICC(3,1) Consistency: ${fmt(icc.icc31Consistency)} (${icc.interpretation})", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            4 -> {
                var chartType by remember { mutableStateOf(CustomChartType.RAINCLOUD) }
                val scene = remember(chartType, table, safeX, safeY) {
                    CustomChartSceneBuilder.build(
                        type = chartType,
                        table = table,
                        xCol = safeX,
                        yCol = safeY,
                        title = "${chartType.label}: ${table.headers.getOrNull(safeX) ?: "Data"}",
                        sourceFootnote = "Sumber: data riset lokal · Diakses ${OpenDataExtendedClient.todayIso()}"
                    )
                }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "chart_picker") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CustomChartType.entries.forEach { t ->
                                MinimalFilterPill(t.label, chartType == t, { chartType = t })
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(0.75.dp, semantic.hairline, RoundedCornerShape(10.dp))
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
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ekspor SVG / Vector PDF / 300–600 DPI")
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
                onShowMessage("Hasil OCR dimuat ke Studio Statistik.")
            },
            onShowMessage = onShowMessage
        )
    }
}

private fun fmt(v: Double): String = String.format(Locale.US, "%.3f", v)
