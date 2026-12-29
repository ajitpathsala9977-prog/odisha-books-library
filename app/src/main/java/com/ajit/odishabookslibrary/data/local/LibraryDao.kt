package com.ajit.odishabookslibrary.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM catalog_cache WHERE id = 1")
    fun observeCatalogCache(): Flow<CatalogCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCatalogCache(cache: CatalogCacheEntity)

    @Query("SELECT * FROM downloaded_books ORDER BY downloadedAtMillis DESC")
    fun observeDownloadedBooks(): Flow<List<DownloadedBookEntity>>

    @Query("SELECT * FROM downloaded_books WHERE bookId = :bookId LIMIT 1")
    fun observeDownloadedBook(bookId: String): Flow<DownloadedBookEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedBook(book: DownloadedBookEntity)

    @Query("UPDATE downloaded_books SET lastReadPage = :pageIndex WHERE bookId = :bookId")
    suspend fun updateLastReadPage(bookId: String, pageIndex: Int)

    @Query("DELETE FROM downloaded_books WHERE bookId = :bookId")
    suspend fun deleteDownloadedBook(bookId: String)

    @Query("DELETE FROM downloaded_books")
    suspend fun clearAllDownloadedBooks()

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY pageIndex ASC")
    fun observeBookmarksForBook(bookId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId AND pageIndex = :pageIndex")
    suspend fun deleteBookmark(bookId: String, pageIndex: Int)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId")
    suspend fun deleteBookmarksForBook(bookId: String)

    @Query("DELETE FROM bookmarks")
    suspend fun clearAllBookmarks()
}
