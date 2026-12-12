package com.mipresion.app.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.mipresion.app.domain.model.ReminderSettings
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val WORK_MORNING = "mi_presion_reminder_morning"
    private const val WORK_EVENING = "mi_presion_reminder_evening"

    fun syncReminders(context: Context, settings: ReminderSettings) {
        if (settings.morningEnabled) {
            scheduleSlot(
                context = context,
                slot = ReminderWorker.SLOT_MORNING,
                hour = settings.morningHour,
                minute = settings.morningMinute,
                forceNextDay = false
            )
        } else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_MORNING)
        }

        if (settings.eveningEnabled) {
            scheduleSlot(
                context = context,
                slot = ReminderWorker.SLOT_EVENING,
                hour = settings.eveningHour,
                minute = settings.eveningMinute,
                forceNextDay = false
            )
        } else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_EVENING)
        }
    }

    fun scheduleSlot(
        context: Context,
        slot: String,
        hour: Int,
        minute: Int,
        forceNextDay: Boolean
    ) {
        val delayMillis = computeDelayMillis(hour = hour, minute = minute, forceNextDay = forceNextDay)
        val workName = if (slot == ReminderWorker.SLOT_MORNING) WORK_MORNING else WORK_EVENING

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_SLOT to slot,
                    ReminderWorker.KEY_HOUR to hour,
                    ReminderWorker.KEY_MINUTE to minute
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            workName,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    internal fun computeDelayMillis(
        hour: Int,
        minute: Int,
        forceNextDay: Boolean,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Long {
        var target = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (forceNextDay || !target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(60_000L)
    }
}
