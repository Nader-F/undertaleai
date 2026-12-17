package com.undertaleai.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.preferencesKey
import androidx.datastore.preferences.core.toMutablePreferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Repositorio de configuración usando DataStore (Preferences Proto).
 * Guarda el SettingsState completo como JSON en una preferencia string.
 */
class SettingsRepository @Suppress("UNUSED_PARAMETER") constructor(
    private val context: Context
) {
    private val SETTINGS_KEY = "undertaleai_settings_key"

    private val dataStore: DataStore<androidx.datastore.preferences.core.Preferences> =
        context.preferencesDataStore(name = "undertaleai_settings")

    /** Flow reactivo del estado de configuración */
    val settingsFlow: Flow<SettingsState> = dataStore.data
        .map { prefs -> prefsToState(prefs) }

    /** Obtiene el estado actual de forma síncrona (para uso no reactivo) */
    suspend fun getCurrent(): SettingsState = dataStore.data
        .first()
        .map { prefsToState(it) }

    /** Actualiza la configuración aplicando un bloque de transformación */
    suspend fun update(block: SettingsState.() -> SettingsState) {
        dataStore.updateData { prefs ->
            val current = prefsToState(prefs)
            val updated = current.block()
            stateToPrefs(updated, prefs.toMutablePreferences())
            prefs
        }
    }

    /** Restaura la configuración por defecto */
    suspend fun reset() {
        dataStore.updateData { prefs ->
            stateToPrefs(SettingsState.DEFAULT, prefs.toMutablePreferences())
            prefs
        }
    }

    /** Exporta la configuración a JSON string */
    suspend fun exportJson(): String {
        val current = getCurrent()
        return Json.encodeToString(current)
    }

    /** Importa configuración desde JSON string */
    suspend fun importJson(json: String) {
        try {
            val imported = Json.decodeFromString<SettingsState>(json)
            dataStore.updateData { prefs ->
                stateToPrefs(imported, prefs.toMutablePreferences())
                prefs
            }
        } catch (e: Exception) {
            throw IllegalArgumentException("JSON de configuración inválido", e)
        }
    }

    // ==================== CONVERSIÓN PREFS <-> STATE ====================

    private fun prefsToState(prefs: androidx.datastore.preferences.core.Preferences): SettingsState {
        val json = prefs[preferencesKey<String>(SETTINGS_KEY)] ?: return SettingsState.DEFAULT
        return try {
            Json.decodeFromString<SettingsState>(json)
        } catch (e: Exception) {
            SettingsState.DEFAULT
        }
    }

    private fun stateToPrefs(state: SettingsState, prefs: MutablePreferences) {
        prefs[preferencesKey<String>(SETTINGS_KEY)] = Json.encodeToString(state)
    }
}
