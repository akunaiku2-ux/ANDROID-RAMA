/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Ekstensi rumus sampel lanjutan (stratified allocation, finite/infinite, dua proporsi) plus daftar teknik sampling biar metode Bab III makin solid.
 */

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.ai.MathDisplayBlock
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.ExtendedSampleFormula
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import id.ac.unimal.unimalone.tools.SamplingExtrasEngine
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow

@OptIn(ExperimentalLayoutApi::class)
class SamplingSuiteFormState {
    var subTab by mutableIntStateOf(0)
    var liveSamplingOutputs by mutableStateOf("")
    var liveSamplingInputs by mutableStateOf("")
    var isSampleActive by mutableStateOf(false)
    var selected by mutableStateOf(ExtendedSampleFormula.SLOVIN)
    var popText by mutableStateOf("1000")
    var errText by mutableStateOf("5")
    var confPct by mutableStateOf(95.0)
    var propText by mutableStateOf("0.5")
    var sigmaText by mutableStateOf("10")
    var predText by mutableStateOf("4")
    var isaacErr by mutableIntStateOf(5)
    var totalSampleText by mutableStateOf("286")
    val strata = mutableStateListOf("Teknik" to "450", "Ekonomi" to "320", "Hukum" to "230")
    var nPop by mutableStateOf("200")
    var nSamp by mutableStateOf("30")
    var seedText by mutableStateOf("42")
    var systematic by mutableStateOf(false)

    companion object {
        val Saver = listSaver<SamplingSuiteFormState, Any>(
            save = {
                listOf(
                    it.subTab, it.liveSamplingOutputs, it.liveSamplingInputs, it.isSampleActive,
                    it.selected.name, it.popText, it.errText, it.confPct, it.propText,
                    it.sigmaText, it.predText, it.isaacErr, it.totalSampleText,
                    it.strata.joinToString("\u0001") { (n, pop) -> "$n\u0002$pop" },
                    it.nPop, it.nSamp, it.seedText, it.systematic
                )
            },
            restore = { v ->
                SamplingSuiteFormState().apply {
                    subTab = v[0] as Int
                    liveSamplingOutputs = v[1] as String
                    liveSamplingInputs = v[2] as String
                    isSampleActive = v[3] as Boolean
                    selected = runCatching { ExtendedSampleFormula.valueOf(v[4] as String) }.getOrDefault(ExtendedSampleFormula.SLOVIN)
                    popText = v[5] as String
                    errText = v[6] as String
                    confPct = v[7] as Double
                    propText = v[8] as String
                    sigmaText = v[9] as String
                    predText = v[10] as String
                    isaacErr = v[11] as Int
                    totalSampleText = v[12] as String
                    strata.clear()
                    strata.addAll(
                        (v[13] as String).split("\u0001").mapNotNull { entry ->
                            val parts = entry.split("\u0002")
                            if (parts.size == 2) parts[0] to parts[1] else null
                        }
                    )
                    nPop = v[14] as String
                    nSamp = v[15] as String
                    seedText = v[16] as String
                    systematic = v[17] as Boolean
                }
            }
        )
    }
}

@Composable
fun SamplingEnhancedSuiteView(
    formState: SamplingSuiteFormState,
    sampleSizeFormState: SampleSizeFormState,
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val subTabResIds = listOf(R.string.ssx_tab_formula, R.string.ssx_tab_power, R.string.ssx_tab_stratified, R.string.ssx_tab_random, R.string.ssx_tab_encyclopedia)
    val stratumDefaultFormat = stringResource(R.string.ssx_stratum_numbered)
    val randomCsvClipLabel = stringResource(R.string.ssx_random_csv_clip)
    val csvCopiedMsg = stringResource(R.string.ssx_csv_copied_msg)

    RegisterSampleHandler(
        toolId = "SAMPLE_SIZE",
        isSampleActive = formState.isSampleActive,
        onLoadSample = {
            val presets = SampleAssetsLoader.parseSamplingPresets(SampleAssetsLoader.readAsset(context, "sample_presets.json"))
            val fin = presets.first()
            val finRes = SamplingExtrasEngine.computeExtended(
                formula = ExtendedSampleFormula.SLOVIN,
                populationN = fin.populationN.toDouble(),
                marginErrorPct = fin.marginErrorPct,
                confidencePct = fin.confidencePct,
                proportionP = fin.proportionP,
                sigma = 10.0,
                predictorsM = 4
            )
            formState.liveSamplingInputs = "Skenario contoh: ${presets.joinToString(" | ") { it.label }}"
            formState.liveSamplingOutputs = "${fin.label} → n=${finRes.roundedSample}; total ${presets.size} skenario siap diuji."
            formState.isSampleActive = true
        },
        onClearSample = {
            formState.liveSamplingInputs = ""
            formState.liveSamplingOutputs = ""
            formState.isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "SAMPLE_SIZE",
            toolTitle = "Ukuran Sampel",
            category = "Kuantitatif & Statistik",
            structuredInputs = formState.liveSamplingInputs.ifBlank { "Sub-tab=${stringResource(subTabResIds[formState.subTab])}" },
            computedOutputs = formState.liveSamplingOutputs,
            isSampleData = formState.isSampleActive
        )
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberSaveableScrollState())
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            subTabResIds.forEachIndexed { idx, resId ->
                MinimalFilterPill(label = stringResource(resId), selected = formState.subTab == idx, onClick = { formState.subTab = idx })
            }
        }

        when (formState.subTab) {
            1 -> SampleSizeToolView(formState = sampleSizeFormState, fieldColors = fieldColors, onShowMessage = onShowMessage)

            0 -> {

                val res = remember(formState.selected, formState.popText, formState.errText, formState.confPct, formState.propText, formState.sigmaText, formState.predText, formState.isaacErr) {
                    SamplingExtrasEngine.computeExtended(
                        formula = formState.selected,
                        populationN = formState.popText.toDoubleOrNull() ?: 1000.0,
                        marginErrorPct = formState.errText.toDoubleOrNull() ?: 5.0,
                        confidencePct = formState.confPct,
                        proportionP = formState.propText.toDoubleOrNull() ?: 0.5,
                        sigma = formState.sigmaText.toDoubleOrNull() ?: 10.0,
                        predictorsM = formState.predText.toIntOrNull() ?: 4,
                        isaacErrorPct = formState.isaacErr
                    )
                }
                formState.liveSamplingInputs = "Rumus=${formState.selected.label}, N=$formState.popText, e=$formState.errText%, CI=$formState.confPct%, p=$formState.propText, sigma=$formState.sigmaText"
                formState.liveSamplingOutputs = "n = ${res.roundedSample} (${res.formula.reference})"

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "formula_picker") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExtendedSampleFormula.entries.forEach { f ->
                                MinimalFilterPill(label = f.label, selected = formState.selected == f, onClick = { formState.selected = f })
                            }
                        }
                    }

                    item(key = "latex_card") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(stringResource(R.string.ssx_formula_title, formState.selected.label), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            MathDisplayBlock(latex = formState.selected.latexFormula)
                            Text(stringResource(R.string.ssx_symbol_notes, formState.selected.symbols), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.ssx_reference, formState.selected.reference), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }

                    item(key = "inputs_card") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (formState.selected != ExtendedSampleFormula.LEMESHOW && formState.selected != ExtendedSampleFormula.RULE_OF_THUMB_REG && formState.selected != ExtendedSampleFormula.ESTIMASI_MEAN) {
                                TextField(value = formState.popText, onValueChange = { formState.popText = it }, label = { Text(stringResource(R.string.ssx_population_n)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = formState.popText.isNotBlank() && formState.popText.toDoubleOrNull() == null, supportingText = { if (formState.popText.isNotBlank() && formState.popText.toDoubleOrNull() == null) Text(stringResource(R.string.field_must_be_number)) }, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                            }
                            if (formState.selected == ExtendedSampleFormula.ISAAC_MICHAEL) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(1, 5, 10).forEach { e ->
                                        MinimalFilterPill(label = stringResource(R.string.ssx_isaac_level, e), selected = formState.isaacErr == e, onClick = { formState.isaacErr = e })
                                    }
                                }
                            } else if (formState.selected == ExtendedSampleFormula.RULE_OF_THUMB_REG) {
                                TextField(value = formState.predText, onValueChange = { formState.predText = it }, label = { Text(stringResource(R.string.ssx_predictors_m)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = formState.predText.isNotBlank() && formState.predText.toIntOrNull() == null, supportingText = { if (formState.predText.isNotBlank() && formState.predText.toIntOrNull() == null) Text(stringResource(R.string.field_must_be_integer)) }, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val errTextFocusRequester = remember { FocusRequester() }
                                    val errTextFirstFocusRequester = remember { FocusRequester() }
                                    val errTextLocalFocusManager = LocalFocusManager.current
                                    TextField(
                                        value = formState.errText,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                        keyboardActions = KeyboardActions(onNext = { errTextFocusRequester.requestFocus() }),
                                        isError = formState.errText.isNotBlank() && formState.errText.toDoubleOrNull() == null,
                                        supportingText = { if (formState.errText.isNotBlank() && formState.errText.toDoubleOrNull() == null) Text(stringResource(R.string.field_must_be_number)) },
                                        onValueChange = { formState.errText = it },
                                        label = { Text(stringResource(if (formState.selected == ExtendedSampleFormula.ESTIMASI_MEAN) R.string.ssx_error_abs else R.string.ssx_margin_error)) },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.medium,
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f).autoFocusFieldOnShow(errTextFirstFocusRequester)
                                    )
                                    if (formState.selected == ExtendedSampleFormula.ESTIMASI_MEAN) {
                                        TextField(value = formState.sigmaText, onValueChange = { formState.sigmaText = it }, label = { Text(stringResource(R.string.ssx_sigma)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { errTextLocalFocusManager.clearFocus() }), isError = formState.sigmaText.isNotBlank() && formState.sigmaText.toDoubleOrNull() == null, supportingText = { if (formState.sigmaText.isNotBlank() && formState.sigmaText.toDoubleOrNull() == null) Text(stringResource(R.string.field_must_be_number)) }, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.focusRequester(errTextFocusRequester).weight(1f).bringFieldIntoViewOnFocus())
                                    } else if (formState.selected != ExtendedSampleFormula.SLOVIN && formState.selected != ExtendedSampleFormula.YAMANE) {
                                        TextField(value = formState.propText, onValueChange = { formState.propText = it }, label = { Text(stringResource(R.string.ssx_proportion_p)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { errTextLocalFocusManager.clearFocus() }), isError = formState.propText.isNotBlank() && formState.propText.toDoubleOrNull() == null, supportingText = { if (formState.propText.isNotBlank() && formState.propText.toDoubleOrNull() == null) Text(stringResource(R.string.field_must_be_number)) }, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.focusRequester(errTextFocusRequester).weight(1f).bringFieldIntoViewOnFocus())
                                    }
                                }
                                if (formState.selected != ExtendedSampleFormula.SLOVIN && formState.selected != ExtendedSampleFormula.YAMANE && formState.selected != ExtendedSampleFormula.KREJCIE_MORGAN) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(90.0, 95.0, 99.0).forEach { c ->
                                            MinimalFilterPill(label = stringResource(R.string.ssx_conf_pct, c.toInt()), selected = formState.confPct == c, onClick = { formState.confPct = c })
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "result_card") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(stringResource(R.string.ssx_result_ceil_title), style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = stringResource(R.string.ssx_result_respondents, res.roundedSample),
                                style = MaterialTheme.typography.headlineMedium.merge(TabularNumericStyle).copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(stringResource(R.string.ssx_substitution_steps), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(res.substitutionText, style = MaterialTheme.typography.bodySmall)
                            res.caveat?.let {
                                Surface(color = semantic.warningContainer, shape = MaterialTheme.shapes.small) {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = semantic.onWarningContainer, modifier = Modifier.padding(8.dp))
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val allocations = remember(formState.strata.toList(), formState.totalSampleText) {
                    SamplingExtrasEngine.computeStratifiedAllocation(
                        strata = formState.strata.map { it.first to (it.second.toIntOrNull() ?: 0) },
                        totalSample = formState.totalSampleText.toIntOrNull() ?: 0
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "strat_inputs") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val strataLocalFocusManager = LocalFocusManager.current
                            TextField(value = formState.totalSampleText, onValueChange = { formState.totalSampleText = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.ssx_total_sample_target)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { strataLocalFocusManager.clearFocus() }), shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                            formState.strata.forEachIndexed { idx, (name, pop) ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TextField(value = name, onValueChange = { formState.strata[idx] = it to pop }, label = { Text(stringResource(R.string.ssx_stratum)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1.3f).bringFieldIntoViewOnFocus())
                                    TextField(value = pop, onValueChange = { formState.strata[idx] = name to it.filter(Char::isDigit) }, label = { Text("N_h") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { strataLocalFocusManager.clearFocus() }), shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(0.9f).bringFieldIntoViewOnFocus())
                                    IconButton(onClick = { if (formState.strata.size > 1) formState.strata.removeAt(idx) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.ssx_delete_stratum_cd))
                                    }
                                }
                            }
                            Button(onClick = { formState.strata.add(stratumDefaultFormat.format(formState.strata.size + 1) to "100") }, shape = MaterialTheme.shapes.medium, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(stringResource(R.string.ssx_add_stratum))
                            }
                        }
                    }

                    item(key = "strat_table") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.ssx_stratum), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1.3f))
                                Text("N_h", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.7f))
                                Text(stringResource(R.string.ssx_col_proportional), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                Text(stringResource(R.string.ssx_col_equal), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.7f))
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                            allocations.forEach { a ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                    Text(a.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.3f))
                                    Text(a.populationN.toString(), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), modifier = Modifier.weight(0.7f))
                                    Text(a.proportionalSample.toString(), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle).copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                    Text(a.equalSample.toString(), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle), modifier = Modifier.weight(0.7f))
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                var ids by remember(formState.nPop, formState.nSamp, formState.seedText, formState.systematic) {
                    mutableStateOf(
                        SamplingExtrasEngine.generateRandomSampleIds(
                            formState.nPop.toIntOrNull() ?: 200,
                            formState.nSamp.toIntOrNull() ?: 30,
                            formState.seedText.toLongOrNull() ?: 42L,
                            formState.systematic
                        )
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "rng_inputs") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val nSampFocusRequester = remember { FocusRequester() }
                            val seedFocusRequester = remember { FocusRequester() }
                            val randomLocalFocusManager = LocalFocusManager.current
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(value = formState.nPop, onValueChange = { formState.nPop = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.ssx_population_n_plain)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { nSampFocusRequester.requestFocus() }), shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                                TextField(value = formState.nSamp, onValueChange = { formState.nSamp = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.ssx_sample_n)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { seedFocusRequester.requestFocus() }), shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.focusRequester(nSampFocusRequester).weight(1f).bringFieldIntoViewOnFocus())
                                TextField(value = formState.seedText, onValueChange = { formState.seedText = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.ssx_seed)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { randomLocalFocusManager.clearFocus() }), shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.focusRequester(seedFocusRequester).weight(0.8f).bringFieldIntoViewOnFocus())
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MinimalFilterPill(label = stringResource(R.string.ssx_simple_random), selected = !formState.systematic, onClick = { formState.systematic = false })
                                MinimalFilterPill(label = stringResource(R.string.ssx_systematic), selected = formState.systematic, onClick = { formState.systematic = true })
                            }
                            Button(
                                onClick = {
                                    val n = formState.nPop.toIntOrNull() ?: 100
                                    val s = formState.nSamp.toIntOrNull() ?: 10
                                    val sd = formState.seedText.toLongOrNull() ?: 42L
                                    ids = SamplingExtrasEngine.generateRandomSampleIds(n, s, sd, formState.systematic)
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.ssx_generate_ids))
                            }
                        }
                    }
                    item(key = "rng_output") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.ssx_selected_ids, ids.size, formState.seedText), style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(randomCsvClipLabel, ids.joinToString(",")))
                                    onShowMessage(csvCopiedMsg)
                                }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.ssx_copy_csv_cd))
                                }
                            }
                            Text(ids.joinToString(", "), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(SamplingExtrasEngine.encyclopedia, key = { it.name }) { t ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(t.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraSmall) {
                                        Text(t.category, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                Text(t.definition, style = MaterialTheme.typography.bodySmall)
                                Text(stringResource(R.string.ssx_when_to_use, t.whenToUse), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(stringResource(R.string.ssx_pros_cons, t.pros, t.cons), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(stringResource(R.string.ssx_example, t.example), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
