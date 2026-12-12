package com.mipresion.app

import android.app.Application
import com.mipresion.app.data.local.AppDatabase
import com.mipresion.app.data.local.SettingsDataStore
import com.mipresion.app.data.repository.MeasurementRepository
import com.mipresion.app.data.repository.SettingsRepository
import com.mipresion.app.export.MedicalReportPdfGenerator
import com.mipresion.app.notifications.NotificationHelper
import com.mipresion.app.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MiPresionApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var measurementRepository: MeasurementRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var pdfGenerator: MedicalReportPdfGenerator
        private set

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getInstance(this)
        val settingsDataStore = SettingsDataStore(this)

        measurementRepository = MeasurementRepository(database.measurementDao())
        settingsRepository = SettingsRepository(settingsDataStore)
        pdfGenerator = MedicalReportPdfGenerator(this)

        NotificationHelper.createNotificationChannel(this)

        appScope.launch {
            val reminders = settingsRepository.remindersFlow.first()
            ReminderScheduler.syncReminders(applicationContext, reminders)
        }
    }
}
