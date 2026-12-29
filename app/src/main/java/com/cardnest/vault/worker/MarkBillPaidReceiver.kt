package com.cardnest.vault.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cardnest.vault.CardNestApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles the "Mark Bill Paid" notification action directly without unlocking the full UI,
 * advancing the card's billing cycle and dismissing the reminder notification.
 */
class MarkBillPaidReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val cardId = intent.getLongExtra(NotificationHelper.EXTRA_CARD_ID, -1L)
        val notificationId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        if (cardId <= 0L) return

        val app = context.applicationContext as? CardNestApp ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.cardRepository.markBillPaidAndAdvanceCycle(cardId)
                if (notificationId >= 0) {
                    NotificationHelper.cancelNotification(context, notificationId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
