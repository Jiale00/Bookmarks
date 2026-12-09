package com.example.bookmarks.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore("settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val lastSyncTimeKey = longPreferencesKey("last_sync_time")
    private val etagKey = stringPreferencesKey("remote_etag")
    private val themeKey = stringPreferencesKey("theme")
    private val autoSyncKey = stringPreferencesKey("auto_sync")

    val lastSyncTime: Flow<Long> = context.settingsDataStore.data.map { it[lastSyncTimeKey] ?: 0L }
    val etag: Flow<String?> = context.settingsDataStore.data.map { it[etagKey] }

    val themeMode: Flow<String> = context.settingsDataStore.data.map { it[themeKey] ?: "system" }
    val autoSyncEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[autoSyncKey] != "off" }

    suspend fun setLastSyncTime(time: Long) {
        context.settingsDataStore.edit { it[lastSyncTimeKey] = time }
    }

    suspend fun setEtag(tag: String?) {
        context.settingsDataStore.edit { prefs ->
            if (tag == null) prefs.remove(etagKey) else prefs[etagKey] = tag
        }
    }

    suspend fun setTheme(mode: String) {
        context.settingsDataStore.edit { it[themeKey] = mode }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        context.settingsDataStore.edit { it[autoSyncKey] = if (enabled) "on" else "off" }
    }
}
