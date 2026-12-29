package com.cardnest.vault.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cardnest.vault.CardNestApp
import com.cardnest.vault.domain.model.BillingCycleCalculator
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

/**
 * Offline daily [CoroutineWorker] that evaluates all encrypted local card records and
 * posts privacy-preserving notifications (nickname + last 4 only — never full card numbers):
 *
 * - Bill due dates: 5 days before, 2 days before, and on the due date (or overdue).
 * - Card expiry: 30–60 days before expiry (based on user's configured window).
 * - Annual fee dates: 30 days before, 7 days before, and on fee date (with fee-waiver note).
 * - Active EMIs: 3 days before and on the monthly EMI due date.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? CardNestApp ?: return Result.failure()
        NotificationHelper.createChannels(applicationContext)

        if (!NotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val settings = app.container.appPreferences.getSettingsSnapshot()
        val repository = app.container.cardRepository
        val cards = repository.getAllCardsOnce()
        val activeEmis = repository.getAllActiveEmisOnce()
        val today = LocalDate.now()
        val currency = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
        }

        if (settings.billRemindersEnabled) {
            cards.forEach { card ->
                evaluateBillDueReminder(card, today, currency)
            }
        }

        if (settings.expiryRemindersEnabled) {
            cards.forEach { card ->
                evaluateExpiryReminder(card, today, settings.expiryWarningDays)
                val rewardDays = card.daysUntilRewardExpiry
                if (card.rewardPoints > 0L && (rewardDays == 30L || rewardDays == 7L)) {
                    NotificationHelper.postGeneralReminder(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_EXPIRY_FEE,
                        notificationId = REWARD_EXPIRY_NOTIFICATION_BASE + card.id.toInt(),
                        cardId = card.id,
                        title = "Reward points expiring in ${rewardDays}d",
                        body = "${card.rewardPoints} pts (~${currency.format(card.rewardValueInr)}) on ${card.nickname} (••${card.lastFour})."
                    )
                }
            }
        }

        if (settings.annualFeeRemindersEnabled) {
            cards.forEach { card ->
                evaluateAnnualFeeReminder(card, today, currency)
            }
        }

        if (settings.emiRemindersEnabled) {
            val cardsById = cards.associateBy { it.id }
            activeEmis.forEach { emi ->
                val parentCard = cardsById[emi.cardId] ?: return@forEach
                evaluateEmiReminder(parentCard, emi, today, currency)
            }
            val activeLoans = repository.getAllActiveLoansOnce()
            activeLoans.forEach { loan ->
                if (!loan.isPaidForCurrentMonth && loan.remainingMonths > 0) {
                    val daysLeft = BillingCycleCalculator.daysUntil(loan.nextDueDate, today)
                    if (daysLeft == 3L || daysLeft == 0L) {
                        NotificationHelper.postGeneralReminder(
                            context = applicationContext,
                            channelId = NotificationHelper.CHANNEL_EMI,
                            notificationId = LOAN_NOTIFICATION_BASE + loan.id.toInt(),
                            cardId = loan.linkedCardId ?: -1L,
                            title = if (daysLeft == 0L) "Loan EMI due today: ${loan.name}" else "Loan EMI in $daysLeft days: ${loan.name}",
                            body = "${currency.format(loan.monthlyEmi)} • ${loan.lenderName} (${loan.loanType.displayName}). ${loan.remainingMonths} mo left."
                        )
                    }
                }
            }
        }

        if (settings.subscriptionRemindersEnabled) {
            val activeSubs = repository.getAllActiveSubscriptionsOnce()
            activeSubs.forEach { sub ->
                val daysLeft = BillingCycleCalculator.daysUntil(sub.nextRenewalDate, today)
                if (daysLeft == 3L || daysLeft == 1L || daysLeft == 0L) {
                    val title = if (daysLeft == 0L) {
                        "Subscription renews today: ${sub.name}"
                    } else {
                        "Subscription renews in ${daysLeft}d: ${sub.name}"
                    }
                    NotificationHelper.postGeneralReminder(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_EXPIRY_FEE,
                        notificationId = SUB_NOTIFICATION_BASE + sub.id.toInt(),
                        cardId = sub.linkedCardId ?: -1L,
                        title = title,
                        body = "${currency.format(sub.amount)} (${sub.billingCycle.label}) • ${sub.category}."
                    )
                }
            }
        }

        if (settings.spendCapAlertsEnabled) {
            cards.forEach { card ->
                if (card.hasSpendCap && (card.isSpendCapWarning || card.isSpendCapExceeded)) {
                    val title = if (card.isSpendCapExceeded) {
                        "Spend cap exceeded: ${card.nickname}"
                    } else {
                        "Spend cap alert (${card.spendCapPercent.toInt()}%): ${card.nickname}"
                    }
                    NotificationHelper.postGeneralReminder(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_BILL_DUE,
                        notificationId = SPEND_CAP_NOTIFICATION_BASE + card.id.toInt(),
                        cardId = card.id,
                        title = title,
                        body = "${currency.format(card.effectiveCurrentMonthSpend)} / ${currency.format(card.monthlySpendCap)} spent this month on ••${card.lastFour}."
                    )
                }
            }
        }

        return Result.success()
    }

    private fun evaluateBillDueReminder(
        card: CreditCard,
        today: LocalDate,
        currency: NumberFormat
    ) {
        val daysLeft = BillingCycleCalculator.daysUntil(card.nextDueDate, today)
        val shouldNotify = daysLeft == 5L || daysLeft == 2L || daysLeft == 0L || daysLeft < 0L
        if (!shouldNotify) return

        val amountNote = if (card.billedBalance > 0.0) {
            " • Billed: ${currency.format(card.billedBalance)}"
        } else {
            ""
        }

        val (title, body) = when {
            daysLeft < 0L -> {
                "Bill overdue: ${card.nickname}" to
                    "Card ending ••${card.lastFour} was due ${-daysLeft} day(s) ago$amountNote."
            }
            daysLeft == 0L -> {
                "Bill due today: ${card.nickname}" to
                    "Card ending ••${card.lastFour} is due today$amountNote. Tap Mark Bill Paid when settled."
            }
            else -> {
                "Bill due in $daysLeft days: ${card.nickname}" to
                    "Card ending ••${card.lastFour} is due on ${card.nextDueDate}$amountNote."
            }
        }

        NotificationHelper.postBillDueNotification(
            context = applicationContext,
            notificationId = BILL_NOTIFICATION_BASE + card.id.toInt(),
            cardId = card.id,
            title = title,
            body = body
        )
    }

    private fun evaluateExpiryReminder(
        card: CreditCard,
        today: LocalDate,
        warningWindowDays: Int
    ) {
        val daysLeft = BillingCycleCalculator.daysUntil(card.expiryDate, today)
        // Notify at key milestones inside the 30–60 day window (plus 7 days left)
        val isMilestone = daysLeft == warningWindowDays.toLong() ||
            daysLeft == 60L ||
            daysLeft == 45L ||
            daysLeft == 30L ||
            daysLeft == 7L

        if (!isMilestone || daysLeft < 0L) return

        NotificationHelper.postGeneralReminder(
            context = applicationContext,
            channelId = NotificationHelper.CHANNEL_EXPIRY_FEE,
            notificationId = EXPIRY_NOTIFICATION_BASE + card.id.toInt(),
            cardId = card.id,
            title = "Card expiring in $daysLeft days",
            body = "${card.nickname} (••${card.lastFour}) expires ${card.formattedExpiry}. Expect a replacement card soon."
        )
    }

    private fun evaluateAnnualFeeReminder(
        card: CreditCard,
        today: LocalDate,
        currency: NumberFormat
    ) {
        if (card.isLifetimeFree) return
        val feeDate = card.annualFeeDate ?: return
        val daysLeft = BillingCycleCalculator.daysUntil(feeDate, today)
        val isMilestone = daysLeft == 30L || daysLeft == 14L || daysLeft == 7L || daysLeft == 0L
        if (!isMilestone) return

        val waiverNote = when {
            card.feeWaiverTarget <= 0.0 -> ""
            card.remainingForFeeWaiver <= 0.0 -> " Fee waiver target met!"
            else -> " Spend ${currency.format(card.remainingForFeeWaiver)} more to waive the fee."
        }

        val feeAmountText = if (card.annualFee > 0.0) {
            " (${currency.format(card.annualFee)})"
        } else {
            ""
        }

        val title = if (daysLeft == 0L) {
            "Annual fee date today: ${card.nickname}"
        } else {
            "Annual fee in $daysLeft days: ${card.nickname}"
        }

        NotificationHelper.postGeneralReminder(
            context = applicationContext,
            channelId = NotificationHelper.CHANNEL_EXPIRY_FEE,
            notificationId = FEE_NOTIFICATION_BASE + card.id.toInt(),
            cardId = card.id,
            title = title,
            body = "Card ••${card.lastFour} annual fee$feeAmountText on $feeDate.$waiverNote"
        )
    }

    private fun evaluateEmiReminder(
        card: CreditCard,
        emi: EmiReminder,
        today: LocalDate,
        currency: NumberFormat
    ) {
        if (emi.isPaidForCurrentMonth || emi.remainingMonths <= 0) return
        val daysLeft = BillingCycleCalculator.daysUntil(emi.nextDueDate, today)
        if (daysLeft != 3L && daysLeft != 0L) return

        val title = if (daysLeft == 0L) {
            "EMI due today: ${emi.name}"
        } else {
            "EMI due in $daysLeft days: ${emi.name}"
        }

        NotificationHelper.postGeneralReminder(
            context = applicationContext,
            channelId = NotificationHelper.CHANNEL_EMI,
            notificationId = EMI_NOTIFICATION_BASE + emi.id.toInt(),
            cardId = card.id,
            title = title,
            body = "${currency.format(emi.monthlyAmount)} on ${card.nickname} (••${card.lastFour}). ${emi.remainingMonths} month(s) remaining."
        )
    }

    companion object {
        private const val BILL_NOTIFICATION_BASE = 10_000
        private const val EXPIRY_NOTIFICATION_BASE = 20_000
        private const val FEE_NOTIFICATION_BASE = 30_000
        private const val EMI_NOTIFICATION_BASE = 40_000
        private const val LOAN_NOTIFICATION_BASE = 60_000
        private const val REWARD_EXPIRY_NOTIFICATION_BASE = 70_000
        private const val SUB_NOTIFICATION_BASE = 80_000
        private const val SPEND_CAP_NOTIFICATION_BASE = 90_000
    }
}
