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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.res.stringResource
import com.example.R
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
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import androidx.compose.ui.focus.FocusRequester

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CitationBuilderEnhancedView(
    initialDraft: CitationDraft?,
    fieldColors: TextFieldColors,
    onOpenScanner: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val citationBuilderEnhancedViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val citCopiedFormat = stringResource(R.string.cit_copied_msg)
    val citDoiFetchedMsg = stringResource(R.string.cit_doi_fetched_msg)
    val citBatchAddedFormat = stringResource(R.string.cit_batch_add_msg)
    val citScannedFormat = stringResource(R.string.cit_scanned_code_msg)
    val citBatchApaClip = stringResource(R.string.cit_copy_batch_apa_clip)
    val citBatchRisClip = stringResource(R.string.cit_copy_batch_ris_clip)
    val citBatchBibClip = stringResource(R.string.cit_copy_batch_bib_clip)
    val docTypeResIds = listOf(
        R.string.cit_doc_type_journal, R.string.cit_doc_type_book, R.string.cit_doc_type_thesis,
        R.string.cit_doc_type_proceedings, R.string.cit_doc_type_website, R.string.cit_doc_type_regulation,
        R.string.cit_doc_type_report, R.string.cit_doc_type_interview
    )
    val outputModeResIds = listOf(
        R.string.cit_mode_bibliography, R.string.cit_mode_paraphrase,
        R.string.cit_mode_short_quote, R.string.cit_mode_block_quote
    )

    var doiLookup by rememberSaveable { mutableStateOf("") }
    var isFetching by rememberSaveable { mutableStateOf(false) }
    var showBarcodeScanner by rememberSaveable { mutableStateOf(false) }

    var docTypeOrdinal by rememberSaveable { mutableIntStateOf(CitationDocType.JOURNAL.ordinal) }
    val docType = CitationDocType.entries.getOrElse(docTypeOrdinal) { CitationDocType.JOURNAL }
    var styleOrdinal by rememberSaveable { mutableIntStateOf(CitationStyle.APA7.ordinal) }
    val style = CitationStyle.entries.getOrElse(styleOrdinal) { CitationStyle.APA7 }
    var outputModeOrdinal by rememberSaveable { mutableIntStateOf(CitationOutputMode.BIBLIOGRAPHY.ordinal) }
    val outputMode = CitationOutputMode.entries.getOrElse(outputModeOrdinal) { CitationOutputMode.BIBLIOGRAPHY }
    var indonesian by rememberSaveable { mutableStateOf(true) }

    var title by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.title.orEmpty()) }
    var authors by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.authors.orEmpty()) }
    var year by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.year.orEmpty()) }
    var container by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.container.orEmpty()) }
    var volume by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.volume.orEmpty()) }
    var issue by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.issue.orEmpty()) }
    var pages by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.pages.orEmpty()) }
    var publisher by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.publisher.orEmpty()) }
    var doi by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.doi.orEmpty()) }
    var url by rememberSaveable(initialDraft) { mutableStateOf(initialDraft?.url.orEmpty()) }

    var quoteText by rememberSaveable { mutableStateOf("") }
    var quotePage by rememberSaveable { mutableStateOf("") }

    val savedDrafts = rememberSaveable(
        saver = listSaver<SnapshotStateList<CitationDraft>, List<String>>(
            save = { drafts -> drafts.map { d -> listOf(d.title, d.authors, d.year, d.container, d.volume, d.issue, d.pages, d.publisher, d.doi, d.url) } },
            restore = { saved ->
                mutableStateListOf<CitationDraft>().apply {
                    addAll(saved.map { p -> CitationDraft(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[9]) })
                }
            }
        )
    ) { mutableStateListOf<CitationDraft>() }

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
        onShowMessage(citCopiedFormat.format(label))
    }

    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "CITATION",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val items = SampleAssetsLoader.parseCitations(SampleAssetsLoader.readAsset(context, "citations_demo.json"))
            val first = items.firstOrNull()
            if (first != null) {
                docTypeOrdinal = first.docType.ordinal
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
                Text(stringResource(R.string.cit_fetch_title), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = doiLookup,
                        onValueChange = { doiLookup = it },
                        placeholder = { Text(stringResource(R.string.cit_doi_placeholder)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f).autoFocusFieldOnShow(citationBuilderEnhancedViewFirstFieldFocus)
                    )
                    IconButton(onClick = { showBarcodeScanner = true }, modifier = Modifier.size(48.dp).testTag("citation_scan_isbn_button")) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = stringResource(R.string.cit_scan_cd))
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
                                        onShowMessage(citDoiFetchedMsg)
                                    }
                                    is AppResult.Failure -> onShowMessage(res.error.userMessage)
                                }
                                isFetching = false
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        if (isFetching) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.cit_search_cd))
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
                Text(stringResource(R.string.cit_source_type_label), style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CitationDocType.entries.forEachIndexed { ti, t ->
                        MinimalFilterPill(label = stringResource(docTypeResIds[ti]), selected = docType == t, onClick = { docTypeOrdinal = t.ordinal })
                    }
                }
                TextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.cit_field_title)) }, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                TextField(value = authors, onValueChange = { authors = it }, label = { Text(stringResource(R.string.cit_field_authors)) }, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = year, onValueChange = { year = it }, label = { Text(stringResource(R.string.cit_field_year)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(0.7f).bringFieldIntoViewOnFocus())
                    TextField(value = pages, onValueChange = { pages = it }, label = { Text(stringResource(R.string.cit_field_pages)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(0.7f).bringFieldIntoViewOnFocus())
                }
                TextField(value = container, onValueChange = { container = it }, label = { Text(stringResource(R.string.cit_field_container)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = volume, onValueChange = { volume = it }, label = { Text(stringResource(R.string.cit_field_volume)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                    TextField(value = issue, onValueChange = { issue = it }, label = { Text(stringResource(R.string.cit_field_issue)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                    TextField(value = publisher, onValueChange = { publisher = it }, label = { Text(stringResource(R.string.cit_field_publisher)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1.4f).bringFieldIntoViewOnFocus())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = doi, onValueChange = { doi = it }, label = { Text("DOI") }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                    TextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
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
                    Text(stringResource(R.string.cit_language_label), style = MaterialTheme.typography.labelMedium)
                    MinimalFilterPill(label = stringResource(R.string.cit_lang_id), selected = indonesian, onClick = { indonesian = true })
                    MinimalFilterPill(label = stringResource(R.string.cit_lang_en), selected = !indonesian, onClick = { indonesian = false })
                }
                Text(stringResource(R.string.cit_output_mode_label), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CitationOutputMode.entries.forEachIndexed { mi, m ->
                        MinimalFilterPill(label = stringResource(outputModeResIds[mi]), selected = outputMode == m, onClick = { outputModeOrdinal = m.ordinal })
                    }
                }
                if (outputMode == CitationOutputMode.SHORT_QUOTE || outputMode == CitationOutputMode.BLOCK_QUOTE) {
                    TextField(value = quoteText, onValueChange = { quoteText = it }, label = { Text(stringResource(R.string.cit_quote_text_label)) }, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    TextField(value = quotePage, onValueChange = { quotePage = it }, label = { Text(stringResource(R.string.cit_quote_page_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                }

                if (outputMode == CitationOutputMode.BIBLIOGRAPHY) {
                    Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CitationStyle.entries.forEach { s ->
                            MinimalFilterPill(label = s.label, selected = style == s, onClick = { styleOrdinal = s.ordinal })
                        }
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                        Text(bibOutput, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { copy(style.label, bibOutput) }, shape = MaterialTheme.shapes.medium, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.cit_copy_style, style.label))
                        }
                        OutlinedButton(
                            onClick = {
                                if (title.isNotBlank()) {
                                    savedDrafts.add(currentDraft)
                                    onShowMessage(citBatchAddedFormat.format(savedDrafts.size))
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.cit_batch_button))
                        }
                    }
                } else {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(if (outputMode == CitationOutputMode.BLOCK_QUOTE) R.string.cit_block_format_label else R.string.cit_narrative_format_label), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(inTextPair.first, style = MaterialTheme.typography.bodySmall)
                            if (inTextPair.second.isNotBlank()) {
                                HorizontalDivider(thickness = 0.5.dp)
                                Text(stringResource(if (outputMode == CitationOutputMode.BLOCK_QUOTE) R.string.cit_note_label else R.string.cit_parenthetical_format_label), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(inTextPair.second, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Button(onClick = { copy(outputMode.label, "${inTextPair.first}\n${inTextPair.second}".trim()) }, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.cit_copy_quote_button))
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
                    Text(stringResource(R.string.cit_batch_export_title, savedDrafts.size), style = MaterialTheme.typography.titleSmall)
                    savedDrafts.forEachIndexed { idx, d ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.cit_batch_row, idx + 1, d.title), style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.weight(1f))
                            IconButton(onClick = { savedDrafts.removeAt(idx) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.cit_delete_batch_cd), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copy(citBatchApaClip, CitationAndStatsUtils.exportBatch(savedDrafts, CitationStyle.APA7)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cit_copy_txt_apa)) }
                        OutlinedButton(onClick = { copy(citBatchRisClip, CitationAndStatsUtils.exportBatch(savedDrafts, CitationStyle.RIS)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cit_copy_ris)) }
                        OutlinedButton(onClick = { copy(citBatchBibClip, CitationAndStatsUtils.exportBatch(savedDrafts, CitationStyle.BIBTEX)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.cit_copy_bib)) }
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
                onShowMessage(citScannedFormat.format(scanned))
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
    val booleanTranslatorViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var rawQuery by rememberSaveable {
        mutableStateOf("(\"machine learning\" OR \"deep learning\") AND (rice OR paddy*) NOT \"medical\"")
    }
    val bwQueryCopiedFormat = stringResource(R.string.bw_query_copied_msg)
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
                Text(stringResource(R.string.bw_query_title), style = MaterialTheme.typography.titleSmall)
                TextField(
                    value = rawQuery,
                    onValueChange = { rawQuery = it },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors,
                    placeholder = { Text(stringResource(R.string.bw_query_placeholder)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("boolean_query_input").autoFocusFieldOnShow(booleanTranslatorViewFirstFieldFocus)
                )
                Text(
                    text = stringResource(R.string.bw_query_hint),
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
                                onShowMessage(bwQueryCopiedFormat.format(res.db.label))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.bw_copy_query_cd, res.db.label))
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = MaterialTheme.shapes.medium,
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
    val academicWritingToolViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(0) }
    val tabResIds = listOf(R.string.cw_tab_style, R.string.cw_tab_glossary, R.string.cw_tab_caption)
    val cwCopiedFormat = stringResource(R.string.cit_copied_msg)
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
            structuredInputs = "Sub-tab aktif=${stringResource(tabResIds[activeTab])}, Panjang=${kwicText.length}",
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
                tabResIds.forEachIndexed { i, resId ->
                    MinimalFilterPill(label = stringResource(resId), selected = activeTab == i, onClick = { activeTab = i })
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
                        text = stringResource(R.string.cw_ethics_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextField(
                        value = text,
                        onValueChange = { kwicText = it },
                        minLines = 4,
                        maxLines = 8,
                        label = { Text(stringResource(R.string.cw_paste_paragraph_label)) },
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().autoFocusFieldOnShow(academicWritingToolViewFirstFieldFocus)
                    )
                    if (tips.isNotEmpty()) {
                        Text(stringResource(R.string.cw_style_suggestions), style = MaterialTheme.typography.labelLarge)
                        tips.forEach { t ->
                            Text("• $t", style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (text.length > 20) {
                        Text(stringResource(R.string.cw_no_style_issues), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider(thickness = 0.5.dp)
                    Text(stringResource(R.string.cw_kwic_title), style = MaterialTheme.typography.labelLarge)
                    TextField(
                        value = keyword,
                        onValueChange = { kwicKeyword = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.cw_keyword_label)) },
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus()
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
                            placeholder = { Text(stringResource(R.string.cw_glossary_placeholder)) },
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus()
                        )
                        list.forEach { g ->
                            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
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
                        MinimalFilterPill(label = stringResource(R.string.cw_lang_indonesian), selected = !english, onClick = { english = false })
                        MinimalFilterPill(label = stringResource(R.string.cw_lang_english), selected = english, onClick = { english = true })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(value = num, onValueChange = { num = it }, label = { Text(stringResource(R.string.cw_field_num)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(0.5f).bringFieldIntoViewOnFocus())
                        TextField(value = sampleN, onValueChange = { sampleN = it }, label = { Text(stringResource(R.string.cw_field_sample_n)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(0.7f).bringFieldIntoViewOnFocus())
                        TextField(value = seed, onValueChange = { seed = it }, label = { Text(stringResource(R.string.cw_field_seed)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(0.7f).bringFieldIntoViewOnFocus())
                    }
                    TextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.cw_field_title)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    TextField(value = source, onValueChange = { source = it }, label = { Text(stringResource(R.string.cw_field_source)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                    TextField(value = method, onValueChange = { method = it }, label = { Text(stringResource(R.string.cw_field_method)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())

                    listOf(stringResource(R.string.cw_caption_label) to caption, stringResource(R.string.cw_alt_text_label) to altText, stringResource(R.string.cw_methods_paragraph_label) to methodsPara).forEach { (lbl, txt) ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(lbl, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText(lbl, txt))
                                        onShowMessage(cwCopiedFormat.format(lbl))
                                    }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.cw_copy_noun, lbl), modifier = Modifier.size(16.dp))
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
