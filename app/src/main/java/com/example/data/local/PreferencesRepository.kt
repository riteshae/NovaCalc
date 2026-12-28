package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AngleMode
import com.example.core.model.NumberFormatStyle
import com.example.core.model.ProgrammerBase
import com.example.core.model.ThemeMode
import com.example.core.model.UserPreferences
import com.example.core.model.WordSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.calcDataStore by preferencesDataStore(name = "slatecalc_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ANGLE_MODE = stringPreferencesKey("angle_mode")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val NUMBER_FORMAT = stringPreferencesKey("number_format_style")
        val DECIMAL_PRECISION = intPreferencesKey("decimal_precision")
        val LIVE_PREVIEW = booleanPreferencesKey("show_live_preview")
        val WORD_SIZE = stringPreferencesKey("word_size")
        val PROGRAMMER_BASE = stringPreferencesKey("programmer_base")
    }

    val preferences: Flow<UserPreferences> = context.calcDataStore.data
        .catch { ex -> if (ex is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw ex }
        .map { p ->
            UserPreferences(
                themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }
                    .getOrDefault(ThemeMode.DARK),
                dynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
                angleMode = runCatching { AngleMode.valueOf(p[Keys.ANGLE_MODE] ?: AngleMode.DEG.name) }
                    .getOrDefault(AngleMode.DEG),
                hapticsEnabled = p[Keys.HAPTICS] ?: true,
                soundEnabled = p[Keys.SOUND] ?: false,
                numberFormatStyle = runCatching {
                    NumberFormatStyle.valueOf(p[Keys.NUMBER_FORMAT] ?: NumberFormatStyle.WESTERN.name)
                }.getOrDefault(NumberFormatStyle.WESTERN),
                decimalPrecision = (p[Keys.DECIMAL_PRECISION] ?: 10).coerceIn(2, 14),
                showLivePreview = p[Keys.LIVE_PREVIEW] ?: true,
                wordSize = runCatching { WordSize.valueOf(p[Keys.WORD_SIZE] ?: WordSize.QWORD.name) }
                    .getOrDefault(WordSize.QWORD),
                programmerBase = runCatching {
                    ProgrammerBase.valueOf(p[Keys.PROGRAMMER_BASE] ?: ProgrammerBase.DEC.name)
                }.getOrDefault(ProgrammerBase.DEC)
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.calcDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.calcDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAngleMode(mode: AngleMode) {
        context.calcDataStore.edit { it[Keys.ANGLE_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.calcDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.calcDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setNumberFormatStyle(style: NumberFormatStyle) {
        context.calcDataStore.edit { it[Keys.NUMBER_FORMAT] = style.name }
    }

    suspend fun setDecimalPrecision(precision: Int) {
        context.calcDataStore.edit { it[Keys.DECIMAL_PRECISION] = precision.coerceIn(2, 14) }
    }

    suspend fun setShowLivePreview(enabled: Boolean) {
        context.calcDataStore.edit { it[Keys.LIVE_PREVIEW] = enabled }
    }

    suspend fun setWordSize(wordSize: WordSize) {
        context.calcDataStore.edit { it[Keys.WORD_SIZE] = wordSize.name }
    }

    suspend fun setProgrammerBase(base: ProgrammerBase) {
        context.calcDataStore.edit { it[Keys.PROGRAMMER_BASE] = base.name }
    }
}
