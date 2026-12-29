package com.cardnest.vault.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Ensures offline reminder jobs stay scheduled after device reboot or app update.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            NotificationHelper.createChannels(context)
            ReminderScheduler.scheduleDailyReminders(context)
        }
    }
}
