package id.ac.unimal.unimalone.feature

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.design.TabularNumericStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private class PdfSession(
    val fd: ParcelFileDescriptor,
    val renderer: PdfRenderer,
    val aspectRatios: List<Float>
) {
    val mutex = Mutex()
    val pageCount: Int get() = renderer.pageCount

    // Memory-safe cache keyed by (pageIndex * 10 + tier), max ~36 MiB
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

        // If higher tier missing, let's render exact bounded resolution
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerDialog(
    file: File,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isOpening by remember { mutableStateOf(true) }
    var session by remember { mutableStateOf<PdfSession?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showJumpDialog by remember { mutableStateOf(false) }

    val currentPage by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex + 1).coerceAtLeast(1)
        }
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
        opened.onSuccess {
            session = it
        }.onFailure {
            errorMsg = "Gagal membuka dokumen PDF. File mungkin rusak atau bukan PDF valid."
        }
        isOpening = false
    }

    DisposableEffect(session) {
        val active = session
        onDispose {
            active?.close()
        }
    }

    fun resetZoom() {
        scale = 1f
        offset = Offset.Zero
    }

    fun setZoom(nextZoom: Float, maxPanX: Float, maxPanY: Float) {
        val clamped = nextZoom.coerceIn(1f, 4.5f)
        scale = clamped
        if (clamped <= 1.01f) {
            offset = Offset.Zero
        } else {
            val limX = ((clamped - 1f) * maxPanX).coerceAtLeast(0f)
            val limY = ((clamped - 1f) * maxPanY).coerceAtLeast(0f)
            offset = Offset(
                x = offset.x.coerceIn(-limX, limX),
                y = offset.y.coerceIn(-limY, limY)
            )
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
                                    text = "Halaman $currentPage dari $total · ${(scale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup pembaca PDF")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                ExternalIntentHelper.openDocumentViaFileProvider(
                                    context,
                                    file,
                                    "application/pdf"
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_open_external_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "Buka di aplikasi PDF eksternal"
                            )
                        }
                    }
                )
            }
        ) { padding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(padding)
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
                                    text = "Membuka dokumen…",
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
                        // Zoomable/pannable surface:
                        // - At scale == 1f, vertical 1-finger drags pass through to LazyColumn smoothly.
                        // - Pinch (2+ fingers) always zooms & pans smoothly.
                        // - Double-tap toggles between 1x and 2.5x zoom.
                        // - At scale > 1f, dragging pans horizontally and vertically smoothly within bounds.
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
                                                offset = Offset(
                                                    x = dx.coerceIn(-limX, limX),
                                                    y = dy.coerceIn(-limY, limY)
                                                )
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
                                                    offset = Offset.Zero
                                                } else {
                                                    val limX = (nextScale - 1f) * halfWidth
                                                    val limY = (nextScale - 1f) * halfHeight
                                                    offset = Offset(
                                                        x = (offset.x + panChange.x).coerceIn(-limX, limX),
                                                        y = (offset.y + panChange.y).coerceIn(-limY, limY)
                                                    )
                                                }
                                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                            } else if (pointerCount == 1 && scale > 1.05f) {
                                                val panChange = event.calculatePan()
                                                val limX = (scale - 1f) * halfWidth
                                                val limY = (scale - 1f) * halfHeight
                                                val nextX = (offset.x + panChange.x).coerceIn(-limX, limX)
                                                val nextY = (offset.y + panChange.y).coerceIn(-limY, limY)
                                                val consumedX = abs(nextX - offset.x) > 0.25f
                                                val consumedY = abs(nextY - offset.y) > 0.25f
                                                offset = Offset(nextX, nextY)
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
                                    bottom = 86.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offset.x
                                        translationY = offset.y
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
                                        renderWidthPx = renderWidthPx
                                    )
                                }
                            }
                        }

                        // Floating compact toolbar for zoom & page jump
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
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
                                            Icons.Rounded.Remove,
                                            contentDescription = "Perkecil",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { resetZoom() },
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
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
                                            Icons.Rounded.Add,
                                            contentDescription = "Perbesar",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (scale > 1.05f) {
                                        IconButton(
                                            onClick = { resetZoom() },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.FitScreen,
                                                contentDescription = "Sesuaikan layar",
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { showJumpDialog = true },
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(14.dp),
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

    if (showJumpDialog && session != null) {
        val total = session!!.pageCount
        var input by remember { mutableStateOf(currentPage.toString()) }
        val parsed = input.trim().toIntOrNull()
        val isValid = parsed != null && parsed in 1..total

        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Loncat ke halaman") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Masukkan nomor halaman (1–$total).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextField(
                        value = input,
                        onValueChange = { input = it.filter(Char::isDigit) },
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
                ) {
                    Text("Buka")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("Batal")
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
    renderWidthPx: Int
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
            color = Color.White,
            shape = RoundedCornerShape(6.dp),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
        ) {
            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Halaman PDF ${pageIndex + 1} dari $totalPages",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF6F6F6)),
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
            shape = RoundedCornerShape(8.dp),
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
