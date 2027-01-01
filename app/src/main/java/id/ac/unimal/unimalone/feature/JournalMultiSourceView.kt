/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Layar pencarian jurnal multi-sumber real-time dari OpenAlex, Crossref, arXiv, sampai PubMed lengkap sama filter akses terbuka dan preset kueri asli.
 */

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import com.example.R
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.AiMode
import id.ac.unimal.unimalone.ai.GroundingSource
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.ai.ResearchAiService
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.security.ApiKeyVault
import id.ac.unimal.unimalone.security.ExternalApiKey
import id.ac.unimal.unimalone.tools.AccessStatus
import id.ac.unimal.unimalone.tools.CitationAndStatsUtils
import id.ac.unimal.unimalone.tools.CitationDraft
import id.ac.unimal.unimalone.tools.CitationStyle
import id.ac.unimal.unimalone.tools.JournalSource
import id.ac.unimal.unimalone.tools.MultiSourceArticle
import id.ac.unimal.unimalone.tools.MultiSourceJournalClient
import id.ac.unimal.unimalone.tools.MultiSourceSearchReport
import id.ac.unimal.unimalone.tools.PublisherFilter
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import kotlinx.coroutines.launch
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.ui.focus.FocusRequester

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalMultiSourceView(
    apiKeyVault: ApiKeyVault,
    fieldColors: TextFieldColors,
    onOpenApiKeys: () -> Unit,
    onSendToCitation: (CitationDraft) -> Unit,
    onSendToSlr: (MultiSourceArticle) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val journalMultiSourceViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val aiService = remember { ResearchAiService() }
    val copiedFormat = stringResource(R.string.jou_copied_format)
    val sampleQueryFormat = stringResource(R.string.jou_sample_query_format)
    val queryRequiredMsg = stringResource(R.string.jou_query_required_msg)
    val sourceRequiredMsg = stringResource(R.string.jou_source_required_msg)
    val aiTopicRequiredMsg = stringResource(R.string.jou_ai_topic_required_msg)
    val aiWebFailedMsg = stringResource(R.string.jou_ai_web_failed_msg)
    val bookmarkRemovedMsg = stringResource(R.string.jou_bookmark_removed_msg)
    val bookmarkSavedMsg = stringResource(R.string.jou_bookmark_saved_msg)
    val abstractUnavailableMsg = stringResource(R.string.sqx_abstract_unavailable)
    val summaryFailedFormat = stringResource(R.string.jou_summary_failed_format)
    val networkErrorFallback = stringResource(R.string.jou_network_error_fallback)
    val doiUnavailableMsg = stringResource(R.string.jou_doi_unavailable_msg)
    val unpaywallEmailMsg = stringResource(R.string.jou_unpaywall_email_msg)
    val unpaywallNotFoundMsg = stringResource(R.string.jou_unpaywall_not_found_msg)
    val retractedWarningMsg = stringResource(R.string.jou_retracted_warning_msg)
    val retractionSafeMsg = stringResource(R.string.jou_retraction_safe_msg)
    val sourceLinkUnavailableMsg = stringResource(R.string.jou_source_link_unavailable_msg)
    val orcidReportNoticeFormat = stringResource(R.string.jou_orcid_report_notice_format)

    var query by rememberSaveable { mutableStateOf("") }
    var yearFromText by rememberSaveable { mutableStateOf("") }
    var oaOnly by rememberSaveable { mutableStateOf(false) }
    var selectedPublisherOrdinal by rememberSaveable { mutableIntStateOf(PublisherFilter.ALL.ordinal) }
    val selectedPublisher = PublisherFilter.entries.getOrElse(selectedPublisherOrdinal) { PublisherFilter.ALL }
    var selectedSourcesCsv by rememberSaveable { mutableStateOf("OPENALEX,CROSSREF,DOAJ") }
    val selectedSources = selectedSourcesCsv.split(',').mapNotNull { runCatching { JournalSource.valueOf(it.trim()) }.getOrNull() }.toSet()
        .ifEmpty { setOf(JournalSource.OPENALEX, JournalSource.CROSSREF, JournalSource.DOAJ) }

    var isLoading by rememberSaveable { mutableStateOf(false) }
    var report by remember { mutableStateOf<MultiSourceSearchReport?>(null) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    // AI Web Grounding state
    var showAiWebGrounding by rememberSaveable { mutableStateOf(false) }
    var aiWebLoading by rememberSaveable { mutableStateOf(false) }
    var aiWebAnswer by rememberSaveable { mutableStateOf("") }
    var aiWebSources by remember { mutableStateOf<List<GroundingSource>>(emptyList()) }
    var aiWebError by rememberSaveable { mutableStateOf<String?>(null) }

    // Abstract AI summary dialog state
    var summaryTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var summaryContent by rememberSaveable { mutableStateOf("") }
    var summaryLoading by rememberSaveable { mutableStateOf(false) }

    // ORCID Lookup dialog state
    var showOrcidDialog by rememberSaveable { mutableStateOf(false) }
    var orcidInput by rememberSaveable { mutableStateOf("") }

    // Saved offline bookmarks backed by Room v3 (with local prefs fallback in standalone previews/tests)
    val toolsVm = LocalResearchToolsViewModel.current
    val dbBookmarks = toolsVm?.journalBookmarks?.collectAsStateWithLifecycle()?.value
    val prefs = remember { context.getSharedPreferences("unimal_journal_bookmarks", Context.MODE_PRIVATE) }
    val localSavedIds = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("ids", emptySet()).orEmpty()) } }
    val savedIds = if (dbBookmarks != null) dbBookmarks.map { it.id }.toSet() else localSavedIds.toSet()

    RegisterSampleHandler(
        toolId = "JOURNALS",
        isSampleActive = false,
        onLoadSample = {
            val presets = SampleAssetsLoader.parseLiveQueryPresets(SampleAssetsLoader.readAsset(context, "live_query_presets.json"))
            val curIdx = presets.journals.indexOf(query)
            val nextQuery = presets.journals[(curIdx + 1) % presets.journals.size]
            query = nextQuery
            onShowMessage(sampleQueryFormat.format(nextQuery))
        },
        onClearSample = {
            query = ""
            report = null
            errorText = null
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "JOURNALS",
            toolTitle = "Artikel Jurnal",
            category = "Literatur, Jurnal & Penulisan",
            structuredInputs = "Kata kunci='$query', Sumber=${selectedSources.joinToString { it.label }}, Penerbit=${selectedPublisher.label}, Tahun>=$yearFromText, OA=$oaOnly",
            computedOutputs = report?.let { rep ->
                val top = rep.articles.take(5).joinToString("\n") { "- ${it.title} (${it.year ?: "n.d."}) [sitasi:${it.citedByCount}]" }
                "Total unik: ${rep.articles.size} (mentah ${rep.rawCountBeforeDedup}), Error sumber: ${rep.sourceErrors.keys.joinToString { it.label }.ifBlank { "tidak ada" }}\n$top"
            }.orEmpty(),
            warnings = report?.sourceErrors?.map { "${it.key.label}: ${it.value}" }.orEmpty(),
            rawTextSnippet = report?.articles?.take(3)?.joinToString("\n\n") { "${it.title}: ${it.abstractText.orEmpty()}" }?.takeIf { it.isNotBlank() }
        )
    )

    fun copyText(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowMessage(copiedFormat.format(label))
    }

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) {
            onShowMessage(queryRequiredMsg)
            return
        }
        if (selectedSources.isEmpty()) {
            onShowMessage(sourceRequiredMsg)
            return
        }
        scope.launch {
            isLoading = true
            errorText = null
            val res = MultiSourceJournalClient.searchMultiSource(
                query = q,
                sources = selectedSources,
                publisher = selectedPublisher,
                yearFrom = yearFromText.trim().toIntOrNull(),
                openAccessOnly = oaOnly,
                openAlexKey = apiKeyVault.getKey(ExternalApiKey.OPENALEX_KEY),
                ncbiKey = apiKeyVault.getKey(ExternalApiKey.NCBI_KEY),
                semanticScholarKey = apiKeyVault.getKey(ExternalApiKey.SEMANTIC_SCHOLAR_KEY),
                springerKey = apiKeyVault.getKey(ExternalApiKey.SPRINGER_KEY),
                elsevierKey = apiKeyVault.getKey(ExternalApiKey.ELSEVIER_KEY),
                elsevierInstToken = apiKeyVault.getKey(ExternalApiKey.ELSEVIER_INSTTOKEN)
            )
            report = res
            if (res.articles.isEmpty() && res.sourceErrors.isNotEmpty()) {
                errorText = res.sourceErrors.entries.joinToString("\n") { "• ${it.key.label}: ${it.value}" }
            }
            isLoading = false
        }
    }

    fun runAiWebSearch() {
        val q = query.trim()
        if (q.isEmpty()) {
            onShowMessage(aiTopicRequiredMsg)
            return
        }
        showAiWebGrounding = true
        scope.launch {
            aiWebLoading = true
            aiWebAnswer = ""
            aiWebSources = emptyList()
            aiWebError = null
            try {
                aiService.generateStream(
                    prompt = "Cari literatur ilmiah dan artikel jurnal terbaru yang relevan tentang: \"$q\". " +
                        "Sebutkan judul, penulis, tahun, dan DOI jika memang tersedia di hasil pencarian web. Jangan mengarang DOI atau judul.",
                    mode = AiMode.SEARCH_GROUNDING
                ) { upd ->
                    aiWebAnswer = upd.text
                    aiWebSources = upd.sources
                }
            } catch (e: Exception) {
                aiWebError = aiWebFailedMsg
            } finally {
                aiWebLoading = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "search_controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(UnimalRadii.card)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.jou_query_placeholder)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("multisource_journal_query").autoFocusFieldOnShow(journalMultiSourceViewFirstFieldFocus)
                    )
                    IconButton(
                        onClick = onOpenApiKeys,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = stringResource(R.string.jou_api_keys_cd))
                    }
                }

                Text(stringResource(R.string.jou_sources_label), style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberSaveableScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    JournalSource.entries.forEach { src ->
                        val active = src in selectedSources
                        MinimalFilterPill(
                            label = if (src.requiresKey) "${src.label} *" else src.label,
                            selected = active,
                            onClick = {
                                selectedSourcesCsv = (if (active && selectedSources.size > 1) {
                                    selectedSources - src
                                } else {
                                    selectedSources + src
                                }).joinToString(",") { it.name }
                            }
                        )
                    }
                }

                Text(stringResource(R.string.jou_publisher_filter_label), style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberSaveableScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PublisherFilter.entries.forEach { pub ->
                        MinimalFilterPill(
                            label = pub.label,
                            selected = selectedPublisher == pub,
                            onClick = { selectedPublisherOrdinal = pub.ordinal }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = yearFromText,
                        onValueChange = { if (it.length <= 4) yearFromText = it.filter(Char::isDigit) },
                        placeholder = { Text(stringResource(R.string.jou_year_from_placeholder)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.weight(0.9f).bringFieldIntoViewOnFocus()
                    )
                    MinimalFilterPill(
                        label = stringResource(R.string.jou_open_access),
                        selected = oaOnly,
                        onClick = { oaOnly = !oaOnly }
                    )
                    Surface(
                        onClick = { showOrcidDialog = true },
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ORCID", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { runSearch() },
                        enabled = !isLoading,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("multisource_search_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.jou_search_journals_button))
                        }
                    }
                    OutlinedButton(
                        onClick = { runAiWebSearch() },
                        enabled = !aiWebLoading,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.jou_ai_web_button))
                    }
                }

                if (query.isNotBlank()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MultiSourceJournalClient.buildExternalDeepLinks(query).forEach { portal ->
                            Surface(
                                onClick = {
                                    ExternalIntentHelper.openCampusUrl(context, portal.url, false, allowAnyPublicWebSource = true)
                                },
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(stringResource(R.string.jou_search_in_portal_format, portal.label), style = MaterialTheme.typography.labelSmall)
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAiWebGrounding) {
            item(key = "ai_web_grounding_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(UnimalRadii.dense)
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.jou_grounding_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { showAiWebGrounding = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.jou_close_button)) }
                    }
                    if (aiWebLoading && aiWebAnswer.isBlank()) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else if (aiWebError != null) {
                        Text(aiWebError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(aiWebAnswer, style = MaterialTheme.typography.bodySmall)
                    }
                    if (aiWebSources.isNotEmpty()) {
                        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                        Text(stringResource(R.string.jou_grounding_sources_label), style = MaterialTheme.typography.labelSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            aiWebSources.forEach { src ->
                                Surface(
                                    onClick = {
                                        ExternalIntentHelper.openCampusUrl(context, src.url, false, allowAnyPublicWebSource = true)
                                    },
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = src.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        report?.let { rep ->
            if (rep.notices.isNotEmpty()) {
                item(key = "notices") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rep.notices.forEach { note ->
                            Text(
                                text = stringResource(R.string.jou_notice_row, note),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (rep.sourceErrors.isNotEmpty()) {
                item(key = "source_errors") {
                    Surface(
                        color = semantic.warningContainer,
                        contentColor = semantic.onWarningContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            rep.sourceErrors.forEach { (src, msg) ->
                                Text(stringResource(R.string.jou_source_error_row, src.label, msg), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            item(key = "count_summary") {
                Text(
                    text = stringResource(R.string.jou_articles_count_format, rep.articles.size, rep.rawCountBeforeDedup),
                    style = MaterialTheme.typography.labelMedium.merge(TabularNumericStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(rep.articles, key = { it.id }) { art ->
                val isSaved = art.id in savedIds
                ArticleMultiCard(
                    article = art,
                    isSaved = isSaved,
                    onToggleSave = {
                        if (toolsVm != null) {
                            toolsVm.toggleJournalBookmark(art, isSaved)
                        } else {
                            if (isSaved) localSavedIds.remove(art.id) else localSavedIds.add(art.id)
                            prefs.edit().putStringSet("ids", localSavedIds.toSet()).apply()
                        }
                        onShowMessage(if (isSaved) bookmarkRemovedMsg else bookmarkSavedMsg)
                    },
                    onSummarizeAi = {
                        summaryTitle = art.title
                        if (art.abstractText.isNullOrBlank()) {
                            summaryContent = abstractUnavailableMsg
                            summaryLoading = false
                        } else {
                            summaryContent = ""
                            summaryLoading = true
                            scope.launch {
                                try {
                                    aiService.generateStream(
                                        prompt = "Ringkas secara jujur dan padat hanya berdasarkan abstrak nyata berikut (jangan menambahkan informasi di luar abstrak):\n\nJudul: ${art.title}\nAbstrak: ${art.abstractText}",
                                        mode = AiMode.FAST_LITE
                                    ) { upd ->
                                        summaryContent = upd.text
                                    }
                                } catch (e: Exception) {
                                    summaryContent = summaryFailedFormat.format(networkErrorFallback)
                                } finally {
                                    summaryLoading = false
                                }
                            }
                        }
                    },
                    onUnpaywall = {
                        val doi = art.doi ?: return@ArticleMultiCard onShowMessage(doiUnavailableMsg)
                        val email = apiKeyVault.getKey(ExternalApiKey.UNPAYWALL_EMAIL)
                        if (email.isNullOrBlank()) {
                            onShowMessage(unpaywallEmailMsg)
                            onOpenApiKeys()
                            return@ArticleMultiCard
                        }
                        scope.launch {
                            when (val res = MultiSourceJournalClient.lookupUnpaywallPdf(doi, email)) {
                                is AppResult.Success -> {
                                    val url = res.data
                                    if (url != null) {
                                        ExternalIntentHelper.openCampusUrl(context, url, false, allowAnyPublicWebSource = true)
                                    } else {
                                        onShowMessage(unpaywallNotFoundMsg)
                                    }
                                }
                                is AppResult.Failure -> onShowMessage(res.error.userMessage)
                            }
                        }
                    },
                    onCheckRetraction = {
                        val doi = art.doi ?: return@ArticleMultiCard onShowMessage(doiUnavailableMsg)
                        scope.launch {
                            when (val res = MultiSourceJournalClient.checkRetractionStatus(doi)) {
                                is AppResult.Success -> onShowMessage(if (res.data) retractedWarningMsg else retractionSafeMsg)
                                is AppResult.Failure -> onShowMessage(res.error.userMessage)
                            }
                        }
                    },
                    onSendCitation = {
                        onSendToCitation(
                            CitationDraft(
                                title = art.title,
                                authors = art.authors.joinToString("; "),
                                year = art.year?.toString().orEmpty(),
                                container = art.venue.orEmpty(),
                                publisher = art.publisherName.orEmpty(),
                                doi = art.doi.orEmpty(),
                                url = art.landingUrl.orEmpty()
                            )
                        )
                    },
                    onSendSlr = { onSendToSlr(art) },
                    onCopyBib = {
                        val draft = CitationDraft(
                            title = art.title,
                            authors = art.authors.joinToString("; "),
                            year = art.year?.toString().orEmpty(),
                            container = art.venue.orEmpty(),
                            publisher = art.publisherName.orEmpty(),
                            doi = art.doi.orEmpty(),
                            url = art.landingUrl.orEmpty()
                        )
                        copyText("BibTeX", CitationAndStatsUtils.formatCitation(draft, CitationStyle.BIBTEX))
                    },
                    onCopyRis = {
                        val draft = CitationDraft(
                            title = art.title,
                            authors = art.authors.joinToString("; "),
                            year = art.year?.toString().orEmpty(),
                            container = art.venue.orEmpty(),
                            publisher = art.publisherName.orEmpty(),
                            doi = art.doi.orEmpty(),
                            url = art.landingUrl.orEmpty()
                        )
                        copyText("RIS", CitationAndStatsUtils.formatCitation(draft, CitationStyle.RIS))
                    },
                    onOpenSource = {
                        val url = art.openAccessPdfUrl ?: art.landingUrl
                        if (!url.isNullOrBlank()) {
                            ExternalIntentHelper.openCampusUrl(context, url, false, allowAnyPublicWebSource = true)
                        } else {
                            onShowMessage(sourceLinkUnavailableMsg)
                        }
                    }
                )
            }
        }

        if (errorText != null && report?.articles.isNullOrEmpty()) {
            item(key = "error_box") {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(errorText!!, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { runSearch() }, shape = MaterialTheme.shapes.medium, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.jou_retry_button))
                        }
                    }
                }
            }
        }
    }

    summaryTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { summaryTitle = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.jou_abstract_summary_title), style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (summaryLoading && summaryContent.isBlank()) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(summaryContent, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { summaryTitle = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.jou_close_button)) } }
        )
    }

    if (showOrcidDialog) {
        AlertDialog(
            onDismissRequest = { showOrcidDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.jou_orcid_title), style = MaterialTheme.typography.titleMedium) },
            text = {
                TextField(
                    value = orcidInput,
                    onValueChange = { orcidInput = it },
                    placeholder = { Text("0000-0002-1825-0097") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val id = orcidInput.trim()
                    showOrcidDialog = false
                    scope.launch {
                        isLoading = true
                        when (val res = MultiSourceJournalClient.fetchOrcidWorks(id)) {
                            is AppResult.Success -> {
                                report = MultiSourceSearchReport(res.data, emptyMap(), listOf(orcidReportNoticeFormat.format(id)), res.data.size)
                            }
                            is AppResult.Failure -> onShowMessage(res.error.userMessage)
                        }
                        isLoading = false
                    }
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.jou_orcid_fetch_button)) }
            },
            dismissButton = { TextButton(onClick = { showOrcidDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArticleMultiCard(
    article: MultiSourceArticle,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onSummarizeAi: () -> Unit,
    onUnpaywall: () -> Unit,
    onCheckRetraction: () -> Unit,
    onSendCitation: () -> Unit,
    onSendSlr: () -> Unit,
    onCopyBib: () -> Unit,
    onCopyRis: () -> Unit,
    onOpenSource: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val andOthersSuffix = stringResource(R.string.jou_and_others)
    val citationsFormat = stringResource(R.string.jou_citations_count_format)
    Surface(
        shape = UnimalRadii.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, if (article.isRetracted) MaterialTheme.colorScheme.error else semantic.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleSave, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (isSaved) UnimalIcons.BookmarkAdded else UnimalIcons.BookmarkAdd,
                        contentDescription = stringResource(R.string.jou_bookmark_article_cd),
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (article.isRetracted) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.extraSmall) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.jou_retracted_badge), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            val meta = buildList {
                if (article.authors.isNotEmpty()) add(article.authors.take(3).joinToString(", ") + if (article.authors.size > 3) andOthersSuffix else "")
                article.year?.let { add(it.toString()) }
                article.venue?.let { add(it) }
                if (article.citedByCount > 0) add(citationsFormat.format(article.citedByCount))
            }.joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    color = when (article.accessStatus) {
                        AccessStatus.OPEN_ACCESS, AccessStatus.GREEN_OA -> semantic.successContainer
                        AccessStatus.SUBSCRIPTION -> MaterialTheme.colorScheme.surfaceContainerHigh
                        AccessStatus.UNKNOWN -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = article.accessStatus.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                article.sourcesFoundIn.forEach { src ->
                    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), shape = MaterialTheme.shapes.extraSmall) {
                        Text(src.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                if (article.isApcFree == true) {
                    Surface(color = semantic.successContainer, shape = MaterialTheme.shapes.extraSmall) {
                        Text("APC-Free", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            if (!article.abstractText.isNullOrBlank()) {
                Text(
                    text = article.abstractText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionChip(Icons.Outlined.Summarize, stringResource(R.string.jou_chip_summarize_ai), onSummarizeAi)
                SmallActionChip(Icons.Outlined.FormatQuote, stringResource(R.string.jou_chip_citation), onSendCitation)
                SmallActionChip(Icons.Outlined.ContentCopy, ".bib", onCopyBib)
                SmallActionChip(Icons.Outlined.ContentCopy, ".ris", onCopyRis)
                if (article.doi != null) {
                    SmallActionChip(Icons.Outlined.LockOpen, "Unpaywall", onUnpaywall)
                    SmallActionChip(Icons.Outlined.VerifiedUser, stringResource(R.string.jou_chip_check_retraction), onCheckRetraction)
                }
                SmallActionChip(UnimalIcons.BookmarkAdd, "+ SLR", onSendSlr)
                SmallActionChip(
                    if (article.openAccessPdfUrl != null) Icons.Outlined.PictureAsPdf else Icons.AutoMirrored.Outlined.OpenInNew,
                    if (article.openAccessPdfUrl != null) "PDF OA" else stringResource(R.string.jou_chip_open),
                    onOpenSource
                )
            }
        }
    }
}

@Composable
private fun SmallActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
