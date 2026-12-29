package com.ajit.odishabookslibrary.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ajit.odishabookslibrary.data.local.DownloadedBookEntity
import com.ajit.odishabookslibrary.data.model.BookDto
import com.ajit.odishabookslibrary.data.model.CategoryDto
import com.ajit.odishabookslibrary.data.model.ClassDto
import com.ajit.odishabookslibrary.data.model.DownloadState
import com.ajit.odishabookslibrary.data.model.SubjectDto
import com.ajit.odishabookslibrary.ui.components.CompactSearchField
import com.ajit.odishabookslibrary.ui.components.PdfDocumentRow
import com.ajit.odishabookslibrary.ui.components.ScriptText
import com.ajit.odishabookslibrary.ui.components.SectionRowCard
import com.ajit.odishabookslibrary.ui.theme.ReaderTheme
import com.example.R

@Composable
fun GradeListScreen(
    category: CategoryDto,
    onBack: () -> Unit,
    onClassClick: (ClassDto) -> Unit,
    onSync: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = category.title,
            subtitle = category.subtitle.ifBlank { "${category.classes.size} grades" },
            onBack = onBack
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (category.classes.isEmpty()) {
                    item {
                        MinimalEmptyCard(
                            icon = Icons.Outlined.FolderOpen,
                            title = stringResource(R.string.empty_list_title),
                            body = stringResource(R.string.empty_list_body),
                            actionLabel = stringResource(R.string.action_refresh),
                            onActionClick = onSync
                        )
                    }
                } else {
                    itemsIndexed(category.classes, key = { _, item -> item.id }) { idx, cls ->
                        val badge = Regex("\\d+").find(cls.title)?.value ?: "${idx + 1}"
                        val meta = if (cls.subjects.isNotEmpty()) {
                            "${cls.subjects.size} subjects"
                        } else {
                            "${cls.items.size} PDFs"
                        }
                        SectionRowCard(
                            title = cls.title,
                            subtitle = cls.subtitle,
                            metaText = meta,
                            leadingLabel = badge,
                            onClick = { onClassClick(cls) },
                            testTag = "grade_${cls.id}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectListScreen(
    classItem: ClassDto,
    onBack: () -> Unit,
    onSubjectClick: (SubjectDto) -> Unit,
    onSync: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered by remember(classItem.subjects, query) {
        derivedStateOf {
            val q = query.trim()
            if (q.isEmpty()) classItem.subjects
            else classItem.subjects.filter {
                it.title.contains(q, true) || it.subtitle.contains(q, true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = classItem.title,
            subtitle = classItem.subtitle.ifBlank { "${classItem.subjects.size} subjects" },
            onBack = onBack
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (classItem.subjects.isNotEmpty()) {
                    item(key = "sub_search") {
                        CompactSearchField(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = "Filter subjects"
                        )
                    }
                }

                if (classItem.subjects.isEmpty()) {
                    item {
                        MinimalEmptyCard(
                            icon = Icons.Outlined.MenuBook,
                            title = stringResource(R.string.empty_list_title),
                            body = stringResource(R.string.empty_list_body),
                            actionLabel = stringResource(R.string.action_refresh),
                            onActionClick = onSync
                        )
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        MinimalEmptyCard(
                            icon = Icons.Outlined.MenuBook,
                            title = stringResource(R.string.empty_search_title),
                            body = stringResource(R.string.empty_search_body)
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { subject ->
                        SectionRowCard(
                            title = subject.title,
                            subtitle = subject.subtitle,
                            metaText = "${subject.items.size} PDFs",
                            leadingIcon = Icons.Outlined.MenuBook,
                            onClick = { onSubjectClick(subject) },
                            testTag = "subject_${subject.id}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentListScreen(
    title: String,
    subtitle: String,
    books: List<BookDto>,
    downloadedMap: Map<String, DownloadedBookEntity>,
    downloadStates: Map<String, DownloadState>,
    onBack: () -> Unit,
    onOpenDownloaded: (String) -> Unit,
    onSaveBook: (BookDto, String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteBook: (String) -> Unit,
    onSync: () -> Unit
) {
    val colors = ReaderTheme.colors
    var query by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<BookDto?>(null) }

    val filtered by remember(books, query) {
        derivedStateOf {
            val q = query.trim()
            if (q.isEmpty()) books
            else books.filter {
                it.title.contains(q, true) || it.subtitle.contains(q, true)
            }
        }
    }
    val offlineCount by remember(books, downloadedMap) {
        derivedStateOf { books.count { downloadedMap.containsKey(it.id) } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = title,
            subtitle = subtitle,
            onBack = onBack
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (books.isNotEmpty()) {
                    item(key = "doc_search") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompactSearchField(
                                query = query,
                                onQueryChange = { query = it },
                                placeholder = "Filter PDFs"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${filtered.size} items",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                                if (offlineCount > 0) {
                                    Text(
                                        text = "$offlineCount saved offline",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.offlineGreen
                                    )
                                }
                            }
                        }
                    }
                }

                if (books.isEmpty()) {
                    item {
                        MinimalEmptyCard(
                            icon = Icons.Outlined.Description,
                            title = stringResource(R.string.empty_list_title),
                            body = stringResource(R.string.empty_list_body),
                            actionLabel = stringResource(R.string.action_refresh),
                            onActionClick = onSync
                        )
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        MinimalEmptyCard(
                            icon = Icons.Outlined.Description,
                            title = stringResource(R.string.empty_search_title),
                            body = stringResource(R.string.empty_search_body)
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { book ->
                        val saved = downloadedMap[book.id]
                        val st = downloadStates[book.id] ?: DownloadState.Idle
                        val parentLabel = if (subtitle.isNotBlank()) "$title • $subtitle" else title
                        PdfDocumentRow(
                            book = book,
                            downloaded = saved,
                            state = st,
                            onOpen = {
                                if (saved != null) onOpenDownloaded(saved.bookId)
                                else onSaveBook(book, parentLabel)
                            },
                            onSave = { onSaveBook(book, parentLabel) },
                            onCancel = { onCancelDownload(book.id) },
                            onDelete = { deleteCandidate = book }
                        )
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = { Text(stringResource(R.string.dialog_delete_body, target.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBook(target.id)
                        deleteCandidate = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = colors.pdfCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScreenTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    val colors = ReaderTheme.colors
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("subscreen_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                title = {
                    Column {
                        ScriptText(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (subtitle.isNotBlank()) {
                            ScriptText(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1
                            )
                        }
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
}
