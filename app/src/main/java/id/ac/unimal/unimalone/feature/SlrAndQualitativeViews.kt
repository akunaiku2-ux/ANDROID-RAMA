/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Workspace screening SLR PRISMA dan studio koding kualitatif interaktif — dua alat berat yang langsung nyambung ke penyimpanan lokal dan sampel uji.
 */

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.PublishAiContext
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.CodedDocument
import id.ac.unimal.unimalone.tools.CodingSpan
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.PrismaCounts
import id.ac.unimal.unimalone.tools.PublicationExportEngine
import id.ac.unimal.unimalone.tools.RobJudgment
import id.ac.unimal.unimalone.tools.RegisterSampleHandler
import id.ac.unimal.unimalone.tools.RobStudyRow
import id.ac.unimal.unimalone.tools.SampleAssetsLoader
import id.ac.unimal.unimalone.tools.ScientificPalette
import id.ac.unimal.unimalone.tools.ScreeningDecision
import id.ac.unimal.unimalone.tools.SlrAndQualitativeEngine
import id.ac.unimal.unimalone.tools.SlrRecord
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SlrScreeningToolView(
    incomingRecords: List<SlrRecord>,
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val toolsVm = LocalResearchToolsViewModel.current
    val dbSlrRecords = toolsVm?.slrRecords?.collectAsStateWithLifecycle()?.value.orEmpty()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Screening", "PRISMA 2020", "Cohen's κ", "RoB Plot")
    val records = remember { mutableStateListOf<SlrRecord>().apply { addAll(incomingRecords) } }
    var exportScene by remember { mutableStateOf<ExportFigureScene?>(null) }
    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    // Hydrate from Room v3 and keep newly pushed items from multi-source journal search
    LaunchedEffect(dbSlrRecords) {
        if (dbSlrRecords.isNotEmpty() && records.isEmpty()) {
            records.addAll(dbSlrRecords)
        } else {
            dbSlrRecords.forEach { dbRec ->
                val idx = records.indexOfFirst { it.id == dbRec.id }
                if (idx == -1) records.add(dbRec)
            }
        }
    }
    incomingRecords.forEach { rec ->
        if (records.none { it.id == rec.id }) records.add(rec)
    }

    RegisterSampleHandler(
        toolId = "SLR_PRISMA",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val demo = SampleAssetsLoader.parseSlrDemo(SampleAssetsLoader.readAsset(context, "slr_records_30.json"))
            val sampleTagged = demo.records.map { it.copy(id = "SAMPLE_${it.id}", title = "[Contoh] ${it.title}") }
            records.removeAll { it.id.startsWith("SAMPLE_") }
            records.addAll(sampleTagged)
            isSampleActive = true
        },
        onClearSample = {
            records.removeAll { it.id.startsWith("SAMPLE_") }
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "SLR_PRISMA",
            toolTitle = "SLR & PRISMA 2020",
            category = "Kualitatif, Wawancara & SLR",
            structuredInputs = "Tab=${tabs[tab]}, Total=${records.size}, Include=${records.count { it.decision == ScreeningDecision.INCLUDE }}, Maybe=${records.count { it.decision == ScreeningDecision.MAYBE }}, Exclude=${records.count { it.decision == ScreeningDecision.EXCLUDE }}",
            computedOutputs = "Daftar SLR tersimpan lokal: ${records.size} artikel.",
            rawTextSnippet = records.take(5).joinToString("\n") { "${it.title} (${it.year}) [${it.decision.label}]" }.takeIf { it.isNotBlank() },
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
            tabs.forEachIndexed { i, label ->
                MinimalFilterPill(label = label, selected = tab == i, onClick = { tab = i })
            }
        }

        when (tab) {
            0 -> {
                var risImport by rememberSaveable { mutableStateOf("") }
                var currentIdx by rememberSaveable { mutableIntStateOf(0) }
                val incCount = records.count { it.decision == ScreeningDecision.INCLUDE }
                val maybeCount = records.count { it.decision == ScreeningDecision.MAYBE }
                val excCount = records.count { it.decision == ScreeningDecision.EXCLUDE }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "slr_counts") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatPill("Total: ${records.size}", MaterialTheme.colorScheme.surfaceContainerHigh, Modifier.weight(1f))
                            StatPill("Include: $incCount", semantic.successContainer, Modifier.weight(1f))
                            StatPill("Maybe: $maybeCount", semantic.warningContainer, Modifier.weight(1f))
                            StatPill("Exclude: $excCount", MaterialTheme.colorScheme.errorContainer, Modifier.weight(1f))
                        }
                    }

                    if (records.isNotEmpty()) {
                        val safeIdx = currentIdx.coerceIn(0, records.lastIndex)
                        val rec = records[safeIdx]
                        item(key = "active_card") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, semantic.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${safeIdx + 1} / ${records.size} · ${rec.decision.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(rec.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${rec.authors} (${rec.year})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = rec.abstractText.ifBlank { "Abstrak tidak tersedia dari sumber." },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                val updated = rec.copy(decision = ScreeningDecision.INCLUDE)
                                                records[safeIdx] = updated
                                                toolsVm?.upsertSlrRecord(updated)
                                                if (safeIdx < records.lastIndex) currentIdx = safeIdx + 1
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Include") }
                                        OutlinedButton(
                                            onClick = {
                                                val updated = rec.copy(decision = ScreeningDecision.MAYBE)
                                                records[safeIdx] = updated
                                                toolsVm?.upsertSlrRecord(updated)
                                                if (safeIdx < records.lastIndex) currentIdx = safeIdx + 1
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Maybe") }
                                        OutlinedButton(
                                            onClick = {
                                                val updated = rec.copy(decision = ScreeningDecision.EXCLUDE)
                                                records[safeIdx] = updated
                                                toolsVm?.upsertSlrRecord(updated)
                                                if (safeIdx < records.lastIndex) currentIdx = safeIdx + 1
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Exclude") }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        OutlinedButton(enabled = safeIdx > 0, onClick = { currentIdx = safeIdx - 1 }) { Text("Sebelumnya") }
                                        OutlinedButton(enabled = safeIdx < records.lastIndex, onClick = { currentIdx = safeIdx + 1 }) { Text("Berikutnya") }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "ris_importer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Impor Teks .RIS (atau kirim langsung dari Artikel Jurnal)", style = MaterialTheme.typography.titleSmall)
                            TextField(
                                value = risImport,
                                onValueChange = { risImport = it },
                                minLines = 3,
                                maxLines = 6,
                                placeholder = { Text("TY  - JOUR\nTI  - Judul artikel...\nAU  - Penulis\nPY  - 2024\nER  -") },
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val parsed = SlrAndQualitativeEngine.parseRisToSlr(risImport)
                                    if (parsed.isEmpty()) {
                                        onShowMessage("Tidak ada entri RIS valid ditemukan.")
                                    } else {
                                        records.addAll(parsed)
                                        risImport = ""
                                        onShowMessage("${parsed.size} rekaman ditambahkan ke antrean screening.")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Impor ke Antrean Screening") }
                        }
                    }
                }
            }

            1 -> {
                var idDb by rememberSaveable { mutableStateOf("240") }
                var idOther by rememberSaveable { mutableStateOf("18") }
                var dup by rememberSaveable { mutableStateOf("54") }
                var scr by rememberSaveable { mutableStateOf("204") }
                var excScr by rememberSaveable { mutableStateOf("142") }
                var sought by rememberSaveable { mutableStateOf("62") }
                var notRet by rememberSaveable { mutableStateOf("7") }
                var elig by rememberSaveable { mutableStateOf("55") }
                var excFt by rememberSaveable { mutableStateOf("38") }
                var incl by rememberSaveable { mutableStateOf("17") }

                val counts = PrismaCounts(
                    idDb.toIntOrNull() ?: 0, idOther.toIntOrNull() ?: 0, dup.toIntOrNull() ?: 0,
                    scr.toIntOrNull() ?: 0, excScr.toIntOrNull() ?: 0, sought.toIntOrNull() ?: 0,
                    notRet.toIntOrNull() ?: 0, elig.toIntOrNull() ?: 0, excFt.toIntOrNull() ?: 0,
                    incl.toIntOrNull() ?: 0
                )
                val valid = remember(counts) { SlrAndQualitativeEngine.validatePrisma(counts) }
                val scene = remember(counts) { SlrAndQualitativeEngine.buildPrismaScene(counts) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "prisma_preview") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(10.dp))) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    PublicationExportEngine.drawToCanvas(
                                        drawContext.canvas.nativeCanvas, size.width, size.height,
                                        scene, ScientificPalette.JOURNAL_CRISP
                                    )
                                }
                            }
                            Surface(
                                color = if (valid.isBalanced) semantic.successContainer else semantic.warningContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        if (valid.isBalanced) "Keseimbangan angka PRISMA 2020 valid." else "Perlu diperbaiki:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    valid.issues.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                            Button(
                                onClick = { exportScene = scene },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ekspor PRISMA (SVG / PDF / 300–600 DPI)")
                            }
                        }
                    }

                    item(key = "prisma_inputs") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NumPairRow("Database", idDb, { idDb = it }, "Sumber lain", idOther, { idOther = it }, fieldColors)
                            NumPairRow("Duplikat dihapus", dup, { dup = it }, "Di-screening", scr, { scr = it }, fieldColors)
                            NumPairRow("Eksklusi screening", excScr, { excScr = it }, "Diminta teks penuh", sought, { sought = it }, fieldColors)
                            NumPairRow("Tidak terambil", notRet, { notRet = it }, "Dinilai kelayakan", elig, { elig = it }, fieldColors)
                            NumPairRow("Eksklusi teks penuh", excFt, { excFt = it }, "Studi termasuk", incl, { incl = it }, fieldColors)
                        }
                    }
                }
            }

            2 -> {
                var a by rememberSaveable { mutableStateOf("42") }
                var b by rememberSaveable { mutableStateOf("5") }
                var c by rememberSaveable { mutableStateOf("3") }
                var d by rememberSaveable { mutableStateOf("50") }
                val res = remember(a, b, c, d) {
                    SlrAndQualitativeEngine.computeCohensKappa(a.toIntOrNull() ?: 0, b.toIntOrNull() ?: 0, c.toIntOrNull() ?: 0, d.toIntOrNull() ?: 0)
                }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item(key = "kappa_card") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Kesepakatan 2 Penilai (Cohen's κ)", style = MaterialTheme.typography.titleSmall)
                            NumPairRow("Keduanya Include (a)", a, { a = it }, "P1 Inc / P2 Exc (b)", b, { b = it }, fieldColors)
                            NumPairRow("P1 Exc / P2 Inc (c)", c, { c = it }, "Keduanya Exclude (d)", d, { d = it }, fieldColors)
                            res?.let { k ->
                                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("κ = ${String.format(Locale.US, "%.3f", k.kappa)}", style = MaterialTheme.typography.headlineSmall.merge(TabularNumericStyle).copy(fontWeight = FontWeight.Bold))
                                        Text("Landis & Koch: ${k.interpretation}", style = MaterialTheme.typography.bodySmall)
                                        Text("P(o) = ${String.format(Locale.US, "%.3f", k.observedAgreement)} · P(e) = ${String.format(Locale.US, "%.3f", k.expectedAgreement)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val domains = listOf("D1 Random", "D2 Deviasi", "D3 Missing", "D4 Ukur", "D5 Lapor")
                val rows = remember {
                    mutableStateListOf(
                        RobStudyRow("Studi A (2023)", listOf(RobJudgment.LOW, RobJudgment.LOW, RobJudgment.SOME_CONCERNS, RobJudgment.LOW, RobJudgment.LOW)),
                        RobStudyRow("Studi B (2024)", listOf(RobJudgment.SOME_CONCERNS, RobJudgment.LOW, RobJudgment.HIGH, RobJudgment.SOME_CONCERNS, RobJudgment.LOW))
                    )
                }
                val scene = remember(rows.toList()) { SlrAndQualitativeEngine.buildRobTrafficLightScene(domains, rows) }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "rob_preview") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(10.dp))) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    PublicationExportEngine.drawToCanvas(drawContext.canvas.nativeCanvas, size.width, size.height, scene, ScientificPalette.JOURNAL_CRISP)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { rows.add(RobStudyRow("Studi ${rows.size + 1}", List(5) { RobJudgment.LOW })) }) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Studi")
                                }
                                Button(onClick = { exportScene = scene }, modifier = Modifier.weight(1f)) {
                                    Text("Ekspor Traffic-Light")
                                }
                            }
                        }
                    }
                    items(rows.size, key = { rIdx -> "rob_${rIdx}_${rows[rIdx].studyLabel}" }) { rIdx ->
                        val row = rows[rIdx]
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(row.studyLabel, style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.domainJudgments.forEachIndexed { dIdx, j ->
                                        val chipTextColor = id.ac.unimal.unimalone.design.QuietCarbonInk
                                        Surface(
                                            onClick = {
                                                val next = RobJudgment.entries[(j.ordinal + 1) % RobJudgment.entries.size]
                                                val updated = row.domainJudgments.toMutableList().apply { set(dIdx, next) }
                                                rows[rIdx] = row.copy(domainJudgments = updated)
                                            },
                                            color = Color(j.argb),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("D${dIdx + 1}: ${j.shortCode}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = chipTextColor)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    exportScene?.let { sc ->
        PublicationExportDialog(scene = sc, defaultFileBase = sc.title, onDismiss = { exportScene = null }, onShowMessage = onShowMessage)
    }
}

@Composable
private fun QualitativeStudioView(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) = QualitativeToolsContent(fieldColors, onShowMessage)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QualitativeToolsContent(
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Informan", "Panduan & Memo", "Voice-to-Memo", "Coding & Matrix")

    var memoText by rememberSaveable { mutableStateOf("") }
    var isListening by rememberSaveable { mutableStateOf(false) }
    val docs = remember { mutableStateListOf<CodedDocument>() }
    val toolsVm = LocalResearchToolsViewModel.current
    val dbParticipantCount = toolsVm?.qualParticipants?.collectAsStateWithLifecycle()?.value?.size ?: 0
    val dbCodeCount = toolsVm?.qualCodes?.collectAsStateWithLifecycle()?.value?.size ?: 0

    var isSampleActive by rememberSaveable { mutableStateOf(false) }

    RegisterSampleHandler(
        toolId = "QUALITATIVE",
        isSampleActive = isSampleActive,
        onLoadSample = {
            val interviews = SampleAssetsLoader.parseQualInterviews(SampleAssetsLoader.readAsset(context, "qual_interviews_6.json"))
            memoText = interviews.joinToString("\n\n") { "[${it.id} · ${it.role}] ${it.transcript}" }
            docs.removeAll { it.informantId.startsWith("[Contoh]") }
            interviews.forEach { item ->
                val spans = item.suggestedCodes.mapNotNull { (code, excerpt) ->
                    val start = item.transcript.indexOf(excerpt)
                    if (start >= 0) CodingSpan(start, start + excerpt.length, code, excerpt, "Contoh sintetis") else null
                }
                docs.add(CodedDocument("[Contoh] ${item.id}", item.transcript, spans))
            }
            tab = 3
            isSampleActive = true
        },
        onClearSample = {
            docs.removeAll { it.informantId.startsWith("[Contoh]") }
            memoText = ""
            isSampleActive = false
        }
    )

    PublishAiContext(
        AiContextPayload(
            toolId = "QUALITATIVE",
            toolTitle = "Wawancara & Koding",
            category = "Kualitatif, Wawancara & SLR",
            structuredInputs = "Tab=${tabs[tab]}, Dokumen=${docs.size}, Informan tersimpan=$dbParticipantCount, Kode=$dbCodeCount",
            computedOutputs = "Transkrip/memo panjang ${memoText.length} karakter; ${docs.sumOf { it.spans.size }} segmen terkode.",
            rawTextSnippet = memoText.takeIf { it.isNotBlank() }?.take(2000),
            isSampleData = isSampleActive
        )
    )

    // Android SpeechRecognizer (on-device / system) for Voice-to-Memo
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(Unit) {
        onDispose { recognizer?.destroy() }
    }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            onShowMessage("Izin mikrofon ditolak. Anda tetap dapat menempelkan teks transkrip secara manual.")
        } else {
            onShowMessage("Izin mikrofon aktif. Ketuk Rekam Memo kembali.")
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberSaveableScrollState())
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { i, label ->
                MinimalFilterPill(label = label, selected = tab == i, onClick = { tab = i })
            }
        }

        when (tab) {
            0 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(SlrAndQualitativeEngine.qualitativeGuides, key = { it.design }) { g ->
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(g.design, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Rentang umum: ${g.typicalRange}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("Teknik: ${g.samplingStrategy}", style = MaterialTheme.typography.bodySmall)
                            Text("Kejenuhan data: ${g.saturationPrinciple}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Rujukan: ${g.references}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }

            1 -> {
                val questions = remember { mutableStateListOf("Bagaimana pengalaman utama Anda terkait topik ini?", "Hambatan apa yang paling sering muncul di lapangan?") }
                var newQ by rememberSaveable { mutableStateOf("") }
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "q_builder") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Panduan Wawancara Semi-Terstruktur", style = MaterialTheme.typography.titleSmall)
                            TextField(value = newQ, onValueChange = { newQ = it }, label = { Text("Tambah pertanyaan per tema") }, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                            Button(onClick = { if (newQ.isNotBlank()) { questions.add(newQ.trim()); newQ = "" } }, shape = RoundedCornerShape(10.dp)) { Text("Tambah Pertanyaan") }
                        }
                    }
                    items(questions.size, key = { i -> "q_${i}_${questions[i].hashCode()}" }) { i ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("${i + 1}. ${questions[i]}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }

            2 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item(key = "voice_memo") {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(color = semantic.warningContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Pengingat etik: pastikan Anda telah memperoleh persetujuan (informed consent) sebelum merekam wawancara.", style = MaterialTheme.typography.labelSmall, color = semantic.onWarningContainer, modifier = Modifier.padding(10.dp))
                        }
                        Button(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (!hasPerm) {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    return@Button
                                }
                                if (recognizer == null) {
                                    onShowMessage("Layanan pengenalan suara tidak tersedia di perangkat ini.")
                                    return@Button
                                }
                                if (isListening) {
                                    recognizer.stopListening()
                                    isListening = false
                                } else {
                                    recognizer.setRecognitionListener(object : RecognitionListener {
                                        override fun onReadyForSpeech(params: Bundle?) { isListening = true }
                                        override fun onResults(results: Bundle?) {
                                            val hits = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                                            if (hits.isNotEmpty()) memoText = (memoText + "\n" + hits.first()).trim()
                                            isListening = false
                                        }
                                        override fun onError(error: Int) { isListening = false; onShowMessage("Gagal mengenali suara (kode $error).") }
                                        override fun onBeginningOfSpeech() {}
                                        override fun onRmsChanged(rmsdB: Float) {}
                                        override fun onBufferReceived(buffer: ByteArray?) {}
                                        override fun onEndOfSpeech() { isListening = false }
                                        override fun onPartialResults(partialResults: Bundle?) {}
                                        override fun onEvent(eventType: Int, params: Bundle?) {}
                                    })
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                                    }
                                    recognizer.startListening(intent)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(if (isListening) Icons.Outlined.Stop else Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isListening) "Hentikan Rekaman" else "Rekam Voice-to-Memo")
                        }
                        TextField(value = memoText, onValueChange = { memoText = it }, minLines = 5, maxLines = 10, label = { Text("Transkrip / Catatan Lapangan") }, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            else -> {
                var infId by rememberSaveable { mutableStateOf("P01") }
                var snippet by rememberSaveable { mutableStateOf("") }
                var codeLabel by rememberSaveable { mutableStateOf("Kendala Biaya") }
                var showOcrScanner by rememberSaveable { mutableStateOf(false) }
                val freq = remember(docs.toList()) { SlrAndQualitativeEngine.computeCodeFrequency(docs) }
                val (codes, matrix) = remember(docs.toList()) { SlrAndQualitativeEngine.computeCodeMatrix(docs) }

                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "add_code") {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(value = infId, onValueChange = { infId = it }, label = { Text("ID Informan") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(0.7f))
                                TextField(value = codeLabel, onValueChange = { codeLabel = it }, label = { Text("Label Kode") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1.3f))
                            }
                            TextField(value = snippet, onValueChange = { snippet = it }, minLines = 2, label = { Text("Kutipan kalimat wawancara") }, shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                            OutlinedButton(
                                onClick = { showOcrScanner = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Scan OCR Kuesioner / Catatan Lapangan") }
                            Button(
                                onClick = {
                                    if (snippet.isNotBlank() && codeLabel.isNotBlank()) {
                                        val existingIdx = docs.indexOfFirst { it.informantId == infId.trim() }
                                        val span = CodingSpan(0, snippet.trim().length, codeLabel.trim(), snippet.trim())
                                        if (existingIdx >= 0) {
                                            val prev = docs[existingIdx]
                                            docs[existingIdx] = prev.copy(spans = prev.spans + span)
                                        } else {
                                            docs.add(CodedDocument(infId.trim().ifBlank { "P01" }, snippet.trim(), listOf(span)))
                                        }
                                        snippet = ""
                                        onShowMessage("Segmen berhasil diberi kode \"$codeLabel\".")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Simpan Kode Segmen") }
                        }
                    }

                    if (freq.isNotEmpty()) {
                        item(key = "code_freq") {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Frekuensi Kode Tema", style = MaterialTheme.typography.titleSmall)
                                val maxF = freq.values.maxOrNull()?.coerceAtLeast(1) ?: 1
                                freq.forEach { (label, count) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(label, style = MaterialTheme.typography.bodySmall)
                                            Text("$count", style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(count.toFloat() / maxF.toFloat())
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                                Text("Code Matrix (${matrix.size} informan × ${codes.size} kode)", style = MaterialTheme.typography.labelLarge)
                                matrix.forEach { (inf, rowMap) ->
                                    Text("$inf: " + codes.joinToString(" · ") { c -> "$c=${rowMap[c] ?: 0}" }, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                if (showOcrScanner) {
                    ScannerOcrDialog(
                        mode = ScannerMode.OCR_TABLE_TEXT,
                        fieldColors = fieldColors,
                        onDismiss = { showOcrScanner = false },
                        onConfirmResult = { txt -> snippet = txt },
                        onSendToQualCoding = { txt -> snippet = txt },
                        onShowMessage = onShowMessage
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, bg: Color, modifier: Modifier = Modifier) {
    Surface(color = bg, shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle).copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        }
    }
}

@Composable
private fun NumPairRow(
    l1: String, v1: String, c1: (String) -> Unit,
    l2: String, v2: String, c2: (String) -> Unit,
    fieldColors: TextFieldColors
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextField(value = v1, onValueChange = { c1(it.filter(Char::isDigit)) }, label = { Text(l1) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
        TextField(value = v2, onValueChange = { c2(it.filter(Char::isDigit)) }, label = { Text(l2) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(10.dp), colors = fieldColors, modifier = Modifier.weight(1f))
    }
}
