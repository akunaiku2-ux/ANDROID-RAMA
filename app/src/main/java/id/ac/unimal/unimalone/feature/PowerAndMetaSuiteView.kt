package id.ac.unimal.unimalone.feature

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MetricHeroCard
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.design.ToolAccentDomain
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.MetaStudyInput
import id.ac.unimal.unimalone.tools.QuantitativeSuiteEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerAndMetaSuiteView(
    fieldColors: TextFieldColors,
    onResultSummaryChanged: (String) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val accent = ToolAccentDomain.QUANTITATIVE.accentColor()
    val semantic = LocalSemanticColors.current
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Power & MDE", "Effect Size", "Koreksi p / CI", "Uji Lanjutan", "Meta-Analisis")
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("power_meta_suite_view"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pm_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    MinimalFilterPill(label = label, selected = tab == idx, onClick = { tab = idx })
                }
            }
        }

        when (tab) {
            0 -> item(key = "pm_power") {
                var dText by remember { mutableStateOf("0.50") }
                var alphaText by remember { mutableStateOf("0.05") }
                var powerText by remember { mutableStateOf("0.80") }
                var nTotalText by remember { mutableStateOf("128") }

                val d = dText.toDoubleOrNull() ?: 0.5
                val alpha = alphaText.toDoubleOrNull() ?: 0.05
                val pwr = powerText.toDoubleOrNull() ?: 0.80
                val nTot = nTotalText.toIntOrNull() ?: 128

                val apriori = remember(d, alpha, pwr) { QuantitativeSuiteEngine.powerTwoGroupTTest(d, alpha, pwr) }
                val postHoc = remember(nTot, d, alpha) { QuantitativeSuiteEngine.powerPostHocTwoGroup(nTot, d, alpha) }
                val sens = remember(nTot, alpha, pwr) { QuantitativeSuiteEngine.sensitivityMdeTwoGroup(nTot, alpha, pwr) }
                onResultSummaryChanged("A priori N=${apriori.sampleSizeN}; Post-hoc power=${QuantitativeSuiteEngine.fmt(postHoc.power)}; MDE d=${QuantitativeSuiteEngine.fmt(sens.effectSize)}")

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = dText, onValueChange = { dText = it }, label = { Text("Effect d") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        TextField(value = alphaText, onValueChange = { alphaText = it }, label = { Text("α") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = powerText, onValueChange = { powerText = it }, label = { Text("Power") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        TextField(value = nTotalText, onValueChange = { nTotalText = it }, label = { Text("N total (post-hoc)") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                    MetricHeroCard("A Priori Total N", "${apriori.sampleSizeN}", apriori.note, accent, assumptionOk = true)
                    MetricHeroCard("Post-Hoc Power", QuantitativeSuiteEngine.fmt(postHoc.power), postHoc.note, accent, assumptionOk = postHoc.power >= 0.80)
                    MetricHeroCard("Sensitivity MDE (d)", QuantitativeSuiteEngine.fmt(sens.effectSize), sens.note, accent)
                }
            }

            1 -> item(key = "pm_es") {
                var dInput by remember { mutableStateOf("0.50") }
                var nInput by remember { mutableStateOf("60") }
                val conv = remember(dInput, nInput) {
                    QuantitativeSuiteEngine.convertFromCohensD(dInput.toDoubleOrNull() ?: 0.5, nInput.toIntOrNull() ?: 60)
                }
                onResultSummaryChanged("d=${QuantitativeSuiteEngine.fmt(conv.cohensD)}, g=${QuantitativeSuiteEngine.fmt(conv.hedgesG)}, r=${QuantitativeSuiteEngine.fmt(conv.pearsonR)}, OR=${QuantitativeSuiteEngine.fmt(conv.oddsRatio)}")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = dInput, onValueChange = { dInput = it }, label = { Text("Cohen's d") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        TextField(value = nInput, onValueChange = { nInput = it }, label = { Text("Total N") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Hedges' g = ${QuantitativeSuiteEngine.fmt(conv.hedgesG)}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                            Text("Pearson r = ${QuantitativeSuiteEngine.fmt(conv.pearsonR)} · R² = ${QuantitativeSuiteEngine.fmt(conv.rSquared)}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                            Text("Odds Ratio = ${QuantitativeSuiteEngine.fmt(conv.oddsRatio)} · log(OR) = ${QuantitativeSuiteEngine.fmt(conv.logOddsRatio)}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                            Text("CLES = ${QuantitativeSuiteEngine.fmt(conv.cles)} · NNT = ${QuantitativeSuiteEngine.fmt(conv.nnt)}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                        }
                    }
                }
            }

            2 -> item(key = "pm_mtc") {
                var pListText by remember { mutableStateOf("0.005, 0.02, 0.04, 0.12") }
                var succText by remember { mutableStateOf("28") }
                var totText by remember { mutableStateOf("50") }
                val ps = pListText.split(',', ' ', ';').mapNotNull { it.trim().toDoubleOrNull() }
                val rows = remember(ps) { QuantitativeSuiteEngine.correctMultipleTesting(ps) }
                val ci = remember(succText, totText) {
                    QuantitativeSuiteEngine.proportionCi(succText.toIntOrNull() ?: 0, totText.toIntOrNull() ?: 0)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(value = pListText, onValueChange = { pListText = it }, label = { Text("Daftar p-value (pisah koma)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    rows.forEach { r ->
                        Text("#${r.index}: p=${QuantitativeSuiteEngine.fmt(r.rawP)} | Bonf=${QuantitativeSuiteEngine.fmt(r.bonferroniP)} | Holm=${QuantitativeSuiteEngine.fmt(r.holmP)} | BH q=${QuantitativeSuiteEngine.fmt(r.bhFdrQ)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = succText, onValueChange = { succText = it }, label = { Text("Sukses (k)") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        TextField(value = totText, onValueChange = { totText = it }, label = { Text("Total (n)") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                    ci?.let {
                        MetricHeroCard(
                            "Proporsi & Wilson 95% CI",
                            QuantitativeSuiteEngine.fmt(it.proportion),
                            "Wilson [${QuantitativeSuiteEngine.fmt(it.wilsonLower)}, ${QuantitativeSuiteEngine.fmt(it.wilsonUpper)}] · CP [${QuantitativeSuiteEngine.fmt(it.clopperLower)}, ${QuantitativeSuiteEngine.fmt(it.clopperUpper)}]",
                            accent
                        )
                    }
                }
            }

            3 -> item(key = "pm_ext") {
                var fisherText by remember { mutableStateOf("18,2,5,15") }
                var trendText by remember { mutableStateOf("10, 12, 13, 16, 18, 21") }
                val fNums = fisherText.split(',').mapNotNull { it.trim().toIntOrNull() }
                val fisherP = if (fNums.size == 4) QuantitativeSuiteEngine.fisherExact2x2(fNums[0], fNums[1], fNums[2], fNums[3]) else null
                val mcnemar = if (fNums.size == 4) QuantitativeSuiteEngine.mcnemarTest(fNums[1], fNums[2]) else null
                val mk = QuantitativeSuiteEngine.mannKendallTrend(trendText.split(',').mapNotNull { it.trim().toDoubleOrNull() })

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(value = fisherText, onValueChange = { fisherText = it }, label = { Text("Tabel 2×2 a,b,c,d (Fisher & McNemar)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    fisherP?.let { Text("Fisher's Exact p (2-tailed) = ${QuantitativeSuiteEngine.fmt(it)}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)) }
                    mcnemar?.let { Text("McNemar: χ²=${QuantitativeSuiteEngine.fmt(it.primaryStatValue)}, p=${QuantitativeSuiteEngine.fmt(it.pValue ?: 1.0)}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)) }
                    TextField(value = trendText, onValueChange = { trendText = it }, label = { Text("Deret waktu Mann-Kendall (pisah koma)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    mk?.let {
                        MetricHeroCard("Mann-Kendall & Sen's Slope", it.trend, "τ=${QuantitativeSuiteEngine.fmt(it.tau)} · z=${QuantitativeSuiteEngine.fmt(it.z)} · p=${QuantitativeSuiteEngine.fmt(it.pValue)} · slope=${QuantitativeSuiteEngine.fmt(it.sensSlope)}", accent, assumptionOk = it.pValue < 0.05)
                    }
                }
            }

            4 -> item(key = "pm_meta") {
                var rawStudies by remember {
                    mutableStateOf("Studi A, 0.45, 0.15\nStudi B, 0.62, 0.18\nStudi C, 0.28, 0.20\nStudi D, 0.51, 0.12")
                }
                val parsed = remember(rawStudies) {
                    rawStudies.lineSequence().mapNotNull { line ->
                        val p = line.split(',')
                        if (p.size >= 3) {
                            val eff = p[1].trim().toDoubleOrNull()
                            val se = p[2].trim().toDoubleOrNull()
                            if (eff != null && se != null && se > 0) MetaStudyInput(p[0].trim(), eff, se) else null
                        } else null
                    }.toList()
                }
                val res = remember(parsed) { QuantitativeSuiteEngine.runMetaAnalysis(parsed) }
                if (res != null) {
                    onResultSummaryChanged("Meta k=${res.k}, Random DL=${QuantitativeSuiteEngine.fmt(res.randomEffect)}, I²=${QuantitativeSuiteEngine.fmt(res.iSquaredPct)}%")
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Format tiap baris: Nama Studi, Efek (MD/SMD/logOR), Standard Error", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = rawStudies, onValueChange = { rawStudies = it }, minLines = 4, maxLines = 8, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    res?.let { r ->
                        MetricHeroCard(
                            "Random Effects (DerSimonian-Laird)",
                            QuantitativeSuiteEngine.fmt(r.randomEffect),
                            "95% CI [${QuantitativeSuiteEngine.fmt(r.randomCiLow)}, ${QuantitativeSuiteEngine.fmt(r.randomCiHigh)}] · I²=${QuantitativeSuiteEngine.fmt(r.iSquaredPct)}% · τ²=${QuantitativeSuiteEngine.fmt(r.tauSquared)}",
                            accent,
                            assumptionOk = r.iSquaredPct < 50.0
                        )
                        Button(
                            onClick = { exportScene = QuantitativeSuiteEngine.buildForestPlotScene(r) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pratinjau & Ekspor Forest Plot (SVG/PDF/PNG)")
                        }
                    }
                }
            }
        }
    }

    exportScene?.let { scene ->
        PublicationExportDialog(
            scene = scene,
            defaultFileBase = "forest_plot_meta",
            onDismiss = { exportScene = null },
            onShowMessage = onShowMessage
        )
    }
}
