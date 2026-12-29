package com.ajit.odishabookslibrary.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ajit.odishabookslibrary.core.PdfActionsHelper
import com.ajit.odishabookslibrary.ui.screens.DocumentListScreen
import com.ajit.odishabookslibrary.ui.screens.GradeListScreen
import com.ajit.odishabookslibrary.ui.screens.InfoTabScreen
import com.ajit.odishabookslibrary.ui.screens.LibraryHomeScreen
import com.ajit.odishabookslibrary.ui.screens.PdfViewerScreen
import com.ajit.odishabookslibrary.ui.screens.SavedTabScreen
import com.ajit.odishabookslibrary.ui.screens.SubjectListScreen
import com.ajit.odishabookslibrary.ui.theme.ReaderTheme
import com.example.R

private object AppRoutes {
    const val LIBRARY = "library"
    const val SAVED = "saved"
    const val INFO = "info"
    const val GRADES = "grades/{categoryId}"
    const val SUBJECTS = "subjects/{categoryId}/{classId}"
    const val DOCS_CATEGORY = "docs_cat/{categoryId}"
    const val DOCS_CLASS = "docs_cls/{categoryId}/{classId}"
    const val DOCS_SUBJECT = "docs_sub/{categoryId}/{classId}/{subjectId}"
    const val VIEWER = "viewer/{bookId}"

    fun grades(categoryId: String) = "grades/${Uri.encode(categoryId)}"
    fun subjects(categoryId: String, classId: String) =
        "subjects/${Uri.encode(categoryId)}/${Uri.encode(classId)}"
    fun docsCategory(categoryId: String) = "docs_cat/${Uri.encode(categoryId)}"
    fun docsClass(categoryId: String, classId: String) =
        "docs_cls/${Uri.encode(categoryId)}/${Uri.encode(classId)}"
    fun docsSubject(categoryId: String, classId: String, subjectId: String) =
        "docs_sub/${Uri.encode(categoryId)}/${Uri.encode(classId)}/${Uri.encode(subjectId)}"
    fun viewer(bookId: String) = "viewer/${Uri.encode(bookId)}"
}

@Composable
fun OdishaLibraryApp(viewModel: LibraryViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = ReaderTheme.colors

    val snapshot by viewModel.catalogSnapshot.collectAsStateWithLifecycle()
    val downloadedBooks by viewModel.downloadedBooks.collectAsStateWithLifecycle()
    val downloadedMap by viewModel.downloadedMap.collectAsStateWithLifecycle()
    val totalStorageBytes by viewModel.totalStorageBytes.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val catalogUrl by viewModel.catalogUrl.collectAsStateWithLifecycle()
    val whatsappNumber by viewModel.whatsappNumber.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    var showCatalogDialog by remember { mutableStateOf(false) }
    var showWhatsAppDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.LIBRARY
    val isViewerRoute = currentRoute.startsWith("viewer/")

    val selectedTab = when {
        currentRoute == AppRoutes.SAVED -> AppRoutes.SAVED
        currentRoute == AppRoutes.INFO -> AppRoutes.INFO
        else -> AppRoutes.LIBRARY
    }

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!isViewerRoute) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.border)
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = colors.primaryTint,
                            unselectedIconColor = colors.textMuted,
                            unselectedTextColor = colors.textMuted
                        )
                        NavigationBarItem(
                            selected = selectedTab == AppRoutes.LIBRARY,
                            onClick = { switchTab(AppRoutes.LIBRARY) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppRoutes.LIBRARY) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                                    contentDescription = stringResource(R.string.tab_library)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_library)) },
                            colors = navColors,
                            modifier = Modifier.testTag("tab_library")
                        )
                        NavigationBarItem(
                            selected = selectedTab == AppRoutes.SAVED,
                            onClick = { switchTab(AppRoutes.SAVED) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppRoutes.SAVED) Icons.Filled.DownloadDone else Icons.Outlined.DownloadDone,
                                    contentDescription = stringResource(R.string.tab_saved)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_saved)) },
                            colors = navColors,
                            modifier = Modifier.testTag("tab_saved")
                        )
                        NavigationBarItem(
                            selected = selectedTab == AppRoutes.INFO,
                            onClick = { switchTab(AppRoutes.INFO) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppRoutes.INFO) Icons.Filled.Info else Icons.Outlined.Info,
                                    contentDescription = stringResource(R.string.tab_info)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_info)) },
                            colors = navColors,
                            modifier = Modifier.testTag("tab_info")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoutes.LIBRARY
            ) {
                composable(AppRoutes.LIBRARY) {
                    LibraryHomeScreen(
                        snapshot = snapshot,
                        isOnline = isOnline,
                        isSyncing = isSyncing,
                        downloadedMap = downloadedMap,
                        downloadStates = downloadStates,
                        searchProvider = { q -> viewModel.searchCatalog(q) },
                        onSyncClick = { viewModel.syncCatalog() },
                        onConfigureUrlClick = { showCatalogDialog = true },
                        onCategoryClick = { cat ->
                            if (cat.classes.isNotEmpty() || cat.items.isEmpty()) {
                                navController.navigate(AppRoutes.grades(cat.id))
                            } else {
                                navController.navigate(AppRoutes.docsCategory(cat.id))
                            }
                        },
                        onClassClick = { catId, clsId ->
                            val cls = snapshot.catalog.categories
                                .firstOrNull { it.id == catId }
                                ?.classes?.firstOrNull { it.id == clsId }
                            if (cls != null && cls.subjects.isEmpty() && cls.items.isNotEmpty()) {
                                navController.navigate(AppRoutes.docsClass(catId, clsId))
                            } else {
                                navController.navigate(AppRoutes.subjects(catId, clsId))
                            }
                        },
                        onSubjectClick = { catId, clsId, subId ->
                            navController.navigate(AppRoutes.docsSubject(catId, clsId, subId))
                        },
                        onOpenDownloadedBook = { bookId ->
                            navController.navigate(AppRoutes.viewer(bookId))
                        },
                        onSaveBook = { book, parent -> viewModel.saveBook(book, parent) },
                        onCancelDownload = { viewModel.cancelDownload(it) },
                        onDeleteBook = { viewModel.deleteBook(it) }
                    )
                }

                composable(AppRoutes.SAVED) {
                    SavedTabScreen(
                        downloadedBooks = downloadedBooks,
                        totalStorageBytes = totalStorageBytes,
                        onOpenBook = { bookId -> navController.navigate(AppRoutes.viewer(bookId)) },
                        onDeleteBook = { viewModel.deleteBook(it) },
                        onClearAll = { viewModel.clearAllDownloads() }
                    )
                }

                composable(AppRoutes.INFO) {
                    InfoTabScreen(
                        updates = snapshot.updates,
                        catalogUrl = catalogUrl,
                        themeMode = themeMode,
                        onConfigureUrlClick = { showCatalogDialog = true },
                        onSyncClick = { viewModel.syncCatalog() },
                        onWhatsAppClick = {
                            if (!PdfActionsHelper.openWhatsApp(context, whatsappNumber)) {
                                showWhatsAppDialog = true
                            }
                        },
                        onShareAppClick = { PdfActionsHelper.shareApp(context) },
                        onThemeChange = { viewModel.setThemeMode(it) }
                    )
                }

                composable(
                    route = AppRoutes.GRADES,
                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                ) { entry ->
                    val catId = Uri.decode(entry.arguments?.getString("categoryId").orEmpty())
                    val cat = snapshot.catalog.categories.firstOrNull { it.id == catId }
                    if (cat != null) {
                        GradeListScreen(
                            category = cat,
                            onBack = { navController.popBackStack() },
                            onClassClick = { cls ->
                                if (cls.subjects.isEmpty() && cls.items.isNotEmpty()) {
                                    navController.navigate(AppRoutes.docsClass(cat.id, cls.id))
                                } else {
                                    navController.navigate(AppRoutes.subjects(cat.id, cls.id))
                                }
                            },
                            onSync = { viewModel.syncCatalog() }
                        )
                    }
                }

                composable(
                    route = AppRoutes.SUBJECTS,
                    arguments = listOf(
                        navArgument("categoryId") { type = NavType.StringType },
                        navArgument("classId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val catId = Uri.decode(entry.arguments?.getString("categoryId").orEmpty())
                    val clsId = Uri.decode(entry.arguments?.getString("classId").orEmpty())
                    val cls = snapshot.catalog.categories
                        .firstOrNull { it.id == catId }
                        ?.classes?.firstOrNull { it.id == clsId }
                    if (cls != null) {
                        SubjectListScreen(
                            classItem = cls,
                            onBack = { navController.popBackStack() },
                            onSubjectClick = { sub ->
                                navController.navigate(AppRoutes.docsSubject(catId, clsId, sub.id))
                            },
                            onSync = { viewModel.syncCatalog() }
                        )
                    }
                }

                composable(
                    route = AppRoutes.DOCS_CATEGORY,
                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                ) { entry ->
                    val catId = Uri.decode(entry.arguments?.getString("categoryId").orEmpty())
                    val cat = snapshot.catalog.categories.firstOrNull { it.id == catId }
                    if (cat != null) {
                        DocumentListScreen(
                            title = cat.title,
                            subtitle = cat.subtitle,
                            books = cat.items,
                            downloadedMap = downloadedMap,
                            downloadStates = downloadStates,
                            onBack = { navController.popBackStack() },
                            onOpenDownloaded = { navController.navigate(AppRoutes.viewer(it)) },
                            onSaveBook = { b, p -> viewModel.saveBook(b, p) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onDeleteBook = { viewModel.deleteBook(it) },
                            onSync = { viewModel.syncCatalog() }
                        )
                    }
                }

                composable(
                    route = AppRoutes.DOCS_CLASS,
                    arguments = listOf(
                        navArgument("categoryId") { type = NavType.StringType },
                        navArgument("classId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val catId = Uri.decode(entry.arguments?.getString("categoryId").orEmpty())
                    val clsId = Uri.decode(entry.arguments?.getString("classId").orEmpty())
                    val cls = snapshot.catalog.categories
                        .firstOrNull { it.id == catId }
                        ?.classes?.firstOrNull { it.id == clsId }
                    if (cls != null) {
                        DocumentListScreen(
                            title = cls.title,
                            subtitle = cls.subtitle,
                            books = cls.items,
                            downloadedMap = downloadedMap,
                            downloadStates = downloadStates,
                            onBack = { navController.popBackStack() },
                            onOpenDownloaded = { navController.navigate(AppRoutes.viewer(it)) },
                            onSaveBook = { b, p -> viewModel.saveBook(b, p) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onDeleteBook = { viewModel.deleteBook(it) },
                            onSync = { viewModel.syncCatalog() }
                        )
                    }
                }

                composable(
                    route = AppRoutes.DOCS_SUBJECT,
                    arguments = listOf(
                        navArgument("categoryId") { type = NavType.StringType },
                        navArgument("classId") { type = NavType.StringType },
                        navArgument("subjectId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val catId = Uri.decode(entry.arguments?.getString("categoryId").orEmpty())
                    val clsId = Uri.decode(entry.arguments?.getString("classId").orEmpty())
                    val subId = Uri.decode(entry.arguments?.getString("subjectId").orEmpty())
                    val cls = snapshot.catalog.categories
                        .firstOrNull { it.id == catId }
                        ?.classes?.firstOrNull { it.id == clsId }
                    val sub = cls?.subjects?.firstOrNull { it.id == subId }
                    if (sub != null) {
                        DocumentListScreen(
                            title = sub.title,
                            subtitle = listOfNotNull(
                                cls.title,
                                sub.subtitle.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            books = sub.items,
                            downloadedMap = downloadedMap,
                            downloadStates = downloadStates,
                            onBack = { navController.popBackStack() },
                            onOpenDownloaded = { navController.navigate(AppRoutes.viewer(it)) },
                            onSaveBook = { b, p -> viewModel.saveBook(b, p) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onDeleteBook = { viewModel.deleteBook(it) },
                            onSync = { viewModel.syncCatalog() }
                        )
                    }
                }

                composable(
                    route = AppRoutes.VIEWER,
                    arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                ) { entry ->
                    val bookId = Uri.decode(entry.arguments?.getString("bookId").orEmpty())
                    val book by viewModel.observeDownloadedBook(bookId)
                        .collectAsStateWithLifecycle(initialValue = downloadedMap[bookId])
                    val bookmarks by viewModel.observeBookmarks(bookId)
                        .collectAsStateWithLifecycle(initialValue = emptyList())

                    PdfViewerScreen(
                        book = book,
                        bookmarks = bookmarks,
                        onBack = { navController.popBackStack() },
                        onDeleteBook = { viewModel.deleteBook(it) },
                        onToggleBookmark = { idx, bm -> viewModel.toggleBookmark(bookId, idx, bm) },
                        onLastReadPageChanged = { idx -> viewModel.updateLastReadPage(bookId, idx) }
                    )
                }
            }
        }
    }

    if (showCatalogDialog) {
        var input by remember(catalogUrl) {
            mutableStateOf(
                if (catalogUrl.contains("YOUR_GITHUB_USERNAME", ignoreCase = true)) "" else catalogUrl
            )
        }
        AlertDialog(
            onDismissRequest = { showCatalogDialog = false },
            title = { Text("Connect GitHub Catalog") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter just your GitHub username (uses /odisha-books-library-data/main/catalog.json) or paste a full HTTPS catalog.json URL.")
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("GitHub username or HTTPS URL") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_url_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCatalogDialog = false
                        viewModel.configureFromGitHubInput(input)
                    },
                    modifier = Modifier.testTag("catalog_url_save")
                ) {
                    Text(stringResource(R.string.action_save_url))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCatalogDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showWhatsAppDialog) {
        var numberInput by remember(whatsappNumber) {
            mutableStateOf(whatsappNumber.filter { it.isDigit() })
        }
        AlertDialog(
            onDismissRequest = { showWhatsAppDialog = false },
            title = { Text("Set WhatsApp Support Number") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your full WhatsApp number with country code (digits only, e.g., 919876543210).")
                    OutlinedTextField(
                        value = numberInput,
                        onValueChange = { s -> numberInput = s.filter { it.isDigit() } },
                        label = { Text("Country code + number") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_number_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWhatsAppDialog = false
                        viewModel.setWhatsAppNumber(numberInput)
                    },
                    modifier = Modifier.testTag("whatsapp_number_save")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWhatsAppDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
