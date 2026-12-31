/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Tiga alat nulis skripsi dalam satu file: generator sitasi APA/IEEE/dkk, penerjemah kueri Boolean lintas database, sama KWIC/glosarium dwibahasa.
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.tools.AcademicWritingUtils
import id.ac.unimal.unimalone.tools.BooleanSearchTranslator
import id.ac.unimal.unimalone.tools.CitationAndStatsUtils
import id.ac.unimal.unimalone.tools.CitationDocType
import id.ac.unimal.unimalone.tools.CitationDraft
import id.ac.unimal.unimalone.tools.CitationOutputMode
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.tools.CitationStyle
import id.ac.unimal.unimalone.tools.PublicResearchClient
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CitationBuilderEnhancedView(
    initialDraft: CitationDraft?,
    fieldColors: TextFieldColors,
    onOpenScanner: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var doiLookup by rememberSaveable { mutableStateOf("") }
    var isFetching by rememberSaveable { mutableStateOf(false) }
    var showBarcodeScanner by rememberSaveable { mutableStateOf(false) }

    var docType by remember { mutableStateOf(CitationDocType.JOURNAL) }
    var style by remember { mutableStateOf(CitationStyle.APA7) }
    var outputMode by remember { mutableStateOf(CitationOutputMode.BIBLIOGRAPHY) }
    var indonesian by rememberSaveable { mutableStateOf(true) }

    var title by remember(initialDraft) { mutableStateOf(initialDraft?.title.orEmpty()) }
    var authors by remember(initialDraft) { mutableStateOf(initialDraft?.authors.orEmpty()) }
    var year by remember(initialDraft) { mutableStateOf(initialDraft?.year.orEmpty()) }
    var container by remember(initialDraft) { mutableStateOf(initialDraft?.container.orEmpty()) }
    var volume by remember(initialDraft) { mutableStateOf(initialDraft?.volume.orEmpty()) }
    var issue by remember(initialDraft) { mutableStateOf(initialDraft?.issue.orEmpty()) }
    var pages by remember(initialDraft) { mutableStateOf(initialDraft?.pages.orEmpty()) }
    var publisher by remember(initialDraft) { mutableStateOf(initialDraft?.publisher.orEmpty()) }
    var doi by remember(initialDraft) { mutableStateOf(initialDraft?.doi.orEmpty()) }
    var url by remember(initialDraft) { mutableStateOf(initialDraft?.url.orEmpty()) }

    var quoteText by rememberSaveable { mutableStateOf("") }
    var quotePage by rememberSaveable { mutableStateOf("") }

    val savedDrafts = remember { mutableStateListOf<CitationDraft>() }

    val currentDraft = CitationDraft(title, authors, year, container, volume, issue, pages, publisher, doi, url)
    val bibOutput = remember(currentDraft, style, docType, indonesian) {
        CitationAndStatsUtils.formatCitation(currentDraft, style, docType, indonesian)
    }
    val inTextPair = remember(currentDraft, outputMode, quoteText, quotePage, indonesian) {
        CitationAndStatsUtils.formatInTextCitation(currentDraft, outputMode, quoteText, quotePage, indonesian)
    }

    fun copy(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowMessage("$label disalin.")
    }

    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "CITATION",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val items = SampleAssetsLoader.parseCitations(SampleAssetsLoader.readAsset(context, "citations_demo.json"))
            val first = items.firstOrNull()
            if (first != null) {
                docType = first.docType
                title = first.draft.title
                authors = first.draft.authors
                year = first.draft.year
                container = first.draft.container
                volume = first.draft.volume
                issue = first.draft.issue
                pages = first.draft.pages
                publisher = first.draft.publisher
                doi = first.draft.doi
                url = first.draft.url
                savedDrafts.clear()
                savedDrafts.addAll(items.map { it.draft })
                isSampleActive = true
            }
        },
        onClearSample = {
            title = ""; authors = ""; year = ""; container = ""; volume = ""; issue = ""; pages = ""; publisher = ""; doi = ""; url = ""
            quoteText = ""; quotePage = ""
            savedDrafts.clear()
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "CITATION",
            toolTitle = "Generator Sitasi",
            category = "Literatur, Jurnal & Penulisan",
            structuredInputs = "Gaya=${style.label}, Jenis=${docType.label}, Mode=${outputMode.label}, Bahasa=${if (indonesian) "ID" else "EN"}, Saved=${savedDrafts.size}",
            computedOutputs = "Daftar Pustaka:\n$bibOutput\nSitasi Teks: ${inTextPair.first} / ${inTextPair.second}",
            warnings = listOfNotNull("DOI kosong".takeIf { doi.isBlank() }, "Tahun kosong (t.t./n.d.)".takeIf { year.isBlank() }),
            rawTextSnippet = quoteText.takeIf { it.isNotBlank() },
            isSampleData = isSampleActive
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "lookup_row") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tarik Metadata DOI (Crossref) / Scan ISBN", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = doiLookup,
                        onValueChange = { doiLookup = it },
                        placeholder = { Text("10.1016/... atau ISBN") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showBarcodeScanner = true }, modifier = Modifier.size(48.dp).testTag("citation_scan_isbn_button")) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Scan barcode ISBN/DOI")
                    }
                    Button(
                        enabled = !isFetching && doiLookup.isNotBlank(),
                        onClick = {
                            scope.launch {
                                isFetching = true
                                when (val res = PublicResearchClient.fetchCrossrefByDoi(doiLookup.trim())) {
                                    is AppResult.Success -> {
                                        val d = res.data
                                        title = d.title; authors = d.authors; year = d.year
                                        container = d.container; volume = d.volume; issue = d.issue
                                        pages = d.pages; publisher = d.publisher; doi = d.doi; url = d.url
                                        onShowMessage("Metadata DOI berhasil ditarik.")
                                    }
                                    is AppResult.Failure -> onShowMessage(res.error.userMessage)
                                }
                                isFetching = false
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        if (isFetching) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Outlined.Search, contentDescription = "Cari DOI")
                    }
                }
            }
        }

        item(key = "metadata_form") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Jenis Sumber", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CitationDocType.entries.forEach { t ->
                        MinimalFilterPill(label = t.label, selected = docType == t, onClick = { docType = t })
                    }
                }
                TextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                TextField(value = authors, onValueChange = { authors = it }, label = { Text("Penulis (pisahkan dengan ; )") }, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = year, onValueChange = { year = it }, label = { Text("Tahun") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(0.7f))
                    TextField(value = pages, onValueChange = { pages = it }, label = { Text("Hal.") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(0.7f))
                }
                TextField(value = container, onValueChange = { container = it }, label = { Text("Jurnal / Prosiding / Nama Situs") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = volume, onValueChange = { volume = it }, label = { Text("Vol") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                    TextField(value = issue, onValueChange = { issue = it }, label = { Text("No") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                    TextField(value = publisher, onValueChange = { publisher = it }, label = { Text("Penerbit") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1.4f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = doi, onValueChange = { doi = it }, label = { Text("DOI") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                    TextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                }
            }
        }

        item(key = "output_modes") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Bahasa:", style = MaterialTheme.typography.labelMedium)
                    MinimalFilterPill(label = "ID (dkk. / t.t.)", selected = indonesian, onClick = { indonesian = true })
                    MinimalFilterPill(label = "EN (et al. / n.d.)", selected = !indonesian, onClick = { indonesian = false })
                }
                Text("Mode Pengutipan", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CitationOutputMode.entries.forEach { m ->
                        MinimalFilterPill(label = m.label, selected = outputMode == m, onClick = { outputMode = m })
                    }
                }
                if (outputMode == CitationOutputMode.SHORT_QUOTE || outputMode == CitationOutputMode.BLOCK_QUOTE) {
                    TextField(value = quoteText, onValueChange = { quoteText = it }, label = { Text("Teks kutipan asli") }, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = quotePage, onValueChange = { quotePage = it }, label = { Text("Nomor halaman asli (jangan mengarang)") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                }

                if (outputMode == CitationOutputMode.BIBLIOGRAPHY) {
                    Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CitationStyle.entries.forEach { s ->
                            MinimalFilterPill(label = s.label, selected = style == s, onClick = { style = s })
                        }
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(bibOutput, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { copy(style.label, bibOutput) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Salin ${style.label}")
                        }
                        OutlinedButton(
                            onClick = {
                                if (title.isNotBlank()) {
                                    savedDrafts.add(currentDraft)
                                    onShowMessage("Ditambahkan ke daftar batch (${savedDrafts.size}).")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Batch")
                        }
                    }
                } else {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (outputMode == CitationOutputMode.BLOCK_QUOTE) "Format Blok:" else "Format Naratif:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(inTextPair.first, style = MaterialTheme.typography.bodySmall)
                            if (inTextPair.second.isNotBlank()) {
                                HorizontalDivider(thickness = 0.5.dp)
                                Text(if (outputMode == CitationOutputMode.BLOCK_QUOTE) "Catatan:" else "Format Parentetik:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(inTextPair.second, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Button(onClick = { copy(outputMode.label, "${inTextPair.first}\n${inTextPair.second}".trim()) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salin Kutipan")
                    }
                }
            }
        }

        if (savedDrafts.isNotEmpty()) {
            item(key = "batch_export") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Ekspor Gabungan (${savedDrafts.size} sitasi)", style = MaterialTheme.typography.titleSmall)
                    savedDrafts.forEachIndexed { idx, d ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${idx + 1}. ${d.title}", style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.weight(1f))
                            IconButton(onClick = { savedDrafts.removeAt(idx) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus sitasi batch", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copy("Batch APA 7", CitationAndStatsUtils.exportBatch(savedDrafts, CitationStyle.APA7)) }) { Text("Salin .txt APA") }
                        OutlinedButton(onClick = { copy("Batch RIS", CitationAndStatsUtils.exportBatch(savedDrafts, CitationStyle.RIS)) }) { Text("Salin .ris") }
                        OutlinedButton(onClick = { copy("Batch BibTeX", CitationAndStatsUtils.exportBatch(savedDrafts, CitationStyle.BIBTEX)) }) { Text("Salin .bib") }
                    }
                }
            }
        }
    }

    if (showBarcodeScanner) {
        ScannerOcrDialog(
            mode = ScannerMode.BARCODE_ISBN_DOI,
            fieldColors = fieldColors,
            onDismiss = { showBarcodeScanner = false },
            onConfirmResult = { scanned ->
                doiLookup = scanned
                onShowMessage("Kode terdeteksi: $scanned. Ketuk cari untuk menarik metadata.")
            },
            onShowMessage = onShowMessage
        )
    }
}

@Composable
fun BooleanTranslatorView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var rawQuery by remember {
        mutableStateOf("(\"machine learning\" OR \"deep learning\") AND (rice OR paddy*) NOT \"medical\"")
    }
    val results = remember(rawQuery) { BooleanSearchTranslator.translateAll(rawQuery) }

    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "BOOLEAN",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val presets = SampleAssetsLoader.parseBooleanPresets(SampleAssetsLoader.readAsset(context, "boolean_presets.json"))
            val curIdx = presets.indexOfFirst { it.rawQuery == rawQuery }
            val next = presets[(curIdx + 1) % presets.size]
            rawQuery = next.rawQuery
            isSampleActive = true
        },
        onClearSample = {
            rawQuery = ""
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "BOOLEAN",
            toolTitle = "Boolean Translator",
            category = "Literatur, Jurnal & Penulisan",
            structuredInputs = "Kueri master: $rawQuery",
            computedOutputs = results.joinToString("\n") { "${it.db.label}: ${it.query}" },
            warnings = results.flatMap { r -> r.warnings.map { "${r.db.label}: $it" } }.take(6),
            isSampleData = isSampleActive
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "input_query") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Kueri Boolean Master", style = MaterialTheme.typography.titleSmall)
                TextField(
                    value = rawQuery,
                    onValueChange = { rawQuery = it },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    placeholder = { Text("Contoh: (\"climate change\" OR drought) AND yield* NOT review") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("boolean_query_input")
                )
                Text(
                    text = "Mendukung operator AND, OR, NOT, frasa \"...\", wildcard *, dan tanda kurung bertingkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(results, key = { it.db.name }) { res ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(res.db.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(res.db.fieldHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText(res.db.label, res.query))
                                onShowMessage("Kueri ${res.db.label} disalin.")
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin kueri ${res.db.label}")
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(res.query, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                    res.warnings.forEach { w ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp), tint = semantic.warning)
                            Text(w, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AcademicWritingToolView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(0) }
    val tabs = listOf("Cek Gaya & KWIC", "Kamus ID↔EN", "Auto-Caption & Metode")
    var kwicText by rememberSaveable { mutableStateOf("") }
    var kwicKeyword by rememberSaveable { mutableStateOf("") }
    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "WRITING",
        isSampleActive = isSampleActive,
        onLoadSample = {
            kwicText = SampleAssetsLoader.readAsset(context, "kwic_sample_id.txt")
            kwicKeyword = "sintetis"
            activeTab = 0
            isSampleActive = true
        },
        onClearSample = {
            kwicText = ""
            kwicKeyword = ""
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "WRITING",
            toolTitle = "Penulisan Akademik",
            category = "Literatur, Jurnal & Penulisan",
            structuredInputs = "Sub-tab aktif=${tabs[activeTab]}, Panjang=${kwicText.length}",
            computedOutputs = if (kwicText.isNotBlank()) "KWIC aktif untuk kata kunci '$kwicKeyword' (${AcademicWritingUtils.buildKwic(kwicText, kwicKeyword, 5).size} kecocokan)." else "Alat lokal aktif untuk pemeriksaan gaya, KWIC, kamus metodologi ID↔EN, dan auto-caption.",
            rawTextSnippet = kwicText.takeIf { it.isNotBlank() }?.take(1500),
            isSampleData = isSampleActive
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "writing_tabs") {
            Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, label ->
                    MinimalFilterPill(label = label, selected = activeTab == i, onClick = { activeTab = i })
                }
            }
        }

        when (activeTab) {
            0 -> item(key = "style_kwic") {
                val text = kwicText
                val keyword = kwicKeyword
                val tips = remember(text) { AcademicWritingUtils.analyzeAcademicStyle(text) }
                val matches = remember(text, keyword) { AcademicWritingUtils.buildKwic(text, keyword, windowSize = 5) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Catatan etika: alat ini membantu merapikan gaya & konteks kata tanpa menggantikan orisinalitas penulis.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextField(
                        value = text,
                        onValueChange = { kwicText = it },
                        minLines = 4,
                        maxLines = 8,
                        label = { Text("Tempel paragraf / abstrak") },
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (tips.isNotEmpty()) {
                        Text("Saran Bahasa Akademik:", style = MaterialTheme.typography.labelLarge)
                        tips.forEach { t ->
                            Text("• $t", style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (text.length > 20) {
                        Text("Tidak ditemukan masalah gaya informal dasar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                    Text("KWIC Concordance (±5 kata)", style = MaterialTheme.typography.labelLarge)
                    TextField(
                        value = keyword,
                        onValueChange = { kwicKeyword = it },
                        singleLine = true,
                        label = { Text("Kata kunci yang dicari dalam konteks") },
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    matches.take(20).forEach { m ->
                        val annotated = buildAnnotatedString {
                            append(m.leftContext)
                            append(" ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)) {
                                append(m.keyword)
                            }
                            append(" ")
                            append(m.rightContext)
                        }
                        Text("${m.index}. $annotated", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            1 -> {
                item(key = "glossary_search") {
                    var filter by rememberSaveable { mutableStateOf("") }
                    val list = remember(filter) {
                        if (filter.isBlank()) AcademicWritingUtils.glossaryEntries
                        else AcademicWritingUtils.glossaryEntries.filter {
                            it.idTerm.contains(filter, true) || it.enTerm.contains(filter, true) || it.field.contains(filter, true)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = filter,
                            onValueChange = { filter = it },
                            singleLine = true,
                            placeholder = { Text("Cari istilah Indonesia atau Inggris") },
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        list.forEach { g ->
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${g.idTerm} ↔ ${g.enTerm}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${g.field} · ${g.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            2 -> item(key = "auto_caption") {
                var num by rememberSaveable { mutableStateOf("1") }
                var title by rememberSaveable { mutableStateOf("Pertumbuhan PDB Indonesia") }
                var source by rememberSaveable { mutableStateOf("World Bank Open Data (NY.GDP.MKTP.KD.ZG)") }
                var method by rememberSaveable { mutableStateOf("Statistik deskriptif dan plot deret waktu") }
                var sampleN by rememberSaveable { mutableStateOf("") }
                var seed by rememberSaveable { mutableStateOf("42") }
                var english by rememberSaveable { mutableStateOf(false) }
                val (caption, altText, methodsPara) = remember(num, title, source, method, sampleN, seed, english) {
                    AcademicWritingUtils.generateAutoCaption(num, title, source, method, sampleN, seed, english)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MinimalFilterPill(label = "Bahasa Indonesia", selected = !english, onClick = { english = false })
                        MinimalFilterPill(label = "English", selected = english, onClick = { english = true })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = num, onValueChange = { num = it }, label = { Text("No.") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(0.5f))
                        TextField(value = sampleN, onValueChange = { sampleN = it }, label = { Text("n (opsional)") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(0.7f))
                        TextField(value = seed, onValueChange = { seed = it }, label = { Text("Seed") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(0.7f))
                    }
                    TextField(value = title, onValueChange = { title = it }, label = { Text("Judul Gambar/Tabel") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = source, onValueChange = { source = it }, label = { Text("Sumber Data") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    TextField(value = method, onValueChange = { method = it }, label = { Text("Metode / Uji") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())

                    listOf("Caption" to caption, "Alt-Text Aksesibilitas" to altText, "Paragraf Metode" to methodsPara).forEach { (lbl, txt) ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(lbl, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText(lbl, txt))
                                        onShowMessage("$lbl disalin.")
                                    }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin $lbl", modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(txt, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}
