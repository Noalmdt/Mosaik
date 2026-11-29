/*
 * Copyright 2026 Noa (Noalmdt)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.mosaik.gallery.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val Context.settingsDataStore by preferencesDataStore(name = "mosaik_settings")

/** Préférences locales uniquement : aucun compte, aucune synchronisation. */
class SettingsDataStore(private val context: Context) {

    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[THEME_MODE_KEY] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    /** Analyse des photos pas encore testées : désactivée par défaut. */
    val faceAutoAnalysis: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[FACE_AUTO_ANALYSIS_KEY] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs -> prefs[THEME_MODE_KEY] = mode.name }
    }

    suspend fun setFaceAutoAnalysis(enabled: Boolean) {
        context.settingsDataStore.edit { prefs -> prefs[FACE_AUTO_ANALYSIS_KEY] = enabled }
    }

    suspend fun exportJson(): String = JSONObject()
        .put("theme_mode", themeMode.first().name)
        .put("face_auto_analysis", faceAutoAnalysis.first())
        .toString()

    suspend fun importJson(json: String) {
        val root = JSONObject(json)
        val stored = root.optString("theme_mode", ThemeMode.SYSTEM.name)
        val mode = runCatching { ThemeMode.valueOf(stored) }.getOrDefault(ThemeMode.SYSTEM)
        val auto = root.optBoolean("face_auto_analysis", false)
        context.settingsDataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = mode.name
            prefs[FACE_AUTO_ANALYSIS_KEY] = auto
        }
    }

    private companion object {
        val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        val FACE_AUTO_ANALYSIS_KEY = booleanPreferencesKey("face_auto_analysis")
    }
}
