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

data class SnoozedAlarmState(
    val alarmId: Long,
    val snoozeUntilMillis: Long,
    val snoozeCount: Int
)

class UserPreferences(deviceProtectedContext: Context) {
    private val dataStore = deviceProtectedContext.userPrefsDataStore

    val useDynamicColor: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_USE_DYNAMIC_COLOR] ?: false
    }

    val accentColorName: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_ACCENT_COLOR_NAME] ?: if (prefs[KEY_USE_DYNAMIC_COLOR] == true) "DYNAMIC" else "OCHRE"
    }

    val themeModeName: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_THEME_MODE] ?: "SYSTEM"
    }

    val use24HourFormat: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_USE_24_HOUR_FORMAT] ?: false
    }

    val forceSpeakerForAlarms: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_FORCE_SPEAKER] ?: true
    }

    val overrideDndAndSilentMode: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_OVERRIDE_DND_AND_SILENT] ?: true
    }

    val lowerVolumeDuringMission: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_LOWER_VOLUME_DURING_MISSION] ?: true
    }

    val missionMuteButtonEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_MISSION_MUTE_BUTTON_ENABLED] ?: true
    }

    val showMiniTimer: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SHOW_MINI_TIMER] ?: true
    }

    val autoStartPresets: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_AUTO_START_PRESETS] ?: true
    }

    val activeAlarmId: Flow<Long?> = dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ALARM_ID]
    }

    val activeMissionIndex: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_MISSION_INDEX] ?: 0
    }

    val snoozedAlarmState: Flow<SnoozedAlarmState?> = dataStore.data.map { prefs ->
        val alarmId = prefs[KEY_SNOOZED_ALARM_ID]
        val untilMillis = prefs[KEY_SNOOZE_UNTIL_MILLIS] ?: 0L
        val count = prefs[KEY_SNOOZE_COUNT] ?: 0
        if (alarmId != null && untilMillis > 0L) {
            SnoozedAlarmState(
                alarmId = alarmId,
                snoozeUntilMillis = untilMillis,
                snoozeCount = count
            )
        } else {
            null
        }
    }

    suspend fun getActiveAlarmIdOnce(): Long? = activeAlarmId.first()

    suspend fun getActiveMissionIndexOnce(): Int = activeMissionIndex.first()

    suspend fun getSnoozedAlarmStateOnce(): SnoozedAlarmState? = snoozedAlarmState.first()

    suspend fun getForceSpeakerForAlarmsOnce(): Boolean = forceSpeakerForAlarms.first()

    suspend fun getOverrideDndAndSilentModeOnce(): Boolean = overrideDndAndSilentMode.first()

    suspend fun getLowerVolumeDuringMissionOnce(): Boolean = lowerVolumeDuringMission.first()

    suspend fun getMissionMuteButtonEnabledOnce(): Boolean = missionMuteButtonEnabled.first()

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

    suspend fun setSnoozedAlarmState(
        alarmId: Long,
        snoozeUntilMillis: Long,
        snoozeCount: Int
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_SNOOZED_ALARM_ID] = alarmId
            prefs[KEY_SNOOZE_UNTIL_MILLIS] = snoozeUntilMillis
            prefs[KEY_SNOOZE_COUNT] = snoozeCount
        }
    }

    suspend fun clearSnoozedAlarmState() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_SNOOZED_ALARM_ID)
            prefs.remove(KEY_SNOOZE_UNTIL_MILLIS)
            prefs.remove(KEY_SNOOZE_COUNT)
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

    suspend fun setThemeModeName(name: String) {
        dataStore.edit { prefs -> prefs[KEY_THEME_MODE] = name }
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_USE_24_HOUR_FORMAT] = enabled }
    }

    suspend fun setForceSpeakerForAlarms(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_FORCE_SPEAKER] = enabled }
    }

    suspend fun setOverrideDndAndSilentMode(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_OVERRIDE_DND_AND_SILENT] = enabled }
    }

    suspend fun setLowerVolumeDuringMission(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_LOWER_VOLUME_DURING_MISSION] = enabled }
    }

    suspend fun setMissionMuteButtonEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_MISSION_MUTE_BUTTON_ENABLED] = enabled }
    }

    suspend fun setShowMiniTimer(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_SHOW_MINI_TIMER] = enabled }
    }

    suspend fun setAutoStartPresets(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_AUTO_START_PRESETS] = enabled }
    }

    companion object {
        val KEY_USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val KEY_ACCENT_COLOR_NAME = stringPreferencesKey("accent_color_name")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_USE_24_HOUR_FORMAT = booleanPreferencesKey("use_24_hour_format")
        val KEY_FORCE_SPEAKER = booleanPreferencesKey("force_speaker_for_alarms")
        val KEY_OVERRIDE_DND_AND_SILENT = booleanPreferencesKey("override_dnd_and_silent_mode")
        val KEY_LOWER_VOLUME_DURING_MISSION = booleanPreferencesKey("lower_volume_during_mission")
        val KEY_MISSION_MUTE_BUTTON_ENABLED = booleanPreferencesKey("mission_mute_button_enabled")
        val KEY_SHOW_MINI_TIMER = booleanPreferencesKey("show_mini_timer")
        val KEY_AUTO_START_PRESETS = booleanPreferencesKey("auto_start_presets")
        val KEY_ACTIVE_ALARM_ID = longPreferencesKey("active_alarm_id")
        val KEY_ACTIVE_MISSION_INDEX = intPreferencesKey("active_mission_index")
        val KEY_SNOOZED_ALARM_ID = longPreferencesKey("snoozed_alarm_id")
        val KEY_SNOOZE_UNTIL_MILLIS = longPreferencesKey("snooze_until_millis")
        val KEY_SNOOZE_COUNT = intPreferencesKey("snooze_count")
    }
}
