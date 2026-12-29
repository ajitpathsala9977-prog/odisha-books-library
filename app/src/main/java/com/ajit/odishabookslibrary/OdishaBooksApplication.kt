package com.ajit.odishabookslibrary

import android.app.Application
import com.ajit.odishabookslibrary.data.local.AppDatabase
import com.ajit.odishabookslibrary.data.local.AppPreferences
import com.ajit.odishabookslibrary.data.repository.CatalogRepository
import com.ajit.odishabookslibrary.data.repository.PdfDownloadManager

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.getInstance(application)
    val preferences: AppPreferences = AppPreferences(application)
    val catalogRepository: CatalogRepository = CatalogRepository(
        context = application,
        dao = database.libraryDao(),
        preferences = preferences
    )
    val downloadManager: PdfDownloadManager = PdfDownloadManager(
        context = application,
        dao = database.libraryDao()
    )
}

class OdishaBooksApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
