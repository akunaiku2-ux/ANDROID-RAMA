/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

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

enum class ThesisUtilTab(val label: String) {
    DATA_DOCTOR("Data Doctor"),
    CONVERTER("Konverter RIS/Bib/CSV"),
    CHECKLIST("Checklist Bab I–V"),
    FORMAT_HELPER("Cek Format Skripsi"),
    ISBN_LOOKUP("Lookup ISBN Buku")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileThesisUtilsView(
    initialTab: ThesisUtilTab = ThesisUtilTab.DATA_DOCTOR,
    fieldColors: TextFieldColors,
    onSendToCitation: (CitationDraft) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val toolsVm = LocalResearchToolsViewModel.current
    val dbChecklist = toolsVm?.thesisChecklist?.collectAsStateWithLifecycle()?.value.orEmpty()
    val prefs = remember(context) { context.getSharedPreferences("unimal_skripsi_checklist", Context.MODE_PRIVATE) }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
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
    var isbnError by remember { mutableStateOf<String?>(null) }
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
                runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty() }
                    .getOrDefault("")
            }
            if (content.isNotBlank()) {
                bibInput = content
                doctorReport = DataDoctorEngine.auditBibliography(content)
                onShowMessage("File dimuat (${doctorReport?.totalRecords ?: 0} entri).")
            }
        }
    }

    fun copyText(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowMessage("$label disalin.")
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
                        label = tab.label,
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Muat File .ris / .bib / .csv")
                        }
                        TextField(
                            value = bibInput,
                            onValueChange = { bibInput = it },
                            label = { Text("Atau tempel isi file RIS, BibTeX, atau CSV") },
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("dd_input")
                        )
                        Button(
                            enabled = bibInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { doctorReport = DataDoctorEngine.auditBibliography(bibInput) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dd_audit_button")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Diagnosa Kesehatan Data")
                        }
                    }
                }
                doctorReport?.let { rep ->
                    item(key = "dd_summary") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Skor Kesehatan (${rep.formatDetected})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${rep.healthScore}/100", style = MaterialTheme.typography.titleMedium.merge(TabularNumericStyle), color = MaterialTheme.colorScheme.primary)
                                }
                                LinearProgressIndicator(progress = { rep.healthScore / 100f }, modifier = Modifier.fillMaxWidth())
                                Text(
                                    "${rep.totalRecords} entri · ${rep.duplicateCount} duplikat · ${rep.missingDoiCount} tanpa DOI · ${rep.missingAbstractCount} tanpa abstrak · ${rep.weirdYearCount} tahun aneh · ${rep.mojibakeCount} mojibake",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(rep.issues, key = { "ddi_${it.hashCode()}" }) { iss ->
                        Surface(
                            color = if (iss.severity == "KRITIS") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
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
                            label = { Text("Tempel referensi RIS / BibTeX / CSV sumber") },
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("RIS", "BIBTEX", "CSV", "APA7").forEach { tgt ->
                                MinimalFilterPill(label = tgt, selected = convertTarget == tgt, onClick = { convertTarget = tgt })
                            }
                        }
                        Button(
                            enabled = bibInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                val (_, recs) = DataDoctorEngine.parseBibRecords(bibInput)
                                convertedOutput = if (recs.isEmpty()) "Tidak ada entri valid terdeteksi." else DataDoctorEngine.convertRecords(recs, convertTarget)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Konversi ke $convertTarget")
                        }
                        if (convertedOutput.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.5.dp, semantic.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(convertedOutput, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                    OutlinedButton(
                                        onClick = { copyText("Konversi $convertTarget", convertedOutput) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salin Hasil")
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Progres Skripsi Bab I–V: $done / ${items.size}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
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
                        shape = RoundedCornerShape(12.dp),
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
                            label = { Text("Tempel draf bab skripsi untuk audit format") },
                            minLines = 5,
                            maxLines = 10,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = skripsiDraft.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { formatAudit = DataDoctorEngine.auditSkripsiText(skripsiDraft) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Audit Kata, Halaman & Penomoran")
                        }
                    }
                }
                formatAudit?.let { a ->
                    item(key = "fmt_res") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${a.wordCount} kata · ±${a.estimatedPagesDoubleSpaced} halaman A4 spasi ganda", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("Karakter: ${a.charCountWithSpaces} (tanpa spasi: ${a.charCountNoSpaces})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("BAB terdeteksi: ${a.babHeadingsFound.ifEmpty { listOf("Belum ada") }.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                Text("Tabel: ${a.tableNumbers.ifEmpty { listOf("-") }.joinToString(", ")} · Gambar: ${a.figureNumbers.ifEmpty { listOf("-") }.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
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
                            "Cari metadata buku resmi melalui Open Library API (tanpa API key, tanpa scraping).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextField(
                            value = isbnInput,
                            onValueChange = { isbnInput = it },
                            label = { Text("ISBN-10 atau ISBN-13 (mis. 9780134685991)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("isbn_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = !isbnLoading && isbnInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                onClick = {
                                    scope.launch {
                                        isbnLoading = true
                                        isbnError = null
                                        DataDoctorEngine.lookupIsbn(isbnInput)
                                            .onSuccess { isbnResult = it }
                                            .onFailure { isbnError = it.message }
                                        isbnLoading = false
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                if (isbnLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                else Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cari ISBN")
                            }
                            OutlinedButton(
                                onClick = { showIsbnScanner = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("isbn_scan_camera_button")
                            ) {
                                Icon(Icons.Outlined.ImageSearch, contentDescription = "Pindai ISBN kamera atau foto", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Scan", maxLines = 1)
                            }
                        }
                        isbnError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        isbnResult?.let { book ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(book.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${book.authors} (${book.year.ifBlank { "t.t." }}) · ${book.publisher}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Button(
                                        onClick = {
                                            onSendToCitation(book)
                                            onShowMessage("Metadata buku dikirim ke Generator Sitasi.")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.FormatQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Kirim ke Generator Sitasi")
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
                onShowMessage("ISBN/DOI terisi: $scanned")
            },
            onShowMessage = onShowMessage
        )
    }
}
