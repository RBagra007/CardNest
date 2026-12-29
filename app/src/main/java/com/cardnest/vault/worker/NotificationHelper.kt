package com.cardnest.vault.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cardnest.vault.MainActivity
import com.cardnest.vault.R

object NotificationHelper {

    const val CHANNEL_BILL_DUE = "cardnest_bill_due"
    const val CHANNEL_EXPIRY_FEE = "cardnest_expiry_fee"
    const val CHANNEL_EMI = "cardnest_emi"

    const val EXTRA_CARD_ID = "extra_card_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val billChannel = NotificationChannel(
            CHANNEL_BILL_DUE,
            context.getString(R.string.channel_bill_due_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_bill_due_desc)
        }

        val expiryChannel = NotificationChannel(
            CHANNEL_EXPIRY_FEE,
            context.getString(R.string.channel_expiry_fee_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_expiry_fee_desc)
        }

        val emiChannel = NotificationChannel(
            CHANNEL_EMI,
            context.getString(R.string.channel_emi_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_emi_desc)
        }

        manager.createNotificationChannels(listOf(billChannel, expiryChannel, emiChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun postBillDueNotification(
        context: Context,
        notificationId: Int,
        cardId: Long,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_CARD_ID, cardId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markPaidIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 50_000,
            Intent(context, MarkBillPaidReceiver::class.java).apply {
                putExtra(EXTRA_CARD_ID, cardId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 80_000,
            Intent(context, SnoozeReminderReceiver::class.java).apply {
                putExtra(EXTRA_CARD_ID, cardId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_CHANNEL_ID, CHANNEL_BILL_DUE)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_BILL_DUE)
            .setSmallIcon(R.drawable.ic_stat_vault)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.action_mark_paid), markPaidIntent)
            .addAction(0, "Snooze 1d", snoozeIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun postGeneralReminder(
        context: Context,
        channelId: String,
        notificationId: Int,
        cardId: Long,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_CARD_ID, cardId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 80_000,
            Intent(context, SnoozeReminderReceiver::class.java).apply {
                putExtra(EXTRA_CARD_ID, cardId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_CHANNEL_ID, channelId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_vault)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .addAction(0, "Snooze 1d", snoozeIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
