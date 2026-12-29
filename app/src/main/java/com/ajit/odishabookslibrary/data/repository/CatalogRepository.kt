package com.ajit.odishabookslibrary.data.repository

import android.content.Context
import com.ajit.odishabookslibrary.core.AppConfig
import com.ajit.odishabookslibrary.data.local.AppPreferences
import com.ajit.odishabookslibrary.data.local.CatalogCacheEntity
import com.ajit.odishabookslibrary.data.local.LibraryDao
import com.ajit.odishabookslibrary.data.model.AnnouncementsFeedDto
import com.ajit.odishabookslibrary.data.model.CatalogResponse
import com.ajit.odishabookslibrary.data.model.UpdateItemDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class CatalogSnapshot(
    val catalog: CatalogResponse,
    val updates: List<UpdateItemDto>,
    val hasRemoteCache: Boolean,
    val sourceUrl: String,
    val syncedAtMillis: Long
)

sealed interface SyncResult {
    data class Synced(val catalog: CatalogResponse) : SyncResult
    data class NeedsConfiguration(val message: String) : SyncResult
    data class OfflineFallback(val message: String) : SyncResult
}

class CatalogRepository(
    private val context: Context,
    private val dao: LibraryDao,
    private val preferences: AppPreferences,
    private val okHttpClient: OkHttpClient = defaultClient()
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val catalogAdapter = moshi.adapter(CatalogResponse::class.java)
    private val announcementsAdapter = moshi.adapter(AnnouncementsFeedDto::class.java)

    private val emptyFallbackCatalog: CatalogResponse by lazy {
        runCatching {
            val raw = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
            parseAndValidateCatalog(raw) ?: CatalogResponse()
        }.getOrDefault(CatalogResponse())
    }

    val catalogSnapshot: Flow<CatalogSnapshot> = combine(
        dao.observeCatalogCache(),
        preferences.announcementsJson
    ) { cache, rawUpdates ->
        val updates = parseUpdatesSafe(rawUpdates)
        if (cache != null) {
            val parsed = parseAndValidateCatalog(cache.rawJson)
            if (parsed != null) {
                return@combine CatalogSnapshot(
                    catalog = parsed,
                    updates = updates,
                    hasRemoteCache = true,
                    sourceUrl = cache.sourceUrl,
                    syncedAtMillis = cache.syncedAtMillis
                )
            }
        }
        CatalogSnapshot(
            catalog = emptyFallbackCatalog,
            updates = updates,
            hasRemoteCache = false,
            sourceUrl = AppConfig.DEFAULT_CATALOG_URL,
            syncedAtMillis = 0L
        )
    }

    suspend fun syncCatalog(overrideUrl: String? = null): SyncResult = withContext(Dispatchers.IO) {
        val url = (overrideUrl ?: preferences.getCatalogUrlOnce()).trim()
        if (overrideUrl != null) {
            preferences.setCatalogUrl(url)
        }

        if (url.isBlank() || AppConfig.isPlaceholderCatalogUrl(url)) {
            return@withContext SyncResult.NeedsConfiguration(
                "Set your live GitHub catalog.json URL to sync content."
            )
        }

        if (!url.startsWith("https://", ignoreCase = true)) {
            return@withContext SyncResult.OfflineFallback("Catalog URL must use HTTPS.")
        }

        try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            okHttpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext SyncResult.OfflineFallback(
                        "Remote returned HTTP ${res.code}. Keeping cached catalog."
                    )
                }
                val body = res.body?.string()
                    ?: return@withContext SyncResult.OfflineFallback("Empty catalog response.")

                val validated = parseAndValidateCatalog(body)
                    ?: return@withContext SyncResult.OfflineFallback(
                        "catalog.json failed schema validation. Keeping cached data."
                    )

                val now = System.currentTimeMillis()
                dao.saveCatalogCache(
                    CatalogCacheEntity(
                        id = 1,
                        rawJson = body,
                        sourceUrl = url,
                        version = validated.version,
                        updatedAt = validated.updatedAt,
                        syncedAtMillis = now
                    )
                )
                preferences.setLastSyncMillis(now)

                // Best-effort sync of optional sibling announcements.json
                syncOptionalAnnouncements(url)

                SyncResult.Synced(validated)
            }
        } catch (_: IOException) {
            SyncResult.OfflineFallback("Offline. Showing cached catalog.")
        } catch (_: IllegalArgumentException) {
            SyncResult.OfflineFallback("Invalid HTTPS catalog URL.")
        }
    }

    private suspend fun syncOptionalAnnouncements(catalogUrl: String) {
        val announcementsUrl = AppConfig.announcementsUrlFor(catalogUrl)
        if (!announcementsUrl.startsWith("https://", ignoreCase = true)) return
        val validJson = runCatching {
            val req = Request.Builder()
                .url(announcementsUrl)
                .header("Accept", "application/json")
                .build()
            okHttpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body?.string().orEmpty()
                if (announcementsAdapter.fromJson(body) != null) body else null
            }
        }.getOrNull()
        if (validJson != null) {
            preferences.setAnnouncementsJson(validJson)
        }
    }

    private fun parseAndValidateCatalog(rawJson: String): CatalogResponse? {
        return runCatching {
            val parsed = catalogAdapter.fromJson(rawJson) ?: return null
            if (parsed.version < 1) return null
            val cleanCategories = parsed.categories
                .filter { it.id.isNotBlank() && it.title.isNotBlank() }
                .map { cat ->
                    cat.copy(
                        classes = cat.classes
                            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
                            .map { cls ->
                                cls.copy(
                                    subjects = cls.subjects
                                        .filter { it.id.isNotBlank() && it.title.isNotBlank() }
                                        .map { sub ->
                                            sub.copy(
                                                items = sub.items.filter { it.id.isNotBlank() && it.title.isNotBlank() }
                                            )
                                        },
                                    items = cls.items.filter { it.id.isNotBlank() && it.title.isNotBlank() }
                                )
                            },
                        items = cat.items.filter { it.id.isNotBlank() && it.title.isNotBlank() }
                    )
                }
            parsed.copy(categories = cleanCategories)
        }.getOrNull()
    }

    private fun parseUpdatesSafe(rawJson: String): List<UpdateItemDto> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            announcementsAdapter.fromJson(rawJson)
                ?.items
                ?.filter { it.id.isNotBlank() && it.title.isNotBlank() }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
