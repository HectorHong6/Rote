package com.rote.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rote.app.ui.theme.FontSizeLevel
import com.rote.app.ui.theme.ThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "rote_settings")

class SettingsStore(context: Context) {

    private val appContext = context.applicationContext

    private val safeData: Flow<Preferences> = appContext.settingsDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    val themeFlow: Flow<ThemeId> = safeData.map { ThemeId.fromKey(it[THEME_KEY]) }

    val fontSizeFlow: Flow<FontSizeLevel> = safeData.map { FontSizeLevel.fromKey(it[FONT_SIZE_KEY]) }

    val lastQuoteFlow: Flow<Int?> = safeData.map { it[LAST_QUOTE_KEY] }

    suspend fun setTheme(theme: ThemeId) {
        appContext.settingsDataStore.edit { it[THEME_KEY] = theme.key }
    }

    suspend fun setFontSize(level: FontSizeLevel) {
        appContext.settingsDataStore.edit { it[FONT_SIZE_KEY] = level.key }
    }

    suspend fun setLastQuoteIndex(index: Int) {
        appContext.settingsDataStore.edit { it[LAST_QUOTE_KEY] = index }
    }

    private companion object {
        val THEME_KEY = stringPreferencesKey("theme")
        val FONT_SIZE_KEY = stringPreferencesKey("font_size")
        val LAST_QUOTE_KEY = intPreferencesKey("last_quote_index")
    }
}
