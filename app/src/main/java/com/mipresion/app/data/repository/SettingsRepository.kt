package com.mipresion.app.data.repository

import com.mipresion.app.data.local.SettingsDataStore
import com.mipresion.app.domain.model.ReminderSettings
import com.mipresion.app.domain.model.ThresholdSettings
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {

    val thresholdsFlow: Flow<ThresholdSettings> = dataStore.thresholdsFlow
    val remindersFlow: Flow<ReminderSettings> = dataStore.remindersFlow

    suspend fun saveThresholds(settings: ThresholdSettings) {
        dataStore.saveThresholds(settings)
    }

    suspend fun saveReminders(settings: ReminderSettings) {
        dataStore.saveReminders(settings)
    }
}
