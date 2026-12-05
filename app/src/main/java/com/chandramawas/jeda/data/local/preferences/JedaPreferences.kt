package com.chandramawas.jeda.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chandramawas.jeda.domain.model.SensitivityPreset
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.jedaDataStore: DataStore<Preferences> by preferencesDataStore(name = "jeda_preferences")

data class JedaSettingsState(
    val deviceUuid: String = "",
    val sensitivityPreset: SensitivityPreset = SensitivityPreset.STANDARD,
    val isBaselineMode: Boolean = false,
    val isResearchSyncOptIn: Boolean = false,
    val isGrayscaleAdbEnabled: Boolean = false,
    val demoTimeScale: Double = 1.0,
    val doomscrollingScaleScore: Int? = null,
    val onboardingCompleted: Boolean = false,
)

@Singleton
class JedaPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.jedaDataStore

    val settingsFlow: Flow<JedaSettingsState> = dataStore.data.map { prefs ->
        JedaSettingsState(
            deviceUuid = prefs[KEY_DEVICE_UUID].orEmpty(),
            sensitivityPreset = SensitivityPreset.fromName(prefs[KEY_SENSITIVITY_PRESET]),
            isBaselineMode = prefs[KEY_BASELINE_MODE] ?: false,
            isResearchSyncOptIn = prefs[KEY_RESEARCH_SYNC_OPT_IN] ?: false,
            isGrayscaleAdbEnabled = prefs[KEY_GRAYSCALE_ADB_ENABLED] ?: false,
            demoTimeScale = prefs[KEY_DEMO_TIME_SCALE] ?: 1.0,
            doomscrollingScaleScore = prefs[KEY_DOOMSCROLLING_SCALE_SCORE],
            onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
        )
    }

    suspend fun getOrCreateDeviceUuid(): String {
        val existing = dataStore.data.first()[KEY_DEVICE_UUID]
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        dataStore.edit { it[KEY_DEVICE_UUID] = generated }
        return generated
    }

    suspend fun setSensitivityPreset(preset: SensitivityPreset) {
        dataStore.edit { it[KEY_SENSITIVITY_PRESET] = preset.name }
    }

    suspend fun setBaselineMode(enabled: Boolean) {
        dataStore.edit { it[KEY_BASELINE_MODE] = enabled }
    }

    suspend fun setResearchSyncOptIn(enabled: Boolean) {
        dataStore.edit { it[KEY_RESEARCH_SYNC_OPT_IN] = enabled }
    }

    suspend fun setGrayscaleAdbEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_GRAYSCALE_ADB_ENABLED] = enabled }
    }

    suspend fun setDemoTimeScale(multiplier: Double) {
        dataStore.edit { it[KEY_DEMO_TIME_SCALE] = multiplier }
    }

    suspend fun setDoomscrollingScaleScore(score: Int?) {
        dataStore.edit { prefs ->
            if (score == null) {
                prefs.remove(KEY_DOOMSCROLLING_SCALE_SCORE)
            } else {
                prefs[KEY_DOOMSCROLLING_SCALE_SCORE] = score
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    private companion object {
        val KEY_DEVICE_UUID = stringPreferencesKey("device_uuid")
        val KEY_SENSITIVITY_PRESET = stringPreferencesKey("sensitivity_preset")
        val KEY_BASELINE_MODE = booleanPreferencesKey("baseline_mode")
        val KEY_RESEARCH_SYNC_OPT_IN = booleanPreferencesKey("research_sync_opt_in")
        val KEY_GRAYSCALE_ADB_ENABLED = booleanPreferencesKey("grayscale_adb_enabled")
        val KEY_DEMO_TIME_SCALE = doublePreferencesKey("demo_time_scale")
        val KEY_DOOMSCROLLING_SCALE_SCORE = intPreferencesKey("doomscrolling_scale_score")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
