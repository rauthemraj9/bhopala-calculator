package com.bhopala.hishob.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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
    val dalaliMode: DalaliMode = DalaliMode.PERCENT,
    val dalaliValue: Double = 0.0,
    val bhadaMode: BhadaMode = BhadaMode.PER_CRATE,
    val bhadaPerCrate: Double = 25.0,
    val lastCalcVersion: CalcVersion = CalcVersion.SIMPLE,
    val savedFarmerNames: List<String> = emptyList(),
    val farmSyncCode: String = "",
    // Customizable layout & visuals
    val appMode: AppMode = AppMode.FULL,
    val fontScale: FontScalePref = FontScalePref.NORMAL,
    val buttonSize: ButtonSizePref = ButtonSizePref.NORMAL,
    val themeAccent: ThemeAccent = ThemeAccent.GREEN,
    val showMathDetail: Boolean = true,
    val showGuideHints: Boolean = true,
    // Cloud sync metadata (used only when signed in with Google)
    val lastSyncedAt: Long = 0L,
    val settingsUpdatedAt: Long = 0L,
    val pendingSync: Boolean = false
)

data class PendingDeletions(
    val batches: Set<String> = emptySet(),
    val entries: Set<String> = emptySet(),
    val slips: Set<String> = emptySet(),
    val dirtyBatches: Set<String> = emptySet()
)

class SettingsStore(private val context: Context) {

    companion object {
        private val HAMALI_KEY = doublePreferencesKey("hamali_per_crate")
        private val DALALI_MODE_KEY = stringPreferencesKey("dalali_mode")
        private val DALALI_VALUE_KEY = doublePreferencesKey("dalali_value")
        private val BHADA_MODE_KEY = stringPreferencesKey("bhada_mode")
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
        private val LAST_SYNCED_AT_KEY = longPreferencesKey("last_synced_at")
        private val SETTINGS_UPDATED_AT_KEY = longPreferencesKey("settings_updated_at")
        private val PENDING_SYNC_KEY = booleanPreferencesKey("pending_sync")
        private val DEL_BATCHES_KEY = stringPreferencesKey("pending_del_batches")
        private val DEL_ENTRIES_KEY = stringPreferencesKey("pending_del_entries")
        private val DEL_SLIPS_KEY = stringPreferencesKey("pending_del_slips")
        private val DIRTY_BATCHES_KEY = stringPreferencesKey("pending_dirty_batches")
        const val MAX_SAVED_NAMES = 24
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            hamaliPerCrate = prefs[HAMALI_KEY] ?: 3.0,
            dalaliMode = DalaliMode.fromKey(prefs[DALALI_MODE_KEY]),
            dalaliValue = prefs[DALALI_VALUE_KEY] ?: 0.0,
            bhadaMode = BhadaMode.fromKey(prefs[BHADA_MODE_KEY]),
            bhadaPerCrate = prefs[BHADA_KEY] ?: 25.0,
            lastCalcVersion = CalcVersion.fromKey(prefs[LAST_CALC_VERSION]),
            savedFarmerNames = decodeStringList(prefs[SAVED_NAMES]),
            farmSyncCode = prefs[SYNC_CODE] ?: "",
            appMode = AppMode.entries.find { it.key == prefs[APP_MODE_KEY] } ?: AppMode.FULL,
            fontScale = FontScalePref.entries.find { it.key == prefs[FONT_SCALE_KEY] } ?: FontScalePref.NORMAL,
            buttonSize = ButtonSizePref.entries.find { it.key == prefs[BUTTON_SIZE_KEY] } ?: ButtonSizePref.NORMAL,
            themeAccent = ThemeAccent.entries.find { it.key == prefs[THEME_ACCENT_KEY] } ?: ThemeAccent.GREEN,
            showMathDetail = prefs[SHOW_MATH_KEY] ?: true,
            showGuideHints = prefs[SHOW_HINTS_KEY] ?: true,
            lastSyncedAt = prefs[LAST_SYNCED_AT_KEY] ?: 0L,
            settingsUpdatedAt = prefs[SETTINGS_UPDATED_AT_KEY] ?: 0L,
            pendingSync = prefs[PENDING_SYNC_KEY] ?: false
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setDeductions(
        hamali: Double,
        bhada: Double,
        dalaliMode: DalaliMode = DalaliMode.PERCENT,
        dalaliValue: Double = 0.0,
        bhadaMode: BhadaMode = BhadaMode.PER_CRATE
    ) {
        val safeDalali = when (dalaliMode) {
            DalaliMode.PERCENT -> dalaliValue.coerceIn(0.0, 99.0)
            DalaliMode.PER_CRATE -> dalaliValue.coerceAtLeast(0.0)
        }
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            prefs[HAMALI_KEY] = hamali.coerceAtLeast(0.0)
            prefs[BHADA_KEY] = bhada.coerceAtLeast(0.0)
            prefs[DALALI_MODE_KEY] = dalaliMode.key
            prefs[DALALI_VALUE_KEY] = safeDalali
            prefs[BHADA_MODE_KEY] = bhadaMode.key
            prefs[SETTINGS_UPDATED_AT_KEY] = now
            prefs[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun setLastCalcVersion(version: CalcVersion) {
        context.dataStore.edit { prefs ->
            prefs[LAST_CALC_VERSION] = version.key
        }
    }

    suspend fun setAppMode(mode: AppMode) {
        val now = System.currentTimeMillis()
        context.dataStore.edit {
            it[APP_MODE_KEY] = mode.key
            it[SETTINGS_UPDATED_AT_KEY] = now
            it[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun setFontScale(scale: FontScalePref) {
        val now = System.currentTimeMillis()
        context.dataStore.edit {
            it[FONT_SCALE_KEY] = scale.key
            it[SETTINGS_UPDATED_AT_KEY] = now
            it[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun setButtonSize(size: ButtonSizePref) {
        val now = System.currentTimeMillis()
        context.dataStore.edit {
            it[BUTTON_SIZE_KEY] = size.key
            it[SETTINGS_UPDATED_AT_KEY] = now
            it[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun setThemeAccent(accent: ThemeAccent) {
        val now = System.currentTimeMillis()
        context.dataStore.edit {
            it[THEME_ACCENT_KEY] = accent.key
            it[SETTINGS_UPDATED_AT_KEY] = now
            it[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun setShowMathDetail(show: Boolean) {
        val now = System.currentTimeMillis()
        context.dataStore.edit {
            it[SHOW_MATH_KEY] = show
            it[SETTINGS_UPDATED_AT_KEY] = now
            it[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun setShowGuideHints(show: Boolean) {
        val now = System.currentTimeMillis()
        context.dataStore.edit {
            it[SHOW_HINTS_KEY] = show
            it[SETTINGS_UPDATED_AT_KEY] = now
            it[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun resetVisualSettings() {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            prefs[APP_MODE_KEY] = AppMode.FULL.key
            prefs[FONT_SCALE_KEY] = FontScalePref.NORMAL.key
            prefs[BUTTON_SIZE_KEY] = ButtonSizePref.NORMAL.key
            prefs[THEME_ACCENT_KEY] = ThemeAccent.GREEN.key
            prefs[SHOW_MATH_KEY] = true
            prefs[SHOW_HINTS_KEY] = true
            prefs[SETTINGS_UPDATED_AT_KEY] = now
            prefs[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun addSavedFarmerName(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val current = decodeStringList(prefs[SAVED_NAMES]).toMutableList()
            if (current.none { it.equals(name, ignoreCase = true) }) {
                current.add(name)
                val trimmed = if (current.size > MAX_SAVED_NAMES) current.takeLast(MAX_SAVED_NAMES) else current
                prefs[SAVED_NAMES] = encodeStringList(trimmed)
                prefs[SETTINGS_UPDATED_AT_KEY] = now
                prefs[PENDING_SYNC_KEY] = true
            }
        }
    }

    suspend fun removeSavedFarmerName(name: String) {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val current = decodeStringList(prefs[SAVED_NAMES]).filterNot {
                it.equals(name.trim(), ignoreCase = true)
            }
            prefs[SAVED_NAMES] = encodeStringList(current)
            prefs[SETTINGS_UPDATED_AT_KEY] = now
            prefs[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun markPendingSync() {
        context.dataStore.edit { it[PENDING_SYNC_KEY] = true }
    }

    suspend fun markSynced(timestamp: Long) {
        context.dataStore.edit {
            it[LAST_SYNCED_AT_KEY] = timestamp
            it[PENDING_SYNC_KEY] = false
        }
    }

    suspend fun getPendingDeletions(): PendingDeletions {
        val prefs = context.dataStore.data.first()
        return PendingDeletions(
            batches = decodeStringList(prefs[DEL_BATCHES_KEY]).toSet(),
            entries = decodeStringList(prefs[DEL_ENTRIES_KEY]).toSet(),
            slips = decodeStringList(prefs[DEL_SLIPS_KEY]).toSet(),
            dirtyBatches = decodeStringList(prefs[DIRTY_BATCHES_KEY]).toSet()
        )
    }

    suspend fun addDirtyBatchId(id: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeStringList(prefs[DIRTY_BATCHES_KEY]).toMutableSet().apply { add(id) }
            prefs[DIRTY_BATCHES_KEY] = encodeStringList(updated.toList())
            prefs[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun addDeletedBatchId(id: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeStringList(prefs[DEL_BATCHES_KEY]).toMutableSet().apply { add(id) }
            prefs[DEL_BATCHES_KEY] = encodeStringList(updated.toList())
            prefs[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun addDeletedEntryId(id: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeStringList(prefs[DEL_ENTRIES_KEY]).toMutableSet().apply { add(id) }
            prefs[DEL_ENTRIES_KEY] = encodeStringList(updated.toList())
            prefs[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun addDeletedSlipId(id: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeStringList(prefs[DEL_SLIPS_KEY]).toMutableSet().apply { add(id) }
            prefs[DEL_SLIPS_KEY] = encodeStringList(updated.toList())
            prefs[PENDING_SYNC_KEY] = true
        }
    }

    suspend fun clearPendingDeletions(
        batchIds: Set<String>,
        entryIds: Set<String>,
        slipIds: Set<String>,
        dirtyBatchIds: Set<String> = emptySet()
    ) {
        context.dataStore.edit { prefs ->
            if (batchIds.isNotEmpty()) {
                val rem = decodeStringList(prefs[DEL_BATCHES_KEY]).filterNot { batchIds.contains(it) }
                prefs[DEL_BATCHES_KEY] = encodeStringList(rem)
            }
            if (entryIds.isNotEmpty()) {
                val rem = decodeStringList(prefs[DEL_ENTRIES_KEY]).filterNot { entryIds.contains(it) }
                prefs[DEL_ENTRIES_KEY] = encodeStringList(rem)
            }
            if (slipIds.isNotEmpty()) {
                val rem = decodeStringList(prefs[DEL_SLIPS_KEY]).filterNot { slipIds.contains(it) }
                prefs[DEL_SLIPS_KEY] = encodeStringList(rem)
            }
            if (dirtyBatchIds.isNotEmpty()) {
                val rem = decodeStringList(prefs[DIRTY_BATCHES_KEY]).filterNot { dirtyBatchIds.contains(it) }
                prefs[DIRTY_BATCHES_KEY] = encodeStringList(rem)
            }
        }
    }

    suspend fun restoreFromBackup(
        hamali: Double?,
        bhada: Double?,
        dalaliMode: DalaliMode?,
        dalaliValue: Double?,
        bhadaMode: BhadaMode?,
        savedNames: List<String>?,
        appMode: AppMode?,
        fontScale: FontScalePref?,
        buttonSize: ButtonSizePref?,
        themeAccent: ThemeAccent?,
        showMathDetail: Boolean?,
        showGuideHints: Boolean?,
        updatedAtOverride: Long? = null
    ) {
        val stamp = updatedAtOverride ?: System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            hamali?.let { prefs[HAMALI_KEY] = it.coerceAtLeast(0.0) }
            bhada?.let { prefs[BHADA_KEY] = it.coerceAtLeast(0.0) }
            dalaliMode?.let { prefs[DALALI_MODE_KEY] = it.key }
            dalaliValue?.let { prefs[DALALI_VALUE_KEY] = it.coerceAtLeast(0.0) }
            bhadaMode?.let { prefs[BHADA_MODE_KEY] = it.key }
            if (!savedNames.isNullOrEmpty()) {
                val merged = (decodeStringList(prefs[SAVED_NAMES]) + savedNames)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinctBy { it.lowercase() }
                    .takeLast(MAX_SAVED_NAMES)
                prefs[SAVED_NAMES] = encodeStringList(merged)
            }
            appMode?.let { prefs[APP_MODE_KEY] = it.key }
            fontScale?.let { prefs[FONT_SCALE_KEY] = it.key }
            buttonSize?.let { prefs[BUTTON_SIZE_KEY] = it.key }
            themeAccent?.let { prefs[THEME_ACCENT_KEY] = it.key }
            showMathDetail?.let { prefs[SHOW_MATH_KEY] = it }
            showGuideHints?.let { prefs[SHOW_HINTS_KEY] = it }
            prefs[SETTINGS_UPDATED_AT_KEY] = stamp
            if (updatedAtOverride == null) prefs[PENDING_SYNC_KEY] = true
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

    private fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringList(values: List<String>): String {
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        return arr.toString()
    }
}
