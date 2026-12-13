package com.foss.clock.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "falarmy_prefs"
)

class UserPreferences(deviceProtectedContext: Context) {
    private val dataStore = deviceProtectedContext.userPrefsDataStore

    val useDynamicColor: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_USE_DYNAMIC_COLOR] ?: true
    }

    val accentColorName: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_ACCENT_COLOR_NAME] ?: if (prefs[KEY_USE_DYNAMIC_COLOR] == false) "LILAC" else "DYNAMIC"
    }

    val use24HourFormat: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_USE_24_HOUR_FORMAT] ?: false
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

    val speakTimeIntervalSeconds: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_SPEAK_TIME_INTERVAL_SECONDS] ?: 0
    }

    val activeAlarmId: Flow<Long?> = dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ALARM_ID]
    }

    val activeMissionIndex: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_MISSION_INDEX] ?: 0
    }

    suspend fun getActiveAlarmIdOnce(): Long? = activeAlarmId.first()

    suspend fun getActiveMissionIndexOnce(): Int = activeMissionIndex.first()

    suspend fun getForceSpeakerForAlarmsOnce(): Boolean = forceSpeakerForAlarms.first()

    suspend fun setActiveAlarmState(alarmId: Long, missionIndex: Int = 0) {
        dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_ALARM_ID] = alarmId
            prefs[KEY_ACTIVE_MISSION_INDEX] = missionIndex
        }
    }

    suspend fun setActiveMissionIndex(missionIndex: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_MISSION_INDEX] = missionIndex
        }
    }

    suspend fun clearActiveAlarmState() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_ACTIVE_ALARM_ID)
            prefs.remove(KEY_ACTIVE_MISSION_INDEX)
        }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAccentColorName(name: String) {
        dataStore.edit { prefs ->
            prefs[KEY_ACCENT_COLOR_NAME] = name
            prefs[KEY_USE_DYNAMIC_COLOR] = (name == "DYNAMIC")
        }
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_USE_24_HOUR_FORMAT] = enabled }
    }

    suspend fun setForceSpeakerForAlarms(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_FORCE_SPEAKER] = enabled }
    }

    suspend fun setShowMiniTimer(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_SHOW_MINI_TIMER] = enabled }
    }

    suspend fun setAutoStartPresets(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_AUTO_START_PRESETS] = enabled }
    }

    suspend fun setMuteGraceSeconds(seconds: Int) {
        dataStore.edit { prefs -> prefs[KEY_MUTE_GRACE_SECONDS] = seconds.coerceIn(5, 60) }
    }

    suspend fun setSpeakTimeIntervalSeconds(seconds: Int) {
        dataStore.edit { prefs -> prefs[KEY_SPEAK_TIME_INTERVAL_SECONDS] = seconds.coerceAtLeast(0) }
    }

    companion object {
        val KEY_USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val KEY_ACCENT_COLOR_NAME = stringPreferencesKey("accent_color_name")
        val KEY_USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
        val KEY_FORCE_SPEAKER = booleanPreferencesKey("force_speaker_for_alarms")
        val KEY_SHOW_MINI_TIMER = booleanPreferencesKey("show_mini_timer")
        val KEY_AUTO_START_PRESETS = booleanPreferencesKey("auto_start_presets")
        val KEY_MUTE_GRACE_SECONDS = intPreferencesKey("mute_grace_seconds")
        val KEY_SPEAK_TIME_INTERVAL_SECONDS = intPreferencesKey("speak_time_interval_seconds")
        val KEY_ACTIVE_ALARM_ID = longPreferencesKey("active_alarm_id")
        val KEY_ACTIVE_MISSION_INDEX = intPreferencesKey("active_mission_index")
    }
}
