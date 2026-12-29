package com.ajit.odishabookslibrary.data.repository

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.ajit.odishabookslibrary.data.local.BookmarkEntity
import com.ajit.odishabookslibrary.data.local.DownloadedBookEntity
import com.ajit.odishabookslibrary.data.local.LibraryDao
import com.ajit.odishabookslibrary.data.model.BookDto
import com.ajit.odishabookslibrary.data.model.DownloadState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class PdfDownloadManager(
    private val context: Context,
    private val dao: LibraryDao,
    private val okHttpClient: OkHttpClient = CatalogRepository.defaultClient()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()

    private val _states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val states: StateFlow<Map<String, DownloadState>> = _states.asStateFlow()

    val downloadedBooks: Flow<List<DownloadedBookEntity>> = dao.observeDownloadedBooks()

    private val booksDir: File
        get() = File(context.filesDir, "books").apply { if (!exists()) mkdirs() }

    private fun safeFileName(bookId: String): String {
        val clean = bookId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "doc" }
        return "$clean.pdf"
    }

    fun observeDownloadedBook(bookId: String): Flow<DownloadedBookEntity?> =
        dao.observeDownloadedBook(bookId)

    fun observeBookmarks(bookId: String): Flow<List<BookmarkEntity>> =
        dao.observeBookmarksForBook(bookId)

    suspend fun toggleBookmark(bookId: String, pageIndex: Int, isBookmarked: Boolean) {
        if (isBookmarked) {
            dao.deleteBookmark(bookId, pageIndex)
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    bookId = bookId,
                    pageIndex = pageIndex,
                    label = "Page ${pageIndex + 1}"
                )
            )
        }
    }

    suspend fun updateLastReadPage(bookId: String, pageIndex: Int) {
        dao.updateLastReadPage(bookId, pageIndex)
    }

    fun download(book: BookDto, parentLabel: String, onMessage: (String) -> Unit) {
        if (book.pdfUrl.isBlank()) {
            val msg = "Missing PDF URL in catalog.json for this item."
            _states.update { it + (book.id to DownloadState.Failed(msg)) }
            onMessage(msg)
            return
        }
        if (!book.pdfUrl.startsWith("https://", ignoreCase = true)) {
            val msg = "Only HTTPS PDF URLs are permitted."
            _states.update { it + (book.id to DownloadState.Failed(msg)) }
            onMessage(msg)
            return
        }
        if (jobs.containsKey(book.id)) return

        val job = scope.launch {
            val target = File(booksDir, safeFileName(book.id))
            val temp = File(booksDir, "${safeFileName(book.id)}.tmp")
            _states.update { it + (book.id to DownloadState.Downloading(null, 0L, 0L)) }

            try {
                val req = Request.Builder().url(book.pdfUrl).build()
                okHttpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        throw IOException("HTTP ${res.code} while downloading PDF.")
                    }
                    val body = res.body ?: throw IOException("Empty PDF response.")
                    val total = body.contentLength().coerceAtLeast(0L)
                    val digest = MessageDigest.getInstance("SHA-256")
                    val buf = ByteArray(16 * 1024)
                    var readTotal = 0L
                    var headerVerified = false

                    body.byteStream().use { input ->
                        FileOutputStream(temp).use { out ->
                            while (true) {
                                val n = input.read(buf)
                                if (n == -1) break
                                if (!headerVerified && n >= 5) {
                                    val sig = String(buf, 0, 5, Charsets.US_ASCII)
                                    if (sig != "%PDF-") {
                                        throw IOException("File is not a valid PDF document.")
                                    }
                                    headerVerified = true
                                }
                                out.write(buf, 0, n)
                                digest.update(buf, 0, n)
                                readTotal += n
                                val pct = if (total > 0L) (readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
                                _states.update {
                                    it + (book.id to DownloadState.Downloading(pct, readTotal, total))
                                }
                            }
                            out.flush()
                        }
                    }

                    if (readTotal <= 0L) {
                        throw IOException("Downloaded file is empty.")
                    }

                    val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                    val expectedSha = book.sha256.trim().lowercase()
                    val isHexSha256 = expectedSha.length == 64 && expectedSha.all { it in '0'..'9' || it in 'a'..'f' }
                    if (isHexSha256 && actualSha != expectedSha) {
                        throw IOException("SHA-256 verification failed.")
                    }

                    if (target.exists()) target.delete()
                    if (!temp.renameTo(target)) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                    }

                    val pages = countPages(target)
                    dao.upsertDownloadedBook(
                        DownloadedBookEntity(
                            bookId = book.id,
                            title = book.title,
                            subtitle = book.subtitle,
                            parentLabel = parentLabel,
                            localPath = target.absolutePath,
                            sizeBytes = target.length(),
                            sha256 = actualSha,
                            isVerified = headerVerified && readTotal > 0L,
                            pageCount = pages,
                            lastReadPage = 0,
                            downloadedAtMillis = System.currentTimeMillis()
                        )
                    )
                    _states.update { it - book.id }
                    withContext(Dispatchers.Main) {
                        onMessage("Saved \"${book.title}\" for offline reading.")
                    }
                }
            } catch (e: CancellationException) {
                temp.delete()
                _states.update { it - book.id }
                throw e
            } catch (e: Exception) {
                temp.delete()
                val err = e.message ?: "Download failed. Tap Retry."
                _states.update { it + (book.id to DownloadState.Failed(err)) }
                withContext(Dispatchers.Main) { onMessage(err) }
            } finally {
                jobs.remove(book.id)
            }
        }
        jobs[book.id] = job
    }

    fun cancel(bookId: String) {
        jobs.remove(bookId)?.cancel()
        _states.update { it - bookId }
    }

    suspend fun deleteBook(bookId: String) = withContext(Dispatchers.IO) {
        cancel(bookId)
        File(booksDir, safeFileName(bookId)).delete()
        dao.deleteBookmarksForBook(bookId)
        dao.deleteDownloadedBook(bookId)
        _states.update { it - bookId }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        booksDir.listFiles()?.forEach { it.delete() }
        dao.clearAllBookmarks()
        dao.clearAllDownloadedBooks()
        _states.value = emptyMap()
    }

    private fun countPages(file: File): Int = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
    }.getOrDefault(0)
}
