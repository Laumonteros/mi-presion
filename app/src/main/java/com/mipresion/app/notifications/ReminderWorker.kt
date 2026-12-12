package com.mipresion.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val slot = inputData.getString(KEY_SLOT) ?: SLOT_MORNING
        val hour = inputData.getInt(KEY_HOUR, 9)
        val minute = inputData.getInt(KEY_MINUTE, 0)

        val (notificationId, title, body) = if (slot == SLOT_MORNING) {
            Triple(
                1001,
                "Hora de tomarse la presión (Mañana)",
                "Recuerde sentarse tranquilo 5 minutos y registrar su medición en Mi Presión."
            )
        } else {
            Triple(
                1002,
                "Hora de tomarse la presión (Noche)",
                "Registre su segunda toma del día para mantener actualizado su historial médico."
            )
        }

        NotificationHelper.showReminderNotification(
            context = applicationContext,
            notificationId = notificationId,
            title = title,
            body = body
        )

        // Reprogramar automáticamente para el día siguiente a la misma hora
        ReminderScheduler.scheduleSlot(
            context = applicationContext,
            slot = slot,
            hour = hour,
            minute = minute,
            forceNextDay = true
        )

        return Result.success()
    }

    companion object {
        const val KEY_SLOT = "reminder_slot"
        const val KEY_HOUR = "reminder_hour"
        const val KEY_MINUTE = "reminder_minute"
        const val SLOT_MORNING = "morning"
        const val SLOT_EVENING = "evening"
    }
}
