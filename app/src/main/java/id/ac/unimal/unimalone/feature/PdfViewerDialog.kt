/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Viewer PDF native lengkap sama sesi render halaman, pencarian teks di PDF tak terkompresi, cetak, share, plus preview gambar lampiran — lumayan gede tapi mantap!
 */

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandIn
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import id.ac.unimal.unimalone.design.UnimalIconSize
import androidx.compose.ui.res.stringResource
import com.example.R
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.design.LocalReducedMotion
import id.ac.unimal.unimalone.design.TabularNumericStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.heightIn

private const val PDF_PREFS_NAME = "rama_pdf_prefs"
private const val PDF_DARK_MODE_KEY = "night_invert_enabled"
private const val PDF_GESTURE_HINT_KEY = "gesture_hint_shown"

private val NightInvertColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.92f, 0f, 0f, 0f, 240f,
            0f, -0.92f, 0f, 0f, 236f,
            0f, 0f, -0.88f, 0f, 228f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private class PdfSession(
    val fd: ParcelFileDescriptor,
    val renderer: PdfRenderer,
    val aspectRatios: List<Float>
) {
    val mutex = Mutex()
    val pageCount: Int get() = renderer.pageCount

    val bitmapCache = object : LruCache<Int, Bitmap>(36 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount
    }

    suspend fun renderPage(index: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (index !in 0 until pageCount) return@withContext null
        val tier = when {
            targetWidthPx >= 1800 -> 2
            targetWidthPx >= 1200 -> 1
            else -> 0
        }
        val cacheKey = index * 10 + tier
        bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        mutex.withLock {
            bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withLock it }
            runCatching {
                renderer.openPage(index).use { page ->
                    val width = targetWidthPx.coerceIn(720, 2160)
                    val height = (width.toFloat() * page.height / page.width.coerceAtLeast(1))
                        .roundToInt()
                        .coerceIn(200, 3200)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmapCache.put(cacheKey, bmp)
                    bmp
                }
            }.getOrNull()
        }
    }

    fun close() {
        bitmapCache.evictAll()
        runCatching { renderer.close() }
        runCatching { fd.close() }
    }
}

private fun shareBinaryFile(context: Context, file: File, mimeType: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}

private fun printPdfFile(context: Context, file: File) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(file.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            try {
                FileInputStream(file).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (cancellationSignal?.isCanceled == true) {
                                callback.onWriteCancelled()
                                return
                            }
                            val n = input.read(buffer)
                            if (n == -1) break
                            output.write(buffer, 0, n)
                        }
                    }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(context.getString(R.string.pdf_print_failed))
            }
        }
    }
    printManager.print(file.nameWithoutExtension.ifBlank { "RAMA_PDF" }, adapter, null)
}

/**
 * Best-effort plain ASCII/literal text scan inside PDF stream bytes (uncompressed text runs only).
 * Honestly reports when text cannot be extracted from compressed or scanned PDFs.
 */
private data class PdfSearchLabels(
    val emptyQuery: String,
    val tooLarge: String,
    val readFailed: String,
    val compressed: String,
    val foundTemplate: String,
    val notFoundTemplate: String,
    val compressedNote: String
)

private suspend fun searchUncompressedPdfText(file: File, query: String, labels: PdfSearchLabels): Pair<Int, String> =
    withContext(Dispatchers.IO) {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return@withContext 0 to labels.emptyQuery
        if (file.length() > 16L * 1024L * 1024L) {
            return@withContext 0 to labels.tooLarge
        }
        val bytes = runCatching { file.readBytes() }.getOrNull()
            ?: return@withContext 0 to labels.readFailed
        val latin = String(bytes, Charsets.ISO_8859_1)
        val hasFlate = latin.contains("/FlateDecode")
        val literalText = Regex("""\(([^()\\]{2,120})\)""")
            .findAll(latin)
            .map { it.groupValues[1] }
            .joinToString(" ")
        if (literalText.isBlank() && hasFlate) {
            return@withContext 0 to labels.compressed
        }
        val lower = literalText.lowercase()
        var idx = 0
        var count = 0
        while (true) {
            val found = lower.indexOf(needle, idx)
            if (found < 0) break
            count++
            idx = found + needle.length
            if (count >= 500) break
        }
        val msg = if (count > 0) {
            String.format(labels.foundTemplate, count, query)
        } else {
            val note = if (hasFlate) labels.compressedNote else ""
            String.format(labels.notFoundTemplate, query) + note
        }
        count to msg
    }

@Composable
private fun PreviewCloseButton(onClick: () -> Unit, contentDescription: String, testTag: String) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(testTag)
    ) {
        Icon(UnimalIcons.Close, contentDescription = contentDescription, modifier = Modifier.size(UnimalIconSize.Lg))
    }
}

@Composable
private fun PreviewTopAction(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    largeIcon: Boolean = false,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = if (largeIcon) Modifier.size(UnimalIconSize.Lg) else Modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerDialog(
    file: File,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val prefs = remember(context) { context.getSharedPreferences(PDF_PREFS_NAME, Context.MODE_PRIVATE) }
    val pageKey = remember(file.absolutePath) { "last_page_${file.absolutePath.hashCode()}" }
    val initialSavedPage = remember(pageKey) { prefs.getInt(pageKey, 0).coerceAtLeast(0) }

    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }
    var isOpening by rememberSaveable { mutableStateOf(true) }
    var session by remember { mutableStateOf<PdfSession?>(null) }
    var restoredInitialPage by rememberSaveable(file) { mutableStateOf(false) }

    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var offsetX by rememberSaveable { mutableFloatStateOf(0f) }
    var offsetY by rememberSaveable { mutableFloatStateOf(0f) }
    var showJumpDialog by rememberSaveable { mutableStateOf(false) }
    var showSliderBar by rememberSaveable { mutableStateOf(false) }
    var nightInvert by remember { mutableStateOf(prefs.getBoolean(PDF_DARK_MODE_KEY, false)) }

    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchStatus by remember { mutableStateOf<String?>(null) }
    val pdfSearchLabels = PdfSearchLabels(
        emptyQuery = stringResource(R.string.pdf_search_empty),
        tooLarge = stringResource(R.string.pdf_search_too_large),
        readFailed = stringResource(R.string.pdf_search_read_failed),
        compressed = stringResource(R.string.pdf_search_compressed),
        foundTemplate = stringResource(R.string.pdf_search_found),
        notFoundTemplate = stringResource(R.string.pdf_search_not_found),
        compressedNote = stringResource(R.string.pdf_search_compressed_note)
    )
    var showGestureHint by remember(file) {
        mutableStateOf(!prefs.getBoolean(PDF_GESTURE_HINT_KEY, false))
    }
    val pdfOpenFailedText = stringResource(R.string.pdf_open_failed)
    var isSearchingText by rememberSaveable { mutableStateOf(false) }

    val currentPage by remember {
        derivedStateOf { (listState.firstVisibleItemIndex + 1).coerceAtLeast(1) }
    }

    LaunchedEffect(file) {
        isOpening = true
        errorMsg = null
        val opened = withContext(Dispatchers.IO) {
            runCatching {
                val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fd)
                val ratios = (0 until renderer.pageCount).map { idx ->
                    renderer.openPage(idx).use { page ->
                        (page.width.toFloat() / page.height.coerceAtLeast(1).toFloat())
                            .coerceIn(0.45f, 2.2f)
                    }
                }
                PdfSession(fd, renderer, ratios)
            }
        }
        opened.onSuccess { s ->
            session = s
            if (!restoredInitialPage && initialSavedPage in 1 until s.pageCount) {
                restoredInitialPage = true
                listState.scrollToItem(initialSavedPage)
            }
        }.onFailure {
            errorMsg = pdfOpenFailedText
        }
        isOpening = false
    }

    LaunchedEffect(currentPage, session) {
        val total = session?.pageCount ?: 0
        if (total > 0) {
            prefs.edit().putInt(pageKey, (currentPage - 1).coerceIn(0, total - 1)).apply()
        }
    }

    DisposableEffect(session) {
        val active = session
        onDispose {
            active?.close()
        }
    }

    fun resetZoom() {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }

    fun setZoom(nextZoom: Float, maxPanX: Float, maxPanY: Float) {
        val clamped = nextZoom.coerceIn(1f, 4.5f)
        scale = clamped
        if (clamped <= 1.01f) {
            offsetX = 0f
            offsetY = 0f
        } else {
            val limX = ((clamped - 1f) * maxPanX).coerceAtLeast(0f)
            val limY = ((clamped - 1f) * maxPanY).coerceAtLeast(0f)
            offsetX = offsetX.coerceIn(-limX, limX)
            offsetY = offsetY.coerceIn(-limY, limY)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    title = {
                        Column {
                            Text(
                                text = file.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium
                            )
                            val total = session?.pageCount ?: 0
                            if (total > 0) {
                                Text(
                                    text = stringResource(R.string.pdf_page_indicator, currentPage, total, (scale * 100).roundToInt()),
                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        PreviewCloseButton(
                            onClick = onDismiss,
                            contentDescription = stringResource(R.string.pdf_close_cd),
                            testTag = "pdf_close_button"
                        )
                    },
                    actions = {
                        PreviewTopAction(
                            icon = UnimalIcons.Search,
                            contentDescription = stringResource(R.string.pdf_search_cd),
                            testTag = "pdf_search_toggle_button",
                            largeIcon = true,
                            onClick = { showSearchBar = !showSearchBar }
                        )
                        IconButton(
                            onClick = {
                                val next = !nightInvert
                                nightInvert = next
                                prefs.edit().putBoolean(PDF_DARK_MODE_KEY, next).apply()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_night_mode_button")
                        ) {
                            Icon(
                                imageVector = if (nightInvert) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = if (nightInvert) stringResource(R.string.pdf_light_mode_cd) else stringResource(R.string.pdf_dark_mode_cd)
                            )
                        }
                        PreviewTopAction(
                            icon = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.pdf_share_cd),
                            testTag = "pdf_share_button",
                            onClick = { shareBinaryFile(context, file, "application/pdf") }
                        )
                        PreviewTopAction(
                            icon = Icons.Outlined.Print,
                            contentDescription = stringResource(R.string.pdf_print_cd),
                            testTag = "pdf_print_button",
                            onClick = { printPdfFile(context, file) }
                        )
                        PreviewTopAction(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = stringResource(R.string.pdf_open_external_cd),
                            testTag = "pdf_open_external_button",
                            onClick = {
                                ExternalIntentHelper.openDocumentViaFileProvider(
                                    context,
                                    file,
                                    "application/pdf"
                                )
                            }
                        )
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (nightInvert) Color(0xFF141416)
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    .imePadding()
                    .padding(padding)
            ) {
                AnimatedVisibility(
                    visible = showGestureHint && session != null,
                    enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandIn(),
                    exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkOut()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.pdf_gesture_hint_title),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(R.string.pdf_gesture_hint_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        prefs.edit().putBoolean(PDF_GESTURE_HINT_KEY, true).apply()
                                        showGestureHint = false
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("pdf_gesture_hint_ok_button")
                                ) {
                                    Text(stringResource(R.string.pdf_gesture_hint_ok))
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandIn(),
                    exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkOut()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text(stringResource(R.string.pdf_search_hint)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {
                                        if (searchQuery.isNotBlank()) {
                                            scope.launch {
                                                isSearchingText = true
                                                val (_, msg) = searchUncompressedPdfText(file, searchQuery, pdfSearchLabels)
                                                searchStatus = msg
                                                isSearchingText = false
                                            }
                                        }
                                    }),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pdf_search_input")
                                )
                                Button(
                                    enabled = !isSearchingText && searchQuery.isNotBlank(),
                                    onClick = {
                                        scope.launch {
                                            isSearchingText = true
                                            val (_, msg) = searchUncompressedPdfText(file, searchQuery, pdfSearchLabels)
                                            searchStatus = msg
                                            isSearchingText = false
                                        }
                                    },
                                    modifier = Modifier.testTag("pdf_search_run_button").heightIn(min = 48.dp)
                                ) {
                                    Text(if (isSearchingText) "…" else stringResource(R.string.pdf_search_run))
                                }
                            }
                            searchStatus?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                ) {
                    val containerWidthPx = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(360f)
                    val containerHeightPx = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(360f)
                    val halfWidth = containerWidthPx / 2f
                    val halfHeight = containerHeightPx / 2f
                    val baseRenderWidth = remember(containerWidthPx) {
                        containerWidthPx.roundToInt().coerceIn(900, 1440)
                    }
                    val renderWidthPx = remember(scale, baseRenderWidth) {
                        when {
                            scale >= 2.2f -> 2048
                            scale >= 1.45f -> 1600
                            else -> baseRenderWidth
                        }
                    }

                    when {
                        isOpening -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = stringResource(R.string.pdf_opening),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        errorMsg != null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        session != null -> {
                            val activeSession = session!!
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(halfWidth, halfHeight) {
                                        detectTapGestures(
                                            onDoubleTap = { tapOffset ->
                                                if (scale > 1.15f) {
                                                    resetZoom()
                                                } else {
                                                    val targetScale = 2.5f
                                                    val dx = (halfWidth - tapOffset.x) * (targetScale - 1f) * 0.65f
                                                    val dy = (halfHeight - tapOffset.y) * (targetScale - 1f) * 0.45f
                                                    val limX = (targetScale - 1f) * halfWidth
                                                    val limY = (targetScale - 1f) * halfHeight
                                                    scale = targetScale
                                                    offsetX = dx.coerceIn(-limX, limX)
                                                    offsetY = dy.coerceIn(-limY, limY)
                                                }
                                            }
                                        )
                                    }
                                    .pointerInput(halfWidth, halfHeight) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            do {
                                                val event = awaitPointerEvent()
                                                val pointerCount = event.changes.count { it.pressed }
                                                if (pointerCount >= 2) {
                                                    val zoomChange = event.calculateZoom()
                                                    val panChange = event.calculatePan()
                                                    val nextScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                                                    scale = nextScale
                                                    if (nextScale <= 1.01f) {
                                                        offsetX = 0f
                                                        offsetY = 0f
                                                    } else {
                                                        val limX = (nextScale - 1f) * halfWidth
                                                        val limY = (nextScale - 1f) * halfHeight
                                                        offsetX = (offsetX + panChange.x).coerceIn(-limX, limX)
                                                        offsetY = (offsetY + panChange.y).coerceIn(-limY, limY)
                                                    }
                                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                } else if (pointerCount == 1 && scale > 1.05f) {
                                                    val panChange = event.calculatePan()
                                                    val limX = (scale - 1f) * halfWidth
                                                    val limY = (scale - 1f) * halfHeight
                                                    val nextX = (offsetX + panChange.x).coerceIn(-limX, limX)
                                                    val nextY = (offsetY + panChange.y).coerceIn(-limY, limY)
                                                    val consumedX = abs(nextX - offsetX) > 0.25f
                                                    val consumedY = abs(nextY - offsetY) > 0.25f
                                                    offsetX = nextX
                                                    offsetY = nextY
                                                    if (consumedX || consumedY) {
                                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                    }
                                                }
                                            } while (event.changes.any { it.pressed })
                                        }
                                    }
                            ) {
                                LazyColumn(
                                    state = listState,
                                    userScrollEnabled = scale <= 1.05f,
                                    contentPadding = PaddingValues(
                                        start = 10.dp,
                                        end = 10.dp,
                                        top = 10.dp,
                                        bottom = 126.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            translationX = offsetX
                                            translationY = offsetY
                                        }
                                ) {
                                    items(
                                        count = activeSession.pageCount,
                                        key = { it }
                                    ) { pageIdx ->
                                        val aspect = activeSession.aspectRatios.getOrElse(pageIdx) { 0.707f }
                                        PdfPageCard(
                                            session = activeSession,
                                            pageIndex = pageIdx,
                                            totalPages = activeSession.pageCount,
                                            aspectRatio = aspect,
                                            renderWidthPx = renderWidthPx,
                                            nightInvert = nightInvert
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AnimatedVisibility(
                    visible = showSliderBar && activeSession.pageCount > 1,
                    enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandIn(),
                    exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkOut()
                ) {
                                    Surface(
                                        shape = UnimalRadii.card,
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "1",
                                                style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle)
                                            )
                                            Slider(
                                                value = currentPage.toFloat(),
                                                onValueChange = { val target = (it.roundToInt() - 1).coerceIn(0, activeSession.pageCount - 1)
                                                    scope.launch { listState.scrollToItem(target) }
                                                },
                                                valueRange = 1f..activeSession.pageCount.toFloat(),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("pdf_page_slider")
                                            )
                                            Text(
                                                text = activeSession.pageCount.toString(),
                                                style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle)
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = true,
                                    enter = if (reducedMotion) EnterTransition.None else fadeIn(),
                                    exit = if (reducedMotion) ExitTransition.None else fadeOut()
                                ) {
                                    Surface(
                                        shape = UnimalRadii.dialog,
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                                        shadowElevation = 6.dp,
                                        tonalElevation = 3.dp
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            IconButton(
                                                onClick = { setZoom(scale - 0.5f, halfWidth, halfHeight) },
                                                enabled = scale > 1.01f,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("pdf_zoom_out_button")
                                            ) {
                                                Icon(
                                                    UnimalIcons.Remove,
                                                    contentDescription = stringResource(R.string.pdf_zoom_out_cd),
                                                    modifier = Modifier.size(UnimalIconSize.Md)
                                                )
                                            }
                                            Surface(
                                                onClick = { resetZoom() },
                                                color = Color.Transparent,
                                                shape = MaterialTheme.shapes.medium,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("pdf_zoom_reset_button")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 8.dp)
                                                ) {
                                                    Text(
                                                        text = "${(scale * 100).roundToInt()}%",
                                                        style = MaterialTheme.typography.labelLarge.merge(TabularNumericStyle),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { setZoom(scale + 0.5f, halfWidth, halfHeight) },
                                                enabled = scale < 4.49f,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("pdf_zoom_in_button")
                                            ) {
                                                Icon(
                                                    UnimalIcons.Add,
                                                    contentDescription = stringResource(R.string.pdf_zoom_in_cd),
                                                    modifier = Modifier.size(UnimalIconSize.Md)
                                                )
                                            }
                                            if (scale > 1.05f) {
                                                IconButton(
                                                    onClick = { resetZoom() },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        UnimalIcons.FitScreen,
                                                        contentDescription = stringResource(R.string.pdf_fit_screen_cd),
                                                        modifier = Modifier.size(UnimalIconSize.Md)
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = {
                                                    if (activeSession.pageCount > 1) showSliderBar = !showSliderBar
                                                    showJumpDialog = !showSliderBar
                                                },
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = UnimalRadii.dense,
                                                modifier = Modifier
                                                    .padding(start = 4.dp, end = 2.dp)
                                                    .height(48.dp)
                                                    .testTag("pdf_page_jump_button")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp)
                                                ) {
                                                    Text(
                                                        text = "$currentPage / ${activeSession.pageCount}",
                                                        style = MaterialTheme.typography.labelLarge.merge(TabularNumericStyle),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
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
    }

    if (showJumpDialog && session != null) {
        val total = session!!.pageCount
        var input by remember { mutableStateOf(currentPage.toString()) }
        var sliderVal by rememberSaveable { mutableFloatStateOf(currentPage.toFloat()) }
        val parsed = input.trim().toIntOrNull()
        val isValid = parsed != null && parsed in 1..total

        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text(stringResource(R.string.pdf_jump_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.pdf_jump_hint, total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (total > 1) {
                        Slider(
                            value = sliderVal,
                            onValueChange = {
                                sliderVal = it
                                input = it.roundToInt().toString()
                            },
                            valueRange = 1f..total.toFloat()
                        )
                    }
                    TextField(
                        value = input,
                        onValueChange = {
                            input = it.filter(Char::isDigit)
                            input.toIntOrNull()?.takeIf { n -> n in 1..total }?.let { n ->
                                sliderVal = n.toFloat()
                            }
                        },
                        singleLine = true,
                        isError = !isValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_jump_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = isValid,
                    onClick = {
                        val target = (parsed ?: 1) - 1
                        showJumpDialog = false
                        resetZoom()
                        scope.launch {
                            listState.scrollToItem(target.coerceIn(0, total - 1))
                        }
                    }
                , modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.pdf_jump_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PdfPageCard(
    session: PdfSession,
    pageIndex: Int,
    totalPages: Int,
    aspectRatio: Float,
    renderWidthPx: Int,
    nightInvert: Boolean
) {
    var bitmap by remember(session, pageIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(session, pageIndex, renderWidthPx) {
        val rendered = session.renderPage(pageIndex, renderWidthPx)
        if (rendered != null) {
            bitmap = rendered
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 900.dp)
    ) {
        Surface(
            color = if (nightInvert) Color(0xFF1F1F22) else Color.White,
            shape = MaterialTheme.shapes.extraSmall,
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
        ) {
            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.pdf_page_cd, pageIndex + 1, totalPages),
                    contentScale = ContentScale.FillWidth,
                    colorFilter = if (nightInvert) NightInvertColorFilter else null,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (nightInvert) Color(0xFF252528) else Color(0xFFF6F6F6)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Surface(
            color = Color.Black.copy(alpha = 0.56f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Text(
                text = "${pageIndex + 1} / $totalPages",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle).copy(
                    fontWeight = FontWeight.Medium
                ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
        Spacer(Modifier.height(0.dp))
    }
}

/**
 * Memory-safe in-app image previewer for RAMA cover images (JPG/PNG).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePreviewDialog(
    file: File,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember(file) { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember(file) { mutableStateOf<String?>(null) }
    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var offsetX by rememberSaveable { mutableFloatStateOf(0f) }
    var offsetY by rememberSaveable { mutableFloatStateOf(0f) }

    val mime = remember(file.extension) {
        if (file.extension.equals("png", true)) "image/png" else "image/jpeg"
    }

    val imgLoadFailedText = stringResource(R.string.img_load_failed)

    LaunchedEffect(file) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                    ?: error("Format gambar tidak dapat dibaca.")
            }
        }
        loaded.onSuccess { bitmap = it }.onFailure { errorMsg = imgLoadFailedText }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = file.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    navigationIcon = {
                        PreviewCloseButton(
                            onClick = onDismiss,
                            contentDescription = stringResource(R.string.img_close_cd),
                            testTag = "img_close_button"
                        )
                    },
                    actions = {
                        PreviewTopAction(
                            icon = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.img_share_cd),
                            testTag = "img_share_button",
                            onClick = { shareBinaryFile(context, file, mime) }
                        )
                        PreviewTopAction(
                            icon = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = stringResource(R.string.img_open_gallery_cd),
                            testTag = "img_open_external_button",
                            onClick = { ExternalIntentHelper.openDocumentViaFileProvider(context, file, mime) }
                        )
                    }
                )
            }
        ) { padding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(padding)
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                val halfW = with(LocalDensity.current) { maxWidth.toPx() } / 2f
                val halfH = with(LocalDensity.current) { maxHeight.toPx() } / 2f
                val bmp = bitmap
                when {
                    errorMsg != null -> Text(errorMsg.orEmpty(), color = Color.White)
                    bmp == null -> CircularProgressIndicator(color = Color.White)
                    else -> {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.img_preview_cd, file.name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(halfW, halfH) {
                                    detectTapGestures(onDoubleTap = {
                                        if (scale > 1.15f) {
                                            scale = 1f; offsetX = 0f; offsetY = 0f
                                        } else {
                                            scale = 2.5f
                                        }
                                    })
                                }
                                .pointerInput(halfW, halfH) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            if (event.changes.count { it.pressed } >= 2) {
                                                val z = event.calculateZoom()
                                                val p = event.calculatePan()
                                                scale = (scale * z).coerceIn(1f, 4f)
                                                if (scale <= 1.01f) {
                                                    offsetX = 0f
                                                    offsetY = 0f
                                                } else {
                                                    offsetX = (offsetX + p.x).coerceIn(-(scale - 1f) * halfW, (scale - 1f) * halfW)
                                                    offsetY = (offsetY + p.y).coerceIn(-(scale - 1f) * halfH, (scale - 1f) * halfH)
                                                }
                                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offsetX
                                    translationY = offsetY
                                }
                        )
                    }
                }
            }
        }
    }
}
