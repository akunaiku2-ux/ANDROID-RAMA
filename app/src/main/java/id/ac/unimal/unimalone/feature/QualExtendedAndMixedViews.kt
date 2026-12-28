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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import id.ac.unimal.unimalone.tools.MixedMethodsDesign
import id.ac.unimal.unimalone.tools.QualMixedMethodsEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QualitativeL1ToL8View(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val accent = ToolAccentDomain.QUALITATIVE.accentColor()
    val semantic = LocalSemanticColors.current
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Saturasi (L1)", "Fleiss/Kripp (L2)", "Trust & Braun (L3–L4)", "Codebook (L8)")
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("qual_l1_l8_view"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ql_tabs") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { idx, l -> MinimalFilterPill(l, tab == idx, { tab = idx }) }
            }
        }

        when (tab) {
            0 -> item(key = "ql_sat") {
                var raw by remember { mutableStateOf("6, 4, 3, 2, 1, 0, 0, 1, 0") }
                var baseStr by remember { mutableStateOf("4") }
                var runStr by remember { mutableStateOf("2") }
                val nums = raw.split(',', ' ').mapNotNull { it.trim().toIntOrNull() }
                val sat = remember(nums, baseStr, runStr) {
                    QualMixedMethodsEngine.computeSaturation(nums, baseStr.toIntOrNull() ?: 4, runStr.toIntOrNull() ?: 2)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(value = raw, onValueChange = { raw = it }, label = { Text("Tema unik baru per wawancara (pisah koma)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = baseStr, onValueChange = { baseStr = it }, label = { Text("Base Size") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        TextField(value = runStr, onValueChange = { runStr = it }, label = { Text("Run Length") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                    sat?.let { s ->
                        val status = s.saturationReachedAtIndex?.let { "Tercapai pada wawancara #${it + 1}" } ?: "Belum mencapai ≤5%"
                        MetricHeroCard("Status Saturasi (Guest 2020)", status, "Total tema unik = ${s.cumulativeThemes.lastOrNull() ?: 0} · Base = ${s.baseUniqueThemes}", accent, assumptionOk = s.saturationReachedAtIndex != null)
                        Button(onClick = { exportScene = QualMixedMethodsEngine.buildSaturationScene(s) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor Kurva Saturasi (SVG/PDF/PNG)")
                        }
                    }
                }
            }

            1 -> item(key = "ql_rel") {
                var matrixText by remember { mutableStateOf("A,A,A\nB,B,B\nA,B,A\nC,C,C\nB,B,") }
                val rows = remember(matrixText) {
                    matrixText.lineSequence().filter { it.isNotBlank() }.map { line ->
                        line.split(',').map { it.trim().ifBlank { null } }
                    }.toList()
                }
                val rel = remember(rows) { QualMixedMethodsEngine.computeMultiCoderReliability(rows) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tiap baris = 1 unit teks; kolom = label koder (pisah koma; kosong = missing).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = matrixText, onValueChange = { matrixText = it }, minLines = 5, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    rel?.let { r ->
                        MetricHeroCard(
                            "Krippendorff's α (Nominal)",
                            QualMixedMethodsEngine.fmt(r.krippendorffAlpha),
                            "Fleiss' κ = ${QualMixedMethodsEngine.fmt(r.fleissKappa)} · % Agree = ${QualMixedMethodsEngine.fmt(r.percentAgreement)}% · ${r.interpretation}",
                            accent,
                            assumptionOk = r.krippendorffAlpha >= 0.667
                        )
                    }
                }
            }

            2 -> {
                item(key = "ql_trust_hdr") { Text("Trustworthiness (Lincoln & Guba) & 6 Fase Braun-Clarke", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)) }
                items(QualMixedMethodsEngine.trustworthinessChecklist + QualMixedMethodsEngine.braunClarkePhases, key = { it.first }) { (k, v) ->
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(k, style = MaterialTheme.typography.labelLarge, color = accent)
                            Text(v, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            else -> item(key = "ql_cb") {
                var cbText by remember { mutableStateOf("Kepercayaan|Keyakinan responden terhadap layanan|Mencakup testimoni langsung\nAksesibilitas||Sebutkan jarak/waktu tempuh\nKepercayaan|Duplikat uji|") }
                val entries = cbText.lineSequence().filter { it.isNotBlank() }.map {
                    val p = it.split('|')
                    id.ac.unimal.unimalone.tools.CodebookEntry(p.getOrElse(0) { "" }, p.getOrElse(1) { "" }, p.getOrElse(2) { "" }, p.getOrElse(3) { "" })
                }.toList()
                val issues = QualMixedMethodsEngine.validateCodebook(entries)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Format: Kode|Definisi|Aturan Inklusi|Contoh", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = cbText, onValueChange = { cbText = it }, minLines = 4, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    if (issues.isEmpty()) Text("Codebook lengkap tanpa duplikat.", style = MaterialTheme.typography.bodySmall, color = semantic.success)
                    else issues.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    exportScene?.let { sc ->
        PublicationExportDialog(sc, "saturasi_kualitatif", { exportScene = null }, onShowMessage)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MixedMethodsSuiteView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val accent = ToolAccentDomain.MIXED_METHODS.accentColor()
    val semantic = LocalSemanticColors.current
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Desain (M1)", "Joint Display (M2)", "Transform (M3)", "Outlier (M4)", "MMAT (M5)")
    var selectedDesign by remember { mutableStateOf(MixedMethodsDesign.EXPLANATORY_SEQ) }
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    val mmatChecks = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mixed_methods_view"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mm_tabs") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { idx, l -> MinimalFilterPill(l, tab == idx, { tab = idx }) }
            }
        }

        when (tab) {
            0 -> item(key = "mm_m1") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MixedMethodsDesign.entries.forEach { d ->
                            MinimalFilterPill(d.label, selectedDesign == d, { selectedDesign = d })
                        }
                    }
                    MetricHeroCard(selectedDesign.label, selectedDesign.notation, selectedDesign.description, accent)
                    Button(
                        onClick = { exportScene = QualMixedMethodsEngine.buildMixedDesignScene(selectedDesign) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor Diagram Prosedural (SVG/PDF/PNG)")
                    }
                }
            }

            1 -> item(key = "mm_m2") {
                var construct by remember { mutableStateOf("Kepatuhan Pengguna") }
                var quant by remember { mutableStateOf("Mean = 4.21 (SD = 0.65), β = 0.48, p < 0.001") }
                var qual by remember { mutableStateOf("\"Antarmuka jelas mempercepat input harian.\" (P03)") }
                var meta by remember { mutableStateOf("Konvergen — kemudahan pakai menjelaskan tingginya adopsi.") }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = construct, onValueChange = { construct = it }, label = { Text("Konstruk / Tema") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = quant, onValueChange = { quant = it }, label = { Text("Temuan Kuantitatif (QUAN)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = qual, onValueChange = { qual = it }, label = { Text("Kutipan Kualitatif (QUAL)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = meta, onValueChange = { meta = it }, label = { Text("Meta-Inference / Status Integrasi") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(construct, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
                            Text("QUAN: $quant", style = MaterialTheme.typography.bodySmall)
                            Text("QUAL: $qual", style = MaterialTheme.typography.bodySmall)
                            Text("Meta-Inference: $meta", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                        }
                    }
                }
            }

            2 -> item(key = "mm_m3") {
                var tagsText by remember { mutableStateOf("biaya, akses, layanan\nbiaya, kecepatan\nlayanan, biaya") }
                val freq = remember(tagsText) { QualMixedMethodsEngine.quantitizeThemes(tagsText.lines()) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quantitizing: masukkan kode tema per responden (1 baris per informan, pisah koma).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = tagsText, onValueChange = { tagsText = it }, minLines = 4, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    freq.forEach { (k, v) ->
                        Text("$k : $v kemunculan", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                    }
                }
            }

            3 -> item(key = "mm_m4") {
                var numsText by remember { mutableStateOf("10, 12, 11, 13, 35, 12, 2, 11") }
                val vals = numsText.split(',', ' ').mapNotNull { it.trim().toDoubleOrNull() }
                val extremes = remember(vals) { QualMixedMethodsEngine.selectExtremeCases(vals, 3) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = numsText, onValueChange = { numsText = it }, label = { Text("Skor kuantitatif responden (pisah koma)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    extremes.forEach { (idx, z) ->
                        Text("Kasus #${idx + 1}: nilai=${vals[idx]} · z-score=${QualMixedMethodsEngine.fmt(z)}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                    }
                }
            }

            else -> {
                val done = QualMixedMethodsEngine.mmatMixedCriteria.count { mmatChecks[it.id] == true }
                item(key = "mm_m5_hdr") {
                    MetricHeroCard("Skor MMAT 2018", "$done / ${QualMixedMethodsEngine.mmatMixedCriteria.size}", "Kriteria terpenuhi untuk studi mixed methods.", accent, assumptionOk = done >= 4)
                }
                items(QualMixedMethodsEngine.mmatMixedCriteria, key = { it.id }) { c ->
                    val checked = mmatChecks[c.id] == true
                    Surface(onClick = { mmatChecks[c.id] = !checked }, color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { mmatChecks[c.id] = it })
                            Text("${c.id} · ${c.label}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    exportScene?.let { sc ->
        PublicationExportDialog(sc, "mixed_methods_diagram", { exportScene = null }, onShowMessage)
    }
}
