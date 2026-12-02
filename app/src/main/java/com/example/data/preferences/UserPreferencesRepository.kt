package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.UserPreferences
import com.example.domain.model.WatermarkCardStyle
import com.example.domain.model.WatermarkConfig
import com.example.domain.model.WatermarkFontSize
import com.example.domain.model.WatermarkPosition
import com.example.domain.model.WatermarkTemplate
import com.example.util.LocaleHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "geocam_prefs")

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val TEMPLATE = stringPreferencesKey("wm_template")
        val POSITION = stringPreferencesKey("wm_position")
        val CARD_STYLE = stringPreferencesKey("wm_card_style")
        val FONT_SIZE = stringPreferencesKey("wm_font_size")
        val OPACITY = floatPreferencesKey("wm_opacity")
        val SHOW_DATE_TIME = booleanPreferencesKey("wm_show_date_time")
        val SHOW_ADDRESS = booleanPreferencesKey("wm_show_address")
        val SHOW_COORDINATES = booleanPreferencesKey("wm_show_coordinates")
        val SHOW_ACCURACY = booleanPreferencesKey("wm_show_accuracy")
        val SHOW_MAPS_URL = booleanPreferencesKey("wm_show_maps_url")
        val SHOW_CUSTOM_NOTE = booleanPreferencesKey("wm_show_custom_note")
        val SHUTTER_SOUND = booleanPreferencesKey("cam_shutter_sound")
        val GRID_LINES = booleanPreferencesKey("cam_grid_lines")
        val GPS_THRESHOLD = intPreferencesKey("gps_warning_threshold_m")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            watermarkConfig = WatermarkConfig(
                template = WatermarkTemplate.fromKey(prefs[Keys.TEMPLATE]),
                position = WatermarkPosition.fromKey(prefs[Keys.POSITION]),
                cardStyle = WatermarkCardStyle.fromKey(prefs[Keys.CARD_STYLE]),
                fontSize = WatermarkFontSize.fromKey(prefs[Keys.FONT_SIZE]),
                opacity = (prefs[Keys.OPACITY] ?: 0.78f).coerceIn(0.4f, 1.0f),
                showDateTime = prefs[Keys.SHOW_DATE_TIME] ?: true,
                showAddress = prefs[Keys.SHOW_ADDRESS] ?: true,
                showCoordinates = prefs[Keys.SHOW_COORDINATES] ?: true,
                showAccuracy = prefs[Keys.SHOW_ACCURACY] ?: true,
                showMapsUrl = prefs[Keys.SHOW_MAPS_URL] ?: true,
                showCustomNote = prefs[Keys.SHOW_CUSTOM_NOTE] ?: true
            ),
            shutterSoundEnabled = prefs[Keys.SHUTTER_SOUND] ?: true,
            gridLinesEnabled = prefs[Keys.GRID_LINES] ?: false,
            gpsWarningThresholdMeters = prefs[Keys.GPS_THRESHOLD] ?: 40,
            themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE])
        )
    }

    suspend fun updateTemplate(template: WatermarkTemplate) {
        context.dataStore.edit { it[Keys.TEMPLATE] = template.storageKey }
    }

    suspend fun updatePosition(position: WatermarkPosition) {
        context.dataStore.edit { it[Keys.POSITION] = position.storageKey }
    }

    suspend fun updateCardStyle(cardStyle: WatermarkCardStyle) {
        context.dataStore.edit { it[Keys.CARD_STYLE] = cardStyle.storageKey }
    }

    suspend fun updateFontSize(fontSize: WatermarkFontSize) {
        context.dataStore.edit { it[Keys.FONT_SIZE] = fontSize.storageKey }
    }

    suspend fun updateOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.OPACITY] = opacity.coerceIn(0.4f, 1.0f) }
    }

    suspend fun updateWatermarkField(
        showDateTime: Boolean? = null,
        showAddress: Boolean? = null,
        showCoordinates: Boolean? = null,
        showAccuracy: Boolean? = null,
        showMapsUrl: Boolean? = null,
        showCustomNote: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            showDateTime?.let { prefs[Keys.SHOW_DATE_TIME] = it }
            showAddress?.let { prefs[Keys.SHOW_ADDRESS] = it }
            showCoordinates?.let { prefs[Keys.SHOW_COORDINATES] = it }
            showAccuracy?.let { prefs[Keys.SHOW_ACCURACY] = it }
            showMapsUrl?.let { prefs[Keys.SHOW_MAPS_URL] = it }
            showCustomNote?.let { prefs[Keys.SHOW_CUSTOM_NOTE] = it }
        }
    }

    suspend fun setShutterSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHUTTER_SOUND] = enabled }
    }

    suspend fun setGridLinesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GRID_LINES] = enabled }
    }

    suspend fun setGpsWarningThreshold(meters: Int) {
        context.dataStore.edit { it[Keys.GPS_THRESHOLD] = meters }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.storageKey }
    }

    suspend fun setLanguage(language: AppLanguage) {
        LocaleHelper.persistLanguageCode(context, language.code)
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }
}
