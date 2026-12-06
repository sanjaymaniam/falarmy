package com.foss.clock.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "falarmy_prefs"
)

class UserPreferences(deviceProtectedContext: Context) {
    private val dataStore = deviceProtectedContext.userPrefsDataStore

    val useDynamicColor: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_USE_DYNAMIC_COLOR] ?: true
    }

    val forceSpeakerForAlarms: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FORCE_SPEAKER] ?: false
    }

    val showMiniTimer: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_MINI_TIMER] ?: false
    }

    val autoStartPresets: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUTO_START_PRESETS] ?: false
    }

    val muteGraceSeconds: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_MUTE_GRACE_SECONDS] ?: 15
    }

    val activeAlarmId: Flow<Long?> = dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ALARM_ID]
    }

    val activeMissionIndex: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_MISSION_INDEX] ?: 0
    }

    companion object {
        val KEY_USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val KEY_FORCE_SPEAKER = booleanPreferencesKey("force_speaker_for_alarms")
        val KEY_SHOW_MINI_TIMER = booleanPreferencesKey("show_mini_timer")
        val KEY_AUTO_START_PRESETS = booleanPreferencesKey("auto_start_presets")
        val KEY_MUTE_GRACE_SECONDS = intPreferencesKey("mute_grace_seconds")
        val KEY_ACTIVE_ALARM_ID = longPreferencesKey("active_alarm_id")
        val KEY_ACTIVE_MISSION_INDEX = intPreferencesKey("active_mission_index")
    }
}
