package id.ac.unimal.unimalone.feature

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.CustomChartSceneBuilder
import id.ac.unimal.unimalone.tools.CustomChartType
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.OpenDataExtendedClient
import id.ac.unimal.unimalone.tools.PublicationExportEngine
import id.ac.unimal.unimalone.tools.ScientificPalette
import id.ac.unimal.unimalone.tools.StatisticsStudioEngine
import java.util.Locale

private val SAMPLE_CSV = """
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
    importedRawText: String?,
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Data & Asumsi", "Uji Statistik", "Regresi OLS", "Likert α", "Grafik Kustom", "Power & Meta")

    var rawData by remember(importedRawText) { mutableStateOf(importedRawText?.takeIf { it.isNotBlank() } ?: SAMPLE_CSV) }
    var table by remember(rawData) { mutableStateOf(StatisticsStudioEngine.parseTableText(rawData)) }
    var xCol by remember { mutableIntStateOf(0) }
    var yCol by remember { mutableIntStateOf(1) }
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val mime = context.contentResolver.getType(uri).orEmpty()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                if (mime.contains("spreadsheet") || uri.toString().endsWith(".xlsx", true)) {
                    val parsed = StatisticsStudioEngine.parseXlsxStream(stream)
                    table = parsed
                    onShowMessage("XLSX dimuat: ${parsed.rows.size} baris × ${parsed.headers.size} kolom.")
                } else {
                    rawData = stream.bufferedReader(Charsets.UTF_8).readText()
                    onShowMessage("CSV/TSV dimuat.")
                }
            }
        }.onFailure { onShowMessage("Gagal membaca file: ${it.message}") }
    }

    val safeX = xCol.coerceIn(0, (table.headers.size - 1).coerceAtLeast(0))
    val safeY = yCol.coerceIn(0, (table.headers.size - 1).coerceAtLeast(0))

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                MinimalFilterPill(label = label, selected = tab == idx, onClick = { tab = idx })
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
                        OutlinedButton(
                            onClick = {
                                filePicker.launch(arrayOf("text/csv", "text/comma-separated-values", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Impor File CSV / Excel .xlsx")
                        }
                        TextField(
                            value = rawData,
                            onValueChange = { rawData = it },
                            minLines = 5,
                            maxLines = 9,
                            label = { Text("Tabel data (koma / tab / titik koma)") },
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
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
            }

            1 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "col_select") {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Pilih Kolom X / Kelompok 1", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            table.headers.forEachIndexed { i, h -> MinimalFilterPill(h, safeX == i, { xCol = i }) }
                        }
                        Text("Pilih Kolom Y / Kelompok 2", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            table.headers.forEachIndexed { i, h -> MinimalFilterPill(h, safeY == i, { yCol = i }) }
                        }
                    }
                }
                item(key = "tests_output") {
                    val x = table.columnValues(safeX)
                    val y = table.columnValues(safeY)
                    val allGroups = table.headers.indices.map { table.columnValues(it) }.filter { it.size >= 2 }
                    val results = listOfNotNull(
                        StatisticsStudioEngine.pearsonCorrelation(x, y),
                        StatisticsStudioEngine.spearmanRho(x, y),
                        StatisticsStudioEngine.independentTTest(x, y),
                        StatisticsStudioEngine.pairedTTest(x, y),
                        StatisticsStudioEngine.mannWhitneyU(x, y),
                        StatisticsStudioEngine.oneWayAnova(allGroups),
                        StatisticsStudioEngine.kruskalWallis(allGroups)
                    )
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
                        title = "${chartType.label} — ${table.headers.getOrNull(safeX) ?: "Data"}",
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
}

private fun fmt(v: Double): String = String.format(Locale.US, "%.3f", v)
