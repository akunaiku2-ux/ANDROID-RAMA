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
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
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
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus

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
    val nameRequiredMsg = stringResource(R.string.qlx_name_required_msg)
    val participantSavedEncryptedFormat = stringResource(R.string.qlx_participant_saved_encrypted_format)
    val participantSavedPlainFormat = stringResource(R.string.qlx_participant_saved_plain_format)
    val transcriptAnonymizedFormat = stringResource(R.string.qlx_transcript_anonymized_msg_format)

    onSummaryChanged("L7 Informan tersimpan: ${participants.size} (AES-256-GCM)")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = semantic.successContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp), tint = semantic.onSuccessContainer)
                Text(
                    stringResource(R.string.qlx_encryption_banner),
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.onSuccessContainer
                )
            }
        }
        TextField(value = realName, onValueChange = { realName = it }, label = { Text(stringResource(R.string.qlx_real_name_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().testTag("qual_l7_realname_input").bringFieldIntoViewOnFocus())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(value = role, onValueChange = { role = it }, label = { Text(stringResource(R.string.qlx_role_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
            TextField(value = date, onValueChange = { date = it }, label = { Text(stringResource(R.string.qlx_interview_date_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = consent, onCheckedChange = { consent = it })
            Text(stringResource(R.string.qlx_consent_signed), style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = {
                if (realName.isBlank()) {
                    onShowMessage(nameRequiredMsg)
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
                    onShowMessage(if (ok) participantSavedEncryptedFormat.format(nextAlias) else participantSavedPlainFormat.format(nextAlias))
                }
                realName = ""
                role = ""
            },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("qual_l7_save_participant_button")
        ) { Text(stringResource(R.string.qlx_add_participant_button)) }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.qlx_participant_list_title_format, participants.size), style = MaterialTheme.typography.titleSmall)
            OutlinedButton(onClick = { revealRealNames = !revealRealNames }, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(if (revealRealNames) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(if (revealRealNames) R.string.qlx_hide else R.string.qlx_show))
            }
        }
        participants.forEach { p ->
            val decrypted = remember(p.realNameEncrypted, revealRealNames) {
                if (revealRealNames && p.realNameEncrypted.isNotBlank()) ParticipantCrypto.decryptRealName(p.realNameEncrypted) else null
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large, border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${p.aliasCode} · ${p.role.ifBlank { stringResource(R.string.qlx_default_role) }}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (revealRealNames) stringResource(R.string.qlx_real_name_format, decrypted ?: stringResource(R.string.qlx_name_locked)) else stringResource(R.string.qlx_identity_encrypted_format, stringResource(if (p.consentSigned) R.string.qlx_consent_signed_short else R.string.qlx_consent_unsigned_short)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { pendingDeleteParticipant = p.id to p.aliasCode }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.qlx_delete_participant_cd_format, p.aliasCode))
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

        TextField(value = transcriptIn, onValueChange = { transcriptIn = it }, minLines = 2, label = { Text(stringResource(R.string.qlx_transcript_anonymize_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
        OutlinedButton(
            onClick = {
                val map = participants.mapNotNull { p ->
                    val name = ParticipantCrypto.decryptRealName(p.realNameEncrypted)
                    if (!name.isNullOrBlank()) name to p.aliasCode else null
                }.toMap()
                anonymizedOut = QualMixedExtensions.anonymizeTranscript(transcriptIn, map)
                onShowMessage(transcriptAnonymizedFormat.format(map.size))
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.qlx_anonymize_button)) }
        if (anonymizedOut.isNotBlank()) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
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
    val frameworkCsvChooserTitle = stringResource(R.string.qlx_export_framework_chooser)
    val frameworkCsvReadyMsg = stringResource(R.string.qlx_framework_csv_ready_msg)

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

    val triRows = rememberSaveable(
        saver = listSaver<SnapshotStateList<TriangulationRow>, String>(
            save = { list -> list.map { r -> listOf(r.construct, r.interviewEvidence, r.observationEvidence, r.documentEvidence, r.convergenceStatus).joinToString("\u0002") } },
            restore = { saved ->
                mutableStateListOf<TriangulationRow>().apply {
                    addAll(saved.mapNotNull { entry ->
                        val fld = entry.split("\u0002")
                        if (fld.size == 5) TriangulationRow(fld[0], fld[1], fld[2], fld[3], fld[4]) else null
                    })
                }
            }
        )
    ) {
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
        Text(stringResource(R.string.qlx_framework_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        TextField(value = rawDocs, onValueChange = { rawDocs = it }, minLines = 3, label = { Text(stringResource(R.string.qlx_framework_format_label)) }, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
        framework.rows.forEach { r ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(r.participantId, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    framework.themes.forEach { t ->
                        Text(stringResource(R.string.qlx_theme_value_format, t, r.summariesByTheme[t].orEmpty().ifBlank { "—" }), style = MaterialTheme.typography.bodySmall)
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
            ) { Text(stringResource(R.string.qlx_portrait_button)) }
            OutlinedButton(
                onClick = { onExportScene(QualMixedExtensions.buildCodeCooccurrenceScene(docs)) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.qlx_cooccurrence_button)) }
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
                    context.startActivity(Intent.createChooser(share, frameworkCsvChooserTitle))
                    onShowMessage(frameworkCsvReadyMsg)
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("qual_l5_export_csv_button")
        ) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.qlx_export_framework_button))
        }

        Text(stringResource(R.string.qlx_triangulation_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Text(QualMixedExtensions.summarizeTriangulation(triRows), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        TextField(value = triConstruct, onValueChange = { triConstruct = it }, label = { Text(stringResource(R.string.qlx_construct_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
        TextField(value = triInt, onValueChange = { triInt = it }, label = { Text(stringResource(R.string.qlx_interview_evidence_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
        TextField(value = triObs, onValueChange = { triObs = it }, label = { Text(stringResource(R.string.qlx_observation_evidence_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
        TextField(value = triDoc, onValueChange = { triDoc = it }, label = { Text(stringResource(R.string.qlx_document_evidence_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Konvergen" to R.string.qlx_status_convergent, "Komplementer" to R.string.qlx_status_complementary, "Divergen" to R.string.qlx_status_divergent).forEach { (st, stRes) ->
                OutlinedButton(
                    onClick = { triStatus = st },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text(if (triStatus == st) "• ${stringResource(stRes)}" else stringResource(stRes), maxLines = 1, style = MaterialTheme.typography.labelSmall) }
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
        ) { Text(stringResource(R.string.qlx_add_triangulation_button)) }
        triRows.forEach { tr ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, semantic.hairline), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${tr.construct} [${tr.convergenceStatus}]", style = MaterialTheme.typography.labelLarge)
                    Text(stringResource(R.string.qlx_triangulation_row_format, tr.interviewEvidence, tr.observationEvidence, tr.documentEvidence), style = MaterialTheme.typography.bodySmall)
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
    val alignRows = rememberSaveable(
        saver = listSaver<SnapshotStateList<AlignmentMatrixRow>, String>(
            save = { list -> list.map { r -> listOf(r.researchQuestion, r.construct, r.quantItem, r.interviewPrompt).joinToString("\u0002") } },
            restore = { saved ->
                mutableStateListOf<AlignmentMatrixRow>().apply {
                    addAll(saved.mapNotNull { entry ->
                        val fld = entry.split("\u0002")
                        if (fld.size == 4) AlignmentMatrixRow(fld[0], fld[1], fld[2], fld[3]) else null
                    })
                }
            }
        )
    ) {
        mutableStateListOf(
            AlignmentMatrixRow("RQ1: Faktor adopsi?", "Kemudahan pakai", "Skala Likert Q1–Q4", "Ceritakan kendala saat pertama memakai sistem.")
        )
    }
    var rq by rememberSaveable { mutableStateOf("") }
    var construct by rememberSaveable { mutableStateOf("") }
    var qItem by rememberSaveable { mutableStateOf("") }
    var iPrompt by rememberSaveable { mutableStateOf("") }
    val narrative = remember(jointRows, design) { QualMixedExtensions.generateIntegrationNarrative(jointRows, design) }
    val shareNarrativeChooserTitle = stringResource(R.string.mmx_share_narrative_chooser)
    val narrativeReadyMsg = stringResource(R.string.mmx_narrative_ready_msg)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.mmx_alignment_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        TextField(value = rq, onValueChange = { rq = it }, label = { Text(stringResource(R.string.mmx_research_question_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
        TextField(value = construct, onValueChange = { construct = it }, label = { Text(stringResource(R.string.mmx_construct_dimension_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth().bringFieldIntoViewOnFocus())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(value = qItem, onValueChange = { qItem = it }, label = { Text(stringResource(R.string.mmx_quant_item_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
            TextField(value = iPrompt, onValueChange = { iPrompt = it }, label = { Text(stringResource(R.string.mmx_qual_question_label)) }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f).bringFieldIntoViewOnFocus())
        }
        Button(
            onClick = {
                if (construct.isNotBlank()) {
                    alignRows.add(AlignmentMatrixRow(rq.trim(), construct.trim(), qItem.trim(), iPrompt.trim()))
                    rq = ""; construct = ""; qItem = ""; iPrompt = ""
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.mmx_add_alignment_button)) }
        alignRows.forEach { a ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${a.researchQuestion} · ${a.construct}", style = MaterialTheme.typography.labelLarge)
                    Text("QUAN: ${a.quantItem} · QUAL: ${a.interviewPrompt}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text(stringResource(R.string.mmx_narrative_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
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
                    context.startActivity(Intent.createChooser(share, shareNarrativeChooserTitle))
                    onShowMessage(narrativeReadyMsg)
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.mmx_share_narrative_button))
        }
    }
}
