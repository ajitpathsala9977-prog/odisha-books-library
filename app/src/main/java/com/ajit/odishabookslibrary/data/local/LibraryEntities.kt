package com.ajit.odishabookslibrary.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "catalog_cache")
data class CatalogCacheEntity(
    @PrimaryKey val id: Int = 1,
    val rawJson: String,
    val sourceUrl: String,
    val version: Int,
    val updatedAt: String,
    val syncedAtMillis: Long
)

@Entity(tableName = "downloaded_books")
data class DownloadedBookEntity(
    @PrimaryKey val bookId: String,
    val title: String,
    val subtitle: String,
    val parentLabel: String,
    val localPath: String,
    val sizeBytes: Long,
    val sha256: String,
    val isVerified: Boolean,
    val pageCount: Int,
    val lastReadPage: Int = 0,
    val downloadedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["bookId", "pageIndex"], unique = true)]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bookId: String,
    val pageIndex: Int,
    val label: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
