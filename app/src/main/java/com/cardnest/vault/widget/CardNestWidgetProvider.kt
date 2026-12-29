package com.cardnest.vault.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.cardnest.vault.CardNestApp
import com.cardnest.vault.MainActivity
import com.cardnest.vault.R
import com.cardnest.vault.ui.components.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Privacy-safe Android Home Screen AppWidget for CardNest.
 *
 * Displays ONLY non-sensitive summary info: next upcoming bill nickname + last 4 digits,
 * due countdown, and total active monthly EMIs/Loans. NEVER displays full card numbers or CVV.
 */
class CardNestWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? CardNestApp
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cards = app.container.cardRepository.getAllCardsOnce()
                val emis = app.container.cardRepository.getAllActiveEmisOnce()
                val loans = app.container.cardRepository.getAllActiveLoansOnce()

                val nextBill = cards.minByOrNull { it.daysUntilDue }
                val totalMonthly = emis.sumOf { it.monthlyAmount } + loans.sumOf { it.monthlyEmi }

                val openIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_cardnest).apply {
                        if (nextBill != null) {
                            setTextViewText(
                                R.id.widget_primary,
                                "${nextBill.nickname} ••${nextBill.lastFour}"
                            )
                            setTextViewText(
                                R.id.widget_secondary,
                                "${Formatters.dueStatusText(nextBill.daysUntilDue)} (${Formatters.shortDate(nextBill.nextDueDate)})"
                            )
                        } else {
                            setTextViewText(R.id.widget_primary, "No upcoming bills")
                            setTextViewText(R.id.widget_secondary, "Tap to open CardNest")
                        }
                        setTextViewText(
                            R.id.widget_footer,
                            "Monthly EMIs & Loans: ${Formatters.currency(totalMonthly)}"
                        )
                        setOnClickPendingIntent(R.id.widget_root, openIntent)
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (_: Exception) {
                // Gracefully skip if Keystore/DB is temporarily unavailable during early boot
            } finally {
                pendingResult.finish()
            }
        }
    }
}
