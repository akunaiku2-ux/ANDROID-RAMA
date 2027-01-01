/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Antarmuka Power Analysis, koreksi multiple testing, dan Meta-Analisis yang langsung terhubung ke mesin hitung serta contoh data CSV/JSON siap coba.
 */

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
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
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.tools.QuantitativeExtensions
import id.ac.unimal.unimalone.tools.QuantitativeSuiteEngine
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerAndMetaSuiteView(
    fieldColors: TextFieldColors,
    onResultSummaryChanged: (String) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val accent = ToolAccentDomain.QUANTITATIVE.accentColor()
    val semantic = LocalSemanticColors.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabResIds = listOf(R.string.pm_tab_power, R.string.pm_tab_effect, R.string.pm_tab_correction, R.string.pm_tab_advanced, R.string.pm_tab_meta)
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    var liveSummary by rememberSaveable { mutableStateOf("") }
    var isSampleActive by rememberSaveable { mutableStateOf(false) }
    val numberErrorText = stringResource(R.string.field_must_be_number)
    val integerErrorText = stringResource(R.string.field_must_be_integer)

    RegisterSampleHandler(
        toolId = "POWER_META",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val demo = SampleAssetsLoader.parsePowerDemo(SampleAssetsLoader.readAsset(context, "power_demo.json"))
            val metaCsv = SampleAssetsLoader.readAsset(context, "meta_8_studies.csv")
            val metaLines = metaCsv.lineSequence().drop(1).filter { it.isNotBlank() }.toList()
            val sc = demo.scenarios.first()
            val res = QuantitativeSuiteEngine.powerTwoGroupTTest(sc.effectSize, sc.alpha, sc.power)
            liveSummary = "[Data Contoh] Power ${res.testLabel}: d=${sc.effectSize}, α=${sc.alpha}, power=${sc.power} → N=${res.sampleSizeN}; p-values=${demo.rawPValues}; CI prop=${demo.propSuccesses}/${demo.propTotal}; Meta=${metaLines.size} studi sintetis."
            isSampleActive = true
        },
        onClearSample = {
            liveSummary = ""
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "POWER_META",
            toolTitle = "Power, Effect & Meta",
            category = "Kuantitatif & Statistik",
            structuredInputs = "Sub-tab aktif=${stringResource(tabResIds[tab])}",
            computedOutputs = liveSummary,
            isSampleData = isSampleActive
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("power_meta_suite_view"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pm_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabResIds.forEachIndexed { idx, resId ->
                    MinimalFilterPill(label = stringResource(resId), selected = tab == idx, onClick = { tab = idx })
                }
            }
        }

        when (tab) {
            0 -> item(key = "pm_power") {
                var powerMode by rememberSaveable { mutableIntStateOf(0) }
                val powerModeResIds = listOf(R.string.pm_mode_ttest, R.string.pm_mode_anova, R.string.pm_mode_corr, R.string.pm_mode_chi, R.string.pm_mode_regression)
                var dText by rememberSaveable { mutableStateOf("0.50") }
                var alphaText by rememberSaveable { mutableStateOf("0.05") }
                var powerText by rememberSaveable { mutableStateOf("0.80") }
                var nTotalText by rememberSaveable { mutableStateOf("128") }
                var paramText by rememberSaveable { mutableStateOf("3") }
                val dInvalid = dText.isNotBlank() && dText.toDoubleOrNull() == null
                val alphaInvalid = alphaText.isNotBlank() && alphaText.toDoubleOrNull() == null
                val powerInvalid = powerText.isNotBlank() && powerText.toDoubleOrNull() == null
                val nTotalInvalid = nTotalText.isNotBlank() && nTotalText.toIntOrNull() == null
                val paramInvalid = paramText.isNotBlank() && paramText.toIntOrNull() == null
                val dFocus = remember { FocusRequester() }
                val alphaFocus = remember { FocusRequester() }
                val powerFocus = remember { FocusRequester() }
                val paramFocus = remember { FocusRequester() }
                LaunchedEffect(Unit) { runCatching { dFocus.requestFocus() } }

                val eff = dText.toDoubleOrNull() ?: 0.5
                val alpha = alphaText.toDoubleOrNull() ?: 0.05
                val pwr = powerText.toDoubleOrNull() ?: 0.80
                val nTot = nTotalText.toIntOrNull() ?: 128
                val extraParam = paramText.toIntOrNull() ?: 3

                val apriori = remember(powerMode, eff, alpha, pwr, extraParam) {
                    when (powerMode) {
                        1 -> QuantitativeExtensions.powerOneWayAnova(eff, extraParam, alpha, pwr)
                        2 -> QuantitativeExtensions.powerCorrelationR(eff, alpha, pwr)
                        3 -> QuantitativeExtensions.powerChiSquare(eff, extraParam, alpha, pwr)
                        4 -> QuantitativeExtensions.powerRegressionF2(eff, extraParam, alpha, pwr)
                        else -> QuantitativeSuiteEngine.powerTwoGroupTTest(eff, alpha, pwr)
                    }
                }
                val postHoc = remember(nTot, eff, alpha) { QuantitativeSuiteEngine.powerPostHocTwoGroup(nTot, eff, alpha) }
                val sens = remember(nTot, alpha, pwr) { QuantitativeSuiteEngine.sensitivityMdeTwoGroup(nTot, alpha, pwr) }
                val summaryStr = "${apriori.testLabel} A priori N=${apriori.sampleSizeN}; Post-hoc power=${QuantitativeSuiteEngine.fmt(postHoc.power)}; MDE d=${QuantitativeSuiteEngine.fmt(sens.effectSize)}"
                liveSummary = summaryStr
                onResultSummaryChanged(summaryStr)

                val effLabel = when (powerMode) {
                    1 -> stringResource(R.string.pm_effect_f)
                    2 -> stringResource(R.string.pm_mode_corr)
                    3 -> stringResource(R.string.pm_effect_w)
                    4 -> stringResource(R.string.pm_effect_f2)
                    else -> stringResource(R.string.pm_effect_d)
                }
                val paramLabel = when (powerMode) {
                    1 -> stringResource(R.string.pm_param_groups)
                    3 -> stringResource(R.string.pm_param_df)
                    4 -> stringResource(R.string.pm_param_predictors)
                    else -> ""
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        powerModeResIds.forEachIndexed { i, resId ->
                            MinimalFilterPill(stringResource(resId), powerMode == i, { powerMode = i })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = dText, onValueChange = { dText = it }, label = { Text(effLabel) }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { alphaFocus.requestFocus() }), isError = dInvalid, supportingText = if (dInvalid) { { Text(numberErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(dFocus).bringFieldIntoViewOnFocus())
                        TextField(value = alphaText, onValueChange = { alphaText = it }, label = { Text("α") }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { powerFocus.requestFocus() }), isError = alphaInvalid, supportingText = if (alphaInvalid) { { Text(numberErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(alphaFocus).bringFieldIntoViewOnFocus())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = powerText, onValueChange = { powerText = it }, label = { Text("Power") }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { paramFocus.requestFocus() }), isError = powerInvalid, supportingText = if (powerInvalid) { { Text(numberErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(powerFocus).bringFieldIntoViewOnFocus())
                        if (paramLabel.isNotEmpty()) {
                            TextField(value = paramText, onValueChange = { paramText = it }, label = { Text(paramLabel) }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), isError = paramInvalid, supportingText = if (paramInvalid) { { Text(integerErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(paramFocus).bringFieldIntoViewOnFocus())
                        } else {
                            TextField(value = nTotalText, onValueChange = { nTotalText = it }, label = { Text(stringResource(R.string.pm_total_n_posthoc)) }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), isError = nTotalInvalid, supportingText = if (nTotalInvalid) { { Text(integerErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(paramFocus).bringFieldIntoViewOnFocus())
                        }
                    }
                    MetricHeroCard(stringResource(R.string.pm_apriori_title, apriori.testLabel), "${apriori.sampleSizeN}", apriori.note, accent, assumptionOk = true)
                    if (powerMode == 0) {
                        MetricHeroCard(stringResource(R.string.pm_posthoc_title), QuantitativeSuiteEngine.fmt(postHoc.power), postHoc.note, accent, assumptionOk = postHoc.power >= 0.80)
                        MetricHeroCard(stringResource(R.string.pm_sensitivity_title), QuantitativeSuiteEngine.fmt(sens.effectSize), sens.note, accent)
                    }
                }
            }

            1 -> item(key = "pm_es") {
                var dInput by rememberSaveable { mutableStateOf("0.50") }
                var nInput by rememberSaveable { mutableStateOf("60") }
                val dInputInvalid = dInput.isNotBlank() && dInput.toDoubleOrNull() == null
                val nInputInvalid = nInput.isNotBlank() && nInput.toIntOrNull() == null
                val dInputFocus = remember { FocusRequester() }
                val nInputFocus = remember { FocusRequester() }
                val conv = remember(dInput, nInput) {
                    QuantitativeSuiteEngine.convertFromCohensD(dInput.toDoubleOrNull() ?: 0.5, nInput.toIntOrNull() ?: 60)
                }
                val s = "d=${QuantitativeSuiteEngine.fmt(conv.cohensD)}, g=${QuantitativeSuiteEngine.fmt(conv.hedgesG)}, r=${QuantitativeSuiteEngine.fmt(conv.pearsonR)}, OR=${QuantitativeSuiteEngine.fmt(conv.oddsRatio)}"
                liveSummary = s
                onResultSummaryChanged(s)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = dInput, onValueChange = { dInput = it }, label = { Text("Cohen's d") }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { nInputFocus.requestFocus() }), isError = dInputInvalid, supportingText = if (dInputInvalid) { { Text(numberErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(dInputFocus).bringFieldIntoViewOnFocus())
                        TextField(value = nInput, onValueChange = { nInput = it }, label = { Text("Total N") }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), isError = nInputInvalid, supportingText = if (nInputInvalid) { { Text(integerErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(nInputFocus).bringFieldIntoViewOnFocus())
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = UnimalRadii.card, border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.pm_conv_hedges, QuantitativeSuiteEngine.fmt(conv.hedgesG)), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                            Text(stringResource(R.string.pm_conv_pearson, QuantitativeSuiteEngine.fmt(conv.pearsonR), QuantitativeSuiteEngine.fmt(conv.rSquared)), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                            Text(stringResource(R.string.pm_conv_or, QuantitativeSuiteEngine.fmt(conv.oddsRatio), QuantitativeSuiteEngine.fmt(conv.logOddsRatio)), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                            Text(stringResource(R.string.pm_conv_cles, QuantitativeSuiteEngine.fmt(conv.cles), QuantitativeSuiteEngine.fmt(conv.nnt)), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                        }
                    }
                }
            }

            2 -> item(key = "pm_mtc") {
                var pListText by rememberSaveable { mutableStateOf("0.005, 0.02, 0.04, 0.12") }
                var succText by rememberSaveable { mutableStateOf("28") }
                var totText by rememberSaveable { mutableStateOf("50") }
                val pListInvalid = pListText.split(',', ' ', ';').any { it.trim().isNotEmpty() && it.trim().toDoubleOrNull() == null }
                val succInvalid = succText.isNotBlank() && succText.toIntOrNull() == null
                val totInvalid = totText.isNotBlank() && totText.toIntOrNull() == null
                val succFocus = remember { FocusRequester() }
                val totFocus = remember { FocusRequester() }
                val ps = pListText.split(',', ' ', ';').mapNotNull { it.trim().toDoubleOrNull() }
                val rows = remember(ps) { QuantitativeSuiteEngine.correctMultipleTesting(ps) }
                val ci = remember(succText, totText) {
                    QuantitativeSuiteEngine.proportionCi(succText.toIntOrNull() ?: 0, totText.toIntOrNull() ?: 0)
                }
                liveSummary = "Koreksi p (${rows.size} uji) · CI=${ci?.let { "${QuantitativeSuiteEngine.fmt(it.proportion)} CP[${QuantitativeSuiteEngine.fmt(it.clopperLower)}, ${QuantitativeSuiteEngine.fmt(it.clopperUpper)}]" } ?: "-"}"
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(value = pListText, onValueChange = { pListText = it }, label = { Text(stringResource(R.string.pm_plist_label)) }, singleLine = true, colors = fieldColors, isError = pListInvalid, supportingText = if (pListInvalid) { { Text(numberErrorText) } } else null, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    rows.forEach { r ->
                        Text(stringResource(R.string.pm_p_row, r.index, QuantitativeSuiteEngine.fmt(r.rawP), QuantitativeSuiteEngine.fmt(r.bonferroniP), QuantitativeSuiteEngine.fmt(r.holmP), QuantitativeSuiteEngine.fmt(r.bhFdrQ)), style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = succText, onValueChange = { succText = it }, label = { Text(stringResource(R.string.pm_success_label)) }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { totFocus.requestFocus() }), isError = succInvalid, supportingText = if (succInvalid) { { Text(integerErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(succFocus).bringFieldIntoViewOnFocus())
                        TextField(value = totText, onValueChange = { totText = it }, label = { Text(stringResource(R.string.pm_total_label)) }, singleLine = true, colors = fieldColors, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), isError = totInvalid, supportingText = if (totInvalid) { { Text(integerErrorText) } } else null, modifier = Modifier.weight(1f).focusRequester(totFocus).bringFieldIntoViewOnFocus())
                    }
                    ci?.let {
                        MetricHeroCard(
                            stringResource(R.string.pm_proportion_title),
                            QuantitativeSuiteEngine.fmt(it.proportion),
                            stringResource(R.string.pm_proportion_sub, QuantitativeSuiteEngine.fmt(it.wilsonLower), QuantitativeSuiteEngine.fmt(it.wilsonUpper), QuantitativeSuiteEngine.fmt(it.clopperLower), QuantitativeSuiteEngine.fmt(it.clopperUpper)),
                            accent
                        )
                    }
                }
            }

            3 -> item(key = "pm_ext") {
                var fisherText by rememberSaveable { mutableStateOf("18,2,5,15") }
                var trendText by rememberSaveable { mutableStateOf("10, 12, 13, 16, 18, 21") }
                val fisherInvalid = fisherText.split(',').any { it.trim().isNotEmpty() && it.trim().toIntOrNull() == null }
                val trendInvalid = trendText.split(',').any { it.trim().isNotEmpty() && it.trim().toDoubleOrNull() == null }
                val fNums = fisherText.split(',').mapNotNull { it.trim().toIntOrNull() }
                val fisherP = if (fNums.size == 4) QuantitativeSuiteEngine.fisherExact2x2(fNums[0], fNums[1], fNums[2], fNums[3]) else null
                val mcnemar = if (fNums.size == 4) QuantitativeSuiteEngine.mcnemarTest(fNums[1], fNums[2]) else null
                val mk = QuantitativeSuiteEngine.mannKendallTrend(trendText.split(',').mapNotNull { it.trim().toDoubleOrNull() })
                liveSummary = "Fisher p=${fisherP?.let(QuantitativeSuiteEngine::fmt) ?: "-"} · McNemar χ²=${mcnemar?.let { QuantitativeSuiteEngine.fmt(it.primaryStatValue) } ?: "-"} · MK=${mk?.trend ?: "-"}"

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(value = fisherText, onValueChange = { fisherText = it }, label = { Text(stringResource(R.string.pm_table_label)) }, singleLine = true, colors = fieldColors, isError = fisherInvalid, supportingText = if (fisherInvalid) { { Text(integerErrorText) } } else null, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    fisherP?.let { Text(stringResource(R.string.pm_fisher_line, QuantitativeSuiteEngine.fmt(it)), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)) }
                    mcnemar?.let { Text(stringResource(R.string.pm_mcnemar_line, QuantitativeSuiteEngine.fmt(it.primaryStatValue), QuantitativeSuiteEngine.fmt(it.pValue ?: 1.0)), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)) }
                    TextField(value = trendText, onValueChange = { trendText = it }, label = { Text(stringResource(R.string.pm_trend_label)) }, singleLine = true, colors = fieldColors, isError = trendInvalid, supportingText = if (trendInvalid) { { Text(numberErrorText) } } else null, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    mk?.let {
                        MetricHeroCard(stringResource(R.string.pm_mk_title), it.trend, stringResource(R.string.pm_mk_sub, QuantitativeSuiteEngine.fmt(it.tau), QuantitativeSuiteEngine.fmt(it.z), QuantitativeSuiteEngine.fmt(it.pValue), QuantitativeSuiteEngine.fmt(it.sensSlope)), accent, assumptionOk = it.pValue < 0.05)
                    }
                }
            }

            4 -> item(key = "pm_meta") {
                var rawStudies by rememberSaveable {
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
                    val s = "Meta k=${res.k}, Random DL=${QuantitativeSuiteEngine.fmt(res.randomEffect)}, I²=${QuantitativeSuiteEngine.fmt(res.iSquaredPct)}%"
                    liveSummary = s
                    onResultSummaryChanged(s)
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.pm_meta_format_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val rawStudiesInvalid = rawStudies.lines().any { line ->
                        val t = line.trim()
                        if (t.isEmpty()) false else t.split(',').let { parts ->
                            parts.size < 3 || parts[1].trim().toDoubleOrNull() == null || parts[2].trim().toDoubleOrNull() == null
                        }
                    }
                    TextField(value = rawStudies, onValueChange = { rawStudies = it }, minLines = 4, maxLines = 8, colors = fieldColors, isError = rawStudiesInvalid, supportingText = if (rawStudiesInvalid) { { Text(numberErrorText) } } else null, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    res?.let { r ->
                        MetricHeroCard(
                            stringResource(R.string.pm_random_effects_title),
                            QuantitativeSuiteEngine.fmt(r.randomEffect),
                            stringResource(R.string.pm_meta_sub, QuantitativeSuiteEngine.fmt(r.randomCiLow), QuantitativeSuiteEngine.fmt(r.randomCiHigh), QuantitativeSuiteEngine.fmt(r.iSquaredPct), QuantitativeSuiteEngine.fmt(r.tauSquared)),
                            accent,
                            assumptionOk = r.iSquaredPct < 50.0
                        )
                        Button(
                            onClick = { exportScene = QuantitativeSuiteEngine.buildForestPlotScene(r) },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("meta_forest_export_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.pm_forest_button))
                        }
                        OutlinedButton(
                            onClick = { exportScene = QuantitativeExtensions.buildFunnelPlotScene(r) },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("meta_funnel_export_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.pm_funnel_button))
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
