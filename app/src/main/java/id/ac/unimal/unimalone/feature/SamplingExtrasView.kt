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
import androidx.compose.runtime.remember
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SamplingEnhancedSuiteView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    val subTabs = listOf("Rumus + LaTeX", "Power (G*Power)", "Stratified", "Random Picker", "Ensiklopedia")
    var liveSamplingOutputs by rememberSaveable { mutableStateOf("") }
    var liveSamplingInputs by rememberSaveable { mutableStateOf("") }
    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "SAMPLE_SIZE",
        isSampleActive = isSampleActive,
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
            liveSamplingInputs = "Skenario contoh: ${presets.joinToString(" | ") { it.label }}"
            liveSamplingOutputs = "${fin.label} → n=${finRes.roundedSample}; total ${presets.size} skenario siap diuji."
            isSampleActive = true
        },
        onClearSample = {
            liveSamplingInputs = ""
            liveSamplingOutputs = ""
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "SAMPLE_SIZE",
            toolTitle = "Ukuran Sampel",
            category = "Kuantitatif & Statistik",
            structuredInputs = liveSamplingInputs.ifBlank { "Sub-tab=${subTabs[subTab]}" },
            computedOutputs = liveSamplingOutputs,
            isSampleData = isSampleActive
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
            subTabs.forEachIndexed { idx, label ->
                MinimalFilterPill(label = label, selected = subTab == idx, onClick = { subTab = idx })
            }
        }

        when (subTab) {
            1 -> SampleSizeToolView(fieldColors = fieldColors, onShowMessage = onShowMessage)

            0 -> {
                var selected by remember { mutableStateOf(ExtendedSampleFormula.SLOVIN) }
                var popText by rememberSaveable { mutableStateOf("1000") }
                var errText by rememberSaveable { mutableStateOf("5") }
                var confPct by rememberSaveable { mutableStateOf(95.0) }
                var propText by rememberSaveable { mutableStateOf("0.5") }
                var sigmaText by rememberSaveable { mutableStateOf("10") }
                var predText by rememberSaveable { mutableStateOf("4") }
                var isaacErr by rememberSaveable { mutableIntStateOf(5) }

                val res = remember(selected, popText, errText, confPct, propText, sigmaText, predText, isaacErr) {
                    SamplingExtrasEngine.computeExtended(
                        formula = selected,
                        populationN = popText.toDoubleOrNull() ?: 1000.0,
                        marginErrorPct = errText.toDoubleOrNull() ?: 5.0,
                        confidencePct = confPct,
                        proportionP = propText.toDoubleOrNull() ?: 0.5,
                        sigma = sigmaText.toDoubleOrNull() ?: 10.0,
                        predictorsM = predText.toIntOrNull() ?: 4,
                        isaacErrorPct = isaacErr
                    )
                }
                liveSamplingInputs = "Rumus=${selected.label}, N=$popText, e=$errText%, CI=$confPct%, p=$propText, sigma=$sigmaText"
                liveSamplingOutputs = "n = ${res.roundedSample} (${res.formula.reference})"

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "formula_picker") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExtendedSampleFormula.entries.forEach { f ->
                                MinimalFilterPill(label = f.label, selected = selected == f, onClick = { selected = f })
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
                            Text("Rumus ${selected.label}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            MathDisplayBlock(latex = selected.latexFormula)
                            Text("Keterangan simbol: ${selected.symbols}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Rujukan: ${selected.reference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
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
                            if (selected != ExtendedSampleFormula.LEMESHOW && selected != ExtendedSampleFormula.RULE_OF_THUMB_REG && selected != ExtendedSampleFormula.ESTIMASI_MEAN) {
                                TextField(value = popText, onValueChange = { popText = it }, label = { Text("Populasi (N)") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                            }
                            if (selected == ExtendedSampleFormula.ISAAC_MICHAEL) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(1, 5, 10).forEach { e ->
                                        MinimalFilterPill(label = "Taraf $e%", selected = isaacErr == e, onClick = { isaacErr = e })
                                    }
                                }
                            } else if (selected == ExtendedSampleFormula.RULE_OF_THUMB_REG) {
                                TextField(value = predText, onValueChange = { predText = it }, label = { Text("Jumlah prediktor / indikator (m)") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextField(
                                        value = errText,
                                        onValueChange = { errText = it },
                                        label = { Text(if (selected == ExtendedSampleFormula.ESTIMASI_MEAN) "Error absolut (E)" else "Margin error (%)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected == ExtendedSampleFormula.ESTIMASI_MEAN) {
                                        TextField(value = sigmaText, onValueChange = { sigmaText = it }, label = { Text("Simpangan baku (σ)") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                                    } else if (selected != ExtendedSampleFormula.SLOVIN && selected != ExtendedSampleFormula.YAMANE) {
                                        TextField(value = propText, onValueChange = { propText = it }, label = { Text("Proporsi (p)") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                                    }
                                }
                                if (selected != ExtendedSampleFormula.SLOVIN && selected != ExtendedSampleFormula.YAMANE && selected != ExtendedSampleFormula.KREJCIE_MORGAN) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(90.0, 95.0, 99.0).forEach { c ->
                                            MinimalFilterPill(label = "${c.toInt()}%", selected = confPct == c, onClick = { confPct = c })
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
                            Text("Hasil Pembulatan ke Atas (ceil):", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${res.roundedSample} responden",
                                style = MaterialTheme.typography.headlineMedium.merge(TabularNumericStyle).copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text("Langkah substitusi:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(res.substitutionText, style = MaterialTheme.typography.bodySmall)
                            res.caveat?.let {
                                Surface(color = semantic.warningContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = semantic.onWarningContainer, modifier = Modifier.padding(8.dp))
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val strata = remember {
                    mutableStateListOf(
                        "Teknik" to "450",
                        "Ekonomi" to "320",
                        "Hukum" to "230"
                    )
                }
                var totalSampleText by rememberSaveable { mutableStateOf("286") }
                val allocations = remember(strata.toList(), totalSampleText) {
                    SamplingExtrasEngine.computeStratifiedAllocation(
                        strata = strata.map { it.first to (it.second.toIntOrNull() ?: 0) },
                        totalSample = totalSampleText.toIntOrNull() ?: 0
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
                            TextField(value = totalSampleText, onValueChange = { totalSampleText = it.filter(Char::isDigit) }, label = { Text("Total sampel target (n)") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                            strata.forEachIndexed { idx, (name, pop) ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TextField(value = name, onValueChange = { strata[idx] = it to pop }, label = { Text("Strata") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1.3f))
                                    TextField(value = pop, onValueChange = { strata[idx] = name to it.filter(Char::isDigit) }, label = { Text("N_h") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(0.9f))
                                    IconButton(onClick = { if (strata.size > 1) strata.removeAt(idx) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus strata")
                                    }
                                }
                            }
                            Button(onClick = { strata.add("Strata ${strata.size + 1}" to "100") }, shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Tambah Strata")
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
                                Text("Strata", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1.3f))
                                Text("N_h", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.7f))
                                Text("Proporsional", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                Text("Equal", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.7f))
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
                var nPop by rememberSaveable { mutableStateOf("200") }
                var nSamp by rememberSaveable { mutableStateOf("30") }
                var seedText by rememberSaveable { mutableStateOf("42") }
                var systematic by rememberSaveable { mutableStateOf(false) }
                var ids by remember { mutableStateOf(SamplingExtrasEngine.generateRandomSampleIds(200, 30, 42L, false)) }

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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(value = nPop, onValueChange = { nPop = it.filter(Char::isDigit) }, label = { Text("Populasi N") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                                TextField(value = nSamp, onValueChange = { nSamp = it.filter(Char::isDigit) }, label = { Text("Sampel n") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                                TextField(value = seedText, onValueChange = { seedText = it.filter(Char::isDigit) }, label = { Text("Seed") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(0.8f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MinimalFilterPill(label = "Simple Random", selected = !systematic, onClick = { systematic = false })
                                MinimalFilterPill(label = "Systematic (k = N/n)", selected = systematic, onClick = { systematic = true })
                            }
                            Button(
                                onClick = {
                                    val n = nPop.toIntOrNull() ?: 100
                                    val s = nSamp.toIntOrNull() ?: 10
                                    val sd = seedText.toLongOrNull() ?: 42L
                                    ids = SamplingExtrasEngine.generateRandomSampleIds(n, s, sd, systematic)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Hasilkan Nomor Sampel")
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
                                Text("Terpilih ${ids.size} nomor (Seed = $seedText)", style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Sampel Acak CSV", ids.joinToString(",")))
                                    onShowMessage("Daftar nomor sampel CSV disalin.")
                                }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin CSV")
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
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                        Text(t.category, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                Text(t.definition, style = MaterialTheme.typography.bodySmall)
                                Text("Kapan dipakai: ${t.whenToUse}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Kelebihan: ${t.pros} · Kekurangan: ${t.cons}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Contoh: ${t.example}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
