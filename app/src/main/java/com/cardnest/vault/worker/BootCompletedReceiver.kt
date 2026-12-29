package com.cardnest.vault.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

import com.cardnest.vault.CardNestApp

/**
 * Ensures offline reminder jobs and scheduled backups stay registered after device reboot or update.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            NotificationHelper.createChannels(context)
            val app = context.applicationContext as? CardNestApp
            val settings = app?.container?.appPreferences?.getSettingsSnapshot()
            ReminderScheduler.scheduleDailyReminders(
                context,
                hour = settings?.reminderHour ?: 9,
                minute = settings?.reminderMinute ?: 0
            )
            if (settings != null) {
                AutoBackupScheduler.schedule(context, settings.autoBackupFrequency)
            }
        }
    }
}
