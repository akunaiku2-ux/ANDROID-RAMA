/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Tampilan kalkulator ukuran sampel klasik lengkap dengan kurva power interaktif buat bantuin mahasiswa jawab pertanyaan 'berapa respondennya?'.
 */

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.SectionHeader
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.SampleMethod
import id.ac.unimal.unimalone.tools.SampleMethodCategory
import id.ac.unimal.unimalone.tools.SampleSizeCalculator
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
class SampleSizeFormState {
    var category by mutableStateOf(SampleMethodCategory.GENERAL)
    var method by mutableStateOf(SampleMethod.SLOVIN)
    var populationText by mutableStateOf("1000")
    var marginErrorText by mutableStateOf("5")
    var confidencePct by mutableStateOf(95.0)
    var proportionText by mutableStateOf("0.5")
    var dropoutText by mutableStateOf("10")
    var effectSizeText by mutableStateOf("0.5")
    var alphaText by mutableStateOf("0.05")
    var powerText by mutableStateOf("0.80")
    var twoTailed by mutableStateOf(true)
    var ratioText by mutableStateOf("1.0")
    var groupsText by mutableStateOf("3")
    var predictorsText by mutableStateOf("3")
    var propP1Text by mutableStateOf("0.50")
    var propP2Text by mutableStateOf("0.30")

    companion object {
        val Saver = listSaver<SampleSizeFormState, Any>(
            save = {
                listOf(
                    it.category.name, it.method.name, it.populationText, it.marginErrorText,
                    it.confidencePct, it.proportionText, it.dropoutText, it.effectSizeText,
                    it.alphaText, it.powerText, it.twoTailed, it.ratioText, it.groupsText,
                    it.predictorsText, it.propP1Text, it.propP2Text
                )
            },
            restore = { v ->
                SampleSizeFormState().apply {
                    category = runCatching { SampleMethodCategory.valueOf(v[0] as String) }.getOrDefault(SampleMethodCategory.GENERAL)
                    method = runCatching { SampleMethod.valueOf(v[1] as String) }.getOrDefault(SampleMethod.SLOVIN)
                    populationText = v[2] as String
                    marginErrorText = v[3] as String
                    confidencePct = v[4] as Double
                    proportionText = v[5] as String
                    dropoutText = v[6] as String
                    effectSizeText = v[7] as String
                    alphaText = v[8] as String
                    powerText = v[9] as String
                    twoTailed = v[10] as Boolean
                    ratioText = v[11] as String
                    groupsText = v[12] as String
                    predictorsText = v[13] as String
                    propP1Text = v[14] as String
                    propP2Text = v[15] as String
                }
            }
        )
    }
}

fun SampleSizeToolView(
    formState: SampleSizeFormState,
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current




    val focusManager = LocalFocusManager.current
    val populationRequester = remember { FocusRequester() }
    val marginRequester = remember { FocusRequester() }
    val numberErrorText = stringResource(R.string.sample_field_must_be_number)
    fun isInvalidDouble(value: String) = value.isNotBlank() && value.trim().replace(',', '.').toDoubleOrNull() == null
    fun isInvalidInt(value: String) = value.isNotBlank() && value.trim().toIntOrNull() == null
    val marginInvalid = isInvalidDouble(formState.marginErrorText)
    val proportionInvalid = isInvalidDouble(formState.proportionText)
    val dropoutInvalid = isInvalidDouble(formState.dropoutText)
    val effectInvalid = isInvalidDouble(formState.effectSizeText)
    val alphaInvalid = isInvalidDouble(formState.alphaText)
    val powerInvalid = isInvalidDouble(formState.powerText)
    val ratioInvalid = isInvalidDouble(formState.ratioText)
    val groupsInvalid = isInvalidInt(formState.groupsText)
    val predictorsInvalid = isInvalidInt(formState.predictorsText)
    val propP1Invalid = isInvalidDouble(formState.propP1Text)
    val propP2Invalid = isInvalidDouble(formState.propP2Text)

    val availableMethods = remember(formState.category) {
        SampleMethod.entries.filter { it.category == formState.category }
    }

    val result = remember(
        formState.method, formState.populationText, formState.marginErrorText, formState.confidencePct, formState.proportionText, formState.dropoutText,
        formState.effectSizeText, formState.alphaText, formState.powerText, formState.twoTailed, formState.ratioText, formState.groupsText, formState.predictorsText,
        formState.propP1Text, formState.propP2Text
    ) {
        val dropout = formState.dropoutText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
        if (formState.method.category == SampleMethodCategory.GENERAL) {
            SampleSizeCalculator.calculateGeneral(
                method = formState.method,
                populationN = formState.populationText.trim().toDoubleOrNull(),
                marginErrorPct = formState.marginErrorText.trim().replace(',', '.').toDoubleOrNull() ?: 5.0,
                confidencePct = formState.confidencePct,
                proportionP = formState.proportionText.trim().replace(',', '.').toDoubleOrNull() ?: 0.5,
                dropoutPct = dropout
            )
        } else {
            SampleSizeCalculator.calculateInferential(
                method = formState.method,
                effectSize = formState.effectSizeText.trim().replace(',', '.').toDoubleOrNull() ?: 0.5,
                alpha = formState.alphaText.trim().replace(',', '.').toDoubleOrNull() ?: 0.05,
                targetPower = formState.powerText.trim().replace(',', '.').toDoubleOrNull() ?: 0.80,
                twoTailed = formState.twoTailed,
                allocationRatio = formState.ratioText.trim().replace(',', '.').toDoubleOrNull() ?: 1.0,
                groupCountK = formState.groupsText.trim().toIntOrNull() ?: 3,
                predictorCountU = formState.predictorsText.trim().toIntOrNull() ?: 3,
                propP1 = formState.propP1Text.trim().replace(',', '.').toDoubleOrNull() ?: 0.5,
                propP2 = formState.propP2Text.trim().replace(',', '.').toDoubleOrNull() ?: 0.3,
                dropoutPct = dropout
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "sample_method_picker") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = "Kategori & Metode Sampel")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SampleMethodCategory.entries.forEach { cat ->
                        MinimalFilterPill(
                            label = cat.label,
                            selected = formState.category == cat,
                            onClick = {
                                formState.category = cat
                                formState.method = SampleMethod.entries.first { it.category == cat }
                                // Set sensible default effect size when switching test family
                                formState.effectSizeText = when (formState.method) {
                                    SampleMethod.ANOVA_ONE_WAY -> "0.25"
                                    SampleMethod.PEARSON_CORRELATION -> "0.30"
                                    SampleMethod.MULTIPLE_REGRESSION -> "0.15"
                                    else -> "0.50"
                                }
                            }
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableMethods.forEach { m ->
                        MinimalFilterPill(
                            label = m.label,
                            selected = formState.method == m,
                            onClick = {
                                formState.method = m
                                if (m.category == SampleMethodCategory.INFERENTIAL) {
                                    formState.effectSizeText = when (m) {
                                        SampleMethod.ANOVA_ONE_WAY -> "0.25"
                                        SampleMethod.PEARSON_CORRELATION -> "0.30"
                                        SampleMethod.MULTIPLE_REGRESSION -> "0.15"
                                        else -> "0.50"
                                    }
                                }
                            }
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = formState.method.shortFormula,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = formState.method.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "sample_params") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = "Parameter Perhitungan")

                if (formState.method.category == SampleMethodCategory.GENERAL) {
                    val needsPop = formState.method != SampleMethod.LEMESHOW
                    LaunchedEffect(formState.method) {
                        runCatching { (if (needsPop) populationRequester else marginRequester).requestFocus() }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (needsPop) {
                            TextField(
                                value = formState.populationText,
                                onValueChange = { formState.populationText = it.filter(Char::isDigit) },
                                label = { Text(if (formState.method == SampleMethod.COCHRAN) "Populasi N (opsional)" else "Populasi (N)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .focusRequester(populationRequester).testTag("sample_population_input")
                            )
                        }
                        TextField(
                            value = formState.marginErrorText,
                            onValueChange = { formState.marginErrorText = it },
                            label = { Text("Margin error (%)") },
                            isError = marginInvalid,
                            supportingText = { if (marginInvalid) Text(numberErrorText) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(marginRequester).testTag("sample_margin_input")
                        )
                    }
                    if (formState.method != SampleMethod.SLOVIN) {
                        Text(
                            text = "Tingkat kepercayaan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(90.0, 95.0, 99.0).forEach { lvl ->
                                MinimalFilterPill(
                                    label = "${lvl.toInt()}%",
                                    selected = formState.confidencePct == lvl,
                                    onClick = { formState.confidencePct = lvl }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (formState.method != SampleMethod.SLOVIN) {
                            TextField(
                                value = formState.proportionText,
                                onValueChange = { formState.proportionText = it },
                                label = { Text("Proporsi p (0–1)") },
                                isError = proportionInvalid,
                                supportingText = { if (proportionInvalid) Text(numberErrorText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        TextField(
                            value = formState.dropoutText,
                            onValueChange = { formState.dropoutText = it },
                            label = { Text("Antisipasi dropout (%)") },
                            isError = dropoutInvalid,
                            supportingText = { if (dropoutInvalid) Text(numberErrorText) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    // Inferential G*Power parameters
                    if (formState.method == SampleMethod.TWO_PROPORTIONS) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextField(
                                value = formState.propP1Text,
                                onValueChange = { formState.propP1Text = it },
                                label = { Text("Proporsi p₁") },
                                isError = propP1Invalid,
                                supportingText = { if (propP1Invalid) Text(numberErrorText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            TextField(
                                value = formState.propP2Text,
                                onValueChange = { formState.propP2Text = it },
                                label = { Text("Proporsi p₂") },
                                isError = propP2Invalid,
                                supportingText = { if (propP2Invalid) Text(numberErrorText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        val esLabel = when (formState.method) {
                            SampleMethod.ANOVA_ONE_WAY -> "Effect size (Cohen's f)"
                            SampleMethod.PEARSON_CORRELATION -> "Korelasi harapan (r)"
                            SampleMethod.MULTIPLE_REGRESSION -> "Effect size (Cohen's f²)"
                            SampleMethod.T_TEST_PAIRED -> "Effect size (Cohen's dz)"
                            else -> "Effect size (Cohen's d)"
                        }
                        TextField(
                            value = formState.effectSizeText,
                            onValueChange = { formState.effectSizeText = it },
                            label = { Text(esLabel) },
                            isError = effectInvalid,
                            supportingText = { if (effectInvalid) Text(numberErrorText) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sample_effect_size_input")
                        )
                        // Quick Cohen convention pills
                        val quickPresets: List<Pair<String, String>> = when (formState.method) {
                            SampleMethod.ANOVA_ONE_WAY -> listOf("Kecil (0.10)" to "0.10", "Sedang (0.25)" to "0.25", "Besar (0.40)" to "0.40")
                            SampleMethod.PEARSON_CORRELATION -> listOf("Kecil (0.10)" to "0.10", "Sedang (0.30)" to "0.30", "Besar (0.50)" to "0.50")
                            SampleMethod.MULTIPLE_REGRESSION -> listOf("Kecil (0.02)" to "0.02", "Sedang (0.15)" to "0.15", "Besar (0.35)" to "0.35")
                            else -> listOf("Kecil (0.20)" to "0.20", "Sedang (0.50)" to "0.50", "Besar (0.80)" to "0.80")
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickPresets.forEach { (lbl, valStr) ->
                                MinimalFilterPill(
                                    label = lbl,
                                    selected = formState.effectSizeText.trim() == valStr,
                                    onClick = { formState.effectSizeText = valStr }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = formState.alphaText,
                            onValueChange = { formState.alphaText = it },
                            label = { Text("Alpha (α)") },
                            isError = alphaInvalid,
                            supportingText = { if (alphaInvalid) Text(numberErrorText) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        TextField(
                            value = formState.powerText,
                            onValueChange = { formState.powerText = it },
                            label = { Text("Power (1−β)") },
                            isError = powerInvalid,
                            supportingText = { if (powerInvalid) Text(numberErrorText) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (formState.method == SampleMethod.T_TEST_INDEPENDENT) {
                            TextField(
                                value = formState.ratioText,
                                onValueChange = { formState.ratioText = it },
                                label = { Text("Rasio n₂/n₁") },
                                isError = ratioInvalid,
                                supportingText = { if (ratioInvalid) Text(numberErrorText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        } else if (formState.method == SampleMethod.ANOVA_ONE_WAY) {
                            TextField(
                                value = formState.groupsText,
                                onValueChange = { formState.groupsText = it.filter(Char::isDigit) },
                                label = { Text("Jumlah kel. (k)") },
                                isError = groupsInvalid,
                                supportingText = { if (groupsInvalid) Text(numberErrorText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        } else if (formState.method == SampleMethod.MULTIPLE_REGRESSION) {
                            TextField(
                                value = formState.predictorsText,
                                onValueChange = { formState.predictorsText = it.filter(Char::isDigit) },
                                label = { Text("Prediktor (u)") },
                                isError = predictorsInvalid,
                                supportingText = { if (predictorsInvalid) Text(numberErrorText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        TextField(
                            value = formState.dropoutText,
                            onValueChange = { formState.dropoutText = it },
                            label = { Text("Dropout (%)") },
                            isError = dropoutInvalid,
                            supportingText = { if (dropoutInvalid) Text(numberErrorText) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (formState.method != SampleMethod.ANOVA_ONE_WAY && formState.method != SampleMethod.MULTIPLE_REGRESSION) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MinimalFilterPill(
                                label = "Dua arah (two-tailed)",
                                selected = formState.twoTailed,
                                onClick = { formState.twoTailed = true }
                            )
                            MinimalFilterPill(
                                label = "Satu arah (one-tailed)",
                                selected = !formState.twoTailed,
                                onClick = { formState.twoTailed = false }
                            )
                        }
                    }
                }
            }
        }

        if (result != null) {
            item(key = "sample_result_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Ukuran Sampel Minimum (${result.method.label})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${result.primarySampleSize}",
                            style = MaterialTheme.typography.displaySmall.merge(TabularNumericStyle).copy(
                                fontSize = 46.sp,
                                lineHeight = 48.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (result.method == SampleMethod.T_TEST_PAIRED) "pasang" else "sampel / responden",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    result.perGroupLine?.let { groupInfo ->
                        Text(
                            text = groupInfo,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (result.dropoutPercent > 0.0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Dengan koreksi dropout ${String.format(Locale.US, "%.0f%%", result.dropoutPercent)}: ${result.adjustedWithDropout} sampel",
                                style = MaterialTheme.typography.labelMedium.merge(TabularNumericStyle).copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (result.powerCurve.size >= 2 && result.targetPower != null) {
                item(key = "sample_power_curve") {
                    PublicationPowerCurveChart(
                        curvePoints = result.powerCurve,
                        requiredN = result.primarySampleSize,
                        targetPower = result.targetPower
                    )
                }
            }

            item(key = "sample_breakdown") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(title = "Rincian Parameter")
                    result.parameterSummary.forEach { (k, v) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = k,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = v,
                                style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle).copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                    }
                    SectionHeader(title = "Draf Kalimat Metodologi (APA)")
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = result.apaSummaryParagraph,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Metodologi Sampel", result.apaSummaryParagraph))
                            onShowMessage("Paragraf metodologi sampel disalin.")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sample_copy_apa_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salin Paragraf Metodologi")
                    }
                }
            }
        }
    }
}
