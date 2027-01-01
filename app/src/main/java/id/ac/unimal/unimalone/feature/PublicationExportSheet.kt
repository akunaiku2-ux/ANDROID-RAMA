/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Dialog ekspor grafik ke SVG/PDF/PNG lengkap simulasi buta warna dan toggle watermark 'Data Contoh Sintetis' biar gak salah masuk naskah beneran.
 */

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.tools.ColorblindSimulation
import id.ac.unimal.unimalone.tools.ExportFigureScene
import id.ac.unimal.unimalone.tools.FigureColumnPreset
import id.ac.unimal.unimalone.tools.FigureExportFormat
import id.ac.unimal.unimalone.tools.LocalIsSampleDataActive
import id.ac.unimal.unimalone.tools.PublicationExportEngine
import id.ac.unimal.unimalone.tools.ScientificPalette
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicationExportDialog(
    scene: ExportFigureScene,
    defaultFileBase: String,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val semantic = LocalSemanticColors.current

    var preset by remember { mutableStateOf(FigureColumnPreset.DOUBLE_174MM) }
    var palette by remember { mutableStateOf(ScientificPalette.OKABE_ITO) }
    var simulation by remember { mutableStateOf(ColorblindSimulation.NORMAL) }
    var includeFootnote by rememberSaveable { mutableStateOf(true) }
    val isSampleActive = LocalIsSampleDataActive.current
    var includeSampleWatermark by remember(isSampleActive) { mutableStateOf(isSampleActive) }
    val watermarkText = stringResource(R.string.sample_export_watermark_text)
    var selectedFormat by remember { mutableStateOf(FigureExportFormat.SVG) }

    val targetDpi = if (selectedFormat == FigureExportFormat.PNG_600) 600 else 300
    val preflight = remember(scene, preset, targetDpi) {
        PublicationExportEngine.runPreflight(scene, preset, targetDpi)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = UnimalRadii.dialog,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.export_pub_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = stringResource(R.string.export_pub_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberSaveableScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live preview with real-time Viénot colorblind transformation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(
                            (scene.designWidthPt / (scene.designHeightPt + if (includeFootnote) 18.0 else 0.0))
                                .toFloat()
                                .coerceIn(1.1f, 2.0f)
                        )
                        .clip(MaterialTheme.shapes.large)
                        .border(0.75.dp, semantic.hairline, MaterialTheme.shapes.large)
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        PublicationExportEngine.drawToCanvas(
                            canvas = drawContext.canvas.nativeCanvas,
                            widthPx = size.width,
                            heightPx = size.height,
                            scene = scene,
                            palette = palette,
                            simulation = simulation,
                            includeFootnote = includeFootnote
                        )
                    }
                }

                // Palette selector
                Text(stringResource(R.string.export_pub_palette), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberSaveableScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScientificPalette.entries.forEach { pal ->
                        MinimalFilterPill(
                            label = pal.label,
                            selected = palette == pal,
                            onClick = { palette = pal }
                        )
                    }
                }

                // Colorblind simulator
                Text(stringResource(R.string.export_pub_colorblind), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberSaveableScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ColorblindSimulation.entries.forEach { sim ->
                        MinimalFilterPill(
                            label = sim.label,
                            selected = simulation == sim,
                            onClick = { simulation = sim }
                        )
                    }
                }

                // Physical journal column preset
                Text(stringResource(R.string.export_pub_column), style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FigureColumnPreset.entries.filter { it != FigureColumnPreset.CUSTOM }.forEach { pr ->
                        MinimalFilterPill(
                            label = pr.label,
                            selected = preset == pr,
                            onClick = { preset = pr }
                        )
                    }
                }

                // Format selector
                Text(stringResource(R.string.export_pub_format), style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FigureExportFormat.entries.forEach { fmt ->
                        MinimalFilterPill(
                            label = fmt.label,
                            selected = selectedFormat == fmt,
                            onClick = { selectedFormat = fmt }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.export_pub_footnote), style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = includeFootnote,
                        onCheckedChange = { includeFootnote = it }
                    )
                }

                if (isSampleActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.sample_export_watermark_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.warning,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = includeSampleWatermark,
                            onCheckedChange = { includeSampleWatermark = it },
                            modifier = Modifier.testTag("export_sample_watermark_switch")
                        )
                    }
                }

                // Preflight check card
                Surface(
                    color = if (preflight.isReady) semantic.successContainer else semantic.warningContainer,
                    contentColor = if (preflight.isReady) semantic.onSuccessContainer else semantic.onWarningContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (preflight.isReady) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (preflight.isReady) {
                                    stringResource(
                                        R.string.export_pub_preflight_ok,
                                        preflight.effectiveMinFontPt,
                                        preflight.targetWidthPx,
                                        preflight.targetHeightPx
                                    )
                                } else {
                                    stringResource(R.string.export_pub_preflight_warn)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        preflight.warnings.forEach { w ->
                            Text("• $w", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Copy caption button
                val captionCopiedMsg = stringResource(R.string.export_pub_caption_copied)
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val text = "${scene.caption}\n${scene.sourceFootnote}".trim()
                        cm.setPrimaryClip(ClipData.newPlainText("Caption", text))
                        onShowMessage(captionCopiedMsg)
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.export_pub_copy_caption))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = PublicationExportEngine.exportAndShare(
                        context = context,
                        scene = scene,
                        fileBaseName = defaultFileBase,
                        format = selectedFormat,
                        preset = preset,
                        palette = palette,
                        simulation = simulation,
                        includeFootnote = includeFootnote,
                        sampleWatermarkText = if (isSampleActive && includeSampleWatermark) watermarkText else null
                    )
                    result.onSuccess {
                        onShowMessage(resources.getString(R.string.export_pub_success, selectedFormat.label, it.name))
                        onDismiss()
                    }.onFailure { err ->
                        onShowMessage(resources.getString(R.string.export_pub_error, resources.getString(R.string.error_unexpected_detail)))
                    }
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("export_publication_confirm_button")
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.export_pub_confirm, selectedFormat.extension.uppercase(Locale.US)))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_close)) }
        }
    )
}
