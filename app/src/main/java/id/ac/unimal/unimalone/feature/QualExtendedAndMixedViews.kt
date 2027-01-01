/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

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
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.snapshots.SnapshotStateMap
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
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import androidx.compose.ui.focus.FocusRequester

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QualitativeL1ToL8View(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val qualitativeL1ToL8ViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val accent = ToolAccentDomain.QUALITATIVE.accentColor()
    val semantic = LocalSemanticColors.current
    val toolsVm = LocalResearchToolsViewModel.current
    var pendingDeleteCode by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val savedCodes = toolsVm?.qualCodes?.collectAsStateWithLifecycle()?.value.orEmpty()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabResIds = listOf(R.string.qlx_tab_saturation, R.string.qlx_tab_reliability, R.string.qlx_tab_trust_braun, R.string.qlx_tab_framework_triang, R.string.qlx_tab_anonym, R.string.qlx_tab_codebook)
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    var liveQualOut by rememberSaveable { mutableStateOf("") }
    var isSampleActive by rememberSaveable { mutableStateOf(false) }
    var satInputRaw by rememberSaveable { mutableStateOf("6, 4, 3, 2, 1, 0, 0, 1, 0") }
    val codeSavedMsg = stringResource(R.string.qlx_code_saved_msg)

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
            structuredInputs = "Sub-tab=${stringResource(tabResIds[tab])}, Kode tersimpan=${savedCodes.size}",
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
                tabResIds.forEachIndexed { idx, resId -> MinimalFilterPill(stringResource(resId), tab == idx, { tab = idx }) }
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
                    TextField(value = raw, onValueChange = { satInputRaw = it }, label = { Text(stringResource(R.string.qlx_saturation_input_label)) }, singleLine = true, isError = raw.isNotBlank() && raw.split(',', ' ').any { it.isNotBlank() && it.trim().toIntOrNull() == null }, supportingText = { if (raw.isNotBlank() && raw.split(',', ' ').any { it.isNotBlank() && it.trim().toIntOrNull() == null }) Text(stringResource(R.string.field_must_be_integer)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().autoFocusFieldOnShow(qualitativeL1ToL8ViewFirstFieldFocus))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = baseStr, onValueChange = { baseStr = it }, label = { Text(stringResource(R.string.qlx_base_size)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), isError = baseStr.isNotBlank() && baseStr.toIntOrNull() == null, supportingText = { if (baseStr.isNotBlank() && baseStr.toIntOrNull() == null) Text(stringResource(R.string.field_must_be_integer)) }, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                        TextField(value = runStr, onValueChange = { runStr = it }, label = { Text(stringResource(R.string.qlx_run_length)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), isError = runStr.isNotBlank() && runStr.toIntOrNull() == null, supportingText = { if (runStr.isNotBlank() && runStr.toIntOrNull() == null) Text(stringResource(R.string.field_must_be_integer)) }, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                    }
                    sat?.let { s ->
                        val status = s.saturationReachedAtIndex?.let { stringResource(R.string.qlx_saturation_reached_format, it + 1) } ?: stringResource(R.string.qlx_saturation_not_reached)
                        MetricHeroCard(stringResource(R.string.qlx_saturation_status_title), status, stringResource(R.string.qlx_saturation_total_format, s.cumulativeThemes.lastOrNull() ?: 0, s.baseUniqueThemes), accent, assumptionOk = s.saturationReachedAtIndex != null)
                        Button(onClick = { exportScene = QualMixedMethodsEngine.buildSaturationScene(s) }, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.qlx_export_saturation_button))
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
                    Text(stringResource(R.string.qlx_reliability_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = matrixText, onValueChange = { matrixText = it }, minLines = 4, label = { Text(stringResource(R.string.qlx_nominal_matrix_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    rel?.let { r ->
                        MetricHeroCard(
                            stringResource(R.string.qlx_kripp_nominal_title),
                            QualMixedMethodsEngine.fmt(r.krippendorffAlpha),
                            stringResource(R.string.qlx_fleiss_subtitle_format, QualMixedMethodsEngine.fmt(r.fleissKappa), QualMixedMethodsEngine.fmt(r.percentAgreement), r.interpretation),
                            accent,
                            assumptionOk = r.krippendorffAlpha >= 0.667
                        )
                    }
                    HorizontalDivider(color = semantic.hairline)
                    TextField(value = ordText, onValueChange = { ordText = it }, minLines = 3, label = { Text(stringResource(R.string.qlx_ordinal_matrix_label)) }, isError = ordText.isNotBlank() && ordText.split(',', '\n', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }, supportingText = { if (ordText.isNotBlank() && ordText.split(',', '\n', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }) Text(stringResource(R.string.field_must_be_number)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    ordAlpha?.let { oa ->
                        MetricHeroCard(
                            stringResource(R.string.qlx_kripp_ordinal_title),
                            QualMixedMethodsEngine.fmt(oa),
                            stringResource(R.string.qlx_kripp_ordinal_note),
                            accent,
                            assumptionOk = oa >= 0.667
                        )
                    }
                }
            }

            2 -> {
                liveQualOut = "Checklist Trustworthiness (Lincoln & Guba) & 6 Fase Braun-Clarke aktif."
                item(key = "ql_trust_hdr") { Text(stringResource(R.string.qlx_trust_braun_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)) }
                items(QualMixedMethodsEngine.trustworthinessChecklist + QualMixedMethodsEngine.braunClarkePhases, key = { it.first }) { (k, v) ->
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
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
                    Text(stringResource(R.string.qlx_codebook_saved_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    TextField(value = codeName, onValueChange = { codeName = it }, label = { Text(stringResource(R.string.qlx_code_name_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().testTag("qual_l8_code_input").bringFieldIntoViewOnFocus())
                    TextField(value = definition, onValueChange = { definition = it }, label = { Text(stringResource(R.string.qlx_definition_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    TextField(value = inclusion, onValueChange = { inclusion = it }, label = { Text(stringResource(R.string.qlx_inclusion_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = theme, onValueChange = { theme = it }, label = { Text(stringResource(R.string.qlx_theme_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                        TextField(value = example, onValueChange = { example = it }, label = { Text(stringResource(R.string.qlx_example_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                    }
                    Button(
                        onClick = {
                            if (codeName.isNotBlank()) {
                                toolsVm?.saveQualCode(codeName = codeName, definition = definition, inclusionRule = inclusion, example = example, theme = theme)
                                codeName = ""; definition = ""; inclusion = ""; example = ""; theme = ""
                                onShowMessage(codeSavedMsg)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("qual_l8_save_code_button")
                    ) { Text(stringResource(R.string.qlx_save_code_button)) }

                    if (entries.isEmpty()) Text(stringResource(R.string.qlx_no_codes_saved), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else if (issues.isEmpty()) Text(stringResource(R.string.qlx_codebook_complete), style = MaterialTheme.typography.bodySmall, color = semantic.success)
                    else issues.forEach { Text(stringResource(R.string.qlx_issue_row, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }

                    savedCodes.forEach { c ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (c.theme.isNotBlank()) stringResource(R.string.qlx_code_with_theme_format, c.codeName, c.theme) else c.codeName, style = MaterialTheme.typography.labelLarge)
                                    Text(c.definition.ifBlank { stringResource(R.string.qlx_no_definition) }, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { pendingDeleteCode = c.id to c.codeName }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.qlx_delete_code_cd_format, c.codeName))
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
    val tabResIds = listOf(R.string.mmx_tab_design, R.string.mmx_tab_joint, R.string.mmx_tab_transform, R.string.mmx_tab_outlier, R.string.mmx_tab_mmat, R.string.mmx_tab_grid_narrative)
    var selectedDesignOrdinal by rememberSaveable { mutableIntStateOf(MixedMethodsDesign.EXPLANATORY_SEQ.ordinal) }
    val selectedDesign = MixedMethodsDesign.entries.getOrElse(selectedDesignOrdinal) { MixedMethodsDesign.EXPLANATORY_SEQ }
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    val mmatChecks = rememberSaveable(
        saver = mapSaver<SnapshotStateMap<String, Boolean>>(
            save = { state -> state.entries.associate { (k, v) -> k to v as Any? } },
            restore = { saved ->
                mutableStateMapOf<String, Boolean>().apply {
                    saved.forEach { (k, v) -> put(k, v as? Boolean ?: false) }
                }
            }
        )
    ) { mutableStateMapOf<String, Boolean>() }
    var liveMmOut by rememberSaveable { mutableStateOf("") }
    val jointSavedMsg = stringResource(R.string.mmx_joint_saved_msg)
    val exportJointHtmlTitle = stringResource(R.string.mmx_export_joint_html_chooser)
    val exportJointXlsxTitle = stringResource(R.string.mmx_export_joint_xlsx_chooser)

    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "MIXED_METHODS",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val demo = SampleAssetsLoader.parseMixedDemo(SampleAssetsLoader.readAsset(context, "mixed_methods_demo.json"))
            selectedDesignOrdinal = demo.design.ordinal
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
            structuredInputs = "Sub-tab=${stringResource(tabResIds[tab])}, Desain=${selectedDesign.label}, Baris M2=${savedJointRows.size}, MMAT=${mmatChecks.values.count { it }}",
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
                tabResIds.forEachIndexed { idx, resId -> MinimalFilterPill(stringResource(resId), tab == idx, { tab = idx }) }
            }
        }

        when (tab) {
            0 -> item(key = "mm_m1") {
                liveMmOut = "Desain prosedural aktif: ${selectedDesign.label} (${selectedDesign.notation})."
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MixedMethodsDesign.entries.forEach { d ->
                            MinimalFilterPill(d.label, selectedDesign == d, { selectedDesignOrdinal = d.ordinal })
                        }
                    }
                    MetricHeroCard(selectedDesign.label, selectedDesign.notation, selectedDesign.description, accent)
                    Button(
                        onClick = { exportScene = QualMixedMethodsEngine.buildMixedDesignScene(selectedDesign) },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.mmx_export_design_button))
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
                    TextField(value = construct, onValueChange = { construct = it }, label = { Text(stringResource(R.string.mmx_construct_theme_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().testTag("mm_m2_construct_input").bringFieldIntoViewOnFocus())
                    TextField(value = quant, onValueChange = { quant = it }, label = { Text(stringResource(R.string.mmx_quant_finding_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    TextField(value = qual, onValueChange = { qual = it }, label = { Text(stringResource(R.string.mmx_qual_quote_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    TextField(value = meta, onValueChange = { meta = it }, label = { Text(stringResource(R.string.mmx_meta_inference_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Konvergen" to R.string.mmx_status_convergent, "Ekspansi" to R.string.mmx_status_expansion, "Divergen" to R.string.mmx_status_divergent).forEach { (st, stRes) ->
                            MinimalFilterPill(stringResource(stRes), status == st, { status = st })
                        }
                    }
                    Button(
                        onClick = {
                            if (construct.isNotBlank()) {
                                toolsVm?.saveJointDisplayRow(construct = construct, quantResult = quant, qualQuote = qual, metaInference = meta, status = status, sortOrder = savedJointRows.size)
                                construct = ""; quant = ""; qual = ""; meta = ""
                                onShowMessage(jointSavedMsg)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mm_m2_save_button")
                    ) { Text(stringResource(R.string.mmx_add_joint_button)) }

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
                                        }, exportJointHtmlTitle))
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
                                        }, exportJointXlsxTitle))
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("XLSX", maxLines = 1) }
                        }
                    }

                    savedJointEntities.forEach { r ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = UnimalRadii.dense, border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${r.construct} · [${r.status}]", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
                                    Text("QUAN: ${r.quantResult}", style = MaterialTheme.typography.bodySmall)
                                    Text("QUAL: ${r.qualQuote}", style = MaterialTheme.typography.bodySmall)
                                    Text("Meta: ${r.metaInference}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                                }
                                IconButton(onClick = { pendingDeleteJoint = r.id to r.construct }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.mmx_delete_joint_cd_format, r.construct))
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
                    Text(stringResource(R.string.mmx_quantitizing_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = tagsText, onValueChange = { tagsText = it }, minLines = 3, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    freq.forEach { (k, v) -> Text(stringResource(R.string.mmx_theme_occurrences_format, k, v), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)) }
                    HorizontalDivider(color = semantic.hairline)
                    Text(stringResource(R.string.mmx_qualitizing_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextField(value = scoresText, onValueChange = { scoresText = it }, singleLine = true, isError = scoresText.isNotBlank() && scoresText.split(',', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }, supportingText = { if (scoresText.isNotBlank() && scoresText.split(',', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }) Text(stringResource(R.string.field_must_be_number)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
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
                    TextField(value = numsText, onValueChange = { numsText = it }, label = { Text(stringResource(R.string.mmx_scores_label)) }, isError = numsText.isNotBlank() && numsText.split(',', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }, supportingText = { if (numsText.isNotBlank() && numsText.split(',', ' ').any { it.isNotBlank() && it.trim().toDoubleOrNull() == null }) Text(stringResource(R.string.field_must_be_number)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    extremes.forEach { (idx, z) ->
                        Text(stringResource(R.string.mmx_extreme_case_format, idx + 1, vals[idx].toString(), QualMixedMethodsEngine.fmt(z)), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                    }
                }
            }

            4 -> {
                val done = QualMixedMethodsEngine.mmatMixedCriteria.count { mmatChecks[it.id] == true }
                liveMmOut = "MMAT 2018 terpenuhi: $done / ${QualMixedMethodsEngine.mmatMixedCriteria.size}."
                item(key = "mm_m5_hdr") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricHeroCard(stringResource(R.string.mmx_mmat_score_title), "$done / ${QualMixedMethodsEngine.mmatMixedCriteria.size}", stringResource(R.string.mmx_mmat_score_note), accent, assumptionOk = done >= 4)
                        Button(
                            onClick = { exportScene = QualMixedExtensions.buildMmatTrafficLightScene(mmatChecks) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mm_m5_export_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.mmx_export_mmat_button))
                        }
                    }
                }
                items(QualMixedMethodsEngine.mmatMixedCriteria, key = { it.id }) { c ->
                    val checked = mmatChecks[c.id] == true
                    Surface(onClick = { mmatChecks[c.id] = !checked }, color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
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
