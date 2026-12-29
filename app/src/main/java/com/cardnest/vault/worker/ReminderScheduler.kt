package com.cardnest.vault.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules offline periodic daily checks via [WorkManager] targeting the user's
 * preferred reminder hour and minute (default 09:00 AM).
 */
object ReminderScheduler {

    private const val DAILY_WORK_NAME = "cardnest_daily_reminders"
    private const val IMMEDIATE_WORK_NAME = "cardnest_immediate_check"

    fun scheduleDailyReminders(context: Context, hour: Int = 9, minute: Int = 0) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val now = LocalDateTime.now()
        var firstRun = now.withHour(safeHour).withMinute(safeMinute).withSecond(0).withNano(0)
        if (!firstRun.isAfter(now)) {
            firstRun = firstRun.plusDays(1)
        }
        val initialDelayMinutes = Duration.between(now, firstRun).toMinutes().coerceAtLeast(15L)

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun triggerImmediateCheck(context: Context) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DAILY_WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(IMMEDIATE_WORK_NAME)
        AutoBackupScheduler.cancel(context)
    }
}
