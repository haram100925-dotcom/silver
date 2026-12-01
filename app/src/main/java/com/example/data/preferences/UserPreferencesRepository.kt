package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.FontScaleLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "senior_helper_prefs")

data class UserPreferences(
    val fontScaleLevel: FontScaleLevel = FontScaleLevel.EXTRA_LARGE,
    val highContrastMode: Boolean = false,
    val ttsSpeechRate: Float = 0.88f,
    val isPremium: Boolean = false,
    val cachedAppsJson: String? = null,
    val installedAppPackages: Set<String> = emptySet(),
    val appsSyncUpdatedAt: String? = null
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val FONT_SCALE_LEVEL = stringPreferencesKey("font_scale_level")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast_mode")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val IS_PREMIUM = booleanPreferencesKey("is_premium")
        val CACHED_APPS_JSON = stringPreferencesKey("cached_apps_json")
        val INSTALLED_APP_PACKAGES = stringSetPreferencesKey("installed_app_packages")
        val APPS_SYNC_UPDATED_AT = stringPreferencesKey("apps_sync_updated_at")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val fontLevelName = prefs[Keys.FONT_SCALE_LEVEL] ?: FontScaleLevel.EXTRA_LARGE.name
        val fontLevel = runCatching { FontScaleLevel.valueOf(fontLevelName) }.getOrDefault(FontScaleLevel.EXTRA_LARGE)
        UserPreferences(
            fontScaleLevel = fontLevel,
            highContrastMode = prefs[Keys.HIGH_CONTRAST] ?: false,
            ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 0.88f,
            isPremium = prefs[Keys.IS_PREMIUM] ?: false,
            cachedAppsJson = prefs[Keys.CACHED_APPS_JSON],
            installedAppPackages = prefs[Keys.INSTALLED_APP_PACKAGES] ?: emptySet(),
            appsSyncUpdatedAt = prefs[Keys.APPS_SYNC_UPDATED_AT]
        )
    }

    suspend fun setFontScaleLevel(level: FontScaleLevel) {
        context.dataStore.edit { it[Keys.FONT_SCALE_LEVEL] = level.name }
    }

    suspend fun setHighContrastMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate }
    }

    suspend fun setPremium(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_PREMIUM] = enabled }
    }

    suspend fun saveCachedAppsJson(json: String, updatedAt: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CACHED_APPS_JSON] = json
            prefs[Keys.APPS_SYNC_UPDATED_AT] = updatedAt
        }
    }

    suspend fun setAppInstalled(packageName: String, installed: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.INSTALLED_APP_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (installed) {
                current.add(packageName)
            } else {
                current.remove(packageName)
            }
            prefs[Keys.INSTALLED_APP_PACKAGES] = current
        }
    }

    suspend fun mergeInstalledPackages(detectedPackages: Set<String>) {
        if (detectedPackages.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.INSTALLED_APP_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (current.addAll(detectedPackages)) {
                prefs[Keys.INSTALLED_APP_PACKAGES] = current
            }
        }
    }
}
