package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.FontScalePreference
import com.example.data.model.ThemePreference
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vignetteDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vignette_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val FONT_SCALE = stringPreferencesKey("font_scale_preference")
        val SAMPLE_SEEDED = booleanPreferencesKey("sample_module_seeded")
    }

    val preferencesFlow: Flow<UserPreferences> = context.vignetteDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME]?.let { name ->
            ThemePreference.entries.firstOrNull { it.name == name }
        } ?: ThemePreference.LIGHT

        val fontScale = prefs[Keys.FONT_SCALE]?.let { name ->
            FontScalePreference.entries.firstOrNull { it.name == name }
        } ?: FontScalePreference.DEFAULT

        UserPreferences(theme = theme, fontScale = fontScale)
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.vignetteDataStore.edit { prefs ->
            prefs[Keys.THEME] = theme.name
        }
    }

    suspend fun setFontScale(fontScale: FontScalePreference) {
        context.vignetteDataStore.edit { prefs ->
            prefs[Keys.FONT_SCALE] = fontScale.name
        }
    }

    suspend fun isSampleSeeded(): Boolean {
        return context.vignetteDataStore.data.first()[Keys.SAMPLE_SEEDED] ?: false
    }

    suspend fun markSampleSeeded(seeded: Boolean = true) {
        context.vignetteDataStore.edit { prefs ->
            prefs[Keys.SAMPLE_SEEDED] = seeded
        }
    }
}
