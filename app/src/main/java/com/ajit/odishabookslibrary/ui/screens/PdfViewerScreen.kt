package com.ajit.odishabookslibrary.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ajit.odishabookslibrary.core.PdfActionsHelper
import com.ajit.odishabookslibrary.data.local.BookmarkEntity
import com.ajit.odishabookslibrary.data.local.DownloadedBookEntity
import com.ajit.odishabookslibrary.ui.components.ScriptText
import com.ajit.odishabookslibrary.ui.theme.ReaderTheme
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private class LocalPdfSession(
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer
) {
    private val mutex = Mutex()
    val pageCount: Int get() = renderer.pageCount

    suspend fun render(index: Int, widthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (index !in 0 until renderer.pageCount) return@withLock null
            runCatching {
                renderer.openPage(index).use { page ->
                    val w = widthPx.coerceIn(320, 2048)
                    val ratio = w.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                    val h = (page.height * ratio).roundToInt().coerceIn(320, 3200)
                    Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                        eraseColor(AndroidColor.WHITE)
                        page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }.getOrNull()
        }
    }

    fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    book: DownloadedBookEntity?,
    bookmarks: List<BookmarkEntity>,
    onBack: () -> Unit,
    onDeleteBook: (String) -> Unit,
    onToggleBookmark: (Int, Boolean) -> Unit,
    onLastReadPageChanged: (Int) -> Unit
) {
    val context = LocalContext.current
    val colors = ReaderTheme.colors
    val scope = rememberCoroutineScope()

    var zoom by remember { mutableFloatStateOf(1f) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var openError by remember { mutableStateOf<String?>(null) }
    var session by remember { mutableStateOf<LocalPdfSession?>(null) }

    val localFile = remember(book?.localPath) { book?.localPath?.let { File(it) } }

    DisposableEffect(localFile?.absolutePath) {
        var created: LocalPdfSession? = null
        openError = null
        if (localFile != null && localFile.exists()) {
            try {
                val pfd = ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                created = LocalPdfSession(pfd, renderer)
                session = created
            } catch (_: Exception) {
                openError = "Unable to render this PDF locally. Try saving it again."
                session = null
            }
        } else {
            openError = "Local PDF copy not found on device."
            session = null
        }

        onDispose {
            created?.close()
            if (session === created) session = null
        }
    }

    val pageCount = session?.pageCount ?: 0
    val listState = rememberLazyListState()

    LaunchedEffect(pageCount, book?.lastReadPage) {
        val resume = book?.lastReadPage ?: 0
        if (pageCount > 0 && resume in 1 until pageCount) {
            listState.scrollToItem(resume)
        }
    }

    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    LaunchedEffect(currentPage, pageCount) {
        if (pageCount > 0) onLastReadPageChanged(currentPage)
    }
    val isBookmarked by remember(bookmarks, currentPage) {
        derivedStateOf { bookmarks.any { it.pageIndex == currentPage } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("viewer_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back)
                                )
                            }
                        },
                        title = {
                            ScriptText(
                                text = book?.title ?: "Document",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        },
                        actions = {
                            if (pageCount > 0) {
                                Text(
                                    text = "${currentPage + 1}/$pageCount",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(end = 16.dp)
                                )
                            }
                        }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.border)
                    )
                }
            }
        },
        bottomBar = {
            // Compact docked bottom strip (NOT floating circular)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(58.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactStripAction(
                        icon = if (zoom >= 1.9f) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn,
                        label = if (zoom > 1.05f) "${(zoom * 100).toInt()}%" else stringResource(R.string.action_zoom),
                        onClick = {
                            zoom = when {
                                zoom < 1.3f -> 1.5f
                                zoom < 1.8f -> 2.0f
                                else -> 1.0f
                            }
                        },
                        testTag = "viewer_zoom_toggle"
                    )
                    CompactStripAction(
                        icon = if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = stringResource(R.string.action_pages),
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { showBookmarks = true },
                        testTag = "viewer_bookmark_toggle"
                    )
                    CompactStripAction(
                        icon = Icons.Outlined.Share,
                        label = stringResource(R.string.action_share),
                        onClick = {
                            if (localFile != null && book != null) {
                                PdfActionsHelper.sharePdf(context, localFile, book.title)
                            }
                        },
                        testTag = "viewer_share_action"
                    )
                    CompactStripAction(
                        icon = Icons.Outlined.DeleteOutline,
                        label = stringResource(R.string.action_delete),
                        tint = colors.pdfCrimson,
                        onClick = { showDeleteConfirm = true },
                        testTag = "viewer_delete_action"
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val density = LocalDensity.current
            val baseDp = (maxWidth - 20.dp).coerceAtLeast(240.dp)
            val zoomedDp = baseDp * zoom
            val targetPx = with(density) { zoomedDp.toPx().roundToInt() }

            when {
                openError != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MinimalEmptyCard(
                            icon = Icons.Outlined.Description,
                            title = "Could not open file",
                            body = openError.orEmpty(),
                            actionLabel = stringResource(R.string.action_back),
                            onActionClick = onBack
                        )
                    }
                }
                session == null || pageCount == 0 -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                else -> {
                    val hScroll = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.size >= 2) {
                                            val zoomChange = event.calculateZoom()
                                            if (zoomChange != 1f) {
                                                zoom = (zoom * zoomChange).coerceIn(1f, 3f)
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                            .then(if (zoom > 1.01f) Modifier.horizontalScroll(hScroll) else Modifier)
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = if (zoom > 1.01f) Modifier.width(zoomedDp + 20.dp) else Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(count = pageCount, key = { it }) { pageIdx ->
                                PdfPageSurface(
                                    session = session!!,
                                    index = pageIdx,
                                    total = pageCount,
                                    widthPx = targetPx
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && book != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = { Text(stringResource(R.string.dialog_delete_body, book.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteBook(book.bookId)
                        onBack()
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = colors.pdfCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showBookmarks && pageCount > 0) {
        var pageInput by remember { mutableStateOf("${currentPage + 1}") }
        AlertDialog(
            onDismissRequest = { showBookmarks = false },
            title = { Text(stringResource(R.string.dialog_bookmarks_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.primaryTint,
                        onClick = { onToggleBookmark(currentPage, isBookmarked) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isBookmarked) {
                                    "Remove bookmark (Page ${currentPage + 1})"
                                } else {
                                    "Bookmark Page ${currentPage + 1}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { s -> pageInput = s.filter { it.isDigit() } },
                            label = { Text("Page (1–$pageCount)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val target = ((pageInput.toIntOrNull() ?: 1) - 1).coerceIn(0, pageCount - 1)
                                showBookmarks = false
                                scope.launch { listState.scrollToItem(target) }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Go")
                        }
                    }

                    if (bookmarks.isNotEmpty()) {
                        Text(
                            text = "Saved Bookmarks",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        bookmarks.forEach { bm ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                onClick = {
                                    showBookmarks = false
                                    scope.launch {
                                        listState.scrollToItem(bm.pageIndex.coerceIn(0, pageCount - 1))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Page ${bm.pageIndex + 1}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBookmarks = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun PdfPageSurface(
    session: LocalPdfSession,
    index: Int,
    total: Int,
    widthPx: Int
) {
    val colors = ReaderTheme.colors
    var bitmap by remember(session, index, widthPx) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(session, index, widthPx) {
        bitmap = session.render(index, widthPx)
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.White,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        val img = bitmap
        if (img != null) {
            Image(
                bitmap = img.asImageBitmap(),
                contentDescription = "Page ${index + 1} of $total",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun CompactStripAction(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1
        )
    }
}
