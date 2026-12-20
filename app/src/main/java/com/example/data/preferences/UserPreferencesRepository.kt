package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.FontScaleLevel
import com.example.ui.theme.WidgetFontScaleLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "senior_helper_prefs")

data class UserPreferences(
    val fontScaleLevel: FontScaleLevel = FontScaleLevel.EXTRA_LARGE,
    val highContrastMode: Boolean = false,
    val ttsSpeechRate: Float = 0.88f,
    val cachedAppsJson: String? = null,
    val installedAppPackages: Set<String> = emptySet(),
    val appsSyncUpdatedAt: String? = null,
    val widgetWeatherEmoji: String = "🌤️",
    val widgetWeatherSummary: String = "오늘 날씨 확인 · 눌러서 새로고침",
    val widgetWeatherShort: String = "날씨 확인 ↻",
    val widgetWeatherUpdatedAt: Long = 0L,
    val customAppsJson: String? = null,
    val essentialAppsOrderJson: String? = null,
    val widgetFontScaleLevel: WidgetFontScaleLevel = WidgetFontScaleLevel.NORMAL
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val FONT_SCALE_LEVEL = stringPreferencesKey("font_scale_level")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast_mode")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val CACHED_APPS_JSON = stringPreferencesKey("cached_apps_json")
        val INSTALLED_APP_PACKAGES = stringSetPreferencesKey("installed_app_packages")
        val APPS_SYNC_UPDATED_AT = stringPreferencesKey("apps_sync_updated_at")
        val WIDGET_WEATHER_EMOJI = stringPreferencesKey("widget_weather_emoji")
        val WIDGET_WEATHER_SUMMARY = stringPreferencesKey("widget_weather_summary")
        val WIDGET_WEATHER_SHORT = stringPreferencesKey("widget_weather_short")
        val WIDGET_WEATHER_UPDATED_AT = longPreferencesKey("widget_weather_updated_at")
        val CUSTOM_APPS_JSON = stringPreferencesKey("custom_essential_apps_json")
        val ESSENTIAL_APPS_ORDER_JSON = stringPreferencesKey("essential_apps_order_json")
        val WIDGET_FONT_SCALE_LEVEL = stringPreferencesKey("widget_font_scale_level")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val fontLevelName = prefs[Keys.FONT_SCALE_LEVEL] ?: FontScaleLevel.EXTRA_LARGE.name
        val fontLevel = runCatching { FontScaleLevel.valueOf(fontLevelName) }.getOrDefault(FontScaleLevel.EXTRA_LARGE)
        val widgetFontLevelName = prefs[Keys.WIDGET_FONT_SCALE_LEVEL] ?: WidgetFontScaleLevel.NORMAL.name
        val widgetFontLevel = runCatching { WidgetFontScaleLevel.valueOf(widgetFontLevelName) }
            .getOrDefault(WidgetFontScaleLevel.NORMAL)
        UserPreferences(
            fontScaleLevel = fontLevel,
            highContrastMode = prefs[Keys.HIGH_CONTRAST] ?: false,
            ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 0.88f,
            cachedAppsJson = prefs[Keys.CACHED_APPS_JSON],
            installedAppPackages = prefs[Keys.INSTALLED_APP_PACKAGES] ?: emptySet(),
            appsSyncUpdatedAt = prefs[Keys.APPS_SYNC_UPDATED_AT],
            widgetWeatherEmoji = prefs[Keys.WIDGET_WEATHER_EMOJI] ?: "🌤️",
            widgetWeatherSummary = prefs[Keys.WIDGET_WEATHER_SUMMARY] ?: "오늘 날씨 확인 · 눌러서 새로고침",
            widgetWeatherShort = prefs[Keys.WIDGET_WEATHER_SHORT] ?: "날씨 확인 ↻",
            widgetWeatherUpdatedAt = prefs[Keys.WIDGET_WEATHER_UPDATED_AT] ?: 0L,
            customAppsJson = prefs[Keys.CUSTOM_APPS_JSON],
            essentialAppsOrderJson = prefs[Keys.ESSENTIAL_APPS_ORDER_JSON],
            widgetFontScaleLevel = widgetFontLevel
        )
    }

    suspend fun setFontScaleLevel(level: FontScaleLevel) {
        context.dataStore.edit { it[Keys.FONT_SCALE_LEVEL] = level.name }
    }

    suspend fun setWidgetFontScaleLevel(level: WidgetFontScaleLevel) {
        context.dataStore.edit { it[Keys.WIDGET_FONT_SCALE_LEVEL] = level.name }
    }

    suspend fun setHighContrastMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate }
    }

    suspend fun saveCachedAppsJson(json: String, updatedAt: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CACHED_APPS_JSON] = json
            prefs[Keys.APPS_SYNC_UPDATED_AT] = updatedAt
        }
    }

    suspend fun saveWidgetWeather(
        emoji: String,
        summary: String,
        shortSummary: String,
        updatedAtMillis: Long
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_WEATHER_EMOJI] = emoji
            prefs[Keys.WIDGET_WEATHER_SUMMARY] = summary
            prefs[Keys.WIDGET_WEATHER_SHORT] = shortSummary
            prefs[Keys.WIDGET_WEATHER_UPDATED_AT] = updatedAtMillis
        }
    }

    suspend fun saveCustomAppsJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_APPS_JSON] = json
        }
    }

    suspend fun saveEssentialAppsOrderJson(json: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ESSENTIAL_APPS_ORDER_JSON] = json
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
