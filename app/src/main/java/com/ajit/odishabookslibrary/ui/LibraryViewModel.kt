package com.ajit.odishabookslibrary.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ajit.odishabookslibrary.AppContainer
import com.ajit.odishabookslibrary.OdishaBooksApplication
import com.ajit.odishabookslibrary.core.AppConfig
import com.ajit.odishabookslibrary.data.local.BookmarkEntity
import com.ajit.odishabookslibrary.data.local.DownloadedBookEntity
import com.ajit.odishabookslibrary.data.model.BookDto
import com.ajit.odishabookslibrary.data.model.CatalogResponse
import com.ajit.odishabookslibrary.data.model.DownloadState
import com.ajit.odishabookslibrary.data.model.SearchHit
import com.ajit.odishabookslibrary.data.repository.CatalogSnapshot
import com.ajit.odishabookslibrary.data.repository.SyncResult
import com.ajit.odishabookslibrary.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(
    application: Application,
    container: AppContainer
) : AndroidViewModel(application) {

    private val catalogRepo = container.catalogRepository
    private val downloadManager = container.downloadManager
    private val preferences = container.preferences

    val catalogSnapshot: StateFlow<CatalogSnapshot> = catalogRepo.catalogSnapshot
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CatalogSnapshot(
                catalog = CatalogResponse(),
                updates = emptyList(),
                hasRemoteCache = false,
                sourceUrl = AppConfig.DEFAULT_CATALOG_URL,
                syncedAtMillis = 0L
            )
        )

    val downloadedBooks: StateFlow<List<DownloadedBookEntity>> = downloadManager.downloadedBooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedMap: StateFlow<Map<String, DownloadedBookEntity>> = downloadedBooks
        .map { list -> list.associateBy { it.bookId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val totalStorageBytes: StateFlow<Long> = downloadedBooks
        .map { list -> list.sumOf { it.sizeBytes } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val downloadStates: StateFlow<Map<String, DownloadState>> = downloadManager.states

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val catalogUrl: StateFlow<String> = preferences.catalogUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig.DEFAULT_CATALOG_URL)

    val whatsappNumber: StateFlow<String> = preferences.whatsappNumber
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig.WHATSAPP_NUMBER)

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isOnline = MutableStateFlow(checkOnline(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkOnline(getApplication())
        }
    }

    init {
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(req, networkCallback)
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { cm?.unregisterNetworkCallback(networkCallback) }
    }

    fun syncCatalog(overrideUrl: String? = null) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            when (val res = catalogRepo.syncCatalog(overrideUrl)) {
                is SyncResult.Synced -> _events.emit("Catalog synced.")
                is SyncResult.NeedsConfiguration -> _events.emit(res.message)
                is SyncResult.OfflineFallback -> _events.emit(res.message)
            }
            _isSyncing.value = false
        }
    }

    fun saveBook(book: BookDto, parentLabel: String) {
        downloadManager.download(book, parentLabel) { msg ->
            _events.tryEmit(msg)
        }
    }

    fun cancelDownload(bookId: String) {
        downloadManager.cancel(bookId)
    }

    fun deleteBook(bookId: String) {
        viewModelScope.launch {
            downloadManager.deleteBook(bookId)
            _events.emit("Local copy deleted.")
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            downloadManager.clearAll()
            _events.emit("All offline PDFs cleared.")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setWhatsAppNumber(raw: String) {
        viewModelScope.launch {
            preferences.setWhatsAppNumber(raw)
            val clean = raw.filter { it.isDigit() }
            if (clean.length >= 8) {
                _events.emit("WhatsApp number updated.")
            } else {
                _events.emit("Enter country code + number (digits only).")
            }
        }
    }

    fun configureFromGitHubInput(rawInput: String) {
        val trimmed = rawInput.trim()
        val url = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.contains("/") -> {
                val cleanPath = trimmed.removePrefix("github.com/").trim('/')
                "https://raw.githubusercontent.com/$cleanPath/main/catalog.json"
            }
            trimmed.isNotBlank() ->
                "https://raw.githubusercontent.com/$trimmed/odisha-books-library-data/main/catalog.json"
            else -> AppConfig.DEFAULT_CATALOG_URL
        }
        syncCatalog(url)
    }

    fun showMessage(msg: String) {
        _events.tryEmit(msg)
    }

    fun observeDownloadedBook(bookId: String): Flow<DownloadedBookEntity?> =
        downloadManager.observeDownloadedBook(bookId)

    fun observeBookmarks(bookId: String): Flow<List<BookmarkEntity>> =
        downloadManager.observeBookmarks(bookId)

    fun toggleBookmark(bookId: String, pageIndex: Int, isBookmarked: Boolean) {
        viewModelScope.launch {
            downloadManager.toggleBookmark(bookId, pageIndex, isBookmarked)
            _events.emit(if (isBookmarked) "Bookmark removed" else "Bookmarked page ${pageIndex + 1}")
        }
    }

    fun updateLastReadPage(bookId: String, pageIndex: Int) {
        viewModelScope.launch { downloadManager.updateLastReadPage(bookId, pageIndex) }
    }

    fun searchCatalog(query: String): List<SearchHit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val hits = mutableListOf<SearchHit>()
        val categories = catalogSnapshot.value.catalog.categories
        for (cat in categories) {
            if (cat.title.contains(q, true) || cat.subtitle.contains(q, true)) {
                hits += SearchHit.CategoryHit(cat)
            }
            for (book in cat.items) {
                if (book.title.contains(q, true) || book.subtitle.contains(q, true)) {
                    hits += SearchHit.BookHit(cat.title, book)
                }
            }
            for (cls in cat.classes) {
                if (cls.title.contains(q, true) || cls.subtitle.contains(q, true)) {
                    hits += SearchHit.ClassHit(cat.id, cat.title, cls)
                }
                for (book in cls.items) {
                    if (book.title.contains(q, true) || book.subtitle.contains(q, true)) {
                        hits += SearchHit.BookHit("${cat.title} › ${cls.title}", book)
                    }
                }
                for (sub in cls.subjects) {
                    if (sub.title.contains(q, true) || sub.subtitle.contains(q, true)) {
                        hits += SearchHit.SubjectHit(cat.id, cls.id, cls.title, sub)
                    }
                    for (book in sub.items) {
                        if (book.title.contains(q, true) || book.subtitle.contains(q, true)) {
                            hits += SearchHit.BookHit("${cls.title} › ${sub.title}", book)
                        }
                    }
                }
            }
        }
        return hits
    }

    private fun checkOnline(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as OdishaBooksApplication
                LibraryViewModel(app, app.container)
            }
        }
    }
}
