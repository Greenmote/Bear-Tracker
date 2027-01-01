package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bear_tracker_settings"
)

enum class AppColorTheme(val storageKey: String) {
    WOODLAND("woodland"),
    DYNAMIC_WALLPAPER("dynamic_wallpaper"),
    MOSS_PINE("moss_pine"),
    AUTUMN_MAPLE("autumn_maple"),
    MISTY_MEADOW("misty_meadow"),
    HONEY_BIRCH("honey_birch");

    companion object {
        fun fromKey(key: String?): AppColorTheme =
            entries.firstOrNull { it.storageKey == key } ?: WOODLAND
    }
}

enum class DarkModePreference(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): DarkModePreference =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

data class ThemeSettings(
    val colorTheme: AppColorTheme = AppColorTheme.WOODLAND,
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM
)

class ThemePreferencesRepository(private val context: Context) {
    private val keyColorTheme = stringPreferencesKey("color_theme")
    private val keyDarkMode = stringPreferencesKey("dark_mode")

    val themeSettings: Flow<ThemeSettings> = context.settingsDataStore.data.map { prefs ->
        ThemeSettings(
            colorTheme = AppColorTheme.fromKey(prefs[keyColorTheme]),
            darkMode = DarkModePreference.fromKey(prefs[keyDarkMode])
        )
    }

    suspend fun setColorTheme(theme: AppColorTheme) {
        context.settingsDataStore.edit { prefs ->
            prefs[keyColorTheme] = theme.storageKey
        }
    }

    suspend fun setDarkMode(mode: DarkModePreference) {
        context.settingsDataStore.edit { prefs ->
            prefs[keyDarkMode] = mode.storageKey
        }
    }
}
