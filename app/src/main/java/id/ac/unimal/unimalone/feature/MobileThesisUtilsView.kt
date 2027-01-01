/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Utilitas darurat anak tingkat akhir: Data Doctor buat beresin file RIS/BibTeX kotor dan checklist format Bab I–V biar gak kena revisi receh.
 */

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.core.readBoundedText
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.CitationDraft
import id.ac.unimal.unimalone.tools.DataDoctorEngine
import id.ac.unimal.unimalone.tools.DataDoctorReport
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import id.ac.unimal.unimalone.tools.SkripsiFormatAudit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.example.R
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import androidx.compose.ui.focus.FocusRequester

enum class ThesisUtilTab(val label: String, @StringRes val labelRes: Int) {
    DATA_DOCTOR("Data Doctor", R.string.mtu_tab_data_doctor),
    CONVERTER("Konverter RIS/Bib/CSV", R.string.mtu_tab_converter),
    CHECKLIST("Checklist Bab I–V", R.string.mtu_tab_checklist),
    FORMAT_HELPER("Cek Format Skripsi", R.string.mtu_tab_format),
    ISBN_LOOKUP("Lookup ISBN Buku", R.string.mtu_tab_isbn)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileThesisUtilsView(
    initialTab: ThesisUtilTab = ThesisUtilTab.DATA_DOCTOR,
    fieldColors: TextFieldColors,
    onSendToCitation: (CitationDraft) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val mobileThesisUtilsViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val toolsVm = LocalResearchToolsViewModel.current
    val dbChecklist = toolsVm?.thesisChecklist?.collectAsStateWithLifecycle()?.value.orEmpty()
    val prefs = remember(context) { context.getSharedPreferences("unimal_skripsi_checklist", Context.MODE_PRIVATE) }
    val mtuFileLoadedFormat = stringResource(R.string.mtu_file_loaded)
    val mtuCopiedFormat = stringResource(R.string.mtu_copied)
    val mtuNoValidEntries = stringResource(R.string.mtu_no_valid_entries)
    val mtuConvertButtonFormat = stringResource(R.string.mtu_convert_button)
    val mtuIsbnSentMsg = stringResource(R.string.mtu_isbn_sent)
    val mtuIsbnFilledFormat = stringResource(R.string.mtu_isbn_filled)

    var activeTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var bibInput by rememberSaveable { mutableStateOf("") }
    var doctorReport by remember { mutableStateOf<DataDoctorReport?>(null) }
    var convertedOutput by rememberSaveable { mutableStateOf("") }
    var convertTarget by rememberSaveable { mutableStateOf("RIS") }

    var skripsiDraft by rememberSaveable { mutableStateOf("") }
    var formatAudit by remember { mutableStateOf<SkripsiFormatAudit?>(null) }

    var localCheckedIds by remember {
        mutableStateOf(
            DataDoctorEngine.defaultSkripsiChecklist
                .filter { prefs.getBoolean(it.id, false) }
                .map { it.id }
                .toSet()
        )
    }
    val checkedIds = if (dbChecklist.isNotEmpty()) {
        dbChecklist.filter { it.isDone }.map { it.id }.toSet()
    } else localCheckedIds

    var isbnInput by rememberSaveable { mutableStateOf("") }
    var isbnLoading by rememberSaveable { mutableStateOf(false) }
    var isbnResult by remember { mutableStateOf<CitationDraft?>(null) }
    var isbnError by rememberSaveable { mutableStateOf<String?>(null) }
    val unexpectedErrorDetail = stringResource(R.string.error_unexpected_detail)
    var showIsbnScanner by rememberSaveable { mutableStateOf(false) }

    val toolId = if (initialTab == ThesisUtilTab.DATA_DOCTOR) "DATA_DOCTOR" else "SKRIPSI_HELPER"
    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = toolId,
        isSampleActive = isSampleActive,
        onLoadSample = {
            if (toolId == "DATA_DOCTOR") {
                val dirtyRis = SampleAssetsLoader.readAsset(context, "doctor_dirty_sample.ris")
                bibInput = dirtyRis
                doctorReport = DataDoctorEngine.auditBibliography(dirtyRis)
                activeTab = ThesisUtilTab.DATA_DOCTOR
                isSampleActive = true
            } else {
                val demo = SampleAssetsLoader.parseGpaDemo(SampleAssetsLoader.readAsset(context, "gpa_sample.json"))
                localCheckedIds = demo.checklistStates.filterValues { it }.keys
                activeTab = ThesisUtilTab.CHECKLIST
                isSampleActive = true
            }
        },
        onClearSample = {
            if (toolId == "DATA_DOCTOR") {
                bibInput = ""
                doctorReport = null
            } else {
                localCheckedIds = emptySet()
            }
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = toolId,
            toolTitle = activeTab.label,
            category = "Utilitas Skripsi & Perkuliahan",
            structuredInputs = "Tab=${activeTab.label}, Checklist selesai=${checkedIds.size}/${DataDoctorEngine.defaultSkripsiChecklist.size}, ISBN='$isbnInput'",
            isSampleData = isSampleActive,
            computedOutputs = buildString {
                doctorReport?.let {
                    appendLine("Data Doctor: format=${it.formatDetected}, total=${it.totalRecords}, skor=${it.healthScore}/100, duplikat=${it.duplicateCount}, DOI kosong=${it.missingDoiCount}")
                }
                formatAudit?.let {
                    appendLine("Audit Skripsi: ${it.wordCount} kata, estimasi ${it.estimatedPagesDoubleSpaced} hlm, Bab=${it.babHeadingsFound.joinToString(", ")}")
                }
                isbnResult?.let {
                    appendLine("ISBN: ${it.title} · ${it.authors} (${it.year})")
                }
            }.trim(),
            warnings = doctorReport?.issues?.take(4)?.map { "${it.severity}: ${it.message}" }.orEmpty(),
            rawTextSnippet = (if (activeTab == ThesisUtilTab.FORMAT_HELPER) skripsiDraft else bibInput).takeIf { it.isNotBlank() }?.take(2000)
        )
    )

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBoundedText(8 * 1024 * 1024) }.orEmpty() }
                    .getOrDefault("")
            }
            if (content.isNotBlank()) {
                bibInput = content
                doctorReport = DataDoctorEngine.auditBibliography(content)
                onShowMessage(mtuFileLoadedFormat.format(doctorReport?.totalRecords ?: 0))
            }
        }
    }

    fun copyText(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowMessage(mtuCopiedFormat.format(label))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mobile_thesis_utils_view"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mtu_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThesisUtilTab.entries.forEach { tab ->
                    MinimalFilterPill(
                        label = stringResource(tab.labelRes),
                        selected = activeTab == tab,
                        onClick = { activeTab = tab }
                    )
                }
            }
        }

        when (activeTab) {
            ThesisUtilTab.DATA_DOCTOR -> {
                item(key = "dd_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { filePicker.launch(arrayOf("text/*", "application/x-research-info-systems", "*/*")) },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.mtu_load_file))
                        }
                        TextField(
                            value = bibInput,
                            onValueChange = { bibInput = it },
                            label = { Text(stringResource(R.string.mtu_paste_hint)) },
                            minLines = 4,
                            maxLines = 8,
                            shape = MaterialTheme.shapes.large,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("dd_input").autoFocusFieldOnShow(mobileThesisUtilsViewFirstFieldFocus)
                        )
                        Button(
                            enabled = bibInput.isNotBlank(),
                            shape = MaterialTheme.shapes.large,
                            onClick = { doctorReport = DataDoctorEngine.auditBibliography(bibInput) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dd_audit_button")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.mtu_data_diagnosis))
                        }
                    }
                }
                doctorReport?.let { rep ->
                    item(key = "dd_summary") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = UnimalRadii.dense,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(stringResource(R.string.mtu_health_score, rep.formatDetected), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(stringResource(R.string.mtu_health_score_value, rep.healthScore), style = MaterialTheme.typography.titleMedium.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                                }
                                LinearProgressIndicator(progress = { rep.healthScore / 100f }, modifier = Modifier.fillMaxWidth())
                                Text(
                                    stringResource(R.string.mtu_health_summary, rep.totalRecords, rep.duplicateCount, rep.missingDoiCount, rep.missingAbstractCount, rep.weirdYearCount, rep.mojibakeCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(rep.issues, key = { "ddi_${it.hashCode()}" }) { iss ->
                        Surface(
                            color = if (iss.severity == "KRITIS") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${iss.severity} · ${iss.category}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(iss.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            ThesisUtilTab.CONVERTER -> {
                item(key = "conv_ui") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = bibInput,
                            onValueChange = { bibInput = it },
                            label = { Text(stringResource(R.string.mtu_convert_source_label)) },
                            minLines = 4,
                            maxLines = 8,
                            shape = MaterialTheme.shapes.large,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("RIS", "BIBTEX", "CSV", "APA7").forEach { tgt ->
                                MinimalFilterPill(label = tgt, selected = convertTarget == tgt, onClick = { convertTarget = tgt })
                            }
                        }
                        Button(
                            enabled = bibInput.isNotBlank(),
                            shape = MaterialTheme.shapes.large,
                            onClick = {
                                val (_, recs) = DataDoctorEngine.parseBibRecords(bibInput)
                                convertedOutput = if (recs.isEmpty()) mtuNoValidEntries else DataDoctorEngine.convertRecords(recs, convertTarget)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.mtu_convert_to, convertTarget))
                        }
                        if (convertedOutput.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(0.5.dp, semantic.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(convertedOutput, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                    OutlinedButton(
                                        onClick = { copyText(mtuConvertButtonFormat.format(convertTarget), convertedOutput) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.mtu_copy_result))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ThesisUtilTab.CHECKLIST -> {
                val items = DataDoctorEngine.defaultSkripsiChecklist
                val done = checkedIds.size
                item(key = "chk_progress") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = UnimalRadii.dense,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.mtu_checklist_progress, done, items.size), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            LinearProgressIndicator(progress = { done.toFloat() / items.size.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                items(items, key = { it.id }) { item ->
                    val isChecked = checkedIds.contains(item.id)
                    val dbEntity = dbChecklist.find { it.id == item.id }
                    fun toggle(next: Boolean) {
                        if (toolsVm != null && dbEntity != null) {
                            toolsVm.toggleChecklistItem(dbEntity, next)
                        } else {
                            prefs.edit().putBoolean(item.id, next).apply()
                            localCheckedIds = if (next) localCheckedIds + item.id else localCheckedIds - item.id
                        }
                    }
                    Surface(
                        onClick = { toggle(!isChecked) },
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { next -> toggle(next) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.chapter, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(item.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            ThesisUtilTab.FORMAT_HELPER -> {
                item(key = "fmt_input") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = skripsiDraft,
                            onValueChange = { skripsiDraft = it },
                            label = { Text(stringResource(R.string.mtu_format_draft_hint)) },
                            minLines = 5,
                            maxLines = 10,
                            shape = MaterialTheme.shapes.large,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus()
                        )
                        Button(
                            enabled = skripsiDraft.isNotBlank(),
                            shape = MaterialTheme.shapes.large,
                            onClick = { formatAudit = DataDoctorEngine.auditSkripsiText(skripsiDraft) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.mtu_format_audit_button))
                        }
                    }
                }
                formatAudit?.let { a ->
                    item(key = "fmt_res") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = UnimalRadii.dense,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.mtu_format_counts, a.wordCount, a.estimatedPagesDoubleSpaced), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(stringResource(R.string.mtu_format_chars, a.charCountWithSpaces, a.charCountNoSpaces), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(stringResource(R.string.mtu_format_bab, a.babHeadingsFound.ifEmpty { listOf(stringResource(R.string.mtu_format_none)) }.joinToString(", ")), style = MaterialTheme.typography.bodySmall)
                                Text(stringResource(R.string.mtu_format_tables_figures, a.tableNumbers.ifEmpty { listOf("-") }.joinToString(", "), a.figureNumbers.ifEmpty { listOf("-") }.joinToString(", ")), style = MaterialTheme.typography.bodySmall)
                                (a.babIssues + a.tableIssues + a.figureIssues).forEach { w ->
                                    Text("• $w", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            ThesisUtilTab.ISBN_LOOKUP -> {
                item(key = "isbn_ui") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(R.string.mtu_isbn_intro),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextField(
                            value = isbnInput,
                            onValueChange = { isbnInput = it },
                            label = { Text(stringResource(R.string.mtu_isbn_hint)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("isbn_input").bringFieldIntoViewOnFocus()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = !isbnLoading && isbnInput.isNotBlank(),
                                shape = MaterialTheme.shapes.large,
                                onClick = {
                                    scope.launch {
                                        isbnLoading = true
                                        isbnError = null
                                        DataDoctorEngine.lookupIsbn(isbnInput)
                                            .onSuccess { isbnResult = it }
                                            .onFailure { isbnError = (it as? id.ac.unimal.unimalone.core.AppError)?.userMessage ?: unexpectedErrorDetail }
                                        isbnLoading = false
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                if (isbnLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                else Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.mtu_isbn_search))
                            }
                            OutlinedButton(
                                onClick = { showIsbnScanner = true },
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("isbn_scan_camera_button")
                            ) {
                                Icon(Icons.Outlined.ImageSearch, contentDescription = stringResource(R.string.mtu_isbn_scan_cd), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.mtu_scan), maxLines = 1)
                            }
                        }
                        isbnError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        isbnResult?.let { book ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = UnimalRadii.dense,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(book.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(stringResource(R.string.mtu_book_line, book.authors, book.year.ifBlank { stringResource(R.string.mtu_year_unknown) }, book.publisher), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Button(
                                        onClick = {
                                            onSendToCitation(book)
                                            onShowMessage(mtuIsbnSentMsg)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.FormatQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.mtu_send_to_citation))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showIsbnScanner) {
        ScannerOcrDialog(
            mode = ScannerMode.BARCODE_ISBN_DOI,
            fieldColors = fieldColors,
            onDismiss = { showIsbnScanner = false },
            onConfirmResult = { scanned ->
                isbnInput = scanned
                onShowMessage(mtuIsbnFilledFormat.format(scanned))
            },
            onShowMessage = onShowMessage
        )
    }
}
