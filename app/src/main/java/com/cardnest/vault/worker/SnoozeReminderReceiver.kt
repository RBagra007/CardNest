package com.cardnest.vault.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/**
 * Handles the "Snooze 1d" action button from local notifications, dismissing the notification
 * immediately and re-posting it after 24 hours offline via [WorkManager].
 */
class SnoozeReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        val cardId = intent.getLongExtra(NotificationHelper.EXTRA_CARD_ID, -1L)
        val channelId = intent.getStringExtra(NotificationHelper.EXTRA_CHANNEL_ID)
            ?: NotificationHelper.CHANNEL_BILL_DUE
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: return

        if (notificationId >= 0) {
            NotificationHelper.cancelNotification(context, notificationId)
        }

        val request = OneTimeWorkRequestBuilder<SnoozeReminderWorker>()
            .setInitialDelay(24, TimeUnit.HOURS)
            .setInputData(
                workDataOf(
                    NotificationHelper.EXTRA_NOTIFICATION_ID to notificationId,
                    NotificationHelper.EXTRA_CARD_ID to cardId,
                    NotificationHelper.EXTRA_CHANNEL_ID to channelId,
                    NotificationHelper.EXTRA_TITLE to title,
                    NotificationHelper.EXTRA_BODY to body
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "cardnest_snooze_$notificationId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

class SnoozeReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val notificationId = inputData.getInt(NotificationHelper.EXTRA_NOTIFICATION_ID, 9999)
        val cardId = inputData.getLong(NotificationHelper.EXTRA_CARD_ID, -1L)
        val channelId = inputData.getString(NotificationHelper.EXTRA_CHANNEL_ID)
            ?: NotificationHelper.CHANNEL_BILL_DUE
        val title = inputData.getString(NotificationHelper.EXTRA_TITLE) ?: return Result.success()
        val body = inputData.getString(NotificationHelper.EXTRA_BODY) ?: return Result.success()

        NotificationHelper.createChannels(applicationContext)
        if (channelId == NotificationHelper.CHANNEL_BILL_DUE && cardId > 0L) {
            NotificationHelper.postBillDueNotification(applicationContext, notificationId, cardId, title, body)
        } else {
            NotificationHelper.postGeneralReminder(applicationContext, channelId, notificationId, cardId, title, body)
        }
        return Result.success()
    }
}
