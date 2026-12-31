/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Bagian tambahan buat anonimisasi partisipan, matriks framework & triangulasi, serta alignment narrative biar catatan wawancara tetap terjaga privasinya.
 */

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.ConfirmationDialog
import androidx.compose.ui.res.stringResource
import com.example.R
import id.ac.unimal.unimalone.security.ParticipantCrypto
import id.ac.unimal.unimalone.tools.AlignmentMatrixRow
import id.ac.unimal.unimalone.tools.CodedDocument
import id.ac.unimal.unimalone.tools.CodingSpan
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.JointDisplayRow
import id.ac.unimal.unimalone.tools.MixedMethodsDesign
import id.ac.unimal.unimalone.tools.QualMixedExtensions
import id.ac.unimal.unimalone.tools.TriangulationRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Modular UI widgets for P3 Qualitative (L5–L7, Portrait/Co-occurrence) and Mixed Methods (M2/M6/M7).
 */
@Composable
fun ParticipantAnonymizerSection(
    fieldColors: TextFieldColors,
    onSummaryChanged: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val toolsVm = LocalResearchToolsViewModel.current
    var pendingDeleteParticipant by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val participants = toolsVm?.qualParticipants?.collectAsStateWithLifecycle()?.value.orEmpty()
    val semantic = LocalSemanticColors.current

    var realName by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    var consent by rememberSaveable { mutableStateOf(false) }
    var revealRealNames by rememberSaveable { mutableStateOf(false) }
    var transcriptIn by rememberSaveable { mutableStateOf("") }
    var anonymizedOut by rememberSaveable { mutableStateOf("") }

    onSummaryChanged("L7 Informan tersimpan: ${participants.size} (AES-256-GCM)")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = semantic.successContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp), tint = semantic.onSuccessContainer)
                Text(
                    "Nama asli informan dienkripsi AES-256-GCM via Android Keystore sebelum disimpan ke Room.",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.onSuccessContainer
                )
            }
        }
        TextField(value = realName, onValueChange = { realName = it }, label = { Text("Nama asli (akan dienkripsi)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().testTag("qual_l7_realname_input"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(value = role, onValueChange = { role = it }, label = { Text("Peran / Jabatan") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
            TextField(value = date, onValueChange = { date = it }, label = { Text("Tgl wawancara") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = consent, onCheckedChange = { consent = it })
            Text("Informed consent ditandatangani", style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                if (realName.isBlank()) {
                    onShowMessage("Isi nama asli untuk membuat kode anonim.")
                    return@Button
                }
                val nextAlias = QualMixedExtensions.nextParticipantAlias(participants.map { it.aliasCode })
                toolsVm?.saveQualParticipant(
                    aliasCode = nextAlias,
                    role = role,
                    interviewDate = date,
                    consentSigned = consent,
                    realNamePlain = realName,
                    notes = ""
                ) { ok ->
                    onShowMessage(if (ok) "Disimpan sebagai $nextAlias (terenkripsi)." else "Disimpan sebagai $nextAlias; Keystore tidak tersedia untuk enkripsi.")
                }
                realName = ""
                role = ""
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("qual_l7_save_participant_button")
        ) { Text("Tambah Informan Anonim") }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Daftar Informan (${participants.size})", style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = { revealRealNames = !revealRealNames }, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(if (revealRealNames) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (revealRealNames) "Sembunyikan" else "Tampilkan")
            }
        }
        participants.forEach { p ->
            val decrypted = remember(p.realNameEncrypted, revealRealNames) {
                if (revealRealNames && p.realNameEncrypted.isNotBlank()) ParticipantCrypto.decryptRealName(p.realNameEncrypted) else null
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.aliasCode} · ${p.role.ifBlank { "Informan" }}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (revealRealNames) "Nama: ${decrypted ?: "(Terkunci/tidak tersedia)"}" else "Identitas terenkripsi (${if (p.consentSigned) "Consent ✓" else "Belum consent"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { pendingDeleteParticipant = p.id to p.aliasCode }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Hapus ${p.aliasCode}")
                    }
                    pendingDeleteParticipant?.let { pending ->
                        ConfirmationDialog(
                            title = stringResource(R.string.confirm_delete_title),
                            body = stringResource(R.string.confirm_delete_named_body, pending.second),
                            confirmLabel = stringResource(R.string.action_delete),
                            dismissLabel = stringResource(R.string.action_cancel),
                            onConfirm = { pendingDeleteParticipant = null; toolsVm?.deleteQualParticipant(pending.first) },
                            onDismiss = { pendingDeleteParticipant = null },
                            isDestructive = true
                        )
                    }
                }
            }
        }

        TextField(value = transcriptIn, onValueChange = { transcriptIn = it }, minLines = 2, label = { Text("Tempel transkrip untuk anonimisasi otomatis") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        OutlinedButton(
            onClick = {
                val map = participants.mapNotNull { p ->
                    val name = ParticipantCrypto.decryptRealName(p.realNameEncrypted)
                    if (!name.isNullOrBlank()) name to p.aliasCode else null
                }.toMap()
                anonymizedOut = QualMixedExtensions.anonymizeTranscript(transcriptIn, map)
                onShowMessage("Transkrip dianonimkan terhadap ${map.size} entitas nama.")
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Anonimkan Nama dalam Transkrip") }
        if (anonymizedOut.isNotBlank()) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(anonymizedOut, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
    }
}

@Composable
fun FrameworkAndTriangulationSection(
    fieldColors: TextFieldColors,
    onExportScene: (ExportFigureScene) -> Unit,
    onSummaryChanged: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = LocalSemanticColors.current

    var rawDocs by rememberSaveable { mutableStateOf("P01|Biaya|Biaya operasional terlalu tinggi\nP01|Akses|Sinyal internet stabil di kampus\nP02|Biaya|Anggaran riset perlu subsidi\nP02|Akses|Akses jurnal terbatas di rumah") }
    val docs = remember(rawDocs) {
        rawDocs.lineSequence().filter { it.isNotBlank() }.groupBy { it.substringBefore('|').trim().ifBlank { "P01" } }.map { (pid, lines) ->
            val spans = lines.mapNotNull { ln ->
                val parts = ln.split('|', limit = 3)
                if (parts.size >= 3) CodingSpan(0, parts[2].length, parts[1].trim(), parts[2].trim()) else null
            }
            CodedDocument(pid, lines.joinToString("\n"), spans)
        }
    }
    val framework = remember(docs) { QualMixedExtensions.buildFrameworkMatrix(docs) }

    val triRows = remember {
        mutableStateListOf(
            TriangulationRow("Kemudahan Akses", "Informan menyebut cepat di HP", "Waktu tugas < 2 menit", "Log server 98% sukses", "Konvergen")
        )
    }
    var triConstruct by rememberSaveable { mutableStateOf("") }
    var triInt by rememberSaveable { mutableStateOf("") }
    var triObs by rememberSaveable { mutableStateOf("") }
    var triDoc by rememberSaveable { mutableStateOf("") }
    var triStatus by rememberSaveable { mutableStateOf("Konvergen") }

    onSummaryChanged("L5: ${framework.rows.size} informan × ${framework.themes.size} tema; ${QualMixedExtensions.summarizeTriangulation(triRows)}")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("L5 Framework Matrix (Ritchie & Spencer)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        TextField(value = rawDocs, onValueChange = { rawDocs = it }, minLines = 3, label = { Text("Format: P01|Kode|Kutipan") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        framework.rows.forEach { r ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(r.participantId, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    framework.themes.forEach { t ->
                        Text("$t: ${r.summariesByTheme[t].orEmpty().ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val seq = docs.flatMap { d -> d.spans.map { it.codeLabel } }
                    onExportScene(QualMixedExtensions.buildDocumentPortraitScene("Document Portrait Strip", seq))
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Portrait Strip") }
            OutlinedButton(
                onClick = { onExportScene(QualMixedExtensions.buildCodeCooccurrenceScene(docs)) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("Ko-okurensi") }
        }
        Button(
            onClick = {
                scope.launch {
                    val csv = withContext(Dispatchers.Default) { QualMixedExtensions.renderFrameworkMatrixCsv(framework) }
                    val file = withContext(Dispatchers.IO) {
                        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                        File(dir, "framework_matrix_l5.csv").apply { writeText(csv, Charsets.UTF_8) }
                    }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(share, "Ekspor Framework Matrix CSV"))
                    onShowMessage("CSV Framework Matrix siap dibagikan.")
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("qual_l5_export_csv_button")
        ) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ekspor Framework Matrix (CSV)")
        }

        Text("L6 Matriks Triangulasi", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Text(QualMixedExtensions.summarizeTriangulation(triRows), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        TextField(value = triConstruct, onValueChange = { triConstruct = it }, label = { Text("Konstruk") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        TextField(value = triInt, onValueChange = { triInt = it }, label = { Text("Bukti Wawancara") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        TextField(value = triObs, onValueChange = { triObs = it }, label = { Text("Bukti Observasi") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        TextField(value = triDoc, onValueChange = { triDoc = it }, label = { Text("Bukti Dokumen") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Konvergen", "Komplementer", "Divergen").forEach { st ->
                OutlinedButton(
                    onClick = { triStatus = st },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text(if (triStatus == st) "• $st" else st, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
            }
        }
        Button(
            onClick = {
                if (triConstruct.isNotBlank()) {
                    triRows.add(TriangulationRow(triConstruct.trim(), triInt.trim(), triObs.trim(), triDoc.trim(), triStatus))
                    triConstruct = ""; triInt = ""; triObs = ""; triDoc = ""
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Tambah Baris Triangulasi") }
        triRows.forEach { tr ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${tr.construct} [${tr.convergenceStatus}]", style = MaterialTheme.typography.labelLarge)
                    Text("W: ${tr.interviewEvidence} | O: ${tr.observationEvidence} | D: ${tr.documentEvidence}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun AlignmentAndNarrativeSection(
    design: MixedMethodsDesign,
    jointRows: List<JointDisplayRow>,
    fieldColors: TextFieldColors,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val alignRows = remember {
        mutableStateListOf(
            AlignmentMatrixRow("RQ1: Faktor adopsi?", "Kemudahan pakai", "Skala Likert Q1–Q4", "Ceritakan kendala saat pertama memakai sistem.")
        )
    }
    var rq by rememberSaveable { mutableStateOf("") }
    var construct by rememberSaveable { mutableStateOf("") }
    var qItem by rememberSaveable { mutableStateOf("") }
    var iPrompt by rememberSaveable { mutableStateOf("") }
    val narrative = remember(jointRows, design) { QualMixedExtensions.generateIntegrationNarrative(jointRows, design) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("M6 Kisi-Kisi Alignment (Instrumen ↔ Wawancara)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        TextField(value = rq, onValueChange = { rq = it }, label = { Text("Pertanyaan Riset (RQ)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        TextField(value = construct, onValueChange = { construct = it }, label = { Text("Konstruk / Dimensi") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(value = qItem, onValueChange = { qItem = it }, label = { Text("Item Kuanti") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
            TextField(value = iPrompt, onValueChange = { iPrompt = it }, label = { Text("Pertanyaan Kuali") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
        }
        Button(
            onClick = {
                if (construct.isNotBlank()) {
                    alignRows.add(AlignmentMatrixRow(rq.trim(), construct.trim(), qItem.trim(), iPrompt.trim()))
                    rq = ""; construct = ""; qItem = ""; iPrompt = ""
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Tambah Baris Kisi-Kisi") }
        alignRows.forEach { a ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${a.researchQuestion} · ${a.construct}", style = MaterialTheme.typography.labelLarge)
                    Text("QUAN: ${a.quantItem} · QUAL: ${a.interviewPrompt}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text("M7 Narasi Integrasi & Log Divergensi", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(narrative, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                        File(dir, "narasi_integrasi_m7.txt").apply { writeText(narrative, Charsets.UTF_8) }
                    }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(share, "Bagikan Narasi Integrasi"))
                    onShowMessage("Narasi integrasi siap dibagikan.")
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Bagikan Narasi Integrasi (M7)")
        }
    }
}
