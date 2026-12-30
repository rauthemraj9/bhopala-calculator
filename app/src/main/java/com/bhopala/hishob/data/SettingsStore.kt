package com.bhopala.hishob.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import kotlin.random.Random

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bhopala_settings")

enum class AppMode(val key: String, val labelMr: String, val descMr: String) {
    SIMPLE_ONLY("simple_only", "सोपे (फक्त लिलाव)", "फक्त कॅल्क्युलेटर — कोणताही गोंधळ नाही"),
    FULL("full", "पूर्ण (हिशोब + रिपोर्ट)", "लिलाव, आजचा हिशोब, लेजर, पीक आणि रिपोर्ट")
}

enum class FontScalePref(val key: String, val labelMr: String, val scale: Float) {
    SMALL("small", "लहान", 0.92f),
    NORMAL("normal", "मध्यम", 1.0f),
    LARGE("large", "मोठा", 1.15f)
}

enum class ButtonSizePref(val key: String, val labelMr: String, val minHeightDp: Int) {
    NORMAL("normal", "सुटसुटीत", 48),
    LARGE("large", "मोठी बटणे", 58)
}

enum class ThemeAccent(val key: String, val labelMr: String) {
    GREEN("green", "हिरवा"),
    BLUE("blue", "निळा"),
    BROWN("brown", "तपकिरी")
}

data class AppSettings(
    val hamaliPerCrate: Double = 3.0,
    val bhadaPerCrate: Double = 25.0,
    val lastCalcVersion: CalcVersion = CalcVersion.SIMPLE,
    val savedFarmerNames: List<String> = emptyList(),
    val farmSyncCode: String = "",
    // Fully customizable layout & visuals
    val appMode: AppMode = AppMode.FULL,
    val fontScale: FontScalePref = FontScalePref.NORMAL,
    val buttonSize: ButtonSizePref = ButtonSizePref.NORMAL,
    val themeAccent: ThemeAccent = ThemeAccent.GREEN,
    val showMathDetail: Boolean = true,
    val showGuideHints: Boolean = true
)

class SettingsStore(private val context: Context) {

    companion object {
        private val HAMALI_KEY = doublePreferencesKey("hamali_per_crate")
        private val BHADA_KEY = doublePreferencesKey("bhada_per_crate")
        private val LAST_CALC_VERSION = stringPreferencesKey("last_calc_version")
        private val SAVED_NAMES = stringPreferencesKey("saved_farmer_names")
        private val SYNC_CODE = stringPreferencesKey("farm_sync_code")
        private val APP_MODE_KEY = stringPreferencesKey("app_mode")
        private val FONT_SCALE_KEY = stringPreferencesKey("font_scale")
        private val BUTTON_SIZE_KEY = stringPreferencesKey("button_size")
        private val THEME_ACCENT_KEY = stringPreferencesKey("theme_accent")
        private val SHOW_MATH_KEY = booleanPreferencesKey("show_math_detail")
        private val SHOW_HINTS_KEY = booleanPreferencesKey("show_guide_hints")
        const val MAX_SAVED_NAMES = 24
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            hamaliPerCrate = prefs[HAMALI_KEY] ?: 3.0,
            bhadaPerCrate = prefs[BHADA_KEY] ?: 25.0,
            lastCalcVersion = CalcVersion.fromKey(prefs[LAST_CALC_VERSION]),
            savedFarmerNames = decodeNames(prefs[SAVED_NAMES]),
            farmSyncCode = prefs[SYNC_CODE] ?: "",
            appMode = AppMode.entries.find { it.key == prefs[APP_MODE_KEY] } ?: AppMode.FULL,
            fontScale = FontScalePref.entries.find { it.key == prefs[FONT_SCALE_KEY] } ?: FontScalePref.NORMAL,
            buttonSize = ButtonSizePref.entries.find { it.key == prefs[BUTTON_SIZE_KEY] } ?: ButtonSizePref.NORMAL,
            themeAccent = ThemeAccent.entries.find { it.key == prefs[THEME_ACCENT_KEY] } ?: ThemeAccent.GREEN,
            showMathDetail = prefs[SHOW_MATH_KEY] ?: true,
            showGuideHints = prefs[SHOW_HINTS_KEY] ?: true
        )
    }

    suspend fun setDeductions(hamali: Double, bhada: Double) {
        context.dataStore.edit { prefs ->
            prefs[HAMALI_KEY] = hamali.coerceAtLeast(0.0)
            prefs[BHADA_KEY] = bhada.coerceAtLeast(0.0)
        }
    }

    suspend fun setLastCalcVersion(version: CalcVersion) {
        context.dataStore.edit { prefs ->
            prefs[LAST_CALC_VERSION] = version.key
        }
    }

    suspend fun setAppMode(mode: AppMode) {
        context.dataStore.edit { it[APP_MODE_KEY] = mode.key }
    }

    suspend fun setFontScale(scale: FontScalePref) {
        context.dataStore.edit { it[FONT_SCALE_KEY] = scale.key }
    }

    suspend fun setButtonSize(size: ButtonSizePref) {
        context.dataStore.edit { it[BUTTON_SIZE_KEY] = size.key }
    }

    suspend fun setThemeAccent(accent: ThemeAccent) {
        context.dataStore.edit { it[THEME_ACCENT_KEY] = accent.key }
    }

    suspend fun setShowMathDetail(show: Boolean) {
        context.dataStore.edit { it[SHOW_MATH_KEY] = show }
    }

    suspend fun setShowGuideHints(show: Boolean) {
        context.dataStore.edit { it[SHOW_HINTS_KEY] = show }
    }

    suspend fun resetVisualSettings() {
        context.dataStore.edit { prefs ->
            prefs[APP_MODE_KEY] = AppMode.FULL.key
            prefs[FONT_SCALE_KEY] = FontScalePref.NORMAL.key
            prefs[BUTTON_SIZE_KEY] = ButtonSizePref.NORMAL.key
            prefs[THEME_ACCENT_KEY] = ThemeAccent.GREEN.key
            prefs[SHOW_MATH_KEY] = true
            prefs[SHOW_HINTS_KEY] = true
        }
    }

    suspend fun addSavedFarmerName(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = decodeNames(prefs[SAVED_NAMES]).toMutableList()
            if (current.none { it.equals(name, ignoreCase = true) }) {
                current.add(name)
                val trimmed = if (current.size > MAX_SAVED_NAMES) current.takeLast(MAX_SAVED_NAMES) else current
                prefs[SAVED_NAMES] = encodeNames(trimmed)
            }
        }
    }

    suspend fun removeSavedFarmerName(name: String) {
        context.dataStore.edit { prefs ->
            val current = decodeNames(prefs[SAVED_NAMES]).filterNot {
                it.equals(name.trim(), ignoreCase = true)
            }
            prefs[SAVED_NAMES] = encodeNames(current)
        }
    }

    suspend fun ensureSyncCode(): String {
        var code = ""
        context.dataStore.edit { prefs ->
            val existing = prefs[SYNC_CODE]
            if (!existing.isNullOrBlank()) {
                code = existing
            } else {
                val chars = "abcdefghjkmnpqrstuvwxyz23456789"
                fun group() = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
                code = "lauki-${group()}-${group()}-${group()}-${group()}"
                prefs[SYNC_CODE] = code
            }
        }
        return code
    }

    private fun decodeNames(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun encodeNames(names: List<String>): String {
        val arr = JSONArray()
        names.forEach { arr.put(it) }
        return arr.toString()
    }
}
