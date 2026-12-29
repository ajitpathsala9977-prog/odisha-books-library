package com.ajit.odishabookslibrary.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ajit.odishabookslibrary.core.AppConfig
import com.ajit.odishabookslibrary.data.local.DownloadedBookEntity
import com.ajit.odishabookslibrary.data.model.BookDto
import com.ajit.odishabookslibrary.data.model.CategoryDto
import com.ajit.odishabookslibrary.data.model.DownloadState
import com.ajit.odishabookslibrary.data.model.SearchHit
import com.ajit.odishabookslibrary.data.repository.CatalogSnapshot
import com.ajit.odishabookslibrary.ui.components.CategoryTileCard
import com.ajit.odishabookslibrary.ui.components.CompactSearchField
import com.ajit.odishabookslibrary.ui.components.PdfDocumentRow
import com.ajit.odishabookslibrary.ui.components.ScriptText
import com.ajit.odishabookslibrary.ui.components.SectionRowCard
import com.ajit.odishabookslibrary.ui.components.iconForCategoryKey
import com.ajit.odishabookslibrary.ui.theme.ReaderTheme
import com.example.R

@Composable
fun LibraryHomeScreen(
    snapshot: CatalogSnapshot,
    isOnline: Boolean,
    isSyncing: Boolean,
    downloadedMap: Map<String, DownloadedBookEntity>,
    downloadStates: Map<String, DownloadState>,
    searchProvider: (String) -> List<SearchHit>,
    onSyncClick: () -> Unit,
    onConfigureUrlClick: () -> Unit,
    onCategoryClick: (CategoryDto) -> Unit,
    onClassClick: (String, String) -> Unit,
    onSubjectClick: (String, String, String) -> Unit,
    onOpenDownloadedBook: (String) -> Unit,
    onSaveBook: (BookDto, String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteBook: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = ReaderTheme.colors
    val catalog = snapshot.catalog
    var query by remember { mutableStateOf("") }
    var showSchema by remember { mutableStateOf(false) }

    val searchHits by remember(query, catalog) {
        derivedStateOf { searchProvider(query) }
    }

    val categoryPairs by remember(catalog.categories) {
        derivedStateOf { catalog.categories.chunked(2) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact App Title + Sync Status Chip
            item(key = "top_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    SyncStatusChip(
                        isOnline = isOnline,
                        isSyncing = isSyncing,
                        hasCache = snapshot.hasRemoteCache,
                        onClick = onSyncClick
                    )
                }
            }

            // Compact Top Search Bar
            item(key = "search_bar") {
                CompactSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(R.string.action_search_hint)
                )
            }

            // Single-line announcement strip ONLY when enabled in catalog.json
            if (catalog.announcement.isVisible && query.isBlank()) {
                item(key = "announcement_strip") {
                    val linkUrl = catalog.announcement.url.trim()
                    val canOpenLink = linkUrl.startsWith("https://", ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.primaryTint,
                        border = BorderStroke(1.dp, colors.primaryBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (canOpenLink) {
                                    Modifier.clickable {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(linkUrl))
                                            )
                                        }
                                    }
                                } else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            ScriptText(
                                text = catalog.announcement.title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Search Results View
            if (query.isNotBlank()) {
                if (searchHits.isEmpty()) {
                    item(key = "no_search_results") {
                        MinimalEmptyCard(
                            icon = Icons.Outlined.SearchOff,
                            title = stringResource(R.string.empty_search_title),
                            body = stringResource(R.string.empty_search_body)
                        )
                    }
                } else {
                    items(items = searchHits, key = { it.key }) { hit ->
                        when (hit) {
                            is SearchHit.CategoryHit -> SectionRowCard(
                                title = hit.category.title,
                                subtitle = hit.category.subtitle,
                                metaText = "${hit.category.childCount} ${hit.category.childUnitLabel}",
                                leadingIcon = iconForCategoryKey(hit.category.iconKey),
                                onClick = { onCategoryClick(hit.category) }
                            )
                            is SearchHit.ClassHit -> SectionRowCard(
                                title = hit.classItem.title,
                                subtitle = listOfNotNull(
                                    hit.categoryTitle,
                                    hit.classItem.subtitle.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                metaText = "${hit.classItem.childCount}",
                                leadingIcon = Icons.Outlined.School,
                                onClick = { onClassClick(hit.categoryId, hit.classItem.id) }
                            )
                            is SearchHit.SubjectHit -> SectionRowCard(
                                title = hit.subject.title,
                                subtitle = hit.classTitle,
                                metaText = "${hit.subject.items.size} PDFs",
                                leadingIcon = Icons.Outlined.MenuBook,
                                onClick = { onSubjectClick(hit.categoryId, hit.classId, hit.subject.id) }
                            )
                            is SearchHit.BookHit -> {
                                val saved = downloadedMap[hit.book.id]
                                val st = downloadStates[hit.book.id] ?: DownloadState.Idle
                                PdfDocumentRow(
                                    book = hit.book,
                                    downloaded = saved,
                                    state = st,
                                    parentHint = hit.parentLabel,
                                    onOpen = {
                                        if (saved != null) onOpenDownloadedBook(saved.bookId)
                                        else onSaveBook(hit.book, hit.parentLabel)
                                    },
                                    onSave = { onSaveBook(hit.book, hit.parentLabel) },
                                    onCancel = { onCancelDownload(hit.book.id) },
                                    onDelete = { onDeleteBook(hit.book.id) }
                                )
                            }
                        }
                    }
                }
            } else if (catalog.categories.isEmpty()) {
                // Clean dynamic-catalog onboarding card (zero hardcoded textbooks/chapters!)
                item(key = "empty_catalog_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primaryTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.empty_catalog_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.empty_catalog_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onConfigureUrlClick,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("configure_catalog_button")
                                ) {
                                    Text(
                                        text = "Set Catalog URL",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onSyncClick,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("retry_sync_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_retry),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Expandable JSON format guide for self-hosted GitHub catalog.json
                item(key = "schema_card") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showSchema = !showSchema }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Code,
                                        contentDescription = null,
                                        tint = colors.actionAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "catalog.json format reference",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = if (showSchema) "Hide" else "Show",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (showSchema) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = AppConfig.SAMPLE_CATALOG_SCHEMA,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // 2-Column Compact Category Tiles
                items(
                    items = categoryPairs,
                    key = { pair -> pair.joinToString("_") { it.id } }
                ) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { cat ->
                            CategoryTileCard(
                                title = cat.title,
                                subtitle = cat.subtitle,
                                metaLabel = "${cat.childCount} ${cat.childUnitLabel}",
                                icon = iconForCategoryKey(cat.iconKey),
                                onClick = { onCategoryClick(cat) },
                                modifier = Modifier.weight(1f),
                                testTag = "tile_${cat.id}"
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (AppConfig.ENABLE_AD_SLOTS) {
                item(key = "ad_slot_flag") { Spacer(modifier = Modifier.height(2.dp)) }
            }
        }
    }
}

@Composable
private fun SyncStatusChip(
    isOnline: Boolean,
    isSyncing: Boolean,
    hasCache: Boolean,
    onClick: () -> Unit
) {
    val colors = ReaderTheme.colors
    val label = when {
        isSyncing -> stringResource(R.string.status_syncing)
        isOnline -> stringResource(R.string.status_online)
        hasCache -> stringResource(R.string.status_cached_offline)
        else -> stringResource(R.string.status_cached_offline)
    }
    val tint = when {
        isSyncing -> colors.actionAccent
        isOnline -> colors.offlineGreen
        else -> colors.textMuted
    }
    val bg = when {
        isSyncing -> colors.actionTint
        isOnline -> colors.offlineTint
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
            .clickable(enabled = !isSyncing, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("sync_status_chip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (isSyncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 2.dp,
                color = tint
            )
        } else {
            Icon(
                imageVector = when {
                    isOnline -> Icons.Outlined.CloudDone
                    else -> Icons.Outlined.CloudOff
                },
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1
        )
        if (!isSyncing) {
            Icon(
                imageVector = Icons.Outlined.Sync,
                contentDescription = stringResource(R.string.action_refresh),
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
fun MinimalEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ReaderTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.primaryTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
