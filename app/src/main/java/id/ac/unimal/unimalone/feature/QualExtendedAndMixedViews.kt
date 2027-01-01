/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * UI untuk fitur kualitatif lanjutan L1–L8 (saturasi, reliabilitas multi-koder, codebook) dan suite mixed methods biar penelitian kualitatif gak kalah lengkap.
 */

import android.content.Intent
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import id.ac.unimal.unimalone.design.ConfirmationDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MetricHeroCard
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.design.ToolAccentDomain
import id.ac.unimal.unimalone.tools.CodebookEntry
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.JointDisplayRow
import id.ac.unimal.unimalone.tools.MixedMethodsDesign
import id.ac.unimal.unimalone.tools.QualMixedExtensions
import id.ac.unimal.unimalone.tools.QualMixedMethodsEngine
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QualitativeL1ToL8View(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val accent = ToolAccentDomain.QUALITATIVE.accentColor()
    val semantic = LocalSemanticColors.current
    val toolsVm = LocalResearchToolsViewModel.current
    var pendingDeleteCode by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val savedCodes = toolsVm?.qualCodes?.collectAsStateWithLifecycle()?.value.orEmpty()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Saturasi (L1)", "Fleiss/Kripp (L2)", "Trust & Braun (L3–L4)", "Framework/Triang (L5–L6)", "Anonim (L7)", "Codebook (L8)")
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    var liveQualOut by rememberSaveable { mutableStateOf("") }
    var isSampleActive by rememberSaveable { mutableStateOf(false) }
    var satInputRaw by rememberSaveable { mutableStateOf("6, 4, 3, 2, 1, 0, 0, 1, 0") }

    RegisterSampleHandler(
        toolId = "QUAL_L1_L8",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val satCounts = SampleAssetsLoader.parseQualSaturationCsv(SampleAssetsLoader.readAsset(context, "qual_saturation_8.csv"))
            satInputRaw = satCounts.joinToString(", ")
            val coders = SampleAssetsLoader.parseQualCodersCsv(SampleAssetsLoader.readAsset(context, "qual_coders_3.csv"))
            val codebook = SampleAssetsLoader.parseQualCodebook(SampleAssetsLoader.readAsset(context, "qual_codebook_demo.json"))
            liveQualOut = "[Data Contoh] Saturasi 8 wawancara=${satCounts}; 3 coder × ${coders.size} segmen; Codebook=${codebook.size} entri sintetis."
            isSampleActive = true
        },
        onClearSample = {
            satInputRaw = ""
            liveQualOut = ""
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "QUAL_L1_L8",
            toolTitle = "Saturasi & Reliabilitas",
            category = "Kualitatif, Wawancara & SLR",
            structuredInputs = "Sub-tab=${tabs[tab]}, Kode tersimpan=${savedCodes.size}",
            computedOutputs = liveQualOut,
            isSampleData = isSampleActive
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("qual_l1_l8_view"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ql_tabs") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { idx, l -> MinimalFilterPill(l, tab == idx, { tab = idx }) }
            }
        }

        when (tab) {
            0 -> item(key = "ql_sat") {
                val raw = satInputRaw
                var baseStr by rememberSaveable { mutableStateOf("4") }
                var runStr by rememberSaveable { mutableStateOf("2") }
                val nums = raw.split(',', ' ').mapNotNull { it.trim().toIntOrNull() }
                val sat = remember(nums, baseStr, runStr) {
                    QualMixedMethodsEngine.computeSaturation(nums, baseStr.toIntOrNull() ?: 4, runStr.toIntOrNull() ?: 2)
                }
                liveQualOut = sat?.let { "Saturasi: base=${it.baseUniqueThemes}, total=${it.cumulativeThemes.lastOrNull() ?: 0}, idx=${it.saturationReachedAtIndex?.plus(1) ?: "belum"}" }.orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(value = raw, onValueChange = { satInputRaw = it }, label = { Text("Tema unik baru per wawancara (pisah koma)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = baseStr, onValueChange = { baseStr = it }, label = { Text("Base Size") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), isError = baseStr.isNotBlank() && baseStr.toIntOrNull() == null, supportingText = { if (baseStr.isNotBlank() && baseStr.toIntOrNull() == null) Text(stringResource(R.string.field_must_be_integer)) }, colors = fieldColors, modifier = Modifier.weight(1f))
                        TextField(value = runStr, onValueChange = { runStr = it }, label = { Text("Run Length") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), isError = runStr.isNotBlank() && runStr.toIntOrNull() == null, supportingText = { if (runStr.isNotBlank() && runStr.toIntOrNull() == null) Text(stringResource(R.string.field_must_be_integer)) }, colors = fieldColors, modifier = Modifier.weight(1f))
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
                var matrixText by rememberSaveable { mutableStateOf("A,A,A\nB,B,B\nA,B,A\nC,C,C\nB,B,") }
                var ordText by rememberSaveable { mutableStateOf("1,1,2\n2,2,2\n3,4,4\n5,5,4") }
                val rows = remember(matrixText) {
                    matrixText.lineSequence().filter { it.isNotBlank() }.map { line ->
                        line.split(',').map { it.trim().ifBlank { null } }
                    }.toList()
                }
                val rel = remember(rows) { QualMixedMethodsEngine.computeMultiCoderReliability(rows) }
                val ordRows = remember(ordText) {
                    ordText.lineSequence().filter { it.isNotBlank() }.map { line ->
                        line.split(',').map { it.trim().toDoubleOrNull() }
                    }.toList()
                }
                val ordAlpha = remember(ordRows) { QualMixedExtensions.computeOrdinalKrippendorffAlpha(ordRows) }
                liveQualOut = "Nominal α=${rel?.let { QualMixedMethodsEngine.fmt(it.krippendorffAlpha) } ?: "-"}, Fleiss κ=${rel?.let { QualMixedMethodsEngine.fmt(it.fleissKappa) } ?: "-"}, Ordinal α=${ordAlpha?.let(QualMixedMethodsEngine::fmt) ?: "-"}"

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tiap baris = 1 unit teks; kolom = label koder (pisah koma; kosong = missing).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = matrixText, onValueChange = { matrixText = it }, minLines = 4, label = { Text("Matriks Nominal (Fleiss' κ & Kripp α)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    rel?.let { r ->
                        MetricHeroCard(
                            "Krippendorff's α (Nominal)",
                            QualMixedMethodsEngine.fmt(r.krippendorffAlpha),
                            "Fleiss' κ = ${QualMixedMethodsEngine.fmt(r.fleissKappa)} · % Agree = ${QualMixedMethodsEngine.fmt(r.percentAgreement)}% · ${r.interpretation}",
                            accent,
                            assumptionOk = r.krippendorffAlpha >= 0.667
                        )
                    }
                    HorizontalDivider(color = semantic.hairline)
                    TextField(value = ordText, onValueChange = { ordText = it }, minLines = 3, label = { Text("Matriks Ordinal (skala angka, mis. 1–5)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    ordAlpha?.let { oa ->
                        MetricHeroCard(
                            "Krippendorff's α (Ordinal)",
                            QualMixedMethodsEngine.fmt(oa),
                            "Jarak kuadrat mid-rank kumulatif (Krippendorff, 2011).",
                            accent,
                            assumptionOk = oa >= 0.667
                        )
                    }
                }
            }

            2 -> {
                liveQualOut = "Checklist Trustworthiness (Lincoln & Guba) & 6 Fase Braun-Clarke aktif."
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

            3 -> item(key = "ql_l5_l6") {
                FrameworkAndTriangulationSection(
                    fieldColors = fieldColors,
                    onExportScene = { exportScene = it },
                    onSummaryChanged = { liveQualOut = it },
                    onShowMessage = onShowMessage
                )
            }

            4 -> item(key = "ql_l7") {
                ParticipantAnonymizerSection(
                    fieldColors = fieldColors,
                    onSummaryChanged = { liveQualOut = it },
                    onShowMessage = onShowMessage
                )
            }

            else -> item(key = "ql_cb") {
                var codeName by rememberSaveable { mutableStateOf("") }
                var definition by rememberSaveable { mutableStateOf("") }
                var inclusion by rememberSaveable { mutableStateOf("") }
                var example by rememberSaveable { mutableStateOf("") }
                var theme by rememberSaveable { mutableStateOf("") }
                val entries = remember(savedCodes) {
                    savedCodes.map { CodebookEntry(it.codeName, it.definition, it.inclusionRule, it.example) }
                }
                val issues = remember(entries) { QualMixedMethodsEngine.validateCodebook(entries) }
                liveQualOut = "L8 Codebook: ${savedCodes.size} kode tersimpan, ${issues.size} isu validasi."

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Codebook Tersimpan Lokal (Room v3)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    TextField(value = codeName, onValueChange = { codeName = it }, label = { Text("Nama Kode") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().testTag("qual_l8_code_input"))
                    TextField(value = definition, onValueChange = { definition = it }, label = { Text("Definisi") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = inclusion, onValueChange = { inclusion = it }, label = { Text("Aturan inklusi/eksklusi") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = theme, onValueChange = { theme = it }, label = { Text("Tema") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        TextField(value = example, onValueChange = { example = it }, label = { Text("Contoh") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            if (codeName.isNotBlank()) {
                                toolsVm?.saveQualCode(codeName = codeName, definition = definition, inclusionRule = inclusion, example = example, theme = theme)
                                codeName = ""; definition = ""; inclusion = ""; example = ""; theme = ""
                                onShowMessage("Kode disimpan ke codebook lokal.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("qual_l8_save_code_button")
                    ) { Text("Simpan Kode") }

                    if (entries.isEmpty()) Text("Belum ada kode tersimpan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else if (issues.isEmpty()) Text("Codebook lengkap tanpa duplikat.", style = MaterialTheme.typography.bodySmall, color = semantic.success)
                    else issues.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }

                    savedCodes.forEach { c ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${c.codeName}${if (c.theme.isNotBlank()) " · [${c.theme}]" else ""}", style = MaterialTheme.typography.labelLarge)
                                    Text(c.definition.ifBlank { "Belum ada definisi" }, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { pendingDeleteCode = c.id to c.codeName }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Hapus kode ${c.codeName}")
                                }
                                pendingDeleteCode?.let { pending ->
                                    ConfirmationDialog(
                                        title = stringResource(R.string.confirm_delete_title),
                                        body = stringResource(R.string.confirm_delete_named_body, pending.second),
                                        confirmLabel = stringResource(R.string.action_delete),
                                        dismissLabel = stringResource(R.string.action_cancel),
                                        onConfirm = { pendingDeleteCode = null; toolsVm?.deleteQualCode(pending.first) },
                                        onDismiss = { pendingDeleteCode = null },
                                        isDestructive = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    exportScene?.let { sc ->
        PublicationExportDialog(sc, "visual_kualitatif", { exportScene = null }, onShowMessage)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MixedMethodsSuiteView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = ToolAccentDomain.MIXED_METHODS.accentColor()
    val semantic = LocalSemanticColors.current
    val toolsVm = LocalResearchToolsViewModel.current
    var pendingDeleteJoint by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val savedJointEntities = toolsVm?.jointDisplayRows?.collectAsStateWithLifecycle()?.value.orEmpty()
    val savedJointRows = remember(savedJointEntities) {
        savedJointEntities.map { JointDisplayRow(it.construct, it.quantResult, it.qualQuote, it.metaInference, it.status) }
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Desain (M1)", "Joint Display (M2)", "Transform (M3)", "Outlier (M4)", "MMAT (M5)", "Kisi & Narasi (M6–M7)")
    var selectedDesign by remember { mutableStateOf(MixedMethodsDesign.EXPLANATORY_SEQ) }
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    val mmatChecks = remember { mutableStateMapOf<String, Boolean>() }
    var liveMmOut by rememberSaveable { mutableStateOf("") }

    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "MIXED_METHODS",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val demo = SampleAssetsLoader.parseMixedDemo(SampleAssetsLoader.readAsset(context, "mixed_methods_demo.json"))
            selectedDesign = demo.design
            mmatChecks.clear()
            demo.mmatStudies.firstOrNull()?.second?.forEachIndexed { idx, ans ->
                mmatChecks["5.${idx + 1}"] = ans == "YES"
            }
            liveMmOut = "[Data Contoh] Desain=${demo.design.label}; Joint Display=${demo.jointDisplay.size} konstruk (${demo.jointDisplay.joinToString { "${it.construct}:${it.status}" }}); MMAT=${demo.mmatStudies.size} studi."
            isSampleActive = true
        },
        onClearSample = {
            mmatChecks.clear()
            liveMmOut = ""
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "MIXED_METHODS",
            toolTitle = "Mixed Methods Suite",
            category = "Mixed Methods (Integrasi)",
            structuredInputs = "Sub-tab=${tabs[tab]}, Desain=${selectedDesign.label}, Baris M2=${savedJointRows.size}, MMAT=${mmatChecks.values.count { it }}",
            computedOutputs = liveMmOut.ifBlank { "Desain aktif: ${selectedDesign.label}" },
            isSampleData = isSampleActive
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mixed_methods_view"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mm_tabs") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { idx, l -> MinimalFilterPill(l, tab == idx, { tab = idx }) }
            }
        }

        when (tab) {
            0 -> item(key = "mm_m1") {
                liveMmOut = "Desain prosedural aktif: ${selectedDesign.label} (${selectedDesign.notation})."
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
                var construct by rememberSaveable { mutableStateOf("") }
                var quant by rememberSaveable { mutableStateOf("") }
                var qual by rememberSaveable { mutableStateOf("") }
                var meta by rememberSaveable { mutableStateOf("") }
                var status by rememberSaveable { mutableStateOf("Konvergen") }
                liveMmOut = "Joint Display tersimpan: ${savedJointRows.size} baris."

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = construct, onValueChange = { construct = it }, label = { Text("Konstruk / Tema") }, colors = fieldColors, modifier = Modifier.fillMaxWidth().testTag("mm_m2_construct_input"))
                    TextField(value = quant, onValueChange = { quant = it }, label = { Text("Temuan Kuantitatif (QUAN)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = qual, onValueChange = { qual = it }, label = { Text("Kutipan Kualitatif (QUAL)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = meta, onValueChange = { meta = it }, label = { Text("Meta-Inference") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Konvergen", "Ekspansi", "Divergen").forEach { st ->
                            MinimalFilterPill(st, status == st, { status = st })
                        }
                    }
                    Button(
                        onClick = {
                            if (construct.isNotBlank()) {
                                toolsVm?.saveJointDisplayRow(construct = construct, quantResult = quant, qualQuote = qual, metaInference = meta, status = status, sortOrder = savedJointRows.size)
                                construct = ""; quant = ""; qual = ""; meta = ""
                                onShowMessage("Baris Joint Display disimpan ke Room.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mm_m2_save_button")
                    ) { Text("Tambah ke Joint Display Matrix") }

                    if (savedJointRows.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { exportScene = QualMixedExtensions.buildJointDisplayScene(savedJointRows) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("SVG/PDF", maxLines = 1) }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                                            File(dir, "joint_display.html").apply { writeText(QualMixedExtensions.exportJointDisplayHtml(savedJointRows), Charsets.UTF_8) }
                                        }
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                            type = "text/html"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }, "Ekspor Joint Display HTML"))
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("HTML", maxLines = 1) }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                                            File(dir, "joint_display.xlsx").apply { outputStream().use { QualMixedExtensions.exportJointDisplayXlsx(savedJointRows, it) } }
                                        }
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                            putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }, "Ekspor Joint Display XLSX"))
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("XLSX", maxLines = 1) }
                        }
                    }

                    savedJointEntities.forEach { r ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${r.construct} · [${r.status}]", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
                                    Text("QUAN: ${r.quantResult}", style = MaterialTheme.typography.bodySmall)
                                    Text("QUAL: ${r.qualQuote}", style = MaterialTheme.typography.bodySmall)
                                    Text("Meta: ${r.metaInference}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                                }
                                IconButton(onClick = { pendingDeleteJoint = r.id to r.construct }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Hapus baris ${r.construct}")
                                }
                                pendingDeleteJoint?.let { pending ->
                                    ConfirmationDialog(
                                        title = stringResource(R.string.confirm_delete_title),
                                        body = stringResource(R.string.confirm_delete_named_body, pending.second),
                                        confirmLabel = stringResource(R.string.action_delete),
                                        dismissLabel = stringResource(R.string.action_cancel),
                                        onConfirm = { pendingDeleteJoint = null; toolsVm?.deleteJointDisplayRow(pending.first) },
                                        onDismiss = { pendingDeleteJoint = null },
                                        isDestructive = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> item(key = "mm_m3") {
                var tagsText by rememberSaveable { mutableStateOf("biaya, akses, layanan\nbiaya, kecepatan\nlayanan, biaya") }
                var scoresText by rememberSaveable { mutableStateOf("2.1, 3.2, 4.5, 1.8, 3.9") }
                val freq = remember(tagsText) { QualMixedMethodsEngine.quantitizeThemes(tagsText.lines()) }
                val numVals = remember(scoresText) { scoresText.split(',', ' ').mapNotNull { it.trim().toDoubleOrNull() } }
                val qualitizing = remember(numVals) { QualMixedExtensions.qualitizeNumericScores(emptyList(), numVals) }
                liveMmOut = "Quantitizing: ${freq.size} tema; Qualitizing: ${numVals.size} skor."

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quantitizing: masukkan kode tema per responden (1 baris per informan, pisah koma).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = tagsText, onValueChange = { tagsText = it }, minLines = 3, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    freq.forEach { (k, v) -> Text("$k : $v kemunculan", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)) }
                    HorizontalDivider(color = semantic.hairline)
                    Text("Qualitizing: ubah skor numerik menjadi tipologi (Rendah / Sedang / Tinggi).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = scoresText, onValueChange = { scoresText = it }, singleLine = true, isError = scoresText.isNotBlank() && scoresText.split(',', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }, supportingText = { if (scoresText.isNotBlank() && scoresText.split(',', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }) Text(stringResource(R.string.field_must_be_number)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    qualitizing.forEach { (bucket, items) ->
                        Text("$bucket: ${items.joinToString(", ").ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            3 -> item(key = "mm_m4") {
                var numsText by rememberSaveable { mutableStateOf("10, 12, 11, 13, 35, 12, 2, 11") }
                val vals = numsText.split(',', ' ').mapNotNull { it.trim().toDoubleOrNull() }
                val extremes = remember(vals) { QualMixedMethodsEngine.selectExtremeCases(vals, 3) }
                liveMmOut = "Kasus ekstrem terdeteksi: ${extremes.joinToString { "#${it.first + 1}(z=${QualMixedMethodsEngine.fmt(it.second)})" }}"
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = numsText, onValueChange = { numsText = it }, label = { Text("Skor kuantitatif responden (pisah koma)") }, isError = numsText.isNotBlank() && numsText.split(',', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }, supportingText = { if (numsText.isNotBlank() && numsText.split(',', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }) Text(stringResource(R.string.field_must_be_number)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    extremes.forEach { (idx, z) ->
                        Text("Kasus #${idx + 1}: nilai=${vals[idx]} · z-score=${QualMixedMethodsEngine.fmt(z)}", style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                    }
                }
            }

            4 -> {
                val done = QualMixedMethodsEngine.mmatMixedCriteria.count { mmatChecks[it.id] == true }
                liveMmOut = "MMAT 2018 terpenuhi: $done / ${QualMixedMethodsEngine.mmatMixedCriteria.size}."
                item(key = "mm_m5_hdr") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricHeroCard("Skor MMAT 2018", "$done / ${QualMixedMethodsEngine.mmatMixedCriteria.size}", "Kriteria terpenuhi untuk studi mixed methods.", accent, assumptionOk = done >= 4)
                        Button(
                            onClick = { exportScene = QualMixedExtensions.buildMmatTrafficLightScene(mmatChecks) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mm_m5_export_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor Traffic-Light MMAT (SVG/PDF/PNG)")
                        }
                    }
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

            else -> item(key = "mm_m6_m7") {
                liveMmOut = "Kisi-kisi M6 & Narasi Integrasi M7 (${savedJointRows.size} baris Joint Display)."
                AlignmentAndNarrativeSection(selectedDesign, savedJointRows, fieldColors, onShowMessage)
            }
        }
    }

    exportScene?.let { sc ->
        PublicationExportDialog(sc, "mixed_methods_export", { exportScene = null }, onShowMessage)
    }
}
