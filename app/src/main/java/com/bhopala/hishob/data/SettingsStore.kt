package com.bhopala.hishob.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bhopala_settings")

data class AppSettings(
    val hamaliPerCrate: Double = 3.0,
    val bhadaPerCrate: Double = 25.0,
    val lastCalcVersion: CalcVersion = CalcVersion.SIMPLE,
    val savedFarmerNames: List<String> = emptyList(),
    val farmSyncCode: String = ""
)

class SettingsStore(private val context: Context) {
    private val gson = Gson()
    private val listType = object : TypeToken<List<String>>() {}.type

    companion object {
        private val HAMALI_KEY = doublePreferencesKey("hamali_per_crate")
        private val BHADA_KEY = doublePreferencesKey("bhada_per_crate")
        private val LAST_CALC_VERSION = stringPreferencesKey("last_calc_version")
        private val SAVED_NAMES = stringPreferencesKey("saved_farmer_names")
        private val SYNC_CODE = stringPreferencesKey("farm_sync_code")
        const val MAX_SAVED_NAMES = 24
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val namesJson = prefs[SAVED_NAMES]
        val names: List<String> = if (namesJson.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { gson.fromJson<List<String>>(namesJson, listType) }.getOrDefault(emptyList())
        }
        AppSettings(
            hamaliPerCrate = prefs[HAMALI_KEY] ?: 3.0,
            bhadaPerCrate = prefs[BHADA_KEY] ?: 25.0,
            lastCalcVersion = CalcVersion.fromKey(prefs[LAST_CALC_VERSION]),
            savedFarmerNames = names,
            farmSyncCode = prefs[SYNC_CODE] ?: ""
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

    suspend fun addSavedFarmerName(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = decodeNames(prefs[SAVED_NAMES]).toMutableList()
            val exists = current.any { it.equals(name, ignoreCase = true) }
            if (!exists) {
                current.add(name)
                val trimmed = if (current.size > MAX_SAVED_NAMES) {
                    current.takeLast(MAX_SAVED_NAMES)
                } else {
                    current
                }
                prefs[SAVED_NAMES] = gson.toJson(trimmed)
            }
        }
    }

    suspend fun removeSavedFarmerName(name: String) {
        context.dataStore.edit { prefs ->
            val current = decodeNames(prefs[SAVED_NAMES]).filterNot {
                it.equals(name.trim(), ignoreCase = true)
            }
            prefs[SAVED_NAMES] = gson.toJson(current)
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
        return runCatching { gson.fromJson<List<String>>(json, listType) }.getOrDefault(emptyList())
    }
}
