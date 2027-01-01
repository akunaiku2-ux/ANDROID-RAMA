/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Dialog kamera ML Kit buat scan barcode/ISBN/DOI atau teks OCR langsung dari buku fisik — kamera cuma aktif pas user beneran neken tombol scan.
 */

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import id.ac.unimal.unimalone.design.LocalSemanticColors
import java.util.concurrent.Executors

enum class ScannerMode {
    BARCODE_ISBN_DOI,
    OCR_TABLE_TEXT
}

/**
 * Pure-Kotlin helper utilities for #26 ISBN/DOI extraction and #27 OCR table normalization.
 */
object ScannerOcrParser {
    private val doiRegex = Regex("""10\.\d{4,9}/[-._;()/:A-Za-z0-9]+""")
    private val isbn13Regex = Regex("""(?:97[89])[-\s]?(?:\d[-\s]?){9}\d""")
    private val isbn10Regex = Regex("""\b\d{9}[\dXx]\b""")

    fun extractIsbnOrDoi(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val doiMatch = doiRegex.find(text)?.value
            ?.trimEnd('.', ',', ';', ')', ']')
        if (!doiMatch.isNullOrBlank()) return doiMatch

        val digitsOnly = text.filter { it.isDigit() || it == 'X' || it == 'x' }
        if ((digitsOnly.length == 13) && (digitsOnly.startsWith("978") || digitsOnly.startsWith("979"))) {
            return digitsOnly
        }
        val isbn13Match = isbn13Regex.find(text)?.value?.filter(Char::isDigit)
        if (isbn13Match?.length == 13) return isbn13Match

        val isbn10Match = isbn10Regex.find(text.replace("-", ""))?.value
        if (!isbn10Match.isNullOrBlank()) return isbn10Match.uppercase()
        return null
    }

    fun normalizeOcrTableText(raw: String): String {
        val lines = raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return ""
        return lines.joinToString("\n") { line ->
            // Convert 2+ spaces or pipes into comma separators for clean CSV editing preview
            if (line.contains('\t')) line.replace('\t', ',')
            else if (line.contains('|')) line.split('|').joinToString(",") { it.trim() }
            else line.replace(Regex("\\s{2,}"), ",")
        }
    }
}

/**
 * Optional CameraX + unbundled Google Play Services ML Kit Scanner/OCR dialog.
 * Falls back cleanly to zero-permission Photo Picker & manual input when camera is denied/unavailable.
 */
@Composable
fun ScannerOcrDialog(
    mode: ScannerMode,
    fieldColors: TextFieldColors,
    onDismiss: () -> Unit,
    onConfirmResult: (String) -> Unit,
    onSendToQualCoding: ((String) -> Unit)? = null,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useLiveCamera by remember { mutableStateOf(hasCameraPerm) }
    var isProcessing by rememberSaveable { mutableStateOf(false) }
    var detectedText by rememberSaveable { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }
    var cameraAvailableError by remember { mutableStateOf<String?>(null) }
    val scannerPrefs = remember(context) { context.getSharedPreferences("scanner_ocr_prefs", Context.MODE_PRIVATE) }
    var permPermanentlyDenied by remember {
        mutableStateOf(
            !hasCameraPerm && scannerPrefs.getBoolean("camera_asked", false) &&
                (context as? Activity)?.let {
                    !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
                } == true
        )
    }

    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
            textRecognizer.close()
        }
    }

    val permDeniedText = stringResource(R.string.scanner_perm_denied)
    val permDeniedPermanentText = stringResource(R.string.scanner_perm_denied_permanent)
    val errNoPatternText = stringResource(R.string.scanner_err_no_pattern)
    val errImageTextFailedText = stringResource(R.string.scanner_err_image_text_failed)
    val errBarcodeFailedText = stringResource(R.string.scanner_err_barcode_failed)
    val errNoTextText = stringResource(R.string.scanner_err_no_text)
    val errOcrFailedText = stringResource(R.string.scanner_err_ocr_failed)
    val errOpenImageText = stringResource(R.string.scanner_err_open_image)
    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
        useLiveCamera = granted
        if (!granted) {
            val rationale = (context as? Activity)?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } == true
            permPermanentlyDenied = scannerPrefs.getBoolean("camera_asked", false) && !rationale
            statusError = if (permPermanentlyDenied) permDeniedPermanentText else permDeniedText
        } else {
            permPermanentlyDenied = false
        }
    }

    fun processImageUri(uri: Uri) {
        isProcessing = true
        statusError = null
        try {
            val image = InputImage.fromFilePath(context, uri)
            if (mode == ScannerMode.BARCODE_ISBN_DOI) {
                barcodeScanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        val hit = barcodes.firstNotNullOfOrNull { bc ->
                            ScannerOcrParser.extractIsbnOrDoi(bc.rawValue.orEmpty())
                        }
                        if (hit != null) {
                            detectedText = hit
                            isProcessing = false
                        } else {
                            // Fallback: try OCR on the photo for printed ISBN/DOI text
                            textRecognizer.process(image)
                                .addOnSuccessListener { visionText ->
                                    val ocrHit = ScannerOcrParser.extractIsbnOrDoi(visionText.text)
                                    detectedText = ocrHit ?: visionText.text.take(120).trim()
                                    if (ocrHit == null) {
                                        statusError = errNoPatternText
                                    }
                                    isProcessing = false
                                }
                                .addOnFailureListener { e ->
                                    statusError = errImageTextFailedText
                                    isProcessing = false
                                }
                        }
                    }
                    .addOnFailureListener { e ->
                        statusError = errBarcodeFailedText
                        isProcessing = false
                    }
            } else {
                textRecognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        detectedText = ScannerOcrParser.normalizeOcrTableText(visionText.text)
                        if (detectedText.isBlank()) {
                            statusError = errNoTextText
                        }
                        isProcessing = false
                    }
                    .addOnFailureListener { e ->
                        statusError = errOcrFailedText
                        isProcessing = false
                    }
            }
        } catch (e: Exception) {
            statusError = errOpenImageText
            isProcessing = false
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) processImageUri(uri)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = UnimalRadii.dialog,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, semantic.hairline),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .padding(vertical = 16.dp)
                .testTag("scanner_ocr_dialog")
        ) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberSaveableScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (mode == ScannerMode.BARCODE_ISBN_DOI) Icons.Outlined.QrCodeScanner else Icons.Outlined.DocumentScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(if (mode == ScannerMode.BARCODE_ISBN_DOI) R.string.scanner_title_barcode else R.string.scanner_title_ocr),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.scanner_close))
                    }
                }

                if (useLiveCamera && hasCameraPerm && cameraAvailableError == null) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveCameraPreview(
                        mode = mode,
                        barcodeScanner = barcodeScanner,
                        textRecognizer = textRecognizer,
                        onTextCaptured = { result ->
                            if (result.isNotBlank() && detectedText.isBlank()) {
                                detectedText = result
                                useLiveCamera = false
                                onShowMessage(result.take(60))
                            }
                        },
                        onCameraError = { msg ->
                            cameraAvailableError = msg
                            useLiveCamera = false
                        }
                    )
                    Text(
                        text = stringResource(R.string.scanner_camera_preview_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = UnimalRadii.dense,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = cameraAvailableError
                                    ?: stringResource(if (hasCameraPerm) R.string.scanner_camera_paused else R.string.scanner_camera_optional),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        if (hasCameraPerm) {
                                            cameraAvailableError = null
                                            useLiveCamera = true
                                        } else {
                                            scannerPrefs.edit().putBoolean("camera_asked", true).apply()
                                            camPermLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scanner_camera_button")
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.scanner_camera_btn))
                                }
                                Button(
                                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scanner_photo_picker_button")
                                ) {
                                    Icon(Icons.Outlined.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.scanner_photo_btn))
                                }
                            }
                            if (permPermanentlyDenied) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                        context.startActivity(intent)
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("scanner_open_app_settings_button")
                                ) {
                                    Text(stringResource(R.string.scanner_open_settings_btn))
                                }
                            }
                        }
                    }
                }

                if (isProcessing) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.scanner_processing), style = MaterialTheme.typography.bodySmall)
                    }
                }

                statusError?.let { err ->
                    Surface(color = semantic.warningContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = semantic.onWarningContainer, modifier = Modifier.padding(10.dp))
                    }
                }

                if (detectedText.isNotBlank() && !useLiveCamera) {
                    OutlinedButton(
                        onClick = {
                            detectedText = ""
                            statusError = null
                            cameraAvailableError = null
                            if (hasCameraPerm) {
                                useLiveCamera = true
                            } else {
                                scannerPrefs.edit().putBoolean("camera_asked", true).apply()
                                camPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("scanner_retry_button")
                    ) {
                        Text(stringResource(R.string.scanner_retry_btn))
                    }
                }

                TextField(
                    value = detectedText,
                    onValueChange = { detectedText = it },
                    label = {
                        Text(stringResource(if (mode == ScannerMode.BARCODE_ISBN_DOI) R.string.scanner_label_barcode else R.string.scanner_label_ocr))
                    },
                    minLines = if (mode == ScannerMode.BARCODE_ISBN_DOI) 1 else 4,
                    maxLines = if (mode == ScannerMode.BARCODE_ISBN_DOI) 2 else 9,
                    shape = MaterialTheme.shapes.large,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("scanner_result_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (mode == ScannerMode.OCR_TABLE_TEXT && onSendToQualCoding != null) {
                        OutlinedButton(
                            enabled = detectedText.isNotBlank(),
                            onClick = { onSendToQualCoding(detectedText); onDismiss() },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.scanner_to_qual), maxLines = 1) }
                    }
                    Button(
                        enabled = detectedText.isNotBlank(),
                        onClick = { onConfirmResult(detectedText.trim()); onDismiss() },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scanner_confirm_button")
                    ) {
                        Text(
                            stringResource(if (mode == ScannerMode.BARCODE_ISBN_DOI) R.string.scanner_confirm_barcode else R.string.scanner_confirm_ocr),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun LiveCameraPreview(
    mode: ScannerMode,
    barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    textRecognizer: com.google.mlkit.vision.text.TextRecognizer,
    onTextCaptured: (String) -> Unit,
    onCameraError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember { PreviewView(context) }
    val cameraUnavailableText = stringResource(R.string.scanner_err_camera_unavailable)

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    LaunchedEffect(mode) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val cameraProvider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                var frameHandled = false
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { imageProxy ->
                    val mediaImg = imageProxy.image
                    if (mediaImg == null || frameHandled) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    val input = InputImage.fromMediaImage(mediaImg, imageProxy.imageInfo.rotationDegrees)
                    if (mode == ScannerMode.BARCODE_ISBN_DOI) {
                        barcodeScanner.process(input)
                            .addOnSuccessListener { list ->
                                val hit = list.firstNotNullOfOrNull { ScannerOcrParser.extractIsbnOrDoi(it.rawValue.orEmpty()) }
                                if (hit != null && !frameHandled) {
                                    frameHandled = true
                                    onTextCaptured(hit)
                                }
                            }
                            .addOnCompleteListener { imageProxy.close() }
                    } else {
                        textRecognizer.process(input)
                            .addOnSuccessListener { res ->
                                val norm = ScannerOcrParser.normalizeOcrTableText(res.text)
                                if (norm.length >= 6 && !frameHandled) {
                                    frameHandled = true
                                    onTextCaptured(norm)
                                }
                            }
                            .addOnCompleteListener { imageProxy.close() }
                    }
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            } catch (e: Exception) {
                onCameraError(cameraUnavailableText)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(UnimalRadii.dense)
    ) {
        AndroidView(factory = { previewView }, modifier = Modifier.matchParentSize())
    }
}
