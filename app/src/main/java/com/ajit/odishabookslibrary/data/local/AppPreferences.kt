package com.ajit.odishabookslibrary.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ajit.odishabookslibrary.core.AppConfig
import com.ajit.odishabookslibrary.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.readerPrefs: DataStore<Preferences> by preferencesDataStore(
    name = "odisha_reader_prefs"
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CATALOG_URL = stringPreferencesKey("catalog_url")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val ANNOUNCEMENTS_JSON = stringPreferencesKey("announcements_json")
        val WHATSAPP_NUMBER = stringPreferencesKey("whatsapp_number")
    }

    val themeMode: Flow<ThemeMode> = context.readerPrefs.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    val catalogUrl: Flow<String> = context.readerPrefs.data.map { prefs ->
        prefs[Keys.CATALOG_URL]?.takeIf { it.isNotBlank() } ?: AppConfig.DEFAULT_CATALOG_URL
    }

    val lastSyncMillis: Flow<Long> = context.readerPrefs.data.map { prefs ->
        prefs[Keys.LAST_SYNC_MILLIS] ?: 0L
    }

    val announcementsJson: Flow<String> = context.readerPrefs.data.map { prefs ->
        prefs[Keys.ANNOUNCEMENTS_JSON].orEmpty()
    }

    val whatsappNumber: Flow<String> = context.readerPrefs.data.map { prefs ->
        prefs[Keys.WHATSAPP_NUMBER]?.takeIf { it.isNotBlank() } ?: AppConfig.WHATSAPP_NUMBER
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.readerPrefs.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCatalogUrl(url: String) {
        context.readerPrefs.edit {
            it[Keys.CATALOG_URL] = url.trim().ifBlank { AppConfig.DEFAULT_CATALOG_URL }
        }
    }

    suspend fun setLastSyncMillis(millis: Long) {
        context.readerPrefs.edit { it[Keys.LAST_SYNC_MILLIS] = millis }
    }

    suspend fun setAnnouncementsJson(raw: String) {
        context.readerPrefs.edit { it[Keys.ANNOUNCEMENTS_JSON] = raw }
    }

    suspend fun setWhatsAppNumber(number: String) {
        val digitsOnly = number.filter { it.isDigit() }
        context.readerPrefs.edit {
            it[Keys.WHATSAPP_NUMBER] = digitsOnly.ifBlank { AppConfig.WHATSAPP_NUMBER }
        }
    }

    suspend fun getCatalogUrlOnce(): String = catalogUrl.first()
}
