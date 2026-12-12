package com.mipresion.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mipresion.app.domain.model.ReminderSettings
import com.mipresion.app.domain.model.ThresholdSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mi_presion_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val NORMAL_MAX_SYSTOLIC = intPreferencesKey("normal_max_systolic")
        val NORMAL_MAX_DIASTOLIC = intPreferencesKey("normal_max_diastolic")
        val DANGER_MIN_SYSTOLIC = intPreferencesKey("danger_min_systolic")

        val MORNING_ENABLED = booleanPreferencesKey("morning_reminder_enabled")
        val MORNING_HOUR = intPreferencesKey("morning_reminder_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_reminder_minute")

        val EVENING_ENABLED = booleanPreferencesKey("evening_reminder_enabled")
        val EVENING_HOUR = intPreferencesKey("evening_reminder_hour")
        val EVENING_MINUTE = intPreferencesKey("evening_reminder_minute")
    }

    val thresholdsFlow: Flow<ThresholdSettings> = context.settingsDataStore.data.map { prefs ->
        ThresholdSettings(
            normalMaxSystolic = prefs[Keys.NORMAL_MAX_SYSTOLIC]
                ?: ThresholdSettings.DEFAULT_NORMAL_MAX_SYSTOLIC,
            normalMaxDiastolic = prefs[Keys.NORMAL_MAX_DIASTOLIC]
                ?: ThresholdSettings.DEFAULT_NORMAL_MAX_DIASTOLIC,
            dangerMinSystolic = prefs[Keys.DANGER_MIN_SYSTOLIC]
                ?: ThresholdSettings.DEFAULT_DANGER_MIN_SYSTOLIC
        )
    }

    val remindersFlow: Flow<ReminderSettings> = context.settingsDataStore.data.map { prefs ->
        ReminderSettings(
            morningEnabled = prefs[Keys.MORNING_ENABLED] ?: true,
            morningHour = prefs[Keys.MORNING_HOUR] ?: 9,
            morningMinute = prefs[Keys.MORNING_MINUTE] ?: 0,
            eveningEnabled = prefs[Keys.EVENING_ENABLED] ?: true,
            eveningHour = prefs[Keys.EVENING_HOUR] ?: 21,
            eveningMinute = prefs[Keys.EVENING_MINUTE] ?: 0
        )
    }

    suspend fun saveThresholds(settings: ThresholdSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.NORMAL_MAX_SYSTOLIC] = settings.normalMaxSystolic
            prefs[Keys.NORMAL_MAX_DIASTOLIC] = settings.normalMaxDiastolic
            prefs[Keys.DANGER_MIN_SYSTOLIC] = settings.dangerMinSystolic
        }
    }

    suspend fun saveReminders(settings: ReminderSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MORNING_ENABLED] = settings.morningEnabled
            prefs[Keys.MORNING_HOUR] = settings.morningHour
            prefs[Keys.MORNING_MINUTE] = settings.morningMinute
            prefs[Keys.EVENING_ENABLED] = settings.eveningEnabled
            prefs[Keys.EVENING_HOUR] = settings.eveningHour
            prefs[Keys.EVENING_MINUTE] = settings.eveningMinute
        }
    }
}
