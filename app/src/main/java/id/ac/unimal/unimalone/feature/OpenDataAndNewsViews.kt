/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Layar data terbuka (World Bank, BPS, WHO, Open-Meteo) plus pembaca feed berita RSS dengan kartu transparansi sumber biar semuanya jelas asal-usulnya.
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.res.stringResource
import com.example.R
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ac.unimal.unimalone.ai.AiMode
import id.ac.unimal.unimalone.ai.ResearchAiService
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.security.ApiKeyVault
import id.ac.unimal.unimalone.security.ExternalApiKey
import id.ac.unimal.unimalone.tools.BpsItem
import id.ac.unimal.unimalone.tools.DataSeriesResult
import id.ac.unimal.unimalone.tools.DataTransparencyMeta
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.IndicatorPreset
import id.ac.unimal.unimalone.tools.NewsFeedItem
import id.ac.unimal.unimalone.tools.NewsFeedSource
import id.ac.unimal.unimalone.tools.OpenDataExtendedClient
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.tools.OpenDatasetEntry
import id.ac.unimal.unimalone.tools.PublicationExportEngine
import id.ac.unimal.unimalone.tools.RssFeedClient
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import id.ac.unimal.unimalone.tools.WhoIndicatorEntry
import kotlinx.coroutines.launch
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow
import androidx.compose.ui.focus.FocusRequester

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenDataExtendedHubView(
    apiKeyVault: ApiKeyVault,
    fieldColors: TextFieldColors,
    onOpenApiKeys: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val openDataExtendedHubViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val aiService = remember { ResearchAiService() }
    val samplePresetFormat = stringResource(R.string.odx_sample_preset_format)
    val wbFallbackCode = stringResource(R.string.odx_wb_fallback_code)
    val wbFallbackLabel = stringResource(R.string.odx_wb_fallback_label)
    val wbCodeCopiedFormat = stringResource(R.string.odx_wb_code_copied_format)
    val wbCodeClipLabel = stringResource(R.string.odx_wb_code_clip_label)
    val aiIndicatorFailedFormat = stringResource(R.string.odx_ai_failed_format)
    val unexpectedErrorDetail = stringResource(R.string.error_unexpected_detail)

    var sourceTab by rememberSaveable { mutableIntStateOf(0) }
    val tabResIds = listOf(R.string.odx_tab_worldbank, R.string.odx_tab_wb_search, R.string.odx_tab_bps, R.string.odx_tab_who, R.string.odx_tab_datago, R.string.odx_tab_meteo, R.string.odx_tab_ai)

    RegisterSampleHandler(
        toolId = "OPEN_DATA",
        isSampleActive = false,
        onLoadSample = {
            val presets = SampleAssetsLoader.parseLiveQueryPresets(SampleAssetsLoader.readAsset(context, "live_query_presets.json"))
            val wb = presets.worldBank.firstOrNull()
            sourceTab = 0
            onShowMessage(samplePresetFormat.format(wb?.code ?: wbFallbackCode, wb?.label ?: wbFallbackLabel, presets.bpsDomainGuide))
        },
        onClearSample = {
            sourceTab = 0
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "OPEN_DATA",
            toolTitle = "Data Terbuka",
            category = "Data Terbuka, Berita & Peta Riset",
            structuredInputs = "Sumber aktif=${stringResource(tabResIds[sourceTab])}, BPS Key=${if (apiKeyVault.hasKey(ExternalApiKey.BPS_KEY)) "terpasang" else "belum diisi"}",
            computedOutputs = "Tab sumber aktif: ${stringResource(tabResIds[sourceTab])}. Pastikan memverifikasi periode data dan sitasi resmi sumber."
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
            tabResIds.forEachIndexed { idx, resId ->
                MinimalFilterPill(label = stringResource(resId), selected = sourceTab == idx, onClick = { sourceTab = idx })
            }
        }

        when (sourceTab) {
            0 -> OpenDataSearchToolView(fieldColors = fieldColors, onShowMessage = onShowMessage)

            1 -> {
                var kw by rememberSaveable { mutableStateOf("poverty") }
                var loading by rememberSaveable { mutableStateOf(false) }
                var err by rememberSaveable { mutableStateOf<String?>(null) }
                var results by remember { mutableStateOf<List<IndicatorPreset>>(emptyList()) }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "wb_cat_search") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextField(value = kw, onValueChange = { kw = it }, placeholder = { Text(stringResource(R.string.odx_wb_search_placeholder)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).autoFocusFieldOnShow(openDataExtendedHubViewFirstFieldFocus))
                            Button(
                                enabled = !loading && kw.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        loading = true; err = null
                                        when (val r = OpenDataExtendedClient.searchWorldBankIndicatorCatalog(kw)) {
                                            is AppResult.Success -> results = r.data
                                            is AppResult.Failure -> err = r.error.userMessage
                                        }
                                        loading = false
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.odx_wb_search_cd))
                            }
                        }
                    }
                    if (err != null) item(key = "wb_cat_err") { Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    items(results, key = { it.code }) { ind ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(ind.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(stringResource(R.string.odx_wb_code_format, ind.code), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(wbCodeClipLabel, ind.code))
                                    onShowMessage(wbCodeCopiedFormat.format(ind.code))
                                }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.odx_copy_indicator_cd))
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                var selectedDomain by rememberSaveable { mutableStateOf("1100") }
                var kw by rememberSaveable { mutableStateOf("kemiskinan") }
                var modeTable by rememberSaveable { mutableStateOf(false) }
                var loading by rememberSaveable { mutableStateOf(false) }
                var err by rememberSaveable { mutableStateOf<String?>(null) }
                var itemsList by remember { mutableStateOf<List<BpsItem>>(emptyList()) }
                val hasKey = apiKeyVault.hasKey(ExternalApiKey.BPS_KEY)

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "bps_card") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(UnimalRadii.card).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.odx_bps_title), style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = onOpenApiKeys, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(if (hasKey) R.string.odx_bps_key_active else R.string.odx_bps_key_set))
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OpenDataExtendedClient.bpsDomains.forEach { (code, name) ->
                                    MinimalFilterPill(label = "$code $name", selected = selectedDomain == code, onClick = { selectedDomain = code })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MinimalFilterPill(label = stringResource(R.string.odx_bps_mode_releases), selected = !modeTable, onClick = { modeTable = false })
                                MinimalFilterPill(label = stringResource(R.string.odx_bps_mode_tables), selected = modeTable, onClick = { modeTable = true })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(value = kw, onValueChange = { kw = it }, label = { Text(stringResource(R.string.odx_bps_keyword_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                                Button(
                                    enabled = !loading,
                                    onClick = {
                                        scope.launch {
                                            loading = true; err = null
                                            val key = apiKeyVault.getKey(ExternalApiKey.BPS_KEY)
                                            val res = if (modeTable) OpenDataExtendedClient.searchBpsStaticTables(selectedDomain, kw, key)
                                            else OpenDataExtendedClient.searchBpsPressReleases(selectedDomain, kw, key)
                                            when (res) {
                                                is AppResult.Success -> itemsList = res.data
                                                is AppResult.Failure -> err = res.error.userMessage
                                            }
                                            loading = false
                                        }
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    else Text(stringResource(R.string.odx_search_button))
                                }
                            }
                        }
                    }
                    if (err != null) item(key = "bps_err") {
                        Surface(color = semantic.warningContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                            Text(err!!, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                    }
                    items(itemsList, key = { it.id }) { b ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(b.title, style = MaterialTheme.typography.titleSmall)
                                if (b.subtitle.isNotBlank()) Text(b.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.odx_bps_domain_row_format, selectedDomain, b.updated), style = MaterialTheme.typography.labelSmall)
                                    TextButton(onClick = { ExternalIntentHelper.openCampusUrl(context, b.webUrl, false, allowAnyPublicWebSource = true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(stringResource(R.string.odx_bps_open_button))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                var kw by rememberSaveable { mutableStateOf("Malaria") }
                var loading by rememberSaveable { mutableStateOf(false) }
                var err by rememberSaveable { mutableStateOf<String?>(null) }
                var list by remember { mutableStateOf<List<WhoIndicatorEntry>>(emptyList()) }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "who_input") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextField(value = kw, onValueChange = { kw = it }, label = { Text(stringResource(R.string.odx_who_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                            Button(
                                enabled = !loading && kw.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        loading = true; err = null
                                        when (val r = OpenDataExtendedClient.searchWhoIndicators(kw)) {
                                            is AppResult.Success -> list = r.data
                                            is AppResult.Failure -> err = r.error.userMessage
                                        }
                                        loading = false
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(stringResource(R.string.odx_search_button)) }
                        }
                    }
                    if (err != null) item(key = "who_err") { Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    items(list, key = { it.code }) { w ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(w.name, style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(R.string.odx_who_code_format, w.code), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            4 -> {
                var kw by rememberSaveable { mutableStateOf("stunting aceh") }
                var loading by rememberSaveable { mutableStateOf(false) }
                var err by rememberSaveable { mutableStateOf<String?>(null) }
                var list by remember { mutableStateOf<List<OpenDatasetEntry>>(emptyList()) }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "dg_input") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextField(value = kw, onValueChange = { kw = it }, label = { Text(stringResource(R.string.odx_dg_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
                            Button(
                                enabled = !loading && kw.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        loading = true; err = null
                                        when (val r = OpenDataExtendedClient.searchDataGoId(kw)) {
                                            is AppResult.Success -> list = r.data
                                            is AppResult.Failure -> err = r.error.userMessage
                                        }
                                        loading = false
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(stringResource(R.string.odx_search_button)) }
                        }
                    }
                    if (err != null) item(key = "dg_err") { Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    items(list, key = { it.id }) { ds ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ds.title, style = MaterialTheme.typography.titleSmall)
                                Text(ds.organization, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                if (ds.summary.isNotBlank()) Text(ds.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { ExternalIntentHelper.openCampusUrl(context, ds.webUrl, false, allowAnyPublicWebSource = true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.odx_open_official_page_button))
                                }
                            }
                        }
                    }
                }
            }

            5 -> {
                var locIndex by rememberSaveable { mutableIntStateOf(0) }
                val loc = OpenDataExtendedClient.climateLocations.getOrElse(locIndex) { OpenDataExtendedClient.climateLocations.first() }
                var rain by rememberSaveable { mutableStateOf(true) }
                var loading by rememberSaveable { mutableStateOf(false) }
                var series by remember { mutableStateOf<DataSeriesResult?>(null) }
                var err by rememberSaveable { mutableStateOf<String?>(null) }
                var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "meteo_ctrl") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(UnimalRadii.card).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(stringResource(R.string.odx_climate_title), style = MaterialTheme.typography.titleSmall)
                            Row(modifier = Modifier.horizontalScroll(rememberSaveableScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OpenDataExtendedClient.climateLocations.forEach { l ->
                                    MinimalFilterPill(label = l.name, selected = loc == l, onClick = { locIndex = OpenDataExtendedClient.climateLocations.indexOf(l) })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MinimalFilterPill(label = stringResource(R.string.odx_rainfall_label), selected = rain, onClick = { rain = true })
                                MinimalFilterPill(label = stringResource(R.string.odx_temperature_label), selected = !rain, onClick = { rain = false })
                            }
                            Button(
                                enabled = !loading,
                                onClick = {
                                    scope.launch {
                                        loading = true; err = null
                                        when (val r = OpenDataExtendedClient.fetchOpenMeteoAnnualSeries(loc, 2015, 2024, rain)) {
                                            is AppResult.Success -> series = r.data
                                            is AppResult.Failure -> err = r.error.userMessage
                                        }
                                        loading = false
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text(stringResource(R.string.odx_climate_fetch_button))
                            }
                        }
                    }
                    if (err != null) item(key = "meteo_err") { Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    series?.let { s ->
                        item(key = "meteo_chart") {
                            val meta = DataTransparencyMeta(
                                sourceName = "Open-Meteo Historical Weather API",
                                indicatorCode = s.indicatorCode,
                                yearRange = "${s.points.firstOrNull()?.year ?: ""}–${s.points.lastOrNull()?.year ?: ""}",
                                accessDate = OpenDataExtendedClient.todayIso(),
                                webUrl = "https://open-meteo.com/en/docs/historical-weather-api"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PublicationTimeSeriesChart(
                                    title = s.indicatorName,
                                    subtitle = s.countryName,
                                    sourceText = meta.citationText(),
                                    primaryLabel = s.countryName,
                                    primaryPoints = s.points,
                                    chartMode = if (rain) PublicationChartMode.BAR else PublicationChartMode.LINE
                                )
                                Button(
                                    onClick = {
                                        exportScene = PublicationExportEngine.buildTimeSeriesScene(
                                            title = s.indicatorName,
                                            subtitle = s.countryName,
                                            sourceFootnote = meta.citationText(),
                                            primaryLabel = s.countryName,
                                            primaryPoints = s.points,
                                            asBar = rain
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.odx_export_series_button))
                                }
                                TransparencyCard(meta = meta, onShowMessage = onShowMessage)
                            }
                        }
                    }
                }
                exportScene?.let { sc ->
                    PublicationExportDialog(sc, "iklim_${loc.name}", { exportScene = null }, onShowMessage)
                }
            }

            else -> {
                var prompt by rememberSaveable { mutableStateOf("data kemiskinan Aceh 5 tahun terakhir") }
                var loading by rememberSaveable { mutableStateOf(false) }
                var output by rememberSaveable { mutableStateOf("") }
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "ai_ind") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(UnimalRadii.card).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(stringResource(R.string.odx_ai_assistant_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.odx_ai_assistant_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextField(value = prompt, onValueChange = { prompt = it }, label = { Text(stringResource(R.string.odx_ai_prompt_label)) }, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                            Button(
                                enabled = !loading && prompt.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        loading = true; output = ""
                                        try {
                                            aiService.generateStream(
                                                prompt = "Usulkan kandidat kata kunci pencarian dan kode indikator World Bank/BPS/WHO untuk kebutuhan berikut: \"$prompt\". Jangan pernah mengarang angka statistik; hanya sarankan kata kunci, nama sumber resmi, dan kandidat kode indikator untuk dicek langsung ke API.",
                                                mode = AiMode.FAST_LITE
                                            ) { output = it.text }
                                        } catch (e: Exception) {
                                            output = aiIndicatorFailedFormat.format(unexpectedErrorDetail)
                                        } finally {
                                            loading = false
                                        }
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Lightbulb, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.odx_ai_suggest_button))
                            }
                            if (loading && output.isBlank()) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            if (output.isNotBlank()) Text(output, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransparencyCard(meta: DataTransparencyMeta, onShowMessage: (String) -> Unit) {
    val context = LocalContext.current
    val citationClipLabel = stringResource(R.string.odx_citation_clip_label)
    val citationCopiedMsg = stringResource(R.string.odx_citation_copied_msg)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.odx_transparency_title), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            Text(stringResource(R.string.odx_transparency_source_format, meta.sourceName, meta.indicatorCode), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.odx_transparency_range_format, meta.yearRange, meta.accessDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(citationClipLabel, meta.citationText()))
                    onShowMessage(citationCopiedMsg)
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.odx_copy_citation_button)) }
                TextButton(onClick = { ExternalIntentHelper.openCampusUrl(context, meta.webUrl, false, allowAnyPublicWebSource = true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.odx_original_source_button))
                }
            }
        }
    }
}

@Composable
fun ResearchNewsRssView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val researchNewsRssViewFirstFieldFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()

    val loadingFeedFormat = stringResource(R.string.nrx_loading_feed_format)
    val feedAddedFormat = stringResource(R.string.nrx_feed_added_format)
    val feedInvalidMsg = stringResource(R.string.nrx_feed_invalid_msg)
    val feeds = rememberSaveable(
        saver = listSaver<SnapshotStateList<NewsFeedSource>, String>(
            save = { list -> list.map { fd -> listOf(fd.id, fd.name, fd.url, fd.category).joinToString("\u0002") } },
            restore = { saved ->
                mutableStateListOf<NewsFeedSource>().apply {
                    addAll(saved.mapNotNull { entry ->
                        val fld = entry.split("\u0002")
                        if (fld.size == 4) NewsFeedSource(fld[0], fld[1], fld[2], fld[3]) else null
                    })
                    if (isEmpty()) addAll(RssFeedClient.defaultFeeds)
                }
            }
        )
    ) { mutableStateListOf<NewsFeedSource>().apply { addAll(RssFeedClient.defaultFeeds) } }
    var selectedFeedId by rememberSaveable { mutableStateOf(RssFeedClient.defaultFeeds.first().id) }
    val selectedFeed = feeds.firstOrNull { it.id == selectedFeedId } ?: feeds.first()
    var items by remember { mutableStateOf<List<NewsFeedItem>>(emptyList()) }
    var loading by rememberSaveable { mutableStateOf(false) }
    var err by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    fun load(feed: NewsFeedSource) {
        scope.launch {
            loading = true; err = null
            when (val r = RssFeedClient.fetchFeed(feed)) {
                is AppResult.Success -> items = r.data
                is AppResult.Failure -> {
                    items = emptyList()
                    err = r.error.userMessage
                }
            }
            loading = false
        }
    }

    LaunchedEffect(selectedFeed) {
        load(selectedFeed)
    }

    RegisterSampleHandler(
        toolId = "NEWS_RSS",
        isSampleActive = false,
        onLoadSample = {
            val presets = SampleAssetsLoader.parseLiveQueryPresets(SampleAssetsLoader.readAsset(context, "live_query_presets.json"))
            val targetId = presets.rssPresetIds.firstOrNull()
            val feed = feeds.firstOrNull { it.id == targetId } ?: feeds.first()
            selectedFeedId = feed.id
            load(feed)
            onShowMessage(loadingFeedFormat.format(feed.name))
        },
        onClearSample = {
            items = emptyList()
            err = null
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "NEWS_RSS",
            toolTitle = "Berita & RSS Riset",
            category = "Data Terbuka, Berita & Peta Riset",
            structuredInputs = "Feed=${selectedFeed.name}, Item dimuat=${items.size}",
            computedOutputs = items.take(5).joinToString("\n") { "- ${it.title} (${it.publishedAt})" },
            warnings = listOfNotNull(err),
            rawTextSnippet = items.take(3).joinToString("\n\n") { "${it.title}: ${it.summary}" }.takeIf { it.isNotBlank() }
        )
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberSaveableScrollState())
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            feeds.forEach { f ->
                MinimalFilterPill(label = f.name, selected = selectedFeed == f, onClick = { selectedFeedId = f.id })
            }
            IconButton(onClick = { showAddDialog = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.nrx_add_feed_cd))
            }
            IconButton(onClick = { load(selectedFeed) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.nrx_reload_cd))
            }
        }

        val currentErr = err
        if (loading) {
            Row(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        } else if (currentErr != null) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(currentErr, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { load(selectedFeed) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.jou_retry_button)) }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items, key = { "${it.sourceName}_${it.link.ifBlank { it.title }}" }) { article ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.75.dp, semantic.hairline),
                        shape = UnimalRadii.dense,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("${article.sourceName} · ${article.publishedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(article.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            if (article.summary.isNotBlank()) {
                                Text(article.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { ExternalIntentHelper.openCampusUrl(context, article.link, false, allowAnyPublicWebSource = true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.nrx_read_full_article_button))
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by rememberSaveable { mutableStateOf("") }
        var url by rememberSaveable { mutableStateOf("https://") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.nrx_add_feed_dialog_title), style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.nrx_media_name_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().autoFocusFieldOnShow(researchNewsRssViewFirstFieldFocus))
                    TextField(value = url, onValueChange = { url = it }, label = { Text(stringResource(R.string.nrx_feed_url_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && url.startsWith("https://")) {
                        val f = NewsFeedSource("custom-${feeds.size}", name.trim(), url.trim(), "Kustom")
                        feeds.add(f)
                        selectedFeedId = f.id
                        showAddDialog = false
                        onShowMessage(feedAddedFormat.format(f.name))
                    } else {
                        onShowMessage(feedInvalidMsg)
                    }
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.nrx_add_button)) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}
