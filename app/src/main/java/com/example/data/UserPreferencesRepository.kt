package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AltitudeUnit
import com.example.model.AppLanguage
import com.example.model.AppThemeStyle
import com.example.model.CoordinateFormat
import com.example.model.SpeedDialRange
import com.example.model.SpeedUnit
import com.example.model.TemperatureUnit
import com.example.model.ThemeMode
import com.example.model.UserPreferences
import com.example.util.LocaleHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "velonav_prefs")

class UserPreferencesRepository(private val context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val SPEED_DIAL_RANGE = stringPreferencesKey("speed_dial_range")
        val ALTITUDE_UNIT = stringPreferencesKey("altitude_unit")
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        val COORDINATE_FORMAT = stringPreferencesKey("coordinate_format")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val CHART_RECORDING_ENABLED = booleanPreferencesKey("chart_recording_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = appContext.dataStore.data.map { prefs ->
        UserPreferences(
            speedUnit = prefs[Keys.SPEED_UNIT]?.let { name ->
                SpeedUnit.entries.firstOrNull { it.name == name }
            } ?: SpeedUnit.KMH,
            speedDialRange = prefs[Keys.SPEED_DIAL_RANGE]?.let { name ->
                SpeedDialRange.entries.firstOrNull { it.name == name }
            } ?: SpeedDialRange.RANGE_160,
            altitudeUnit = prefs[Keys.ALTITUDE_UNIT]?.let { name ->
                AltitudeUnit.entries.firstOrNull { it.name == name }
            } ?: AltitudeUnit.METERS,
            temperatureUnit = prefs[Keys.TEMPERATURE_UNIT]?.let { name ->
                TemperatureUnit.entries.firstOrNull { it.name == name }
            } ?: TemperatureUnit.CELSIUS,
            coordinateFormat = prefs[Keys.COORDINATE_FORMAT]?.let { name ->
                CoordinateFormat.entries.firstOrNull { it.name == name }
            } ?: CoordinateFormat.DECIMAL_DEGREES,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: ThemeMode.SYSTEM,
            themeStyle = prefs[Keys.THEME_STYLE]?.let { name ->
                AppThemeStyle.entries.firstOrNull { it.name == name }
            } ?: AppThemeStyle.ONE_UI,
            appLanguage = prefs[Keys.APP_LANGUAGE]?.let { tag ->
                AppLanguage.entries.firstOrNull { it.tag == tag }
            } ?: LocaleHelper.getSavedLanguageSync(appContext),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            isChartRecordingEnabled = prefs[Keys.CHART_RECORDING_ENABLED] ?: true
        )
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        appContext.dataStore.edit { it[Keys.SPEED_UNIT] = unit.name }
    }

    suspend fun setSpeedDialRange(range: SpeedDialRange) {
        appContext.dataStore.edit { it[Keys.SPEED_DIAL_RANGE] = range.name }
    }

    suspend fun setAltitudeUnit(unit: AltitudeUnit) {
        appContext.dataStore.edit { it[Keys.ALTITUDE_UNIT] = unit.name }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        appContext.dataStore.edit { it[Keys.TEMPERATURE_UNIT] = unit.name }
    }

    suspend fun setCoordinateFormat(format: CoordinateFormat) {
        appContext.dataStore.edit { it[Keys.COORDINATE_FORMAT] = format.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        appContext.dataStore.edit { it[Keys.THEME_STYLE] = style.name }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        LocaleHelper.saveLanguageSync(appContext, language)
        appContext.dataStore.edit { it[Keys.APP_LANGUAGE] = language.tag }
    }

    suspend fun setKeepScreenOn(keepOn: Boolean) {
        appContext.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = keepOn }
    }

    suspend fun setChartRecordingEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.CHART_RECORDING_ENABLED] = enabled }
    }
}
